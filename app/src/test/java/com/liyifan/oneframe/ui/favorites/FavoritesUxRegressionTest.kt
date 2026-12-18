/*
[INPUT]: 依赖 JUnit 4 与 test/testing.KotlinSourceScanner；读取 ui/favorites/FavoritesScreen.kt、ui/components/AppSortMenu.kt、AppPlayQueueMenu.kt、AppUndoSnackbar.kt
[OUTPUT]: 导出 FavoritesUxRegressionTest（清除全部弹窗标题 heading 与共享顶栏队列菜单触发按钮焦点归还、清除全部含隐藏收藏与不可撤销文案门禁、全部收藏被隐藏时空态提示并跳转隐藏媒体页、未就绪重置 lastRequestedKey 并经受共享 requestFocusVerified 重试补焦、错误态采用 EmptyState 默认中性样式、筛选行 FlowRow 换行、收藏复用共享排序/队列菜单与撤销消息模型映射源码门禁，7 个用例）
[POS]: test/ui/favorites 的交互与无障碍回归门禁。锁定收藏页对话框焦点归还、隐藏收藏空态引导、重试后首焦点补焦不丢失与错误态中性样式与筛选行换行，并锁定排序/队列菜单与可撤销 Snackbar 收敛到共享组件。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.ui.components.AppUndoSnackbarMessage
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoritesUxRegressionTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun clear_all_dialog_returns_focus_to_queue_menu_and_has_heading() {
        val screen = source("ui/favorites/FavoritesScreen.kt")
        assertTrue(
            "清除全部弹窗必须经顶栏队列菜单触发按钮归还焦点",
            screen.contains("val queueMenuTriggerRequester = remember { FocusRequester() }") &&
                screen.contains("returnFocusRequester = queueMenuTriggerRequester") &&
                screen.contains("triggerFocusRequester = queueMenuTriggerRequester"),
        )
        assertTrue(
            "清除全部弹窗标题必须具备 heading 语义",
            screen.contains("favorites_clear_all_dialog_title") &&
                Regex("""modifier = Modifier\.semantics \{ heading\(\) \}""").containsMatchIn(screen),
        )
        val sharedQueueMenu = source("ui/components/AppPlayQueueMenu.kt")
        assertTrue(
            "共享 AppPlayQueueMenu 支持外部传入触发按钮 FocusRequester 并经 resolvedTriggerFocusRequester 归还",
            sharedQueueMenu.contains("triggerFocusRequester: FocusRequester? = null") &&
                sharedQueueMenu.contains("resolvedTriggerFocusRequester"),
        )
        assertTrue(
            "FavoritesScreen 必须复用共享 AppPlayQueueMenu 并透传 queueMenuTriggerRequester",
            screen.contains("AppPlayQueueMenu(") &&
                screen.contains("triggerFocusRequester = queueMenuTriggerRequester"),
        )
    }

    @Test
    fun favorites_reuses_shared_sort_queue_menus_and_undo_snackbar_model() {
        val screen = source("ui/favorites/FavoritesScreen.kt")
        assertTrue(
            "收藏页必须复用共享 AppSortMenu 与 AppPlayQueueMenu 并删除私有菜单文件",
            screen.contains("AppSortMenu(") &&
                screen.contains("AppPlayQueueMenu(") &&
                !File(mainJavaDir, "com/liyifan/oneframe/ui/favorites/FavoritesFilterControls.kt").exists(),
        )
        assertTrue(
            "收藏消息经共享 showAppUndoSnackbar 展示、宿主使用 AppUndoSnackbarHost、导出消息包装为准共享 Info 模型",
            screen.contains("showAppUndoSnackbar(") &&
                screen.contains("AppUndoSnackbarHost(hostState = snackbarHostState)") &&
                screen.contains("AppUndoSnackbarMessage.Info(text = text)") &&
                screen.contains("favoritesSnackbarMessage(") &&
                !screen.contains("showSnackbar(") &&
                !screen.contains("currentSnackbarData"),
        )
        var undone: FavoritesMessage? = null
        val undoable = FavoritesMessage.Removed(mediaId = 7L, title = "标题").toAppUndoSnackbarMessage(
            text = "已取消收藏",
            undoLabel = "撤销",
            onUndo = { message -> undone = message },
        )
        assertTrue("Removed 消息必须映射为带撤销动作的 Undoable", undoable is AppUndoSnackbarMessage.Undoable)
        val undoableMessage = undoable as AppUndoSnackbarMessage.Undoable
        assertEquals("已取消收藏", undoableMessage.text)
        assertEquals("撤销", undoableMessage.undoLabel)
        undoableMessage.onUndo?.invoke()
        assertEquals(FavoritesMessage.Removed(mediaId = 7L, title = "标题"), undone)

        val hidden = FavoritesMessage.Hidden(title = "标题", mediaId = 9L).toAppUndoSnackbarMessage(
            text = "已隐藏",
            undoLabel = "撤销",
            onUndo = { message -> undone = message },
        )
        assertTrue("Hidden 消息必须映射为带撤销动作的 Undoable", hidden is AppUndoSnackbarMessage.Undoable)
        (hidden as AppUndoSnackbarMessage.Undoable).onUndo?.invoke()
        assertEquals(FavoritesMessage.Hidden(title = "标题", mediaId = 9L), undone)

        val info = FavoritesMessage.RemoveFailed.toAppUndoSnackbarMessage(
            text = "取消收藏失败，请重试",
            undoLabel = "撤销",
            onUndo = { message -> undone = message },
        )
        assertTrue("非可撤销消息必须映射为 Info", info is AppUndoSnackbarMessage.Info)
        assertNull("Info 不得携带撤销回调", info.onUndo)
    }

    @Test
    fun clear_all_dialog_copy_explains_hidden_favorites_and_irreversible_effect() {
        val screen = source("ui/favorites/FavoritesScreen.kt")
        assertTrue(
            "清除全部计数必须包含隐藏收藏",
            screen.contains("readyState?.totalFavoritesCount") &&
                screen.contains("?.totalFavoritesCount ?: 0"),
        )
        val zh = resource("values/strings_favorites.xml")
        val en = resource("values-en/strings_favorites.xml")
        assertTrue("中文弹窗需说明包含隐藏中的收藏", zh.contains("包括隐藏中的收藏"))
        assertTrue("中文弹窗需说明不可撤销", zh.contains("此操作不可撤销"))
        assertTrue("英文弹窗需说明 hidden favorites", en.contains("including hidden favorites"))
        assertTrue("英文弹窗需说明不可撤销", en.contains("This cannot be undone."))
    }

    @Test
    fun focus_request_resets_when_state_not_ready_so_retry_refocuses() {
        val screen = source("ui/favorites/FavoritesScreen.kt")
        assertTrue(
            "未就绪时重置 lastRequestedKey，重试回到同一状态后仍能补焦",
            screen.contains("if (!isReady) {") &&
                screen.contains("lastRequestedKey = null") &&
                screen.contains("requestFocusVerified(") &&
                screen.contains("hasFocus = hasFocus"),
        )
    }

    @Test
    fun hidden_only_empty_state_explains_hidden_favorites_and_opens_hidden_media() {
        val screen = source("ui/favorites/FavoritesScreen.kt")
        assertTrue(
            "全部收藏被隐藏时读取 hiddenFavoritesCount 并展示隐藏空态与隐藏媒体入口",
            screen.contains("hiddenFavoritesCount") &&
                screen.contains("favorites_hidden_empty_title") &&
                screen.contains("favorites_hidden_empty_description") &&
                screen.contains("favorites_hidden_empty_open_hidden") &&
                screen.contains("onHiddenClick"),
        )
        val nav = source("ui/navigation/AppNavHost.kt")
        assertTrue(
            "AppNavHost 将收藏页隐藏空态入口接到隐藏媒体路由",
            nav.contains("FavoritesRoute(") &&
                nav.contains("onHiddenClick = { navController.navigate(Routes.HIDDEN) }"),
        )
        val zh = resource("values/strings_favorites.xml")
        val en = resource("values-en/strings_favorites.xml")
        listOf(
            "favorites_hidden_empty_title",
            "favorites_hidden_empty_description",
            "favorites_hidden_empty_open_hidden",
        ).forEach { key ->
            assertTrue("中文缺少 $key", zh.contains("\"$key\""))
            assertTrue("英文缺少 $key", en.contains("\"$key\""))
        }
        assertTrue("中文说明隐藏媒体恢复路径", zh.contains("隐藏的媒体"))
        assertTrue("英文说明隐藏媒体恢复路径", en.contains("Hidden media"))
    }

    @Test
    fun clear_all_confirm_text_button_removes_explicit_label_large_override() {
        val screen = source("ui/favorites/FavoritesScreen.kt")
        val confirmStart = screen.indexOf("confirmButton = {")
        val dismissStart = screen.indexOf("dismissButton = {", confirmStart)
        assertTrue("应找到清除全部确认弹窗按钮区", confirmStart >= 0 && dismissStart > confirmStart)
        val confirmBlock = screen.substring(confirmStart, dismissStart)
        assertTrue(
            "确认文本按钮保留 error 色且不再显式覆盖 labelLarge，交由 AppTextButton 统一文字样式",
            confirmBlock.contains("favorites_clear_all_confirm") &&
                confirmBlock.contains("color = appColors.error") &&
                !confirmBlock.contains("MaterialTheme.typography.labelLarge"),
        )
    }

    @Test
    fun favorites_error_state_uses_neutral_empty_state_style() {
        val screen = source("ui/favorites/FavoritesScreen.kt")
        assertTrue(
            "收藏错误态保留 ErrorOutline 图标",
            screen.contains("AppIcons.ErrorOutline"),
        )
        assertFalse(
            "收藏错误态不得再使用红色 errorContainerColor 图标容器",
            screen.contains("errorContainerColor"),
        )
        assertFalse(
            "收藏错误态不得再使用 onErrorContainer 红色图标前景",
            screen.contains("onErrorContainer"),
        )
        assertFalse(
            "收藏错误态不得绕过语义 token 使用 MaterialTheme.colorScheme.errorContainer",
            screen.contains("MaterialTheme.colorScheme.errorContainer"),
        )
        assertTrue(
            "收藏页保留 appColors 导入",
            screen.contains("import com.liyifan.oneframe.ui.theme.appColors"),
        )
    }

    @Test
    fun favorites_empty_states_use_primary_button_for_single_rescue_action() {
        val screen = source("ui/favorites/FavoritesScreen.kt")
        assertFalse(
            "收藏页单按钮空态与错误态不得使用 AppSecondaryButton",
            screen.contains("AppSecondaryButton"),
        )
        listOf(
            "favorites_retry",
            "favorites_hidden_empty_open_hidden",
            "favorites_back_to_library",
            "favorites_clear_filters",
        ).forEach { key ->
            assertTrue(
                "收藏页空态救援动作 $key 必须使用 AppPrimaryButton",
                Regex("""AppPrimaryButton\(\s*text = stringResource\([\s\S]{0,200}?R\.string\.$key""")
                    .containsMatchIn(screen),
            )
        }
    }

    @Test
    fun favorites_filter_row_wraps_without_horizontal_scroll() {
        val components = source("ui/favorites/FavoritesComponents.kt")
        assertTrue(
            "收藏筛选行必须经 FlowRow 换行且保留标签筛选与类型单选分组",
            Regex("""\bFlowRow\(""").findAll(components).count() >= 2 &&
                components.contains(".selectableGroup()") &&
                components.contains("TagFilterChip(") &&
                components.contains("ChoiceChip("),
        )
        assertTrue(
            "收藏筛选 FlowRow 横向与纵向间距均为 8dp",
            Regex("""horizontalArrangement = Arrangement\.spacedBy\(AppSpacing\.controlGap\)""")
                .findAll(components).count() >= 2 &&
                Regex("""verticalArrangement = Arrangement\.spacedBy\(Spacing\.s8\)""")
                    .findAll(components).count() >= 2,
        )
        assertFalse(
            "收藏筛选行不得保留窄条横向滑动",
            components.contains("horizontalScroll"),
        )
    }
}
