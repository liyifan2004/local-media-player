/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取主源码 ui/tags/TagsScreen.kt 与 ui/tags/TagsComponents.kt
[OUTPUT]: 导出 TagsScreenStructureTest（合并标签弹窗正文限高可滚动并 IME 避让、命中数与合并目标媒体计数等宽数字、输入错误统一错误槽与错误态 polite liveRegion、标签行删除图标常态使用 textSecondary 仅删除确认按钮使用 error 错误色、删除确认显示关联媒体数与删除撤销 Snackbar、首焦与 LifecycleResume 不因输入模式翻转重跑、弹窗焦点归还旋转后回退持久锚点的源码门禁，8 个用例）
[POS]: test/ui/tags 的标签管理页布局与焦点门禁。锁定合并弹窗在 200% 字号与软键盘下按钮可达、错误槽统一、命中数与合并目标媒体计数等宽、标签行删除图标常态中性色（仅确认弹窗保留错误红）、输入错误 polite liveRegion 播报、删除确认关联媒体数文案与撤销动作接线、输入模式翻转不重跑首焦/补焦，以及旋转后重命名/合并/删除弹窗焦点归还回退页面持久锚点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.tags

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TagsScreenStructureTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private val rawSource: String by lazy {
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/tags/TagsScreen.kt" }
            .readText(Charsets.UTF_8)
    }

    private val code: String by lazy { KotlinSourceScanner.maskNonCode(rawSource) }

    @Test
    fun merge_dialog_body_scrolls_with_height_cap_and_ime_padding() {
        val start = rawSource.indexOf("private fun MergeTagDialog(")
        val end = rawSource.indexOf("private fun DeleteTagDialog(", start)
        assertTrue("找不到 MergeTagDialog 函数块", start >= 0 && end > start)
        val dialog = KotlinSourceScanner.maskNonCode(rawSource.substring(start, end))
        assertTrue(
            "合并弹窗正文必须限高并可垂直滚动以在 200% 字号与软键盘下保持按钮可达",
            dialog.contains(".heightIn(max = AppLayout.dialogMaxHeight)") &&
                dialog.contains(".verticalScroll(rememberScrollState())") &&
                dialog.contains(".imePadding()"),
        )
        assertFalse(
            "合并弹窗不得再嵌套限高滚动列表",
            dialog.contains("heightIn(max = Spacing.s176)"),
        )
    }

    @Test
    fun search_result_count_uses_tabular_numbers() {
        assertTrue(
            "搜索命中数必须使用等宽数字样式",
            code.contains("bodySmall.tabular()") && rawSource.contains("tags_search_result_count_format"),
        )
    }

    @Test
    fun merge_target_media_count_uses_tabular_numbers_and_top_bar_keeps_plural_subtitle() {
        val countAnchor = code.indexOf("R.plurals.tags_media_count_format")
        assertTrue("应找到合并目标标签媒体计数", countAnchor >= 0)
        val countBlock = code.substring(countAnchor, (countAnchor + 500).coerceAtMost(code.length))
        assertTrue(
            "合并目标标签媒体计数必须使用等宽数字样式",
            countBlock.contains("bodySmall.tabular()"),
        )
        assertTrue(
            "顶栏副标题仍传递复数标签数交给统一 AppTopBar（由 AppTopBar 统一等宽数字样式）",
            code.contains("R.plurals.tags_count_subtitle_format") &&
                Regex("""AppTopBar\([\s\S]{0,400}?R\.plurals\.tags_count_subtitle_format""").containsMatchIn(code),
        )
    }

    @Test
    fun create_and_edit_errors_use_the_field_error_slot() {
        assertTrue(
            "新建与重命名输入校验错误必须统一经 AppOutlinedTextField errorMessage 错误槽展示",
            code.contains("errorMessage = createErrorText") &&
                code.contains("errorMessage = errorText"),
        )
        assertTrue(
            "新建与重命名输入错误态必须附加 mergeDescendants polite liveRegion 播报",
            Regex("""if \((createErrorText|errorText) != null\) \{""").findAll(code).count() >= 2 &&
                Regex(
                    """Modifier\.semantics\(mergeDescendants = true\) \{\s*liveRegion = LiveRegionMode\.Polite\s*\}""",
                ).findAll(code).count() >= 2,
        )
    }

    @Test
    fun tag_row_delete_icon_uses_neutral_secondary_tint_while_confirm_keeps_error_red() {
        val components = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/tags/TagsComponents.kt" }
            .readText(Charsets.UTF_8)
        val rowStart = components.indexOf("internal fun TagRow(")
        assertTrue("找不到 TagRow 函数块", rowStart >= 0)
        val rowCode = KotlinSourceScanner.maskNonCode(components.substring(rowStart))
        val deleteStart = rowCode.indexOf("AppIcons.DeleteOutline")
        val editStart = rowCode.indexOf("AppIcons.Edit")
        assertTrue("TagRow 应包含编辑与删除图标", editStart >= 0 && deleteStart > editStart)
        val deleteBlock = rowCode.substring(deleteStart)
        assertTrue(
            "标签行删除图标常态使用 textSecondary、禁用态 textTertiary，不使用常驻 error 红色",
            deleteBlock.contains("tint = if (enabled) appColors.textSecondary else appColors.textTertiary") &&
                !deleteBlock.contains("appColors.error"),
        )
        val dialogStart = code.indexOf("private fun DeleteTagDialog(")
        assertTrue("找不到 DeleteTagDialog 函数块", dialogStart >= 0)
        val dialogCode = code.substring(dialogStart)
        assertTrue(
            "删除确认弹窗确认文字保留 error 危险色",
            dialogCode.contains("if (busy) appColors.textTertiary else appColors.error"),
        )
    }

    @Test
    fun delete_dialog_shows_associated_media_count_and_route_wires_undo() {
        assertTrue(
            "删除确认弹窗必须使用复数资源展示受影响媒体数",
            code.contains("pluralStringResource(\n                    R.plurals.tags_delete_dialog_message_format,") &&
                code.contains("tag.mediaCount") &&
                rawSource.contains("tags_delete_dialog_message_format"),
        )
        assertTrue(
            "TagsRoute 必须为删除成功消息展示撤销动作并按 deleteId 调用 undoDelete",
            code.contains("current is TagsMessage.Deleted") &&
                code.contains("viewModel.undoDelete(current.deleteId)") &&
                code.contains("actionLabel = undoLabel"),
        )
    }

    @Test
    fun focus_helpers_ignore_input_mode_flip() {
        assertTrue(
            "首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式",
            code.contains("val currentEnabled by rememberUpdatedState(enabled)") &&
                code.contains("LaunchedEffect(isReady, key)"),
        )
        assertFalse(
            "首焦 LaunchedEffect 不得以 enabled 为键",
            code.contains("LaunchedEffect(enabled, isReady, key)"),
        )
        assertTrue(
            "LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式",
            code.contains("LifecycleResumeEffect(initialFocusKey)") &&
                code.contains("val currentTelevisionOrKeyboardInput by rememberUpdatedState(televisionOrKeyboardInput)"),
        )
        assertFalse(
            "LifecycleResumeEffect 不得以输入模式为 key",
            code.contains("LifecycleResumeEffect(televisionOrKeyboardInput"),
        )
    }
    @Test
    fun dialogs_return_focus_to_persistent_anchor_when_rotation_lost_trigger_requester() {
        assertTrue(
            "重命名与合并弹窗归还焦点时必须回退初始焦点持久锚点",
            Regex(Regex.escape("returnFocusRequester = editingTriggerRequester ?: initialFocusRequester"))
                .findAll(code).count() >= 2,
        )
        assertTrue(
            "删除弹窗归还焦点时必须回退初始焦点持久锚点",
            code.contains("returnFocusRequester = deletingTriggerRequester ?: initialFocusRequester"),
        )
        assertFalse(
            "不得在旋转重建后直接向丢失的临时触发 requester 请求焦点",
            code.contains("returnFocusRequester = editingTriggerRequester,") ||
                code.contains("returnFocusRequester = deletingTriggerRequester,"),
        )
    }
}
