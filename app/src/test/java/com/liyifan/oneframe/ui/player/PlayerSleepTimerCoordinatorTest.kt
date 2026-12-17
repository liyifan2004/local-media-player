/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines.test（runTest、advanceTimeBy、advanceUntilIdle、runCurrent、UnconfinedTestDispatcher、StandardTestDispatcher）、domain（SleepTimerOption、SleepTimerPolicy、SleepTimerState）与主源码 ui.player（PlayerSleepTimerCoordinator、SleepTimerRestoreOutcome、resolveSleepTimerRestore、SleepTimerStorage、StoredSleepTimer）
[OUTPUT]: 导出 PlayerSleepTimerCoordinatorTest（到期渐弱暂停清理与完成事件、END_OF_CURRENT 消费清除、异步 wall-clock 快照恢复与过期清理、恢复期间用户写入不被迟到恢复覆盖、纯恢复解析测试）
[POS]: ui/player 睡眠定时协调器的 JVM 单元测试；用测试调度器虚拟时间驱动倒计时与渐弱与异步持久化恢复，验证离开播放页后的后台定时暂停与「播完当前」停止。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerSleepTimerCoordinatorTest {
    private class FakeStorage(var stored: StoredSleepTimer? = null) : SleepTimerStorage {
        var clearCount = 0
        var loadCount = 0
        override fun load(): StoredSleepTimer? {
            loadCount++
            return stored
        }
        override fun save(optionKey: String?, wallDeadlineMs: Long?, customMinutes: Int?) {
            stored = StoredSleepTimer(optionKey, wallDeadlineMs, customMinutes)
        }

        override fun clear() {
            clearCount++
            stored = null
        }
    }

    @Test
    fun expired_timer_fades_pauses_clears_and_signals_finished() = runTest {
        val storage = FakeStorage()
        var paused = 0
        var restored = 0
        val appliedLevels = mutableListOf<Float>()
        val coordinator = PlayerSleepTimerCoordinator(
            storage = storage,
            scope = backgroundScope,
            pausePlayback = { paused++ },
            applyVolumeLevel = { level -> appliedLevels += level },
            restoreVolumeLevel = { restored++ },
            baseVolumeLevel = { 1f },
            nowElapsedRealtime = { testScheduler.currentTime },
            nowWall = { testScheduler.currentTime },
            restoreDispatcher = UnconfinedTestDispatcher(testScheduler),
        )
        runCurrent()
        val deadline = SleepTimerPolicy.start(SleepTimerOption.FIFTEEN, testScheduler.currentTime)
        coordinator.applyTimerState(deadline, remainingLabel = "15:00")
        assertTrue(coordinator.state.value.isActive)
        assertTrue(storage.stored != null)

        advanceTimeBy(15 * 60_000L + SleepTimerPolicy.FADE_DURATION_MS + 100L)
        advanceUntilIdle()

        assertEquals(1, paused)
        assertEquals(1, restored)
        assertTrue(appliedLevels.isNotEmpty())
        assertFalse(coordinator.state.value.isActive)
        assertNull(coordinator.remainingText.value)
        assertEquals(1, storage.clearCount)
        assertEquals(1, coordinator.finishedRevision.value)
    }

    @Test
    fun end_of_current_consumes_once_and_clears_storage() = runTest {
        val storage = FakeStorage()
        val coordinator = PlayerSleepTimerCoordinator(
            storage = storage,
            scope = backgroundScope,
            nowElapsedRealtime = { testScheduler.currentTime },
            nowWall = { testScheduler.currentTime },
            restoreDispatcher = UnconfinedTestDispatcher(testScheduler),
        )
        runCurrent()
        coordinator.applyTimerState(
            SleepTimerState(option = SleepTimerOption.END_OF_CURRENT),
            remainingLabel = null,
        )
        assertTrue(coordinator.isEndOfCurrent())
        assertTrue(storage.stored?.optionKey == SleepTimerOption.END_OF_CURRENT.name)

        assertTrue(coordinator.consumeEndOfCurrentStop())
        assertFalse(coordinator.isEndOfCurrent())
        assertFalse(coordinator.consumeEndOfCurrentStop())
        assertNull(storage.stored)
    }

    @Test
    fun restores_future_wall_deadline_and_clears_expired_record() = runTest {
        val futureWall = 10_000L + 60_000L
        val storage = FakeStorage(
            StoredSleepTimer(
                optionKey = SleepTimerOption.THIRTY.name,
                wallDeadlineMs = futureWall,
                customMinutes = null,
            ),
        )
        val coordinator = PlayerSleepTimerCoordinator(
            storage = storage,
            scope = backgroundScope,
            nowElapsedRealtime = { 1_000L },
            nowWall = { 10_000L },
            restoreDispatcher = UnconfinedTestDispatcher(testScheduler),
        )
        runCurrent()
        assertEquals(SleepTimerOption.THIRTY, coordinator.state.value.option)
        assertEquals("01:00", coordinator.remainingText.value)
        assertEquals(61_000L, coordinator.state.value.deadlineElapsedRealtimeMs)

        val expiredStorage = FakeStorage(
            StoredSleepTimer(
                optionKey = SleepTimerOption.THIRTY.name,
                wallDeadlineMs = 5_000L,
                customMinutes = null,
            ),
        )
        val expired = PlayerSleepTimerCoordinator(
            storage = expiredStorage,
            scope = backgroundScope,
            nowElapsedRealtime = { 1_000L },
            nowWall = { 10_000L },
            restoreDispatcher = UnconfinedTestDispatcher(testScheduler),
        )
        runCurrent()
        assertFalse(expired.state.value.isActive)
        assertNull(expiredStorage.stored)
    }

    @Test
    fun restore_runs_off_main_with_safe_default_and_user_write_wins() = runTest {
        val storage = FakeStorage(
            StoredSleepTimer(
                optionKey = SleepTimerOption.THIRTY.name,
                wallDeadlineMs = 10_000L + 60_000L,
                customMinutes = null,
            ),
        )
        val restoreDispatcher = StandardTestDispatcher(testScheduler)
        val coordinator = PlayerSleepTimerCoordinator(
            storage = storage,
            scope = backgroundScope,
            nowElapsedRealtime = { 1_000L },
            nowWall = { 10_000L },
            restoreDispatcher = restoreDispatcher,
        )
        // 构造后尚未执行 IO 恢复：保持空定时安全默认，不阻塞首帧。
        assertEquals(0, storage.loadCount)
        assertFalse(coordinator.state.value.isActive)

        coordinator.applyTimerState(
            SleepTimerState(option = SleepTimerOption.END_OF_CURRENT),
            remainingLabel = null,
        )
        advanceUntilIdle()
        assertEquals("迟到的持久化恢复不得覆盖用户新写入的定时", SleepTimerOption.END_OF_CURRENT, coordinator.state.value.option)
        assertTrue(coordinator.isEndOfCurrent())
    }

    @Test
    fun resolve_restore_validates_options_and_deadlines() {
        assertEquals(
            SleepTimerRestoreOutcome.None,
            resolveSleepTimerRestore(stored = null, nowElapsedRealtimeMs = 1_000L, nowWallMs = 10_000L),
        )
        assertEquals(
            SleepTimerRestoreOutcome.Invalid,
            resolveSleepTimerRestore(
                stored = StoredSleepTimer(
                    optionKey = SleepTimerOption.THIRTY.name,
                    wallDeadlineMs = 5_000L,
                    customMinutes = null,
                ),
                nowElapsedRealtimeMs = 1_000L,
                nowWallMs = 10_000L,
            ),
        )
        assertEquals(
            SleepTimerRestoreOutcome.Invalid,
            resolveSleepTimerRestore(
                stored = StoredSleepTimer(
                    optionKey = SleepTimerOption.THIRTY.name,
                    wallDeadlineMs = null,
                    customMinutes = null,
                ),
                nowElapsedRealtimeMs = 1_000L,
                nowWallMs = 10_000L,
            ),
        )
        val restoredEnd = resolveSleepTimerRestore(
            stored = StoredSleepTimer(
                optionKey = SleepTimerOption.END_OF_CURRENT.name,
                wallDeadlineMs = null,
                customMinutes = null,
            ),
            nowElapsedRealtimeMs = 1_000L,
            nowWallMs = 10_000L,
        )
        assertTrue(restoredEnd is SleepTimerRestoreOutcome.Restore)
        assertEquals(SleepTimerOption.END_OF_CURRENT, (restoredEnd as SleepTimerRestoreOutcome.Restore).state.option)
        assertNull(restoredEnd.remainingText)
    }
}
