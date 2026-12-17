/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui.search 源码
[OUTPUT]: 导出 SearchRowLayoutPolicyTest（搜索结果迁移共享 MediaListRow/MediaRowStackPolicy/HighlightedText、顶栏横向安全区与结果计数等宽数字、收藏星标与成功/失败 Snackbar 及错误态统一样式源码检查 3 个用例）
[POS]: test/ui/search 的搜索布局约束测试。锁定搜索结果复用共享无描边媒体行与共享高亮组件、顶栏输入区横向安全区、结果计数等宽数字、收藏星标与 Snackbar 反馈以及错误态错误样式。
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

    private fun codeOf(path: String): String {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
        return KotlinSourceScanner.maskNonCode(source.readText(Charsets.UTF_8))
    }

    @Test
    fun search_results_reuse_shared_media_row_stack_policy_and_highlighted_text() {
        val results = codeOf("ui/search/SearchResults.kt")
        assertTrue(
            "搜索结果必须复用共享 MediaListRow 与 MediaRowStackPolicy",
            results.contains("MediaListRow(") &&
                results.contains("MediaRowStackPolicy.shouldStackActions("),
        )
        assertTrue(
            "搜索结果必须复用共享 HighlightedText 高亮组件",
            results.contains("HighlightedText("),
        )
        assertFalse(
            "搜索结果不得再保留私有 ColorHighlightedText 或阈值副本",
            results.contains("ColorHighlightedText") ||
                results.contains("CompactRowWidthThreshold") ||
                results.contains("LargeFontScaleThreshold"),
        )
    }

    @Test
    fun search_screen_top_bar_consumes_horizontal_safe_drawing_insets() {
        val code = codeOf("ui/search/SearchScreen.kt")
        assertTrue(code.contains("WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)"))
        assertTrue(code.contains("windowInsetsPadding("))
        assertTrue(code.contains("labelSmall.tabular()"))
    }

    @Test
    fun search_results_show_favorite_star_and_screen_reports_favorite_feedback_and_error_style() {
        val results = codeOf("ui/search/SearchResults.kt")
        assertTrue(
            "已收藏搜索结果行必须在标题旁显示共享 Star 图标与收藏描述",
            results.contains("imageVector = AppIcons.Star") &&
                results.contains("R.string.search_favorite_indicator") &&
                results.contains("Modifier.size(AppIconSize.s16)"),
        )
        val screen = codeOf("ui/search/SearchScreen.kt")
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
