/*
[INPUT]: 依赖 JUnit 4；依赖主源码 update.UpdatePromptPolicy（shouldShowPrompt、shouldNotifyAvailable、shouldKeepPromptDismissed、DISMISS_REMIND_INTERVAL_MS）、update.UpdateDownloader.shouldReportProgress、update.UpdateErrorKind/UpdateUiState/withUpdateError/withoutUpdateError 与 ui.update.updateErrorResourceId
[OUTPUT]: 导出 UpdatePromptPolicyTest（更新弹窗可见性、版本忽略与发现新版本提示规则）、UpdateDownloaderProgressTest（下载进度回调节流规则）、UpdateErrorKindTest（错误类型资源映射与状态字段写入清除规则）与 UpdateDismissReminderTest（稍后提醒间隔与边界规则）
[POS]: update 层更新体验策略与错误模型纯函数测试。锁定忽略版本永久不自动弹窗、新版本出现后忽略失效、稍后 24 小时提醒边界、进度回调节流阈值、27 种错误类型一一映射独立资源以及结构化错误字段与兼容文案同步写入清空。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import com.liyifan.oneframe.ui.update.updateErrorResourceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePromptPolicyTest {
    @Test
    fun no_ready_version_never_shows_prompt() {
        assertFalse(
            shouldShowPrompt(
                readyVersion = null,
                dismissedVersion = null,
                skippedVersion = null,
                suspended = false,
            ),
        )
    }

    @Test
    fun ready_version_without_dismiss_or_skip_shows_prompt() {
        assertTrue(
            shouldShowPrompt(
                readyVersion = "0.4.5",
                dismissedVersion = null,
                skippedVersion = null,
                suspended = false,
            ),
        )
    }

    @Test
    fun suspended_playback_hides_prompt() {
        assertFalse(
            shouldShowPrompt(
                readyVersion = "0.4.5",
                dismissedVersion = null,
                skippedVersion = null,
                suspended = true,
            ),
        )
    }

    @Test
    fun dismissed_same_version_hides_prompt_other_version_shows() {
        assertFalse(
            shouldShowPrompt(
                readyVersion = "0.4.5",
                dismissedVersion = "0.4.5",
                skippedVersion = null,
                suspended = false,
            ),
        )
        assertTrue(
            shouldShowPrompt(
                readyVersion = "0.4.6",
                dismissedVersion = "0.4.5",
                skippedVersion = null,
                suspended = false,
            ),
        )
    }

    @Test
    fun skipped_same_version_hides_prompt_permanently() {
        assertFalse(
            shouldShowPrompt(
                readyVersion = "0.4.5",
                dismissedVersion = null,
                skippedVersion = "0.4.5",
                suspended = false,
            ),
        )
        assertFalse(
            shouldShowPrompt(
                readyVersion = "0.4.5",
                dismissedVersion = null,
                skippedVersion = "0.4.5",
                suspended = false,
            ),
        )
    }

    @Test
    fun skipped_old_version_does_not_hide_new_version() {
        assertTrue(
            shouldShowPrompt(
                readyVersion = "0.4.6",
                dismissedVersion = null,
                skippedVersion = "0.4.5",
                suspended = false,
            ),
        )
    }

    @Test
    fun notify_available_respects_skipped_version() {
        assertFalse(shouldNotifyAvailable(latestVersion = null, skippedVersion = null))
        assertTrue(shouldNotifyAvailable(latestVersion = "0.4.5", skippedVersion = null))
        assertFalse(shouldNotifyAvailable(latestVersion = "0.4.5", skippedVersion = "0.4.5"))
        assertTrue(shouldNotifyAvailable(latestVersion = "0.4.6", skippedVersion = "0.4.5"))
    }
}

class UpdateDownloaderProgressTest {
    @Test
    fun progress_callback_throttled_below_time_and_bytes_threshold() {
        assertFalse(
            UpdateDownloader.shouldReportProgress(
                downloadedBytes = 32L * 1024L,
                lastReportedBytes = 0L,
                elapsedSinceLastReportMs = 50L,
            ),
        )
    }

    @Test
    fun progress_callback_reports_on_time_or_bytes_threshold() {
        assertTrue(
            UpdateDownloader.shouldReportProgress(
                downloadedBytes = 16L * 1024L,
                lastReportedBytes = 0L,
                elapsedSinceLastReportMs = 100L,
            ),
        )
        assertTrue(
            UpdateDownloader.shouldReportProgress(
                downloadedBytes = 64L * 1024L,
                lastReportedBytes = 0L,
                elapsedSinceLastReportMs = 10L,
            ),
        )
    }
}

class UpdateGlobalBannerPolicyTest {
    @Test
    fun global_banner_shows_found_downloading_waiting_and_error_states() {
        val base = UpdateUiState(currentVersionName = "1.0.0", availableVersionName = "1.2.0")
        assertEquals(UpdateGlobalBannerKind.FOUND, resolveGlobalUpdateBanner(base))
        assertEquals(
            UpdateGlobalBannerKind.DOWNLOADING,
            resolveGlobalUpdateBanner(base.copy(downloading = true, downloadProgress = 0.4f)),
        )
        assertEquals(
            UpdateGlobalBannerKind.WAITING_WIFI,
            resolveGlobalUpdateBanner(base.copy(waitingForWifi = true)),
        )
        assertEquals(
            UpdateGlobalBannerKind.ERROR,
            resolveGlobalUpdateBanner(
                base.withUpdateError(UpdateErrorKind.DOWNLOAD_TIMEOUT, "timeout"),
            ),
        )
    }

    @Test
    fun global_banner_handles_ready_suspended_and_hides_when_dialog_visible() {
        val ready = UpdateUiState(
            currentVersionName = "1.0.0",
            availableVersionName = "1.2.0",
            readyVersionName = "1.2.0",
            promptSuspended = true,
        )
        assertEquals(UpdateGlobalBannerKind.READY_SUSPENDED, resolveGlobalUpdateBanner(ready))
        assertNull(resolveGlobalUpdateBanner(ready.copy(promptSuspended = false)))
        assertNull(resolveGlobalUpdateBanner(ready.copy(promptDismissed = true)))
        assertNull(resolveGlobalUpdateBanner(ready.copy(skippedVersion = "1.2.0")))
    }

    @Test
    fun global_banner_hides_for_offline_skipped_checking_and_idle() {
        val base = UpdateUiState(currentVersionName = "1.0.0", availableVersionName = "1.2.0")
        assertNull(resolveGlobalUpdateBanner(UpdateUiState(currentVersionName = "1.0.0")))
        assertNull(resolveGlobalUpdateBanner(base.copy(offlineMode = true)))
        assertNull(resolveGlobalUpdateBanner(base.copy(skippedVersion = "1.2.0")))
        assertNull(resolveGlobalUpdateBanner(base.copy(checking = true)))
    }
}

class UpdateContentRangeParseTest {
    @Test
    fun parses_total_bytes_from_content_range() {
        assertEquals(1000L, UpdateDownloader.parseContentRangeTotal("bytes 100-999/1000"))
        assertEquals(12_406_690L, UpdateDownloader.parseContentRangeTotal("bytes 0-12406689/12406690"))
        assertNull(UpdateDownloader.parseContentRangeTotal("bytes 0-99/*"))
        assertNull(UpdateDownloader.parseContentRangeTotal("bytes 0-99/abc"))
        assertNull(UpdateDownloader.parseContentRangeTotal(null))
    }
}

class UpdateErrorKindTest {
    @Test
    fun every_error_kind_maps_to_a_distinct_string_resource() {
        val kinds = UpdateErrorKind.entries
        assertEquals(27, kinds.size)
        val resourceIds = kinds.map { updateErrorResourceId(it) }
        assertTrue(resourceIds.all { it != 0 })
        assertEquals(kinds.size, resourceIds.toSet().size)
    }

    @Test
    fun with_update_error_sets_all_fields_and_clear_resets_them() {
        val initial = UpdateUiState(currentVersionName = "1.0.0")
        assertFalse(initial.hasError)
        val failed = initial.withUpdateError(
            kind = UpdateErrorKind.DOWNLOAD_FAILED,
            message = "下载更新失败：下载服务器返回 HTTP 404",
            detail = "404",
            detailKind = UpdateErrorKind.DOWNLOAD_HTTP_STATUS,
        )
        assertEquals("下载更新失败：下载服务器返回 HTTP 404", failed.errorMessage)
        assertEquals(UpdateErrorKind.DOWNLOAD_FAILED, failed.errorKind)
        assertEquals("404", failed.errorDetail)
        assertEquals(UpdateErrorKind.DOWNLOAD_HTTP_STATUS, failed.errorDetailKind)
        assertTrue(failed.hasError)
        val cleared = failed.withoutUpdateError()
        assertNull(cleared.errorMessage)
        assertNull(cleared.errorKind)
        assertNull(cleared.errorDetail)
        assertNull(cleared.errorDetailKind)
        assertFalse(cleared.hasError)
    }
}

class UpdateDismissReminderTest {
    @Test
    fun dismissal_remains_active_within_interval() {
        val start = 1_000_000L
        assertTrue(shouldKeepPromptDismissed(start, start))
        assertTrue(
            shouldKeepPromptDismissed(
                dismissedAtMs = start,
                nowMs = start + DISMISS_REMIND_INTERVAL_MS - 1L,
            ),
        )
    }

    @Test
    fun dismissal_expires_at_interval_boundary_and_after() {
        val start = 1_000_000L
        assertFalse(shouldKeepPromptDismissed(start, start + DISMISS_REMIND_INTERVAL_MS))
        assertFalse(shouldKeepPromptDismissed(start, start + DISMISS_REMIND_INTERVAL_MS + 5_000L))
    }

    @Test
    fun legacy_missing_timestamp_or_clock_rollback_boundary() {
        assertTrue(shouldKeepPromptDismissed(null, 5_000L))
        assertTrue(shouldKeepPromptDismissed(0L, 5_000L))
        assertTrue(shouldKeepPromptDismissed(1_000L, 5_000L, intervalMs = 0L))
        assertFalse(shouldKeepPromptDismissed(10_000L, 5_000L))
    }
}
