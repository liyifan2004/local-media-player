/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner；依赖主源码 domain（ScreenLayoutPolicy、ScreenWidthClass、MediaType）、data.MediaItemEntity 与 ui.folder 纯规则 shouldUseFolderDualPane、resolveFolderDetailPath、deriveFolderDetailItems，并读取 ui/folder 下 FolderScreen.kt、FolderDualPane.kt、FolderMediaItems.kt、FolderUiState.kt、FolderViewModel.kt 源码
[OUTPUT]: 导出 FolderDualPaneLayoutTest（展开宽度双窗格纯规则：宽度分级判定、详情子文件夹直接子级校验、详情媒体集合推导；以及 FolderScreen 双窗格接线、FolderDualPane 复用共享行与媒体渲染、SubfolderListRow selectable/Role.Tab 语义与紧凑路径保留、ViewModel detailSubfolderPath 持久化与可见媒体操作的源码门禁，7 个用例）
[POS]: test/ui/folder 的展开宽度列表-详情双窗格门禁。锁定仅 ScreenWidthClass.EXPANDED（≥840dp）启用双窗格、紧凑/中等宽度保留原整页网格/列表路径，左栏复用 SubfolderListRow 以 selectable(Role.Tab) 表达选中并 48dp 触达，右栏复用 FolderGridContent/FolderListContent 渲染 detailItems，点击子文件夹只更新 ViewModel detailSubfolderPath 不导航，多选与播放队列操作统一使用详情可见媒体集合，且选中变化不触发首焦。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.ScreenWidthClass
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderDualPaneLayoutTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawCodeOf(relativePath: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == relativePath }
            .readText(Charsets.UTF_8)

    private fun codeOf(relativePath: String): String =
        KotlinSourceScanner.maskNonCode(rawCodeOf(relativePath))

    private fun mediaItem(id: Long, parentPath: String): MediaItemEntity = MediaItemEntity(
        id = id,
        folderId = 1L,
        uri = "content://media/$id",
        title = "Item $id",
        fileName = "item_$id.mp4",
        mediaType = MediaType.VIDEO,
        durationMs = 60_000L,
        sizeBytes = 1_000L,
        relativePath = if (parentPath.isEmpty()) "item_$id.mp4" else "$parentPath/item_$id.mp4",
        parentPath = parentPath,
        addedAt = id,
    )

    @Test
    fun dual_pane_enabled_only_at_expanded_width() {
        assertFalse(shouldUseFolderDualPane(ScreenWidthClass.COMPACT))
        assertFalse(shouldUseFolderDualPane(ScreenWidthClass.MEDIUM))
        assertTrue(shouldUseFolderDualPane(ScreenWidthClass.EXPANDED))
        assertFalse("839dp 仍属中等宽度保持单栏", shouldUseFolderDualPane(ScreenLayoutPolicy.widthClass(839f)))
        assertTrue("840dp 起进入展开宽度双窗格", shouldUseFolderDualPane(ScreenLayoutPolicy.widthClass(840f)))
    }

    @Test
    fun detail_path_only_accepts_direct_child_subfolders() {
        assertEquals("", resolveFolderDetailPath("", "", listOf("Season")))
        assertEquals(
            "Season",
            resolveFolderDetailPath("", "/Season/", listOf("Season", "Extras")),
        )
        assertEquals(
            "Season/Extras",
            resolveFolderDetailPath("Season", "Season/Extras", listOf("Season/Extras")),
        )
        assertEquals(
            "嵌套路径不得作为根目录直接子文件夹",
            "",
            resolveFolderDetailPath("", "Season/Extras", listOf("Season", "Season/Extras")),
        )
        assertEquals("", resolveFolderDetailPath("", "Missing", listOf("Season")))
    }

    @Test
    fun detail_items_merge_current_directory_and_selected_subfolder_media() {
        val currentItems = listOf(mediaItem(1L, ""), mediaItem(2L, ""))
        val seasonItems = listOf(mediaItem(4L, "Season"))
        assertEquals(
            "未选中子文件夹时右栏仅显示当前目录直接媒体",
            currentItems,
            deriveFolderDetailItems(currentItems, seasonItems, ""),
        )
        assertEquals(
            "选中子文件夹时追加上该子文件夹的直接媒体",
            currentItems + seasonItems,
            deriveFolderDetailItems(currentItems, seasonItems, "Season"),
        )
        assertTrue(deriveFolderDetailItems(emptyList(), emptyList(), "Season").isEmpty())
    }

    @Test
    fun folder_screen_and_route_gate_dual_pane_through_window_size() {
        val screen = codeOf("ui/folder/FolderScreen.kt")
        val routeStart = screen.indexOf("fun FolderRoute(")
        val screenStart = screen.indexOf("internal fun FolderScreen(")
        assertTrue("应找到 FolderRoute 与 FolderScreen", routeStart >= 0 && screenStart > routeStart)
        val route = screen.substring(routeStart, screenStart)
        assertTrue(
            "FolderRoute 必须经 rememberAppWindowSize 与 shouldUseFolderDualPane 判定双窗格",
            route.contains("rememberAppWindowSize()") &&
                route.contains("val dualPane = shouldUseFolderDualPane(windowSize.widthClass)") &&
                route.contains("val visibleItems = if (dualPane) uiState.detailItems else uiState.items"),
        )
        assertTrue(
            "FolderRoute 在回落紧凑宽度时清空详情选中",
            route.contains("LaunchedEffect(dualPane)") &&
                route.contains("if (!dualPane) viewModel.clearDetailSubfolder()"),
        )
        assertTrue(
            "FolderRoute 的播放队列交接、播放全部与导出均使用当前可见媒体集合 visibleItems",
            route.contains("mediaIds = visibleItems.map { item -> item.id }") &&
                route.contains("visibleItems.map { item ->") &&
                route.contains("M3uEntry(title = item.title, uri = item.uri, durationMs = item.durationMs)") &&
                route.contains("val visibleIds = visibleItems.map { item -> item.id }"),
        )
        val body = screen.substring(screenStart)
        assertTrue(
            "FolderScreen 必须经 rememberAppWindowSize 与 shouldUseFolderDualPane 判定双窗格",
            body.contains("rememberAppWindowSize()") &&
                body.contains("val dualPane = shouldUseFolderDualPane(windowSize.widthClass)") &&
                body.contains("val visibleItems = if (dualPane) uiState.detailItems else uiState.items"),
        )
        assertTrue(
            "展开宽度正常内容分支渲染 FolderDualPane，紧凑宽度仍走原 FolderGridContent/FolderListContent 分支",
            body.contains("if (dualPane) {") &&
                body.contains("FolderDualPane(") &&
                body.contains("detailHeader = detailHeader") &&
                body.contains("} else if (uiState.gridMode) {") &&
                body.contains("header = listHeader"),
        )
        assertTrue(
            "多选目标、播放队列计数、导出与进入多选入口使用 visibleItems（紧凑宽度等同 uiState.items）",
            body.contains("val selectionTargets = remember(visibleItems)") &&
                body.contains("val visibleMediaCount = visibleItems.size") &&
                body.contains("if (visibleItems.isNotEmpty()) {"),
        )
        assertTrue(
            "FolderUiActions 暴露 onSelectDetailSubfolder 并由 FolderRoute 接线到 ViewModel",
            screen.contains("val onSelectDetailSubfolder: (String) -> Unit = {}") &&
                route.contains("onSelectDetailSubfolder = viewModel::selectDetailSubfolder"),
        )
        assertTrue(
            "业务首焦 key 仍仅由 currentPath 决定，选中详情子文件夹不抢右栏首项焦点",
            KotlinSourceScanner.stripComments(rawCodeOf("ui/folder/FolderScreen.kt"))
                .contains("else -> \"content:\${uiState.currentPath}\""),
        )
        assertTrue(
            "必须提供展开宽度页面级 @Preview",
            screen.contains("@Preview(showBackground = true, widthDp = 1280, heightDp = 800)") &&
                screen.contains("private fun FolderScreenDualPanePreview()"),
        )
    }

    @Test
    fun folder_dual_pane_reuses_shared_subfolder_rows_and_media_content() {
        val pane = codeOf("ui/folder/FolderDualPane.kt")
        assertTrue(
            "左栏复用 BreadcrumbBar、返回上级行与 SubfolderListRow 共享行视觉",
            pane.contains("BreadcrumbBar(") &&
                pane.contains("R.string.folder_back_to_parent") &&
                pane.contains("SubfolderListRow("),
        )
        assertTrue(
            "左栏子文件夹行仅更新详情选中不导航，多选态沿用禁用语义",
            pane.contains("selected = subfolder.path == uiState.detailSubfolderPath") &&
                pane.contains("enabled = !uiState.selectionMode") &&
                pane.contains("onClick = { onSelectSubfolder(subfolder.path) }") &&
                pane.contains("onSelectSubfolder = actions.onSelectDetailSubfolder"),
        )
        assertTrue(
            "右栏复用 FolderGridContent 与 FolderListContent 渲染详情媒体并传递筛选 header",
            pane.contains("FolderGridContent(") &&
                pane.contains("FolderListContent(") &&
                pane.contains("header = detailHeader") &&
                pane.contains("subfolders = emptyList()") &&
                pane.contains("items = visibleItems"),
        )
        assertTrue(
            "两栏各自声明 focusGroup 与左栏 selectableGroup 提供可聚焦区与列表选中语义",
            Regex("""\.focusGroup\(\)""").findAll(pane).count() >= 2 &&
                pane.contains(".selectableGroup()"),
        )
        assertFalse(
            "双窗格布局不得另起一套按键/焦点方案",
            pane.contains("onPreviewKeyEvent") || pane.contains("FocusRequester("),
        )
    }

    @Test
    fun subfolder_row_uses_selectable_tab_for_dual_pane_and_keeps_compact_clickable_path() {
        val items = codeOf("ui/folder/FolderMediaItems.kt")
        val start = items.indexOf("internal fun SubfolderListRow(")
        val end = items.indexOf("internal fun MediaListRow(", start)
        assertTrue("应找到 SubfolderListRow", start >= 0 && end > start)
        val row = items.substring(start, end)
        assertTrue(
            "SubfolderListRow 支持可选 selected 参数且默认 null 保持原行为",
            row.contains("selected: Boolean? = null") &&
                row.contains("if (selected != null) {"),
        )
        assertTrue(
            "双窗格选中态经 selectable(Role.Tab) 暴露选中语义与共享焦点环",
            row.contains(".selectable(") &&
                row.contains("selected = selected") &&
                row.contains("role = Role.Tab") &&
                row.contains("interactionSource = interactionSource") &&
                row.contains("indication = focusIndication"),
        )
        assertTrue(
            "选中子文件夹使用 accentContainer 底与紧凑 accent 描边且保持 48dp 最小触达",
            row.contains("background(appColors.accentContainer, shape)") &&
                row.contains("AppComponentTokens.SelectionBorderWidthCompact") &&
                row.contains("heightIn(min = AppComponentTokens.TouchTarget)"),
        )
        assertTrue(
            "紧凑单栏路径继续使用 clickable(Role.Button) 与打开文件夹动作标签",
            row.contains(".clickable(") &&
                row.contains("role = Role.Button") &&
                row.contains("R.string.folder_action_open_folder"),
        )
    }

    @Test
    fun viewmodel_keeps_detail_subfolder_state_for_all_visible_media_actions() {
        val uiState = codeOf("ui/folder/FolderUiState.kt")
        assertTrue(
            "FolderUiState 暴露 detailSubfolderPath 与 detailItems",
            uiState.contains("val detailSubfolderPath: String") &&
                uiState.contains("val detailItems: List<MediaItemEntity>"),
        )
        val viewModel = codeOf("ui/folder/FolderViewModel.kt")
        assertTrue(
            "ViewModel 持有 detailSubfolderPath 流与选择/清空入口并持久化到 SavedStateHandle",
            viewModel.contains("private val detailSubfolderPath = MutableStateFlow(") &&
                viewModel.contains("fun selectDetailSubfolder(path: String)") &&
                viewModel.contains("fun clearDetailSubfolder()") &&
                viewModel.contains("STATE_DETAIL_SUBFOLDER_PATH") &&
                viewModel.contains("handle[STATE_DETAIL_SUBFOLDER_PATH] = detailSubfolderPath.value"),
        )
        val rawViewModel = KotlinSourceScanner.stripComments(rawCodeOf("ui/folder/FolderViewModel.kt"))
        assertTrue(
            "目录切换与返回上级清空详情选中，搜索态回落空串并复用详情集合推导",
            rawViewModel.contains("detailSubfolderPath.value = \"\"") &&
                viewModel.contains("resolveFolderDetailPath(") &&
                viewModel.contains("deriveFolderDetailItems("),
        )
        assertTrue(
            "所有可见媒体选择与批量操作统一经 activeItems 取详情合并集合或当前 items",
            viewModel.contains("private fun FolderUiState.activeItems()") &&
                viewModel.contains("val target = uiState.value.activeItems()") &&
                viewModel.contains("val targets = uiState.value.activeItems()") &&
                viewModel.contains("state.activeItems().map { it.toSelectionTarget() }"),
        )
    }
}
