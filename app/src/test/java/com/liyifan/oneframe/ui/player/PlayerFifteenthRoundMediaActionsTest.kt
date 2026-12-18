/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test.testing.KotlinSourceScanner；依赖主源码 ui.player.PipModeState 与 playback.AppInitiatedActivityLaunchState；读取主源码 ui/player、playback/PlaybackEngine.kt 与 playback 包源码
[OUTPUT]: 导出 PlayerFifteenthRoundMediaActionsTest（分享/外部打开挂起函数与协程调用且无 runBlocking 门禁、后台暂停跳过应用内主动启动外部 Activity 抑制状态与跨包共享门禁、playback 不反向依赖 ui 门禁）
[POS]: test/ui/player 的第十五轮复验结构门禁。锁定主线程不阻塞的 file:// MediaStore 转换、应用内主动启动外部 Activity 不误暂停播放，以及抑制状态单一真相。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.playback.AppInitiatedActivityLaunchState
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerFifteenthRoundMediaActionsTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(relativePath: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码：$relativePath", file.isFile)
        return file.readText(Charsets.UTF_8)
    }

    private fun source(relativePath: String): String =
        KotlinSourceScanner.maskNonCode(rawSource(relativePath))

    @Test
    fun share_and_open_file_actions_are_suspend_and_callbacks_launch_coroutines() {
        val actions = source("ui/player/PlayerMediaFileActions.kt")
        val rawActions = rawSource("ui/player/PlayerMediaFileActions.kt")
        assertFalse("PlayerMediaFileActions 不得使用 runBlocking", actions.contains("runBlocking"))
        assertTrue(
            "分享与外部打开必须为 suspend 函数并在 IO 上下文完成 file:// 转换",
            actions.contains("internal suspend fun launchShareMediaFile(") &&
                actions.contains("internal suspend fun launchOpenMediaExternally(") &&
                actions.contains("withContext(Dispatchers.IO) { resolveFileUriAsContentUriOnIo(context, uri) }") &&
                rawActions.contains("MediaStore.MediaColumns.DISPLAY_NAME") &&
                rawActions.contains("MediaStore.MediaColumns.RELATIVE_PATH"),
        )
        val callbacks = source("ui/player/PlayerScreenMediaCallbacks.kt")
        assertFalse("PlayerScreenMediaCallbacks 不得使用 runBlocking", callbacks.contains("runBlocking"))
        val captureShareBlock = callbacks
            .substringAfter("internal fun shareCapturedImage(")
            .substringBefore("internal fun sharePlaybackPosition(")
        assertTrue(
            "shareCapturedImage 必须经协程调用挂起函数 launchShareMediaFile",
            captureShareBlock.contains(".launch {") &&
                captureShareBlock.contains("launchShareMediaFile("),
        )
        val shareFileBlock = callbacks
            .substringAfter("internal fun shareMediaFile(")
            .substringBefore("internal fun openMediaExternally(")
        assertTrue(
            "shareMediaFile 必须在 scope.launch 内调用挂起函数 launchShareMediaFile",
            shareFileBlock.contains("scope.launch {") &&
                shareFileBlock.contains("launchShareMediaFile("),
        )
        val openBlock = callbacks
            .substringAfter("internal fun openMediaExternally(")
            .substringBefore("private fun resolveMediaMimeType(")
        assertTrue(
            "openMediaExternally 必须在 scope.launch 内调用挂起函数 launchOpenMediaExternally",
            openBlock.contains("scope.launch {") &&
                openBlock.contains("launchOpenMediaExternally("),
        )
    }

    @Test
    fun background_pause_skips_app_initiated_activity_launch_and_shares_single_state() {
        val engine = source("playback/PlaybackEngine.kt")
        assertTrue(
            "PlaybackEngine 后台暂停判定必须消费短窗口应用内主动启动暂停抑制状态",
            engine.contains("shouldPauseOnActivityStop(") &&
                engine.contains("AppInitiatedActivityLaunchState.consumeForPauseSuppression()") &&
                engine.contains("isAppInitiatedActivityLaunch = isAppInitiatedActivityLaunch"),
        )
        val pipState = source("ui/player/PipModeState.kt")
        assertTrue(
            "PipModeState 抑制标记必须与 playback 共享状态同步并透传暂停抑制开关",
            pipState.contains("AppInitiatedActivityLaunchState.mark(suppressPause = pauseSuppression)") &&
                pipState.contains("AppInitiatedActivityLaunchState.clear()") &&
                pipState.contains("fun markAppInitiatedActivityLaunch(pauseSuppression: Boolean = true)") &&
                pipState.contains("fun isAppInitiatedActivityLaunchMarked(): Boolean = AppInitiatedActivityLaunchState.isMarked()"),
        )
        PipModeState.clearAppInitiatedActivityLaunch()
        assertFalse(AppInitiatedActivityLaunchState.isMarked())
        try {
            PipModeState.markAppInitiatedActivityLaunch()
            assertTrue(PipModeState.isAppInitiatedActivityLaunchMarked())
            assertTrue(AppInitiatedActivityLaunchState.isMarked())
            assertTrue(PipModeState.appInitiatedActivityLaunchMarked.value)
        } finally {
            PipModeState.clearAppInitiatedActivityLaunch()
        }
        assertFalse(PipModeState.isAppInitiatedActivityLaunchMarked())
        assertFalse(AppInitiatedActivityLaunchState.isMarked())
        assertFalse(PipModeState.appInitiatedActivityLaunchMarked.value)
    }

    @Test
    fun playback_package_does_not_depend_on_ui_package() {
        val violations = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .filter { KotlinSourceScanner.relativePath(it, mainJavaDir).startsWith("playback/") }
            .filter { file ->
                val masked = KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
                masked.contains("import com.liyifan.oneframe.ui.") ||
                    masked.contains("com.liyifan.oneframe.ui.player.")
            }
            .map { KotlinSourceScanner.relativePath(it, mainJavaDir) }
        assertTrue(
            "playback 包不得反向依赖 ui 包：$violations",
            violations.isEmpty(),
        )
    }
}
