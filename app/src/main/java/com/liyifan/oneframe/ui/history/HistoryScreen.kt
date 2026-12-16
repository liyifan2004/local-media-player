/*
[INPUT]: 依赖 Compose Material3（Scaffold、AlertDialog、SnackbarHost、SnackbarHostState、IconButton、Icon、TextButton、Text、MaterialTheme）、foundation（clickable、border、background、LazyColumn、items、item）、图标 Icons.Rounded.History/Star/StarBorder、lifecycle-runtime-compose、kotlinx.coroutines.flow.collect、ui.platform.LocalContext、ui.res.stringResource 与 R.string 的 history_* 字符串资源；依赖同包 HistoryViewModel、HistoryUiState、HistoryEntry、HistoryMessage、showHistoryMessage、HistoryRowMenu、HistoryRowProgressKind、rowProgressKind、HistoryDateHeader、formatHistoryDateLabel、HistoryFilterChips、historyFilterLabel、rememberHistoryPlaylistExportAction、HistoryPlaylistExportAction、HistoryTopBarActions；依赖 ui.components（AppTopBar、AppPrimaryButton、DelayedLoadingIndicator、DurationBadge、EmptyState、MediaThumbnail、PlaybackProgressBar）、ui.formatDuration、formatPlaybackTime、ui.theme（appColors、AppSpacing、Spacing、tabular）、domain（HistoryFilter、HistoryGroupKey、HistoryGroupingPolicy、HistoryDateLabel、HistoryPolicy、HistoryStats、MediaSearchPolicy）
[OUTPUT]: 导出 HistoryRoute 可组合函数（内部含 HistoryScreen、HistorySummaryCard、HistoryList、HistoryRow 与清空确认 AlertDialog；筛选芯片与标签下拉控件在 HistoryFilterControls.kt，导出入口与消息协调在 HistoryExportAction.kt，M3U 导出在 HistoryPlaylistExporter.kt）
[POS]: ui/history 的播放历史页。HistoryRoute 经单一收集循环传入 LocalContext 与当前语言「撤销」文案调用 showHistoryMessage 展示一次性消息（Undoable 点击「撤销」回调 viewModel.undoRemove，资源化消息按当前语言解析），并调用 rememberHistoryPlaylistExportAction 以可见历史条目快照与独立 Snackbar 通道接入导出结果消息（不打断撤销与失败提示）；全部可见文案取自字符串资源 res/values/strings_history.xml（values-en 提供英文翻译）；AppTopBar（返回 + 标题「播放历史」+ 有记录时的 HistoryTopBarActions：48dp 清空文本按钮与 48dp 导出图标按钮，导出中或可见条目为空时禁用导出）下方为统计摘要卡片（总条数/已看完/观看中/累计观看/收藏，等宽数字）与 HistoryFilterChips 筛选分段（全部/视频/音频/收藏/未看完 ChoiceChip 加标签下拉入口），列表按最近播放倒序并用 HistoryGroupingPolicy 按本地播放日期分组，日期标题经 dateLabel 生成结构化标签再由 formatHistoryDateLabel 与 history_date_* 资源渲染（中文今天/昨天/M月d日/yyyy年M月d日，英文 Today/Yesterday/M/d、M/d/yyyy，未知时间/Unknown date），每组前插入 HistoryDateHeader 标题行（含条数）；行内为缩略图、时长角标、续播进度条、标题、所在目录、观看进度等宽数字、48dp 收藏星标与行尾 HistoryRowMenu（48dp「更多操作」按钮及展开菜单）；所在目录经 MediaSearchPolicy.buildLocationLabel 生成，与空目录回退标签完全相等时取 history_location_root 资源，路径本身原样保留；筛选无结果按选中标签与 HistoryFilter 组合展示中英描述并展示「查看全部」空态（同时清除类型与标签筛选），可撤销移除、标记/重置结果与收藏失败经 Snackbar 提示；加载态用 DelayedLoadingIndicator，空态用 EmptyState 引导返回媒体库，清空经 AlertDialog 确认且保留观看进度。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import kotlinx.coroutines.flow.collect

private val ROOT_LOCATION_LABEL_RAW = MediaSearchPolicy.buildLocationLabel(
    folderName = "",
    parentPath = "",
)

@Composable
fun HistoryRoute(
    viewModel: HistoryViewModel,
    onBack: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onBrowseLibrary: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showClearDialog by remember { mutableStateOf(false) }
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
                onUndo = viewModel::undoRemove,
                actionLabel = undoActionLabel,
            )
        }
    }

    HistoryScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onPlayItem = onPlayItem,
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
    )

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.history_clear_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.history_clear_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearHistory()
                        showClearDialog = false
                    },
                ) {
                    Text(
                        text = stringResource(R.string.history_clear_action),
                        color = appColors.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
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
) {
    val ready = uiState as? HistoryUiState.Ready
    val hasEntries = ready != null && ready.allEntryCount > 0
    Scaffold(
        containerColor = appColors.background,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.history_title),
                onBack = onBack,
                actions = {
                    HistoryTopBarActions(
                        hasEntries = hasEntries,
                        visibleEntryCount = ready?.entries?.size ?: 0,
                        isExportingPlaylist = isExportingPlaylist,
                        onClearRequest = onClearRequest,
                        onExportPlaylist = onExportPlaylist,
                    )
                },
            )
        },
    ) { padding ->
        when (val state = uiState) {
            HistoryUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                DelayedLoadingIndicator()
            }

            is HistoryUiState.Ready -> if (state.allEntryCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.History,
                        title = stringResource(R.string.history_empty_title),
                        description = stringResource(R.string.history_empty_description),
                        action = {
                            AppPrimaryButton(
                                text = stringResource(R.string.history_back_to_library),
                                onClick = onBrowseLibrary,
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
                    HistorySummaryCard(
                        stats = state.stats,
                        modifier = Modifier.padding(
                            start = AppSpacing.screenHorizontal,
                            end = AppSpacing.screenHorizontal,
                            top = AppSpacing.screenTop,
                        ),
                    )
                    HistoryFilterChips(
                        selected = state.filter,
                        tags = state.tags,
                        selectedTagId = state.selectedTagId,
                        onSelect = onFilterSelect,
                        onTagFilterChange = onTagFilterChange,
                        modifier = Modifier.padding(
                            start = AppSpacing.screenHorizontal,
                            end = AppSpacing.screenHorizontal,
                            top = Spacing.s8,
                            bottom = Spacing.s4,
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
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
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                EmptyState(
                                    icon = Icons.Rounded.History,
                                    title = stringResource(R.string.history_filtered_empty_title),
                                    description = emptyDescription,
                                    action = {
                                        AppPrimaryButton(
                                            text = stringResource(R.string.history_view_all),
                                            onClick = onClearFilters,
                                        )
                                    },
                                )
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
                            )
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
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(appColors.surfaceElevated)
            .border(1.dp, appColors.borderSubtle, MaterialTheme.shapes.medium)
            .padding(
                horizontal = AppSpacing.cardPadding,
                vertical = AppSpacing.cardPaddingCompact,
            ),
    ) {
        Text(
            text = stringResource(
                R.string.history_summary_primary,
                stats.totalCount,
                stats.finishedCount,
                stats.inProgressCount,
            ),
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(Spacing.s4))
        Text(
            text = stringResource(
                R.string.history_summary_secondary,
                formatPlaybackTime(stats.watchedDurationMs),
                stats.favoriteCount,
            ),
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = appColors.textSecondary,
        )
    }
}

@Composable
private fun HistoryList(
    entries: List<HistoryEntry>,
    onPlayItem: (Long) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onMarkWatched: (HistoryEntry) -> Unit,
    onResetProgress: (HistoryEntry) -> Unit,
    onRemoveEntry: (Long) -> Unit,
    onHideEntry: (HistoryEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entriesById = remember(entries) { entries.associateBy { it.item.id } }
    val nowMs = remember(entries) { System.currentTimeMillis() }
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
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = AppSpacing.screenHorizontal,
            end = AppSpacing.screenHorizontal,
            top = Spacing.s8,
            bottom = AppSpacing.screenBottom,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        groups.forEachIndexed { index, group ->
            item(
                key = "history-date-${group.dateKey}",
                contentType = "history-date-header",
            ) {
                HistoryDateHeader(
                    label = historyDateLabelText(
                        HistoryGroupingPolicy.dateLabel(group.dateKey, nowMs),
                    ),
                    count = group.count,
                    modifier = if (index == 0) {
                        Modifier
                    } else {
                        Modifier.padding(top = Spacing.s8)
                    },
                )
            }
            val groupEntries = group.entries.mapNotNull { key -> entriesById[key.id] }
            items(
                items = groupEntries,
                key = { it.item.id },
                contentType = { "history-row" },
            ) { entry ->
                HistoryRow(
                    entry = entry,
                    onClick = { onPlayItem(entry.item.id) },
                    onToggleFavorite = { onToggleFavorite(entry.item) },
                    onMarkWatched = { onMarkWatched(entry) },
                    onResetProgress = { onResetProgress(entry) },
                    onHide = { onHideEntry(entry) },
                    onRemove = { onRemoveEntry(entry.item.id) },
                )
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
) {
    val item = entry.item
    val durationMs = item.durationMs
    val progressKind = rowProgressKind(item.positionMs, durationMs)
    val progress = HistoryPolicy.progressFraction(item.positionMs, durationMs)
    val rawLocationLabel = MediaSearchPolicy.buildLocationLabel(entry.folderName, item.parentPath)
    val locationLabel = if (rawLocationLabel == ROOT_LOCATION_LABEL_RAW) {
        stringResource(R.string.history_location_root)
    } else {
        rawLocationLabel
    }
    val progressLabel = when (progressKind) {
        HistoryRowProgressKind.IN_PROGRESS -> if (durationMs > 0L) {
            stringResource(
                R.string.history_progress_watched_with_duration,
                formatDuration(item.positionMs),
                formatDuration(durationMs),
            )
        } else {
            stringResource(
                R.string.history_progress_watched,
                formatDuration(item.positionMs),
            )
        }

        HistoryRowProgressKind.FINISHED ->
            stringResource(
                R.string.history_progress_finished,
                formatDuration(durationMs),
            )

        HistoryRowProgressKind.PLAYED -> stringResource(R.string.history_progress_played)
    }
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(
                onClickLabel = stringResource(R.string.history_play_action),
                onClick = onClick,
            )
            .padding(horizontal = Spacing.s8, vertical = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
            Text(
                text = locationLabel,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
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
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = if (item.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = stringResource(
                    if (item.isFavorite) {
                        R.string.history_favorite_remove
                    } else {
                        R.string.history_favorite_add
                    },
                ),
                tint = if (item.isFavorite) appColors.accent else appColors.textTertiary,
                modifier = Modifier.size(AppIconSize.s24),
            )
        }
        HistoryRowMenu(
            positionMs = item.positionMs,
            durationMs = durationMs,
            expanded = menuExpanded,
            onExpandedChange = { menuExpanded = it },
            onMarkWatched = onMarkWatched,
            onResetProgress = onResetProgress,
            onHide = onHide,
            onRemove = onRemove,
        )
    }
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
