/*
[INPUT]: 依赖 Compose Material3（Scaffold、SnackbarHost、SnackbarHostState、IconButton、Icon、Text、MaterialTheme）、foundation（verticalScroll、imePadding）、LocalLayoutDirection 与 PaddingValues 起止内边距扩展、ui.focus.focusRestorer、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTextButton）、foundation（clickable、border、background、BoxWithConstraints、LazyColumn、itemsIndexed、item）、图标 AppIcons.History、lifecycle-runtime-compose、kotlinx.coroutines.flow.collect 与 delay、runtime.produceState 与 rememberUpdatedState、ui.platform.LocalContext、ui.res.stringResource/pluralStringResource 与 R.string 的 history_* 字符串资源、ui.semantics.heading；依赖同包 HistoryViewModel、HistoryUiState、HistoryEntry、HistoryMessage、showHistoryMessage、HistoryRowMenu、HistoryRowProgressKind、rowProgressKind、HistoryDateHeader、formatHistoryDateLabel、HistoryFilterChips、historyFilterLabel、rememberHistoryPlaylistExportAction、HistoryPlaylistExportAction、HistoryTopBarActions；依赖 ui.components（AppCardContainer、AppTopBar、AppPrimaryButton、DelayedLoadingIndicator、DurationBadge、EmptyState、MediaThumbnail、PlaybackProgressBar、rememberInitialScreenFocusRequester）、ui.formatDuration、formatPlaybackTime、ui.theme（appColors、AppSpacing、Spacing、tabular）、domain（HistoryFilter、HistoryGroupKey、HistoryGroupingPolicy、HistoryDateLabel、HistoryPolicy、HistoryStats、MediaSearchPolicy、ScreenLayoutPolicy）；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 HistoryRoute、internal shouldStackHistoryRowActions 纯规则与 HistoryScreen（内部含 HistorySummaryCard、HistoryList、HistoryRow 与经 AppAlertDialog 包装的清空确认弹窗（标题 heading 语义、按是否筛选复数说明清空范围与总数、默认聚焦取消并归还清空按钮焦点、列表挂 focusRestorer）、重置进度确认弹窗（标题 heading、归还行菜单按钮焦点）；统计摘要与筛选芯片作为 LazyColumn 头部随列表滚动；行内收藏显示星标；筛选芯片与标签下拉控件在 HistoryFilterControls.kt，导出入口与消息协调在 HistoryExportAction.kt，M3U 导出在 HistoryPlaylistExporter.kt）
[POS]: ui/history 的播放历史页。错误态/空历史/筛选无结果空态容器可滚动，底部/IME 安全区由 Scaffold safeDrawing 内边距单次提供（不叠加 imePadding），标题说明由 EmptyState 统一播报；统计摘要卡片与筛选芯片移入 LazyColumn 头部避免 200% 横屏头部挤占列表高度；重置进度先经确认弹窗再写库；清空弹窗按筛选状态说明可见条数与全部总数，并澄清未播完进度保留而已看完标记可能丢失；行标题在收藏时显示星标。HistoryRoute 经单一收集循环传入 LocalContext 与当前语言「撤销」文案调用 showHistoryMessage 展示一次性消息（Undoable 点击「撤销」回调 viewModel.undoLastAction，按快照分派隐藏或移除撤销），并调用 rememberHistoryPlaylistExportAction 以可见历史条目快照与独立 Snackbar 通道接入导出结果消息；全部可见文案取自字符串资源 res/values/strings_history.xml（values-en 提供英文翻译）；Scaffold 设置页面 paneTitle 并显式 contentWindowInsets = WindowInsets.safeDrawing 避让显示开孔，内容按 ScreenLayoutPolicy 宽屏限宽居中；AppTopBar（返回 + 标题「播放历史」+ 有记录时的 HistoryTopBarActions）、统计摘要卡片（AppCardContainer elevated，三块指标：记录总数、已播完数、累计播放时长，大号等宽数字配小标签，启用筛选时补充「统计基于全部历史」说明）、底部系统栏内边距经 HistoryList bottomInset 进入 contentPadding、进度条底轨取 MediaOverlayTokens.ProgressTrack、HistoryFilterChips 筛选分段与标签下拉、按本地日期分组与 HistoryDateHeader（时间基准每分钟刷新以跨午夜更新今天/昨天）、挂 focusRestorer 的 LazyColumn 历史行、点击播放、筛选无结果空态、加载态、空态与清空确认弹窗（rememberSaveable 保留可见性）；根目录由结构化 isRootLocation 判定（非比较本地化文案），其余位置经 MediaSearchPolicy.buildLocationLabel 生成；单条点播把当前可见历史列表写入 PlaybackQueueHandoff 作为播放队列；TV/键盘输入下按状态 key 变化（error↔content、filtered-empty↔list）聚焦空态主按钮或首条历史行，输入模式经 rememberUpdatedState 读取且不在 LaunchedEffect/LifecycleResumeEffect 键中（触屏首按硬件键盘不重跑首焦或抢焦点），经 onFocusChanged 实际焦点状态判定成功后才记录 lastRequestedKey 并在失败时 moveFocus(Next) 回退（返回页面保留焦点记忆且页面无焦点时回落请求初始焦点，触屏手机不主动请求；空态与筛选空态由 EmptyState 统一播报 polite liveRegion 且容器可滚动，空态按钮消失重新就绪时重置 lastRequestedKey 补焦目标，行点击 Role.Button，标题/位置两行且收藏行标题旁显示星标，尾部长按菜单收纳收藏/标记/重置（经确认弹窗）/隐藏/移除，行宽低于约 308dp 或字体倍率 ≥1.3 时菜单移至正文下方（紧凑标志由 HistoryList 容器经 shouldStackHistoryRowActions 计算传入，行内不再 BoxWithConstraints）保证文字列可读。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.history
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding

import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.HistoryDateLabel
import com.liyifan.oneframe.domain.HistoryFilter
import com.liyifan.oneframe.domain.HistoryGroupKey
import com.liyifan.oneframe.domain.HistoryGroupingPolicy
import com.liyifan.oneframe.domain.HistoryPolicy
import com.liyifan.oneframe.domain.HistoryStats
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppCardContainer
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.player.PlaybackQueueHandoff
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.liyifan.oneframe.ui.theme.tabular
import kotlinx.coroutines.flow.collect
import com.liyifan.oneframe.ui.theme.AppList

@Composable
fun HistoryRoute(
    viewModel: HistoryViewModel,
    onBack: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onBrowseLibrary: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    val clearTriggerRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val undoActionLabel = stringResource(R.string.history_undo)
    val playlistExport = rememberHistoryPlaylistExportAction(
        snackbarHostState = snackbarHostState,
        visibleEntries = (uiState as? HistoryUiState.Ready)?.entries.orEmpty(),
    )

    LaunchedEffect(viewModel, context, undoActionLabel) {
        viewModel.messages.collect { message ->
            showHistoryMessage(
                context = context,
                snackbarHostState = snackbarHostState,
                message = message,
                onUndo = { mediaId -> viewModel.undoLastAction(mediaId) },
                actionLabel = undoActionLabel,
            )
        }
    }

    HistoryScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRetryLoad = viewModel::retryLoad,
        onPlayItem = { mediaId ->
            val visibleIds = (uiState as? HistoryUiState.Ready)
                ?.entries
                ?.map { entry -> entry.item.id }
                .orEmpty()
            if (visibleIds.isNotEmpty() && mediaId in visibleIds) {
                PlaybackQueueHandoff.set(visibleIds, initialMediaId = mediaId)
            } else {
                PlaybackQueueHandoff.clear()
            }
            onPlayItem(mediaId)
        },
        onBrowseLibrary = onBrowseLibrary,
        onFilterSelect = viewModel::setFilter,
        onTagFilterChange = viewModel::setTagFilter,
        onClearFilters = viewModel::clearFilters,
        onToggleFavorite = viewModel::toggleFavorite,
        onMarkWatched = viewModel::markWatched,
        onResetProgress = viewModel::resetProgress,
        onRemoveEntry = viewModel::removeEntry,
        onHideEntry = viewModel::hideEntry,
        onClearRequest = { showClearDialog = true },
        onExportPlaylist = playlistExport.onExportRequested,
        isExportingPlaylist = playlistExport.isExporting,
        clearTriggerRequester = clearTriggerRequester,
    )

    if (showClearDialog) {
        val readyState = uiState as? HistoryUiState.Ready
        val totalCount = readyState?.allEntryCount ?: 0
        val visibleCount = readyState?.entries?.size ?: 0
        val isFiltered = readyState != null &&
            (readyState.filter != HistoryFilter.ALL || readyState.selectedTagId != null)
        val clearDialogMessage = if (isFiltered) {
            pluralStringResource(
                R.plurals.history_clear_dialog_message_filtered,
                totalCount,
                visibleCount,
                totalCount,
            )
        } else {
            pluralStringResource(
                R.plurals.history_clear_dialog_message_all,
                totalCount,
                totalCount,
            )
        }
        AppAlertDialog(
            onDismissRequest = { showClearDialog = false },
            initialFocus = AlertDialogInitialFocus.DISMISS,
            returnFocusRequester = clearTriggerRequester,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.history_clear_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = {
                Text(
                    text = clearDialogMessage,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                AppTextButton(
                    onClick = {
                        viewModel.clearHistory()
                        showClearDialog = false
                    },
                ) {
                    Text(
                        text = stringResource(R.string.history_clear_action),
                        color = appColors.error,
                    )
                }
            },
            dismissButton = {
                AppTextButton(onClick = { showClearDialog = false }) {
                    Text(
                        text = stringResource(R.string.history_cancel),
                        color = appColors.textSecondary,
                    )
                }
            },
        )
    }
}

@Composable
private fun HistoryScreen(
    uiState: HistoryUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRetryLoad: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onBrowseLibrary: () -> Unit,
    onFilterSelect: (HistoryFilter) -> Unit,
    onTagFilterChange: (Long?) -> Unit,
    onClearFilters: () -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onMarkWatched: (HistoryEntry) -> Unit,
    onResetProgress: (HistoryEntry) -> Unit,
    onRemoveEntry: (Long) -> Unit,
    onHideEntry: (HistoryEntry) -> Unit,
    onClearRequest: () -> Unit,
    onExportPlaylist: () -> Unit,
    isExportingPlaylist: Boolean,
    clearTriggerRequester: FocusRequester? = null,
) {
    val ready = uiState as? HistoryUiState.Ready
    val hasEntries = ready != null && ready.allEntryCount > 0
    val initialFocusKey: String? = when {
        uiState is HistoryUiState.Error -> "error"
        ready == null -> null
        ready.allEntryCount == 0 -> "empty"
        ready.entries.isEmpty() -> "filtered-empty"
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
    LifecycleResumeEffect(Unit) {
        if (currentTelevisionOrKeyboardInput && currentInitialFocusKey != null && !currentRootHasFocus) {
            resumeFocusScope.launch {
                withFrameNanos { }
                if (!currentRootHasFocus) {
                    runCatching { currentInitialFocusRequester.requestFocus() }
                }
            }
        }
        onPauseOrDispose { }
    }
    val screenTitle = stringResource(R.string.history_title)
    Scaffold(
        modifier = Modifier
            .semantics { paneTitle = screenTitle }
            .onFocusChanged { rootHasFocus = it.hasFocus },
        containerColor = appColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AppTopBar(
                title = screenTitle,
                onBack = onBack,
                actions = {
                    HistoryTopBarActions(
                        hasEntries = hasEntries,
                        visibleEntryCount = ready?.entries?.size ?: 0,
                        isExportingPlaylist = isExportingPlaylist,
                        onClearRequest = onClearRequest,
                        onExportPlaylist = onExportPlaylist,
                        clearFocusRequester = clearTriggerRequester,
                    )
                },
            )
        },
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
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
            HistoryUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                DelayedLoadingIndicator()
            }

            HistoryUiState.Error -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpacing.screenHorizontal)
                    .padding(bottom = AppSpacing.screenBottom),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    icon = AppIcons.ErrorOutline,
                    title = stringResource(R.string.history_load_failed_title),
                    description = stringResource(R.string.history_load_failed_description),
                    iconTint = appColors.error,
                    iconContainer = MaterialTheme.colorScheme.errorContainer,
                    action = {
                        AppPrimaryButton(
                            text = stringResource(R.string.history_retry),
                            onClick = onRetryLoad,
                            modifier = Modifier.focusRequester(initialFocusRequester),
                        )
                    },
                )
            }

            is HistoryUiState.Ready -> if (state.allEntryCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = AppSpacing.screenBottom),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = AppIcons.History,
                        title = stringResource(R.string.history_empty_title),
                        description = stringResource(R.string.history_empty_description),
                        action = {
                            AppPrimaryButton(
                                text = stringResource(R.string.history_back_to_library),
                                onClick = onBrowseLibrary,
                                modifier = Modifier.focusRequester(initialFocusRequester),
                            )
                        },
                    )
                }
            } else {
                val isFiltered = state.filter != HistoryFilter.ALL ||
                    state.selectedTagId != null
                val headerContent: @Composable () -> Unit = {
                    Column {
                        HistorySummaryCard(
                            stats = state.stats,
                            isFiltered = isFiltered,
                            modifier = Modifier.padding(top = AppSpacing.screenTop),
                        )
                        HistoryFilterChips(
                            selected = state.filter,
                            tags = state.tags,
                            selectedTagId = state.selectedTagId,
                            onSelect = onFilterSelect,
                            onTagFilterChange = onTagFilterChange,
                            modifier = Modifier.padding(
                                top = Spacing.s8,
                                bottom = Spacing.s4,
                            ),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = padding.calculateStartPadding(layoutDirection),
                            end = padding.calculateEndPadding(layoutDirection),
                            top = padding.calculateTopPadding(),
                        ),
                ) {
                    if (state.entries.isEmpty()) {
                        val filterLabel = historyFilterLabel(state.filter)
                        val selectedTagName = state.tags
                            .firstOrNull { tag -> tag.id == state.selectedTagId }
                            ?.name
                        val emptyDescription = when {
                            selectedTagName != null && state.filter != HistoryFilter.ALL ->
                                stringResource(
                                    R.string.history_filtered_empty_by_filter_and_tag,
                                    filterLabel,
                                    selectedTagName,
                                )

                            selectedTagName != null ->
                                stringResource(
                                    R.string.history_filtered_empty_by_tag,
                                    selectedTagName,
                                )

                            else -> stringResource(
                                R.string.history_filtered_empty_description,
                                filterLabel,
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = AppSpacing.screenHorizontal,
                                end = AppSpacing.screenHorizontal,
                                bottom = padding.calculateBottomPadding() + AppSpacing.screenBottom,
                            ),
                            verticalArrangement = Arrangement.spacedBy(Spacing.s4),
                        ) {
                            item(key = "history-header", contentType = "history-header") {
                                headerContent()
                            }
                            item(key = "history-filtered-empty", contentType = "history-state") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = Spacing.s24),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    EmptyState(
                                        icon = AppIcons.History,
                                        title = stringResource(R.string.history_filtered_empty_title),
                                        description = emptyDescription,
                                        action = {
                                            AppPrimaryButton(
                                                text = stringResource(R.string.history_view_all),
                                                onClick = onClearFilters,
                                                modifier = Modifier.focusRequester(initialFocusRequester),
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    } else {
                        HistoryList(
                            entries = state.entries,
                            onPlayItem = onPlayItem,
                            onToggleFavorite = onToggleFavorite,
                            onMarkWatched = onMarkWatched,
                            onResetProgress = onResetProgress,
                            onRemoveEntry = onRemoveEntry,
                            onHideEntry = onHideEntry,
                            firstEntryFocusModifier = Modifier.focusRequester(initialFocusRequester),
                            bottomInset = padding.calculateBottomPadding(),
                            header = headerContent,
                        )
                    }
                }
            }
        }
            }
        }
    }
}

@Composable
private fun HistorySummaryCard(
    stats: HistoryStats,
    isFiltered: Boolean,
    modifier: Modifier = Modifier,
) {
    AppCardContainer(
        modifier = modifier,
        elevated = true,
        padding = Spacing.none,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppSpacing.cardPadding,
                    vertical = AppSpacing.cardPaddingCompact,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HistorySummaryMetric(
                    value = stats.totalCount.toString(),
                    label = stringResource(R.string.history_stat_total_label),
                    modifier = Modifier.weight(1f),
                )
                HistorySummaryMetric(
                    value = stats.finishedCount.toString(),
                    label = stringResource(R.string.history_stat_finished_label),
                    modifier = Modifier.weight(1f),
                )
                HistorySummaryMetric(
                    value = formatPlaybackTime(stats.watchedDurationMs),
                    label = stringResource(R.string.history_stat_watched_label),
                    modifier = Modifier.weight(1f),
                )
            }
            if (isFiltered) {
                Spacer(Modifier.height(Spacing.s8))
                Text(
                    text = stringResource(R.string.history_summary_all_scope),
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
        }
    }
}

@Composable
private fun HistorySummaryMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabular(),
            color = appColors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.s4))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = appColors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun HistoryList(
    entries: List<HistoryEntry>,
    onPlayItem: (Long) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onMarkWatched: (HistoryEntry) -> Unit,
    onResetProgress: (HistoryEntry) -> Unit,
    onRemoveEntry: (Long) -> Unit,
    onHideEntry: (HistoryEntry) -> Unit,
    firstEntryFocusModifier: Modifier = Modifier,
    bottomInset: Dp = Spacing.none,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    val entriesById = remember(entries) { entries.associateBy { it.item.id } }
    var nowMs by remember(entries) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(entries) {
        while (true) {
            val now = System.currentTimeMillis()
            val waitUntilNextMinute = 60_000L - (now % 60_000L)
            delay(waitUntilNextMinute.coerceAtLeast(1_000L))
            nowMs = System.currentTimeMillis()
        }
    }
    val groups = remember(entries, nowMs) {
        HistoryGroupingPolicy.groupHistoryPages(
            entries = entries.map { entry ->
                HistoryGroupKey(
                    id = entry.item.id,
                    playedAtMs = entry.item.lastPlayedAt ?: 0L,
                )
            },
            nowMs = nowMs,
        )
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val availableWidthDp = (
            maxWidth.value - AppSpacing.screenHorizontal.value * 2f
            ).coerceAtLeast(0f)
        val stackActions = shouldStackHistoryRowActions(
            availableWidthDp = availableWidthDp,
            fontScale = LocalDensity.current.fontScale,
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
            item(key = "history-header", contentType = "history-header") {
                header()
            }
            groups.forEachIndexed { groupIndex, group ->
            item(
                key = "history-date-${group.dateKey}",
                contentType = "history-date-header",
            ) {
                HistoryDateHeader(
                    label = historyDateLabelText(
                        HistoryGroupingPolicy.dateLabel(group.dateKey, nowMs),
                    ),
                    count = group.count,
                    modifier = if (groupIndex == 0) {
                        Modifier
                    } else {
                        Modifier.padding(top = Spacing.s8)
                    },
                )
            }
            val groupEntries = group.entries.mapNotNull { key -> entriesById[key.id] }
            itemsIndexed(
                items = groupEntries,
                key = { _, entry -> entry.item.id },
                contentType = { _, _ -> "history-row" },
            ) { entryIndex, entry ->
                HistoryRow(
                    entry = entry,
                    onClick = { onPlayItem(entry.item.id) },
                    onToggleFavorite = { onToggleFavorite(entry.item) },
                    onMarkWatched = { onMarkWatched(entry) },
                    onResetProgress = { onResetProgress(entry) },
                    onHide = { onHideEntry(entry) },
                    onRemove = { onRemoveEntry(entry.item.id) },
                    modifier = Modifier,
                    firstEntryFocusModifier = if (groupIndex == 0 && entryIndex == 0) {
                        firstEntryFocusModifier
                    } else {
                        Modifier
                    },
                    stackActions = stackActions,
                )
            }
        }
        }
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMarkWatched: () -> Unit,
    onResetProgress: () -> Unit,
    onHide: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    firstEntryFocusModifier: Modifier = Modifier,
    stackActions: Boolean = false,
) {
    val item = entry.item
    var menuExpanded by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val rowMenuTriggerRequester = remember { FocusRequester() }
    val actionsMenu: @Composable () -> Unit = {
        HistoryRowMenu(
            title = item.title,
            positionMs = item.positionMs,
            durationMs = item.durationMs,
            expanded = menuExpanded,
            onExpandedChange = { menuExpanded = it },
            isFavorite = item.isFavorite,
            onToggleFavorite = onToggleFavorite,
            onMarkWatched = onMarkWatched,
            onResetProgress = { showResetConfirm = true },
            onHide = onHide,
            onRemove = onRemove,
            triggerFocusRequester = rowMenuTriggerRequester,
        )
    }
    Box(modifier = modifier.fillMaxWidth()) {
        if (stackActions) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HistoryRowMain(
                    entry = entry,
                    onClick = onClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(firstEntryFocusModifier),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    actionsMenu()
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HistoryRowMain(
                    entry = entry,
                    onClick = onClick,
                    modifier = Modifier
                        .weight(1f)
                        .then(firstEntryFocusModifier),
                )
                actionsMenu()
            }
        }
    }
    if (showResetConfirm) {
        AppAlertDialog(
            onDismissRequest = { showResetConfirm = false },
            initialFocus = AlertDialogInitialFocus.DISMISS,
            returnFocusRequester = rowMenuTriggerRequester,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.history_reset_progress_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.history_reset_progress_dialog_message,
                        item.title,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                AppTextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetProgress()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.history_reset_progress_confirm),
                        color = appColors.error,
                    )
                }
            },
            dismissButton = {
                AppTextButton(onClick = { showResetConfirm = false }) {
                    Text(
                        text = stringResource(R.string.history_cancel),
                        color = appColors.textSecondary,
                    )
                }
            },
        )
    }
}

@Composable
private fun HistoryRowMain(
    entry: HistoryEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = entry.item
    val durationMs = item.durationMs
    val progressKind = rowProgressKind(item.positionMs, durationMs)
    val progress = HistoryPolicy.progressFraction(item.positionMs, durationMs)
    val locationLabel = if (entry.isRootLocation) {
        stringResource(R.string.history_location_root)
    } else {
        MediaSearchPolicy.buildLocationLabel(entry.folderName, item.parentPath)
    }
    val progressLabel = when (progressKind) {
        HistoryRowProgressKind.IN_PROGRESS -> stringResource(
            R.string.history_progress_watched,
            formatDuration(item.positionMs),
        )

        HistoryRowProgressKind.FINISHED -> stringResource(R.string.history_progress_finished)

        HistoryRowProgressKind.PLAYED -> stringResource(R.string.history_progress_played)
    }
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(
                onClickLabel = stringResource(R.string.history_play_action),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(
                horizontal = AppList.rowPaddingHorizontal,
                vertical = AppList.rowPaddingVertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(AppList.mediaThumbWidth)
                .height(AppList.mediaThumbHeight)
                .clip(MaterialTheme.shapes.small),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = MaterialTheme.shapes.small,
                iconSize = AppIconSize.s24,
            )
            if (durationMs > 0L) {
                DurationBadge(
                    durationMs = durationMs,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s4),
                )
            }
            if (progress > 0f) {
                PlaybackProgressBar(
                    progress = progress,
                    trackColor = MediaOverlayTokens.ProgressTrack,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (item.isFavorite) {
                    Spacer(Modifier.width(Spacing.s4))
                    Icon(
                        imageVector = AppIcons.Star,
                        contentDescription = stringResource(R.string.history_favorite_indicator),
                        tint = appColors.accent,
                        modifier = Modifier.size(AppIconSize.s16),
                    )
                }
            }
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = locationLabel,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = progressLabel,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = if (progressKind == HistoryRowProgressKind.IN_PROGRESS) {
                    appColors.textSecondary
                } else {
                    appColors.textTertiary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 行宽低于约 308dp 或大字号时，尾部菜单移至正文下方；由列表容器计算一次，避免每行子组合。 */
internal fun shouldStackHistoryRowActions(availableWidthDp: Float, fontScale: Float): Boolean =
    availableWidthDp < CompactRowWidthThreshold.value || fontScale >= LargeFontScaleThreshold

private val CompactRowWidthThreshold: Dp = Spacing.s176 + Spacing.s128 + Spacing.s4
private const val LargeFontScaleThreshold = 1.3f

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
        withFrameNanos { }
        runCatching { requester.requestFocus() }
        withFrameNanos { }
        var focused = hasFocus()
        if (!focused) {
            withFrameNanos { }
            runCatching { requester.requestFocus() }
            withFrameNanos { }
            focused = hasFocus()
        }
        if (!focused) {
            focused = runCatching { focusManager.moveFocus(FocusDirection.Next) }.getOrDefault(false)
        }
        if (focused) lastRequestedKey = targetKey
    }
    return requester
}

@Composable
private fun historyDateLabelText(label: HistoryDateLabel): String = formatHistoryDateLabel(
    label = label,
    todayText = stringResource(R.string.history_date_today),
    yesterdayText = stringResource(R.string.history_date_yesterday),
    unknownText = stringResource(R.string.history_date_unknown),
    monthDayFormat = stringResource(R.string.history_date_month_day_format),
    fullDateFormat = stringResource(R.string.history_date_full_date_format),
)
