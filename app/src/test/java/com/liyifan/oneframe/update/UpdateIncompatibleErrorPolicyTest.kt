/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 update（isInstallIncompatibleErrorKind、shouldSilentlyClearDownloadError、isTransientUpdateErrorKind、shouldAutoClearUpdateError、withUpdateError、withoutSilentDownloadFailure、UpdateDownloadException、UpdateErrorKind、UpdateUiState）与 update/UpdateManager.kt 源码
[OUTPUT]: 导出 UpdateIncompatibleErrorPolicyTest（安装不兼容错误类型矩阵、后台自动下载静默清理不展示错误而手动检查给出提示、瞬时错误离开界面后自动清除而安装权限错误保留、UpdateManager 静默清理与手动提示接线源码门禁，4 个用例）
[POS]: test/update 的友好容错纯 JVM 测试。锁定签名不匹配等安装不兼容错误在自动检查/自动下载时静默清理下载状态、不写错误字段，仅在手动检查/手动更新时展示中性友好提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateIncompatibleErrorPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun signature_mismatch_is_silent_on_automatic_download_and_reported_only_manually() {
        val kind = UpdateErrorKind.SIGNATURE_MISMATCH
        assertTrue("签名不匹配必须归类为安装不兼容错误", isInstallIncompatibleErrorKind(kind))
        assertTrue(
            "后台自动检查/自动下载遇到签名不匹配必须静默清理下载状态",
            shouldSilentlyClearDownloadError(kind, manual = false),
        )
        assertFalse(
            "用户手动检查/手动更新遇到签名不匹配应展示中性友好提示",
            shouldSilentlyClearDownloadError(kind, manual = true),
        )

        val failedState = UpdateUiState(
            currentVersionName = "1.0.0",
            checking = true,
            availableVersionName = "1.2.0",
            downloading = true,
            downloadProgress = 0.6f,
            waitingForWifi = true,
        ).withUpdateError(kind, "更新包签名与应用不一致")
        val cleared = failedState.withoutSilentDownloadFailure()
        assertFalse("静默清理后不得保留任何错误标记", cleared.hasError)
        assertNull(cleared.errorMessage)
        assertNull(cleared.errorKind)
        assertNull(cleared.availableVersionName)
        assertFalse(cleared.checking)
        assertFalse(cleared.downloading)
        assertNull(cleared.downloadProgress)
        assertFalse(cleared.waitingForWifi)
    }

    @Test
    fun all_install_incompatible_kinds_are_silent_in_background_but_not_transient() {
        val incompatibleKinds = listOf(
            UpdateErrorKind.DOWNLOAD_APK_UNPARSEABLE,
            UpdateErrorKind.PACKAGE_NAME_MISMATCH,
            UpdateErrorKind.VERSION_CODE_NOT_NEWER,
            UpdateErrorKind.VERSION_NAME_MISMATCH,
            UpdateErrorKind.READ_PACKAGE_SIGNATURE_FAILED,
            UpdateErrorKind.READ_INSTALLED_SIGNATURE_FAILED,
            UpdateErrorKind.SIGNATURE_MISMATCH,
        )
        incompatibleKinds.forEach { kind ->
            assertTrue("$kind 必须归类为安装不兼容", isInstallIncompatibleErrorKind(kind))
            assertTrue("$kind 后台自动下载必须静默", shouldSilentlyClearDownloadError(kind, manual = false))
            assertFalse("$kind 手动更新不得静默", shouldSilentlyClearDownloadError(kind, manual = true))
            assertFalse("$kind 不得混入瞬时网络错误", isTransientUpdateErrorKind(kind))
            assertTrue("$kind 离开界面后提示应自动清除", shouldAutoClearUpdateError(kind))
        }
        listOf(
            UpdateErrorKind.NETWORK_UNAVAILABLE,
            UpdateErrorKind.CHECK_TIMEOUT,
            UpdateErrorKind.CONNECT_SERVER_FAILED,
            UpdateErrorKind.DOWNLOAD_FAILED,
            UpdateErrorKind.DOWNLOAD_TIMEOUT,
            UpdateErrorKind.CHECK_FAILED,
            UpdateErrorKind.DOWNLOAD_HTTP_STATUS,
        ).forEach { kind ->
            assertTrue("$kind 必须归类为瞬时错误", isTransientUpdateErrorKind(kind))
            assertTrue("$kind 离开界面后应自动清除", shouldAutoClearUpdateError(kind))
            assertFalse("$kind 不属于安装不兼容错误", isInstallIncompatibleErrorKind(kind))
            assertFalse("瞬时错误后台自动下载不得静默吞掉", shouldSilentlyClearDownloadError(kind, manual = false))
        }
        assertFalse(shouldAutoClearUpdateError(null))
        assertFalse(isInstallIncompatibleErrorKind(null))
        assertFalse(isTransientUpdateErrorKind(null))
    }

    @Test
    fun install_permission_guidance_errors_are_kept_when_leaving_update_ui() {
        listOf(
            UpdateErrorKind.OPEN_PERMISSION_SETTINGS_FAILED,
            UpdateErrorKind.GRANT_PERMISSION_MANUALLY,
            UpdateErrorKind.PREPARE_INSTALL_FILE_FAILED,
            UpdateErrorKind.LAUNCH_INSTALLER_FAILED,
            UpdateErrorKind.PACKAGE_MISSING,
            UpdateErrorKind.INVALID_PACKAGE_PATH,
        ).forEach { kind ->
            assertFalse("$kind 属于安装引导错误，离开界面后不得自动清除", shouldAutoClearUpdateError(kind))
        }
    }

    @Test
    fun update_manager_wires_silent_background_and_manual_friendly_download_failures() {
        val manager = codeOf("update/UpdateManager.kt")
        assertTrue(
            "UpdateManager 下载失败必须按手动/自动与安装不兼容类型分流",
            manager.contains("shouldSilentlyClearDownloadError(downloadKind, manual)") &&
                manager.contains("isInstallIncompatibleErrorKind(downloadKind)"),
        )
        assertTrue(
            "后台静默失败必须经 withoutSilentDownloadFailure 清理下载态与可用版本并返回 SUCCESS",
            manager.contains("_state.update { it.withoutSilentDownloadFailure() }") &&
                manager.contains("return BackgroundCheckOutcome.SUCCESS"),
        )
        assertTrue(
            "手动安装不兼容错误不得写原始异常详情",
            manager.contains("detail = null,\n                                detailKind = null"),
        )
        assertTrue(
            "UpdateManager 必须提供离开界面时的瞬时错误清理入口",
            manager.contains("fun clearTransientError()") &&
                manager.contains("shouldAutoClearUpdateError(state.errorKind)"),
        )
        assertTrue(
            "后台静默放弃的不兼容版本需在进程内抑制重复自动下载且手动检查解除",
            manager.contains("suppressedIncompatibleVersion = latest.versionName") &&
                manager.contains("suppressedIncompatibleVersion = null") &&
                manager.contains("latest.versionName == suppressedIncompatibleVersion"),
        )
        val exception = UpdateDownloadException(
            kind = UpdateErrorKind.SIGNATURE_MISMATCH,
            message = "更新包签名与应用不一致",
        )
        assertEquals(UpdateErrorKind.SIGNATURE_MISMATCH, exception.kind)
        assertFalse(shouldSilentlyClearDownloadError(exception.kind, manual = true))
    }
}
