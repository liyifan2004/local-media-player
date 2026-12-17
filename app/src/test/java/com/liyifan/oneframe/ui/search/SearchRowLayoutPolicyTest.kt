/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.search.shouldStackSearchRowActions
[OUTPUT]: 导出 SearchRowLayoutPolicyTest（搜索结果行紧凑阈值纯规则、搜索页安全区/等宽计数、收藏星标与成功/失败 Snackbar 及错误态统一样式源码检查 3 个用例）
[POS]: test/ui/search 的搜索布局约束测试。锁定列表容器计算紧凑标志、顶栏输入区横向安全区、结果计数等宽数字、收藏星标与 Snackbar 反馈以及错误态错误样式。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.search

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SearchRowLayoutPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    @Test
    fun row_stacks_actions_by_width_or_font_scale() {
        assertTrue(shouldStackSearchRowActions(availableWidthDp = 307.9f, fontScale = 1f))
        assertFalse(shouldStackSearchRowActions(availableWidthDp = 308f, fontScale = 1f))
        assertTrue(shouldStackSearchRowActions(availableWidthDp = 600f, fontScale = 1.3f))
        assertFalse(shouldStackSearchRowActions(availableWidthDp = 600f, fontScale = 1.2f))
    }

    @Test
    fun search_screen_top_bar_consumes_horizontal_safe_drawing_insets() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/search/SearchScreen.kt" }
        val code = KotlinSourceScanner.maskNonCode(source.readText())
        assertTrue(code.contains("WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)"))
        assertTrue(code.contains("windowInsetsPadding("))
        assertTrue(code.contains("labelSmall.tabular()"))
    }

    @Test
    fun search_results_show_favorite_star_and_screen_reports_favorite_feedback_and_error_style() {
        val sources = KotlinSourceScanner.kotlinSources(mainJavaDir).associateBy {
            KotlinSourceScanner.relativePath(it, mainJavaDir)
        }
        val results = KotlinSourceScanner.maskNonCode(sources.getValue("ui/search/SearchResults.kt").readText())
        assertTrue(
            "已收藏搜索结果行必须在标题旁显示共享 Star 图标与收藏描述",
            results.contains("imageVector = AppIcons.Star") &&
                results.contains("R.string.search_favorite_indicator") &&
                results.contains("Modifier.size(AppIconSize.s16)"),
        )
        val screen = KotlinSourceScanner.maskNonCode(sources.getValue("ui/search/SearchScreen.kt").readText())
        assertTrue(
            "收藏切换成功与失败都必须映射为 Snackbar 消息",
            screen.contains("SearchMessage.FavoriteUpdated") &&
                screen.contains("R.string.search_favorite_added_format") &&
                screen.contains("R.string.search_favorite_removed_format") &&
                screen.contains("R.string.search_favorite_update_failed"),
        )
        assertTrue(
            "搜索错误态必须统一 ErrorOutline 与 error/errorContainer EmptyState 样式",
            screen.contains("icon = AppIcons.ErrorOutline") &&
                screen.contains("iconTint = appColors.error") &&
                screen.contains("iconContainer = MaterialTheme.colorScheme.errorContainer"),
        )
    }
}
