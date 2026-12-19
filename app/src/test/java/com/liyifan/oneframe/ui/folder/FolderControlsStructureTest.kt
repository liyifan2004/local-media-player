/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取主源码 ui/folder/FolderControls.kt、FolderScreen.kt、FolderContent.kt
[OUTPUT]: 导出 FolderControlsStructureTest（筛选 FlowRow 换行与 8dp 间距、展开分组标题独占一行且收藏开关独立成行、默认折叠单行筛选入口与 rememberSaveable 展开状态、activeFolderFilterCount 纯规则、多选操作栏 FlowRow 换行无横向滚动与总时长 48dp 居中容器、空目录全隐藏态隐藏说明与前往隐藏媒体入口、当前目录隐藏计数来源及 AppNavHost 接线、筛选分组的 selectableGroup 带分组标题 contentDescription、面包屑与筛选行移入 Lazy 列表 header 首项而非 topBar、根路径返回描述与空态通用返回上一页文案、目录复用共享排序/播放队列/撤销提示组件与无私有副本、播放队列菜单在加载中/失败/不存在/folder 为空时隐藏且空目录保留导入入口、标记已播完与未播放常态进度确认使用 accent 而移除保留 error、AppTextButton 内联文字按钮不显式覆盖字号字重继承共享 labelLarge 的源码门禁）
[POS]: test/ui/folder 的目录筛选与顶栏布局结构门禁。锁定筛选默认折叠为单行紧凑入口且展开状态可保存、展开后每组以 Column 纵排组标题与 FlowRow 芯片、相邻可点控件间距 8dp、收藏开关独立成行、PlaybackFilter/MediaTypeFilter 分组语义可区分，多选操作栏在加权区域内 FlowRow 换行且不存在窄条横向滚动，锁定横屏/IME 下顶栏不再堆叠面包屑与筛选行而由列表首项承载，并锁定目录根路径返回描述与不存在/根目录空态使用通用返回上一页文案、队列主操作按状态显隐及多选标记已播完与未播放一致地经确认弹窗（默认聚焦取消、liveRegion、非危险确认色）二次确认，并锁定 AppTextButton 内联文字按钮不显式覆盖标签字号字重。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.domain.MediaTypeFilter
import com.liyifan.oneframe.domain.PlaybackFilter
import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FolderControlsStructureTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawCodeOf(relativePath: String): String = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
        KotlinSourceScanner.relativePath(it, mainJavaDir) == relativePath
    }.readText(Charsets.UTF_8)

    private fun codeOf(relativePath: String): String = KotlinSourceScanner.maskNonCode(rawCodeOf(relativePath))

    private fun blockStartingAt(source: String, openBraceIndex: Int): String {
        var depth = 0
        var index = openBraceIndex
        while (index < source.length) {
            when (source[index]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(openBraceIndex, index + 1)
                }
            }
            index++
        }
        return source.substring(openBraceIndex)
    }

    @Test
    fun folder_back_description_and_empty_states_use_previous_page_copy() {
        val screen = codeOf("ui/folder/FolderScreen.kt")
        assertTrue(
            "目录页根路径返回描述与空态按钮必须引用通用返回上一页资源",
            screen.contains("stringResource(R.string.folder_back)"),
        )
        assertFalse(
            "目录页不得继续使用返回媒体库文案",
            screen.contains("R.string.folder_back_to_library"),
        )
        val resDir = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        ).first { File(it, "values").isDirectory && File(it, "values-en").isDirectory }
        val zh = File(resDir, "values/strings_folder.xml").readText(Charsets.UTF_8)
        val en = File(resDir, "values-en/strings_folder.xml").readText(Charsets.UTF_8)
        assertTrue(
            "中文通用返回文案必须为返回上一页",
            zh.contains("""<string name="folder_back">返回上一页</string>"""),
        )
        assertTrue(
            "英文通用返回文案必须为 Back",
            en.contains("""<string name="folder_back">Back</string>"""),
        )
        assertTrue(
            "目录不存在说明必须指向返回上一页",
            zh.contains("返回上一页重新导入") && en.contains("Go back to import"),
        )
        assertTrue(
            "根目录空态说明必须指向返回上一页",
            zh.contains("返回上一页重新扫描") && en.contains("Go back to rescan"),
        )
    }

    @Test
    fun filter_chips_wrap_in_flow_row_instead_of_horizontal_scroll() {
        val code = codeOf("ui/folder/FolderControls.kt")
        val start = code.indexOf("internal fun FilterChipsRow(")
        val end = code.indexOf("internal fun ActiveFiltersSummaryRow(", start)
        assertTrue("应找到 FilterChipsRow", start >= 0 && end > start)
        val functionBody = code.substring(start, end)
        assertTrue("目录筛选芯片行必须使用 FlowRow 换行", functionBody.contains("FlowRow("))
        assertFalse("目录筛选芯片行不得继续使用横向滚动", functionBody.contains("horizontalScroll"))
    }

    @Test
    fun selection_action_bar_wraps_actions_in_flow_row_without_horizontal_scroll() {
        val code = codeOf("ui/folder/FolderSelectionActionBar.kt")
        val start = code.indexOf("internal fun SelectionActionBar(")
        assertTrue("应找到 SelectionActionBar", start >= 0)
        val bar = code.substring(start)
        assertFalse("多选操作栏不得使用窄条横向滚动隐藏操作", bar.contains("horizontalScroll"))
        assertFalse("多选操作栏不得依赖 rememberScrollState 横向滚动", bar.contains("rememberScrollState"))
        assertTrue(
            "多选操作栏在加权 FlowRow 内自动换行并保持 8dp 间距",
            bar.contains("FlowRow(") &&
                bar.contains("modifier = Modifier.weight(1f)") &&
                bar.contains("horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)") &&
                bar.contains("verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)"),
        )
        assertTrue(
            "多选操作栏保留 48dp 删除按钮、焦点 requester 与语义描述",
            bar.contains("AppFocusIconButton(") &&
                bar.contains("removeFocusRequester") &&
                bar.contains("stateDescription = removeStateDescription") &&
                bar.contains("contentDescription = selectionCountDescription") &&
                bar.contains("liveRegion = LiveRegionMode.Polite"),
        )
        assertTrue(
            "总时长文本必须置于 48dp 最小高度居中容器与 48dp 按钮顶行对齐",
            Regex("""if \(summary\.totalDurationMs > 0L\) \{\s*Box\(\s*modifier = Modifier\.heightIn\(min = AppComponentTokens\.TouchTarget\),\s*contentAlignment = Alignment\.Center,\s*\)\s*\{\s*Text\(""")
                .containsMatchIn(bar),
        )
    }

    @Test
    fun empty_directory_hidden_state_links_to_hidden_media_in_both_locales() {
        val screen = codeOf("ui/folder/FolderScreen.kt")
        val viewModel = codeOf("ui/folder/FolderViewModel.kt")
        assertTrue(
            "空目录 hiddenCount 大于 0 时展示隐藏说明与前往隐藏媒体主按钮",
            screen.contains("uiState.hiddenCount") &&
                screen.contains("R.string.folder_hidden_empty_title") &&
                screen.contains("R.plurals.folder_hidden_empty_description") &&
                screen.contains("R.string.folder_hidden_empty_open_hidden") &&
                screen.contains("onClick = onOpenHidden"),
        )
        assertTrue(
            "空目录隐藏计数按当前文件夹当前目录子树隐藏条目统计，不使用全库隐藏计数",
            viewModel.contains("repository.observeHiddenItems()") &&
                viewModel.contains("RelativeFolderTree.isWithinDirectory(item.parentPath, content.normalizedPath)") &&
                !viewModel.contains("observeHiddenCount"),
        )
        val nav = codeOf("ui/navigation/AppNavHost.kt")
        assertTrue(
            "AppNavHost 为目录路由注入隐藏媒体页跳转",
            nav.contains("onOpenHidden = { navController.navigate(Routes.HIDDEN) }"),
        )
        val resDir = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        ).first { File(it, "values").isDirectory && File(it, "values-en").isDirectory }
        val zh = File(resDir, "values/strings_folder.xml").readText(Charsets.UTF_8)
        val en = File(resDir, "values-en/strings_folder.xml").readText(Charsets.UTF_8)
        listOf(
            "folder_hidden_empty_title",
            "folder_hidden_empty_description",
            "folder_hidden_empty_open_hidden",
        ).forEach { key ->
            assertTrue("中文缺少 $key", zh.contains("\"$key\""))
            assertTrue("英文缺少 $key", en.contains("\"$key\""))
        }
        assertTrue("中文说明隐藏媒体恢复路径", zh.contains("隐藏的媒体"))
        assertTrue("英文说明隐藏媒体恢复路径", en.contains("Hidden media"))
    }

    @Test
    fun filter_chips_use_eight_dp_spacing_between_adjacent_controls() {
        val code = codeOf("ui/folder/FolderControls.kt")
        val start = code.indexOf("internal fun FilterChipsRow(")
        val end = code.indexOf("internal fun ActiveFiltersSummaryRow(", start)
        assertTrue("应找到 FilterChipsRow", start >= 0 && end > start)
        val functionBody = code.substring(start, end)
        assertTrue(
            "筛选芯片 FlowRow 横向与纵向间距必须均为 8dp",
            Regex("""verticalArrangement = Arrangement\.spacedBy\(Spacing\.s8\)""")
                .findAll(functionBody).count() >= 3 &&
                Regex("""horizontalArrangement = Arrangement\.spacedBy\(Spacing\.s8\)""")
                    .findAll(functionBody).count() >= 3,
        )
        assertFalse(
            "筛选芯片 FlowRow 不得保留 4dp 纵向间距",
            functionBody.contains("verticalArrangement = Arrangement.spacedBy(Spacing.s4)"),
        )
        val searchControls = codeOf("ui/search/SearchFilterControls.kt")
        assertTrue(
            "搜索筛选 FlowRow 纵向间距必须为 8dp 且不保留 4dp",
            Regex("""verticalArrangement = Arrangement\.spacedBy\(Spacing\.s8\)""")
                .findAll(searchControls).count() >= 2 &&
                !searchControls.contains("verticalArrangement = Arrangement.spacedBy(Spacing.s4)"),
        )
    }

    @Test
    fun filter_groups_expose_distinct_group_titles_as_content_description() {
        val code = codeOf("ui/folder/FolderControls.kt")
        val start = code.indexOf("internal fun FilterChipsRow(")
        assertTrue("应找到 FilterChipsRow", start >= 0)
        val functionBody = code.substring(start, code.indexOf("internal fun ActiveFiltersSummaryRow(", start))
        assertTrue(
            "播放状态分组 selectableGroup 必须带播放分组标题 contentDescription",
            Regex("""\.selectableGroup\(\)\s*\.semantics \{ contentDescription = playbackGroupLabel \}""")
                .containsMatchIn(functionBody),
        )
        assertTrue(
            "媒体类型分组 selectableGroup 必须带类型分组标题 contentDescription",
            Regex("""\.selectableGroup\(\)\s*\.semantics \{ contentDescription = mediaTypeGroupLabel \}""")
                .containsMatchIn(functionBody),
        )
        assertTrue(
            "分组标题取自 folder_filter_group_playback 与 folder_filter_group_type 资源",
            functionBody.contains("R.string.folder_filter_group_playback") &&
                functionBody.contains("R.string.folder_filter_group_type"),
        )
    }

    @Test
    fun filter_chips_collapse_to_single_compact_trigger_and_expand_with_saved_state() {
        val code = codeOf("ui/folder/FolderControls.kt")
        val screen = codeOf("ui/folder/FolderScreen.kt")
        val start = code.indexOf("internal fun FilterChipsRow(")
        assertTrue("应找到 FilterChipsRow", start >= 0)
        val functionBody = code.substring(start, code.indexOf("internal fun ActiveFiltersSummaryRow(", start))
        val toggleStart = code.indexOf("internal fun FolderFilterToggle(")
        assertTrue("应找到 FolderFilterToggle", toggleStart in 0 until start)
        val toggleBody = code.substring(toggleStart, start)
        assertTrue(
            "展开状态可由调用方托管，未托管时以 rememberSaveable 保存",
            functionBody.contains("var internalExpanded by rememberSaveable { mutableStateOf(false) }") &&
                functionBody.contains("expanded: Boolean? = null") &&
                screen.contains("var filtersExpanded by rememberSaveable { mutableStateOf(false) }"),
        )
        assertTrue(
            "折叠入口为单行紧凑筛选按钮并显示激活筛选计数",
            toggleBody.contains("AppClickableSurface(") &&
                toggleBody.contains("AppIcons.FilterList") &&
                toggleBody.contains("R.string.folder_filter_expand") &&
                toggleBody.contains("R.string.folder_filter_expand_with_count"),
        )
        assertTrue(
            "折叠入口提供 Button 角色、48dp 触达与展开/收起 stateDescription",
            toggleBody.contains("heightIn(min = AppComponentTokens.TouchTarget)") &&
                toggleBody.contains(".semantics { stateDescription = filterToggleState }") &&
                toggleBody.contains("R.string.folder_filter_expanded") &&
                toggleBody.contains("R.string.folder_filter_collapsed"),
        )
        assertTrue(
            "仅在展开后渲染完整 FlowRow 筛选芯片组",
            functionBody.contains("if (filtersExpanded) {") &&
                functionBody.indexOf("FlowRow(") > functionBody.indexOf("if (filtersExpanded) {"),
        )
        assertEquals(
            0,
            activeFolderFilterCount(
                playbackFilter = PlaybackFilter.ALL,
                mediaTypeFilter = MediaTypeFilter.ALL,
                onlyFavorites = false,
                selectedTagId = null,
            ),
        )
        assertEquals(
            1,
            activeFolderFilterCount(
                playbackFilter = PlaybackFilter.UNWATCHED,
                mediaTypeFilter = MediaTypeFilter.ALL,
                onlyFavorites = false,
                selectedTagId = null,
            ),
        )
        assertEquals(
            2,
            activeFolderFilterCount(
                playbackFilter = PlaybackFilter.ALL,
                mediaTypeFilter = MediaTypeFilter.VIDEO,
                onlyFavorites = true,
                selectedTagId = null,
            ),
        )
        assertEquals(
            3,
            activeFolderFilterCount(
                playbackFilter = PlaybackFilter.WATCHED,
                mediaTypeFilter = MediaTypeFilter.AUDIO,
                onlyFavorites = false,
                selectedTagId = 7L,
            ),
        )
    }

    @Test
    fun breadcrumb_and_active_filters_stay_in_list_header_while_filter_entry_moves_to_toolbar() {
        val screen = codeOf("ui/folder/FolderScreen.kt")
        val topBarIndex = screen.indexOf("topBar = {")
        assertTrue("应找到 topBar", topBarIndex >= 0)
        val topBarBody = blockStartingAt(screen, topBarIndex + "topBar = ".length)
        assertFalse("topBar 不得再包含 BreadcrumbBar", topBarBody.contains("BreadcrumbBar("))
        assertFalse("topBar 不得再包含 ActiveFiltersSummaryRow", topBarBody.contains("ActiveFiltersSummaryRow("))
        assertTrue("筛选入口位于工具栏同一行", topBarBody.contains("FolderFilterToggle("))
        assertTrue("筛选面板只在展开时出现在工具栏下方", topBarBody.contains("if (showFilterEntry && filtersExpanded) {"))

        val headerIndex = screen.indexOf("val listHeader:")
        assertTrue("FolderScreen 应构建 listHeader 首项内容", headerIndex >= 0)
        val headerSlice = blockStartingAt(screen, screen.indexOf("} else {", headerIndex) + "} else ".length)
        assertTrue(headerSlice.contains("BreadcrumbBar("))
        assertTrue(headerSlice.contains("ActiveFiltersSummaryRow("))
        assertFalse("筛选入口不再占用列表首项", headerSlice.contains("FilterChipsRow("))
        assertTrue(
            "网格与列表内容都必须接收 header 槽位",
            Regex("""header\s*=\s*listHeader""").findAll(screen).count() >= 2,
        )

        val content = rawCodeOf("ui/folder/FolderContent.kt")
        assertTrue(
            "网格内容把 header 作为 Lazy 首项渲染",
            content.contains("key = \"folder-header\"") &&
                content.contains("span = { GridItemSpan(maxLineSpan) }") &&
                content.contains("headerContent()"),
        )
        assertTrue(
            "列表内容把 header 作为 Lazy 首项渲染",
            Regex("""item\(key = "folder-header", contentType = "header"\)""").containsMatchIn(content),
        )
    }

    @Test
    fun expanded_filters_stack_group_titles_and_keep_favorites_in_own_row() {
        val code = codeOf("ui/folder/FolderControls.kt")
        val start = code.indexOf("internal fun FilterChipsRow(")
        assertTrue("应找到 FilterChipsRow", start >= 0)
        val functionBody = code.substring(start, code.indexOf("internal fun ActiveFiltersSummaryRow(", start))
        val expandedStart = functionBody.indexOf("if (filtersExpanded) {")
        assertTrue("应找到展开筛选区", expandedStart >= 0)
        val expanded = blockStartingAt(functionBody, functionBody.indexOf('{', expandedStart))
        val playbackTitle = expanded.indexOf("text = playbackGroupLabel")
        val playbackFlow = expanded.indexOf("contentDescription = playbackGroupLabel")
        val playbackChips = expanded.indexOf("PlaybackFilter.entries")
        assertTrue(
            "播放状态组标题必须独占一行并位于芯片 FlowRow 之前",
            playbackTitle in 0 until playbackFlow && playbackFlow < playbackChips,
        )
        val typeTitle = expanded.indexOf("text = mediaTypeGroupLabel")
        val typeFlow = expanded.indexOf("contentDescription = mediaTypeGroupLabel")
        val typeChips = expanded.indexOf("MediaTypeFilter.entries")
        assertTrue(
            "媒体类型组标题必须独占一行并位于芯片 FlowRow 之前",
            typeTitle in 0 until typeFlow && typeFlow < typeChips,
        )
        assertTrue(
            "展开筛选区必须按组使用 Column 纵向 8dp 间距",
            expanded.contains("Column(") &&
                Regex("""verticalArrangement = Arrangement\.spacedBy\(Spacing\.s8\)""")
                    .findAll(expanded).count() >= 3,
        )
        val favoritesFlowStart = expanded.indexOf("FlowRow(", expanded.indexOf("MediaTypeFilter.entries"))
        val typeFlowStart = expanded.lastIndexOf("FlowRow(", typeChips)
        val typeFlowBlock = expanded.substring(typeFlowStart, favoritesFlowStart)
        assertTrue("媒体类型 FlowRow 必须包含媒体类型芯片", typeFlowBlock.contains("MediaTypeFilter.entries"))
        assertFalse(
            "收藏开关不得被放进媒体类型芯片组",
            typeFlowBlock.contains("FilterToggleChip("),
        )
        val favoritesBlock = expanded.substring(favoritesFlowStart)
        assertTrue(
            "收藏开关必须独立成组/行并复用 FilterToggleChip",
            favoritesFlowStart > typeChips && favoritesBlock.contains("FilterToggleChip("),
        )
    }

    @Test
    fun folder_uses_shared_sort_queue_menus_and_undo_snackbar() {
        val controls = rawCodeOf("ui/folder/FolderControls.kt")
        assertFalse(
            "FolderControls 不得再保留私有排序与播放队列菜单副本",
            controls.contains("fun sortStateDescription(") ||
                controls.contains("fun SortMenuOption(") ||
                controls.contains("fun PlayQueueMenu(") ||
                controls.contains("fun sortFieldLabelText("),
        )
        val screen = codeOf("ui/folder/FolderScreen.kt")
        assertTrue(
            "目录页必须复用共享 AppSortMenu 与 AppPlayQueueMenu",
            screen.contains("AppSortMenu(") &&
                screen.contains("AppPlayQueueMenu(") &&
                screen.contains("AppPlayQueueMenuItem("),
        )
        assertTrue(
            "加载中、加载失败、不存在或 folder 为空时不得展示播放队列主操作，正常空目录仍保留导入入口",
            Regex(
                """val showQueueMenu = folder != null &&\s*!uiState\.isLoading &&\s*!uiState\.loadFailed &&\s*!uiState\.notFound""",
            ).containsMatchIn(screen) &&
                screen.contains("if (showQueueMenu) {") &&
                screen.substringAfter("if (showQueueMenu) {").substringBefore("if (folder != null) {")
                    .contains("enabled = !isImportingPlaylist"),
        )
        assertTrue(
            "目录页消息必须映射共享 AppUndoSnackbarMessage 并经 showAppUndoSnackbar 展示与 AppUndoSnackbarHost 渲染",
            screen.contains("toAppUndoSnackbarMessage(") &&
                screen.contains("showAppUndoSnackbar(") &&
                screen.contains("AppUndoSnackbarHost(hostState = snackbarHostState)"),
        )
        val messages = codeOf("ui/folder/FolderMessages.kt")
        assertTrue(
            "FolderMessages 只保留消息到共享模型的映射，不得再直接操作 SnackbarHostState",
            messages.contains("AppUndoSnackbarMessage") &&
                messages.contains("resolveAppSnackbarText(") &&
                !messages.contains("SnackbarHostState") &&
                !messages.contains("showSnackbar(") &&
                !messages.contains("currentSnackbarData"),
        )
    }

    @Test
    fun mark_watched_uses_confirmation_dialog_consistent_with_mark_unwatched() {
        val controls = codeOf("ui/folder/FolderConfirmDialogs.kt")
        val dialogStart = controls.indexOf("internal fun MarkWatchedConfirmDialog(")
        assertTrue("应找到 MarkWatchedConfirmDialog", dialogStart >= 0)
        val dialogBlock = controls.substring(dialogStart)
        assertTrue(
            "标记已播完确认弹窗必须默认聚焦取消、正文 polite liveRegion 且确认使用非危险 accent 色",
            dialogBlock.contains("initialFocus = AlertDialogInitialFocus.DISMISS") &&
                dialogBlock.contains("liveRegion = LiveRegionMode.Polite") &&
                dialogBlock.contains("Text(confirmText, color = appColors.accent)") &&
                !dialogBlock.contains("Text(confirmText, color = appColors.error)") &&
                dialogBlock.contains("folder_mark_watched_dialog_title") &&
                dialogBlock.contains("folder_mark_watched_dialog_message") &&
                dialogBlock.contains("folder_mark_watched_dialog_confirm_state_description"),
        )
        val unwatchedStart = controls.indexOf("internal fun MarkUnwatchedConfirmDialog(")
        assertTrue("应找到 MarkUnwatchedConfirmDialog", unwatchedStart >= 0)
        val unwatchedBlock = controls.substring(unwatchedStart, dialogStart)
        assertTrue(
            "标记未播放确认弹窗必须默认聚焦取消、正文 polite liveRegion 且确认使用非危险 accent 色",
            unwatchedBlock.contains("initialFocus = AlertDialogInitialFocus.DISMISS") &&
                unwatchedBlock.contains("liveRegion = LiveRegionMode.Polite") &&
                unwatchedBlock.contains("Text(confirmText, color = appColors.accent)") &&
                !unwatchedBlock.contains("Text(confirmText, color = appColors.error)"),
        )
        val removeStart = controls.indexOf("internal fun RemoveSelectedMediaDialog(")
        val removeEnd = controls.indexOf("internal fun MarkUnwatchedConfirmDialog(", removeStart)
        assertTrue(
            "移除媒体的破坏性确认按钮保留错误色",
            removeStart >= 0 &&
                removeEnd > removeStart &&
                controls.substring(removeStart, removeEnd)
                    .contains("Text(confirmText, color = appColors.error)"),
        )
        val screen = codeOf("ui/folder/FolderScreen.kt")
        assertTrue(
            "FolderScreen 必须以 rememberSaveable 保存标记已播完确认弹窗状态并在选择清空时复位",
            screen.contains("var showMarkWatchedDialog by rememberSaveable { mutableStateOf(false) }") &&
                screen.contains("showMarkWatchedDialog = false"),
        )
        assertTrue(
            "多选操作栏请求标记已播完必须先打开确认弹窗而非直接写入进度",
            screen.contains("onRequestMarkWatched = {") &&
                screen.contains("if (selectedMediaIds.isNotEmpty()) showMarkWatchedDialog = true") &&
                !screen.contains("onRequestMarkWatched = onMarkSelectedWatched"),
        )
        assertTrue(
            "确认弹窗确认后才调用 onMarkSelectedWatched 并归还更多操作触发焦点",
            screen.contains("MarkWatchedConfirmDialog(") &&
                screen.contains("returnFocusRequester = selectionMoreFocusRequester") &&
                screen.contains("onMarkSelectedWatched()"),
        )
    }

    @Test
    fun text_buttons_in_folder_controls_inherit_shared_label_large_style() {
        val source = rawCodeOf("ui/folder/FolderControls.kt")
        val blocks = KotlinSourceScanner.callBlocks(source, "AppTextButton")
        assertTrue("FolderControls 应包含 AppTextButton 调用", blocks.isNotEmpty())
        val clearFilterBlock = blocks.firstOrNull { it.text.contains("folder_clear_filters") }
        assertTrue("应找到清除筛选文字按钮", clearFilterBlock != null)
        blocks.forEach { block ->
            assertFalse(
                "AppTextButton 文案不得显式覆盖 typography.label 或字重，应继承共享 labelLarge",
                Regex("""MaterialTheme\.typography\.label|\bfontWeight\b""").containsMatchIn(block.text),
            )
        }
    }
}
