/*
[INPUT]: 依赖 androidx.activity.compose.PredictiveBackHandler、Compose Material3（Scaffold、SnackbarHostState）、LocalLayoutDirection 与 PaddingValues 起止内边距扩展、foundation 布局（含 BoxWithConstraints、verticalScroll、WindowInsetsSides、only、windowInsetsPadding）、ui.focus.focusRequester、图标 AppIcons（StarBorder/VisibilityOff/PlayArrow/PlaylistPlay/Shuffle/FileDownload/DeleteOutline）、lifecycle-runtime-compose、android.content.Context、ui.platform.LocalContext、ui.res.stringResource/pluralStringResource 与 R.string/R.plurals 的 favorites_* 字符串资源、ui.semantics.heading、runtime（DisposableEffect、SideEffect、launch）、ui.platform.LocalDensity、ui.layout.onGloballyPositioned、ui.navigation.AppTopBarObstruction、kotlinx.coroutines.channels.Channel 与 flow（filterNotNull、distinctUntilChanged、map、collectLatest）；依赖同包 FavoritesViewModel、FavoritesUiState、FavoritesMessage、FavoritesFilterRow、FavoritesGroupList、FavoritesSelectionActionBar、favoritesFilterLabel、toggleFavoriteSelection、buildFavoritePlayOrder、buildSelectedFavoritePlayOrder、FavoritesPlaylistExporter（rememberFavoritesPlaylistExport、favoritePlaylistEntries）；依赖 ui.components（AppTopBar、AppSortMenu、AppPlayQueueMenu、AppPlayQueueMenuItem、AppUndoSnackbarHost、AppUndoSnackbarMessage、showAppUndoSnackbar、AppPrimaryButton、AppAlertDialog、AlertDialogInitialFocus、AppTextButton、DelayedLoadingIndicator、EmptyState、initialFocusGroup、requestFocusBestEffort、moveFocusOrClear、requestFocusVerified）、ui.player.PlaybackQueueHandoff、ui.theme、domain（FavoritesFilter、MediaSortField、ScreenLayoutPolicy、SortDirection）
[OUTPUT]: 导出 FavoritesRoute（含 onBrowseLibrary 与 onHiddenClick 回调）可组合函数与 favoritesMessageText、FavoritesMessage.toAppUndoSnackbarMessage、favoritesSnackbarMessage（FavoritesScreen 支持加载/错误重试/空态（含全部收藏被隐藏时提示并跳转隐藏媒体页）/列表/多选选择操作栏）（Composable 与基于 Context 的纯函数重载；内部含 FavoritesScreen；清除全部弹窗标题 heading 语义并经 queueMenuTriggerRequester 归还顶栏菜单焦点；RemovedBatch 撤销回调 undoRemoveFavorites 并映射为可撤销 Snackbar）
[POS]: ui/favorites 的收藏聚合页入口与骨架。错误态/空库/收藏全部隐藏空态容器可垂直滚动并把 Scaffold safeDrawing 内边距（顶部、起止横向与底部/IME）放进滚动内容内边距，筛选无结果空态容器在列表区叠加底部安全区，加载态居中保留 Scaffold 内边距（不叠加 imePadding），标题说明由 EmptyState 统一播报。空库判定使用未筛选的 Ready.allFavoritesCount，全部隐藏（allFavoritesCount 为 0 且 hiddenFavoritesCount 大于 0）时说明隐藏数量并展示前往隐藏媒体页入口，清除全部入口与确认数量使用包含隐藏收藏的 Ready.totalFavoritesCount，筛选无结果保留筛选栏与顶栏菜单并显示筛选空态；清除全部确认弹窗状态经 rememberSaveable 保留，弹窗确认文本按钮移除显式 labelLarge 覆盖交由 AppTextButton 统一文字样式；FavoritesRoute 以单一有界 Channel 汇集映射后的 AppUndoSnackbarMessage（操作消息经 favoritesSnackbarMessage 统一映射，导出结果消息包装为 Info；离开组合时关闭 Channel），消费端经 collectLatest 调用共享 showAppUndoSnackbar 展示使新消息取消旧展示，取消收藏与隐藏消息带「撤销」长时动作并回调 undoLastAction；「播放全部」「随机播放」经 buildFavoritePlayOrder 写入 PlaybackQueueHandoff 并导航首项，「导出 M3U 播放列表」交给 rememberFavoritesPlaylistExport，单项点击把当前可见收藏列表写入 PlaybackQueueHandoff 作为队列；顶栏复用共享 AppPlayQueueMenu（PlayArrow 图标、外部 queueMenuTriggerRequester 供清除全部弹窗归还焦点、可见收藏为空时隐藏播放/随机/导出并按 totalFavoritesCount 决定是否渲染、清除全部收藏按破坏性项独立分组），「清除全部收藏」经确认 AppAlertDialog 调用批量取消收藏；收藏多选模式以 rememberSaveable 保留 selectionMode 与 selectedIds，长按或行菜单进入多选、顶栏返回与 PredictiveBackHandler 退出、选择态隐藏筛选排序行并把顶栏切换为已选数量标题与 FavoritesSelectionActionBar（全选/取消全选、取消收藏所选调用 removeFavorites 后退出并经 Snackbar 撤销、播放所选按当前可见顺序经 buildSelectedFavoritePlayOrder 写入 PlaybackQueueHandoff 并导航首项），TV/键盘进入多选时聚焦操作栏全选按钮，退出多选时等待一帧后用共享 requestFocusVerified 把焦点归还列表首项（列表不存在时 moveFocusOrClear 兜底），成功才记录避免重复请求；多选操作栏经 onGloballyPositioned 测量高度写入 AppTopBarObstruction.extraHeightDp 供更新横幅避让，离开多选或离开页面重置 0；FavoritesScreen 宽屏按 ScreenLayoutPolicy 限宽居中，内容列保留顶部与横向安全区、底部经 FavoritesGroupList bottomInset 进入 contentPadding 使列表可滚到系统栏后，全部可见文案取自 strings_favorites 中英资源，组装统一顶栏、筛选芯片行与标签下拉 + 共享 AppSortMenu、共享 AppUndoSnackbarHost、加载态、错误重试态、无收藏空态、收藏已隐藏空态、筛选无结果空态与按位置分组的收藏列表；一次性消息先复制并消费再入队展示防止旋转重播；空态/筛选空态/错误态由 EmptyState 统一播报 polite liveRegion 并采用默认中性图标样式，容器可滚动避免大字体/横屏裁切；TV/键盘输入下按状态 key 变化（含 error↔content、filtered-empty↔list）重新聚焦主操作或首条收藏，输入模式经 rememberUpdatedState 读取且不在首焦与 Resume 补焦 effect 键中（触屏首按硬件键盘不重跑首焦或抢焦点），未就绪时重置 lastRequestedKey 使重试回到同一状态仍补焦，经 onFocusChanged 实际焦点状态判定成功后才记录 lastRequestedKey 并在失败时 moveFocus 兜底，触屏手机不主动请求。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.favorites

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.consumeWindowInsets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Context
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FavoritesFilter
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.ui.navigation.AppTopBarObstruction
import com.liyifan.oneframe.ui.player.PlaybackQueueHandoff
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppPlayQueueMenu
import com.liyifan.oneframe.ui.components.AppPlayQueueMenuItem
import com.liyifan.oneframe.ui.components.AppSortMenu
import com.liyifan.oneframe.ui.components.AppUndoSnackbarHost
import com.liyifan.oneframe.ui.components.AppUndoSnackbarMessage
import com.liyifan.oneframe.ui.components.showAppUndoSnackbar
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.moveFocusOrClear
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.requestFocusBestEffort
import com.liyifan.oneframe.ui.components.requestFocusVerified
import com.liyifan.oneframe.ui.theme.AppSpacing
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
internal fun favoritesMessageText(message: FavoritesMessage): String =
    favoritesMessageText(LocalContext.current, message)

internal fun FavoritesMessage.toAppUndoSnackbarMessage(
    text: String,
    undoLabel: String,
    onUndo: (FavoritesMessage) -> Unit,
): AppUndoSnackbarMessage = when (this) {
    is FavoritesMessage.Removed,
    is FavoritesMessage.RemovedBatch,
    is FavoritesMessage.Hidden -> AppUndoSnackbarMessage.Undoable(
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

internal fun favoritesMessageText(context: Context, message: FavoritesMessage): String = when (message) {
    is FavoritesMessage.Removed -> context.getString(R.string.favorites_message_removed)
    is FavoritesMessage.Restored -> context.getString(
        R.string.favorites_message_restored_format,
        message.title,
    )
    is FavoritesMessage.RemovedBatch -> context.resources.getQuantityString(
        R.plurals.favorites_message_removed_selected_format,
        message.mediaIds.size,
        message.mediaIds.size,
    )
    is FavoritesMessage.RestoredBatch -> context.resources.getQuantityString(
        R.plurals.favorites_message_restored_selected_format,
        message.count,
        message.count,
    )
    FavoritesMessage.RemoveFailed -> context.getString(R.string.favorites_message_remove_failed)
    is FavoritesMessage.Hidden -> context.getString(
        R.string.favorites_message_hidden_format,
        message.title,
    )
    is FavoritesMessage.Unhidden -> context.getString(
        R.string.favorites_message_unhidden_format,
        message.title,
    )
    FavoritesMessage.HideFailed -> context.getString(R.string.favorites_message_hide_failed)
    FavoritesMessage.UndoFailed -> context.getString(R.string.favorites_message_undo_failed)
    is FavoritesMessage.ClearedAll -> context.resources.getQuantityString(
        R.plurals.favorites_message_cleared_all_format,
        message.count,
        message.count,
    )
    FavoritesMessage.ClearAllFailed -> context.getString(R.string.favorites_message_clear_all_failed)
}

@Composable
private fun FavoritesScreen(
    uiState: FavoritesUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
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
    PredictiveBackHandler(enabled = selectionMode) { backFlow ->
        backFlow.collect { }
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
                    onBack = onBack,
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

