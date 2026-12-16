/*
[INPUT]: 依赖 JUnit 4 与同主源码包 domain.PlaybackQueuePolicy、domain.RepeatMode
[OUTPUT]: 导出 PlaybackQueuePolicyTest（手动/自动下一首、上一首、循环模式、越界与中文标签共 16 个用例，以及 resolveEndAction 播完自动下一集开关在 OFF/ALL/ONE、单条目与越界下的动作判定）
[POS]: domain 层的单元测试。锁定播放队列在 OFF/ALL/ONE 三种循环模式下手动与自动切换的目标索引、播完结束动作与边界行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackQueuePolicyTest {
    @Test
    fun next_userInitiated_advancesToFollowingItem() {
        assertEquals(2, PlaybackQueuePolicy.resolveNextIndex(1, 4, RepeatMode.OFF, userInitiated = true))
        assertEquals(2, PlaybackQueuePolicy.resolveNextIndex(1, 4, RepeatMode.ALL, userInitiated = true))
        assertEquals(2, PlaybackQueuePolicy.resolveNextIndex(1, 4, RepeatMode.ONE, userInitiated = true))
    }

    @Test
    fun next_userInitiated_atLastItem_onlyAllWrapsToStart() {
        assertNull(PlaybackQueuePolicy.resolveNextIndex(2, 3, RepeatMode.OFF, userInitiated = true))
        assertNull(PlaybackQueuePolicy.resolveNextIndex(2, 3, RepeatMode.ONE, userInitiated = true))
        assertEquals(0, PlaybackQueuePolicy.resolveNextIndex(2, 3, RepeatMode.ALL, userInitiated = true))
    }

    @Test
    fun next_userInitiated_singleItem_wrapsOnlyInAll() {
        assertNull(PlaybackQueuePolicy.resolveNextIndex(0, 1, RepeatMode.OFF, userInitiated = true))
        assertNull(PlaybackQueuePolicy.resolveNextIndex(0, 1, RepeatMode.ONE, userInitiated = true))
        assertEquals(0, PlaybackQueuePolicy.resolveNextIndex(0, 1, RepeatMode.ALL, userInitiated = true))
    }

    @Test
    fun next_auto_offAdvancesAndStopsAtLastItem() {
        assertEquals(1, PlaybackQueuePolicy.resolveNextIndex(0, 3, RepeatMode.OFF, userInitiated = false))
        assertEquals(2, PlaybackQueuePolicy.resolveNextIndex(1, 3, RepeatMode.OFF, userInitiated = false))
        assertNull(PlaybackQueuePolicy.resolveNextIndex(2, 3, RepeatMode.OFF, userInitiated = false))
    }

    @Test
    fun next_auto_allWrapsAroundQueue() {
        assertEquals(1, PlaybackQueuePolicy.resolveNextIndex(0, 3, RepeatMode.ALL, userInitiated = false))
        assertEquals(0, PlaybackQueuePolicy.resolveNextIndex(2, 3, RepeatMode.ALL, userInitiated = false))
        assertEquals(0, PlaybackQueuePolicy.resolveNextIndex(0, 1, RepeatMode.ALL, userInitiated = false))
    }

    @Test
    fun next_auto_oneRepeatsCurrentItem() {
        assertEquals(1, PlaybackQueuePolicy.resolveNextIndex(1, 3, RepeatMode.ONE, userInitiated = false))
        assertEquals(2, PlaybackQueuePolicy.resolveNextIndex(2, 3, RepeatMode.ONE, userInitiated = false))
        assertEquals(0, PlaybackQueuePolicy.resolveNextIndex(0, 1, RepeatMode.ONE, userInitiated = false))
    }

    @Test
    fun next_emptyQueueReturnsNull() {
        assertNull(PlaybackQueuePolicy.resolveNextIndex(0, 0, RepeatMode.OFF, userInitiated = false))
        assertNull(PlaybackQueuePolicy.resolveNextIndex(0, 0, RepeatMode.ALL, userInitiated = true))
        assertNull(PlaybackQueuePolicy.resolveNextIndex(0, 0, RepeatMode.ONE, userInitiated = false))
    }

    @Test
    fun next_outOfRangeCurrentIndexReturnsNull() {
        assertNull(PlaybackQueuePolicy.resolveNextIndex(-1, 3, RepeatMode.ALL, userInitiated = true))
        assertNull(PlaybackQueuePolicy.resolveNextIndex(3, 3, RepeatMode.ALL, userInitiated = false))
        assertNull(PlaybackQueuePolicy.resolveNextIndex(5, 3, RepeatMode.ONE, userInitiated = true))
    }

    @Test
    fun previous_middleItemReturnsPrecedingIndex() {
        assertEquals(1, PlaybackQueuePolicy.resolvePreviousIndex(2, 4, RepeatMode.OFF))
        assertEquals(1, PlaybackQueuePolicy.resolvePreviousIndex(2, 4, RepeatMode.ALL))
        assertEquals(1, PlaybackQueuePolicy.resolvePreviousIndex(2, 4, RepeatMode.ONE))
    }

    @Test
    fun previous_atFirstItem_onlyAllWrapsToLast() {
        assertNull(PlaybackQueuePolicy.resolvePreviousIndex(0, 3, RepeatMode.OFF))
        assertNull(PlaybackQueuePolicy.resolvePreviousIndex(0, 3, RepeatMode.ONE))
        assertEquals(2, PlaybackQueuePolicy.resolvePreviousIndex(0, 3, RepeatMode.ALL))
    }

    @Test
    fun previous_singleItemAtFirst_wrapsOnlyInAll() {
        assertNull(PlaybackQueuePolicy.resolvePreviousIndex(0, 1, RepeatMode.OFF))
        assertNull(PlaybackQueuePolicy.resolvePreviousIndex(0, 1, RepeatMode.ONE))
        assertEquals(0, PlaybackQueuePolicy.resolvePreviousIndex(0, 1, RepeatMode.ALL))
    }

    @Test
    fun previous_emptyQueueReturnsNull() {
        assertNull(PlaybackQueuePolicy.resolvePreviousIndex(0, 0, RepeatMode.ALL))
        assertNull(PlaybackQueuePolicy.resolvePreviousIndex(-1, 0, RepeatMode.OFF))
    }

    @Test
    fun previous_outOfRangeCurrentIndexReturnsNull() {
        assertNull(PlaybackQueuePolicy.resolvePreviousIndex(-1, 3, RepeatMode.ALL))
        assertNull(PlaybackQueuePolicy.resolvePreviousIndex(3, 3, RepeatMode.OFF))
        assertNull(PlaybackQueuePolicy.resolvePreviousIndex(9, 2, RepeatMode.ONE))
    }

    @Test
    fun next_userInitiated_doesNotRepeatCurrentInOneMode() {
        assertEquals(1, PlaybackQueuePolicy.resolveNextIndex(0, 2, RepeatMode.ONE, userInitiated = true))
        assertNull(PlaybackQueuePolicy.resolveNextIndex(1, 2, RepeatMode.ONE, userInitiated = true))
    }

    @Test
    fun repeatMode_hasExpectedChineseLabels() {
        assertEquals("关闭循环", RepeatMode.OFF.labelZh)
        assertEquals("列表循环", RepeatMode.ALL.labelZh)
        assertEquals("单曲循环", RepeatMode.ONE.labelZh)
        assertEquals(listOf(RepeatMode.OFF, RepeatMode.ALL, RepeatMode.ONE), RepeatMode.entries)
    }

    @Test
    fun previous_oneModeStillMovesToPrecedingItem() {
        assertEquals(0, PlaybackQueuePolicy.resolvePreviousIndex(1, 2, RepeatMode.ONE))
        assertNull(PlaybackQueuePolicy.resolvePreviousIndex(0, 2, RepeatMode.ONE))
    }

    @Test
    fun endAction_autoPlayNextTrue_keepsOriginalQueueBehavior() {
        assertEquals(
            PlaybackEndAction.ADVANCE,
            PlaybackQueuePolicy.resolveEndAction(1, 3, RepeatMode.OFF, autoPlayNext = true),
        )
        assertEquals(
            PlaybackEndAction.SHOW_ENDED,
            PlaybackQueuePolicy.resolveEndAction(2, 3, RepeatMode.OFF, autoPlayNext = true),
        )
        assertEquals(
            PlaybackEndAction.ADVANCE,
            PlaybackQueuePolicy.resolveEndAction(1, 3, RepeatMode.ALL, autoPlayNext = true),
        )
        assertEquals(
            PlaybackEndAction.ADVANCE,
            PlaybackQueuePolicy.resolveEndAction(2, 3, RepeatMode.ALL, autoPlayNext = true),
        )
        assertEquals(
            PlaybackEndAction.REPLAY_CURRENT,
            PlaybackQueuePolicy.resolveEndAction(0, 1, RepeatMode.ALL, autoPlayNext = true),
        )
        assertEquals(
            PlaybackEndAction.REPLAY_CURRENT,
            PlaybackQueuePolicy.resolveEndAction(1, 3, RepeatMode.ONE, autoPlayNext = true),
        )
    }

    @Test
    fun endAction_autoPlayNextFalse_stopsOffAndAllButReplaysOne() {
        RepeatMode.entries.forEach { mode ->
            val expected = if (mode == RepeatMode.ONE) {
                PlaybackEndAction.REPLAY_CURRENT
            } else {
                PlaybackEndAction.SHOW_ENDED
            }
            assertEquals(expected, PlaybackQueuePolicy.resolveEndAction(0, 3, mode, autoPlayNext = false))
            assertEquals(expected, PlaybackQueuePolicy.resolveEndAction(1, 3, mode, autoPlayNext = false))
            assertEquals(expected, PlaybackQueuePolicy.resolveEndAction(2, 3, mode, autoPlayNext = false))
            assertEquals(expected, PlaybackQueuePolicy.resolveEndAction(0, 1, mode, autoPlayNext = false))
        }
    }

    @Test
    fun endAction_invalidQueueOrIndexAlwaysShowsEnded() {
        RepeatMode.entries.forEach { mode ->
            listOf(true, false).forEach { autoPlayNext ->
                assertEquals(
                    PlaybackEndAction.SHOW_ENDED,
                    PlaybackQueuePolicy.resolveEndAction(0, 0, mode, autoPlayNext),
                )
                assertEquals(
                    PlaybackEndAction.SHOW_ENDED,
                    PlaybackQueuePolicy.resolveEndAction(0, -1, mode, autoPlayNext),
                )
                assertEquals(
                    PlaybackEndAction.SHOW_ENDED,
                    PlaybackQueuePolicy.resolveEndAction(-1, 3, mode, autoPlayNext),
                )
                assertEquals(
                    PlaybackEndAction.SHOW_ENDED,
                    PlaybackQueuePolicy.resolveEndAction(3, 3, mode, autoPlayNext),
                )
            }
        }
    }
}
