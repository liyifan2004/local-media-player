/*
[INPUT]: 依赖 androidx.ui.components.AppNavigationBackHandler、Compose Material3（Scaffold、SnackbarHostState）、LocalLayoutDirection 与 PaddingValues 起止内边距扩展、foundation 布局（含 BoxWithConstraints、verticalScroll、WindowInsetsSides、only、windowInsetsPadding）、ui.focus.focusRequester、图标 AppIcons（StarBorder/VisibilityOff/PlayArrow/PlaylistPlay/Shuffle/FileDownload/DeleteOutline）、lifecycle-runtime-compose、android.content.Context、ui.platform.LocalContext、ui.res.stringResource/pluralStringResource 与 R.string/R.plurals 的 favorites_* 字符串资源、ui.semantics.heading、runtime（DisposableEffect、SideEffect、launch）、ui.platform.LocalDensity、ui.layout.onGloballyPositioned、ui.navigation.AppTopBarObstruction、kotlinx.coroutines.channels.Channel 与 flow（filterNotNull、distinctUntilChanged、map、collectLatest）；依赖同包 FavoritesViewModel、FavoritesUiState、FavoritesMessage、FavoritesFilterRow、FavoritesGroupList、FavoritesSelectionActionBar、favoritesFilterLabel、toggleFavoriteSelection、buildFavoritePlayOrder、buildSelectedFavoritePlayOrder、FavoritesPlaylistExporter（rememberFavoritesPlaylistExport、favoritePlaylistEntries）；依赖 ui.components（AppTopBar、AppSortMenu、AppPlayQueueMenu、AppPlayQueueMenuItem、AppUndoSnackbarHost、AppUndoSnackbarMessage、showAppUndoSnackbar、resolveText、AppPrimaryButton、AppAlertDialog、AlertDialogInitialFocus、AppTextButton、DelayedLoadingIndicator、EmptyState、initialFocusGroup、requestFocusBestEffort、moveFocusOrClear、requestFocusVerified）、ui.player.PlaybackQueueHandoff、ui.theme、domain（FavoritesFilter、MediaSortField、ScreenLayoutPolicy、SortDirection）
[OUTPUT]: 导出 FavoritesRoute（含 showBack 是否显示顶栏返回键、onBrowseLibrary 与 onHiddenClick 回调）可组合函数与 favoritesMessageText、FavoritesMessage.toAppUndoSnackbarMessage、favoritesSnackbarMessage（FavoritesScreen 支持加载/错误重试/空态（含全部收藏被隐藏时提示并跳转隐藏媒体页）/列表/多选选择操作栏）（Composable 与基于 Context 的纯函数重载；内部含 FavoritesScreen；清除全部弹窗标题 heading 语义并经 queueMenuTriggerRequester 归还顶栏菜单焦点；RemovedBatch 撤销回调 undoRemoveFavorites 并映射为可撤销 Snackbar）
[POS]: ui/favorites 的收藏聚合页与消息映射。顶栏返回由 showBack 控制，作为一级页签根页面时隐藏；favoritesMessageText 经 FavoritesMessage.toUiMessage() 委托共享 AppUiMessage.resolveText 解析文案；消息仍经 FavoritesMessage.toAppUndoSnackbarMessage/favoritesSnackbarMessage 映射为共享 AppUndoSnackbarMessage 并由 showAppUndoSnackbar 展示，撤销仍按消息目标媒体 id 回调 ViewModel 定向撤销方法；其余布局、选择、焦点与无障碍行为保持不变；文件尾经 FavoritesScreenPreview 无状态回调接缝组合真实 FavoritesScreen，附加载/错误/空/正常 4 个页面级 @Preview。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.FavoritesFilter
import com.liyifan.oneframe.domain.FavoritesStats
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppNavigationBackHandler
import com.liyifan.oneframe.ui.components.AppPlayQueueMenu
import com.liyifan.oneframe.ui.components.AppPlayQueueMenuItem
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSortMenu
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.AppUndoSnackbarHost
import com.liyifan.oneframe.ui.components.AppUndoSnackbarMessage
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.moveFocusOrClear
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.requestFocusBestEffort
import com.liyifan.oneframe.ui.components.requestFocusVerified
import com.liyifan.oneframe.ui.components.resolveText
import com.liyifan.oneframe.ui.components.showAppUndoSnackbar
import com.liyifan.oneframe.ui.navigation.AppTopBarObstruction
import com.liyifan.oneframe.ui.player.PlaybackQueueHandoff
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

@Composable
fun FavoritesRoute(
    viewModel: FavoritesViewModel,
    onBack: () -> Unit,
    showBack: Boolean = true,
    onPlayItem: (Long) -> Unit,
    onBrowseLibrary: () -> Unit,
    onHiddenClick: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val undoLabel = stringResource(R.string.favorites_undo)
    val snackbarQueue = remember { Channel<AppUndoSnackbarMessage>(Channel.BUFFERED) }
    DisposableEffect(snackbarQueue) {
        onDispose { snackbarQueue.close() }
    }
    LaunchedEffect(viewModel, snackbarQueue) {
        launch {
            viewModel.uiState
                .map { state -> (state as? FavoritesUiState.Ready)?.message }
                .distinctUntilChanged()
                .filterNotNull()
                .collect { currentMessage ->
                    val snackbarMessage = favoritesSnackbarMessage(
                        context = context,
                        message = currentMessage,
                        undoLabel = undoLabel,
                        onUndo = { message ->
                            when (message) {
                                is FavoritesMessage.Removed -> viewModel.undoRemoveFavorite(message.mediaId)
                                is FavoritesMessage.RemovedBatch -> viewModel.undoRemoveFavorites(message.mediaIds)
                                is FavoritesMessage.Hidden -> viewModel.undoHideFavorite(message.mediaId)
                                else -> Unit
                            }
                        },
                    )
                    viewModel.consumeMessage()
                    snackbarQueue.send(snackbarMessage)
                }
        }
        snackbarQueue.receiveAsFlow().collectLatest { message ->
            showAppUndoSnackbar(
                snackbarHostState = snackbarHostState,
                message = message,
            )
        }
    }
    var showClearAllDialog by rememberSaveable { mutableStateOf(false) }
    val queueMenuTriggerRequester = remember { FocusRequester() }
    val playlistExport = rememberFavoritesPlaylistExport(
        onMessage = { text ->
            snackbarQueue.trySend(AppUndoSnackbarMessage.Info(text = text))
        },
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

    val startSelectedPlayback: (List<Long>) -> Unit = { selectedIds ->
        val groups = (uiState as? FavoritesUiState.Ready)?.groups.orEmpty()
        val order = buildSelectedFavoritePlayOrder(groups = groups, selectedIds = selectedIds)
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
        showBack = showBack,
        onRetryLoad = viewModel::retryLoad,
        onPlayItem = { mediaId ->
            val visibleIds = flattenVisibleFavoriteIds(
                (uiState as? FavoritesUiState.Ready)?.groups.orEmpty(),
            )
            if (visibleIds.isNotEmpty() && mediaId in visibleIds) {
                PlaybackQueueHandoff.set(visibleIds, initialMediaId = mediaId)
            } else {
                PlaybackQueueHandoff.clear()
            }
            onPlayItem(mediaId)
        },
        onPlayAll = { startVisiblePlayback(false) },
        onShuffleAll = { startVisiblePlayback(true) },
        onExportPlaylist = exportVisibleFavorites,
        isExportingPlaylist = playlistExport.isExporting,
        onClearAll = { showClearAllDialog = true },
        onBrowseLibrary = onBrowseLibrary,
        onHiddenClick = onHiddenClick,
        onFilterSelect = viewModel::setFilter,
        onTagFilterChange = viewModel::setTagFilter,
        onClearFilters = viewModel::clearFilters,
        onSortFieldChange = viewModel::setSortField,
        onSortDirectionChange = viewModel::setSortDirection,
        onRemoveFavorite = viewModel::removeFavorite,
        onHideItem = viewModel::hideFavorite,
        onRemoveFavorites = viewModel::removeFavorites,
        onPlaySelected = startSelectedPlayback,
        queueMenuTriggerRequester = queueMenuTriggerRequester,
    )
    if (showClearAllDialog) {
        val totalCount = (uiState as? FavoritesUiState.Ready)?.totalFavoritesCount ?: 0
        AppAlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            initialFocus = AlertDialogInitialFocus.DISMISS,
            returnFocusRequester = queueMenuTriggerRequester,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.favorites_clear_all_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = {
                Text(
                    text = pluralStringResource(
                        R.plurals.favorites_clear_all_dialog_message,
                        totalCount,
                        totalCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                AppTextButton(
                    onClick = {
                        showClearAllDialog = false
                        viewModel.clearAllFavorites()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.favorites_clear_all_confirm),
                        color = appColors.error,
                    )
                }
            },
            dismissButton = {
                AppTextButton(onClick = { showClearAllDialog = false }) {
                    Text(
                        text = stringResource(R.string.favorites_cancel),
                        color = appColors.textSecondary,
                    )
                }
            },
        )
    }
}

@Composable
internal fun favoritesMessageText(message: FavoritesMessage): String = favoritesMessageText(LocalContext.current, message)

internal fun FavoritesMessage.toAppUndoSnackbarMessage(
    text: String,
    undoLabel: String,
    onUndo: (FavoritesMessage) -> Unit,
): AppUndoSnackbarMessage = when (this) {
    is FavoritesMessage.Removed,
    is FavoritesMessage.RemovedBatch,
    is FavoritesMessage.Hidden,
    -> AppUndoSnackbarMessage.Undoable(
        text = text,
        undoLabel = undoLabel,
        onUndo = { onUndo(this) },
    )

    else -> AppUndoSnackbarMessage.Info(text = text)
}

internal fun favoritesSnackbarMessage(
    context: Context,
    message: FavoritesMessage,
    undoLabel: String,
    onUndo: (FavoritesMessage) -> Unit,
): AppUndoSnackbarMessage = message.toAppUndoSnackbarMessage(
    text = favoritesMessageText(context, message),
    undoLabel = undoLabel,
    onUndo = onUndo,
)

internal fun favoritesMessageText(context: Context, message: FavoritesMessage): String = message.toUiMessage().resolveText(context)

@Composable
private fun FavoritesScreen(
    uiState: FavoritesUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    showBack: Boolean = true,
    onRetryLoad: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onExportPlaylist: () -> Unit,
    isExportingPlaylist: Boolean,
    onClearAll: () -> Unit,
    onBrowseLibrary: () -> Unit,
    onHiddenClick: () -> Unit,
    onFilterSelect: (FavoritesFilter) -> Unit,
    onTagFilterChange: (Long?) -> Unit,
    onClearFilters: () -> Unit,
    onSortFieldChange: (MediaSortField) -> Unit,
    onSortDirectionChange: (SortDirection) -> Unit,
    onRemoveFavorite: (MediaItemEntity) -> Unit,
    onHideItem: (MediaItemEntity) -> Unit,
    onRemoveFavorites: (List<MediaItemEntity>) -> Unit,
    onPlaySelected: (List<Long>) -> Unit,
    queueMenuTriggerRequester: FocusRequester,
) {
    val readyState = uiState as? FavoritesUiState.Ready
    val visibleFavoriteCount = readyState
        ?.groups
        ?.sumOf { group -> group.entries.size }
        ?: 0
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    val visibleIds = remember(readyState?.groups) {
        flattenVisibleFavoriteIds(readyState?.groups.orEmpty())
    }
    val activeSelectedIds = remember(selectedIds, visibleIds) {
        val visibleIdSet = visibleIds.toSet()
        selectedIds.filter { id -> id in visibleIdSet }
    }
    val selectedIdSet = remember(activeSelectedIds) { activeSelectedIds.toSet() }
    val allVisibleSelected = visibleIds.isNotEmpty() && visibleIds.all { id -> id in selectedIdSet }
    val exitSelection: () -> Unit = {
        selectionMode = false
        selectedIds = emptyList()
    }
    val toggleSelection: (Long) -> Unit = { id ->
        selectedIds = toggleFavoriteSelection(activeSelectedIds, id)
    }
    val enterSelection: (Long) -> Unit = { id ->
        selectionMode = true
        selectedIds = listOf(id)
    }
    val initialFocusKey: String? = when {
        uiState is FavoritesUiState.Error -> "error"
        readyState == null -> null
        readyState.allFavoritesCount == 0 -> "empty"
        readyState.groups.isEmpty() -> "filtered-empty"
        else -> "list"
    }
    var rootHasFocus by remember { mutableStateOf(false) }
    val initialFocusRequester = rememberFirstEntryFocusRequester(
        isReady = initialFocusKey != null,
        key = initialFocusKey,
        hasFocus = { rootHasFocus },
    )
    val currentRootHasFocus by rememberUpdatedState(rootHasFocus)
    val currentInitialFocusRequester by rememberUpdatedState(initialFocusRequester)
    val resumeFocusScope = rememberCoroutineScope()
    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    val currentTelevisionOrKeyboardInput by rememberUpdatedState(televisionOrKeyboardInput)
    val currentInitialFocusKey by rememberUpdatedState(initialFocusKey)
    val focusManager = LocalFocusManager.current
    val selectionBarFocusRequester = remember { FocusRequester() }
    var previousSelectionMode by rememberSaveable { mutableStateOf(false) }
    var selectionExitFocusRequested by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(selectionMode, initialFocusKey) {
        val changed = selectionMode != previousSelectionMode
        previousSelectionMode = selectionMode
        if (!changed || !currentTelevisionOrKeyboardInput) return@LaunchedEffect
        if (selectionMode) {
            selectionExitFocusRequested = false
            withFrameNanos { }
            val focused = selectionBarFocusRequester.requestFocusBestEffort()
            if (!focused) {
                focusManager.moveFocusOrClear()
            }
            return@LaunchedEffect
        }
        if (selectionExitFocusRequested) return@LaunchedEffect
        withFrameNanos { }
        val focused = if (initialFocusKey == "list") {
            initialFocusRequester.requestFocusVerified(
                focusManager = focusManager,
                hasFocus = { rootHasFocus },
                tag = "FavoritesScreen",
            )
        } else {
            focusManager.moveFocusOrClear()
        }
        if (focused) {
            selectionExitFocusRequested = true
        }
    }
    val density = LocalDensity.current
    var selectionActionBarHeightDp by remember { mutableStateOf(0f) }
    val topBarExtraHeightDp = if (selectionMode) selectionActionBarHeightDp else 0f
    SideEffect { AppTopBarObstruction.extraHeightDp = topBarExtraHeightDp }
    DisposableEffect(Unit) {
        onDispose { AppTopBarObstruction.extraHeightDp = 0f }
    }
    AppNavigationBackHandler(enabled = selectionMode) {
        exitSelection()
    }
    LifecycleResumeEffect(Unit) {
        if (currentTelevisionOrKeyboardInput && currentInitialFocusKey != null && !currentRootHasFocus) {
            resumeFocusScope.launch {
                withFrameNanos { }
                if (!currentRootHasFocus) {
                    currentInitialFocusRequester.requestFocusVerified(
                        focusManager = focusManager,
                        hasFocus = { rootHasFocus },
                        tag = "FavoritesScreen",
                    )
                }
            }
        }
        onPauseOrDispose { }
    }
    val screenTitle = stringResource(R.string.favorites_title)
    Scaffold(
        modifier = Modifier
            .semantics { paneTitle = screenTitle }
            .onFocusChanged { rootHasFocus = it.hasFocus },
        containerColor = appColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { AppUndoSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (selectionMode) {
                Column(
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                    ),
                ) {
                    val selectedTitle = pluralStringResource(
                        R.plurals.favorites_selected_count_title,
                        activeSelectedIds.size,
                        activeSelectedIds.size,
                    )
                    AppTopBar(
                        title = selectedTitle,
                        onBack = exitSelection,
                        backContentDescription = stringResource(R.string.favorites_exit_selection),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coordinates ->
                                val heightDp = with(density) {
                                    coordinates.size.height.toDp().value
                                }
                                if (selectionActionBarHeightDp != heightDp) {
                                    selectionActionBarHeightDp = heightDp
                                }
                            },
                    ) {
                        FavoritesSelectionActionBar(
                            selectedCount = activeSelectedIds.size,
                            allSelected = allVisibleSelected,
                            onToggleSelectAll = {
                                if (allVisibleSelected) {
                                    selectedIds = emptyList()
                                } else {
                                    selectedIds = visibleIds
                                }
                            },
                            onRemoveSelected = {
                                val selectedItems = readyState
                                    ?.groups
                                    ?.flatMap { group -> group.entries }
                                    .orEmpty()
                                    .map { entry -> entry.item }
                                    .filter { item -> item.id in selectedIdSet }
                                if (selectedItems.isNotEmpty()) {
                                    onRemoveFavorites(selectedItems)
                                    exitSelection()
                                }
                            },
                            onPlaySelected = {
                                if (activeSelectedIds.isNotEmpty()) {
                                    onPlaySelected(activeSelectedIds)
                                    exitSelection()
                                }
                            },
                            selectAllFocusRequester = selectionBarFocusRequester,
                        )
                    }
                }
            } else {
                AppTopBar(
                    title = screenTitle,
                    onBack = if (showBack) onBack else null,
                    actions = {
                        val hasVisibleFavorites = visibleFavoriteCount > 0
                        val exportStateDescription = if (isExportingPlaylist) {
                            stringResource(R.string.favorites_export_playlist_state_exporting)
                        } else {
                            pluralStringResource(
                                R.plurals.favorites_export_playlist_state_description,
                                visibleFavoriteCount,
                                visibleFavoriteCount,
                            )
                        }
                        AppPlayQueueMenu(
                            triggerIcon = AppIcons.PlayArrow,
                            triggerContentDescription = stringResource(
                                R.string.favorites_play_queue_content_description,
                            ),
                            triggerStateDescription = pluralStringResource(
                                R.plurals.favorites_play_queue_state_description,
                                visibleFavoriteCount,
                                visibleFavoriteCount,
                            ),
                            groups = listOfNotNull(
                                if (hasVisibleFavorites) {
                                    listOf(
                                        AppPlayQueueMenuItem(
                                            label = stringResource(R.string.favorites_play_all),
                                            icon = AppIcons.PlaylistPlay,
                                            stateDescription = pluralStringResource(
                                                R.plurals.favorites_play_all_state_description,
                                                visibleFavoriteCount,
                                                visibleFavoriteCount,
                                            ),
                                            onClick = onPlayAll,
                                        ),
                                        AppPlayQueueMenuItem(
                                            label = stringResource(R.string.favorites_shuffle_all),
                                            icon = AppIcons.Shuffle,
                                            stateDescription = pluralStringResource(
                                                R.plurals.favorites_shuffle_all_state_description,
                                                visibleFavoriteCount,
                                                visibleFavoriteCount,
                                            ),
                                            onClick = onShuffleAll,
                                        ),
                                        AppPlayQueueMenuItem(
                                            label = stringResource(R.string.favorites_export_playlist),
                                            icon = AppIcons.FileDownload,
                                            stateDescription = exportStateDescription,
                                            enabled = !isExportingPlaylist,
                                            onClick = onExportPlaylist,
                                        ),
                                    )
                                } else {
                                    null
                                },
                                listOf(
                                    AppPlayQueueMenuItem(
                                        label = stringResource(R.string.favorites_clear_all_action),
                                        icon = AppIcons.DeleteOutline,
                                        destructive = true,
                                        onClick = onClearAll,
                                    ),
                                ),
                            ),
                            visible = (readyState?.totalFavoritesCount ?: 0) > 0,
                            triggerFocusRequester = queueMenuTriggerRequester,
                        )
                    },
                )
            }
        },
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val safeStart = padding.calculateStartPadding(layoutDirection)
        val safeEnd = padding.calculateEndPadding(layoutDirection)
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val maxContentWidth = ScreenLayoutPolicy.contentMaxWidthDp(maxWidth.value)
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
                when (val state = uiState) {
                    FavoritesUiState.Loading -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.Center,
                    ) {
                        DelayedLoadingIndicator()
                    }

                    FavoritesUiState.Error -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .consumeWindowInsets(padding)
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = safeStart + AppSpacing.screenHorizontal,
                                end = safeEnd + AppSpacing.screenHorizontal,
                                top = padding.calculateTopPadding(),
                                bottom = padding.calculateBottomPadding() + AppSpacing.screenBottom,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyState(
                            icon = AppIcons.ErrorOutline,
                            title = stringResource(R.string.favorites_load_failed_title),
                            description = stringResource(R.string.favorites_load_failed_description),
                            action = {
                                AppPrimaryButton(
                                    text = stringResource(R.string.favorites_retry),
                                    onClick = onRetryLoad,
                                    modifier = Modifier.focusRequester(initialFocusRequester),
                                )
                            },
                        )
                    }

                    is FavoritesUiState.Ready -> if (state.allFavoritesCount == 0) {
                        val hiddenFavoritesCount = state.hiddenFavoritesCount
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .consumeWindowInsets(padding)
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = safeStart,
                                    end = safeEnd,
                                    top = padding.calculateTopPadding(),
                                    bottom = padding.calculateBottomPadding() + AppSpacing.screenBottom,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (hiddenFavoritesCount > 0) {
                                EmptyState(
                                    icon = AppIcons.VisibilityOff,
                                    title = stringResource(R.string.favorites_hidden_empty_title),
                                    description = pluralStringResource(
                                        R.plurals.favorites_hidden_empty_description,
                                        hiddenFavoritesCount,
                                        hiddenFavoritesCount,
                                    ),
                                    action = {
                                        AppPrimaryButton(
                                            text = stringResource(R.string.favorites_hidden_empty_open_hidden),
                                            onClick = onHiddenClick,
                                            modifier = Modifier.focusRequester(initialFocusRequester),
                                        )
                                    },
                                )
                            } else {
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
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = safeStart,
                                    end = safeEnd,
                                    top = padding.calculateTopPadding(),
                                ),
                        ) {
                            if (!selectionMode) {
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
                                    AppSortMenu(
                                        sortField = state.sortField,
                                        sortDirection = state.sortDirection,
                                        onSortFieldChange = onSortFieldChange,
                                        onSortDirectionChange = onSortDirectionChange,
                                    )
                                }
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
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(bottom = padding.calculateBottomPadding() + AppSpacing.screenBottom),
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
                                        selectionMode = selectionMode,
                                        selectedIds = selectedIdSet,
                                        onToggleSelection = { entry -> toggleSelection(entry.item.id) },
                                        onEnterSelection = { entry -> enterSelection(entry.item.id) },
                                        bottomInset = padding.calculateBottomPadding(),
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
    }
}

/** 仅在页面首次就绪时请求一次初始焦点；返回页面时保留焦点记忆。 */
@Composable
private fun rememberFirstEntryFocusRequester(
    isReady: Boolean,
    key: Any? = Unit,
    hasFocus: () -> Boolean,
): FocusRequester {
    val enabled = rememberTelevisionOrKeyboardInput()
    val currentEnabled by rememberUpdatedState(enabled)
    val focusManager = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    var lastRequestedKey by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(isReady, key) {
        if (!isReady) {
            lastRequestedKey = null
            return@LaunchedEffect
        }
        val targetKey = key?.toString() ?: return@LaunchedEffect
        if (!currentEnabled || targetKey == lastRequestedKey) return@LaunchedEffect
        val focused = requester.requestFocusVerified(
            focusManager = focusManager,
            hasFocus = hasFocus,
            tag = "FavoritesScreen",
        )
        if (focused) lastRequestedKey = targetKey
    }
    return requester
}

@Composable
private fun FavoritesScreenPreview(
    uiState: FavoritesUiState,
    fontScale: Float = 1f,
) {
    OneFrameTheme(themeId = AppThemeId.ZINC_LIGHT, fontScale = fontScale) {
        FavoritesScreen(
            uiState = uiState,
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onRetryLoad = {},
            onPlayItem = {},
            onPlayAll = {},
            onShuffleAll = {},
            onExportPlaylist = {},
            isExportingPlaylist = false,
            onClearAll = {},
            onBrowseLibrary = {},
            onHiddenClick = {},
            onFilterSelect = {},
            onTagFilterChange = {},
            onClearFilters = {},
            onSortFieldChange = {},
            onSortDirectionChange = {},
            onRemoveFavorite = {},
            onHideItem = {},
            onRemoveFavorites = {},
            onPlaySelected = {},
            queueMenuTriggerRequester = remember { FocusRequester() },
        )
    }
}

private fun previewFavoriteItem(
    id: Long,
    title: String,
    mediaType: MediaType,
): MediaItemEntity = MediaItemEntity(
    id = id,
    folderId = 1L,
    uri = "content://media/external/file/$id",
    title = title,
    fileName = if (mediaType == MediaType.VIDEO) "$title.mp4" else "$title.mp3",
    mediaType = mediaType,
    durationMs = 2_700_000L,
    sizeBytes = 64_000_000L,
    relativePath = "第 1 季",
    parentPath = "第 1 季",
    addedAt = 1_700_000_000_000L,
    positionMs = 754_000L,
    lastPlayedAt = 1_700_000_500_000L,
    isFavorite = true,
)

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun FavoritesScreenLoadingPreview() {
    FavoritesScreenPreview(FavoritesUiState.Loading)
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun FavoritesScreenErrorPreview() {
    FavoritesScreenPreview(FavoritesUiState.Error)
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun FavoritesScreenEmptyPreview() {
    FavoritesScreenPreview(
        FavoritesUiState.Ready(
            groups = emptyList(),
            allFavoritesCount = 0,
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun FavoritesScreenReadyPreview() {
    FavoritesScreenPreview(
        FavoritesUiState.Ready(
            groups = listOf(
                FavoriteGroup(
                    key = "folder-1",
                    locationLabel = "电影收藏",
                    entries = listOf(
                        FavoriteEntry(
                            item = previewFavoriteItem(1L, "深潜第一集", MediaType.VIDEO),
                            locationLabel = "电影收藏 / 第 1 季",
                        ),
                        FavoriteEntry(
                            item = previewFavoriteItem(2L, "海岸线原声", MediaType.AUDIO),
                            locationLabel = "音乐现场",
                        ),
                    ),
                ),
            ),
            stats = FavoritesStats(totalCount = 2, videoCount = 1, audioCount = 1),
            allFavoritesCount = 2,
        ),
    )
}
