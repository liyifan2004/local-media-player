/*
[INPUT]: 依赖 Compose foundation（LazyVerticalGrid/LazyColumn/布局/rememberUpdatedState）、Material3 组件（SectionHeader/EmptyState/AppSecondaryButton）、图标 FilterList；依赖同包 FolderUiState、FolderMediaItems（SubfolderGridTile、MediaGridTile、SubfolderListRow、MediaListRow）；依赖 data.MediaItemEntity、domain.ScreenLayoutPolicy、ui.theme、ui.components（SectionHeader、EmptyState、AppSecondaryButton）
[OUTPUT]: 导出内部 FolderGridContent、FolderListContent；文件内私有 FilterEmptyState
[POS]: ui/folder 的目录内容渲染层。按网格（列数由 ScreenLayoutPolicy 依屏宽计算，最小 180dp）或列表双视图排列文件夹段与媒体段，滚动位置在 dispose 时回调写回；筛选无结果而目录仍有媒体时显示清除筛选空态。不持有业务状态，不直接访问 ViewModel。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing

@Composable
private fun FilterEmptyState(
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        icon = Icons.Rounded.FilterList,
        title = "没有符合条件的媒体",
        description = "当前观看状态、媒体类型或收藏筛选下没有匹配项，清除筛选可查看全部媒体。",
        modifier = modifier,
        action = {
            AppSecondaryButton(text = "清除筛选", onClick = onClearFilters)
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
                    title = if (uiState.subfolders.isNotEmpty()) "此处的媒体" else "媒体",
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
                )
            }
        }
        if (uiState.items.isEmpty() && uiState.mediaInDirectoryCount > 0) {
            item(
                key = "filter-empty",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                FilterEmptyState(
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
                    title = if (uiState.subfolders.isNotEmpty()) "此处的媒体" else "媒体",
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
                )
            }
        }
        if (uiState.items.isEmpty() && uiState.mediaInDirectoryCount > 0) {
            item(key = "filter-empty") {
                FilterEmptyState(
                    onClearFilters = onClearFilters,
                    modifier = Modifier.padding(top = AppSpacing.blockGap),
                )
            }
        }
    }
}
