/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.MediaWatchStatus 与 ui.components.resolveWatchStatusBadgeStatus
[OUTPUT]: 导出 WatchStatusBadgeVisibilityTest（未看返回 null 隐藏徽标，观看中/已看完返回对应状态，零进度有播放时间按已看完判定 4 个用例）
[POS]: test/ui/components 的观看状态徽标纯逻辑单测。锁定 WatchStatusBadge 隐藏未看默认态的可测试判定，防止未看卡片重新出现视觉噪音。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.domain.MediaWatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WatchStatusBadgeVisibilityTest {
    @Test
    fun unwatched_media_hides_status_badge() {
        assertNull(resolveWatchStatusBadgeStatus(positionMs = 0L, durationMs = 600_000L))
        assertNull(
            resolveWatchStatusBadgeStatus(positionMs = -1L, durationMs = 600_000L, lastPlayedAt = 0L),
        )
    }

    @Test
    fun in_progress_media_shows_in_progress_status() {
        assertEquals(
            MediaWatchStatus.IN_PROGRESS,
            resolveWatchStatusBadgeStatus(positionMs = 60_000L, durationMs = 600_000L),
        )
    }

    @Test
    fun near_end_position_shows_watched_status() {
        assertEquals(
            MediaWatchStatus.WATCHED,
            resolveWatchStatusBadgeStatus(positionMs = 598_000L, durationMs = 600_000L),
        )
    }

    @Test
    fun zero_position_with_play_history_shows_watched_status() {
        assertEquals(
            MediaWatchStatus.WATCHED,
            resolveWatchStatusBadgeStatus(
                positionMs = 0L,
                durationMs = 600_000L,
                lastPlayedAt = 1_700_000_000_000L,
            ),
        )
    }
}
