/*
[INPUT]: 依赖 Compose Material3、图标、foundation（indication、interaction.MutableInteractionSource、Brush）、ui.res.stringResource 与 R.string.home_* 首页字符串资源；依赖同包 ContinueCardState、FolderSummary；依赖 ui.components（AppPrimaryButton、EmptyState、MediaThumbnail、PlaybackProgressBar）、ui.formatDuration、ui.theme（appColors、overlayAccent、Spacing、AppSpacing、AppComponentTokens、MediaOverlayTokens、rememberAppFocusIndication、tabular）、data.MediaItemEntity、domain（FolderAliasPolicy、ScreenLayoutPolicy）
[OUTPUT]: 导出 internal 可组合 ContinueHeroCard、FolderTile（含重新扫描、重命名与移除菜单及扫描中状态）、FolderCoverMosaic 与 EmptyHome（均可接收外部焦点 modifier）
[POS]: ui/home 的独立展示卡片层。HomeScreen 组装主视觉继续观看卡、文件夹封面拼图卡与空态；全部可见文案取自字符串资源 res/values/strings_home.xml（values-en 提供英文翻译）；继续观看 Hero 使用 MediaOverlayTokens.HeroScrimStops 单调深遮罩、暗底 overlayAccent 圆点与白底深字主按钮（焦点环围绕白底清晰可见）；FolderTile 更多菜单提供「重新扫描更新」、「重命名」与「从媒体库移除」，扫描中禁用重新扫描项并在卡片底部显示进度指示，标题经 FolderAliasPolicy.displayName 展示；不含轨道列表与弹窗。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FolderAliasPolicy
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.overlayAccent
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndication
import com.liyifan.oneframe.ui.theme.tabular
import kotlin.math.roundToInt

@Composable
internal fun ContinueHeroCard(
    card: ContinueCardState,
    onPlayItem: (Long) -> Unit,
    onOpenDirectory: () -> Unit = {},
    modifier: Modifier = Modifier,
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
    val primaryLabel = stringResource(
        if (card.isResume) R.string.home_continue_play else R.string.home_play_next,
    )
    val heroLabel = stringResource(
        if (card.isResume) R.string.home_continue_watching else R.string.home_up_next,
    )
    val watchedPercent = stringResource(
        R.string.home_watched_percent_format,
        (progress * 100f).roundToInt(),
    )
    val watchedProgress = stringResource(
        R.string.home_watched_progress_format,
        formatDuration(lastPlayed.positionMs),
        formatDuration(lastPlayed.durationMs),
    )
    val remainingLabel = stringResource(
        R.string.home_remaining_format,
        formatDuration(remainingMs),
    )
    val nextUpDescription = stringResource(
        R.string.home_next_up_description_format,
        lastPlayed.title,
    )
    val nextLabel = stringResource(R.string.home_action_next)
    val openFolderLabel = stringResource(R.string.home_open_containing_folder)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (isLandscape) 168.dp else 184.dp)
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
                        colorStops = MediaOverlayTokens.HeroScrimStops
                            .map { (position, alpha) -> position to Color.Black.copy(alpha = alpha) }
                            .toTypedArray(),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.s12),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(appColors.overlayAccent(darkBackground = true)),
                )
                Spacer(Modifier.width(AppSpacing.inlineGap))
                Text(
                    text = heroLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
                Spacer(Modifier.weight(1f))
                if (card.isResume) {
                    Text(
                        text = watchedPercent,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = Color.White,
                    )
                    Spacer(Modifier.width(Spacing.s4))
                }
                IconButton(
                    onClick = onOpenDirectory,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics {
                            contentDescription = openFolderLabel
                        },
                ) {
                    Icon(
                        imageVector = AppIcons.FolderOpen,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(AppIconSize.s24),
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
                            text = watchedProgress,
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = Color.White,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = remainingLabel,
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = Color.White,
                        )
                    }
                    Spacer(Modifier.height(AppSpacing.inlineGap))
                    PlaybackProgressBar(progress = progress.coerceAtLeast(0.02f))
                } else {
                    Text(
                        text = nextUpDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(AppSpacing.tightGap))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                ) {
                    HeroPrimaryButton(
                        text = primaryLabel,
                        onClick = { onPlayItem(primary.id) },
                        leadingIcon = AppIcons.PlayArrow,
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
                                    imageVector = AppIcons.SkipNext,
                                    contentDescription = null,
                                    modifier = Modifier.size(AppIconSize.s18),
                                )
                                Spacer(Modifier.width(Spacing.s4))
                                Text(
                                    text = nextLabel,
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
private fun HeroPrimaryButton(
    text: String,
    onClick: () -> Unit,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndication(
        cornerRadius = AppComponentTokens.ButtonCornerRadius,
        drawPressOverlay = false,
    )
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = MediaOverlayTokens.OverlayPrimaryBackground,
        contentColor = MediaOverlayTokens.OverlayPrimaryContent,
        interactionSource = interactionSource,
        modifier = modifier
            .indication(interactionSource, focusIndication)
            .heightIn(min = AppComponentTokens.ButtonHeight),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s20, vertical = Spacing.s8),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MediaOverlayTokens.OverlayPrimaryContent,
                modifier = Modifier.size(AppIconSize.s18),
            )
            Spacer(Modifier.width(Spacing.s8))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MediaOverlayTokens.OverlayPrimaryContent,
            )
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
    onExpandRequest: (() -> Unit)? = null,
    onMergeToParentRequest: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val displayName = FolderAliasPolicy.displayName(
        summary.folder.name,
        summary.folder.sourcePath,
    )
    val videoLabel = stringResource(
        R.string.home_footer_video_count_format,
        summary.videoCount,
    )
    val audioLabel = stringResource(
        R.string.home_footer_audio_count_format,
        summary.audioCount,
    )
    val folderLabel = stringResource(
        R.string.home_footer_folder_count_format,
        summary.subfolderCount,
    )
    val footerText = buildList {
        if (summary.videoCount > 0) add(videoLabel)
        if (summary.audioCount > 0) add(audioLabel)
        if (summary.subfolderCount > 0) add(folderLabel)
    }.joinToString(" · ")
    val folderActionsLabel = stringResource(R.string.home_folder_actions)
    val scanningLabel = stringResource(R.string.home_scanning)
    val rescanLabel = stringResource(R.string.home_rescan_update)
    val renameLabel = stringResource(R.string.home_rename)
    val removeLabel = stringResource(R.string.home_remove_from_library)
    val internalStorageRootLabel = stringResource(R.string.home_internal_storage_root)
    val internalStorageLabel = stringResource(R.string.home_internal_storage)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (wide) 2.8f else 1.9f),
            ) {
                if (summary.coverItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(appColors.surfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppIcons.FolderOpen,
                            contentDescription = null,
                            tint = appColors.accent,
                            modifier = Modifier.size(AppIconSize.s32),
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
                                imageVector = AppIcons.MoreVert,
                                contentDescription = folderActionsLabel,
                                tint = Color.White,
                                modifier = Modifier.size(AppIconSize.s18),
                            )
                        }
                    }
                    AppDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            enabled = !isScanning && rescanEnabled,
                            text = {
                                Text(
                                    text = if (isScanning) scanningLabel else rescanLabel,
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
                                        modifier = Modifier.size(AppIconSize.s20),
                                        strokeWidth = 2.dp,
                                        color = appColors.accent,
                                    )
                                } else {
                                    Icon(
                                        imageVector = AppIcons.Refresh,
                                        contentDescription = null,
                                        tint = if (rescanEnabled) {
                                            appColors.textSecondary
                                        } else {
                                            appColors.textTertiary
                                        },
                                        modifier = Modifier.size(AppIconSize.s20),
                                    )
                                }
                            },
                            onClick = {
                                menuExpanded = false
                                onRescanRequest()
                            },
                        )
                        if (summary.subfolderCount > 0 && onExpandRequest != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.home_folder_action_expand_subfolders),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = appColors.textPrimary,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = AppIcons.FolderOpen,
                                        contentDescription = null,
                                        tint = appColors.textSecondary,
                                        modifier = Modifier.size(AppIconSize.s20),
                                    )
                                },
                                modifier = Modifier.heightIn(min = Spacing.s48),
                                onClick = {
                                    menuExpanded = false
                                    onExpandRequest()
                                },
                            )
                        }
                        if (onMergeToParentRequest != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.home_folder_action_merge_parent),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = appColors.textPrimary,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = AppIcons.Merge,
                                        contentDescription = null,
                                        tint = appColors.textSecondary,
                                        modifier = Modifier.size(AppIconSize.s20),
                                    )
                                },
                                modifier = Modifier.heightIn(min = Spacing.s48),
                                onClick = {
                                    menuExpanded = false
                                    onMergeToParentRequest()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = renameLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = appColors.textPrimary,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = AppIcons.Edit,
                                    contentDescription = null,
                                    tint = appColors.textSecondary,
                                    modifier = Modifier.size(AppIconSize.s20),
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
                                    text = removeLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = appColors.error,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = AppIcons.Delete,
                                    contentDescription = null,
                                    tint = appColors.error,
                                    modifier = Modifier.size(AppIconSize.s20),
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
                    top = Spacing.s8,
                    bottom = Spacing.s8,
                ),
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = when {
                        summary.folder.sourcePath.isEmpty() -> internalStorageRootLabel
                        summary.folder.sourcePath == summary.folder.name -> internalStorageLabel
                        else -> summary.folder.sourcePath
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AppSpacing.tightGap))
                if (isScanning) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(AppIconSize.s12),
                            strokeWidth = 1.5.dp,
                            color = appColors.accent,
                        )
                        Spacer(Modifier.width(AppSpacing.inlineGap))
                        Text(
                            text = scanningLabel,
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
internal fun FolderGroupHeader(
    title: String,
    folderCount: Int,
    mergeTargetName: String,
    onMergeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = appColors.surfaceElevated,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = Spacing.s12, end = Spacing.s4, top = Spacing.s4, bottom = Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.FolderOpen,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier.size(AppIconSize.s18),
            )
            Spacer(Modifier.width(AppSpacing.inlineGap))
            Text(
                text = stringResource(
                    R.string.home_folder_group_title_format,
                    title,
                    folderCount,
                ),
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(
                onClick = onMergeClick,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_merge_to_parent_format, mergeTargetName),
                    style = MaterialTheme.typography.labelMedium,
                    color = appColors.accent,
                )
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
internal fun EmptyHome(
    onImportClick: () -> Unit,
    actionModifier: Modifier = Modifier,
) {
    EmptyState(
        icon = AppIcons.FolderOpen,
        title = stringResource(R.string.home_empty_title),
        description = stringResource(R.string.home_empty_description),
        action = {
            AppPrimaryButton(
                text = stringResource(R.string.home_import_folder),
                onClick = onImportClick,
                leadingIcon = AppIcons.Add,
                modifier = actionModifier,
            )
        },
    )
}
