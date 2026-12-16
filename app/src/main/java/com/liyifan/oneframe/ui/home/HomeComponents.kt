/*
[INPUT]: 依赖 Compose Material3、图标、foundation；依赖同包 ContinueCardState、FolderSummary；依赖 ui.components（AppPrimaryButton、EmptyState、MediaThumbnail、PlaybackProgressBar）、ui.formatDuration、ui.theme（appColors、Spacing、AppSpacing、tabular）、data.MediaItemEntity、domain（FolderAliasPolicy、ScreenLayoutPolicy）
[OUTPUT]: 导出 internal 可组合 ContinueHeroCard、FolderTile（含重新扫描、重命名与移除菜单及扫描中状态）、FolderCoverMosaic 与 EmptyHome
[POS]: ui/home 的独立展示卡片层。HomeScreen 组装主视觉继续观看卡、文件夹封面拼图卡与空态；FolderTile 更多菜单提供「重新扫描更新」、「重命名」与「从媒体库移除」，扫描中禁用重新扫描项并在卡片底部显示进度指示，标题经 FolderAliasPolicy.displayName 展示；不含轨道列表与弹窗。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FolderAliasPolicy
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import kotlin.math.roundToInt

@Composable
internal fun ContinueHeroCard(
    card: ContinueCardState,
    onPlayItem: (Long) -> Unit,
) {
    val primary = card.primaryItem
    val lastPlayed = card.lastPlayedItem
    val progress = if (lastPlayed.durationMs > 0L) {
        (lastPlayed.positionMs.toFloat() / lastPlayed.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remainingMs = (lastPlayed.durationMs - lastPlayed.positionMs).coerceAtLeast(0L)
    val shape = MaterialTheme.shapes.large
    val configuration = LocalConfiguration.current
    val isLandscape = ScreenLayoutPolicy.isLandscape(
        configuration.screenWidthDp.toFloat(),
        configuration.screenHeightDp.toFloat(),
    )
    val primaryLabel = if (card.isResume) "继续播放" else "播放下一个"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isLandscape) 176.dp else 216.dp)
            .clip(shape)
            .clickable(onClickLabel = primaryLabel) { onPlayItem(primary.id) },
    ) {
        MediaThumbnail(
            uri = primary.uri,
            mediaType = primary.mediaType,
            modifier = Modifier.matchParentSize(),
            shape = shape,
            iconSize = 48.dp,
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 0.52f),
                            0.3f to Color.Black.copy(alpha = 0.16f),
                            0.58f to Color.Black.copy(alpha = 0.36f),
                            1f to Color.Black.copy(alpha = 0.9f),
                        ),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Spacing.s16),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(appColors.accent),
                )
                Spacer(Modifier.width(AppSpacing.inlineGap))
                Text(
                    text = if (card.isResume) "继续观看" else "接下来观看",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
                Spacer(Modifier.weight(1f))
                if (card.isResume) {
                    Text(
                        text = "已看 ${(progress * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            }
            Column {
                Text(
                    text = primary.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AppSpacing.tightGap))
                if (card.isResume) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "已看 ${formatDuration(lastPlayed.positionMs)} / ${formatDuration(lastPlayed.durationMs)}",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = Color.White.copy(alpha = 0.86f),
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "还剩 ${formatDuration(remainingMs)}",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = Color.White.copy(alpha = 0.86f),
                        )
                    }
                    Spacer(Modifier.height(AppSpacing.inlineGap))
                    PlaybackProgressBar(progress = progress.coerceAtLeast(0.02f))
                } else {
                    Text(
                        text = "上次「${lastPlayed.title}」已看完，接着看同目录的下一个",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                ) {
                    AppPrimaryButton(
                        text = primaryLabel,
                        onClick = { onPlayItem(primary.id) },
                        leadingIcon = Icons.Rounded.PlayArrow,
                    )
                    card.nextItem?.let { next ->
                        Surface(
                            onClick = { onPlayItem(next.id) },
                            shape = MaterialTheme.shapes.small,
                            color = Color.Black.copy(alpha = 0.45f),
                            contentColor = Color.White,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.s16),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(Spacing.s4))
                                Text(
                                    text = "下一个",
                                    style = MaterialTheme.typography.labelLarge,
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
internal fun FolderTile(
    summary: FolderSummary,
    wide: Boolean,
    isScanning: Boolean,
    rescanEnabled: Boolean,
    onClick: () -> Unit,
    onRescanRequest: () -> Unit,
    onRenameRequest: () -> Unit,
    onDeleteRequest: () -> Unit,
) {
    val displayName = FolderAliasPolicy.displayName(
        summary.folder.name,
        summary.folder.sourcePath,
    )
    val footerText = buildList {
        if (summary.videoCount > 0) add("视频 ${summary.videoCount}")
        if (summary.audioCount > 0) add("音频 ${summary.audioCount}")
        if (summary.subfolderCount > 0) add("文件夹 ${summary.subfolderCount}")
    }.joinToString(" · ")
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (wide) 2.2f else 1.5f),
            ) {
                if (summary.coverItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(appColors.surfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = appColors.accent,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                } else {
                    FolderCoverMosaic(items = summary.coverItems)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(Spacing.s4),
                ) {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.52f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "文件夹操作",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = appColors.surfaceElevated,
                    ) {
                        DropdownMenuItem(
                            enabled = !isScanning && rescanEnabled,
                            text = {
                                Text(
                                    text = if (isScanning) "正在扫描…" else "重新扫描更新",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isScanning || !rescanEnabled) {
                                        appColors.textTertiary
                                    } else {
                                        appColors.textPrimary
                                    },
                                )
                            },
                            leadingIcon = {
                                if (isScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = appColors.accent,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = if (rescanEnabled) {
                                            appColors.textSecondary
                                        } else {
                                            appColors.textTertiary
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                            onClick = {
                                menuExpanded = false
                                onRescanRequest()
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "重命名",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = appColors.textPrimary,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = appColors.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            modifier = Modifier.heightIn(min = Spacing.s48),
                            onClick = {
                                menuExpanded = false
                                onRenameRequest()
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "从媒体库移除",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = appColors.error,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = appColors.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteRequest()
                            },
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(
                    start = Spacing.s12,
                    end = Spacing.s12,
                    top = Spacing.s12,
                    bottom = Spacing.s12,
                ),
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = appColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = when {
                        summary.folder.sourcePath.isEmpty() -> "内部存储根目录"
                        summary.folder.sourcePath == summary.folder.name -> "内部存储"
                        else -> summary.folder.sourcePath
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AppSpacing.inlineGap))
                if (isScanning) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.5.dp,
                            color = appColors.accent,
                        )
                        Spacer(Modifier.width(AppSpacing.inlineGap))
                        Text(
                            text = "正在扫描…",
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Text(
                        text = footerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun FolderCoverMosaic(items: List<MediaItemEntity>) {
    val rows = items.take(4).chunked(2)
    Column(modifier = Modifier.fillMaxSize()) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                rowItems.forEach { item ->
                    MediaThumbnail(
                        uri = item.uri,
                        mediaType = item.mediaType,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = RectangleShape,
                        iconSize = 24.dp,
                    )
                }
                repeat(2 - rowItems.size) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(appColors.surfaceElevated),
                    )
                }
            }
        }
    }
}

@Composable
internal fun EmptyHome(onImportClick: () -> Unit) {
    EmptyState(
        icon = Icons.Rounded.FolderOpen,
        title = "还没有导入媒体",
        description = "选择本机的视频或音频文件夹，保留原有层级，按你的方式浏览和播放。",
        action = {
            AppPrimaryButton(
                text = "导入文件夹",
                onClick = onImportClick,
                leadingIcon = Icons.Rounded.Add,
            )
        },
    )
}
