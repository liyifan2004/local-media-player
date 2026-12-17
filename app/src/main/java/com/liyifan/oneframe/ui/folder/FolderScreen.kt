/*
[INPUT]: 依赖 Compose Material3（Scaffold/SnackbarHost/IconButton/Text）、图标（FolderOpen/Close/Sort/ViewAgenda/GridView/Search）、foundation（layout、padding）、lifecycle-runtime-compose、saveable、ui.focus.focusRequester、ui.platform.LocalContext、ui.res.stringResource 与 R.string 的 folder_* 字符串资源；依赖同包 FolderViewModel、FolderUiState、FolderTagUiState、FolderTitleEditState、toSelectionTarget、FolderMessages（showFolderMessage）、FolderControls（SortMenuOption、sortFieldLabel、sortDirectionLabel、PlayQueueMenu、FilterChipsRow、SelectionActionBar、RemoveSelectedMediaDialog、MarkUnwatchedConfirmDialog）、FolderContent（FolderGridContent、FolderListContent）、FolderSearchBar（FolderSearchInput、FolderSearchOptionsRow）、FolderTagDialog、RenameMediaDialog、FolderPlaylistExporter（rememberFolderPlaylistExport、playlistSourceName）、FolderPlaylistImporter（rememberFolderPlaylistImport）、FolderPlaylistImportDialog（PlaylistImportConfirmDialog）；依赖 ui.components（AppTopBar、AppPrimaryButton、AppSecondaryButton、BreadcrumbBar、DelayedLoadingIndicator、EmptyState、rememberInitialScreenFocusRequester、initialFocusGroup、rememberFocusReturnOnDismiss）、ui.player.PlaybackQueueHandoff、ui.formatDuration、ui.theme、data.MediaItemEntity、domain（Breadcrumb、M3uEntry、MediaSortField、SortDirection、PlaybackFilter、MediaTypeFilter、MediaSelectionPolicy、QueuePlaybackPolicy）；焦点控件复用 ui.components 的 AppFocusIconButton、AppTextButton
[OUTPUT]: 导出 FolderRoute 与 FolderScreen；文件内私有 buildBreadcrumbs 与 FolderScrollMemory
[POS]: ui/folder 的目录浏览页顶层编排。持有路由状态与标签/标题编辑弹层状态收集、经 LocalContext 传入 showFolderMessage 展示资源化 Snackbar 消息（可撤销消息点击「撤销」回调 viewModel.undoLastRemoval）、搜索栏展开状态（网格/列表视图状态取自 uiState.gridMode 并经 viewModel.setGridMode 持久化）、移除所选媒体确认弹窗与标记为未观看确认弹窗状态（选择清空时自动关闭弹窗，确认后才调用批量重置回调）、标签弹层关闭后经 rememberFocusReturnOnDismiss 归还焦点；系统返回键优先级（关闭播放列表导入确认弹窗 → 关闭标题编辑弹窗 → 关闭标签弹层 → 退出多选 → 清空搜索词或收起搜索栏 → 逐级上移 → 退出页面）、顶栏搜索入口、排序菜单入口、播放选项入口与可见的「选择」多选入口（触发 viewModel.enterSelectionMode，零选中也可进入多选）、搜索输入框/递归开关与结果计数行挂载、面包屑与筛选行（含标签筛选入口与选中标签回调，搜索态、目录有媒体或标签筛选激活时显示）挂载、加载/不存在/空目录分支向 EmptyState 分发，并将滚动位置（含当前标签筛选）写入 FolderScrollMemory 后交给 FolderContent 渲染；标签筛选菜单由 FilterChipsRow 内部 DropdownMenu 承载，标签弹层显示时在页面外挂载 FolderTagDialog 并转发切换与新建回调，标题编辑弹窗显示时在页面外挂载 RenameMediaDialog 并转发保存/输入变更/关闭回调；TV/键盘输入下就绪后按错误态/空态主按钮或内容首项（焦点组落到首个条目）请求确定性初始焦点，触屏手机不主动请求。FolderRoute 的「播放全部」把当前可见媒体 id 经 QueuePlaybackPolicy 顺序归一后写入 PlaybackQueueHandoff 并导航首项，「随机播放」写入 Fisher-Yates 洗牌结果并导航洗牌首项，单项点击前清空旧交接队列，播放页消费后即清空；播放列表导出经 rememberFolderPlaylistExport 以当前可见 items 映射的 M3uEntry 快照启动 CreateDocument 选择器；播放列表导入经 rememberFolderPlaylistImport 以当前导入文件夹全部媒体（uiState.allItems）为匹配库启动 OpenDocument 选择器，全部匹配时直接按文件顺序写入 PlaybackQueueHandoff 并导航首项，存在未匹配或重复跳过时在页面外挂载 PlaylistImportConfirmDialog 展示匹配摘要，用户确认后写入 PlaybackQueueHandoff 并导航首项，取消或返回键关闭且不播放，目录变化时清空待确认状态；无匹配、过大与失败文案经本地化 context.getString 后通过 viewModel.postInfoMessage 复用单一消息收集循环展示，导出结果文案同此通道。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.Breadcrumb
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.MediaSelectionPolicy
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaTypeFilter
import com.liyifan.oneframe.domain.PlaybackFilter
import com.liyifan.oneframe.domain.QueuePlaybackPolicy
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.BreadcrumbBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.rememberFocusReturnOnDismiss
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.player.PlaybackQueueHandoff
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.flow.collect

@Composable
fun FolderRoute(
    viewModel: FolderViewModel,
    onBack: () -> Unit,
    onItemClick: (Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tagState by viewModel.tagState.collectAsStateWithLifecycle()
    val titleEditState by viewModel.titleEditState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val undoActionLabel = stringResource(R.string.folder_undo)
    rememberFocusReturnOnDismiss(visible = tagState.visible)

    LaunchedEffect(viewModel, undoActionLabel, context) {
        viewModel.messages.collect { message ->
            showFolderMessage(
                context = context,
                snackbarHostState = snackbarHostState,
                message = message,
                onUndo = viewModel::undoLastRemoval,
                actionLabel = undoActionLabel,
            )
        }
    }
    LaunchedEffect(uiState.currentPath) {
        searchExpanded = false
    }

    val playlistImport = rememberFolderPlaylistImport(
        libraryItems = { uiState.allItems },
        onPlayQueue = { mediaIds ->
            val firstId = mediaIds.firstOrNull()
            if (firstId != null) {
                PlaybackQueueHandoff.set(mediaIds, initialMediaId = firstId)
                onItemClick(firstId)
            }
        },
        onMessage = viewModel::postInfoMessage,
        resetKey = uiState.folder?.id to uiState.currentPath,
    )

    BackHandler {
        if (playlistImport.pendingImport != null) {
            playlistImport.onDismissPendingImport()
        } else if (titleEditState.visible) {
            viewModel.dismissTitleEditor()
        } else if (tagState.visible) {
            viewModel.dismissTagDialog()
        } else if (uiState.selectionMode) {
            viewModel.exitSelection()
        } else if (uiState.folder != null && (searchExpanded || uiState.isSearchActive)) {
            if (uiState.searchQuery.isNotEmpty()) {
                viewModel.clearSearch()
            } else {
                searchExpanded = false
            }
        } else if (!viewModel.navigateUp()) {
            onBack()
        }
    }

    val startVisiblePlayback: (shuffle: Boolean) -> Unit = { shuffle ->
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = uiState.items.map { item -> item.id },
            shuffle = shuffle,
        )
        val firstId = order.firstOrNull()
        if (firstId != null) {
            PlaybackQueueHandoff.set(order)
            onItemClick(firstId)
        }
    }
    val playlistExport = rememberFolderPlaylistExport(onMessage = viewModel::postInfoMessage)
    val exportVisiblePlaylist: () -> Unit = {
        playlistExport.onExportRequested(
            playlistSourceName(uiState.folder?.name, uiState.currentPath),
            uiState.items.map { item ->
                M3uEntry(title = item.title, uri = item.uri, durationMs = item.durationMs)
            },
        )
    }
    FolderScreen(
        uiState = uiState,
        searchExpanded = searchExpanded,
        snackbarHostState = snackbarHostState,
        onToggleViewMode = { viewModel.setGridMode(!uiState.gridMode) },
        onOpenSearch = { searchExpanded = true },
        onCloseSearch = {
            viewModel.clearSearch()
            searchExpanded = false
        },
        onSearchQueryChange = viewModel::setSearchQuery,
        onToggleSearchRecursive = viewModel::toggleSearchRecursive,
        onClearSearch = viewModel::clearSearch,
        onSortFieldChange = viewModel::setSortField,
        onSortDirectionChange = viewModel::setSortDirection,
        onPlaybackFilterChange = viewModel::setPlaybackFilter,
        onMediaTypeFilterChange = viewModel::setMediaTypeFilter,
        onOnlyFavoritesChange = viewModel::setOnlyFavorites,
        onTagFilterChange = viewModel::setTagFilter,
        onToggleFavorite = viewModel::toggleFavorite,
        onEditMediaTags = viewModel::openTagDialogForMedia,
        onClearFilters = viewModel::clearFilters,
        onNavigateUp = { if (!viewModel.navigateUp()) onBack() },
        onOpenDirectory = viewModel::openDirectory,
        onItemClick = { mediaId ->
            PlaybackQueueHandoff.clear()
            onItemClick(mediaId)
        },
        onPlayAll = { startVisiblePlayback(false) },
        onShuffleAll = { startVisiblePlayback(true) },
        onExportPlaylist = exportVisiblePlaylist,
        isExportingPlaylist = playlistExport.isExporting,
        onImportPlaylist = playlistImport.onImportRequested,
        isImportingPlaylist = playlistImport.isImporting,
        onEnterSelection = viewModel::enterSelectionMode,
        onToggleSelection = viewModel::toggleSelection,
        onSelectAll = viewModel::selectAll,
        onClearSelection = viewModel::exitSelection,
        onSetSelectedFavorite = viewModel::setSelectedFavorite,
        onRequestRenameTitle = viewModel::openTitleEditor,
        onRequestTags = viewModel::openTagDialog,
        onMarkSelectedWatched = viewModel::markSelectedWatched,
        onMarkSelectedUnwatched = viewModel::resetSelectedWatched,
        onHideSelected = viewModel::hideSelectedMedia,
        onRemoveSelected = viewModel::removeSelectedMedia,
        onBack = onBack,
    )
    if (tagState.visible) {
        FolderTagDialog(
            state = tagState,
            onDismiss = viewModel::dismissTagDialog,
            onToggleTag = viewModel::toggleTagForSelected,
            onCreateTag = viewModel::createTagForSelected,
        )
    }
    if (titleEditState.visible) {
        RenameMediaDialog(
            state = titleEditState,
            onConfirm = viewModel::renameMediaTitle,
            onInputChange = viewModel::clearTitleEditError,
            onDismiss = viewModel::dismissTitleEditor,
        )
    }
    playlistImport.pendingImport?.let { pending ->
        PlaylistImportConfirmDialog(
            pending = pending,
            onConfirm = playlistImport.onConfirmPendingImport,
            onDismiss = playlistImport.onDismissPendingImport,
        )
    }
}

@Composable
private fun FolderScreen(
    uiState: FolderUiState,
    searchExpanded: Boolean,
    snackbarHostState: SnackbarHostState,
    onToggleViewMode: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearchRecursive: () -> Unit,
    onClearSearch: () -> Unit,
    onSortFieldChange: (MediaSortField) -> Unit,
    onSortDirectionChange: (SortDirection) -> Unit,
    onPlaybackFilterChange: (PlaybackFilter) -> Unit,
    onMediaTypeFilterChange: (MediaTypeFilter) -> Unit,
    onOnlyFavoritesChange: (Boolean) -> Unit,
    onTagFilterChange: (Long?) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onEditMediaTags: (Long) -> Unit,
    onClearFilters: () -> Unit,
    onNavigateUp: () -> Unit,
    onOpenDirectory: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onExportPlaylist: () -> Unit,
    isExportingPlaylist: Boolean,
    onImportPlaylist: () -> Unit,
    isImportingPlaylist: Boolean,
    onEnterSelection: () -> Unit,
    onToggleSelection: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onSetSelectedFavorite: (Boolean) -> Unit,
    onRequestRenameTitle: () -> Unit,
    onRequestTags: () -> Unit,
    onMarkSelectedWatched: () -> Unit,
    onMarkSelectedUnwatched: () -> Unit,
    onHideSelected: () -> Unit,
    onRemoveSelected: () -> Unit,
    onBack: () -> Unit,
) {
    val folder = uiState.folder
    val notFoundShown = !uiState.isLoading && (uiState.notFound || folder == null)
    val emptyDirectoryShown = !uiState.isLoading &&
        folder != null &&
        !uiState.notFound &&
        uiState.subfolders.isEmpty() &&
        uiState.items.isEmpty() &&
        uiState.mediaInDirectoryCount == 0 &&
        !uiState.isSearchActive
    val searchFocused = searchExpanded || uiState.isSearchActive
    val initialFocusKey: String? = when {
        uiState.isLoading -> null
        notFoundShown -> "not-found"
        emptyDirectoryShown && !searchFocused -> {
            if (uiState.currentPath.isEmpty()) "empty-root" else "empty-nested"
        }
        searchFocused -> null
        else -> "content:${uiState.currentPath}"
    }
    val initialFocusRequester = rememberInitialScreenFocusRequester(
        isReady = initialFocusKey != null,
        key = initialFocusKey,
    )
    val contentFocusModifier = if (initialFocusKey?.startsWith("content") == true) {
        Modifier.initialFocusGroup(initialFocusRequester)
    } else {
        Modifier
    }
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
    val selectedMediaIds = remember(selectionTargets, uiState.selectedIds) {
        MediaSelectionPolicy.selectedMediaIds(uiState.selectedIds, selectionTargets)
    }
    val scrollMemory = rememberSaveable(
        saver = FolderScrollMemory.Saver,
    ) { FolderScrollMemory() }
    val scrollKey = buildString {
        append(if (uiState.gridMode) "grid" else "list")
        append(':').append(uiState.currentPath)
        append(':').append(uiState.sortField.name)
        append(':').append(uiState.sortDirection.name)
        append(':').append(uiState.playbackFilter.name)
        append(':').append(uiState.mediaTypeFilter.name)
        append(':').append(uiState.onlyFavorites)
        append(':').append(uiState.selectedTagId?.toString() ?: "all-tags")
        append(':').append(if (uiState.isSearchActive) "search" else "browse")
        append(':').append(uiState.searchRecursive)
    }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showRemoveDialog by remember { mutableStateOf(false) }
    var showMarkUnwatchedDialog by remember { mutableStateOf(false) }
    LaunchedEffect(selectedMediaIds.isEmpty()) {
        if (selectedMediaIds.isEmpty()) showMarkUnwatchedDialog = false
    }
    Scaffold(
        containerColor = appColors.background,
        topBar = {
            Column(
                modifier = if (initialFocusKey == "empty-root") {
                    Modifier.initialFocusGroup(initialFocusRequester)
                } else {
                    Modifier
                },
            ) {
                if (uiState.selectionMode) {
                    val selectedTitle = stringResource(
                        R.string.folder_selected_count_title,
                        uiState.selectedIds.size,
                    )
                    val selectedSubtitle = if (selectionSummary.totalDurationMs > 0L) {
                        stringResource(
                            R.string.folder_selected_total_duration,
                            formatDuration(selectionSummary.totalDurationMs),
                        )
                    } else {
                        null
                    }
                    AppTopBar(
                        title = selectedTitle,
                        subtitle = selectedSubtitle,
                        onBack = onClearSelection,
                        backContentDescription = stringResource(R.string.folder_exit_selection),
                    )
                    SelectionActionBar(
                        summary = selectionSummary,
                        desiredFavorite = desiredFavorite,
                        onToggleSelectAll = {
                            if (selectionSummary.allSelected) onClearSelection() else onSelectAll()
                        },
                        onSetFavorite = onSetSelectedFavorite,
                        onRequestRename = onRequestRenameTitle,
                        onRequestTags = onRequestTags,
                        onRequestMarkWatched = onMarkSelectedWatched,
                        onRequestMarkUnwatched = {
                            if (selectedMediaIds.isNotEmpty()) showMarkUnwatchedDialog = true
                        },
                        onRequestHide = onHideSelected,
                        onRequestRemove = {
                            if (selectedMediaIds.isNotEmpty()) showRemoveDialog = true
                        },
                    )
                } else {
                    val topBarTitle = folder?.name ?: stringResource(R.string.folder_title_fallback)
                    val topBarSubtitle = if (folder != null) {
                        stringResource(R.string.folder_media_total_format, uiState.totalMediaCount)
                    } else {
                        null
                    }
                    val backDescription = if (uiState.currentPath.isEmpty()) {
                        stringResource(R.string.folder_back_to_library)
                    } else {
                        stringResource(R.string.folder_back_to_parent)
                    }
                    AppTopBar(
                        title = topBarTitle,
                        subtitle = topBarSubtitle,
                        onBack = onNavigateUp,
                        backContentDescription = backDescription,
                        actions = {
                            PlayQueueMenu(
                                mediaCount = uiState.items.size,
                                onPlayAll = onPlayAll,
                                onShuffleAll = onShuffleAll,
                                onExportPlaylist = onExportPlaylist,
                                exportInProgress = isExportingPlaylist,
                                onImportPlaylist = onImportPlaylist,
                                importInProgress = isImportingPlaylist,
                            )
                            if (folder != null) {
                                AppFocusIconButton(
                                    onClick = {
                                        if (searchExpanded) onCloseSearch() else onOpenSearch()
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (searchExpanded) {
                                            AppIcons.Close
                                        } else {
                                            AppIcons.Search
                                        },
                                        contentDescription = if (searchExpanded) {
                                            stringResource(R.string.folder_close_search)
                                        } else {
                                            stringResource(R.string.folder_search_content_description)
                                        },
                                        tint = if (searchExpanded) {
                                            appColors.accent
                                        } else {
                                            appColors.textSecondary
                                        },
                                    )
                                }
                            }
                            Box {
                                AppFocusIconButton(onClick = { sortMenuExpanded = true }) {
                                    Icon(
                                        imageVector = AppIcons.Sort,
                                        contentDescription = stringResource(R.string.folder_sort_content_description),
                                        tint = appColors.textSecondary,
                                    )
                                }
                                AppDropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false },
                                ) {
                                    MediaSortField.entries.forEach { field ->
                                        SortMenuOption(
                                            text = sortFieldLabelText(field),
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
                                            text = sortDirectionLabelText(direction),
                                            selected = uiState.sortDirection == direction,
                                            onClick = {
                                                sortMenuExpanded = false
                                                onSortDirectionChange(direction)
                                            },
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.folder_sort_folder_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = appColors.textTertiary,
                                        modifier = Modifier.padding(
                                            horizontal = Spacing.s16,
                                            vertical = Spacing.s8,
                                        ),
                                    )
                                }
                            }
                            AppFocusIconButton(onClick = onToggleViewMode) {
                                Icon(
                                    imageVector = if (uiState.gridMode) AppIcons.ViewAgenda else AppIcons.GridView,
                                    contentDescription = if (uiState.gridMode) {
                                        stringResource(R.string.folder_switch_to_list)
                                    } else {
                                        stringResource(R.string.folder_switch_to_grid)
                                    },
                                    tint = appColors.textSecondary,
                                )
                            }
                            if (uiState.items.isNotEmpty()) {
                                val enterSelectionState = stringResource(
                                    R.string.folder_enter_selection_state,
                                )
                                AppTextButton(
                                    onClick = onEnterSelection,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .semantics { stateDescription = enterSelectionState },
                                ) {
                                    Text(
                                        text = stringResource(R.string.folder_enter_selection),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = appColors.accent,
                                    )
                                }
                            }
                        },
                    )
                    if (folder != null && searchExpanded) {
                        FolderSearchInput(
                            query = uiState.searchQuery,
                            onQueryChange = onSearchQueryChange,
                            onClearQuery = onClearSearch,
                        )
                        if (uiState.isSearchActive) {
                            FolderSearchOptionsRow(
                                recursive = uiState.searchRecursive,
                                resultCount = uiState.items.size,
                                onToggleRecursive = onToggleSearchRecursive,
                            )
                        }
                    }
                    if (folder != null && uiState.currentPath.isNotEmpty()) {
                        BreadcrumbBar(
                            crumbs = crumbs,
                            onNavigate = onOpenDirectory,
                            modifier = Modifier.padding(
                                start = com.liyifan.oneframe.ui.theme.AppLayout.groupedInset,
                                end = AppSpacing.screenHorizontal,
                                bottom = Spacing.s4,
                            ),
                        )
                    }
                    if (folder != null && (uiState.isSearchActive || uiState.mediaInDirectoryCount > 0 || uiState.tagFilterActive)) {
                        FilterChipsRow(
                            playbackFilter = uiState.playbackFilter,
                            mediaTypeFilter = uiState.mediaTypeFilter,
                            onlyFavorites = uiState.onlyFavorites,
                            tags = uiState.tags,
                            selectedTagId = uiState.selectedTagId,
                            onPlaybackFilterChange = onPlaybackFilterChange,
                            onMediaTypeFilterChange = onMediaTypeFilterChange,
                            onOnlyFavoritesChange = onOnlyFavoritesChange,
                            onTagFilterChange = onTagFilterChange,
                        )
                    }
                }
            }
        },
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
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
                        icon = AppIcons.FolderOpen,
                        title = stringResource(R.string.folder_not_found_title),
                        description = stringResource(R.string.folder_not_found_description),
                        action = {
                            AppPrimaryButton(
                                text = stringResource(R.string.folder_back_to_library),
                                onClick = onBack,
                                modifier = Modifier.focusRequester(initialFocusRequester),
                            )
                        },
                    )
                }
            }

            uiState.subfolders.isEmpty() &&
                uiState.items.isEmpty() &&
                uiState.mediaInDirectoryCount == 0 &&
                !uiState.isSearchActive -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    val emptyDescription = if (uiState.currentPath.isEmpty()) {
                        stringResource(R.string.folder_empty_description_root)
                    } else {
                        stringResource(R.string.folder_empty_description_nested)
                    }
                    EmptyState(
                        icon = AppIcons.FolderOpen,
                        title = stringResource(R.string.folder_empty_title),
                        description = emptyDescription,
                        action = if (uiState.currentPath.isNotEmpty()) {
                            {
                                AppSecondaryButton(
                                    text = stringResource(R.string.folder_back_to_parent),
                                    onClick = onNavigateUp,
                                    modifier = Modifier.focusRequester(initialFocusRequester),
                                )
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
                    if (uiState.gridMode) {
                        FolderGridContent(
                            uiState = uiState,
                            onOpenDirectory = onOpenDirectory,
                            onItemClick = onItemClick,
                            onToggleFavorite = onToggleFavorite,
                            onEditMediaTags = onEditMediaTags,
                            onToggleSelection = onToggleSelection,
                            onClearFilters = onClearFilters,
                            onClearSearch = onClearSearch,
                            initialScroll = initialScroll,
                            onSaveScroll = saveScroll,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
                                .then(contentFocusModifier),
                        )
                    } else {
                        FolderListContent(
                            uiState = uiState,
                            onOpenDirectory = onOpenDirectory,
                            onItemClick = onItemClick,
                            onToggleFavorite = onToggleFavorite,
                            onEditMediaTags = onEditMediaTags,
                            onToggleSelection = onToggleSelection,
                            onClearFilters = onClearFilters,
                            onClearSearch = onClearSearch,
                            initialScroll = initialScroll,
                            onSaveScroll = saveScroll,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
                                .then(contentFocusModifier),
                        )
                    }
                }
            }
        }
    }
    if (showRemoveDialog && selectedMediaIds.isNotEmpty()) {
        RemoveSelectedMediaDialog(
            selectedCount = selectedMediaIds.size,
            onConfirm = {
                showRemoveDialog = false
                onRemoveSelected()
            },
            onDismiss = { showRemoveDialog = false },
        )
    }
    if (showMarkUnwatchedDialog && selectedMediaIds.isNotEmpty()) {
        MarkUnwatchedConfirmDialog(
            selectedCount = selectedMediaIds.size,
            onConfirm = {
                showMarkUnwatchedDialog = false
                onMarkSelectedUnwatched()
            },
            onDismiss = { showMarkUnwatchedDialog = false },
        )
    }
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
