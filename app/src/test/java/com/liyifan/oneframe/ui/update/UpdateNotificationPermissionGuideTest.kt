/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 update.shouldShowUpdateNotificationPermissionGuide、ui/update/UpdatePrompt.kt、ui/settings/SettingsScreen.kt 与 strings_update/strings_settings 中英资源
[OUTPUT]: 导出 UpdateNotificationPermissionGuideTest（Android 13+ 未授权引导规则矩阵、更新卡与下载横幅权限引导入口/系统通知设置跳转守卫（双回退均 suppressPause=false 不抑制后台暂停）/播放与更新同权文案源码门禁、设置页通知卡文案与启动守卫源码门禁、中英文案键完备）
[POS]: test/ui/update 的通知权限引导门禁。锁定 Android 13+ 未授予 POST_NOTIFICATIONS 时设置更新卡与下载横幅提供「开启通知」入口且说明播放与更新通知同权、下载继续但通知不显示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.update.shouldShowUpdateNotificationPermissionGuide
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateNotificationPermissionGuideTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(path: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$path")
        assertTrue("找不到源码文件 $path", file.isFile)
        return KotlinSourceScanner.stripComments(file.readText(Charsets.UTF_8))
    }

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun guide_rule_only_applies_to_android13_without_permission() {
        assertFalse(shouldShowUpdateNotificationPermissionGuide(sdkInt = 26, hasPermission = false))
        assertFalse(shouldShowUpdateNotificationPermissionGuide(sdkInt = 32, hasPermission = false))
        assertTrue(shouldShowUpdateNotificationPermissionGuide(sdkInt = 33, hasPermission = false))
        assertTrue(shouldShowUpdateNotificationPermissionGuide(sdkInt = 34, hasPermission = false))
        assertFalse(shouldShowUpdateNotificationPermissionGuide(sdkInt = 33, hasPermission = true))
        assertFalse(shouldShowUpdateNotificationPermissionGuide(sdkInt = 35, hasPermission = true))
    }

    @Test
    fun update_card_and_banner_expose_guarded_open_notification_settings_entry() {
        val prompt = source("ui/update/UpdatePrompt.kt")
        assertTrue(
            "更新卡必须展示通知权限标题、同权说明与开启通知按钮",
            prompt.contains("R.string.update_notification_permission_title") &&
                prompt.contains("R.string.update_notification_permission_message") &&
                prompt.contains("R.string.update_notification_permission_action"),
        )
        assertTrue(
            "更新卡与横幅都必须按 Android 13+ 权限状态判定是否展示引导",
            Regex("""shouldShowUpdateNotificationPermissionGuide\(""").findAll(prompt).count() >= 2 &&
                prompt.contains("hasUpdateNotificationPermission(context)") &&
                prompt.contains("Manifest.permission.POST_NOTIFICATIONS") &&
                prompt.contains("LifecycleResumeEffect(context)"),
        )
        assertTrue(
            "下载中与等待 Wi-Fi 的全局横幅必须接入通知权限引导",
            prompt.contains("showNotificationPermissionHint = showNotificationPermissionHint") &&
                prompt.contains("UpdateGlobalBannerKind.DOWNLOADING") &&
                prompt.contains("UpdateGlobalBannerKind.WAITING_WIFI") &&
                prompt.contains("update_notification_permission_message"),
        )
        val openSettingsStart = prompt.indexOf("private fun openUpdateNotificationSettings(")
        assertTrue("更新权限引导缺少打开系统通知设置实现", openSettingsStart >= 0)
        val openSettingsBlock = prompt.substring(openSettingsStart)
        assertTrue(
            "打开系统通知设置必须应用内主动启动守卫并支持应用详情设置回退",
            openSettingsBlock.contains("Settings.ACTION_APP_NOTIFICATION_SETTINGS") &&
                openSettingsBlock.contains("Settings.ACTION_APPLICATION_DETAILS_SETTINGS") &&
                openSettingsBlock.contains("markAppInitiatedExternalIntent(") &&
                Regex("""launchAppInitiatedExternalActivity\(suppressPause = false\)\s*\{""")
                    .findAll(openSettingsBlock).count() == 2 &&
                !Regex("""launchAppInitiatedExternalActivity\s*\{""").containsMatchIn(openSettingsBlock) &&
                openSettingsBlock.contains("PipModeState.clearAppInitiatedActivityLaunch()"),
        )
        assertTrue(
            "权限引导入口必须绑定打开系统通知设置回调",
            prompt.contains("onClick = { openUpdateNotificationSettings(context) }"),
        )
    }

    @Test
    fun settings_notification_card_describes_shared_permission_and_uses_launch_guard() {
        val settings = source("ui/settings/SettingsScreen.kt")
        val openStart = settings.indexOf("val openNotificationSettings: () -> Unit = {")
        assertTrue("设置页缺少打开通知设置处理块", openStart >= 0)
        val openBlock = settings.substring(openStart, openStart + 1600)
        assertTrue(
            "设置页打开通知设置必须经应用内主动启动守卫并带详情设置回退",
            openBlock.contains("markAppInitiatedExternalIntent(") &&
                Regex("""launchAppInitiatedExternalActivity(?:\(suppressPause = false\))?\s*\{""")
                    .containsMatchIn(openBlock) &&
                openBlock.contains("ACTION_APP_NOTIFICATION_SETTINGS") &&
                openBlock.contains("ACTION_APPLICATION_DETAILS_SETTINGS") &&
                openBlock.contains("PipModeState.clearAppInitiatedActivityLaunch()"),
        )
        val zh = resource("values/strings_settings.xml")
        val en = resource("values-en/strings_settings.xml")
        assertTrue(
            "中文设置通知卡文案必须说明播放与更新通知共用权限及未开启不显示",
            zh.contains("播放与更新通知") && zh.contains("共用系统通知权限") && zh.contains("播放与更新通知不会显示"),
        )
        assertTrue(
            "英文设置通知卡文案必须说明共享权限与未开启不显示",
            en.contains("Playback and update notifications") &&
                en.contains("share one notification permission") &&
                en.contains("won\\'t show"),
        )
    }

    @Test
    fun notification_permission_copy_exists_in_both_locales_and_mentions_download_continues() {
        val zh = resource("values/strings_update.xml")
        val en = resource("values-en/strings_update.xml")
        assertTrue(
            "中文说明必须写明播放与更新同权、下载继续但通知不显示",
            zh.contains("播放与更新通知共用同一通知权限") &&
                zh.contains("更新仍会继续下载") &&
                zh.contains("不会显示在通知栏") &&
                zh.contains("开启通知"),
        )
        assertTrue(
            "英文说明必须写明播放与更新同权、下载继续但通知不显示",
            en.contains("Playback and update notifications share one notification permission") &&
                en.contains("Updates still download without it") &&
                en.contains("won\\'t appear in the notification shade") &&
                en.contains("Turn on notifications"),
        )
    }
}
