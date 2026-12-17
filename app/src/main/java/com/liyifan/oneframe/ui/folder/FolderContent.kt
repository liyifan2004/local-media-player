/*
[INPUT]: 依赖 Compose foundation（LazyVerticalGrid/LazyColumn/布局/rememberUpdatedState）、ui.focus.focusRestorer、Material3 组件（SectionHeader/EmptyState/AppPrimaryButton/AppSecondaryButton）、图标（FilterList/SearchOff）、ui.res.stringResource 与 R.string 的 folder_* 字符串资源；依赖同包 FolderUiState、FolderMediaItems（SubfolderGridTile、MediaGridTile、SubfolderListRow、MediaListRow）；依赖 data.MediaItemEntity、domain（ScreenLayoutPolicy、FolderSearchPolicy）、ui.theme、ui.components（SectionHeader、EmptyState、AppPrimaryButton、AppSecondaryButton）
[OUTPUT]: 导出内部 FolderGridContent、FolderListContent；文件内私有 FilterEmptyState、SearchEmptyState
[POS]: ui/folder 的目录内容渲染层。按网格（列数由 ScreenLayoutPolicy 依屏宽计算，最小 180dp）或列表双视图排列文件夹段与媒体段，搜索态标题切换为「搜索结果」且不显示子文件夹，并向媒体网格卡/列表行传入当前 searchQuery 作为 highlightQuery 高亮标题，列表分支额外向 MediaListRow 传入 uiState.sortField 供展示排序依据元信息；网格与列表容器均挂 Modifier.focusRestorer() 记忆行焦点，滚动位置在 dispose 时回调写回；搜索无结果显示「未找到匹配的媒体」空态与清除搜索/清除筛选动作，筛选无结果而目录仍有媒体时显示清除筛选空态（标签筛选命中时提示当前标签名称并支持清除筛选）。不持有业务状态，不直接访问 ViewModel。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FolderSearchPolicy
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaTagChips
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.WatchStatusBadge
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing

@Composable
private fun FilterEmptyState(
    selectedTagName: String?,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = if (selectedTagName != null) {
        stringResource(R.string.folder_filter_empty_tag_description, selectedTagName)
    } else {
        stringResource(R.string.folder_filter_empty_description)
    }
    EmptyState(
        icon = AppIcons.FilterList,
        title = stringResource(R.string.folder_filter_empty_title),
        description = description,
        modifier = modifier,
        action = {
            AppSecondaryButton(text = stringResource(R.string.folder_clear_filters), onClick = onClearFilters)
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AppPrimaryButton(text = stringResource(R.string.folder_clear_search), onClick = onClearSearch)
                if (hasActiveFilters) {
                    Spacer(Modifier.height(AppSpacing.controlGap))
                    AppSecondaryButton(
                        text = stringResource(R.string.folder_clear_filters),
                        onClick = onClearFilters,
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
    onEditMediaTags: (Long) -> Unit = {},
    onToggleSelection: (Long) -> Unit,
    onClearFilters: () -> Unit,
    onClearSearch: () -> Unit,
    initialScroll: List<Int>?,
    onSaveScroll: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val folderColumns = ScreenLayoutPolicy.gridColumns(
        configuration.screenWidthDp.toFloat(),
        180f,
    )
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = initialScroll?.getOrNull(0) ?: 0,
        initialFirstVisibleItemScrollOffset = initialScroll?.getOrNull(1) ?: 0,
    )
    val currentGridState by rememberUpdatedState(gridState)
    val currentOnSaveScroll by rememberUpdatedState(onSaveScroll)
    val highlightQuery = if (uiState.isSearchActive) uiState.searchQuery else ""
    DisposableEffect(Unit) {
        onDispose {
            currentOnSaveScroll(
                currentGridState.firstVisibleItemIndex,
                currentGridState.firstVisibleItemScrollOffset,
            )
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(folderColumns),
        state = gridState,
        modifier = modifier.focusRestorer(),
        contentPadding = PaddingValues(
            start = AppSpacing.screenHorizontal,
            end = AppSpacing.screenHorizontal,
            top = AppSpacing.screenTop,
            bottom = AppSpacing.screenBottom,
        ),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
    ) {
        if (uiState.subfolders.isNotEmpty()) {
            item(
                key = "subfolders-header",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                SectionHeader(
                    title = stringResource(R.string.folder_section_folders),
                    meta = stringResource(R.string.folder_count_format, uiState.subfolders.size),
                )
            }
            items(
                items = uiState.subfolders,
                key = { "dir-${it.path}" },
            ) { subfolder ->
                SubfolderGridTile(
                    subfolder = subfolder,
                    onClick = {
                        if (!uiState.selectionMode) onOpenDirectory(subfolder.path)
                    },
                )
            }
        }
        if (uiState.items.isNotEmpty()) {
            item(
                key = "items-header",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                SectionHeader(
                    title = when {
                        uiState.isSearchActive -> stringResource(R.string.folder_section_search_results)
                        uiState.subfolders.isNotEmpty() -> stringResource(R.string.folder_section_media_here)
                        else -> stringResource(R.string.folder_section_media)
                    },
                    meta = stringResource(R.string.folder_count_format, uiState.items.size),
                    modifier = Modifier.padding(top = Spacing.s4),
                )
            }
            items(
                items = uiState.items,
                key = { it.id },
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
                    onEditTags = { onEditMediaTags(item.id) },
                    highlightQuery = highlightQuery,
                )
            }
        }
        if (uiState.items.isEmpty() && uiState.isSearchActive) {
            item(
                key = "search-empty",
                span = { GridItemSpan(maxLineSpan) },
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
        if (uiState.items.isEmpty() && !uiState.isSearchActive && uiState.mediaInDirectoryCount > 0) {
            item(
                key = "filter-empty",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                FilterEmptyState(
                    selectedTagName = uiState.tags.firstOrNull { tag -> tag.id == uiState.selectedTagId }?.name,
                    onClearFilters = onClearFilters,
                    modifier = Modifier.padding(top = AppSpacing.blockGap),
                )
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
    onEditMediaTags: (Long) -> Unit = {},
    onToggleSelection: (Long) -> Unit,
    onClearFilters: () -> Unit,
    onClearSearch: () -> Unit,
    initialScroll: List<Int>?,
    onSaveScroll: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialScroll?.getOrNull(0) ?: 0,
        initialFirstVisibleItemScrollOffset = initialScroll?.getOrNull(1) ?: 0,
    )
    val currentListState by rememberUpdatedState(listState)
    val currentOnSaveScroll by rememberUpdatedState(onSaveScroll)
    val highlightQuery = if (uiState.isSearchActive) uiState.searchQuery else ""
    DisposableEffect(Unit) {
        onDispose {
            currentOnSaveScroll(
                currentListState.firstVisibleItemIndex,
                currentListState.firstVisibleItemScrollOffset,
            )
        }
    }
    LazyColumn(
        state = listState,
        modifier = modifier.focusRestorer(),
        contentPadding = PaddingValues(
            start = AppSpacing.screenHorizontal,
            end = AppSpacing.screenHorizontal,
            top = AppSpacing.screenTop,
            bottom = AppSpacing.screenBottom,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        if (uiState.subfolders.isNotEmpty()) {
            item(key = "subfolders-header") {
                SectionHeader(
                    title = stringResource(R.string.folder_section_folders),
                    meta = stringResource(R.string.folder_count_format, uiState.subfolders.size),
                )
            }
            items(
                count = uiState.subfolders.size,
                key = { index -> "dir-${uiState.subfolders[index].path}" },
            ) { index ->
                SubfolderListRow(
                    subfolder = uiState.subfolders[index],
                    onClick = {
                        if (!uiState.selectionMode) onOpenDirectory(uiState.subfolders[index].path)
                    },
                )
            }
        }
        if (uiState.items.isNotEmpty()) {
            item(key = "items-header") {
                SectionHeader(
                    title = when {
                        uiState.isSearchActive -> stringResource(R.string.folder_section_search_results)
                        uiState.subfolders.isNotEmpty() -> stringResource(R.string.folder_section_media_here)
                        else -> stringResource(R.string.folder_section_media)
                    },
                    meta = stringResource(R.string.folder_count_format, uiState.items.size),
                    modifier = Modifier.padding(top = Spacing.s8),
                )
            }
            items(
                count = uiState.items.size,
                key = { index -> uiState.items[index].id },
            ) { index ->
                val item = uiState.items[index]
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
                    onEditTags = { onEditMediaTags(item.id) },
                    highlightQuery = highlightQuery,
                    sortField = uiState.sortField,
                )
            }
        }
        if (uiState.items.isEmpty() && uiState.isSearchActive) {
            item(key = "search-empty") {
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
        if (uiState.items.isEmpty() && !uiState.isSearchActive && uiState.mediaInDirectoryCount > 0) {
            item(key = "filter-empty") {
                FilterEmptyState(
                    selectedTagName = uiState.tags.firstOrNull { tag -> tag.id == uiState.selectedTagId }?.name,
                    onClearFilters = onClearFilters,
                    modifier = Modifier.padding(top = AppSpacing.blockGap),
                )
            }
        }
    }
}
