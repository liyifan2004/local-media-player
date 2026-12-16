/*
[INPUT]: 依赖 JUnit 4 与同主源码包 domain.PlaybackResumePolicy
[OUTPUT]: 导出 PlaybackResumePolicyTest（续播起点与进度落盘规则测试）
[POS]: domain 层的单元测试。锁定「无进度从头播、临近片尾从头播、中间进度精确续播」三条行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackResumePolicyTest {
    @Test
    fun startPosition_returnsZeroWhenNoSavedProgress() {
        assertEquals(0L, PlaybackResumePolicy.startPositionMs(0L, 120_000L))
    }

    @Test
    fun startPosition_resumesFromSavedProgressInTheMiddle() {
        assertEquals(42_000L, PlaybackResumePolicy.startPositionMs(42_000L, 120_000L))
    }

    @Test
    fun startPosition_restartsWhenSavedProgressIsNearTheEnd() {
        assertEquals(0L, PlaybackResumePolicy.startPositionMs(118_000L, 120_000L))
        assertEquals(0L, PlaybackResumePolicy.startPositionMs(119_999L, 120_000L))
    }

    @Test
    fun startPosition_keepsProgressJustBeforeTheEndThreshold() {
        assertEquals(116_999L, PlaybackResumePolicy.startPositionMs(116_999L, 120_000L))
    }

    @Test
    fun startPosition_handlesUnknownDurationByKeepingPositiveProgress() {
        assertEquals(42_000L, PlaybackResumePolicy.startPositionMs(42_000L, 0L))
    }

    @Test
    fun persistablePosition_clampsNegativeValuesToZero() {
        assertEquals(0L, PlaybackResumePolicy.persistablePositionMs(-500L, 120_000L))
    }

    @Test
    fun persistablePosition_resetsNearEndToZero() {
        assertEquals(0L, PlaybackResumePolicy.persistablePositionMs(118_000L, 120_000L))
        assertEquals(0L, PlaybackResumePolicy.persistablePositionMs(120_000L, 120_000L))
    }

    @Test
    fun persistablePosition_keepsMiddleProgress() {
        assertEquals(42_000L, PlaybackResumePolicy.persistablePositionMs(42_000L, 120_000L))
    }
}
