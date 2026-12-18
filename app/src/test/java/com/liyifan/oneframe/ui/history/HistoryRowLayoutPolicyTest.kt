/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner；读取 ui.history.HistoryScreen 与 HistoryMediaItemRow 源码
[OUTPUT]: 导出 HistoryRowLayoutPolicyTest（历史列表行迁移共享 MediaListRow/MediaRowStackPolicy、进度条与进度文案合并为单个进度块的源码门禁，3 个用例）
[POS]: test/ui/history 的历史行演化测试。锁定历史页复用共享无描边媒体行与紧凑堆叠规则，行实现提取至 HistoryMediaItemRow.kt 后仍保持无私有阈值副本，续播进度集中在 progressLabel 插槽的进度块而非缩略图叠加层。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryRowLayoutPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun history_list_uses_shared_media_row_and_stack_policy() {
        val screen = codeOf("ui/history/HistoryScreen.kt")
        val row = codeOf("ui/history/HistoryMediaItemRow.kt")
        assertTrue(
            "HistoryList 必须经共享 MediaRowStackPolicy 计算紧凑标志",
            screen.contains("MediaRowStackPolicy.shouldStackActions("),
        )
        assertTrue(
            "历史行必须复用共享 MediaListRow",
            row.contains("MediaListRow("),
        )
        assertFalse(
            "历史页不得保留私有阈值副本",
            screen.contains("CompactRowWidthThreshold") ||
                screen.contains("LargeFontScaleThreshold") ||
                row.contains("CompactRowWidthThreshold") ||
                row.contains("LargeFontScaleThreshold"),
        )
    }

    @Test
    fun history_row_keeps_page_specific_menu_and_progress_slots() {
        val row = codeOf("ui/history/HistoryMediaItemRow.kt")
        assertTrue(
            "历史行必须保留尾部菜单、进度文案与收藏星标插槽",
            row.contains("HistoryRowMenu(") &&
                row.contains("progressLabel =") &&
                row.contains("imageVector = AppIcons.Star") &&
                row.contains("R.string.history_favorite_indicator"),
        )
    }

    @Test
    fun history_row_groups_progress_bar_and_text_into_one_block() {
        val row = codeOf("ui/history/HistoryMediaItemRow.kt")
        assertTrue(
            "历史进度块必须在同一边界内就近组合进度条与等宽进度文案",
            row.contains("HistoryProgressBlock(") &&
                row.contains("AppLinearProgress(") &&
                row.contains("ProgressThinHeight") &&
                row.contains("progressText") &&
                row.contains(".tabular()"),
        )
        assertTrue(
            "进度块保留合并语义，供 TalkBack 一次朗读进度条与文案",
            row.contains("mergeDescendants = true"),
        )
        assertFalse(
            "历史行不得再把进度条分散叠加到缩略图底部",
            row.contains("progressFraction ="),
        )
    }
}
