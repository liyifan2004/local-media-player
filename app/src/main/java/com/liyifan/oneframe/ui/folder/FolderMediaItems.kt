/*
[INPUT]: 依赖 Compose foundation（combinedClickable/clickable/border/background/形状）、Material3（Surface/Icon/IconButton/Text）、图标（FolderOpen/ChevronRight/Star/StarBorder/Check）、LocalLayoutDirection 与 LayoutDirection 判断 RTL、semantics（selected）、ui.res.stringResource 与 R.string 的 folder_* 字符串资源；依赖 ui.components（MediaThumbnail、DurationBadge、PlaybackProgressBar、HighlightedText）、ui.formatDuration、ui.theme（含 tabular）、data.MediaItemEntity、domain（FolderDirectoryNode、MediaType、MediaSortField、FolderListMetaPolicy、ImportSelectionPreviewPolicy）；焦点控件复用 ui.components 的 AppFocusIconButton、AppClickableSurface
[OUTPUT]: 导出内部 SubfolderGridTile、MediaGridTile、SubfolderListRow、MediaListRow（含可选 sortField 参数，默认 NAME）；文件内私有 SelectionMarker、FavoriteToggleButton、MediaMetaText、mediaMetaText、folderListMetaText
[POS]: ui/folder 的条目视觉层。子文件夹网格卡与列表行（子文件夹不参与多选）；媒体网格卡与列表行承载缩略图、时长角标、续播进度条、元信息、收藏星标（网格缩略图右上、列表行尾部）、长按多选与选中视觉（accent 描边 + Check 圆形标记、selected 语义），标题经 HighlightedText 按 highlightQuery 高亮命中片段（空串保持普通文本）。媒体列表行在现有副标题下按 sortField 经 folderListMetaText 追加排序依据小字，名称排序复用 FolderListMetaPolicy.nameMeta，其余标签词取自字符串资源并复用 FolderListMetaPolicy.formatAddedDate/progressPercent（传入 lastPlayedAt 识别自然播完归零为已看 100%）与 ImportSelectionPreviewPolicy.formatSelectionSize，观看状态徽标与列表进度元信息均按 MediaWatchStatusPolicy 与 lastPlayedAt 判定（非空且不与副标题重复时展示）；网格卡不展示排序依据。SubfolderListRow 的 ChevronRight 在 RTL 下用 scaleX 水平镜像。仅负责展示与手势回调，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.ui.components.AppClickableSurface
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FolderDirectoryNode
import com.liyifan.oneframe.domain.FolderListMetaPolicy
import com.liyifan.oneframe.domain.ImportSelectionPreviewPolicy
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaWatchStatusPolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.MediaTagChips
import com.liyifan.oneframe.ui.components.WatchStatusBadge
import com.liyifan.oneframe.ui.components.HighlightedText
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.theme.AppList

@Composable
internal fun SubfolderGridTile(
    subfolder: FolderDirectoryNode,
    onClick: () -> Unit,
) {
    AppClickableSurface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.s12)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(appColors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.FolderOpen,
                    contentDescription = null,
                    tint = appColors.textSecondary,
                    modifier = Modifier.size(AppIconSize.s22),
                )
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Text(
                text = subfolder.name,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = subfolderMetaText(
                    mediaCountText = stringResource(
                        R.string.folder_subfolder_grid_media_count_format,
                        subfolder.mediaCount,
                    ),
                    subfolderCount = subfolder.subfolderCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MediaGridTile(
    item: MediaItemEntity,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    highlightQuery: String = "",
    tags: List<TagSummary> = emptyList(),
    onEditTags: (() -> Unit)? = null,
) {
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val shape = MaterialTheme.shapes.small
    val clickLabel = stringResource(
        if (isSelectionMode) R.string.folder_action_select else R.string.folder_action_play,
    )
    val longClickLabel = if (!isSelectionMode) {
        stringResource(R.string.folder_action_enter_selection)
    } else {
        null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, appColors.accent, shape)
                } else {
                    Modifier
                },
            )
            .combinedClickable(
                onClickLabel = clickLabel,
                onLongClickLabel = longClickLabel,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .semantics { if (isSelectionMode) selected = isSelected },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(shape),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = shape,
            )
            if (isSelectionMode) {
                SelectionMarker(
                    isSelected = isSelected,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Spacing.s4),
                )
            } else {
                WatchStatusBadge(
                    positionMs = item.positionMs,
                    durationMs = item.durationMs,
                    lastPlayedAt = item.lastPlayedAt,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Spacing.s4),
                )
            }
            if (item.durationMs > 0L) {
                DurationBadge(
                    durationMs = item.durationMs,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s8),
                )
            }
            if (item.positionMs > 0L && item.durationMs > 0L) {
                PlaybackProgressBar(
                    progress = progress,
                    trackColor = Color.Black.copy(alpha = 0.4f),
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
            if (!isSelectionMode) {
                FavoriteToggleButton(
                    isFavorite = item.isFavorite,
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(Spacing.s4)
                        .background(
                            color = appColors.surface.copy(alpha = 0.85f),
                            shape = CircleShape,
                        ),
                )
            }
        }
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        HighlightedText(
            text = item.title,
            query = highlightQuery,
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            highlightColor = appColors.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.s4))
        MediaMetaText(item = item, progressTextColor = appColors.textSecondary)
        if (!isSelectionMode) {
            Spacer(Modifier.height(Spacing.s4))
            MediaTagChips(tags = tags, onEditTags = onEditTags)
        }
    }
}

@Composable
internal fun SubfolderListRow(
    subfolder: FolderDirectoryNode,
    onClick: () -> Unit,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.s8, vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(MaterialTheme.shapes.small)
                .background(appColors.surfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.FolderOpen,
                contentDescription = null,
                tint = appColors.textSecondary,
                modifier = Modifier.size(AppIconSize.s22),
            )
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = subfolder.name,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = subfolderMetaText(
                    mediaCountText = stringResource(
                        R.string.folder_subfolder_list_media_count_format,
                        subfolder.mediaCount,
                    ),
                    subfolderCount = subfolder.subfolderCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = appColors.textTertiary,
            modifier = Modifier
                .size(20.dp)
                .scale(scaleX = if (isRtl) -1f else 1f, scaleY = 1f),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MediaListRow(
    item: MediaItemEntity,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    highlightQuery: String = "",
    sortField: MediaSortField = MediaSortField.NAME,
    tags: List<TagSummary> = emptyList(),
    onEditTags: (() -> Unit)? = null,
) {
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val baseMetaText = mediaMetaText(item)
    val sortMetaText = folderListMetaText(
        sortField = sortField,
        sizeBytes = item.sizeBytes,
        addedAtMs = item.addedAt,
        positionMs = item.positionMs,
        durationMs = item.durationMs,
        relativePath = item.relativePath,
        fileName = item.fileName,
        lastPlayedAt = item.lastPlayedAt,
    )
    val shape = MaterialTheme.shapes.small
    val clickLabel = stringResource(
        if (isSelectionMode) R.string.folder_action_select else R.string.folder_action_play,
    )
    val longClickLabel = if (!isSelectionMode) {
        stringResource(R.string.folder_action_enter_selection)
    } else {
        null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isSelected) appColors.accentContainer else Color.Transparent, shape)
            .then(
                if (isSelected) {
                    Modifier.border(1.5.dp, appColors.accent, shape)
                } else {
                    Modifier
                },
            )
            .combinedClickable(
                onClickLabel = clickLabel,
                onLongClickLabel = longClickLabel,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .semantics { if (isSelectionMode) selected = isSelected }
            .padding(
                horizontal = AppList.rowPaddingHorizontal,
                vertical = AppList.rowPaddingVertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSelectionMode) {
            SelectionMarker(
                isSelected = isSelected,
                modifier = Modifier.padding(end = Spacing.s8),
            )
        }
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
                iconSize = 24.dp,
            )
            if (item.durationMs > 0L) {
                DurationBadge(
                    durationMs = item.durationMs,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s4),
                )
            }
            if (item.positionMs > 0L && item.durationMs > 0L) {
                PlaybackProgressBar(
                    progress = progress,
                    trackColor = Color.Black.copy(alpha = 0.4f),
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Column(modifier = Modifier.weight(1f)) {
            HighlightedText(
                text = item.title,
                query = highlightQuery,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                highlightColor = appColors.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            MediaMetaText(item = item, progressTextColor = appColors.textSecondary)
            Spacer(Modifier.height(Spacing.s4))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            ) {
                WatchStatusBadge(
                    positionMs = item.positionMs,
                    durationMs = item.durationMs,
                    lastPlayedAt = item.lastPlayedAt,
                )
                if (!isSelectionMode) {
                    MediaTagChips(tags = tags, onEditTags = onEditTags)
                }
            }
            if (sortMetaText.isNotBlank() && sortMetaText != baseMetaText) {
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = sortMetaText,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = appColors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!isSelectionMode) {
            FavoriteToggleButton(
                isFavorite = item.isFavorite,
                onClick = onToggleFavorite,
            )
        }
    }
}

@Composable
private fun SelectionMarker(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(
                if (isSelected) appColors.accent else appColors.surface.copy(alpha = 0.9f),
            )
            .border(
                width = 1.5.dp,
                color = if (isSelected) appColors.accent else appColors.textSecondary,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                tint = appColors.onAccent,
                modifier = Modifier.size(AppIconSize.s16),
            )
        }
    }
}

@Composable
private fun FavoriteToggleButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val favoriteDescription = stringResource(
        if (isFavorite) R.string.folder_favorite_remove else R.string.folder_favorite_add,
    )
    AppFocusIconButton(
        onClick = onClick,
        modifier = modifier.semantics { selected = isFavorite },
    ) {
        Icon(
            imageVector = if (isFavorite) AppIcons.Star else AppIcons.StarBorder,
            contentDescription = favoriteDescription,
            tint = if (isFavorite) appColors.accent else appColors.textTertiary,
        )
    }
}

@Composable
private fun subfolderMetaText(
    mediaCountText: String,
    subfolderCount: Int,
): String = if (subfolderCount > 0) {
    mediaCountText + stringResource(R.string.folder_subfolder_children_suffix, subfolderCount)
} else {
    mediaCountText
}

@Composable
private fun folderListMetaText(
    sortField: MediaSortField,
    sizeBytes: Long,
    addedAtMs: Long,
    positionMs: Long,
    durationMs: Long,
    relativePath: String,
    fileName: String,
    lastPlayedAt: Long?,
): String = when (sortField) {
    MediaSortField.NAME -> FolderListMetaPolicy.nameMeta(relativePath = relativePath, fileName = fileName)

    MediaSortField.ADDED_AT -> if (addedAtMs <= 0L) {
        stringResource(R.string.folder_list_meta_added_unknown)
    } else {
        stringResource(
            R.string.folder_list_meta_added_format,
            FolderListMetaPolicy.formatAddedDate(addedAtMs),
        )
    }

    MediaSortField.DURATION -> ""

    MediaSortField.SIZE -> stringResource(
        R.string.folder_list_meta_size_format,
        ImportSelectionPreviewPolicy.formatSelectionSize(sizeBytes),
    )

    MediaSortField.PROGRESS -> when {
        durationMs <= 0L -> ""
        MediaWatchStatusPolicy.isWatched(positionMs, durationMs, lastPlayedAt) ->
            stringResource(R.string.folder_list_meta_progress_format, 100)
        positionMs <= 0L -> stringResource(R.string.folder_list_meta_unwatched)
        else -> {
            val percent = FolderListMetaPolicy.progressPercent(positionMs, durationMs, lastPlayedAt)
            if (percent == null) {
                ""
            } else {
                stringResource(R.string.folder_list_meta_progress_format, percent)
            }
        }
    }
}

@Composable
private fun mediaMetaText(item: MediaItemEntity): String {
    val hasProgress = item.positionMs > 0L && item.durationMs > 0L
    return if (hasProgress) {
        stringResource(
            R.string.folder_media_meta_progress,
            formatDuration(item.positionMs),
            formatDuration(item.durationMs),
        )
    } else {
        val mediaTypeText = stringResource(
            if (item.mediaType == MediaType.VIDEO) {
                R.string.folder_media_type_video
            } else {
                R.string.folder_media_type_audio
            },
        )
        stringResource(
            R.string.folder_media_meta_duration,
            mediaTypeText,
            formatDuration(item.durationMs),
        )
    }
}

@Composable
private fun MediaMetaText(
    item: MediaItemEntity,
    progressTextColor: Color,
) {
    val hasProgress = item.positionMs > 0L && item.durationMs > 0L
    Text(
        text = mediaMetaText(item),
        style = MaterialTheme.typography.bodySmall.tabular(),
        color = if (hasProgress) progressTextColor else appColors.textTertiary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
