/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取主源码 widget/ContinueWatchingWidgetProvider.kt
[OUTPUT]: 导出 ContinueWatchingWidgetAsyncGateTest（广播令牌校验移入 goAsync IO 协程并 finally finish、挂件播放设置读取下沉 IO、移除主线程 mainScope 2 个用例）
[POS]: test/widget 的挂件冷启动主线程 IO 源码门禁。防止冷启动广播回调在主线程读取私有令牌 SharedPreferences 或读取设置仓库。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.widget

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContinueWatchingWidgetAsyncGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun widgetCode(): String {
        val file = File(
            mainJavaDir,
            "com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt",
        )
        assertTrue("找不到 ContinueWatchingWidgetProvider.kt", file.isFile)
        return KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Test
    fun toggle_broadcast_reads_token_in_go_async_io_coroutine_and_finishes_in_finally() {
        val code = widgetCode()
        val onReceiveStart = code.indexOf("override fun onReceive(")
        val performToggleStart = code.indexOf("private suspend fun performToggle(")
        assertTrue("应找到 onReceive 与 performToggle", onReceiveStart >= 0 && performToggleStart > onReceiveStart)
        val onReceive = code.substring(onReceiveStart, performToggleStart)
        assertTrue(
            "ACTION_TOGGLE_PLAYBACK 必须在 onReceive 内调用 goAsync",
            onReceive.contains("goAsync()"),
        )
        assertTrue(
            "令牌校验必须在 workScope.launch IO 协程内读取 toggleToken",
            onReceive.contains("workScope.launch") && onReceive.contains("val expectedToken = toggleToken(appContext)"),
        )
        assertTrue(
            "无论成功或异常必须在 finally 中调用 pendingResult.finish()",
            onReceive.contains("finally {") && onReceive.contains("pendingResult.finish()"),
        )
        assertTrue(
            "令牌不匹配时记录日志后直接返回",
            onReceive.contains("intent.getStringExtra(EXTRA_TOGGLE_TOKEN) != expectedToken") &&
                onReceive.contains("return@launch"),
        )
        assertFalse("不得保留主线程 mainScope 处理挂件广播", code.contains("mainScope"))
    }

    @Test
    fun playback_settings_are_read_on_io_and_player_actions_stay_on_main() {
        val code = widgetCode()
        val performToggleStart = code.indexOf("private suspend fun performToggle(")
        val performToggleEnd = code.indexOf("private suspend fun isTargetAccessible(", performToggleStart)
        val performToggle = code.substring(performToggleStart, performToggleEnd)
        assertTrue(
            "performToggle 必须在 Dispatchers.IO 读取挂件播放设置，不得在主线程读偏好",
            performToggle.contains("withContext(Dispatchers.IO)") &&
                performToggle.contains("readWidgetPlaybackSettings(context)"),
        )
        val onReceiveStart = code.indexOf("override fun onReceive(")
        val onReceive = code.substring(onReceiveStart, performToggleStart)
        assertTrue(
            "Player 相关切换必须在主线程执行以遵守 ExoPlayer 线程访问约束",
            onReceive.contains("withContext(Dispatchers.Main.immediate)") &&
                onReceive.contains("performToggle(appContext)"),
        )
    }
}
