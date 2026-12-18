/*
[INPUT]: 依赖 JUnit 4；依赖 data.MediaItemEntity、domain（AppSettings、MediaType、RepeatMode）与主源码 ui.player（PlayerUiState、PlayerAutoAdvanceController）
[OUTPUT]: 导出 PlayerAutoAdvanceControllerTest（后台自动连播实时状态连续推进、关闭自动连播显示结束态、单曲循环重播准备、定时播完停止不自动前进、列表循环末项回到首项、关闭自动连播仍尊重单曲循环、空队列显示结束态、链式推进中实时读取设置变化，9 个用例）
[POS]: ui/player 的后台自动连播决策器单元测试，模拟界面不重组时连续多集自动切换与引擎立即准备。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerAutoAdvanceControllerTest {
    private fun item(id: Long): MediaItemEntity = MediaItemEntity(
        id = id,
        folderId = 1L,
        uri = "content://test/$id",
        title = "第 $id 集",
        fileName = "$id.mp4",
        mediaType = MediaType.VIDEO,
        durationMs = 60_000L,
        sizeBytes = 1024L,
        relativePath = "$id.mp4",
        parentPath = "",
        addedAt = 0L,
    )

    private class Harness(
        initialItems: List<MediaItemEntity>,
        var settings: AppSettings = AppSettings(),
    ) {
        val items = initialItems
        var state = PlayerUiState(
            isLoading = false,
            item = initialItems.first(),
            siblings = initialItems,
            currentIndex = 0,
            startPositionMs = 1_000L,
            playRequestId = 0,
            repeatMode = settingsRepeatMode(initialItems),
        )
        val playedIndices = mutableListOf<Int>()
        val preparedItems = mutableListOf<Triple<Long, Long, Int>>()
        var replayCalls = mutableListOf<Boolean>()
        var endedCount = 0
        var persistedCount = 0

        val controller = PlayerAutoAdvanceController(
            currentState = { state },
            currentSettings = { settings },
            persistEndedProgress = { persistedCount++ },
            playIndex = { index ->
                playedIndices += index
                val target = state.siblings[index]
                state = state.copy(
                    item = target,
                    currentIndex = index,
                    startPositionMs = 2_000L + index,
                    playRequestId = state.playRequestId + 1,
                )
            },
            replayCurrent = { persist ->
                replayCalls += persist
                state = state.copy(
                    startPositionMs = 0L,
                    playRequestId = state.playRequestId + 1,
                )
            },
            prepareItem = { target, startPosition, requestId, _ ->
                preparedItems += Triple(target.id, startPosition, requestId)
            },
            showEnded = { endedCount++ },
        )

        companion object {
            fun settingsRepeatMode(items: List<MediaItemEntity>): RepeatMode = RepeatMode.OFF
        }

        fun setRepeatMode(mode: RepeatMode) {
            state = state.copy(repeatMode = mode)
        }
    }

    @Test
    fun background_auto_advance_chains_multiple_items_using_live_state() {
        val harness = Harness(listOf(item(1), item(2), item(3)))
        harness.controller.onPlaybackEnded(endedBySleepTimer = false)
        harness.controller.onPlaybackEnded(endedBySleepTimer = false)

        assertEquals(listOf(1, 2), harness.playedIndices)
        assertEquals(
            listOf(
                Triple(2L, 2_001L, 1),
                Triple(3L, 2_002L, 2),
            ),
            harness.preparedItems,
        )
        assertEquals(2, harness.persistedCount)
        assertEquals(0, harness.endedCount)
    }

    @Test
    fun auto_play_next_off_shows_ended_without_preparing() {
        val harness = Harness(listOf(item(1), item(2)), AppSettings(autoPlayNext = false))
        harness.controller.onPlaybackEnded(endedBySleepTimer = false)
        assertTrue(harness.playedIndices.isEmpty())
        assertTrue(harness.preparedItems.isEmpty())
        assertEquals(1, harness.endedCount)
        assertEquals(1, harness.persistedCount)
    }

    @Test
    fun repeat_one_replays_and_prepares_engine_with_incognito_flag() {
        val harness = Harness(
            listOf(item(1), item(2)),
            AppSettings(incognitoPlayback = true),
        )
        harness.setRepeatMode(RepeatMode.ONE)
        harness.controller.onPlaybackEnded(endedBySleepTimer = false)
        assertEquals(listOf(false), harness.replayCalls)
        assertEquals(listOf(Triple(1L, 0L, 1)), harness.preparedItems)
        assertFalse(harness.playedIndices.isNotEmpty())
        assertEquals(0, harness.endedCount)
    }

    @Test
    fun sleep_timer_end_of_current_stops_without_auto_advance() {
        val harness = Harness(listOf(item(1), item(2)))
        harness.controller.onPlaybackEnded(endedBySleepTimer = true)
        assertTrue(harness.playedIndices.isEmpty())
        assertTrue(harness.preparedItems.isEmpty())
        assertEquals(1, harness.endedCount)
    }

    @Test
    fun last_item_on_off_repeat_shows_ended() {
        val harness = Harness(listOf(item(1), item(2)))
        harness.controller.onPlaybackEnded(endedBySleepTimer = false)
        harness.controller.onPlaybackEnded(endedBySleepTimer = false)
        assertEquals(listOf(1), harness.playedIndices)
        assertEquals(1, harness.preparedItems.size)
        assertEquals(1, harness.endedCount)
    }

    @Test
    fun repeat_all_wraps_from_last_item_to_first() {
        val harness = Harness(listOf(item(1), item(2), item(3)))
        harness.state = harness.state.copy(item = harness.items[2], currentIndex = 2)
        harness.setRepeatMode(RepeatMode.ALL)

        harness.controller.onPlaybackEnded(endedBySleepTimer = false)

        assertEquals(listOf(0), harness.playedIndices)
        assertEquals(listOf(Triple(1L, 2_000L, 1)), harness.preparedItems)
        assertEquals(1, harness.persistedCount)
        assertEquals(0, harness.endedCount)
    }

    @Test
    fun auto_play_next_off_still_replays_when_repeat_one() {
        val harness = Harness(listOf(item(1), item(2)), AppSettings(autoPlayNext = false))
        harness.setRepeatMode(RepeatMode.ONE)

        harness.controller.onPlaybackEnded(endedBySleepTimer = false)

        assertEquals(listOf(true), harness.replayCalls)
        assertEquals(listOf(Triple(1L, 0L, 1)), harness.preparedItems)
        assertTrue(harness.playedIndices.isEmpty())
        assertEquals(0, harness.endedCount)
        assertEquals(1, harness.persistedCount)
    }

    @Test
    fun empty_or_invalid_queue_shows_ended_without_preparing() {
        val harness = Harness(listOf(item(1)))
        harness.state = harness.state.copy(item = null, siblings = emptyList(), currentIndex = 0)

        harness.controller.onPlaybackEnded(endedBySleepTimer = false)

        assertTrue(harness.playedIndices.isEmpty())
        assertTrue(harness.preparedItems.isEmpty())
        assertTrue(harness.replayCalls.isEmpty())
        assertEquals(1, harness.endedCount)
        assertEquals(1, harness.persistedCount)
    }

    @Test
    fun chained_ended_events_read_live_settings_between_advances() {
        val harness = Harness(listOf(item(1), item(2), item(3)))
        harness.controller.onPlaybackEnded(endedBySleepTimer = false)
        harness.settings = AppSettings(autoPlayNext = false)

        harness.controller.onPlaybackEnded(endedBySleepTimer = false)

        assertEquals(listOf(1), harness.playedIndices)
        assertEquals(listOf(Triple(2L, 2_001L, 1)), harness.preparedItems)
        assertEquals(1, harness.endedCount)
        assertEquals(2, harness.persistedCount)
    }
}
