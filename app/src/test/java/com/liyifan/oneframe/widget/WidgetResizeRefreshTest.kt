/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 widget.WidgetPolicy.isCompactWidgetHeight 与 widget/ContinueWatchingWidgetProvider.kt 源码
[OUTPUT]: 导出 WidgetResizeRefreshTest（挂件紧凑高度纯规则边界、onAppWidgetOptionsChanged 读取新 options 后 goAsync + 超时保护刷新对应实例源码门禁，2 个用例）
[POS]: test/widget 的挂件尺寸调整刷新门禁。锁定调整大小后按新 options 重绘 compact 布局与更新时间，且刷新仍受 goAsync 与 8 秒超时保护。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.widget

import com.liyifan.oneframe.domain.WidgetPolicy
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetResizeRefreshTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun providerCode(): String {
        val file = File(
            mainJavaDir,
            "com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt",
        )
        assertTrue("找不到 ContinueWatchingWidgetProvider.kt", file.isFile)
        return KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Test
    fun compact_height_rule_treats_missing_regular_and_compact_sizes() {
        assertFalse("options 缺失高度 0 按常规布局", WidgetPolicy.isCompactWidgetHeight(0))
        assertFalse("负高度按常规布局", WidgetPolicy.isCompactWidgetHeight(-4))
        assertTrue("1dp 属于紧凑布局", WidgetPolicy.isCompactWidgetHeight(1))
        assertTrue("119dp 仍属紧凑布局", WidgetPolicy.isCompactWidgetHeight(119))
        assertFalse("120dp 及以上为常规布局并显示更新时间", WidgetPolicy.isCompactWidgetHeight(120))
        assertFalse(WidgetPolicy.isCompactWidgetHeight(240))
    }

    @Test
    fun options_changed_reads_new_options_and_refreshes_that_widget_with_go_async_timeout() {
        val code = providerCode()
        val optionsStart = code.indexOf("override fun onAppWidgetOptionsChanged(")
        val refreshStart = code.indexOf("private fun launchWidgetRefresh(")
        val launchEnd = code.indexOf("override fun onDeleted(", refreshStart)
        assertTrue(
            "必须覆写 onAppWidgetOptionsChanged 且位于 launchWidgetRefresh 之前",
            optionsStart >= 0 && refreshStart > optionsStart && launchEnd > refreshStart,
        )
        val optionsChanged = code.substring(optionsStart, refreshStart)
        assertTrue(
            "尺寸变化回调必须读取系统传入的新 options 最小高度",
            optionsChanged.contains("newOptions: Bundle") &&
                optionsChanged.contains("newOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)") &&
                optionsChanged.contains("compactOverrides = mapOf(appWidgetId to WidgetPolicy.isCompactWidgetHeight(minHeightDp))"),
        )
        assertTrue(
            "尺寸变化只刷新对应实例",
            optionsChanged.contains("appWidgetIds = intArrayOf(appWidgetId)") &&
                optionsChanged.contains("launchWidgetRefresh("),
        )
        val launch = code.substring(refreshStart, launchEnd)
        assertTrue(
            "实例刷新必须 goAsync 并在 workScope 协程内带 8 秒超时执行",
            launch.contains("goAsync()") &&
                launch.contains("workScope.launch") &&
                launch.contains("withTimeoutOrNull(WORK_TIMEOUT_MS)") &&
                launch.contains("finally {\n                pendingResult.finish()\n            }"),
        )
        assertTrue(
            "刷新必须优先使用新 options 推导的 compact，并让 compact 参与去重签名与视图构建",
            launch.contains("val compact = compactOverrides[appWidgetId]") &&
                launch.contains("?: isCompactWidget(appWidgetManager, appWidgetId)") &&
                launch.contains("snapshotSignature(") &&
                launch.contains("compact = compact,") &&
                launch.contains("appLanguage = appLanguage,") &&
                launch.contains("compact = compact,") &&
                launch.contains("appWidgetManager.updateAppWidget(appWidgetId, views)"),
        )
    }
}
