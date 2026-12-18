/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/folder 下 FolderMediaItemMenu.kt、FolderMediaItems.kt、FolderMediaGridTile.kt、FolderContent.kt、FolderScreen.kt、FolderViewModel.kt、FolderControls.kt 源码
[OUTPUT]: 导出 FolderMediaItemMenuStructureTest（单条隐藏/移除菜单直出、48dp 触达、焦点归还、SelectionMarker 取 surfaceHigh、单条移除确认接线、撤销项与多选顺序及移除置末分隔线、FolderScreen 首焦记录时机的源码门禁，6 个用例）
[POS]: test/ui/folder 的媒体条目菜单与单条操作门禁。锁定单条隐藏与移除无需进入多选即可从菜单触发、移除经确认弹窗并归还实际触发 requester、隐藏沿用撤销机制、未选标记底色取 surfaceHigh，危险项移除位于进入多选之后并置菜单末尾带分隔线，防止回退到硬编码透明度或绕行多选。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderMediaItemMenuStructureTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun item_menu_exposes_direct_hide_and_remove_with_48dp_targets() {
        val menu = codeOf("ui/folder/FolderMediaItemMenu.kt")
        val start = menu.indexOf("internal fun FolderMediaActionsMenu(")
        val end = menu.indexOf("internal fun SelectionMarker(", start)
        assertTrue("应找到 FolderMediaActionsMenu", start >= 0 && end > start)
        val body = menu.substring(start, end)
        assertTrue(
            "媒体条目菜单必须提供 onHide 与 onRequestRemove 回调参数",
            body.contains("onHide: (() -> Unit)? = null") &&
                body.contains("onRequestRemove: ((FocusRequester) -> Unit)? = null"),
        )
        assertTrue(
            "菜单必须直出隐藏与移除项并引用资源化文案",
            body.contains("R.string.folder_hide_content_description") &&
                body.contains("R.string.folder_remove_content_description"),
        )
        assertTrue(
            "隐藏与移除项必须保持 48dp 最小触达并带图标语义",
            Regex("""Modifier\.heightIn\(min = AppComponentTokens\.TouchTarget\)""")
                .findAll(body).count() >= 2 &&
                body.contains("AppIcons.VisibilityOff") &&
                body.contains("AppIcons.DeleteOutline"),
        )
        assertTrue(
            "移除动作必须把菜单归还的触发 requester 透传给确认弹窗",
            body.contains("onRequestRemove(returnFocusRequester)"),
        )
    }

    @Test
    fun item_menu_places_enter_selection_before_dangerous_remove_last_with_divider() {
        val menu = codeOf("ui/folder/FolderMediaItemMenu.kt")
        val start = menu.indexOf("internal fun FolderMediaActionsMenu(")
        val end = menu.indexOf("internal fun SelectionMarker(", start)
        assertTrue("应找到 FolderMediaActionsMenu", start >= 0 && end > start)
        val body = menu.substring(start, end)
        val hideIndex = body.indexOf("R.string.folder_hide_content_description")
        val enterSelectionIndex = body.indexOf("R.string.folder_action_enter_selection")
        val removeIndex = body.indexOf("R.string.folder_remove_content_description")
        assertTrue(
            "进入多选必须位于隐藏之后、危险项移除之前",
            hideIndex >= 0 && enterSelectionIndex > hideIndex && removeIndex > enterSelectionIndex,
        )
        val removeClickIndex = body.indexOf("onRequestRemove(returnFocusRequester)")
        assertTrue("移除菜单项必须把触发 requester 透传给确认弹窗", removeClickIndex > removeIndex)
        assertFalse(
            "危险项移除必须位于菜单最后，其后不得再渲染任何菜单项",
            body.substring(removeClickIndex).contains("AppDropdownMenuItem("),
        )
        assertTrue(
            "危险项移除前方必须用 borderSubtle 发丝分隔线分区",
            body.contains("HorizontalDivider(") &&
                body.contains("color = appColors.borderSubtle"),
        )
        assertTrue(
            "编辑标签项必须把菜单归还的触发 requester 回调出去",
            body.contains("onEditTags: ((FocusRequester) -> Unit)?") &&
                body.contains("onEditTags(returnFocusRequester)"),
        )
    }

    @Test
    fun selection_marker_uses_surface_high_instead_of_hardcoded_alpha() {
        val menu = codeOf("ui/folder/FolderMediaItemMenu.kt")
        assertTrue(
            "未选标记底色必须取语义 token surfaceHigh",
            menu.contains("else appColors.surfaceHigh"),
        )
        assertFalse(
            "未选标记不得保留硬编码 0.9f 透明度",
            menu.contains("surface.copy(alpha = 0.9f)"),
        )
    }

    @Test
    fun folder_rows_and_content_wire_hide_and_remove_callbacks() {
        val items = codeOf("ui/folder/FolderMediaItems.kt")
        val grid = codeOf("ui/folder/FolderMediaGridTile.kt")
        val content = codeOf("ui/folder/FolderContent.kt")
        assertTrue(
            "列表行与网格卡必须接收并透传 onHide/onRequestRemove",
            items.contains("onHide: (() -> Unit)? = null") &&
                items.contains("onRequestRemove: ((FocusRequester) -> Unit)? = null") &&
                grid.contains("onHide: (() -> Unit)? = null") &&
                grid.contains("onRequestRemove: ((FocusRequester) -> Unit)? = null") &&
                items.contains("onHide = onHide") &&
                grid.contains("onRequestRemove = onRequestRemove"),
        )
        assertTrue(
            "目录内容必须提供单条隐藏与移除回调并透传 item.id 与触发 requester",
            content.contains("onHideItem: (Long) -> Unit = {}") &&
                content.contains("onRequestRemoveItem: (Long, FocusRequester) -> Unit = { _, _ -> }") &&
                Regex("""onHide = \{ onHideItem\(item\.id\) \}""").findAll(content).count() >= 2 &&
                Regex("""onRequestRemove = \{ trigger -> onRequestRemoveItem\(item\.id, trigger\) \}""")
                    .findAll(content).count() >= 2,
        )
    }

    @Test
    fun folder_screen_confirms_single_remove_and_returns_focus_to_trigger() {
        val screen = codeOf("ui/folder/FolderScreen.kt")
        val controls = codeOf("ui/folder/FolderControls.kt")
        val viewModel = codeOf("ui/folder/FolderViewModel.kt")
        assertTrue(
            "FolderRoute 必须直连 hideMedia 与单条移除确认并保留媒体 id/触发 requester",
            screen.contains("onHideItem = viewModel::hideMedia") &&
                screen.contains("var singleItemRemoveId by rememberSaveable { mutableStateOf<Long?>(null) }") &&
                screen.contains("var singleItemRemoveTriggerRequester by remember { mutableStateOf<FocusRequester?>(null) }") &&
                screen.contains("viewModel.removeMedia(mediaId)"),
        )
        assertTrue(
            "单条移除确认弹窗必须传入 mediaTitle 并在关闭时归还实际触发 requester 或持久锚点",
            screen.contains("RemoveSelectedMediaDialog(") &&
                screen.contains("mediaTitle = singleRemoveTarget.title") &&
                screen.contains("returnFocusRequester = singleItemRemoveTriggerRequester ?: selectionRenameFocusRequester"),
        )
        assertTrue(
            "移除确认弹窗必须支持单条媒体标题文案并保持标题/正文/确认状态描述",
            controls.contains("mediaTitle: String? = null") &&
                controls.contains("R.string.folder_remove_single_dialog_title") &&
                controls.contains("R.string.folder_remove_single_dialog_message") &&
                controls.contains("R.string.folder_remove_single_dialog_confirm_state_description"),
        )
        assertTrue(
            "ViewModel 必须暴露 hideMedia 与 removeMedia 并复用隐藏/移除撤销管线",
            viewModel.contains("fun hideMedia(mediaId: Long)") &&
                viewModel.contains("fun removeMedia(mediaId: Long)") &&
                viewModel.contains("private fun hideMediaIds(ids: List<Long>)") &&
                viewModel.contains("private fun removeMediaIds(mediaIds: List<Long>)"),
        )
    }

    @Test
    fun folder_screen_records_last_requested_key_only_after_focus_success() {
        val screen = codeOf("ui/folder/FolderScreen.kt")
        assertTrue(
            "FolderScreen 首焦必须仅在聚焦成功时写入 lastRequestedKey",
            screen.contains("if (focused) lastRequestedKey = targetKey"),
        )
        assertFalse(
            "FolderScreen 首焦不得在请求前就写入 lastRequestedKey",
            screen.contains("lastRequestedKey = targetKey\n        withFrameNanos"),
        )
    }
}
