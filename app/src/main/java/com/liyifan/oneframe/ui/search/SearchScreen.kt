/*
[INPUT]: 依赖 Compose Material3（SnackbarHost、SnackbarDuration/SnackbarResult）、ui.focus（FocusDirection、FocusManager、FocusRequester、focusRestorer、focusRequester、onFocusChanged）、ui.input.key（Key/KeyEventType/onPreviewKeyEvent 消费硬件 Enter）、foundation（clickable、interaction.MutableInteractionSource、含 layout BoxWithConstraints/WindowInsets/safeDrawing/consumeWindowInsets、PaddingValues 起止内边距扩展与 verticalScroll/rememberScrollState）、LocalLayoutDirection、图标（含 Close/Search/Refresh/SearchOff/ErrorOutline）、lifecycle-runtime-compose；ui.components 的 AppOutlinedTextField 统一输入框与 AppUiMessage/AppUiUndoAction/appUiResource/asComposableText 统一消息模型；ui.player.PlaybackQueueHandoff 写入可见结果队列；依赖 ui.res.stringResource 与 R.string 搜索页资源；依赖同包 SearchViewModel、SearchUiState、SearchPhase、SearchMessage（含 toUiMessage 薄映射）、SearchError、SearchResultItem、SearchResultList、FilterChips、mediaSearchFilterLabel；依赖 ui.components（AppTopBar、AppSortMenu、AppPrimaryButton、AppSecondaryButton、AppAlertDialog、AlertDialogInitialFocus、AppTextButton、DelayedLoadingIndicator、EmptyState、rememberTelevisionOrKeyboardInput、initialFocusGroup）、ui.theme（含 rememberAppFocusIndicationForShape）、data.MediaItemEntity、domain（MediaSearchFilter、MediaSearchPolicy、MediaSortField、ScreenLayoutPolicy、SortDirection）；焦点控件复用 ui.components 的 AppFocusIconButton、AppTextButton
[OUTPUT]: 导出 SearchRoute 可组合函数（接收 onImportClick 与 onOpenHidden 并在返回时调用 SearchViewModel.clearSessionOnLeave 清会话；内部含 SearchScreen、SearchInput、RecentSearches（LazyColumn 挂 focusRestorer、标题复用 SectionHeader、主区域（右侧留 8dp 内边距）与删除按钮为兄弟节点且间隔 8dp、主点击行经独立 MutableInteractionSource 与 rememberAppFocusIndicationForShape(shapes.small) 接入共享焦点环）、清空历史确认 AppAlertDialog（rememberSaveable 保留可见性、默认聚焦取消并归还清空按钮焦点）、EmptySearchResults、StateMessage 与 searchErrorMessage）
[POS]: ui/search 的搜索页。SearchRoute 在返回时清除会话使再次进入搜索页从空查询空闲态自动聚焦输入框，在打开结果前记录当前查询，并传递删除搜索历史的撤销回调；Snackbar 展示协程 Job 经非快照私有 holder 保存避免写快照触发整屏重组；PredictiveBackHandler 消费完整返回进度后统一走返回入口先记录当前查询；点击结果时把当前可见筛选结果经 PlaybackQueueHandoff 作为播放队列；Scaffold 以 WindowInsets.safeDrawing 消费系统栏与 IME 内边距并设置页面 paneTitle，内边距保留顶部与横向、底部经 RecentSearches/SearchResultList bottomInset 进入 contentPadding，宽屏内容限宽居中；顶栏 Column 消费横向 safeDrawing 安全区避免输入框被横屏刘海/侧边导航遮挡且不与 AppTopBar 重复留白；AppTopBar（标题「搜索」、返回与查询非空时的共享排序菜单 AppSortMenu）下方为搜索输入框（AppOutlinedTextField 持久可见 label「搜索媒体」、清除按钮、IME 搜索动作与消费硬件 Enter 按键避免退出搜索），自动聚焦仅以首次组合（LaunchedEffect(Unit)）执行一次并在进入 effect 时立即消费 autoFocusHandled（无论输入模式，输入模式经 rememberUpdatedState 读取最新值），仅在查询为空且空闲且触屏输入时聚焦并弹键盘；输入模式由键盘切回触摸不重跑自动聚焦、不抢焦点不弹键盘，TV/键盘首焦仍由 rememberFirstEntryFocusRequester 承担，从播放器返回或已有恢复会话时不抢占焦点与键盘；所有聚焦请求经统一 requestFocusVerified（实际焦点状态判定、失败重试一次、moveFocus(Next) 兜底）与 lastRequestedKey 记忆，首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式避免硬件键盘首键重跑，LifecycleResume（以稳定 key 注册并经 rememberUpdatedState 读取输入模式）页面无焦点时补焦输入框，进入/返回/清空查询（输入框清除按钮与无结果空态共用 clearQueryAndFocusInput）保持一致；一次性消息先复制并消费再展示 Snackbar，新消息先关闭当前 Snackbar 并取消上一条展示协程防止排队与旧撤销错配；200ms 防抖期间即进入加载态，不展示旧结果；空查询且历史非空时显示「最近搜索」列表（点击立即搜索、单条删除后带「撤销」恢复、底部清空确认，Lazy key 使用 Locale.ROOT 小写）；结果上方 FilterChips 换行筛选行（标签筛选固定行首），结果数量使用等宽数字、筛选空态说明使用复数资源并以 polite liveRegion 播报，最近搜索行带 Role.Button、48dp 触控高度、主行右侧 8dp 内边距与共享焦点环，主行与 48dp 删除按钮间隔 8dp 避免误触，结果列表交由 SearchResultList 高亮；隐藏结果与删除搜索历史经带「撤销」长时 Snackbar 分派对应目标媒体 id 或查询恢复动作；空查询、空媒体库引导（hiddenCount 大于 0 时以 VisibilityOff 展示隐藏说明与前往隐藏媒体页主按钮经 onOpenHidden 跳转，否则主按钮「导入文件夹」经 onImportClick 直达导入路由）、加载、无结果、筛选无结果（双按钮空态动作容器与按钮全宽等宽，单按钮空态保持紧凑居中）与错误（ErrorOutline + EmptyState 默认中性图标样式与统一友好提示，不直接拼接异常原文）均给出明确状态与救援动作，状态消息与空结果容器接收 bottomInset 并垂直滚动避免键盘遮挡按钮，标题说明由 EmptyState 统一播报 polite liveRegion；收藏成功/失败、隐藏恢复等一次性消息经资源化 Snackbar 展示；输入框清除与搜索历史删除图标按钮提供 tooltip 悬停/焦点提示；全部文案取自字符串资源（values 默认中文、values-en 英文）。文件尾经 SearchScreenPreview 无状态回调接缝组合真实 SearchScreen，附最近搜索/加载/结果/1.4 倍大字号错误 4 个页面级 @Preview。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.search
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.MediaSearchFilter
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppOutlinedTextField
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppSortMenu
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.AppUiMessage
import com.liyifan.oneframe.ui.components.AppUiUndoAction
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.appUiResource
import com.liyifan.oneframe.ui.components.asComposableText
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.player.PlaybackQueueHandoff
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tabular
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.util.Locale

/** 搜索消息到统一一次性消息模型的薄映射：保留收藏/隐藏/撤销与历史删除语义。 */
internal fun SearchMessage.toUiMessage(): AppUiMessage = when (this) {
    SearchMessage.FavoriteUpdateFailed ->
        appUiResource(R.string.search_favorite_update_failed)
    is SearchMessage.FavoriteUpdated -> if (isFavorite) {
        appUiResource(R.string.search_favorite_added_format, args = listOf(title))
    } else {
        appUiResource(R.string.search_favorite_removed_format, args = listOf(title))
    }
    is SearchMessage.Hidden -> appUiResource(
        R.string.search_message_hidden_format,
        args = listOf(title),
        undoAction = AppUiUndoAction.of(kind = "HIDE", id = mediaId),
    )
    is SearchMessage.Restored ->
        appUiResource(R.string.search_message_restored_format, args = listOf(title))
    SearchMessage.HideFailed ->
        appUiResource(R.string.search_message_hide_failed)
    SearchMessage.UndoFailed ->
        appUiResource(R.string.search_message_undo_failed)
    is SearchMessage.HistoryRemoved -> appUiResource(
        R.string.search_message_history_removed_format,
        args = listOf(query),
        undoAction = AppUiUndoAction.of(kind = "REMOVE_HISTORY", text = query),
    )
}

@Composable
fun SearchRoute(
    viewModel: SearchViewModel,
    onBack: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onImportClick: () -> Unit,
    onOpenHidden: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SearchScreen(
        uiState = uiState,
        onBack = {
            viewModel.clearSessionOnLeave()
            onBack()
        },
        onImportClick = onImportClick,
        onOpenHidden = onOpenHidden,
        onQueryChange = viewModel::onQueryChange,
        onSearchAction = viewModel::submitQuery,
        onClearQuery = viewModel::clearQuery,
        onFilterSelect = viewModel::onFilterSelect,
        onToggleFavoritesOnly = viewModel::toggleFavoritesOnly,
        onTagFilterChange = viewModel::setTagFilter,
        onSortFieldChange = viewModel::setSortField,
        onSortDirectionChange = viewModel::setSortDirection,
        onClearFilters = viewModel::clearFilters,
        onRetry = viewModel::retry,
        onPlayItem = { mediaId ->
            viewModel.recordCurrentQueryToHistory()
            val visibleIds = visibleSearchPlaybackIds(uiState.phase, mediaId)
            if (visibleIds != null) {
                PlaybackQueueHandoff.set(visibleIds, initialMediaId = mediaId)
            } else {
                PlaybackQueueHandoff.clear()
            }
            onPlayItem(mediaId)
        },
        onHistorySelect = viewModel::onHistorySelect,
        onRemoveHistoryItem = viewModel::removeHistoryItem,
        onClearHistory = viewModel::clearHistory,
        onToggleFavorite = viewModel::toggleFavorite,
        onHideItem = viewModel::hideResult,
        onUndoHide = { mediaId -> viewModel.undoHide(mediaId) },
        onUndoRemoveHistory = { query -> viewModel.undoRemoveHistory(query) },
        onMessageShown = viewModel::consumeMessage,
    )
}

@Composable
private fun SearchScreen(
    uiState: SearchUiState,
    onBack: () -> Unit,
    onImportClick: () -> Unit,
    onOpenHidden: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSearchAction: () -> Unit,
    onClearQuery: () -> Unit,
    onFilterSelect: (MediaSearchFilter) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onTagFilterChange: (Long?) -> Unit,
    onSortFieldChange: (MediaSortField) -> Unit,
    onSortDirectionChange: (SortDirection) -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onHistorySelect: (String) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onHideItem: (MediaItemEntity) -> Unit,
    onUndoHide: (Long) -> Unit,
    onUndoRemoveHistory: (String) -> Unit,
    onMessageShown: () -> Unit,
) {
    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    var rootHasFocus by remember { mutableStateOf(false) }
    var inputHasFocus by remember { mutableStateOf(false) }
    var listHasFocus by remember { mutableStateOf(false) }
    val listFocusRequester = remember { FocusRequester() }
    var pendingListFocus by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusScope = rememberCoroutineScope()
    val resumeScope = rememberCoroutineScope()
    val focusRequester = rememberFirstEntryFocusRequester(
        isReady = true,
        key = "search-input",
        hasFocus = { inputHasFocus },
    )
    val currentPageHasFocus by rememberUpdatedState(rootHasFocus)
    val currentFocusRequester by rememberUpdatedState(focusRequester)
    val currentTelevisionOrKeyboardInput by rememberUpdatedState(televisionOrKeyboardInput)
    val requestInputFocus: (Boolean) -> Unit = { showKeyboard ->
        focusScope.launch {
            val focused = focusRequester.requestFocusVerified(focusManager) { inputHasFocus }
            if (focused && showKeyboard) keyboardController?.show()
        }
    }
    val clearQueryAndFocusInput: () -> Unit = {
        onClearQuery()
        requestInputFocus(!televisionOrKeyboardInput)
    }
    val retryWithListFocus: () -> Unit = {
        pendingListFocus = true
        onRetry()
    }
    val clearFiltersWithListFocus: () -> Unit = {
        pendingListFocus = true
        onClearFilters()
    }
    LaunchedEffect(uiState.phase, televisionOrKeyboardInput, pendingListFocus) {
        if (!pendingListFocus || !televisionOrKeyboardInput) return@LaunchedEffect
        val phase = uiState.phase
        if (phase !is SearchPhase.Results || phase.items.isEmpty()) return@LaunchedEffect
        pendingListFocus = false
        listFocusRequester.requestFocusVerified(focusManager) { listHasFocus }
    }
    LifecycleResumeEffect(Unit) {
        if (currentTelevisionOrKeyboardInput && !currentPageHasFocus) {
            resumeScope.launch {
                withFrameNanos { }
                if (!currentPageHasFocus) {
                    currentFocusRequester.requestFocusVerified(focusManager) { inputHasFocus }
                }
            }
        }
        onPauseOrDispose { }
    }
    PredictiveBackHandler { progress ->
        progress.collect { }
        onBack()
    }
    val snackbarHostState = remember { SnackbarHostState() }
    var showClearHistoryDialog by rememberSaveable { mutableStateOf(false) }
    val clearHistoryTriggerRequester = remember { FocusRequester() }
    var autoFocusHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (autoFocusHandled) return@LaunchedEffect
        autoFocusHandled = true
        if (uiState.query.isNotEmpty() || uiState.phase !is SearchPhase.Idle) {
            return@LaunchedEffect
        }
        if (!currentTelevisionOrKeyboardInput) {
            requestInputFocus(true)
        }
    }
    val currentMessage = uiState.message
    val messageText = if (currentMessage == null) {
        null
    } else {
        currentMessage.toUiMessage().asComposableText()
    }
    val undoLabel = stringResource(R.string.search_undo)
    val snackbarScope = rememberCoroutineScope()
    val snackbarJobHolder = remember { SearchSnackbarJobHolder() }
    LaunchedEffect(uiState.message) {
        val message = uiState.message ?: return@LaunchedEffect
        val text = messageText ?: return@LaunchedEffect
        onMessageShown()
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarJobHolder.job?.cancel()
        snackbarJobHolder.job = snackbarScope.launch {
            val undoable = message is SearchMessage.Hidden || message is SearchMessage.HistoryRemoved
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
            if (undoRequested) {
                when (message) {
                    is SearchMessage.Hidden -> onUndoHide(message.mediaId)
                    is SearchMessage.HistoryRemoved -> onUndoRemoveHistory(message.query)
                    else -> Unit
                }
            }
        }
    }
    val normalizedQuery = MediaSearchPolicy.normalizeQuery(uiState.query)
    val screenTitle = stringResource(R.string.search_title)

    Scaffold(
        modifier = Modifier
            .semantics { paneTitle = screenTitle }
            .onFocusChanged { rootHasFocus = it.hasFocus },
        containerColor = appColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier.windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                ),
            ) {
                AppTopBar(
                    title = screenTitle,
                    onBack = onBack,
                    actions = {
                        if (normalizedQuery.isNotEmpty()) {
                            AppSortMenu(
                                sortField = uiState.sortField,
                                sortDirection = uiState.sortDirection,
                                onSortFieldChange = onSortFieldChange,
                                onSortDirectionChange = onSortDirectionChange,
                            )
                        }
                    },
                )
                SearchInput(
                    query = uiState.query,
                    focusRequester = focusRequester,
                    onQueryChange = onQueryChange,
                    onSearchAction = onSearchAction,
                    onClearQuery = clearQueryAndFocusInput,
                    televisionOrKeyboardInput = televisionOrKeyboardInput,
                    onInputFocusChanged = { inputHasFocus = it },
                    onRequestFocus = { requestInputFocus(false) },
                )
            }
        },
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val maxContentWidth = ScreenLayoutPolicy.contentMaxWidthDp(maxWidth.value)
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(
                        start = padding.calculateStartPadding(layoutDirection),
                        end = padding.calculateEndPadding(layoutDirection),
                        top = padding.calculateTopPadding(),
                    )
                    .then(
                        if (maxContentWidth != null) {
                            Modifier.widthIn(max = maxContentWidth.dp)
                        } else {
                            Modifier.fillMaxWidth()
                        },
                    ),
            ) {
                if (normalizedQuery.isNotEmpty()) {
                    FilterChips(
                        selected = uiState.filter,
                        favoritesOnly = uiState.favoritesOnly,
                        tags = uiState.tags,
                        selectedTagId = uiState.selectedTagId,
                        onSelect = onFilterSelect,
                        onToggleFavoritesOnly = onToggleFavoritesOnly,
                        onTagFilterChange = onTagFilterChange,
                        modifier = Modifier.padding(
                            start = AppSpacing.screenHorizontal,
                            end = AppSpacing.screenHorizontal,
                            top = Spacing.s8,
                            bottom = Spacing.s4,
                        ),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    when (val phase = uiState.phase) {
                        SearchPhase.Idle -> if (normalizedQuery.isEmpty() && uiState.history.isNotEmpty()) {
                            RecentSearches(
                                history = uiState.history,
                                onSelect = { query ->
                                    onHistorySelect(query)
                                    if (televisionOrKeyboardInput) {
                                        requestInputFocus(false)
                                    } else {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                },
                                onRemove = onRemoveHistoryItem,
                                onClear = { showClearHistoryDialog = true },
                                clearFocusRequester = clearHistoryTriggerRequester,
                                bottomInset = padding.calculateBottomPadding(),
                            )
                        } else if (uiState.libraryEmpty && uiState.hiddenCount > 0) {
                            StateMessage(
                                icon = AppIcons.VisibilityOff,
                                title = stringResource(R.string.search_hidden_empty_title),
                                description = pluralStringResource(
                                    R.plurals.search_hidden_empty_description,
                                    uiState.hiddenCount,
                                    uiState.hiddenCount,
                                ),
                                action = {
                                    AppPrimaryButton(
                                        text = stringResource(R.string.search_hidden_empty_open_hidden),
                                        onClick = onOpenHidden,
                                    )
                                },
                                bottomInset = padding.calculateBottomPadding(),
                            )
                        } else if (uiState.libraryEmpty) {
                            StateMessage(
                                icon = AppIcons.Search,
                                title = stringResource(R.string.search_empty_library_title),
                                description = stringResource(R.string.search_empty_library_description),
                                action = {
                                    AppPrimaryButton(
                                        text = stringResource(R.string.search_empty_library_action),
                                        onClick = onImportClick,
                                    )
                                },
                                bottomInset = padding.calculateBottomPadding(),
                            )
                        } else {
                            StateMessage(
                                icon = AppIcons.Search,
                                title = stringResource(R.string.search_idle_title),
                                description = stringResource(R.string.search_idle_description),
                                bottomInset = padding.calculateBottomPadding(),
                            )
                        }

                        SearchPhase.Loading -> Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            DelayedLoadingIndicator()
                        }

                        is SearchPhase.Error -> StateMessage(
                            icon = AppIcons.ErrorOutline,
                            title = stringResource(R.string.search_error_title),
                            description = searchErrorMessage(phase.error),
                            action = {
                                AppPrimaryButton(
                                    text = stringResource(R.string.search_retry),
                                    onClick = retryWithListFocus,
                                    leadingIcon = AppIcons.Refresh,
                                )
                            },
                            bottomInset = padding.calculateBottomPadding(),
                        )

                        is SearchPhase.Results -> if (phase.items.isEmpty()) {
                            EmptySearchResults(
                                query = normalizedQuery,
                                filter = uiState.filter,
                                favoritesOnly = uiState.favoritesOnly,
                                tags = uiState.tags,
                                selectedTagId = uiState.selectedTagId,
                                unfilteredCount = phase.unfilteredCount,
                                libraryEmpty = uiState.libraryEmpty,
                                hiddenCount = uiState.hiddenCount,
                                onBack = onBack,
                                onImportClick = onImportClick,
                                onOpenHidden = onOpenHidden,
                                onClearFilters = clearFiltersWithListFocus,
                                onClearQuery = clearQueryAndFocusInput,
                                bottomInset = padding.calculateBottomPadding(),
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.search_result_count_format,
                                        phase.items.size,
                                        phase.items.size,
                                    ),
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = appColors.textTertiary,
                                    modifier = Modifier
                                        .padding(
                                            start = AppSpacing.screenHorizontal,
                                            end = AppSpacing.screenHorizontal,
                                            top = Spacing.s4,
                                            bottom = Spacing.s4,
                                        )
                                        .semantics { liveRegion = LiveRegionMode.Polite },
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                ) {
                                    SearchResultList(
                                        items = phase.items,
                                        query = normalizedQuery,
                                        onPlayItem = onPlayItem,
                                        onToggleFavorite = onToggleFavorite,
                                        onHideItem = onHideItem,
                                        bottomInset = padding.calculateBottomPadding(),
                                        modifier = Modifier
                                            .onFocusChanged { listHasFocus = it.hasFocus }
                                            .initialFocusGroup(listFocusRequester),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearHistoryDialog) {
        AppAlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            initialFocus = AlertDialogInitialFocus.DISMISS,
            returnFocusRequester = clearHistoryTriggerRequester,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.search_clear_history_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.search_clear_history_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                AppTextButton(
                    onClick = {
                        onClearHistory()
                        showClearHistoryDialog = false
                    },
                ) {
                    Text(
                        text = stringResource(R.string.search_clear_history_confirm),
                        color = appColors.error,
                    )
                }
            },
            dismissButton = {
                AppTextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(
                        text = stringResource(R.string.search_cancel),
                        color = appColors.textSecondary,
                    )
                }
            },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun RecentSearches(
    history: List<String>,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
    clearFocusRequester: FocusRequester? = null,
    bottomInset: Dp = Spacing.none,
) {
    val rowShape = MaterialTheme.shapes.small
    val rowFocusIndication = rememberAppFocusIndicationForShape(
        shape = rowShape,
        drawPressOverlay = true,
    )
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .focusRestorer(),
        contentPadding = PaddingValues(
            start = AppSpacing.screenHorizontal,
            end = AppSpacing.screenHorizontal,
            top = Spacing.s8,
            bottom = AppSpacing.screenBottom + bottomInset,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.search_recent_title),
                modifier = Modifier.padding(
                    start = Spacing.s8,
                    bottom = Spacing.s4,
                ),
            )
        }
        items(
            items = history,
            key = { it.lowercase(Locale.ROOT) },
            contentType = { "recent-search" },
        ) { query ->
            val rowInteractionSource = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = AppComponentTokens.TouchTarget)
                        .clip(rowShape)
                        .clickable(
                            interactionSource = rowInteractionSource,
                            indication = rowFocusIndication,
                            onClickLabel = stringResource(R.string.search_history_click_label),
                            role = Role.Button,
                        ) { onSelect(query) }
                        .padding(
                            start = Spacing.s8,
                            end = Spacing.s8,
                            top = Spacing.s8,
                            bottom = Spacing.s8,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = AppIcons.Search,
                        contentDescription = null,
                        tint = appColors.textTertiary,
                        modifier = Modifier.size(AppIconSize.s18),
                    )
                    Spacer(Modifier.width(AppSpacing.controlGap))
                    Text(
                        text = query,
                        style = MaterialTheme.typography.bodyMedium,
                        color = appColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.width(AppSpacing.controlGap))
                AppFocusIconButton(
                    onClick = { onRemove(query) },
                    modifier = Modifier.size(AppComponentTokens.IconButtonSize),
                    tooltip = stringResource(R.string.search_history_delete_format, query),
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = stringResource(R.string.search_history_delete_format, query),
                        tint = appColors.textTertiary,
                        modifier = Modifier.size(AppIconSize.s18),
                    )
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.s4),
                contentAlignment = Alignment.Center,
            ) {
                AppTextButton(
                    onClick = onClear,
                    modifier = if (clearFocusRequester != null) {
                        Modifier.focusRequester(clearFocusRequester)
                    } else {
                        Modifier
                    },
                ) {
                    Text(
                        text = stringResource(R.string.search_clear_history),
                        style = MaterialTheme.typography.bodyMedium,
                        color = appColors.textSecondary,
                    )
                }
            }
        }
    }
}

/** 非快照的 Snackbar 展示协程持有器：仅取消/替换 Job，不触发 Compose 重组。 */
private class SearchSnackbarJobHolder {
    var job: Job? = null
}

@Composable
private fun SearchInput(
    query: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onSearchAction: () -> Unit,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier,
    televisionOrKeyboardInput: Boolean = false,
    onInputFocusChanged: (Boolean) -> Unit = {},
    onRequestFocus: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    AppOutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                top = Spacing.s8,
                bottom = Spacing.s8,
            )
            .onPreviewKeyEvent { event ->
                if (event.key == Key.Enter) {
                    if (event.type == KeyEventType.KeyDown) {
                        onSearchAction()
                        if (!televisionOrKeyboardInput) keyboardController?.hide()
                    }
                    true
                } else {
                    false
                }
            }
            .onFocusChanged { onInputFocusChanged(it.hasFocus) }
            .focusRequester(focusRequester),
        label = stringResource(R.string.search_input_accessibility),
        placeholder = stringResource(R.string.search_input_placeholder),
        leadingIcon = AppIcons.Search,
        leadingIconContentDescription = null,
        trailingIcon = {
            if (query.isNotEmpty()) {
                AppFocusIconButton(
                    onClick = onClearQuery,
                    tooltip = stringResource(R.string.search_clear_query),
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = stringResource(R.string.search_clear_query),
                        tint = appColors.textSecondary,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                onSearchAction()
                keyboardController?.hide()
                if (!televisionOrKeyboardInput) {
                    focusManager.clearFocus()
                } else {
                    onRequestFocus()
                }
            },
        ),
    )
}

@Composable
private fun EmptySearchResults(
    query: String,
    filter: MediaSearchFilter,
    favoritesOnly: Boolean,
    tags: List<TagSummary>,
    selectedTagId: Long?,
    unfilteredCount: Int,
    libraryEmpty: Boolean,
    hiddenCount: Int,
    onBack: () -> Unit,
    onImportClick: () -> Unit,
    onOpenHidden: () -> Unit,
    onClearFilters: () -> Unit,
    onClearQuery: () -> Unit,
    bottomInset: Dp = Spacing.none,
) {
    val clearAndFocus: () -> Unit = onClearQuery
    val filterLabel = mediaSearchFilterLabel(filter)
    val favoritesLabel = stringResource(R.string.search_filter_favorites)
    val wrappedFilterLabel = stringResource(R.string.search_active_filter_wrapped, filterLabel)
    val wrappedFavoritesLabel = stringResource(R.string.search_active_filter_wrapped, favoritesLabel)
    val tagName = selectedTagId?.let { id -> tags.firstOrNull { it.id == id }?.name }
    val tagFilterLabel = if (tagName != null) {
        stringResource(R.string.search_active_filter_tag_format, tagName)
    } else {
        null
    }
    val activeFilterLabels = buildList {
        if (filter != MediaSearchFilter.ALL && filter != MediaSearchFilter.FAVORITES) {
            add(wrappedFilterLabel)
        }
        if (favoritesOnly || filter == MediaSearchFilter.FAVORITES) {
            add(wrappedFavoritesLabel)
        }
        if (tagFilterLabel != null) add(tagFilterLabel)
    }
    if (libraryEmpty && hiddenCount > 0) {
        StateMessage(
            icon = AppIcons.VisibilityOff,
            title = stringResource(R.string.search_hidden_empty_title),
            description = pluralStringResource(
                R.plurals.search_hidden_empty_description,
                hiddenCount,
                hiddenCount,
            ),
            action = {
                AppPrimaryButton(
                    text = stringResource(R.string.search_hidden_empty_open_hidden),
                    onClick = onOpenHidden,
                )
            },
            bottomInset = bottomInset,
        )
    } else if (libraryEmpty) {
        StateMessage(
            icon = AppIcons.SearchOff,
            title = stringResource(R.string.search_empty_library_title),
            description = stringResource(R.string.search_empty_library_description),
            action = {
                AppPrimaryButton(
                    text = stringResource(R.string.search_empty_library_action),
                    onClick = onImportClick,
                )
            },
            bottomInset = bottomInset,
        )
    } else if (unfilteredCount > 0 && activeFilterLabels.isNotEmpty()) {
        StateMessage(
            icon = AppIcons.SearchOff,
            title = stringResource(R.string.search_no_results_filtered_title),
            description = pluralStringResource(
                R.plurals.search_no_results_filtered_description,
                unfilteredCount,
                query,
                unfilteredCount,
                activeFilterLabels.joinToString(stringResource(R.string.search_filter_list_separator)),
            ),
            action = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppPrimaryButton(
                        text = stringResource(R.string.search_clear_filters),
                        onClick = onClearFilters,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(AppSpacing.controlGap))
                    AppSecondaryButton(
                        text = stringResource(R.string.search_clear_query),
                        onClick = clearAndFocus,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            bottomInset = bottomInset,
        )
    } else {
        StateMessage(
            icon = AppIcons.SearchOff,
            title = stringResource(R.string.search_no_results_title),
            description = stringResource(R.string.search_no_results_description, query),
            action = {
                AppPrimaryButton(
                    text = stringResource(R.string.search_clear_query),
                    onClick = clearAndFocus,
                    leadingIcon = AppIcons.Close,
                )
            },
            bottomInset = bottomInset,
        )
    }
}

/** 请求焦点后以 onFocusChanged 实际状态判定成功；失败重试一次，再失败 moveFocus(Next) 兜底。 */
private suspend fun FocusRequester.requestFocusVerified(
    focusManager: FocusManager,
    hasFocus: () -> Boolean,
): Boolean {
    withFrameNanos { }
    runCatching { requestFocus() }
    withFrameNanos { }
    if (hasFocus()) return true
    withFrameNanos { }
    runCatching { requestFocus() }
    withFrameNanos { }
    if (hasFocus()) return true
    return runCatching { focusManager.moveFocus(FocusDirection.Next) }.getOrDefault(false)
}

/** 仅首次进入或 key 变化时请求初始焦点；以 lastRequestedKey 记忆避免返回时重复抢占。 */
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
        val targetKey = key?.toString() ?: return@LaunchedEffect
        if (!currentEnabled || !isReady || targetKey == lastRequestedKey) return@LaunchedEffect
        val focused = requester.requestFocusVerified(focusManager, hasFocus)
        if (focused) lastRequestedKey = targetKey
    }
    return requester
}

@Composable
private fun searchErrorMessage(error: SearchError): String = when (error) {
    is SearchError.Failed -> stringResource(R.string.search_error_failed)
}

@Composable
private fun StateMessage(
    icon: ImageVector,
    title: String,
    description: String,
    action: (@Composable () -> Unit)? = null,
    bottomInset: Dp = Spacing.none,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.s8, end = Spacing.s8, bottom = bottomInset),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            icon = icon,
            title = title,
            description = description,
            action = action,
        )
    }
}

@Composable
private fun SearchScreenPreview(
    uiState: SearchUiState,
    fontScale: Float = 1f,
) {
    OneFrameTheme(themeId = AppThemeId.ZINC_LIGHT, fontScale = fontScale) {
        SearchScreen(
            uiState = uiState,
            onBack = {},
            onImportClick = {},
            onOpenHidden = {},
            onQueryChange = {},
            onSearchAction = {},
            onClearQuery = {},
            onFilterSelect = {},
            onToggleFavoritesOnly = {},
            onTagFilterChange = {},
            onSortFieldChange = {},
            onSortDirectionChange = {},
            onClearFilters = {},
            onRetry = {},
            onPlayItem = {},
            onHistorySelect = {},
            onRemoveHistoryItem = {},
            onClearHistory = {},
            onToggleFavorite = {},
            onHideItem = {},
            onUndoHide = {},
            onUndoRemoveHistory = {},
            onMessageShown = {},
        )
    }
}

private fun previewSearchItem(
    id: Long,
    title: String,
    mediaType: MediaType,
    isFavorite: Boolean = false,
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
    isFavorite = isFavorite,
)

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun SearchScreenRecentPreview() {
    SearchScreenPreview(
        SearchUiState(
            query = "",
            phase = SearchPhase.Idle,
            history = listOf("纪录片", "演唱会"),
            tags = listOf(TagSummary(id = 1L, name = "纪录片", mediaCount = 12)),
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun SearchScreenLoadingPreview() {
    SearchScreenPreview(
        SearchUiState(
            query = "设计",
            phase = SearchPhase.Loading,
            tags = listOf(TagSummary(id = 1L, name = "纪录片", mediaCount = 12)),
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun SearchScreenResultsPreview() {
    SearchScreenPreview(
        SearchUiState(
            query = "设计",
            phase = SearchPhase.Results(
                items = listOf(
                    SearchResultItem(
                        item = previewSearchItem(1L, "设计模式第一集", MediaType.VIDEO, isFavorite = true),
                        locationLabel = "电影收藏 / 第 1 季",
                        tags = listOf(TagSummary(id = 1L, name = "纪录片", mediaCount = 12)),
                    ),
                    SearchResultItem(
                        item = previewSearchItem(2L, "设计原声带", MediaType.AUDIO),
                        locationLabel = "音乐现场",
                    ),
                ),
                unfilteredCount = 2,
            ),
            tags = listOf(TagSummary(id = 1L, name = "纪录片", mediaCount = 12)),
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720, fontScale = 1.4f)
@Composable
private fun SearchScreenErrorPreview() {
    SearchScreenPreview(
        uiState = SearchUiState(
            query = "设计",
            phase = SearchPhase.Error(SearchError.Failed(null)),
        ),
        fontScale = 1.4f,
    )
}
