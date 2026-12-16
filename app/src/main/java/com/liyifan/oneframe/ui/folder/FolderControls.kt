/*
[INPUT]: 依赖 Compose foundation（horizontalScroll/rememberScrollState/background/布局）、Material3（AlertDialog/DropdownMenu/DropdownMenuItem/IconButton/TextButton/Text/Icon）、图标（Check/DeleteOutline/Edit/FileDownload/FileUpload/PlayArrow/PlaylistPlay/Sell/Shuffle/Star/StarBorder）、semantics（paneTitle/liveRegion/stateDescription）、FontWeight、TextOverflow；依赖 ui.components（ChoiceChip、AppPrimaryButton）、ui.theme、domain（MediaSortField、SortDirection、PlaybackFilter、MediaTypeFilter、MediaSelectionSummary、TagSummary）
[OUTPUT]: 导出内部 sortFieldLabel、sortDirectionLabel、SortMenuOption、PlayQueueMenu、FilterChipsRow、SelectionActionBar、RemoveSelectedMediaDialog；文件内私有 playbackFilterLabel、mediaTypeFilterLabel、TagFilterChip、TagFilterMenuOption
[POS]: ui/folder 的页头与批量操作控件层。排序菜单项、顶栏 48dp 强调色 PlayArrow 播放入口 PlayQueueMenu（当前可见媒体非空时显示，下拉菜单提供 48dp 的「播放全部」「随机播放」「导出 M3U 播放列表」与「导入 M3U 播放列表」，导出项在导出进行中禁用、导入项在导入进行中禁用并附语义描述）、横向滚动筛选芯片行（观看状态/媒体类型/仅收藏/标签筛选入口与下拉菜单，标签芯片显示「标签：名称」并含 48dp 触达与语义描述）、多选批量操作栏（全选切换、固定「全选」按钮与可横向滚动操作区防窄屏裁剪、按选中项收藏状态切换的收藏操作、仅选中单个媒体时显示的 48dp 编辑标题入口、位于收藏与移除之间的 48dp 标签入口与错误色移除入口）与移除所选媒体确认弹窗，只接受状态与回调，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.domain.MediaSelectionSummary
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaTypeFilter
import com.liyifan.oneframe.domain.PlaybackFilter
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

internal fun sortFieldLabel(field: MediaSortField): String = when (field) {
    MediaSortField.NAME -> "名称"
    MediaSortField.ADDED_AT -> "添加时间"
    MediaSortField.DURATION -> "时长"
    MediaSortField.SIZE -> "文件大小"
    MediaSortField.PROGRESS -> "观看进度"
}

internal fun sortDirectionLabel(direction: SortDirection): String = when (direction) {
    SortDirection.ASC -> "升序"
    SortDirection.DESC -> "降序"
}

private fun playbackFilterLabel(filter: PlaybackFilter): String = when (filter) {
    PlaybackFilter.ALL -> "全部"
    PlaybackFilter.UNWATCHED -> "未观看"
    PlaybackFilter.IN_PROGRESS -> "观看中"
    PlaybackFilter.WATCHED -> "已看完"
}

private fun mediaTypeFilterLabel(filter: MediaTypeFilter): String = when (filter) {
    MediaTypeFilter.ALL -> "全部"
    MediaTypeFilter.VIDEO -> "视频"
    MediaTypeFilter.AUDIO -> "音频"
}

@Composable
internal fun SortMenuOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) appColors.accent else appColors.textPrimary,
            )
        },
        leadingIcon = {
            Box(
                modifier = Modifier.size(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "已选中",
                        tint = appColors.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        onClick = onClick,
    )
}

@Composable
private fun TagFilterMenuOption(
    text: String,
    trailingText: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        modifier = Modifier.heightIn(min = 48.dp),
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) appColors.accent else appColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (trailingText != null) {
                    Spacer(Modifier.width(Spacing.s8))
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textTertiary,
                    )
                }
            }
        },
        leadingIcon = {
            Box(
                modifier = Modifier.size(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "已选中",
                        tint = appColors.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        onClick = onClick,
    )
}

@Composable
private fun TagFilterChip(
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onTagFilterChange: (Long?) -> Unit,
) {
    if (tags.isEmpty() && selectedTagId == null) return
    val selectedTag = tags.firstOrNull { tag -> tag.id == selectedTagId }
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        ChoiceChip(
            text = selectedTag?.let { tag -> "标签：${tag.name}" } ?: "标签",
            selected = selectedTag != null,
            onClick = { menuExpanded = true },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics {
                    stateDescription = if (selectedTag != null) {
                        "当前标签筛选：${selectedTag.name}，点按切换或清除"
                    } else {
                        "未选择标签筛选，点按选择标签"
                    }
                },
        )
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = appColors.surfaceElevated,
        ) {
            TagFilterMenuOption(
                text = "全部标签",
                trailingText = null,
                selected = selectedTagId == null,
                onClick = {
                    menuExpanded = false
                    onTagFilterChange(null)
                },
            )
            tags.forEach { tag ->
                TagFilterMenuOption(
                    text = tag.name,
                    trailingText = "${tag.mediaCount} 个",
                    selected = tag.id == selectedTagId,
                    onClick = {
                        menuExpanded = false
                        onTagFilterChange(tag.id)
                    },
                )
            }
        }
    }
}

@Composable
internal fun FilterChipsRow(
    playbackFilter: PlaybackFilter,
    mediaTypeFilter: MediaTypeFilter,
    onlyFavorites: Boolean,
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onPlaybackFilterChange: (PlaybackFilter) -> Unit,
    onMediaTypeFilterChange: (MediaTypeFilter) -> Unit,
    onOnlyFavoritesChange: (Boolean) -> Unit,
    onTagFilterChange: (Long?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                bottom = Spacing.s8,
            ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "观看",
            style = MaterialTheme.typography.labelMedium,
            color = appColors.textTertiary,
        )
        PlaybackFilter.entries.forEach { filter ->
            ChoiceChip(
                text = playbackFilterLabel(filter),
                selected = playbackFilter == filter,
                onClick = { onPlaybackFilterChange(filter) },
            )
        }
        Box(
            modifier = Modifier
                .padding(horizontal = Spacing.s4)
                .width(1.dp)
                .height(20.dp)
                .background(appColors.borderSubtle),
        )
        Text(
            text = "类型",
            style = MaterialTheme.typography.labelMedium,
            color = appColors.textTertiary,
        )
        MediaTypeFilter.entries.forEach { filter ->
            ChoiceChip(
                text = mediaTypeFilterLabel(filter),
                selected = mediaTypeFilter == filter,
                onClick = { onMediaTypeFilterChange(filter) },
            )
        }
        Box(
            modifier = Modifier
                .padding(horizontal = Spacing.s4)
                .width(1.dp)
                .height(20.dp)
                .background(appColors.borderSubtle),
        )
        ChoiceChip(
            text = "收藏",
            selected = onlyFavorites,
            onClick = { onOnlyFavoritesChange(!onlyFavorites) },
        )
        if (tags.isNotEmpty() || selectedTagId != null) {
            Box(
                modifier = Modifier
                    .padding(horizontal = Spacing.s4)
                    .width(1.dp)
                    .height(20.dp)
                    .background(appColors.borderSubtle),
            )
            TagFilterChip(
                tags = tags,
                selectedTagId = selectedTagId,
                onTagFilterChange = onTagFilterChange,
            )
        }
    }
}

@Composable
internal fun PlayQueueMenu(
    mediaCount: Int,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onExportPlaylist: () -> Unit,
    onImportPlaylist: () -> Unit,
    exportInProgress: Boolean = false,
    importInProgress: Boolean = false,
) {
    if (mediaCount <= 0) return
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier
                .size(48.dp)
                .semantics {
                    stateDescription = "当前可见 $mediaCount 个媒体，可全部播放、随机播放、导出或导入播放列表"
                },
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "播放与播放列表操作",
                tint = appColors.accent,
            )
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = appColors.surfaceElevated,
        ) {
            DropdownMenuItem(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { stateDescription = "按当前排序顺序播放全部 $mediaCount 个媒体" },
                text = {
                    Text(
                        text = "播放全部",
                        style = MaterialTheme.typography.bodyMedium,
                        color = appColors.textPrimary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        contentDescription = null,
                        tint = appColors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onPlayAll()
                },
            )
            DropdownMenuItem(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { stateDescription = "打乱后播放全部 $mediaCount 个媒体" },
                text = {
                    Text(
                        text = "随机播放",
                        style = MaterialTheme.typography.bodyMedium,
                        color = appColors.textPrimary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        tint = appColors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onShuffleAll()
                },
            )
            DropdownMenuItem(
                enabled = !exportInProgress,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics {
                        stateDescription = if (exportInProgress) {
                            "正在导出播放列表"
                        } else {
                            "将当前可见 $mediaCount 个媒体导出为 M3U 播放列表文件"
                        }
                    },
                text = {
                    Text(
                        text = "导出 M3U 播放列表",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (exportInProgress) appColors.textTertiary else appColors.textPrimary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.FileDownload,
                        contentDescription = null,
                        tint = if (exportInProgress) appColors.textTertiary else appColors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onExportPlaylist()
                },
            )
            DropdownMenuItem(
                enabled = !importInProgress,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics {
                        stateDescription = if (importInProgress) {
                            "正在导入播放列表"
                        } else {
                            "从 M3U 或 M3U8 播放列表文件匹配当前文件夹媒体并播放"
                        }
                    },
                text = {
                    Text(
                        text = "导入 M3U 播放列表",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (importInProgress) appColors.textTertiary else appColors.textPrimary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = null,
                        tint = if (importInProgress) appColors.textTertiary else appColors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onImportPlaylist()
                },
            )
        }
    }
}

@Composable
internal fun SelectionActionBar(
    summary: MediaSelectionSummary,
    desiredFavorite: Boolean?,
    onToggleSelectAll: () -> Unit,
    onSetFavorite: (Boolean) -> Unit,
    onRequestRename: () -> Unit,
    onRequestTags: () -> Unit,
    onRequestRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                bottom = Spacing.s8,
            )
            .semantics { paneTitle = "批量操作" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onToggleSelectAll,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = if (summary.allSelected) "取消全选" else "全选",
                style = MaterialTheme.typography.labelLarge,
                color = appColors.accent,
            )
        }
        Spacer(Modifier.width(AppSpacing.controlGap))
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (desiredFavorite != null) {
                AppPrimaryButton(
                    text = if (desiredFavorite) "收藏所选" else "取消收藏所选",
                    leadingIcon = if (desiredFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    onClick = { onSetFavorite(desiredFavorite) },
                )
            }
            if (summary.selectedCount == 1) {
                IconButton(
                    onClick = onRequestRename,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics {
                            stateDescription = "编辑所选媒体的显示标题"
                        },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "编辑标题",
                        tint = appColors.textPrimary,
                    )
                }
            }
            IconButton(
                onClick = onRequestTags,
                enabled = summary.selectedCount > 0,
                modifier = Modifier.semantics {
                    stateDescription = "为所选 ${summary.selectedCount} 项管理标签"
                },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sell,
                    contentDescription = "标签",
                    tint = if (summary.selectedCount > 0) appColors.textPrimary else appColors.textTertiary,
                )
            }
            IconButton(
                onClick = onRequestRemove,
                enabled = summary.selectedCount > 0,
                modifier = Modifier.semantics {
                    stateDescription = "从媒体库移除所选 ${summary.selectedCount} 项"
                },
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "移除",
                    tint = if (summary.selectedCount > 0) appColors.error else appColors.textTertiary,
                )
            }
        }
    }
}

@Composable
internal fun RemoveSelectedMediaDialog(
    selectedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = "移除所选媒体？",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        text = {
            Text(
                text = "仅从应用媒体库移除所选 $selectedCount 项，不会删除设备上的原始文件。",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.semantics {
                    stateDescription = "从媒体库移除所选 $selectedCount 项，保留设备原始文件"
                },
            ) {
                Text("移除", color = appColors.error, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = appColors.textSecondary)
            }
        },
    )
}
