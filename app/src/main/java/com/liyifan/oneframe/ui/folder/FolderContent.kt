/*
[INPUT]: 依赖 Compose foundation（LazyVerticalGrid/LazyColumn/布局/rememberUpdatedState）、Material3 组件（SectionHeader/EmptyState/AppPrimaryButton/AppSecondaryButton）、图标（FilterList/SearchOff）；依赖同包 FolderUiState、FolderMediaItems（SubfolderGridTile、MediaGridTile、SubfolderListRow、MediaListRow）；依赖 data.MediaItemEntity、domain（ScreenLayoutPolicy、FolderSearchPolicy）、ui.theme、ui.components（SectionHeader、EmptyState、AppPrimaryButton、AppSecondaryButton）
[OUTPUT]: 导出内部 FolderGridContent、FolderListContent；文件内私有 FilterEmptyState、SearchEmptyState
[POS]: ui/folder 的目录内容渲染层。按网格（列数由 ScreenLayoutPolicy 依屏宽计算，最小 180dp）或列表双视图排列文件夹段与媒体段，搜索态标题切换为「搜索结果」且不显示子文件夹，并向媒体网格卡/列表行传入当前 searchQuery 作为 highlightQuery 高亮标题，列表分支额外向 MediaListRow 传入 uiState.sortField 供展示排序依据元信息；滚动位置在 dispose 时回调写回；搜索无结果显示「未找到匹配的媒体」空态与清除搜索/清除筛选动作，筛选无结果而目录仍有媒体时显示清除筛选空态（标签筛选命中时提示当前标签名称并支持清除筛选）。不持有业务状态，不直接访问 ViewModel。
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FolderSearchPolicy
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing

@Composable
private fun FilterEmptyState(
    selectedTagName: String?,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = if (selectedTagName != null) {
        "当前标签「$selectedTagName」筛选下没有匹配项，清除筛选可查看全部媒体。"
    } else {
        "当前观看状态、媒体类型或收藏筛选下没有匹配项，清除筛选可查看全部媒体。"
    }
    EmptyState(
        icon = Icons.Rounded.FilterList,
        title = "没有符合条件的媒体",
        description = description,
        modifier = modifier,
        action = {
            AppSecondaryButton(text = "清除筛选", onClick = onClearFilters)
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
        "已搜索当前文件夹及所有子文件夹，没有匹配「$normalizedQuery」的媒体。可关闭「包含子文件夹」缩小范围、检查标签、观看、类型或收藏筛选，或清除搜索返回目录。"
    } else {
        "当前文件夹中没有匹配「$normalizedQuery」的媒体。可开启「包含子文件夹」扩大范围、检查标签或其他筛选条件，或清除搜索返回目录。"
    }
    EmptyState(
        icon = Icons.Rounded.SearchOff,
        title = "未找到匹配的媒体",
        description = description,
        modifier = modifier,
        action = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AppPrimaryButton(text = "清除搜索", onClick = onClearSearch)
                if (hasActiveFilters) {
                    Spacer(Modifier.height(AppSpacing.controlGap))
                    AppSecondaryButton(text = "清除筛选", onClick = onClearFilters)
                }
            }
        },
    )
}

@Composable
internal fun FolderGridContent(
    uiState: FolderUiState,
    onOpenDirectory: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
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
        modifier = modifier,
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
                SectionHeader(title = "文件夹", meta = "${uiState.subfolders.size} 个")
            }
            items(
                items = uiState.subfolders,
                key = { "dir-${it.path}" },
            ) { subfolder ->
                SubfolderGridTile(
                    subfolder = subfolder,
                    onClick = { onOpenDirectory(subfolder.path) },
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
                        uiState.isSearchActive -> "搜索结果"
                        uiState.subfolders.isNotEmpty() -> "此处的媒体"
                        else -> "媒体"
                    },
                    meta = "${uiState.items.size} 个",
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
                    onLongClick = {
                        if (!uiState.selectionMode) onToggleSelection(item.id)
                    },
                    onToggleFavorite = { onToggleFavorite(item) },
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

@Composable
internal fun FolderListContent(
    uiState: FolderUiState,
    onOpenDirectory: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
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
        modifier = modifier,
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
                SectionHeader(title = "文件夹", meta = "${uiState.subfolders.size} 个")
            }
            items(
                count = uiState.subfolders.size,
                key = { index -> "dir-${uiState.subfolders[index].path}" },
            ) { index ->
                SubfolderListRow(
                    subfolder = uiState.subfolders[index],
                    onClick = { onOpenDirectory(uiState.subfolders[index].path) },
                )
            }
        }
        if (uiState.items.isNotEmpty()) {
            item(key = "items-header") {
                SectionHeader(
                    title = when {
                        uiState.isSearchActive -> "搜索结果"
                        uiState.subfolders.isNotEmpty() -> "此处的媒体"
                        else -> "媒体"
                    },
                    meta = "${uiState.items.size} 个",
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
                    onLongClick = {
                        if (!uiState.selectionMode) onToggleSelection(item.id)
                    },
                    onToggleFavorite = { onToggleFavorite(item) },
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
