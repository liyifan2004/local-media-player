/*
[INPUT]: 依赖 Compose Material3（DropdownMenu/HorizontalDivider/SnackbarHost/TextButton）、图标（含 Star/StarBorder/Close/Check）、foundation（horizontalScroll/combinedClickable/border）、semantics（selected）、lifecycle-runtime-compose、saveable；依赖同包 FolderViewModel、FolderUiState、toSelectionTarget；依赖 ui.components（AppTopBar、AppPrimaryButton、AppSecondaryButton、BreadcrumbBar、SectionHeader、EmptyState、ChoiceChip、MediaThumbnail、DurationBadge、PlaybackProgressBar、DelayedLoadingIndicator）、ui.formatDuration、ui.theme、data.MediaItemEntity、domain（Breadcrumb、FolderDirectoryNode、MediaType、MediaSortField、SortDirection、PlaybackFilter、MediaTypeFilter、MediaSelectionPolicy、MediaSelectionSummary、ScreenLayoutPolicy）
[OUTPUT]: 导出 FolderRoute 与 FolderScreen 可组合函数
[POS]: ui/folder 的目录浏览页。顶层标题显示导入文件夹名与媒体总数，进入子目录后在顶栏下方显示紧凑面包屑；顶栏排序菜单选择排序字段与升降序（文件夹按名称同步方向），当前目录有媒体时显示横向滚动筛选芯片行（观看状态、媒体类型与仅收藏）；子文件夹与媒体卡片支持网格（列数按屏宽自适应）/列表双视图切换，媒体卡片显示续播进度与收藏切换星标（48dp 热区，网格缩略图右上、列表行尾部）；长按媒体卡或列表行进入多选模式（子文件夹不参与），顶栏切换为「已选 N 项」与总时长并显示退出、全选/取消全选与智能收藏批量操作栏，选中条目显示 accent 描边与 Check 圆形标记，系统返回键优先退出多选，批量结果经 Snackbar 提示；筛选后无结果显示「没有符合条件的媒体」空态与清除筛选；每个目录、视图与浏览选项组合的滚动位置独立记忆，进入子目录从顶部开始、返回上级恢复原位。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.Breadcrumb
import com.liyifan.oneframe.domain.FolderDirectoryNode
import com.liyifan.oneframe.domain.MediaSelectionPolicy
import com.liyifan.oneframe.domain.MediaSelectionSummary
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.MediaTypeFilter
import com.liyifan.oneframe.domain.PlaybackFilter
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.BreadcrumbBar
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import kotlinx.coroutines.flow.collect

@Composable
fun FolderRoute(
    viewModel: FolderViewModel,
    onBack: () -> Unit,
    onItemClick: (Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var gridMode by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler {
        if (uiState.selectionMode) {
            viewModel.exitSelection()
        } else if (!viewModel.navigateUp()) {
            onBack()
        }
    }

    FolderScreen(
        uiState = uiState,
        gridMode = gridMode,
        snackbarHostState = snackbarHostState,
        onToggleViewMode = { gridMode = !gridMode },
        onSortFieldChange = viewModel::setSortField,
        onSortDirectionChange = viewModel::setSortDirection,
        onPlaybackFilterChange = viewModel::setPlaybackFilter,
        onMediaTypeFilterChange = viewModel::setMediaTypeFilter,
        onOnlyFavoritesChange = viewModel::setOnlyFavorites,
        onToggleFavorite = viewModel::toggleFavorite,
        onClearFilters = viewModel::clearFilters,
        onNavigateUp = { if (!viewModel.navigateUp()) onBack() },
        onOpenDirectory = viewModel::openDirectory,
        onItemClick = onItemClick,
        onToggleSelection = viewModel::toggleSelection,
        onSelectAll = viewModel::selectAll,
        onClearSelection = viewModel::exitSelection,
        onSetSelectedFavorite = viewModel::setSelectedFavorite,
        onBack = onBack,
    )
}

@Composable
private fun FolderScreen(
    uiState: FolderUiState,
    gridMode: Boolean,
    snackbarHostState: SnackbarHostState,
    onToggleViewMode: () -> Unit,
    onSortFieldChange: (MediaSortField) -> Unit,
    onSortDirectionChange: (SortDirection) -> Unit,
    onPlaybackFilterChange: (PlaybackFilter) -> Unit,
    onMediaTypeFilterChange: (MediaTypeFilter) -> Unit,
    onOnlyFavoritesChange: (Boolean) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onClearFilters: () -> Unit,
    onNavigateUp: () -> Unit,
    onOpenDirectory: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onSetSelectedFavorite: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val folder = uiState.folder
    val crumbs = remember(folder?.name, uiState.currentPath) {
        buildBreadcrumbs(folder?.name.orEmpty(), uiState.currentPath)
    }
    val selectionTargets = remember(uiState.items) {
        uiState.items.map { it.toSelectionTarget() }
    }
    val selectionSummary = remember(selectionTargets, uiState.selectedIds) {
        MediaSelectionPolicy.summary(uiState.selectedIds, selectionTargets)
    }
    val desiredFavorite = remember(selectionTargets, uiState.selectedIds) {
        MediaSelectionPolicy.desiredFavorite(uiState.selectedIds, selectionTargets)
    }
    val scrollMemory = rememberSaveable(
        saver = FolderScrollMemory.Saver,
    ) { FolderScrollMemory() }
    val scrollKey = buildString {
        append(if (gridMode) "grid" else "list")
        append(':').append(uiState.currentPath)
        append(':').append(uiState.sortField.name)
        append(':').append(uiState.sortDirection.name)
        append(':').append(uiState.playbackFilter.name)
        append(':').append(uiState.mediaTypeFilter.name)
        append(':').append(uiState.onlyFavorites)
    }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    Scaffold(
        containerColor = appColors.background,
        topBar = {
            Column {
                if (uiState.selectionMode) {
                    AppTopBar(
                        title = "已选 ${uiState.selectedIds.size} 项",
                        subtitle = if (selectionSummary.totalDurationMs > 0L) {
                            "总时长 ${formatDuration(selectionSummary.totalDurationMs)}"
                        } else {
                            null
                        },
                        onBack = null,
                        actions = {
                            IconButton(onClick = onClearSelection) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "退出多选",
                                    tint = appColors.textPrimary,
                                )
                            }
                        },
                    )
                    SelectionActionBar(
                        summary = selectionSummary,
                        desiredFavorite = desiredFavorite,
                        onToggleSelectAll = {
                            if (selectionSummary.allSelected) onClearSelection() else onSelectAll()
                        },
                        onSetFavorite = onSetSelectedFavorite,
                    )
                } else {
                    AppTopBar(
                        title = folder?.name ?: "目录",
                        subtitle = folder?.let { "共 ${uiState.totalMediaCount} 个媒体文件" },
                        onBack = onNavigateUp,
                        backContentDescription = if (uiState.currentPath.isEmpty()) "返回媒体库" else "返回上一级",
                        actions = {
                            Box {
                                IconButton(onClick = { sortMenuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sort,
                                        contentDescription = "排序方式",
                                        tint = appColors.textSecondary,
                                    )
                                }
                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false },
                                    containerColor = appColors.surfaceElevated,
                                ) {
                                    MediaSortField.entries.forEach { field ->
                                        SortMenuOption(
                                            text = sortFieldLabel(field),
                                            selected = uiState.sortField == field,
                                            onClick = {
                                                sortMenuExpanded = false
                                                onSortFieldChange(field)
                                            },
                                        )
                                    }
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = Spacing.s4),
                                        color = appColors.borderSubtle,
                                    )
                                    SortDirection.entries.forEach { direction ->
                                        SortMenuOption(
                                            text = sortDirectionLabel(direction),
                                            selected = uiState.sortDirection == direction,
                                            onClick = {
                                                sortMenuExpanded = false
                                                onSortDirectionChange(direction)
                                            },
                                        )
                                    }
                                    Text(
                                        text = "文件夹按名称排序",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = appColors.textTertiary,
                                        modifier = Modifier.padding(
                                            horizontal = Spacing.s16,
                                            vertical = Spacing.s8,
                                        ),
                                    )
                                }
                            }
                            IconButton(onClick = onToggleViewMode) {
                                Icon(
                                    imageVector = if (gridMode) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                    contentDescription = if (gridMode) "切换为列表视图" else "切换为网格视图",
                                    tint = appColors.textSecondary,
                                )
                            }
                        },
                    )
                    if (folder != null && uiState.currentPath.isNotEmpty()) {
                        BreadcrumbBar(
                            crumbs = crumbs,
                            onNavigate = onOpenDirectory,
                            modifier = Modifier.padding(
                                start = AppSpacing.screenHorizontal - Spacing.s8,
                                end = AppSpacing.screenHorizontal,
                                bottom = Spacing.s4,
                            ),
                        )
                    }
                    if (folder != null && uiState.mediaInDirectoryCount > 0) {
                        FilterChipsRow(
                            playbackFilter = uiState.playbackFilter,
                            mediaTypeFilter = uiState.mediaTypeFilter,
                            onlyFavorites = uiState.onlyFavorites,
                            onPlaybackFilterChange = onPlaybackFilterChange,
                            onMediaTypeFilterChange = onMediaTypeFilterChange,
                            onOnlyFavoritesChange = onOnlyFavoritesChange,
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    DelayedLoadingIndicator()
                }
            }

            uiState.notFound || folder == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.FolderOpen,
                        title = "文件夹已不在媒体库中",
                        description = "它可能已被移除，返回媒体库重新导入或选择其他文件夹。",
                        action = {
                            AppPrimaryButton(text = "返回媒体库", onClick = onBack)
                        },
                    )
                }
            }

            uiState.subfolders.isEmpty() && uiState.items.isEmpty() && uiState.mediaInDirectoryCount == 0 -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.FolderOpen,
                        title = "这里没有媒体文件",
                        description = if (uiState.currentPath.isEmpty()) {
                            "这个文件夹中没有可播放的视频或音频。"
                        } else {
                            "这个文件夹及其子文件夹中没有可播放的媒体文件。"
                        },
                        action = if (uiState.currentPath.isNotEmpty()) {
                            {
                                AppSecondaryButton(text = "返回上一级", onClick = onNavigateUp)
                            }
                        } else {
                            null
                        },
                    )
                }
            }

            else -> {
                key(scrollKey) {
                    val initialScroll = scrollMemory[scrollKey]
                    val saveScroll: (Int, Int) -> Unit = { index, offset ->
                        scrollMemory.put(scrollKey, index, offset)
                    }
                    if (gridMode) {
                        FolderGridContent(
                            uiState = uiState,
                            onOpenDirectory = onOpenDirectory,
                            onItemClick = onItemClick,
                            onToggleFavorite = onToggleFavorite,
                            onToggleSelection = onToggleSelection,
                            onClearFilters = onClearFilters,
                            initialScroll = initialScroll,
                            onSaveScroll = saveScroll,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding),
                        )
                    } else {
                        FolderListContent(
                            uiState = uiState,
                            onOpenDirectory = onOpenDirectory,
                            onItemClick = onItemClick,
                            onToggleFavorite = onToggleFavorite,
                            onToggleSelection = onToggleSelection,
                            onClearFilters = onClearFilters,
                            initialScroll = initialScroll,
                            onSaveScroll = saveScroll,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding),
                        )
                    }
                }
            }
        }
    }
}

private fun sortFieldLabel(field: MediaSortField): String = when (field) {
    MediaSortField.NAME -> "名称"
    MediaSortField.ADDED_AT -> "添加时间"
    MediaSortField.DURATION -> "时长"
    MediaSortField.SIZE -> "文件大小"
    MediaSortField.PROGRESS -> "观看进度"
}

private fun sortDirectionLabel(direction: SortDirection): String = when (direction) {
    SortDirection.ASC -> "升序"
    SortDirection.DESC -> "降序"
}

private fun playbackFilterLabel(filter: PlaybackFilter): String = when (filter) {
    PlaybackFilter.ALL -> "全部"
    PlaybackFilter.UNWATCHED -> "未观看"
    PlaybackFilter.IN_PROGRESS -> "观看中"
    PlaybackFilter.WATCHED -> "已看完"
}

private fun mediaTypeFilterLabel(filter: MediaTypeFilter): String = when (filter) {
    MediaTypeFilter.ALL -> "全部"
    MediaTypeFilter.VIDEO -> "视频"
    MediaTypeFilter.AUDIO -> "音频"
}

@Composable
private fun SortMenuOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) appColors.accent else appColors.textPrimary,
            )
        },
        leadingIcon = {
            Box(
                modifier = Modifier.size(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "已选中",
                        tint = appColors.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        onClick = onClick,
    )
}

@Composable
private fun FilterChipsRow(
    playbackFilter: PlaybackFilter,
    mediaTypeFilter: MediaTypeFilter,
    onlyFavorites: Boolean,
    onPlaybackFilterChange: (PlaybackFilter) -> Unit,
    onMediaTypeFilterChange: (MediaTypeFilter) -> Unit,
    onOnlyFavoritesChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                bottom = Spacing.s8,
            ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "观看",
            style = MaterialTheme.typography.labelMedium,
            color = appColors.textTertiary,
        )
        PlaybackFilter.entries.forEach { filter ->
            ChoiceChip(
                text = playbackFilterLabel(filter),
                selected = playbackFilter == filter,
                onClick = { onPlaybackFilterChange(filter) },
            )
        }
        Box(
            modifier = Modifier
                .padding(horizontal = Spacing.s4)
                .width(1.dp)
                .height(20.dp)
                .background(appColors.borderSubtle),
        )
        Text(
            text = "类型",
            style = MaterialTheme.typography.labelMedium,
            color = appColors.textTertiary,
        )
        MediaTypeFilter.entries.forEach { filter ->
            ChoiceChip(
                text = mediaTypeFilterLabel(filter),
                selected = mediaTypeFilter == filter,
                onClick = { onMediaTypeFilterChange(filter) },
            )
        }
        Box(
            modifier = Modifier
                .padding(horizontal = Spacing.s4)
                .width(1.dp)
                .height(20.dp)
                .background(appColors.borderSubtle),
        )
        ChoiceChip(
            text = "收藏",
            selected = onlyFavorites,
            onClick = { onOnlyFavoritesChange(!onlyFavorites) },
        )
    }
}

@Composable
private fun SelectionActionBar(
    summary: MediaSelectionSummary,
    desiredFavorite: Boolean?,
    onToggleSelectAll: () -> Unit,
    onSetFavorite: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                bottom = Spacing.s8,
            )
            .semantics { paneTitle = "批量操作" },
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onToggleSelectAll) {
            Text(
                text = if (summary.allSelected) "取消全选" else "全选",
                style = MaterialTheme.typography.labelLarge,
                color = appColors.accent,
            )
        }
        Spacer(Modifier.weight(1f))
        if (desiredFavorite != null) {
            AppPrimaryButton(
                text = if (desiredFavorite) "收藏所选" else "取消收藏所选",
                leadingIcon = if (desiredFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                onClick = { onSetFavorite(desiredFavorite) },
            )
        }
    }
}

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

private fun buildBreadcrumbs(rootLabel: String, currentPath: String): List<Breadcrumb> {
    val result = mutableListOf(Breadcrumb(path = "", label = rootLabel))
    var prefix = ""
    for (segment in currentPath.split('/').filter { it.isNotEmpty() }) {
        prefix = if (prefix.isEmpty()) segment else "$prefix/$segment"
        result += Breadcrumb(path = prefix, label = segment)
    }
    return result
}

@Composable
private fun FolderGridContent(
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
private fun FolderListContent(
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

@Composable
private fun SubfolderGridTile(
    subfolder: FolderDirectoryNode,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.s12)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(appColors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = appColors.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Text(
                text = subfolder.name,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = buildString {
                    append("${subfolder.mediaCount} 个媒体")
                    if (subfolder.subfolderCount > 0) {
                        append(" · ${subfolder.subfolderCount} 个子文件夹")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaGridTile(
    item: MediaItemEntity,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val shape = MaterialTheme.shapes.small
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, appColors.accent, shape)
                } else {
                    Modifier
                },
            )
            .combinedClickable(
                onClickLabel = if (isSelectionMode) "选择" else "播放",
                onLongClickLabel = if (!isSelectionMode) "进入多选" else null,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .semantics { if (isSelectionMode) selected = isSelected },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(shape),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = shape,
            )
            if (isSelectionMode) {
                SelectionMarker(
                    isSelected = isSelected,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Spacing.s4),
                )
            }
            if (item.durationMs > 0L) {
                DurationBadge(
                    durationMs = item.durationMs,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s8),
                )
            }
            if (item.positionMs > 0L && item.durationMs > 0L) {
                PlaybackProgressBar(
                    progress = progress,
                    trackColor = Color.Black.copy(alpha = 0.4f),
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
            FavoriteToggleButton(
                isFavorite = item.isFavorite,
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Spacing.s4)
                    .background(
                        color = appColors.surface.copy(alpha = 0.85f),
                        shape = CircleShape,
                    ),
            )
        }
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.s4))
        MediaMetaText(item = item, progressTextColor = appColors.textSecondary)
    }
}

@Composable
private fun SubfolderListRow(
    subfolder: FolderDirectoryNode,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.s8, vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(MaterialTheme.shapes.small)
                .background(appColors.surfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = subfolder.name,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = buildString {
                    append("${subfolder.mediaCount} 个媒体文件")
                    if (subfolder.subfolderCount > 0) {
                        append(" · ${subfolder.subfolderCount} 个子文件夹")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = appColors.textTertiary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaListRow(
    item: MediaItemEntity,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val shape = MaterialTheme.shapes.small
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isSelected) appColors.accentContainer else Color.Transparent, shape)
            .then(
                if (isSelected) {
                    Modifier.border(1.5.dp, appColors.accent, shape)
                } else {
                    Modifier
                },
            )
            .combinedClickable(
                onClickLabel = if (isSelectionMode) "选择" else "播放",
                onLongClickLabel = if (!isSelectionMode) "进入多选" else null,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .semantics { if (isSelectionMode) selected = isSelected }
            .padding(horizontal = Spacing.s8, vertical = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSelectionMode) {
            SelectionMarker(
                isSelected = isSelected,
                modifier = Modifier.padding(end = Spacing.s8),
            )
        }
        Box(
            modifier = Modifier
                .width(112.dp)
                .height(63.dp)
                .clip(MaterialTheme.shapes.small),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = MaterialTheme.shapes.small,
                iconSize = 24.dp,
            )
            if (item.durationMs > 0L) {
                DurationBadge(
                    durationMs = item.durationMs,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s4),
                )
            }
            if (item.positionMs > 0L && item.durationMs > 0L) {
                PlaybackProgressBar(
                    progress = progress,
                    trackColor = Color.Black.copy(alpha = 0.4f),
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            MediaMetaText(item = item, progressTextColor = appColors.textSecondary)
        }
        FavoriteToggleButton(
            isFavorite = item.isFavorite,
            onClick = onToggleFavorite,
        )
    }
}

@Composable
private fun SelectionMarker(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(
                if (isSelected) appColors.accent else appColors.surface.copy(alpha = 0.9f),
            )
            .border(
                width = 1.5.dp,
                color = if (isSelected) appColors.accent else appColors.textSecondary,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = appColors.onAccent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun FavoriteToggleButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.semantics { selected = isFavorite },
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = if (isFavorite) "取消收藏" else "收藏",
            tint = if (isFavorite) appColors.accent else appColors.textTertiary,
        )
    }
}

@Composable
private fun MediaMetaText(
    item: MediaItemEntity,
    progressTextColor: Color,
) {
    val hasProgress = item.positionMs > 0L && item.durationMs > 0L
    Text(
        text = if (hasProgress) {
            "已看到 ${formatDuration(item.positionMs)} / ${formatDuration(item.durationMs)}"
        } else {
            "${if (item.mediaType == MediaType.VIDEO) "视频" else "音频"} · ${formatDuration(item.durationMs)}"
        },
        style = MaterialTheme.typography.bodySmall.tabular(),
        color = if (hasProgress) progressTextColor else appColors.textTertiary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** 记忆每个「视图+目录路径」的滚动位置；onDispose 时写回，返回上级目录时恢复。 */
private class FolderScrollMemory(initial: Map<String, List<Int>> = emptyMap()) {
    private val offsets: MutableMap<String, List<Int>> = LinkedHashMap(initial)

    operator fun get(key: String): List<Int>? = offsets[key]

    fun put(key: String, index: Int, offset: Int) {
        offsets[key] = listOf(index, offset)
    }

    fun snapshot(): Map<String, List<Int>> = offsets.toMap()

    companion object {
        val Saver: Saver<FolderScrollMemory, Map<String, List<Int>>> = Saver(
            save = { it.snapshot() },
            restore = { FolderScrollMemory(it) },
        )
    }
}
