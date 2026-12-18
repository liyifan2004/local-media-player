/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/folder/FolderMediaItems.kt、ui/folder/FolderMediaGridTile.kt 与 ui/folder/FolderScreen.kt
[OUTPUT]: 导出 FolderVisualModernizationTest（子文件夹卡与媒体网格卡描边收敛与圆角统一、目录顶栏排序/视图胶囊工具栏分组与相邻按钮间距、多按钮空态等宽全宽按钮与顶栏复数计数副标题、目录动态顶栏高度写入 AppTopBarObstruction 并重置，6 个用例）
[POS]: test/ui/folder 的目录页视觉现代化源码门禁。锁定网格卡去常态描边改底色分层、圆角统一为 16dp，并锁定共享排序菜单与视图切换收进顶栏下方胶囊分组工具栏且保持 8dp 间距、目录搜索/多选操作栏实测高度写入 AppTopBarObstruction 供更新横幅避让。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FolderVisualModernizationTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun subfolder_and_media_grid_tiles_are_borderless_with_unified_large_radius() {
        val items = codeOf("ui/folder/FolderMediaItems.kt")
        val start = items.indexOf("internal fun SubfolderGridTile(")
        val end = items.indexOf("internal fun SubfolderListRow(", start)
        assertTrue("应找到 SubfolderGridTile", start >= 0 && end > start)
        val tile = items.substring(start, end)
        assertFalse("子文件夹网格卡不得再使用外框描边", tile.contains("BorderStroke") || tile.contains("border ="))
        assertTrue(
            "子文件夹网格卡必须使用 shapes.large 圆角与 surface 底色",
            tile.contains("shape = MaterialTheme.shapes.large") && tile.contains("color = appColors.surface"),
        )
        assertTrue(
            "子文件夹图标必须置于 surfaceElevated 圆角瓦片",
            tile.contains("appColors.surfaceElevated") && tile.contains("MaterialTheme.shapes.small"),
        )
        assertTrue(
            "子文件夹标题必须使用 titleMedium",
            tile.contains("style = MaterialTheme.typography.titleMedium"),
        )

        val grid = codeOf("ui/folder/FolderMediaGridTile.kt")
        assertTrue(
            "媒体网格卡与缩略图必须统一 shapes.large 圆角",
            grid.contains("val shape = MaterialTheme.shapes.large") &&
                grid.contains("shape = shape,"),
        )
        assertTrue(
            "媒体网格卡仅选中态使用 accent 边框",
            Regex("""if \(isSelected\) \{\s*Modifier\.border\(""").containsMatchIn(grid) &&
                !grid.contains("BorderStroke(AppComponentTokens.CardBorderWidth"),
        )
    }

    @Test
    fun folder_multi_action_empty_state_uses_full_width_equal_buttons() {
        val content = codeOf("ui/folder/FolderContent.kt")
        val searchStart = content.indexOf("private fun SearchEmptyState(")
        val searchEnd = content.indexOf("@OptIn(ExperimentalComposeUiApi::class)", searchStart)
        assertTrue("应找到 SearchEmptyState", searchStart >= 0 && searchEnd > searchStart)
        val searchEmpty = content.substring(searchStart, searchEnd)
        assertTrue(
            "清除搜索与清除筛选双按钮空态动作容器必须全宽",
            searchEmpty.contains("modifier = Modifier.fillMaxWidth(),") &&
                searchEmpty.contains("horizontalAlignment = Alignment.CenterHorizontally"),
        )
        assertTrue(
            "双按钮时主按钮与次按钮均全宽等宽，单按钮保持紧凑居中",
            searchEmpty.contains("modifier = if (hasActiveFilters) Modifier.fillMaxWidth() else Modifier") &&
                searchEmpty.contains("modifier = Modifier.fillMaxWidth(),"),
        )
        val filterStart = content.indexOf("private fun FilterEmptyState(")
        val filterEnd = content.indexOf("private fun SearchEmptyState(", filterStart)
        assertTrue("应找到 FilterEmptyState", filterStart >= 0 && filterEnd > filterStart)
        val filterEmpty = content.substring(filterStart, filterEnd)
        assertFalse(
            "单按钮筛选空态保持紧凑居中，不强制全宽",
            filterEmpty.contains("fillMaxWidth()"),
        )
        assertTrue(
            "单按钮筛选空态的唯一救援动作必须使用 AppPrimaryButton",
            filterEmpty.contains("AppPrimaryButton(text = stringResource(R.string.folder_clear_filters)") &&
                !filterEmpty.contains("AppSecondaryButton"),
        )
    }

    @Test
    fun single_action_empty_states_use_primary_button_across_library_pages() {
        val folderScreen = codeOf("ui/folder/FolderScreen.kt")
        val emptyDirStart = folderScreen.indexOf("emptyDirectoryShown ->")
        val emptyDirEnd = folderScreen.indexOf("else -> {", emptyDirStart)
        assertTrue("应找到空目录空态分支", emptyDirStart >= 0 && emptyDirEnd > emptyDirStart)
        val emptyDir = folderScreen.substring(emptyDirStart, emptyDirEnd)
        assertTrue(
            "空目录唯一返回动作必须使用 AppPrimaryButton",
            emptyDir.contains("AppPrimaryButton(") &&
                !emptyDir.contains("AppSecondaryButton"),
        )
        assertFalse(
            "FolderScreen 单按钮空态不得再使用 AppSecondaryButton",
            folderScreen.contains("AppSecondaryButton"),
        )
        listOf(
            "ui/search/SearchScreen.kt" to "search_retry",
            "ui/favorites/FavoritesScreen.kt" to "favorites_retry",
            "ui/history/HistoryScreen.kt" to "history_retry",
        ).forEach { (path, retryString) ->
            val screen = codeOf(path)
            assertTrue(
                "$path 错误态唯一救援动作必须使用 AppPrimaryButton",
                Regex("""AppPrimaryButton\(\s*text = stringResource\(R\.string\.$retryString\)""")
                    .containsMatchIn(screen),
            )
        }
        val favorites = codeOf("ui/favorites/FavoritesScreen.kt")
        assertTrue(
            "收藏页空态与错误态唯一救援动作全部使用 AppPrimaryButton 且无 AppSecondaryButton",
            !favorites.contains("AppSecondaryButton") &&
                Regex("""AppPrimaryButton\(""").findAll(favorites).count() >= 4,
        )
        val history = codeOf("ui/history/HistoryScreen.kt")
        assertTrue(
            "历史页空态与错误态唯一救援动作全部使用 AppPrimaryButton 且无 AppSecondaryButton",
            !history.contains("AppSecondaryButton") &&
                Regex("""AppPrimaryButton\(""").findAll(history).count() >= 3,
        )
    }

    @Test
    fun folder_top_bar_media_count_uses_plural_subtitle() {
        val screen = codeOf("ui/folder/FolderScreen.kt")
        assertTrue(
            "顶栏副标题必须传递当前目录子树可见媒体数复数资源给统一 AppTopBar",
            screen.contains("R.plurals.folder_media_total_format") &&
                Regex("""AppTopBar\([\s\S]{0,500}?subtitle = topBarSubtitle""").containsMatchIn(screen),
        )
    }

    @Test
    fun folder_toolbar_groups_sort_and_view_controls_in_one_pill() {
        val screen = codeOf("ui/folder/FolderScreen.kt")
        val topBarStart = screen.indexOf("topBar = {")
        assertTrue("应找到 topBar", topBarStart >= 0)
        val toolbarStart = screen.indexOf("Surface(", topBarStart)
        assertTrue("目录顶栏下方应存在胶囊工具栏容器", toolbarStart >= 0)
        val toolbarRegion = screen.substring(topBarStart, screen.indexOf("if (folder != null && searchExpanded)", topBarStart))
        val toolbarBlock = screen.substring(toolbarStart, screen.indexOf("if (folder != null && searchExpanded)", toolbarStart))
        assertTrue(
            "工具栏容器必须使用 surfaceElevated 底色与 extraLarge 胶囊圆角",
            toolbarBlock.contains("color = appColors.surfaceElevated") &&
                toolbarBlock.contains("shape = MaterialTheme.shapes.extraLarge"),
        )
        assertTrue(
            "工具栏内部必须复用它处共享 AppSortMenu 并保留视图切换 48dp 图标按钮",
            toolbarBlock.contains("AppSortMenu(") &&
                toolbarBlock.contains("AppFocusIconButton(") &&
                toolbarBlock.contains("AppIcons.GridView"),
        )
        assertTrue(
            "排序与视图切换相邻 48dp 图标按钮必须保留 AppSpacing.controlGap 间距",
            Regex("""Row\([\s\S]{0,200}?horizontalArrangement = Arrangement\.spacedBy\(AppSpacing\.controlGap\)[\s\S]{0,400}?AppSortMenu\(""")
                .containsMatchIn(toolbarBlock),
        )
        assertTrue(
            "工具栏行必须使用 SpaceBetween 对齐排序视图分组与进入多选按钮",
            toolbarRegion.contains("horizontalArrangement = Arrangement.SpaceBetween"),
        )
        assertTrue(
            "进入多选按钮保持 48dp 触达",
            toolbarBlock.contains("heightIn(min = AppComponentTokens.TouchTarget)"),
        )
    }

    @Test
    fun folder_top_bar_obstruction_reports_measured_dynamic_height_and_resets() {
        val screen = codeOf("ui/folder/FolderScreen.kt")
        assertTrue(
            "目录页必须测量搜索块与多选操作栏真实高度并写入 AppTopBarObstruction.extraHeightDp",
            screen.contains("import com.liyifan.oneframe.ui.navigation.AppTopBarObstruction") &&
                Regex("""onGloballyPositioned \{ coordinates ->""").findAll(screen).count() >= 2 &&
                screen.contains("coordinates.size.height.toDp().value") &&
                screen.contains("AppTopBarObstruction.extraHeightDp = topBarExtraHeightDp") &&
                screen.contains("AppTopBarObstruction.extraHeightDp = 0f"),
        )
        assertTrue(
            "多选操作栏追加高度需扣除固定第二操作行基线，搜索展开时上报搜索块高度",
            screen.contains("selectionActionBarHeightDp - standardFolderActionRowHeightDp") &&
                screen.contains("searchExpanded && folder != null -> searchBlockHeightDp") &&
                screen.contains("uiState.selectionMode ->") &&
                screen.contains("DisposableEffect(Unit)"),
        )
        val obstruction = codeOf("ui/navigation/AppTopBarObstruction.kt")
        assertTrue(
            "AppTopBarObstruction 必须提供默认 0f 的可变状态供更新横幅消费",
            obstruction.contains("object AppTopBarObstruction") &&
                Regex("""var extraHeightDp(?:: Float)? by mutableStateOf\(0f\)""").containsMatchIn(obstruction),
        )
    }
}
