/*
[INPUT]: 依赖 JUnit 4 与同主源码包 domain.PlaybackResumePolicy
[OUTPUT]: 导出 PlaybackResumePolicyTest（续播起点含回退、进度落盘规则与 5 秒落盘节流测试）
[POS]: domain 层的单元测试。锁定「无进度从头播、临近片尾从头播、中间进度精确续播、续播向前回退且不低于 0、首次播放与已看完不应用回退」与播放中 5 秒节流落盘。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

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
    fun startPosition_rewindsSavedProgressByRewindMs() {
        assertEquals(37_000L, PlaybackResumePolicy.startPositionMs(42_000L, 120_000L, 5_000L))
        assertEquals(39_000L, PlaybackResumePolicy.startPositionMs(42_000L, 120_000L, 3_000L))
        assertEquals(32_000L, PlaybackResumePolicy.startPositionMs(42_000L, 120_000L, 10_000L))
    }

    @Test
    fun startPosition_clampsRewriteResultToZero() {
        assertEquals(0L, PlaybackResumePolicy.startPositionMs(2_000L, 120_000L, 5_000L))
        assertEquals(0L, PlaybackResumePolicy.startPositionMs(42_000L, 120_000L, 42_000L))
    }

    @Test
    fun startPosition_doesNotApplyRewindWithoutSavedProgress() {
        assertEquals(0L, PlaybackResumePolicy.startPositionMs(0L, 120_000L, 10_000L))
        assertEquals(0L, PlaybackResumePolicy.startPositionMs(-1_000L, 120_000L, 10_000L))
    }

    @Test
    fun startPosition_doesNotApplyRewindWhenFinishedNearTheEnd() {
        assertEquals(0L, PlaybackResumePolicy.startPositionMs(118_000L, 120_000L, 10_000L))
        assertEquals(0L, PlaybackResumePolicy.startPositionMs(119_999L, 120_000L, 10_000L))
    }

    @Test
    fun startPosition_appliesRewindWhenDurationIsUnknown() {
        assertEquals(32_000L, PlaybackResumePolicy.startPositionMs(42_000L, 0L, 10_000L))
    }

    @Test
    fun startPosition_treatsNegativeRewindAsNoRewind() {
        assertEquals(42_000L, PlaybackResumePolicy.startPositionMs(42_000L, 120_000L, -5_000L))
        assertEquals(42_000L, PlaybackResumePolicy.startPositionMs(42_000L, 120_000L, 0L))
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


    @Test
    fun shouldPersist_throttles_to_five_seconds_while_playing() {
        assertEquals(false, PlaybackResumePolicy.shouldPersist(4_999L, 0L, isPlaying = true))
        assertEquals(true, PlaybackResumePolicy.shouldPersist(5_000L, 0L, isPlaying = true))
        assertEquals(false, PlaybackResumePolicy.shouldPersist(9_999L, 5_000L, isPlaying = true))
        assertEquals(true, PlaybackResumePolicy.shouldPersist(10_000L, 5_000L, isPlaying = true))
        assertEquals(false, PlaybackResumePolicy.shouldPersist(60_000L, 0L, isPlaying = false))
        assertEquals(5_000L, PlaybackResumePolicy.SAVE_INTERVAL_MS)
    }

    @Test
    fun shouldPersistImmediately_requires_internal_media_known_duration_and_visible_mode() {
        assertEquals(true, PlaybackResumePolicy.shouldPersistImmediately(42L, 120_000L, isIncognito = false))
        assertEquals(false, PlaybackResumePolicy.shouldPersistImmediately(null, 120_000L, isIncognito = false))
        assertEquals(false, PlaybackResumePolicy.shouldPersistImmediately(0L, 120_000L, isIncognito = false))
        assertEquals(false, PlaybackResumePolicy.shouldPersistImmediately(-1L, 120_000L, isIncognito = false))
        assertEquals(false, PlaybackResumePolicy.shouldPersistImmediately(42L, 0L, isIncognito = false))
        assertEquals(false, PlaybackResumePolicy.shouldPersistImmediately(42L, -1L, isIncognito = false))
        assertEquals(false, PlaybackResumePolicy.shouldPersistImmediately(42L, 120_000L, isIncognito = true))
    }
}
