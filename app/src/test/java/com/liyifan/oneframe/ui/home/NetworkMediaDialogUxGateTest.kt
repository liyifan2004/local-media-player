/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner；依赖主源码 ui.home.shouldAutoFocusNetworkMediaInput 与 ui/home/NetworkMediaDialog.kt、ui/home/HomeScreen.kt 源码
[OUTPUT]: 导出 NetworkMediaDialogUxGateTest（首次打开聚焦判定纯规则与保存标题/媒体类型交接、删除撤销合并当前列表、聚焦不随删除重复触发、写盘挂起 IO 调度与互斥串行化/失败回滚与失败提示、统一错误槽/FlowRow 间距/共享焦点 helper、编辑弹窗 IME 完成保存与失焦错误/重命名错误 liveRegion、首页顶栏 accent 导入入口不重复与移除图标统一、清空最近确认危险色、首页首焦记录时机、历史行操作间距、SharedPreferences 懒获取、首页可撤销快照隔离与系统设置外部启动守卫源码门禁，16 个用例）
[POS]: test/ui/home 的网络媒体弹层与首页入口体验门禁。锁定保存标题/类型传递到播放交接、撤销删除不覆盖后续修改、删除最后一条历史不会重新抢焦点、历史写盘在协程互斥锁内经挂起 Store 于 IO 执行且失败回滚提示、统一错误槽与间距与焦点 helper、编辑弹窗 IME 完成保存与失焦/重命名错误 liveRegion 播报、首页顶栏常驻导入入口与移除图标统一、首页首焦仅成功记录 lastRequestedKey，以及危险清空操作统一使用 error 色。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class NetworkMediaDialogUxGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun auto_focus_only_when_input_is_tv_keyboard_or_initially_empty() {
        assertTrue(shouldAutoFocusNetworkMediaInput(televisionOrKeyboardInput = true, entriesEmptyAtOpen = false))
        assertTrue(shouldAutoFocusNetworkMediaInput(televisionOrKeyboardInput = true, entriesEmptyAtOpen = true))
        assertTrue(shouldAutoFocusNetworkMediaInput(televisionOrKeyboardInput = false, entriesEmptyAtOpen = true))
        assertFalse(shouldAutoFocusNetworkMediaInput(televisionOrKeyboardInput = false, entriesEmptyAtOpen = false))
    }

    @Test
    fun dialog_passes_saved_entry_merges_undo_and_does_not_refocus_on_entry_changes() {
        val dialog = codeOf("ui/home/NetworkMediaDialog.kt")
        assertTrue(
            "onPlay 必须回传完整 NetworkMediaEntry 以保留保存的标题与媒体类型",
            dialog.contains("onPlay: (NetworkMediaEntry) -> Unit") && dialog.contains("onPlay(entry)"),
        )
        assertTrue(
            "删除撤销必须基于当前列表按原索引插回而不覆盖后续修改",
            dialog.contains("NetworkMediaHistoryPolicy.restoreRemoval(snapshot, entries)"),
        )
        assertTrue(
            "初始聚焦仅由弹窗是否渲染驱动并冻结首次打开时的历史空态",
            dialog.contains("LaunchedEffect(rendered)") &&
                dialog.contains("entriesEmptyAtOpen") &&
                dialog.contains("shouldAutoFocusNetworkMediaInput(televisionOrKeyboardInput, initialEmpty)"),
        )
        assertFalse(
            "LaunchedEffect 不得以 entries.isEmpty() 为 key 导致删除最后一条后重复抢焦点",
            dialog.contains("LaunchedEffect(televisionOrKeyboardInput, entries.isEmpty(), rendered)"),
        )
    }

    @Test
    fun home_screen_builds_external_media_request_from_saved_metadata() {
        val home = codeOf("ui/home/HomeScreen.kt")
        assertTrue(
            "HomeRoute 必须经 playbackFor 解析保存的标题与媒体类型并仅在缺失时回退推导",
            home.contains("NetworkMediaHistoryPolicy.playbackFor(") &&
                home.contains("uri = playback.url") &&
                home.contains("title = playback.title") &&
                home.contains("mediaType = playback.mediaType"),
        )
        assertFalse(
            "HomeRoute 不得直接丢弃保存标题重新按 URL 推导标题",
            home.contains("title = NetworkMediaPolicy.titleFromUrl("),
        )
    }

    @Test
    fun row_actions_stack_at_large_font_scale_or_narrow_width() {
        assertTrue(shouldStackNetworkMediaRowActions(availableWidthDp = 307.9f, fontScale = 1f))
        assertFalse(shouldStackNetworkMediaRowActions(availableWidthDp = 308f, fontScale = 1f))
        assertTrue(shouldStackNetworkMediaRowActions(availableWidthDp = 600f, fontScale = 1.3f))
        assertFalse(shouldStackNetworkMediaRowActions(availableWidthDp = 600f, fontScale = 1.29f))
    }

    @Test
    fun dialog_uses_unified_error_slot_flow_row_spacing_and_shared_focus_helpers() {
        val dialog = codeOf("ui/home/NetworkMediaDialog.kt")
        assertTrue(
            "主输入框与编辑输入框必须经 AppOutlinedTextField errorMessage 统一错误槽展示",
            dialog.contains("errorMessage = errorMessage") &&
                dialog.contains("errorMessage = editError ?: editUrlError"),
        )
        assertTrue(
            "操作按钮 FlowRow 通过 spacedBy 控制间距并随行右对齐",
            dialog.contains("horizontalArrangement = Arrangement.spacedBy(Spacing.s8, Alignment.End)"),
        )
        assertFalse(
            "FlowRow 内不得再叠加额外水平 Spacer",
            dialog.contains("Spacer(Modifier.width(Spacing.s8))"),
        )
        assertFalse(
            "播放按钮不得再叠加 start padding",
            dialog.contains("Modifier.padding(start = Spacing.s8)"),
        )
        assertTrue(
            "聚焦统一经 requestFocusBestEffort 与 moveFocusOrClear 判定与兜底",
            dialog.contains("requestFocusBestEffort()") &&
                dialog.contains("focusManager.moveFocusOrClear()") &&
                !dialog.contains(".isFailure"),
        )
    }

    @Test
    fun home_top_bar_keeps_accent_import_action_and_does_not_duplicate_it_in_overflow() {
        val home = codeOf("ui/home/HomeScreen.kt")
        assertTrue(
            "顶栏在所有宽度常驻 accent 导入图标并保留可访问名称",
            home.contains("onClick = importAction.onClick") &&
                home.contains("contentDescription = importAction.label") &&
                home.contains("tint = appColors.accent"),
        )
        assertTrue(
            "溢出菜单只遍历非强调的次级动作（仅网络媒体），避免与常驻导入图标重复",
            home.contains("headerActions.filterNot { action -> action.emphasized }") &&
                home.contains("secondaryHeaderActions.forEach"),
        )
        assertFalse(
            "手机溢出菜单不得再遍历包含导入入口的全部 headerActions",
            home.contains("headerActions.forEach"),
        )
    }

    @Test
    fun clear_recent_confirm_uses_error_color_for_destructive_action() {
        val dialog = codeOf("ui/home/NetworkMediaDialog.kt")
        val anchor = dialog.indexOf("NetworkMediaHistoryPolicy.clearRecentKeepFavorites")
        assertTrue("应找到清空最近确认操作", anchor >= 0)
        val confirmBlock = dialog.substring((anchor - 300).coerceAtLeast(0), (anchor + 600).coerceAtMost(dialog.length))
        assertTrue(
            "清空最近确认按钮必须使用危险操作错误色 appColors.error",
            confirmBlock.contains("color = appColors.error"),
        )
        assertFalse(
            "清空最近确认按钮不得使用 accent 强调色",
            confirmBlock.contains("color = appColors.accent"),
        )
    }
    @Test
    fun edit_dialog_ime_done_saves_and_hides_keyboard() {
        val dialog = codeOf("ui/home/NetworkMediaDialog.kt")
        assertTrue(
            "编辑弹窗链接输入框 IME 完成动作必须指向统一保存逻辑 submitEdit",
            dialog.contains("keyboardActions = KeyboardActions(onDone = { submitEdit() })") &&
                dialog.contains("val submitEdit: () -> Unit = {") &&
                dialog.contains("onClick = submitEdit"),
        )
        assertTrue(
            "编辑保存须在合法校验后检查写盘结果并关闭弹窗收起键盘，写盘失败回滚并回焦链接输入框",
            dialog.contains("NetworkMediaHistoryPolicy.updateEntry(") &&
                dialog.contains("persistHistory(updated, false)") &&
                dialog.contains("if (result.saved)") &&
                dialog.contains("entries = result.entries") &&
                dialog.contains("editingEntryUrl = null") &&
                dialog.contains("editKeyboardController?.hide()") &&
                dialog.contains("editError = saveFailedNotice") &&
                dialog.contains("requestFocusOrFallback(editUrlFocusRequester)") &&
                dialog.contains("historyPersistMutex.withLock"),
        )
    }

    @Test
    fun history_write_failures_roll_back_state_and_surface_visible_notice() {
        val dialog = codeOf("ui/home/NetworkMediaDialog.kt")
        val store = codeOf("ui/home/NetworkMediaHistoryStore.kt")
        assertTrue(
            "持久化必须挂起等待写盘结果，失败回滚并触发 Snackbar 提示",
            dialog.contains("val persistHistory: suspend (") &&
                dialog.contains("persistNetworkMediaHistorySuspending(entries, updated)") &&
                dialog.contains("entries = result.entries") &&
                dialog.contains("if (!result.saved)") &&
                dialog.contains("showSaveFailedNotice()") &&
                dialog.contains("R.string.home_network_save_failed"),
        )
        assertTrue(
            "所有历史写盘必须在协程内经互斥锁串行执行，不得在主线程同步调用",
            dialog.contains("rememberCoroutineScope()") &&
                dialog.contains("snackbarScope.launch") &&
                dialog.contains("historyPersistMutex.withLock") &&
                Regex("""historyStore\.save\(""").findAll(dialog).count() == 1 &&
                dialog.contains("persistNetworkMediaHistorySuspending(entries, updated) { candidate ->") &&
                !dialog.contains("runCatching { historyStore.save"),
        )
        assertTrue(
            "主表单播放写盘失败必须以 Toast 提示而非静默",
            dialog.contains("if (!persistResult.saved)") &&
                dialog.contains("Toast.makeText(context, saveFailedNotice, Toast.LENGTH_LONG).show()"),
        )
        assertFalse(
            "不得再以 runCatching 吞掉写盘异常",
            dialog.contains("runCatching { historyStore.save(updated) }"),
        )
        assertTrue(
            "Store save 必须是挂起写盘：在 Dispatchers.IO 以 commit 检测失败并记录 AppLog",
            store.contains("suspend fun save(entries: List<NetworkMediaEntry>): Boolean") &&
                store.contains("withContext(Dispatchers.IO)") &&
                store.contains(".commit()") &&
                store.contains("AppLog.failure("),
        )
    }

    @Test
    fun home_rename_dialog_error_uses_merged_polite_live_region() {
        val dialogs = codeOf("ui/home/HomeDialogs.kt")
        val renameStart = dialogs.indexOf("internal fun RenameFolderDialog(")
        val renameEnd = dialogs.indexOf("internal fun FolderOrganizeConfirmDialog(", renameStart)
        assertTrue("应找到 RenameFolderDialog", renameStart >= 0 && renameEnd > renameStart)
        val rename = dialogs.substring(renameStart, renameEnd)
        assertTrue(
            "首页重命名输入错误态必须附加 mergeDescendants polite liveRegion 且唯一",
            Regex(
                """if \(errorMessage != null\) \{\s*Modifier\.semantics\(mergeDescendants = true\) \{\s*liveRegion = LiveRegionMode\.Polite\s*\}""",
            ).containsMatchIn(rename) &&
                Regex("""liveRegion = LiveRegionMode\.""").findAll(rename).count() == 1,
        )
    }

    @Test
    fun home_focus_records_last_requested_key_only_after_success_and_uses_delete_outline_icon() {
        val home = codeOf("ui/home/HomeScreen.kt")
        val components = codeOf("ui/home/HomeComponents.kt")
        assertTrue(
            "首页首焦必须仅在聚焦成功时写入 lastRequestedKey",
            home.contains("if (focused) lastRequestedKey = targetKey") &&
                !home.contains("lastRequestedKey = targetKey\n        withFrameNanos"),
        )
        assertFalse(
            "文件夹移除菜单不得再使用实心 Delete 图标",
            components.contains("imageVector = AppIcons.Delete,"),
        )
        assertTrue(
            "文件夹移除菜单统一使用 DeleteOutline",
            components.contains("imageVector = AppIcons.DeleteOutline"),
        )
    }

    @Test
    fun home_removed_folder_undo_is_targeted_and_new_snackbar_replaces_old() {
        val home = codeOf("ui/home/HomeScreen.kt")
        val viewModel = codeOf("ui/home/HomeViewModel.kt")
        assertTrue(
            "新的可撤销消息展示前必须 dismiss 当前 Snackbar 并取消旧展示协程",
            home.contains("snackbarHostState.currentSnackbarData?.dismiss()") &&
                home.contains("snackbarJobHolder.job?.cancel()") &&
                home.contains("snackbarJobHolder.job = snackbarScope.launch"),
        )
        assertTrue(
            "文件夹撤销必须按 message.undoFolderId 定向调用 undoRemovedFolder(folderId)",
            home.contains("HomeUndoAction.RESTORE_FOLDER -> message.undoFolderId?.let { folderId ->") &&
                home.contains("viewModel.undoRemovedFolder(folderId)"),
        )
        assertTrue(
            "HomeViewModel 必须按 folderId 保存快照并在可撤销消息携带目标 id",
            viewModel.contains("removedFolderUndoSnapshots") &&
                viewModel.contains("fun undoRemovedFolder(folderId: Long)") &&
                viewModel.contains("removedFolderUndoSnapshots[folderId] = snapshot") &&
                viewModel.contains("undoFolderId = undoFolderId"),
        )
    }

    @Test
    fun network_history_store_defers_shared_preferences_parse_until_first_access() {
        val store = codeOf("ui/home/NetworkMediaHistoryStore.kt")
        assertTrue(
            "SharedPreferences 句柄必须经 by lazy 首次读写时获取，组合期 remember 构造不读盘",
            store.contains("private val preferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED)") &&
                store.contains("appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)"),
        )
        assertFalse(
            "不得在构造期同步调用 getSharedPreferences",
            store.contains("private val preferences = context.applicationContext"),
        )
        val dialog = codeOf("ui/home/NetworkMediaDialog.kt")
        assertTrue(
            "历史首次加载必须在 Dispatchers.IO 中调用 load",
            dialog.contains("withContext(Dispatchers.IO)") && dialog.contains("historyStore.load()"),
        )
    }

    @Test
    fun network_history_row_actions_keep_control_gap_and_48dp_targets() {
        val dialog = codeOf("ui/home/NetworkMediaDialog.kt")
        val start = dialog.indexOf("private fun NetworkMediaHistoryActions(")
        assertTrue("找不到 NetworkMediaHistoryActions", start >= 0)
        val actions = dialog.substring(start)
        assertTrue(
            "历史行相邻图标操作按钮间距必须为 AppSpacing.controlGap (8dp)",
            actions.contains("horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)"),
        )
        assertTrue(
            "编辑/收藏/删除三个图标按钮保持 48dp 热区",
            Regex("""Modifier\s*\.?\s*size\(Spacing\.s48\)""").findAll(actions).count() >= 3,
        )
    }

    @Test
    fun home_settings_launch_marks_app_initiated_external_intent() {
        val home = codeOf("ui/home/HomeScreen.kt")
        val start = home.indexOf("private fun Context.openAppSettings()")
        assertTrue("找不到 openAppSettings", start >= 0)
        val block = home.substring(start)
        assertTrue(
            "系统设置 Intent 必须叠加 FLAG_ACTIVITY_NO_USER_ACTION 并经启动守卫标记",
            block.contains("markAppInitiatedExternalIntent(") &&
                block.contains("launchAppInitiatedExternalActivity { startActivity(intent) }"),
        )
        assertFalse(
            "不得直接裸调用 startActivity 启动外部 Activity",
            block.contains("startActivity(\n        Intent("),
        )
    }

    @Test
    fun url_field_error_is_announced_via_polite_live_region() {
        val dialog = codeOf("ui/home/NetworkMediaDialog.kt")
        assertTrue(
            "主链接输入框存在错误时必须声明 polite liveRegion 播报失焦校验失败原因",
            dialog.contains("if (errorMessage != null)") &&
                dialog.contains("Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }") &&
                dialog.contains("isError = errorMessage != null") &&
                dialog.contains("errorMessage = errorMessage"),
        )
        assertTrue(
            "编辑弹窗链接错误同样经 polite liveRegion 播报并接入 errorMessage 错误槽",
            dialog.contains("if (editUrlError != null || editError != null)") &&
                dialog.contains("errorMessage = editError ?: editUrlError"),
        )
    }
}
