/*
[INPUT]: 依赖 Compose foundation（horizontalScroll/rememberScrollState/background/布局）、Material3（AlertDialog/DropdownMenuItem/IconButton/TextButton/Text/Icon）、图标（Check/DeleteOutline/Sell/Star/StarBorder）、semantics（paneTitle/liveRegion/stateDescription）、FontWeight；依赖 ui.components（ChoiceChip、AppPrimaryButton）、ui.theme、domain（MediaSortField、SortDirection、PlaybackFilter、MediaTypeFilter、MediaSelectionSummary）
[OUTPUT]: 导出内部 sortFieldLabel、sortDirectionLabel、SortMenuOption、FilterChipsRow、SelectionActionBar、RemoveSelectedMediaDialog；文件内私有 playbackFilterLabel、mediaTypeFilterLabel
[POS]: ui/folder 的页头与批量操作控件层。排序菜单项、横向滚动筛选芯片行（观看状态/媒体类型/仅收藏）、多选批量操作栏（全选切换、按选中项收藏状态切换的收藏操作、位于收藏与移除之间的 48dp 标签入口与错误色移除入口）与移除所选媒体确认弹窗，只接受状态与回调，不持有业务状态。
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
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.domain.MediaSelectionSummary
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaTypeFilter
import com.liyifan.oneframe.domain.PlaybackFilter
import com.liyifan.oneframe.domain.SortDirection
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
internal fun FilterChipsRow(
    playbackFilter: PlaybackFilter,
    mediaTypeFilter: MediaTypeFilter,
    onlyFavorites: Boolean,
    onPlaybackFilterChange: (PlaybackFilter) -> Unit,
    onMediaTypeFilterChange: (MediaTypeFilter) -> Unit,
    onOnlyFavoritesChange: (Boolean) -> Unit,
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
    }
}

@Composable
internal fun SelectionActionBar(
    summary: MediaSelectionSummary,
    desiredFavorite: Boolean?,
    onToggleSelectAll: () -> Unit,
    onSetFavorite: (Boolean) -> Unit,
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
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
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
        Spacer(Modifier.weight(1f))
        if (desiredFavorite != null) {
            AppPrimaryButton(
                text = if (desiredFavorite) "收藏所选" else "取消收藏所选",
                leadingIcon = if (desiredFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                onClick = { onSetFavorite(desiredFavorite) },
            )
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
