/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.player（shouldMarkBackgroundPlaybackNotificationPrompt、BackgroundPlaybackNotificationPrompt）并读取 widget/ContinueWatchingWidgetProvider.kt、system/PlaybackTileService.kt、MainActivity.kt 与 ui/player/PlayerNotificationPermission.kt
[OUTPUT]: 导出 BackgroundPlaybackNotificationPromptTest（后台播放通知权限置位纯规则、进程级标记消费、持久化待引导键经 DeferredSharedPreferences/IO 写入与消费/响应后清除、挂件/磁贴/MainActivity 接线与复用既有弹窗文案源码门禁，5 个用例）
[POS]: test/ui/player 的后台播放通知权限引导纯规则与接线门禁。锁定 Android 13+ 未授权才置位、待引导标记持久化到 SharedPreferences 并在 MainActivity 前台恢复消费或用户响应后清除、挂件与磁贴启动播放前置位且不新建第二套文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundPlaybackNotificationPromptTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    @Test
    fun shouldMark_onlyBelowAndroid13To35WhenPermissionMissing() {
        val sdkLevels = listOf(26, 32, POST_NOTIFICATIONS_MIN_SDK, 34, 35)
        for (sdkInt in sdkLevels) {
            for (hasPermission in listOf(false, true)) {
                val expected = sdkInt >= POST_NOTIFICATIONS_MIN_SDK && !hasPermission
                assertTrue(
                    "shouldMarkBackgroundPlaybackNotificationPrompt($sdkInt, $hasPermission)",
                    shouldMarkBackgroundPlaybackNotificationPrompt(sdkInt, hasPermission) == expected,
                )
            }
        }
        assertFalse(shouldMarkBackgroundPlaybackNotificationPrompt(32, false))
        assertFalse(shouldMarkBackgroundPlaybackNotificationPrompt(33, true))
        assertTrue(shouldMarkBackgroundPlaybackNotificationPrompt(33, false))
        assertTrue(shouldMarkBackgroundPlaybackNotificationPrompt(35, false))
    }

    @Test
    fun backgroundPromptMarker_consumesOnce() {
        BackgroundPlaybackNotificationPrompt.resetForTest()
        assertFalse(BackgroundPlaybackNotificationPrompt.consume())
        BackgroundPlaybackNotificationPrompt.mark()
        assertTrue(BackgroundPlaybackNotificationPrompt.consume())
        assertFalse("一次性标记消费后不得重复展示", BackgroundPlaybackNotificationPrompt.consume())
    }

    @Test
    fun widget_tile_and_main_activity_wire_background_prompt_without_changing_playback() {
        val widget = KotlinSourceScanner.maskNonCode(source("widget/ContinueWatchingWidgetProvider.kt"))
        val tile = KotlinSourceScanner.maskNonCode(source("system/PlaybackTileService.kt"))
        val main = KotlinSourceScanner.maskNonCode(source("MainActivity.kt"))
        assertTrue(
            "挂件 PLAY_CURRENT 与 PLAY_TARGET 启动播放前都必须检查并置位一次性标记",
            Regex("""BackgroundPlaybackNotificationPrompt\.markIfNeeded\(context\)""")
                .findAll(widget).count() >= 2,
        )
        assertTrue(
            "挂件置位必须位于播放服务启动之前",
            widget.indexOf("BackgroundPlaybackNotificationPrompt.markIfNeeded(context)") in
                0 until widget.indexOf("PlaybackService.ensureRunning(context)"),
        )
        assertTrue(
            "快速设置磁贴继续播放前必须检查并置位一次性标记",
            tile.contains("BackgroundPlaybackNotificationPrompt.markIfNeeded(this)") &&
                tile.indexOf("BackgroundPlaybackNotificationPrompt.markIfNeeded(this)") in
                0 until tile.indexOf("PlaybackService.ensureRunning(this)"),
        )
        assertTrue(
            "MainActivity 根组合挂载一次性后台通知权限引导宿主",
            main.contains("BackgroundPlaybackNotificationPromptEffect(") &&
                main.contains("context = this@MainActivity") &&
                main.contains("isInPip = isInPip"),
        )
    }

    @Test
    fun background_prompt_reuses_existing_dialog_copy_and_permission_flow() {
        val notification = KotlinSourceScanner.maskNonCode(
            source("ui/player/PlayerNotificationPermission.kt"),
        )
        val effectStart = notification.indexOf("fun BackgroundPlaybackNotificationPromptEffect(")
        val dialogStart = notification.indexOf("internal fun PlayerNotificationPermissionDialog(")
        assertTrue("应找到后台引导宿主与既有弹窗定义", effectStart >= 0 && dialogStart > effectStart)
        val effect = notification.substring(effectStart, dialogStart)
        assertTrue(
            "后台引导经前台恢复生命周期消费进程内与持久化标记并调用共享规则",
            effect.contains("LifecycleResumeEffect(") &&
                effect.contains("BackgroundPlaybackNotificationPrompt.consumePersisted(context)") &&
                effect.contains("shouldShowRationale(") &&
                effect.contains("shouldRequestPermissionOnAllow("),
        )
        assertTrue(
            "后台引导复用既有通知权限弹窗与系统权限请求守卫",
            effect.contains("PlayerNotificationPermissionDialog(") &&
                effect.contains("AppInitiatedRequestPermissionContract") &&
                effect.contains("launchAppInitiatedExternalActivity"),
        )
        assertTrue(
            "进程级互斥确保主界面与播放页不同时展示两套通知引导",
            notification.contains("NotificationPermissionRationaleClaim.tryClaim()") &&
                notification.contains("NotificationPermissionRationaleClaim.release()"),
        )
        val dialog = notification.substring(dialogStart)
        assertTrue(
            "弹窗继续使用既有 player_notification_* 文案资源",
            dialog.contains("R.string.player_notification_rationale_title") &&
                dialog.contains("R.string.player_notification_rationale_message"),
        )
        assertTrue(
            "进程级标记提供权限检查置位入口且不触碰磁盘",
            notification.contains("fun markIfNeeded(context: Context)") &&
                notification.contains("shouldMarkBackgroundPlaybackNotificationPrompt("),
        )
    }

    @Test
    fun background_prompt_marker_persists_with_deferred_prefs_and_clears_on_response() {
        val notification = KotlinSourceScanner.maskNonCode(
            source("ui/player/PlayerNotificationPermission.kt"),
        )
        val rawNotification = KotlinSourceScanner.stripComments(
            source("ui/player/PlayerNotificationPermission.kt"),
        )
        assertTrue(
            "待引导标记持久化到 SharedPreferences 并复用延迟偏好封装与 IO 写盘",
            notification.contains("internal class BackgroundPlaybackPromptStore(") &&
                notification.contains("DeferredSharedPreferences(") &&
                notification.contains("SharedPreferencesNotificationPermissionStore.PREFERENCES_NAME") &&
                notification.contains("persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)") &&
                notification.contains("persistMutex = Mutex()") &&
                notification.contains("suspend fun consumePersisted(context: Context): Boolean") &&
                notification.contains("withContext(Dispatchers.IO)") &&
                notification.contains("editor.commit()"),
        )
        assertTrue(
            "持久化键为后台通知引导待展示标记",
            rawNotification.contains(
                "const val KEY_PENDING_BACKGROUND_PROMPT: String = \"background_playback_prompt_pending\"",
            ),
        )
        assertTrue(
            "消费或用户响应后清除进程内与持久化待引导标记",
            notification.contains("suspend fun consumePersisted") &&
                Regex("""store\.setPending\(false\)""").containsMatchIn(notification) &&
                notification.contains("fun clear(context: Context)") &&
                notification.contains("BackgroundPlaybackNotificationPrompt.clear(context)") &&
                Regex("""markPromptedForBackground\(context, store\)[\s\S]*?BackgroundPlaybackNotificationPrompt\.clear\(context\)""")
                    .containsMatchIn(notification),
        )
        assertTrue(
            "进程回收后前台恢复仍按通知权限缺失展示且保持进程级互斥",
            notification.contains("LifecycleResumeEffect(") &&
                notification.contains("consumePersisted(context)") &&
                notification.contains("hasNotificationPermission(context)") &&
                notification.contains("shouldShowRationale(") &&
                notification.contains("NotificationPermissionRationaleClaim.tryClaim()"),
        )
        val main = KotlinSourceScanner.maskNonCode(source("MainActivity.kt"))
        assertTrue(
            "MainActivity 继续挂载前台恢复通知权限引导宿主",
            main.contains("BackgroundPlaybackNotificationPromptEffect(") &&
                main.contains("context = this@MainActivity"),
        )
    }
}
