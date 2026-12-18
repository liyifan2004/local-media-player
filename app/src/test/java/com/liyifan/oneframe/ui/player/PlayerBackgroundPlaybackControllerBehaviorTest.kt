/*
[INPUT]: 依赖 JUnit 4、Media3 Player/MediaItem、testing（FakePlayerBackend、makeMediaItem）、domain（AppSettings、SleepTimerOption、SleepTimerState、RepeatMode）、同包（PlayerBackgroundPlaybackController、PlayerUiState、PlayerSleepTimerCoordinator、SleepTimerStorage、StoredSleepTimer）与主源码 util.AppLog
[OUTPUT]: 导出 PlayerBackgroundPlaybackControllerBehaviorTest（前台处理器优先于睡眠定时与自动连播、END_OF_CURRENT 停止先写 endedBySleepTimer 再暂停且不连播、非活跃或媒体不匹配时静默且 release 移除监听、自动连播准备下一条并仅成功时标记 handled、incognito 不落盘结束进度，5 个用例）
[POS]: test/ui/player 的后台播放结束协调器行为单测。用 Proxy Player 替身与真实睡眠定时协调器驱动控制器，锁定播完事件归属、睡眠定时停止顺序、防误连播与请求处理标记。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.RepeatMode
import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.testing.FakePlayerBackend
import com.liyifan.oneframe.testing.makeMediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlayerBackgroundPlaybackControllerBehaviorTest {
    private class FakeStorage(var stored: StoredSleepTimer? = null) : SleepTimerStorage {
        override fun load(): StoredSleepTimer? = stored

        override fun save(optionKey: String?, wallDeadlineMs: Long?, customMinutes: Int?) {
            stored = StoredSleepTimer(optionKey, wallDeadlineMs, customMinutes)
        }

        override fun clear() {
            stored = null
        }
    }

    private fun item(id: Long): MediaItemEntity = makeMediaItem(
        id = id,
        folderId = 1L,
        title = "第 $id 集",
        relativePath = "ep$id.mp4",
        durationMs = 60_000L,
    )

    private fun state(
        items: List<MediaItemEntity>,
        index: Int = 0,
        requestId: Int = 1,
    ): PlayerUiState = PlayerUiState(
        isLoading = false,
        item = items.getOrNull(index),
        siblings = items,
        currentIndex = index,
        startPositionMs = 1_500L,
        playRequestId = requestId,
        repeatMode = RepeatMode.OFF,
    )

    private fun endOfCurrentTimer(): Pair<PlayerSleepTimerCoordinator, CoroutineScope> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val coordinator = PlayerSleepTimerCoordinator(
            storage = FakeStorage(),
            scope = scope,
            nowElapsedRealtime = { 1_000L },
            nowWall = { 2_000L },
            restoreDispatcher = Dispatchers.Unconfined,
        )
        coordinator.applyTimerState(
            SleepTimerState(option = SleepTimerOption.END_OF_CURRENT),
            remainingLabel = null,
        )
        return coordinator to scope
    }

    private fun triggerEnded(backend: FakePlayerBackend) {
        backend.listeners.toList().forEach { listener ->
            listener.onPlaybackStateChanged(Player.STATE_ENDED)
        }
    }

    @Test
    fun foreground_handler_takes_priority_over_sleep_timer_and_auto_advance() {
        val backend = FakePlayerBackend()
        val (sleepTimer, timerScope) = endOfCurrentTimer()
        val items = listOf(item(1L), item(2L))
        val events = mutableListOf<String>()
        var preparedCount = 0
        var persistedCount = 0
        val controller = PlayerBackgroundPlaybackController(
            player = backend.player,
            currentSettings = { AppSettings() },
            prepareNextItem = { _, _, _ ->
                preparedCount++
                true
            },
            currentState = { state(items) },
            persistEndedProgress = { _, _ -> persistedCount++ },
            playIndex = { events += "playIndex:$it" },
            replayCurrent = { events += "replay:$it" },
            markPlayRequestHandled = { events += "handled:$it" },
            sleepTimer = sleepTimer,
            markEndedBySleepTimer = { events += "sleepEnd" },
            isActivePlaybackScreen = { true },
            hasOtherActivePlaybackScreen = { false },
        )
        try {
            controller.setForegroundEndHandler { events += "foreground" }

            triggerEnded(backend)

            assertEquals(listOf("foreground"), events)
            assertEquals(0, preparedCount)
            assertEquals(0, persistedCount)
            assertTrue("前台处理器处理后不得消费睡眠定时", sleepTimer.isEndOfCurrent())
            assertFalse(backend.invocations.contains("pause"))
        } finally {
            controller.release()
            sleepTimer.clear()
            timerScope.cancel()
        }
    }

    @Test
    fun end_of_current_marks_sleep_timer_before_pause_and_skips_auto_advance() {
        val backend = FakePlayerBackend()
        val (sleepTimer, timerScope) = endOfCurrentTimer()
        val items = listOf(item(1L), item(2L))
        val events = mutableListOf<String>()
        backend.onInvocation = { name -> if (name == "pause") events += "pause" }
        var preparedCount = 0
        var persistedCount = 0
        val controller = PlayerBackgroundPlaybackController(
            player = backend.player,
            currentSettings = { AppSettings() },
            prepareNextItem = { _, _, _ ->
                preparedCount++
                true
            },
            currentState = { state(items) },
            persistEndedProgress = { _, _ -> persistedCount++ },
            playIndex = { events += "playIndex:$it" },
            replayCurrent = { events += "replay:$it" },
            markPlayRequestHandled = { events += "handled:$it" },
            sleepTimer = sleepTimer,
            markEndedBySleepTimer = { events += "markEnded" },
            isActivePlaybackScreen = { true },
            hasOtherActivePlaybackScreen = { false },
        )
        try {
            triggerEnded(backend)

            assertEquals(listOf("markEnded", "pause"), events)
            assertFalse("END_OF_CURRENT 停止必须消费睡眠定时", sleepTimer.isEndOfCurrent())
            assertEquals(0, preparedCount)
            assertEquals(0, persistedCount)
        } finally {
            controller.release()
            sleepTimer.clear()
            timerScope.cancel()
        }
    }

    @Test
    fun inactive_other_screen_ignores_event_and_release_removes_listener() {
        val backend = FakePlayerBackend()
        val items = listOf(item(1L), item(2L))
        var isActive = false
        var hasOtherActive = true
        var persistedCount = 0
        var foregroundCount = 0
        val controller = PlayerBackgroundPlaybackController(
            player = backend.player,
            currentSettings = { AppSettings() },
            prepareNextItem = { _, _, _ -> true },
            currentState = { state(items) },
            persistEndedProgress = { _, _ -> persistedCount++ },
            playIndex = {},
            replayCurrent = {},
            markPlayRequestHandled = {},
            isActivePlaybackScreen = { isActive },
            hasOtherActivePlaybackScreen = { hasOtherActive },
        )
        controller.setForegroundEndHandler { foregroundCount++ }

        triggerEnded(backend)
        assertEquals(0, foregroundCount)
        assertEquals(0, persistedCount)

        hasOtherActive = false
        isActive = true
        triggerEnded(backend)
        assertEquals(1, foregroundCount)
        assertEquals(0, persistedCount)

        controller.release()
        assertTrue(backend.listeners.isEmpty())
        assertTrue(backend.invocations.contains("removeListener"))
    }

    @Test
    fun background_auto_advance_uses_media_id_attribution_and_marks_handled_only_on_success() {
        val backend = FakePlayerBackend().apply { durationMs = 0L }
        val items = listOf(item(1L), item(2L))
        var current = state(items, index = 0, requestId = 1)
        var persisted = mutableListOf<Pair<Long, Long>>()
        val preparedIds = mutableListOf<Long>()
        val handledRequests = mutableListOf<Int>()
        var prepareSucceeds = true
        val controller = PlayerBackgroundPlaybackController(
            player = backend.player,
            currentSettings = { AppSettings() },
            prepareNextItem = { item, _, _ ->
                preparedIds += item.id
                prepareSucceeds
            },
            currentState = { current },
            persistEndedProgress = { item, durationMs -> persisted += item.id to durationMs },
            playIndex = { index ->
                current = current.copy(
                    item = current.siblings[index],
                    currentIndex = index,
                    startPositionMs = 2_000L + index,
                    playRequestId = current.playRequestId + 1,
                )
            },
            replayCurrent = {},
            markPlayRequestHandled = { requestId -> handledRequests += requestId },
            isActivePlaybackScreen = { false },
            hasOtherActivePlaybackScreen = { false },
        )
        try {
            backend.currentMediaItem = MediaItem.Builder().setMediaId("2").build()
            triggerEnded(backend)
            assertTrue("事件媒体 id 不匹配时不得处理", persisted.isEmpty())
            assertTrue(preparedIds.isEmpty())

            backend.currentMediaItem = MediaItem.Builder().setMediaId("1").build()
            triggerEnded(backend)
            assertEquals(listOf(1L to 60_000L), persisted)
            assertEquals(listOf(2L), preparedIds)
            assertEquals(listOf(2), handledRequests)
            assertEquals(2L, current.item!!.id)

            current = state(items, index = 0, requestId = 5)
            prepareSucceeds = false
            triggerEnded(backend)
            assertEquals(listOf(2L, 2L), preparedIds)
            assertEquals("准备失败不得标记已处理", listOf(2), handledRequests)
            assertEquals(2, persisted.size)
            assertEquals(6, current.playRequestId)
        } finally {
            controller.release()
        }
    }

    @Test
    fun non_ended_state_is_ignored_and_incognito_skips_ended_progress_persist() {
        val backend = FakePlayerBackend()
        val items = listOf(item(1L))
        var settings = AppSettings(incognitoPlayback = true)
        var persistedCount = 0
        var preparedCount = 0
        val controller = PlayerBackgroundPlaybackController(
            player = backend.player,
            currentSettings = { settings },
            prepareNextItem = { _, _, _ ->
                preparedCount++
                true
            },
            currentState = { state(items) },
            persistEndedProgress = { _, _ -> persistedCount++ },
            playIndex = {},
            replayCurrent = {},
            markPlayRequestHandled = {},
            isActivePlaybackScreen = { true },
            hasOtherActivePlaybackScreen = { false },
        )
        try {
            backend.listeners.forEach { listener ->
                listener.onPlaybackStateChanged(Player.STATE_READY)
                listener.onPlaybackStateChanged(Player.STATE_BUFFERING)
            }
            assertEquals(0, persistedCount)
            assertEquals(0, preparedCount)

            triggerEnded(backend)
            assertEquals("无痕播放不得持久化结束进度", 0, persistedCount)
            assertEquals("单条目队列播完不得准备下一条", 0, preparedCount)

            settings = AppSettings(incognitoPlayback = false)
            triggerEnded(backend)
            assertEquals(1, persistedCount)
        } finally {
            controller.release()
        }
    }
}
