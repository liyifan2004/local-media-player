/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/folder/FolderTagDialog.kt
[OUTPUT]: 导出 FolderTagDialogStructureTest（标签弹层单 LazyColumn 无嵌套滚动且保留 IME 与焦点恢复 2 个用例）
[POS]: test/ui/folder 的标签弹层布局门禁。防止外层 verticalScroll 嵌套限高 LazyColumn 回归。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FolderTagDialogStructureTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }
    private val dialogSource: String by lazy {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/FolderTagDialog.kt" }
            .readText(Charsets.UTF_8)
        val start = source.indexOf("internal fun FolderTagDialog(")
        val end = source.indexOf("@Composable\nprivate fun FolderTagRow(", start)
        assertTrue("找不到 FolderTagDialog 函数块", start >= 0 && end > start)
        source.substring(start, end)
    }

    @Test
    fun dialog_uses_single_scroll_container_without_nested_height_cap() {
        assertFalse("标签弹层不得使用外层 verticalScroll", dialogSource.contains("verticalScroll"))
        assertFalse("标签弹层不得使用 rememberScrollState", dialogSource.contains("rememberScrollState"))
        assertFalse(
            "标签弹层不得保留 360dp 限高",
            dialogSource.contains("heightIn(max = AppLayout.dialogMaxHeight)"),
        )
        val mask = KotlinSourceScanner.maskNonCode(dialogSource)
        assertEquals(
            "标签弹层只能有一个 LazyColumn",
            1,
            Regex("\\bLazyColumn\\s*\\(").findAll(mask).count(),
        )
    }

    @Test
    fun dialog_preserves_ime_focus_restorer_and_tag_row_content_type() {
        assertTrue(dialogSource.contains(".imePadding()"))
        assertTrue(dialogSource.contains(".focusRestorer()"))
        assertTrue(dialogSource.contains(".initialFocusGroup(initialFocusRequester)"))
        assertTrue(dialogSource.contains("contentType = { \"tag-row\" }"))
    }
}
