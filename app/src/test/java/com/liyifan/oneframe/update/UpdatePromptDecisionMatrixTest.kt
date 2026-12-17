/*
[INPUT]: 依赖 JUnit 4；依赖主源码 update（shouldShowPrompt、resolveSkippedVersionForCheck、shouldNotifyAvailable、resolveGlobalUpdateBanner、UpdateGlobalBannerKind、UpdateUiState、UpdateErrorKind、withUpdateError、withoutUpdateError）
[OUTPUT]: 导出 UpdatePromptDecisionMatrixTest（弹窗可见性全矩阵、手动检查清除忽略与自动检查保留/清除矩阵、发现提示矩阵、全局提示条就绪/离线/错误/下载/等待 Wi-Fi/检查中/忽略/权限缺失组合矩阵、新版本覆盖忽略）
[POS]: update 层更新提示与全局提示条纯决策的 JVM 单元测试矩阵，锁定忽略版本、稍后、播放页暂缓、等待 Wi-Fi、下载中、错误与就绪挂起的优先级。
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
}
