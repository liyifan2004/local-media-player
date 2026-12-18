/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/folder/FolderTagDialog.kt
[OUTPUT]: 导出 FolderTagDialogStructureTest（标签弹层单 LazyColumn 无嵌套滚动且保留 IME 与焦点恢复、所有 Lazy item/items 声明稳定 contentType、预设芯片复用 ChoiceChip enabled 与媒体计数等宽数字、标签弹层副标题动作导向文案门禁 5 个用例）
[POS]: test/ui/folder 的标签弹层布局门禁。防止外层 verticalScroll 嵌套限高 LazyColumn 回归，并锁定每个 Lazy item 稳定 contentType、预设芯片禁用态与等宽计数。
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
    fun all_lazy_items_declare_stable_content_type() {
        val stripped = KotlinSourceScanner.stripComments(dialogSource)
        val itemCalls = Regex("""\bitem\s*\(""").findAll(stripped).count()
        val typedCalls = Regex("\\bitem\\s*\\([^)]*contentType\\s*=\\s*\"[^\"]+\"").findAll(stripped).count()
        assertTrue("标签弹层应包含 Lazy item 声明", itemCalls >= 9)
        assertEquals("标签弹层每个 item 都必须声明稳定 contentType", itemCalls, typedCalls)
        val itemsCalls = Regex("""\bitems\s*\(""").findAll(stripped).count()
        val typedItems = Regex("""\bitems\s*\([\s\S]{0,300}?contentType\s*=\s*\{\s*"[^"]+""").findAll(stripped).count()
        assertTrue("标签弹层应包含 Lazy items 声明", itemsCalls >= 1)
        assertEquals("标签弹层每个 items 都必须声明稳定 contentType", itemsCalls, typedItems)
    }

    @Test
    fun dialog_preserves_ime_focus_restorer_and_tag_row_content_type() {
        assertTrue(dialogSource.contains(".imePadding()"))
        assertTrue(dialogSource.contains(".focusRestorer()"))
        assertTrue(dialogSource.contains(".initialFocusGroup(initialFocusRequester)"))
        assertTrue(dialogSource.contains("contentType = { \"tag-row\" }"))
    }

    @Test
    fun tag_dialog_subtitle_is_concise_action_oriented_in_both_languages() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val resDir = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        ).first { File(it, "values").isDirectory && File(it, "values-en").isDirectory }
        val zh = File(resDir, "values/strings_folder.xml").readText(Charsets.UTF_8)
        val en = File(resDir, "values-en/strings_folder.xml").readText(Charsets.UTF_8)
        assertTrue(
            "中文标签弹层副标题必须收敛为动作导向短句并保留部分选中说明",
            zh.contains("已选 %1\$d 个媒体 · 点按标签添加或移除，部分选中时点按会全部添加"),
        )
        assertTrue(
            "英文标签弹层副标题必须同步收敛并保留部分选中说明",
            en.contains("Selected %1\$d item · Tap a tag to add or remove; tapping a partially selected tag adds it to all") &&
                en.contains("Selected %1\$d items · Tap a tag to add or remove; tapping a partially selected tag adds it to all"),
        )
        assertFalse(
            "副标题不得再罗列四段三态枚举说明",
            zh.contains("全部未选中时全部添加") || en.contains("adds to all when none or some are selected"),
        )
    }

    @Test
    fun preset_chips_delegate_disabled_state_to_choice_chip_and_count_uses_tabular_numbers() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/FolderTagDialog.kt" }
            .readText(Charsets.UTF_8)
        val start = source.indexOf("private fun TagPresetChip(")
        assertTrue("找不到 TagPresetChip 函数块", start >= 0)
        val preset = source.substring(start)
        assertTrue(
            "预设芯片必须向共享 ChoiceChip 传入 enabled 参数",
            preset.contains("ChoiceChip(") &&
                preset.contains("enabled = enabled") &&
                preset.contains("role = Role.Button"),
        )
        assertFalse("预设芯片不得再叠加手写透明度", preset.contains(".alpha("))
        assertFalse("预设芯片不得再手写 disabled 语义", preset.contains("disabled()"))
        val code = KotlinSourceScanner.maskNonCode(source)
        assertTrue(
            "标签行媒体计数与已选媒体副标题必须使用等宽数字",
            code.contains("bodySmall.tabular()") &&
                Regex(
                    """R\.plurals\.folder_tag_dialog_subtitle[\s\S]{0,220}bodySmall\.tabular\(\)""",
                ).containsMatchIn(code),
        )
    }
}
