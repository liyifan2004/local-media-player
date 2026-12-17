/*
[INPUT]: 依赖 Compose Material3（Scaffold、SnackbarHost、SnackbarHostState、SnackbarDuration/SnackbarResult）、foundation 布局、ui.focus.focusRequester、图标 AppIcons.StarBorder、lifecycle-runtime-compose、ui.res.stringResource 与 R.string 的 favorites_* 字符串资源、kotlinx.coroutines.flow.receiveAsFlow；依赖同包 FavoritesViewModel、FavoritesUiState、FavoritesMessage、FavoritesFilterRow、FavoritesGroupList、FavoritesSortMenu、FavoritesPlayQueueMenu、favoritesFilterLabel、buildFavoritePlayOrder、FavoritesPlaylistExporter（rememberFavoritesPlaylistExport、favoritePlaylistEntries）；依赖 ui.components（AppTopBar、AppPrimaryButton、DelayedLoadingIndicator、EmptyState、rememberInitialScreenFocusRequester、initialFocusGroup）、ui.player.PlaybackQueueHandoff、ui.theme、domain（FavoritesFilter、MediaSortField、SortDirection）
[OUTPUT]: 导出 FavoritesRoute 可组合函数与 favoritesMessageText（内部含 FavoritesScreen）
[POS]: ui/favorites 的收藏聚合页入口与骨架。FavoritesRoute 收集状态并把 FavoritesMessage 与导出结果消息经同一 SnackbarHostState 串行展示，取消收藏与隐藏消息带「撤销」长时动作并回调 undoLastAction；「播放全部」把当前分组展平的可见收藏经 buildFavoritePlayOrder 顺序归一后写入 PlaybackQueueHandoff 并导航首项，「随机播放」写入 Fisher-Yates 洗牌结果并导航洗牌首项，「导出 M3U 播放列表」把当前可见收藏经 favoritePlaylistEntries 快照交给 rememberFavoritesPlaylistExport 启动 CreateDocument 选择器，单项点击前清空旧交接队列；FavoritesScreen 全部可见文案取自字符串资源 res/values/strings_favorites.xml（values-en 提供英文翻译），组装统一顶栏（返回、标题与 PlayQueue 入口）、筛选芯片行与标签下拉 + 排序菜单、加载态、无收藏空态、类型与标签组合筛选无结果空态（清除筛选或查看全部）与按位置分组的收藏列表；TV/键盘输入下就绪后聚焦空态主按钮或首条收藏（焦点组落到首个条目），触屏手机不主动请求。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FavoritesFilter
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.ui.player.PlaybackQueueHandoff
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

@Composable
fun FavoritesRoute(
    viewModel: FavoritesViewModel,
    onBack: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onBrowseLibrary: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val message = (uiState as? FavoritesUiState.Ready)?.message
    val messageText = when (message) {
        null -> null
        else -> favoritesMessageText(message)
    }
    val undoLabel = stringResource(R.string.favorites_undo)
    LaunchedEffect(message) {
        val currentMessage = message ?: return@LaunchedEffect
        val text = messageText ?: return@LaunchedEffect
        val undoable = currentMessage is FavoritesMessage.Removed ||
            currentMessage is FavoritesMessage.Hidden
        val undoRequested = if (undoable) {
            val result = snackbarHostState.showSnackbar(
                message = text,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Long,
            )
            result == SnackbarResult.ActionPerformed
        } else {
            snackbarHostState.showSnackbar(text)
            false
        }
        viewModel.consumeMessage()
        if (undoRequested) viewModel.undoLastAction()
    }
    val exportMessages = remember { Channel<String>(Channel.UNLIMITED) }
    LaunchedEffect(exportMessages) {
        exportMessages.receiveAsFlow().collect { text ->
            snackbarHostState.showSnackbar(text)
        }
    }
    val playlistExport = rememberFavoritesPlaylistExport(
        onMessage = { text -> exportMessages.trySend(text) },
    )
    val exportSourceName = stringResource(R.string.favorites_export_source_name)
    val exportVisibleFavorites: () -> Unit = {
        val groups = (uiState as? FavoritesUiState.Ready)?.groups.orEmpty()
        playlistExport.onExportRequested(
            exportSourceName,
            favoritePlaylistEntries(groups),
        )
    }

    val startVisiblePlayback: (shuffle: Boolean) -> Unit = { shuffle ->
        val groups = (uiState as? FavoritesUiState.Ready)?.groups.orEmpty()
        val order = buildFavoritePlayOrder(groups = groups, shuffle = shuffle)
        val firstId = order.firstOrNull()
        if (firstId != null) {
            PlaybackQueueHandoff.set(order, initialMediaId = firstId)
            onPlayItem(firstId)
        }
    }

    FavoritesScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onPlayItem = { mediaId ->
            PlaybackQueueHandoff.clear()
            onPlayItem(mediaId)
        },
        onPlayAll = { startVisiblePlayback(false) },
        onShuffleAll = { startVisiblePlayback(true) },
        onExportPlaylist = exportVisibleFavorites,
        isExportingPlaylist = playlistExport.isExporting,
        onBrowseLibrary = onBrowseLibrary,
        onFilterSelect = viewModel::setFilter,
        onTagFilterChange = viewModel::setTagFilter,
        onClearFilters = viewModel::clearFilters,
        onSortFieldChange = viewModel::setSortField,
        onSortDirectionChange = viewModel::setSortDirection,
        onRemoveFavorite = viewModel::removeFavorite,
        onHideItem = viewModel::hideFavorite,
    )
}

@Composable
internal fun favoritesMessageText(message: FavoritesMessage): String = when (message) {
    FavoritesMessage.Removed -> stringResource(R.string.favorites_message_removed)
    is FavoritesMessage.Restored ->
        stringResource(R.string.favorites_message_restored_format, message.title)
    FavoritesMessage.RemoveFailed -> stringResource(R.string.favorites_message_remove_failed)
    is FavoritesMessage.Hidden ->
        stringResource(R.string.favorites_message_hidden_format, message.title)
    is FavoritesMessage.Unhidden ->
        stringResource(R.string.favorites_message_unhidden_format, message.title)
    FavoritesMessage.HideFailed -> stringResource(R.string.favorites_message_hide_failed)
    FavoritesMessage.UndoFailed -> stringResource(R.string.favorites_message_undo_failed)
}

@Composable
private fun FavoritesScreen(
    uiState: FavoritesUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onExportPlaylist: () -> Unit,
    isExportingPlaylist: Boolean,
    onBrowseLibrary: () -> Unit,
    onFilterSelect: (FavoritesFilter) -> Unit,
    onTagFilterChange: (Long?) -> Unit,
    onClearFilters: () -> Unit,
    onSortFieldChange: (MediaSortField) -> Unit,
    onSortDirectionChange: (SortDirection) -> Unit,
    onRemoveFavorite: (MediaItemEntity) -> Unit,
    onHideItem: (MediaItemEntity) -> Unit,
) {
    val readyState = uiState as? FavoritesUiState.Ready
    val visibleFavoriteCount = readyState
        ?.groups
        ?.sumOf { group -> group.entries.size }
        ?: 0
    val initialFocusKey: String? = when {
        readyState == null -> null
        readyState.stats.totalCount == 0 -> "empty"
        readyState.groups.isEmpty() -> "filtered-empty"
        else -> "list"
    }
    val initialFocusRequester = rememberInitialScreenFocusRequester(
        isReady = initialFocusKey != null,
        key = initialFocusKey,
    )
    val screenTitle = stringResource(R.string.favorites_title)
    Scaffold(
        modifier = Modifier.semantics { paneTitle = screenTitle },
        containerColor = appColors.background,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AppTopBar(
                title = screenTitle,
                onBack = onBack,
                actions = {
                    FavoritesPlayQueueMenu(
                        mediaCount = visibleFavoriteCount,
                        onPlayAll = onPlayAll,
                        onShuffleAll = onShuffleAll,
                        onExportPlaylist = onExportPlaylist,
                        exportInProgress = isExportingPlaylist,
                    )
                },
            )
        },
    ) { padding ->
        when (val state = uiState) {
            FavoritesUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                DelayedLoadingIndicator()
            }

            is FavoritesUiState.Ready -> if (state.stats.totalCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = AppIcons.StarBorder,
                        title = stringResource(R.string.favorites_empty_title),
                        description = stringResource(R.string.favorites_empty_description),
                        action = {
                            AppPrimaryButton(
                                text = stringResource(R.string.favorites_back_to_library),
                                onClick = onBrowseLibrary,
                                modifier = Modifier.focusRequester(initialFocusRequester),
                            )
                        },
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = AppSpacing.screenHorizontal,
                                end = AppSpacing.screenHorizontal,
                                top = AppSpacing.screenTop,
                                bottom = Spacing.s8,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FavoritesFilterRow(
                            selected = state.filter,
                            stats = state.stats,
                            onSelect = onFilterSelect,
                            tags = state.tags,
                            selectedTagId = state.selectedTagId,
                            onTagFilterChange = onTagFilterChange,
                            modifier = Modifier.weight(1f),
                        )
                        FavoritesSortMenu(
                            sortField = state.sortField,
                            sortDirection = state.sortDirection,
                            onSortFieldChange = onSortFieldChange,
                            onSortDirectionChange = onSortDirectionChange,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        if (state.groups.isEmpty()) {
                            val selectedTag = state.tags.firstOrNull { tag ->
                                tag.id == state.selectedTagId
                            }
                            val filterLabel = favoritesFilterLabel(state.filter)
                            val description = when {
                                selectedTag == null ->
                                    stringResource(
                                        R.string.favorites_filtered_empty_by_filter,
                                        filterLabel,
                                    )
                                state.filter == FavoritesFilter.ALL ->
                                    stringResource(
                                        R.string.favorites_filtered_empty_by_tag,
                                        selectedTag.name,
                                    )
                                else ->
                                    stringResource(
                                        R.string.favorites_filtered_empty_by_filter_and_tag,
                                        filterLabel,
                                        selectedTag.name,
                                    )
                            }
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                EmptyState(
                                    icon = AppIcons.StarBorder,
                                    title = stringResource(R.string.favorites_filtered_empty_title),
                                    description = description,
                                    action = {
                                        AppPrimaryButton(
                                            text = stringResource(
                                                if (selectedTag != null) {
                                                    R.string.favorites_clear_filters
                                                } else {
                                                    R.string.favorites_view_all
                                                },
                                            ),
                                            onClick = {
                                                if (selectedTag != null) {
                                                    onClearFilters()
                                                } else {
                                                    onFilterSelect(FavoritesFilter.ALL)
                                                }
                                            },
                                            modifier = Modifier.focusRequester(initialFocusRequester),
                                        )
                                    },
                                )
                            }
                        } else {
                            FavoritesGroupList(
                                groups = state.groups,
                                onPlayItem = onPlayItem,
                                onRemoveFavorite = onRemoveFavorite,
                                onHideItem = onHideItem,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (initialFocusKey == "list") {
                                            Modifier.initialFocusGroup(initialFocusRequester)
                                        } else {
                                            Modifier
                                        },
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}
