/*
[INPUT]: 依赖 Compose Material3（Scaffold、AlertDialog、TextButton、Text、MaterialTheme）、foundation（clickable、LazyColumn、items、布局）、图标 Icons.Rounded.History、lifecycle-runtime-compose；依赖同包 HistoryViewModel、HistoryUiState、HistoryEntry；依赖 ui.components（AppTopBar、AppPrimaryButton、DelayedLoadingIndicator、DurationBadge、EmptyState、MediaThumbnail、PlaybackProgressBar）、ui.formatDuration、ui.theme（appColors、AppSpacing、Spacing、tabular）、domain（HistoryPolicy、HistoryProgressKind、MediaSearchPolicy）
[OUTPUT]: 导出 HistoryRoute 可组合函数（内部含 HistoryScreen、HistoryList、HistoryRow 与清空确认 AlertDialog）
[POS]: ui/history 的播放历史页。AppTopBar（返回 + 标题「播放历史」+ 有记录时的 48dp 清空文本按钮）下方按最近播放倒序虚拟化展示全部播放历史行：缩略图、时长角标、续播进度条、标题、所在目录、观看进度等宽数字文案；加载态用 DelayedLoadingIndicator，空态用 EmptyState 引导返回媒体库，清空经 AlertDialog 确认且保留观看进度。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.domain.HistoryPolicy
import com.liyifan.oneframe.domain.HistoryProgressKind
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

@Composable
fun HistoryRoute(
    viewModel: HistoryViewModel,
    onBack: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onBrowseLibrary: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showClearDialog by remember { mutableStateOf(false) }

    HistoryScreen(
        uiState = uiState,
        onBack = onBack,
        onPlayItem = onPlayItem,
        onBrowseLibrary = onBrowseLibrary,
        onClearRequest = { showClearDialog = true },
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
                    text = "清空播放历史？",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = "播放记录将被清空，观看进度仍会保留。",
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
                    Text("清空", color = appColors.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("取消", color = appColors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun HistoryScreen(
    uiState: HistoryUiState,
    onBack: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onBrowseLibrary: () -> Unit,
    onClearRequest: () -> Unit,
) {
    val hasEntries = (uiState as? HistoryUiState.Ready)?.entries?.isNotEmpty() == true
    Scaffold(
        containerColor = appColors.background,
        topBar = {
            AppTopBar(
                title = "播放历史",
                onBack = onBack,
                actions = {
                    if (hasEntries) {
                        TextButton(
                            onClick = onClearRequest,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "清空",
                                style = MaterialTheme.typography.labelLarge,
                                color = appColors.textSecondary,
                            )
                        }
                    }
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

            is HistoryUiState.Ready -> if (state.entries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.History,
                        title = "还没有播放记录",
                        description = "播放过的视频和音频会按最近播放时间显示在这里。",
                        action = {
                            AppPrimaryButton(
                                text = "返回媒体库",
                                onClick = onBrowseLibrary,
                            )
                        },
                    )
                }
            } else {
                HistoryList(
                    entries = state.entries,
                    onPlayItem = onPlayItem,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                )
            }
        }
    }
}

@Composable
private fun HistoryList(
    entries: List<HistoryEntry>,
    onPlayItem: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = AppSpacing.screenHorizontal,
            end = AppSpacing.screenHorizontal,
            top = AppSpacing.screenTop,
            bottom = AppSpacing.screenBottom,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        items(
            items = entries,
            key = { it.item.id },
        ) { entry ->
            HistoryRow(
                entry = entry,
                onClick = { onPlayItem(entry.item.id) },
            )
        }
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    onClick: () -> Unit,
) {
    val item = entry.item
    val durationMs = item.durationMs
    val progressKind = HistoryPolicy.progressKind(item.positionMs, durationMs)
    val progress = HistoryPolicy.progressFraction(item.positionMs, durationMs)
    val progressLabel = when (progressKind) {
        HistoryProgressKind.IN_PROGRESS -> if (durationMs > 0L) {
            "已看到 ${formatDuration(item.positionMs)} / ${formatDuration(durationMs)}"
        } else {
            "已看到 ${formatDuration(item.positionMs)}"
        }

        HistoryProgressKind.FINISHED ->
            "已看完 · 全长 ${formatDuration(durationMs)}"

        HistoryProgressKind.PLAYED -> "已播放"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = "播放", onClick = onClick)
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
                text = MediaSearchPolicy.buildLocationLabel(entry.folderName, item.parentPath),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = progressLabel,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = if (progressKind == HistoryProgressKind.IN_PROGRESS) {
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
