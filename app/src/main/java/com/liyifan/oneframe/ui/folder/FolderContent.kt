/*
[INPUT]: 依赖 Compose foundation（BoxWithConstraints、LazyVerticalGrid/LazyColumn/布局/PaddingValues/LaunchedEffect）、ui.focus（FocusRequester、focusRestorer）、ui.res.pluralStringResource/stringResource 与 R.string/R.plurals 的 folder_* 资源；依赖同包 FolderUiState、FolderMediaItems（SubfolderGridTile、MediaGridTile、SubfolderListRow、MediaListRow）、FolderGridPolicy（folderGridColumns）；依赖 data.MediaItemEntity、domain（ScreenLayoutPolicy、ScreenWidthClass、FolderSearchPolicy、RelativeFolderTree）、ui.theme、ui.components（SectionHeader、EmptyState、AppPrimaryButton、AppSecondaryButton、rememberTelevisionDevice）
[OUTPUT]: 导出内部 FolderGridContent、FolderListContent（均接收 Scaffold innerPadding 作为 contentPadding 基准与可选 header 首项槽位）与纯函数 folderDirectoryTitle、folderDirectoryMediaCount、isFolderDirectoryEmpty、shouldUseFolderDualPane、resolveFolderDetailPath、deriveFolderDetailItems；文件内私有 FilterEmptyState、SearchEmptyState
[POS]: ui/folder 的目录内容渲染层与目录展示纯规则。按网格或列表双视图排列文件夹段与媒体段，列表保留组合不重建并挂 focusRestorer，配置重建由 LazyState Saver 保留滚动位置，仅 scrollKey 实际变化时滚动到目标并持续经 snapshotFlow 写回 FolderScrollMemory，宽屏按 ScreenLayoutPolicy.contentMaxWidthDp 限宽居中，列表由容器计算紧凑标志传入行避免逐行 BoxWithConstraints；以 BoxWithConstraints 可用宽度与 LocalDensity.fontScale 经 folderGridColumns 计算网格列数（大字号按倍率降列，TV 使用更宽最小瓦片宽度），contentPadding 叠加 Scaffold innerPadding 与起止横向安全区使内容可滚到系统栏后；接收 header 槽位把面包屑与筛选行作为 Lazy 首项随内容滚动，递归搜索命中子目录媒体时经 searchSubpathFor 传入相对目录路径；单条媒体标签编辑、隐藏与移除回调（onEditMediaTags 与附带触发 requester 的 onHideItem、onRequestRemoveItem）透传到网格卡与列表行；所有列表项与标题项区分 contentType；多选态下禁用子文件夹点击与聚焦；搜索无结果展示清除搜索/筛选空态；筛选激活且无直属结果时展示清除筛选空态，两类空态标题说明由 EmptyState 统一播报 polite liveRegion，空态唯一救援动作统一 AppPrimaryButton，存在主次多个动作时主按钮 AppPrimaryButton 与次按钮 AppSecondaryButton 全宽等宽、单按钮保持紧凑居中；folderDirectoryTitle 取当前目录名、folderDirectoryMediaCount 统计当前目录子树可见媒体数、isFolderDirectoryEmpty 仅在当前目录无子目录/无直属媒体且非搜索态时判定目录空态；shouldUseFolderDualPane 仅在 ScreenWidthClass.EXPANDED（≥840dp）启用列表-详情双窗格，resolveFolderDetailPath 仅接受当前目录直接子文件夹路径，deriveFolderDetailItems 在未选中子文件夹时只返回当前目录直接媒体、选中后追加该子文件夹直接媒体。不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FolderSearchPolicy
import com.liyifan.oneframe.domain.RelativeFolderTree
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.ScreenWidthClass
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaTagChips
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.WatchStatusBadge
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing

/** 仅在 scrollKey 实际变化时应用滚动目标；同 key 配置重建交由 LazyState Saver 恢复。 */
internal fun shouldApplyFolderScroll(restoredKey: String, nextKey: String): Boolean =
    restoredKey != nextKey

/** 顶栏标题取当前所在目录名；根目录沿用导入文件夹显示名。 */
internal fun folderDirectoryTitle(folderDisplayName: String, currentPath: String): String {
    val normalized = RelativeFolderTree.normalizePath(currentPath)
    return if (normalized.isEmpty()) folderDisplayName else normalized.substringAfterLast('/')
}

/** 当前目录子树（当前目录及全部子目录）可见媒体数，与顶栏标题、面包屑和列表统计保持一致。 */
internal fun folderDirectoryMediaCount(
    items: List<MediaItemEntity>,
    currentPath: String,
): Int {
    val normalized = RelativeFolderTree.normalizePath(currentPath)
    return items.count { item ->
        val parent = RelativeFolderTree.normalizePath(item.parentPath)
        normalized.isEmpty() || parent == normalized || parent.startsWith("$normalized/")
    }
}

/** 当前目录是否确实没有任何可见内容：无子目录、无可见媒体且非搜索态。 */
internal fun isFolderDirectoryEmpty(
    subfolderCount: Int,
    itemCount: Int,
    directMediaCount: Int,
    searchActive: Boolean,
): Boolean = !searchActive &&
    subfolderCount == 0 &&
    itemCount == 0 &&
    directMediaCount == 0

/** 仅展开宽度（≥840dp，含平板、折叠屏展开态与桌面窗口）启用列表-详情双窗格。 */
internal fun shouldUseFolderDualPane(widthClass: ScreenWidthClass): Boolean =
    widthClass == ScreenWidthClass.EXPANDED

/** 双窗格详情子文件夹仅接受当前目录的直接子文件夹；为空或不在直接子文件夹集合时返回空串。 */
internal fun resolveFolderDetailPath(
    currentPath: String,
    detailSubfolderPath: String,
    subfolderPaths: List<String>,
): String {
    val normalized = RelativeFolderTree.normalizePath(detailSubfolderPath)
    if (normalized.isEmpty()) return ""
    val normalizedCurrent = RelativeFolderTree.normalizePath(currentPath)
    val isDirectChild = RelativeFolderTree.normalizePath(
        RelativeFolderTree.parentDirectory(normalized),
    ) == normalizedCurrent
    return if (isDirectChild && normalized in subfolderPaths) normalized else ""
}

/** 双窗格右栏媒体集合：未选中子文件夹时只返回当前目录直接媒体，选中后追加该子文件夹直接媒体。 */
internal fun deriveFolderDetailItems(
    currentDirectoryItems: List<MediaItemEntity>,
    subfolderItems: List<MediaItemEntity>,
    detailSubfolderPath: String,
): List<MediaItemEntity> = if (detailSubfolderPath.isEmpty()) {
    currentDirectoryItems
} else {
    currentDirectoryItems + subfolderItems
}

/** 递归搜索命中子目录媒体时返回其相对目录路径，其余情况返回空串。 */
internal fun searchSubpathFor(uiState: FolderUiState, parentPath: String): String {
    if (!uiState.isSearchActive || !uiState.searchRecursive) return ""
    val normalizedParent = RelativeFolderTree.normalizePath(parentPath)
    val normalizedCurrent = RelativeFolderTree.normalizePath(uiState.currentPath)
    val isNestedUnderCurrent = normalizedCurrent.isEmpty() ||
        normalizedParent.startsWith("$normalizedCurrent/")
    return if (
        normalizedParent.isNotEmpty() &&
        normalizedParent != normalizedCurrent &&
        isNestedUnderCurrent
    ) {
        parentPath
    } else {
        ""
    }
}

@Composable
private fun FilterEmptyState(
    selectedTagName: String?,
    noDirectMedia: Boolean,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = when {
        noDirectMedia -> stringResource(R.string.folder_filter_empty_no_direct_description)
        selectedTagName != null -> stringResource(R.string.folder_filter_empty_tag_description, selectedTagName)
        else -> stringResource(R.string.folder_filter_empty_description)
    }
    EmptyState(
        icon = AppIcons.FilterList,
        title = stringResource(R.string.folder_filter_empty_title),
        description = description,
        modifier = modifier,
        action = {
            AppPrimaryButton(text = stringResource(R.string.folder_clear_filters), onClick = onClearFilters)
        },
    )
}

@Composable
private fun SearchEmptyState(
    query: String,
    recursive: Boolean,
    hasActiveFilters: Boolean,
    onClearSearch: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val normalizedQuery = FolderSearchPolicy.normalizeQuery(query)
    val description = if (recursive) {
        stringResource(R.string.folder_search_empty_recursive_description, normalizedQuery)
    } else {
        stringResource(R.string.folder_search_empty_description, normalizedQuery)
    }
    EmptyState(
        icon = AppIcons.SearchOff,
        title = stringResource(R.string.folder_search_empty_title),
        description = description,
        modifier = modifier,
        action = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppPrimaryButton(
                    text = stringResource(R.string.folder_clear_search),
                    onClick = onClearSearch,
                    modifier = if (hasActiveFilters) Modifier.fillMaxWidth() else Modifier,
                )
                if (hasActiveFilters) {
                    Spacer(Modifier.height(AppSpacing.controlGap))
                    AppSecondaryButton(
                        text = stringResource(R.string.folder_clear_filters),
                        onClick = onClearFilters,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun FolderGridContent(
    uiState: FolderUiState,
    onOpenDirectory: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onEditMediaTags: (Long, FocusRequester) -> Unit = { _, _ -> },
    onRequestRenameItem: (Long, FocusRequester) -> Unit = { _, _ -> },
    onHideItem: (Long) -> Unit = {},
    onRequestRemoveItem: (Long, FocusRequester) -> Unit = { _, _ -> },
    onToggleSelection: (Long) -> Unit,
    onClearFilters: () -> Unit,
    onClearSearch: () -> Unit,
    initialScroll: List<Int>?,
    onSaveScroll: (String, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollKey: String = "",
    innerPadding: PaddingValues = PaddingValues(),
    header: (@Composable () -> Unit)? = null,
) {
    val televisionDevice = rememberTelevisionDevice()
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = initialScroll?.getOrNull(0) ?: 0,
        initialFirstVisibleItemScrollOffset = initialScroll?.getOrNull(1) ?: 0,
    )
    var restoredScrollKey by rememberSaveable { mutableStateOf(scrollKey) }
    val highlightQuery = if (uiState.isSearchActive) uiState.searchQuery else ""
    val saveScrollForComposition = onSaveScroll
    LaunchedEffect(scrollKey) {
        if (shouldApplyFolderScroll(restoredScrollKey, scrollKey)) {
            val target = initialScroll
            if (target != null) {
                gridState.scrollToItem(
                    target.getOrNull(0) ?: 0,
                    target.getOrNull(1) ?: 0,
                )
            } else if (scrollKey.isNotEmpty()) {
                gridState.scrollToItem(0, 0)
            }
            restoredScrollKey = scrollKey
        }
        snapshotFlow {
            gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
        }.distinctUntilChanged().collect { (index, offset) ->
            saveScrollForComposition(scrollKey, index, offset)
        }
    }
    val layoutDirection = LocalLayoutDirection.current
    val safeStart = innerPadding.calculateStartPadding(layoutDirection)
    val safeEnd = innerPadding.calculateEndPadding(layoutDirection)
    BoxWithConstraints(modifier = modifier) {
    val folderColumns = folderGridColumns(
        widthDp = maxWidth.value,
        fontScale = LocalDensity.current.fontScale,
        televisionDevice = televisionDevice,
    )
    LazyVerticalGrid(
        columns = GridCells.Fixed(folderColumns),
        state = gridState,
        modifier = Modifier.fillMaxSize().focusRestorer(),
        contentPadding = PaddingValues(
            start = safeStart + AppSpacing.screenHorizontal,
            end = safeEnd + AppSpacing.screenHorizontal,
            top = AppSpacing.screenTop + innerPadding.calculateTopPadding(),
            bottom = AppSpacing.screenBottom + innerPadding.calculateBottomPadding(),
        ),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
    ) {
        val headerContent = header
        if (headerContent != null) {
            item(
                key = "folder-header",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "header",
            ) {
                headerContent()
            }
        }
        if (uiState.subfolders.isNotEmpty()) {
            item(
                key = "subfolders-header",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "section-header",
            ) {
                SectionHeader(
                    title = stringResource(R.string.folder_section_folders),
                    meta = pluralStringResource(
                        R.plurals.folder_count_format,
                        uiState.subfolders.size,
                        uiState.subfolders.size,
                    ),
                )
            }
            items(
                items = uiState.subfolders,
                key = { "dir-${it.path}" },
                contentType = { "folder" },
            ) { subfolder ->
                SubfolderGridTile(
                    subfolder = subfolder,
                    enabled = !uiState.selectionMode,
                    onClick = { onOpenDirectory(subfolder.path) },
                )
            }
        }
        if (uiState.items.isNotEmpty()) {
            item(
                key = "items-header",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "section-header",
            ) {
                SectionHeader(
                    title = when {
                        uiState.isSearchActive -> stringResource(R.string.folder_section_search_results)
                        uiState.subfolders.isNotEmpty() -> stringResource(R.string.folder_section_media_here)
                        else -> stringResource(R.string.folder_section_media)
                    },
                    meta = pluralStringResource(
                        R.plurals.folder_count_format,
                        uiState.items.size,
                        uiState.items.size,
                    ),
                    modifier = Modifier.padding(top = Spacing.s4),
                )
            }
            items(
                items = uiState.items,
                key = { it.id },
                contentType = { "media" },
            ) { item ->
                MediaGridTile(
                    item = item,
                    isSelectionMode = uiState.selectionMode,
                    isSelected = item.id in uiState.selectedIds,
                    onClick = {
                        if (uiState.selectionMode) onToggleSelection(item.id) else onItemClick(item.id)
                    },
                    onLongClick = { onToggleSelection(item.id) },
                    onToggleFavorite = { onToggleFavorite(item) },
                    tags = uiState.tagsByMediaId[item.id].orEmpty(),
                    onEditTags = { trigger -> onEditMediaTags(item.id, trigger) },
                    onRequestRename = { trigger -> onRequestRenameItem(item.id, trigger) },
                    onHide = { onHideItem(item.id) },
                    onRequestRemove = { trigger -> onRequestRemoveItem(item.id, trigger) },
                    highlightQuery = highlightQuery,
                    searchSubpath = searchSubpathFor(uiState, item.parentPath),
                )
            }
        }
        if (uiState.items.isEmpty() && uiState.isSearchActive) {
            item(
                key = "search-empty",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "empty-state",
            ) {
                SearchEmptyState(
                    query = uiState.searchQuery,
                    recursive = uiState.searchRecursive,
                    hasActiveFilters = uiState.hasActiveFilters,
                    onClearSearch = onClearSearch,
                    onClearFilters = onClearFilters,
                    modifier = Modifier.padding(top = AppSpacing.blockGap),
                )
            }
        }
        if (
            uiState.items.isEmpty() &&
            !uiState.isSearchActive &&
            (uiState.mediaInDirectoryCount > 0 || uiState.hasActiveFilters)
        ) {
            item(
                key = "filter-empty",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "empty-state",
            ) {
                FilterEmptyState(
                    selectedTagName = uiState.tags.firstOrNull { tag -> tag.id == uiState.selectedTagId }?.name,
                    noDirectMedia = uiState.mediaInDirectoryCount == 0,
                    onClearFilters = onClearFilters,
                    modifier = Modifier.padding(top = AppSpacing.blockGap),
                )
            }
        }
    }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun FolderListContent(
    uiState: FolderUiState,
    onOpenDirectory: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onEditMediaTags: (Long, FocusRequester) -> Unit = { _, _ -> },
    onRequestRenameItem: (Long, FocusRequester) -> Unit = { _, _ -> },
    onHideItem: (Long) -> Unit = {},
    onRequestRemoveItem: (Long, FocusRequester) -> Unit = { _, _ -> },
    onToggleSelection: (Long) -> Unit,
    onClearFilters: () -> Unit,
    onClearSearch: () -> Unit,
    initialScroll: List<Int>?,
    onSaveScroll: (String, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollKey: String = "",
    innerPadding: PaddingValues = PaddingValues(),
    header: (@Composable () -> Unit)? = null,
) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialScroll?.getOrNull(0) ?: 0,
        initialFirstVisibleItemScrollOffset = initialScroll?.getOrNull(1) ?: 0,
    )
    var restoredScrollKey by rememberSaveable { mutableStateOf(scrollKey) }
    val highlightQuery = if (uiState.isSearchActive) uiState.searchQuery else ""
    val saveScrollForComposition = onSaveScroll
    LaunchedEffect(scrollKey) {
        if (shouldApplyFolderScroll(restoredScrollKey, scrollKey)) {
            val target = initialScroll
            if (target != null) {
                listState.scrollToItem(
                    target.getOrNull(0) ?: 0,
                    target.getOrNull(1) ?: 0,
                )
            } else if (scrollKey.isNotEmpty()) {
                listState.scrollToItem(0, 0)
            }
            restoredScrollKey = scrollKey
        }
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.distinctUntilChanged().collect { (index, offset) ->
            saveScrollForComposition(scrollKey, index, offset)
        }
    }
    val layoutDirection = LocalLayoutDirection.current
    val safeStart = innerPadding.calculateStartPadding(layoutDirection)
    val safeEnd = innerPadding.calculateEndPadding(layoutDirection)
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        val maxContentWidth = ScreenLayoutPolicy.contentMaxWidthDp(maxWidth.value)
        val rowAvailableWidthDp = (
            (maxContentWidth?.toFloat() ?: maxWidth.value) -
                safeStart.value -
                safeEnd.value -
                AppSpacing.screenHorizontal.value * 2f
            ).coerceAtLeast(0f)
        val stackMediaActions = shouldStackFolderMediaRowActions(
            availableWidthDp = rowAvailableWidthDp,
            fontScale = LocalDensity.current.fontScale,
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .then(
                    if (maxContentWidth != null) {
                        Modifier.widthIn(max = maxContentWidth.dp)
                    } else {
                        Modifier.fillMaxSize()
                    },
                ),
        ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().focusRestorer(),
        contentPadding = PaddingValues(
            start = safeStart + AppSpacing.screenHorizontal,
            end = safeEnd + AppSpacing.screenHorizontal,
            top = AppSpacing.screenTop + innerPadding.calculateTopPadding(),
            bottom = AppSpacing.screenBottom + innerPadding.calculateBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        val headerContent = header
        if (headerContent != null) {
            item(key = "folder-header", contentType = "header") {
                headerContent()
            }
        }
        if (uiState.subfolders.isNotEmpty()) {
            item(key = "subfolders-header", contentType = "section-header") {
                SectionHeader(
                    title = stringResource(R.string.folder_section_folders),
                    meta = pluralStringResource(
                        R.plurals.folder_count_format,
                        uiState.subfolders.size,
                        uiState.subfolders.size,
                    ),
                )
            }
            items(
                items = uiState.subfolders,
                key = { "dir-${it.path}" },
                contentType = { "folder" },
            ) { subfolder ->
                SubfolderListRow(
                    subfolder = subfolder,
                    enabled = !uiState.selectionMode,
                    onClick = { onOpenDirectory(subfolder.path) },
                )
            }
        }
        if (uiState.items.isNotEmpty()) {
            item(key = "items-header", contentType = "section-header") {
                SectionHeader(
                    title = when {
                        uiState.isSearchActive -> stringResource(R.string.folder_section_search_results)
                        uiState.subfolders.isNotEmpty() -> stringResource(R.string.folder_section_media_here)
                        else -> stringResource(R.string.folder_section_media)
                    },
                    meta = pluralStringResource(
                        R.plurals.folder_count_format,
                        uiState.items.size,
                        uiState.items.size,
                    ),
                    modifier = Modifier.padding(top = Spacing.s8),
                )
            }
            items(
                items = uiState.items,
                key = { it.id },
                contentType = { "media" },
            ) { item ->
                MediaListRow(
                    item = item,
                    isSelectionMode = uiState.selectionMode,
                    isSelected = item.id in uiState.selectedIds,
                    onClick = {
                        if (uiState.selectionMode) onToggleSelection(item.id) else onItemClick(item.id)
                    },
                    onLongClick = { onToggleSelection(item.id) },
                    onToggleFavorite = { onToggleFavorite(item) },
                    tags = uiState.tagsByMediaId[item.id].orEmpty(),
                    onEditTags = { trigger -> onEditMediaTags(item.id, trigger) },
                    onRequestRename = { trigger -> onRequestRenameItem(item.id, trigger) },
                    onHide = { onHideItem(item.id) },
                    onRequestRemove = { trigger -> onRequestRemoveItem(item.id, trigger) },
                    highlightQuery = highlightQuery,
                    searchSubpath = searchSubpathFor(uiState, item.parentPath),
                    sortField = uiState.sortField,
                    stackActions = stackMediaActions,
                )
            }
        }
        if (uiState.items.isEmpty() && uiState.isSearchActive) {
            item(key = "search-empty", contentType = "empty-state") {
                SearchEmptyState(
                    query = uiState.searchQuery,
                    recursive = uiState.searchRecursive,
                    hasActiveFilters = uiState.hasActiveFilters,
                    onClearSearch = onClearSearch,
                    onClearFilters = onClearFilters,
                    modifier = Modifier.padding(top = AppSpacing.blockGap),
                )
            }
        }
        if (
            uiState.items.isEmpty() &&
            !uiState.isSearchActive &&
            (uiState.mediaInDirectoryCount > 0 || uiState.hasActiveFilters)
        ) {
            item(key = "filter-empty", contentType = "empty-state") {
                FilterEmptyState(
                    selectedTagName = uiState.tags.firstOrNull { tag -> tag.id == uiState.selectedTagId }?.name,
                    noDirectMedia = uiState.mediaInDirectoryCount == 0,
                    onClearFilters = onClearFilters,
                    modifier = Modifier.padding(top = AppSpacing.blockGap),
                )
            }
        }
    }
        }
    }
}
