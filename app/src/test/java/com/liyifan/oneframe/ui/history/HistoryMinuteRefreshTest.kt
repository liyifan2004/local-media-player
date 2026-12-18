/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.history（historyMinuteWaitMs、shouldRefreshHistoryMinute、HISTORY_MINUTE_MS、HISTORY_MINUTE_MIN_WAIT_MS）；读取 ui/history/HistoryScreen.kt
[OUTPUT]: 导出 HistoryMinuteRefreshTest（下一整分钟等待与最低等待纯规则、仅跨分钟触发刷新纯规则、HistoryList 定时器生命周期感知且 entries 变化不重置源码门禁，3 个用例）
[POS]: test/ui/history 的整分钟刷新回归门禁。锁定跨午夜日期分组时间基准不随 entries 变化重置，并在后台停止、前台恢复时立即校准。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryMinuteRefreshTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun wait_for_next_minute_respects_minute_boundary_and_minimum_delay() {
        assertEquals(60_000L, HISTORY_MINUTE_MS)
        assertEquals(1_000L, HISTORY_MINUTE_MIN_WAIT_MS)
        assertEquals(60_000L, historyMinuteWaitMs(0L))
        assertEquals(60_000L, historyMinuteWaitMs(60_000L))
        assertEquals(59_999L, historyMinuteWaitMs(60_001L))
        assertEquals(1_000L, historyMinuteWaitMs(59_999L))
        assertEquals(1_000L, historyMinuteWaitMs(-1L))
    }

    @Test
    fun refresh_triggers_only_when_minute_bucket_changes() {
        assertFalse(shouldRefreshHistoryMinute(previousMs = 0L, currentMs = 59_999L))
        assertTrue(shouldRefreshHistoryMinute(previousMs = 59_999L, currentMs = 60_000L))
        assertTrue(shouldRefreshHistoryMinute(previousMs = 3_599_999L, currentMs = 3_600_000L))
        assertFalse(shouldRefreshHistoryMinute(previousMs = 60_000L, currentMs = 60_000L))
    }

    @Test
    fun history_list_minute_ticker_is_lifecycle_aware_and_entries_changes_do_not_reset_now() {
        val code = codeOf("ui/history/HistoryScreen.kt")
        assertTrue(
            "定时刷新必须经 LocalLifecycleOwner 与 repeatOnLifecycle(STARTED) 绑定生命周期",
            code.contains("LocalLifecycleOwner.current") &&
                code.contains("lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED)"),
        )
        assertTrue(
            "定时器必须以生命周期为 LaunchedEffect 键并使用整分钟规则",
            code.contains("LaunchedEffect(lifecycleOwner)") &&
                code.contains("historyMinuteWaitMs(System.currentTimeMillis())") &&
                code.contains("shouldRefreshHistoryMinute(nowMs, current)"),
        )
        assertTrue(
            "nowMs 不得以 entries 为 remember 键，entries 变化不重置时间基准",
            code.contains("var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }") &&
                !code.contains("remember(entries) { mutableLongStateOf"),
        )
        assertFalse("定时刷新不得再以 entries 重启 LaunchedEffect", code.contains("LaunchedEffect(entries)"))
    }
}
