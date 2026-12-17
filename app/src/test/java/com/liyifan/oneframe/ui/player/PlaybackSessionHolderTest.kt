/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines（Dispatchers）、kotlinx.coroutines.test（UnconfinedTestDispatcher）、domain（SleepTimerOption、SleepTimerState）、playback.PlaybackSessionLifecycle、主源码同包 PlaybackSessionHolder/StoredSleepTimer/SleepTimerStorage 与 testing.MainDispatcherRule
[OUTPUT]: 导出 PlaybackSessionHolderTest（多 owner 共享唯一协调器实例与状态、最后一个释放清理持久化与任务、keepSession 保留会话供系统回收后台页面后复用、服务会话结束广播清除定时、新会话不恢复旧记录）
[POS]: test/ui/player 共享睡眠定时会话持有器单元测试。确认多播放页 ViewModel 共用同一 StateFlow 与唯一任务，退出/服务停止时清理持久化。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.playback.PlaybackSessionLifecycle
import com.liyifan.oneframe.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackSessionHolderTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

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

    @Before
    fun resetBefore() {
        PlaybackSessionHolder.resetForTest()
    }

    @After
    fun resetAfter() {
        PlaybackSessionHolder.resetForTest()
    }

    @Test
    fun multiple_owners_share_single_coordinator_and_last_release_clears_storage() {
        val storage = FakeStorage()
        val firstOwner = Any()
        val secondOwner = Any()
        val first = PlaybackSessionHolder.acquireSleepTimer(
            owner = firstOwner,
            storage = storage,
            restoreDispatcher = Dispatchers.Unconfined,
        )
        val second = PlaybackSessionHolder.acquireSleepTimer(
            owner = secondOwner,
            storage = storage,
            restoreDispatcher = Dispatchers.Unconfined,
        )
        assertSame(first, second)
        assertEquals(1, storage.loadCount)

        first.applyTimerState(SleepTimerState(option = SleepTimerOption.END_OF_CURRENT), remainingLabel = null)
        assertTrue(second.isEndOfCurrent())
        assertEquals(SleepTimerOption.END_OF_CURRENT.name, storage.stored?.optionKey)

        PlaybackSessionHolder.releaseSleepTimer(firstOwner)
        assertTrue(second.isEndOfCurrent())
        assertEquals(SleepTimerOption.END_OF_CURRENT.name, storage.stored?.optionKey)

        PlaybackSessionHolder.releaseSleepTimer(secondOwner)
        assertFalse(second.isEndOfCurrent())
        assertNull(storage.stored)
        assertTrue(storage.clearCount >= 1)

        val third = PlaybackSessionHolder.acquireSleepTimer(
            owner = Any(),
            storage = storage,
            restoreDispatcher = Dispatchers.Unconfined,
        )
        assertNotSame(first, third)
        assertFalse(third.isEndOfCurrent())
    }

    @Test
    fun keep_session_release_preserves_coordinator_and_storage_for_next_owner() {
        val storage = FakeStorage()
        val firstOwner = Any()
        val coordinator = PlaybackSessionHolder.acquireSleepTimer(
            owner = firstOwner,
            storage = storage,
            restoreDispatcher = Dispatchers.Unconfined,
        )
        coordinator.applyTimerState(SleepTimerState(option = SleepTimerOption.END_OF_CURRENT), null)
        assertTrue(storage.stored != null)

        PlaybackSessionHolder.releaseSleepTimer(firstOwner, keepSession = true)

        assertTrue(coordinator.isEndOfCurrent())
        assertEquals(SleepTimerOption.END_OF_CURRENT.name, storage.stored?.optionKey)

        val secondOwner = Any()
        val reused = PlaybackSessionHolder.acquireSleepTimer(
            owner = secondOwner,
            storage = storage,
            restoreDispatcher = Dispatchers.Unconfined,
        )
        assertSame(coordinator, reused)
        assertEquals(1, storage.loadCount)

        PlaybackSessionHolder.releaseSleepTimer(secondOwner)
        assertFalse(reused.isEndOfCurrent())
        assertNull(storage.stored)
    }

    @Test
    fun playback_session_stopped_clears_storage_and_cancels_shared_timer() {
        val storage = FakeStorage()
        val owner = Any()
        val coordinator = PlaybackSessionHolder.acquireSleepTimer(
            owner = owner,
            storage = storage,
            restoreDispatcher = Dispatchers.Unconfined,
        )
        coordinator.applyTimerState(SleepTimerState(option = SleepTimerOption.END_OF_CURRENT), null)
        assertTrue(storage.stored != null)

        PlaybackSessionLifecycle.notifySessionStopped()

        assertNull(storage.stored)
        assertFalse(coordinator.isEndOfCurrent())
        PlaybackSessionHolder.releaseSleepTimer(owner)
        assertNull(storage.stored)
    }
}
