/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 update/UpdateInstallCoordinator.kt、ui/update/UpdatePrompt.kt 与 ui/player/AppInitiatedActivityLaunch.kt
[OUTPUT]: 导出 UpdateInstallLaunchGuardTest（更新安装权限设置与安装器启动统一经 markAppInitiatedExternalIntent 与 launchAppInitiatedExternalActivity(suppressPause = false) 单向守卫（仅抑制自动画中画不抑制后台暂停）、失败回调仍保留错误详情，UpdatePrompt 通知设置与应用详情回退两处单向外部跳转传 suppressPause=false 不抑制后台暂停，2 个用例）
[POS]: test/ui/update 的更新安装启动平台门禁。锁定 API 26-30 下更新相关外部 Activity 启动不会误触发自动画中画，安装权限设置/安装器与更新提示系统设置双回退等单向跳转均显式 suppressPause=false 不抑制后台暂停。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateInstallLaunchGuardTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    private fun codeOf(path: String): String = KotlinSourceScanner.maskNonCode(source(path))

    @Test
    fun install_permission_and_installer_launches_use_app_initiated_activity_guard() {
        val coordinator = codeOf("update/UpdateInstallCoordinator.kt")
        assertTrue(
            "安装权限设置与安装器启动必须叠加 NO_USER_ACTION 并显式传 suppressPause = false 标记单向外部启动",
            coordinator.contains("markAppInitiatedExternalIntent(") &&
                coordinator.contains("launchAppInitiatedExternalActivity(suppressPause = false) {") &&
                coordinator.contains("appContext.startActivity(preparedIntent)"),
        )
        assertFalse(
            "安装权限设置与安装器启动不得使用默认 suppressPause = true 的重载",
            Regex("""launchAppInitiatedExternalActivity\s*\{""").containsMatchIn(coordinator),
        )
        assertFalse(
            "安装启动失败不得回退为裸 runCatching { appContext.startActivity }",
            Regex("""runCatching\s*\{\s*appContext\.startActivity""").containsMatchIn(coordinator),
        )
        assertTrue(
            "打开权限设置与启动安装器两处都经统一守卫且保留失败错误回调",
            Regex("""launchExternalActivity\(""").findAll(coordinator).count() >= 3 &&
                coordinator.contains("OPEN_PERMISSION_SETTINGS_FAILED") &&
                coordinator.contains("LAUNCH_INSTALLER_FAILED"),
        )
        val guard = source("ui/player/AppInitiatedActivityLaunch.kt")
        assertTrue(
            "既有应用内主动启动守卫负责叠加 FLAG_ACTIVITY_NO_USER_ACTION 与 PiP 抑制标记",
            guard.contains("internal fun markAppInitiatedExternalIntent") &&
                guard.contains("internal fun launchAppInitiatedExternalActivity") &&
                guard.contains("FLAG_ACTIVITY_NO_USER_ACTION") &&
                guard.contains("PipModeState.markAppInitiatedActivityLaunch()"),
        )
        val prompt = codeOf("ui/update/UpdatePrompt.kt")
        assertTrue(
            "更新横幅的就绪与错误操作仍统一委托 UpdateManager.startInstall 进入守卫链路",
            prompt.contains("onInstall = updateManager::startInstall"),
        )
    }

    @Test
    fun update_prompt_one_way_settings_jumps_do_not_suppress_background_pause() {
        val prompt = codeOf("ui/update/UpdatePrompt.kt")
        val start = prompt.indexOf("private fun openUpdateNotificationSettings(")
        assertTrue("更新提示缺少打开系统通知设置实现", start >= 0)
        val block = prompt.substring(start)
        assertTrue(
            "通知设置与应用详情回退两处单向跳转必须显式传 suppressPause = false，仅抑制自动画中画不抑制后台暂停",
            Regex("""launchAppInitiatedExternalActivity\(suppressPause = false\)\s*\{""")
                .findAll(block).count() == 2,
        )
        assertFalse(
            "单向外部跳转不得使用默认 suppressPause = true 的重载",
            Regex("""launchAppInitiatedExternalActivity\s*\{""").containsMatchIn(block),
        )
        assertTrue(
            "系统设置跳转仍保留 markAppInitiatedExternalIntent 与双回退失败清理",
            block.contains("markAppInitiatedExternalIntent(") &&
                block.contains("Settings.ACTION_APP_NOTIFICATION_SETTINGS") &&
                block.contains("Settings.ACTION_APPLICATION_DETAILS_SETTINGS") &&
                block.contains("PipModeState.clearAppInitiatedActivityLaunch()"),
        )
    }
}
