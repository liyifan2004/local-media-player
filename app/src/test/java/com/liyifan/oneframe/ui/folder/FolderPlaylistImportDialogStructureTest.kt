/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner 与主源码 ui.folder.unmatchedPreviewTitles
[OUTPUT]: 导出 FolderPlaylistImportDialogStructureTest（超大字号折叠未匹配标题纯规则与确认弹窗可滚动、未匹配标题两行换行、摘要逐行资源渲染无硬编码换行且在合并语义单一 polite liveRegion 内播报的源码门禁，2 个用例）
[POS]: test/ui/folder 的 M3U 导入确认弹窗布局测试。锁定正文可垂直滚动并限制高度、超大字号折叠未匹配标题、摘要无硬编码换行，横屏与大字号下操作按钮不被裁切。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FolderPlaylistImportDialogStructureTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    @Test
    fun large_font_collapses_unmatched_title_preview() {
        val titles = listOf("a.mp4", "b.mp4", "c.mp4", "d.mp4")
        assertEquals(titles, unmatchedPreviewTitles(titles, largeFont = false))
        assertEquals(listOf("a.mp4", "b.mp4"), unmatchedPreviewTitles(titles, largeFont = true))
        assertEquals(listOf("a.mp4"), unmatchedPreviewTitles(listOf("a.mp4"), largeFont = true))
        assertEquals(emptyList<String>(), unmatchedPreviewTitles(emptyList(), largeFont = true))
    }

    @Test
    fun dialog_body_scrolls_and_limits_height_with_large_font_collapse() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/FolderPlaylistImportDialog.kt"
        }.readText(Charsets.UTF_8)
        val code = KotlinSourceScanner.maskNonCode(source)
        assertTrue(
            "确认弹窗正文必须限制高度并可垂直滚动",
            code.contains(".heightIn(max = AppLayout.dialogMaxHeight)") &&
                code.contains(".verticalScroll(rememberScrollState())"),
        )
        assertTrue(
            "超大字号必须折叠未匹配标题并继续计入剩余数量",
            code.contains("LocalDensity.current.fontScale >= ScreenLayoutPolicy.THEME_GRID_LARGE_FONT_SCALE") &&
                code.contains("val previewUnmatchedTitles = unmatchedPreviewTitles(pending.unmatchedTitles, largeFont)") &&
                code.contains("pending.unmatchedCount - previewUnmatchedTitles.size") &&
                code.contains("previewUnmatchedTitles.forEach"),
        )
        assertTrue(
            "摘要必须按资源行分别渲染并保留单一 polite liveRegion，不得用硬编码换行拼接",
            code.contains("liveRegion = LiveRegionMode.Polite") &&
                code.contains("mergeDescendants = true") &&
                code.contains("summaryLines.forEach") &&
                !code.contains("joinToString") &&
                !code.contains("\\n"),
        )
        assertTrue(
            "未匹配标题允许两行换行以便大字号与长文件名可辨",
            code.contains("maxLines = 2") && !code.contains("maxLines = 1"),
        )
    }
}
