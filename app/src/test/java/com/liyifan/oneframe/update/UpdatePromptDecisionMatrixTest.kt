/*
[INPUT]: 依赖 JUnit 4；依赖主源码 update（shouldShowPrompt、resolveSkippedVersionForCheck、shouldNotifyAvailable、shouldApplyOfflineMode、shouldWaitForWifiOnRetry、UpdateRetryNetworkAction、resolveUpdateRetryNetworkAction、resolveGlobalUpdateBanner、UpdateGlobalBannerKind、UpdateUiState、UpdateErrorKind、withUpdateError、withoutUpdateError、shouldSkipDownloadForCancelledVersion）
[OUTPUT]: 导出 UpdatePromptDecisionMatrixTest（弹窗可见性全矩阵、手动检查清除忽略与自动检查保留/清除矩阵、发现提示矩阵、全局提示条就绪/离线/错误/下载/等待 Wi-Fi/检查中/忽略/权限缺失组合矩阵、就绪+错误优先横幅、重试下载 Wi-Fi 等待判定与无网络/计费/不计费重试动作矩阵、离线模式同步条件、新版本覆盖忽略、就绪/可用忽略判定、安装权限与取消自动下载入口判定、取消自动下载后自动检查按版本跳过与手动检查解除规则及其全版本/手动状态矩阵）
[POS]: update 层更新提示与全局提示条纯决策的 JVM 单元测试矩阵，锁定忽略版本、稍后、播放页暂缓、等待 Wi-Fi、下载中、错误与就绪挂起的优先级，以及取消自动下载版本（含重启后持久化恢复）被自动检查跳过、仅手动检查或新版本解除的规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePromptDecisionMatrixTest {
    @Test
    fun prompt_visibility_matrix_covers_ready_suspended_dismissed_and_skipped_combinations() {
        val readyVersions = listOf(null, "1.2.0")
        val dismissedVersions = listOf(null, "1.2.0", "1.1.0")
        val skippedVersions = listOf(null, "1.2.0", "1.1.0")
        val suspendedValues = listOf(false, true)
        for (ready in readyVersions) {
            for (dismissed in dismissedVersions) {
                for (skipped in skippedVersions) {
                    for (suspended in suspendedValues) {
                        val expected = ready != null &&
                            !suspended &&
                            dismissed != ready &&
                            skipped != ready
                        val actual = shouldShowPrompt(
                            readyVersion = ready,
                            dismissedVersion = dismissed,
                            skippedVersion = skipped,
                            suspended = suspended,
                        )
                        assertEquals(
                            "ready=$ready dismissed=$dismissed skipped=$skipped suspended=$suspended",
                            expected,
                            actual,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun prompt_hidden_for_dismissed_or_skipped_or_suspended_but_shown_again_after_manual_unskip() {
        assertFalse(shouldShowPrompt("1.2.0", dismissedVersion = "1.2.0", skippedVersion = null, suspended = false))
        assertFalse(shouldShowPrompt("1.2.0", dismissedVersion = null, skippedVersion = "1.2.0", suspended = false))
        assertFalse(shouldShowPrompt("1.2.0", dismissedVersion = null, skippedVersion = null, suspended = true))
        assertTrue(shouldShowPrompt("1.2.0", dismissedVersion = "1.1.0", skippedVersion = "1.1.0", suspended = false))
    }

    @Test
    fun manual_check_matrix_clears_skip_and_auto_check_respects_only_same_latest_version() {
        val storedVersions = listOf(null, "1.2.0", "1.3.0")
        for (stored in storedVersions) {
            assertNull(
                resolveSkippedVersionForCheck(
                    storedSkippedVersion = stored,
                    latestVersion = "1.2.0",
                    manual = true,
                ),
            )
            val expectedAuto = if (stored == "1.2.0") "1.2.0" else null
            assertEquals(
                expectedAuto,
                resolveSkippedVersionForCheck(
                    storedSkippedVersion = stored,
                    latestVersion = "1.2.0",
                    manual = false,
                ),
            )
        }
    }

    @Test
    fun notify_available_matrix_skips_only_matching_version() {
        assertFalse(shouldNotifyAvailable(latestVersion = null, skippedVersion = null))
        assertFalse(shouldNotifyAvailable(latestVersion = null, skippedVersion = "1.2.0"))
        assertTrue(shouldNotifyAvailable(latestVersion = "1.2.0", skippedVersion = null))
        assertFalse(shouldNotifyAvailable(latestVersion = "1.2.0", skippedVersion = "1.2.0"))
        assertTrue(shouldNotifyAvailable(latestVersion = "1.3.0", skippedVersion = "1.2.0"))
        assertTrue(shouldNotifyAvailable(latestVersion = "1.2.0", skippedVersion = "1.1.0"))
    }

    @Test
    fun banner_matrix_prioritizes_offline_ready_error_downloading_waiting_and_checking() {
        val base = UpdateUiState(currentVersionName = "1.0.0", availableVersionName = "1.2.0")
        assertEquals(UpdateGlobalBannerKind.FOUND, resolveGlobalUpdateBanner(base))
        assertEquals(
            UpdateGlobalBannerKind.DOWNLOADING,
            resolveGlobalUpdateBanner(base.copy(downloading = true, downloadProgress = 0.5f)),
        )
        assertEquals(
            UpdateGlobalBannerKind.DOWNLOADING,
            resolveGlobalUpdateBanner(base.copy(downloading = true, waitingForWifi = true)),
        )
        assertEquals(
            UpdateGlobalBannerKind.WAITING_WIFI,
            resolveGlobalUpdateBanner(base.copy(waitingForWifi = true)),
        )
        assertEquals(
            UpdateGlobalBannerKind.ERROR,
            resolveGlobalUpdateBanner(
                base.withUpdateError(UpdateErrorKind.DOWNLOAD_FAILED, "failed").copy(waitingForWifi = true),
            ),
        )
        assertEquals(
            UpdateGlobalBannerKind.DOWNLOADING,
            resolveGlobalUpdateBanner(
                base.withUpdateError(UpdateErrorKind.DOWNLOAD_FAILED, "failed").copy(downloading = true),
            ),
        )
        assertNull(resolveGlobalUpdateBanner(base.copy(checking = true)))
        assertEquals(
            UpdateGlobalBannerKind.WAITING_WIFI,
            resolveGlobalUpdateBanner(base.copy(checking = true, waitingForWifi = true)),
        )
        assertNull(resolveGlobalUpdateBanner(base.copy(skippedVersion = "1.2.0")))
        assertNull(resolveGlobalUpdateBanner(base.copy(offlineMode = true)))
        assertNull(resolveGlobalUpdateBanner(UpdateUiState(currentVersionName = "1.0.0")))
    }

    @Test
    fun banner_error_clears_after_without_error_and_offline_hides_ready_banner() {
        val base = UpdateUiState(currentVersionName = "1.0.0", availableVersionName = "1.2.0")
        val failed = base.withUpdateError(UpdateErrorKind.DOWNLOAD_TIMEOUT, "timeout")
        assertEquals(UpdateGlobalBannerKind.ERROR, resolveGlobalUpdateBanner(failed))
        assertEquals(UpdateGlobalBannerKind.FOUND, resolveGlobalUpdateBanner(failed.withoutUpdateError()))

        val ready = UpdateUiState(
            currentVersionName = "1.0.0",
            availableVersionName = "1.2.0",
            readyVersionName = "1.2.0",
            readyApkPath = "/data/updates/update-1.2.0.apk",
            promptSuspended = true,
        )
        assertEquals(UpdateGlobalBannerKind.READY_SUSPENDED, resolveGlobalUpdateBanner(ready))
        assertNull(resolveGlobalUpdateBanner(ready.copy(offlineMode = true)))
    }

    @Test
    fun banner_ready_branch_handles_permission_missing_suspension_dismiss_and_skip() {
        val ready = UpdateUiState(
            currentVersionName = "1.0.0",
            availableVersionName = "1.2.0",
            readyVersionName = "1.2.0",
            readyApkPath = "/data/updates/update-1.2.0.apk",
        )
        assertNull(resolveGlobalUpdateBanner(ready))
        assertEquals(
            UpdateGlobalBannerKind.READY_SUSPENDED,
            resolveGlobalUpdateBanner(ready.copy(promptSuspended = true, needsInstallPermission = true)),
        )
        assertEquals(
            UpdateGlobalBannerKind.READY_SUSPENDED,
            resolveGlobalUpdateBanner(ready.copy(promptSuspended = true, downloading = false, waitingForWifi = true)),
        )
        assertNull(resolveGlobalUpdateBanner(ready.copy(promptSuspended = true, promptDismissed = true)))
        assertNull(resolveGlobalUpdateBanner(ready.copy(promptSuspended = true, skippedVersion = "1.2.0")))
    }

    @Test
    fun newer_release_re_enables_prompt_and_banner_after_previous_version_skipped() {
        val base = UpdateUiState(
            currentVersionName = "1.0.0",
            availableVersionName = "1.2.0",
            skippedVersion = "1.2.0",
        )
        assertNull(resolveGlobalUpdateBanner(base))
        assertFalse(shouldShowPrompt("1.2.0", dismissedVersion = null, skippedVersion = "1.2.0", suspended = false))

        val newer = base.copy(availableVersionName = "1.3.0")
        assertEquals(UpdateGlobalBannerKind.FOUND, resolveGlobalUpdateBanner(newer))
        assertTrue(shouldShowPrompt("1.3.0", dismissedVersion = null, skippedVersion = "1.2.0", suspended = false))
        assertTrue(shouldNotifyAvailable(latestVersion = "1.3.0", skippedVersion = "1.2.0"))
    }

    @Test
    fun banner_prefers_error_over_ready_state_and_ready_error_uses_install_action_data() {
        val ready = UpdateUiState(
            currentVersionName = "1.0.0",
            availableVersionName = "1.2.0",
            readyVersionName = "1.2.0",
            readyApkPath = "/data/updates/update-1.2.0.apk",
        )
        val failed = ready.withUpdateError(
            UpdateErrorKind.LAUNCH_INSTALLER_FAILED,
            "无法启动安装器",
            detail = "activity not found",
        )
        assertEquals(UpdateGlobalBannerKind.ERROR, resolveGlobalUpdateBanner(failed))
        assertEquals(
            UpdateGlobalBannerKind.ERROR,
            resolveGlobalUpdateBanner(failed.copy(promptSuspended = true)),
        )
        assertEquals(UpdateGlobalBannerKind.ERROR, resolveGlobalUpdateBanner(failed.copy(promptDismissed = true)))
        assertTrue(failed.hasError)
        assertEquals("1.2.0", failed.readyVersionName)
    }

    @Test
    fun retry_download_waits_for_wifi_when_unmetered_is_required_and_network_is_metered() {
        assertTrue(shouldWaitForWifiOnRetry(requireUnmetered = true, onUnmeteredNetwork = false))
        assertEquals(false, shouldWaitForWifiOnRetry(requireUnmetered = true, onUnmeteredNetwork = true))
        assertEquals(false, shouldWaitForWifiOnRetry(requireUnmetered = false, onUnmeteredNetwork = false))
        assertEquals(false, shouldWaitForWifiOnRetry(requireUnmetered = false, onUnmeteredNetwork = true))
    }

    @Test
    fun skipped_install_permission_and_cancel_download_rules_cover_ready_and_available_states() {
        val base = UpdateUiState(currentVersionName = "1.0.0")
        val readySkipped = base.copy(
            availableVersionName = "1.2.0",
            readyVersionName = "1.2.0",
            skippedVersion = "1.2.0",
        )
        assertTrue(isSkippedUpdate(readySkipped))
        assertTrue(
            isSkippedUpdate(
                base.copy(availableVersionName = "1.2.0", skippedVersion = "1.2.0"),
            ),
        )
        assertFalse(isSkippedUpdate(base.copy(availableVersionName = "1.3.0", skippedVersion = "1.2.0")))
        assertFalse(isSkippedUpdate(readySkipped.copy(offlineMode = true)))
        assertFalse(isSkippedUpdate(base))

        assertTrue(
            readyUpdateNeedsInstallPermission(
                base.copy(readyVersionName = "1.2.0", needsInstallPermission = true),
            ),
        )
        assertFalse(
            readyUpdateNeedsInstallPermission(
                base.copy(availableVersionName = "1.2.0", needsInstallPermission = true),
            ),
        )
        assertFalse(
            readyUpdateNeedsInstallPermission(
                base.copy(readyVersionName = "1.2.0", needsInstallPermission = false),
            ),
        )

        assertTrue(
            canCancelAutoDownload(
                base.copy(availableVersionName = "1.2.0", downloading = true),
            ),
        )
        assertFalse(
            canCancelAutoDownload(
                base.copy(availableVersionName = "1.2.0", downloading = true, offlineMode = true),
            ),
        )
        assertFalse(canCancelAutoDownload(base.copy(availableVersionName = "1.2.0")))
    }

    @Test
    fun retry_network_action_distinguishes_no_connection_from_metered_and_unmetered() {
        assertEquals(
            "无网络连接时必须先报网络错误，不得弹移动数据确认",
            UpdateRetryNetworkAction.NETWORK_UNAVAILABLE,
            resolveUpdateRetryNetworkAction(hasNetworkConnection = false, onUnmeteredNetwork = false),
        )
        assertEquals(
            "无网络连接即使被误判为不计费网络也优先报网络错误",
            UpdateRetryNetworkAction.NETWORK_UNAVAILABLE,
            resolveUpdateRetryNetworkAction(hasNetworkConnection = false, onUnmeteredNetwork = true),
        )
        assertEquals(
            "不计费网络直接重试下载",
            UpdateRetryNetworkAction.START_NOW,
            resolveUpdateRetryNetworkAction(hasNetworkConnection = true, onUnmeteredNetwork = true),
        )
        assertEquals(
            "计费网络先弹移动数据确认",
            UpdateRetryNetworkAction.CONFIRM_MOBILE_DATA,
            resolveUpdateRetryNetworkAction(hasNetworkConnection = true, onUnmeteredNetwork = false),
        )
    }

    @Test
    fun offline_mode_sync_runs_only_when_state_or_stored_value_differs() {
        assertEquals(false, shouldApplyOfflineMode(current = false, stored = false, requested = false))
        assertEquals(false, shouldApplyOfflineMode(current = true, stored = true, requested = true))
        assertTrue(shouldApplyOfflineMode(current = false, stored = false, requested = true))
        assertTrue(shouldApplyOfflineMode(current = true, stored = true, requested = false))
        assertTrue(shouldApplyOfflineMode(current = false, stored = true, requested = true))
        assertTrue(shouldApplyOfflineMode(current = true, stored = false, requested = false))
    }

    @Test
    fun cancelled_auto_download_version_is_skipped_by_auto_check_but_not_manual_check() {
        assertTrue(
            shouldSkipDownloadForCancelledVersion(
                latestVersion = "1.2.0",
                cancelledVersion = "1.2.0",
                manual = false,
            ),
        )
        assertFalse(
            "手动检查必须解除取消记录并重新入队下载",
            shouldSkipDownloadForCancelledVersion(
                latestVersion = "1.2.0",
                cancelledVersion = "1.2.0",
                manual = true,
            ),
        )
        assertFalse(
            "新版本发布后自动检查应正常下载，不再受旧取消版本影响",
            shouldSkipDownloadForCancelledVersion(
                latestVersion = "1.3.0",
                cancelledVersion = "1.2.0",
                manual = false,
            ),
        )
        assertFalse(
            shouldSkipDownloadForCancelledVersion(
                latestVersion = "1.2.0",
                cancelledVersion = null,
                manual = false,
            ),
        )
        assertFalse(
            shouldSkipDownloadForCancelledVersion(
                latestVersion = null,
                cancelledVersion = "1.2.0",
                manual = false,
            ),
        )
    }

    @Test
    fun cancelled_version_skip_matrix_covers_restart_auto_check_and_newer_release() {
        val latestVersions = listOf(null, "1.2.0", "1.3.0")
        val cancelledVersions = listOf(null, "1.2.0", "1.3.0")
        for (latest in latestVersions) {
            for (cancelled in cancelledVersions) {
                for (manual in listOf(false, true)) {
                    val expected = !manual && latest != null && latest == cancelled
                    assertEquals(
                        "latest=$latest cancelled=$cancelled manual=$manual",
                        expected,
                        shouldSkipDownloadForCancelledVersion(
                            latestVersion = latest,
                            cancelledVersion = cancelled,
                            manual = manual,
                        ),
                    )
                }
            }
        }
    }
}
