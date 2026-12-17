/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.search.shouldStackSearchRowActions
[OUTPUT]: 导出 SearchRowLayoutPolicyTest（搜索结果行紧凑阈值纯规则与搜索页安全区/等宽计数源码检查 3 个用例）
[POS]: test/ui/search 的搜索布局约束测试。锁定列表容器计算紧凑标志、顶栏输入区横向安全区与结果计数等宽数字。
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
}
