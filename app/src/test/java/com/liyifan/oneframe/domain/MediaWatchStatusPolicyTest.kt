/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（MediaWatchStatus、MediaWatchStatusPolicy）
[OUTPUT]: 导出 MediaWatchStatusPolicyTest（未看/观看中/已看完状态边界与百分比测试）
[POS]: domain 层观看状态规则测试。锁定零进度、片尾 3 秒阈值、未知时长与百分比夹取。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaWatchStatusPolicyTest {
    @Test
    fun resolves_unwatched_in_progress_and_watched_status() {
        assertEquals(MediaWatchStatus.UNWATCHED, MediaWatchStatusPolicy.status(0L, 60_000L))
        assertEquals(MediaWatchStatus.UNWATCHED, MediaWatchStatusPolicy.status(0L, 0L))
        assertEquals(MediaWatchStatus.IN_PROGRESS, MediaWatchStatusPolicy.status(30_000L, 60_000L))
        assertEquals(MediaWatchStatus.IN_PROGRESS, MediaWatchStatusPolicy.status(56_999L, 60_000L))
        assertEquals(MediaWatchStatus.WATCHED, MediaWatchStatusPolicy.status(57_000L, 60_000L))
        assertEquals(MediaWatchStatus.WATCHED, MediaWatchStatusPolicy.status(60_000L, 60_000L))
        assertEquals(MediaWatchStatus.IN_PROGRESS, MediaWatchStatusPolicy.status(10_000L, 0L))
    }

    @Test
    fun progress_percent_requires_valid_duration_and_clamps() {
        assertNull(MediaWatchStatusPolicy.progressPercent(0L, 60_000L))
        assertNull(MediaWatchStatusPolicy.progressPercent(10_000L, 0L))
        assertEquals(50, MediaWatchStatusPolicy.progressPercent(30_000L, 60_000L))
        assertEquals(100, MediaWatchStatusPolicy.progressPercent(70_000L, 60_000L))
    }
}
