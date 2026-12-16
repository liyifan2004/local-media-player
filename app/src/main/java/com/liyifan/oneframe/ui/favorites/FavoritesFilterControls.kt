/*
[INPUT]: 依赖 Compose foundation（layout）、Material3（Box/DropdownMenu/DropdownMenuItem/HorizontalDivider/Icon/IconButton/MaterialTheme/Text）、图标（Check/Sort/PlayArrow/PlaylistPlay/Shuffle）、semantics（stateDescription）；依赖 ui.components.ChoiceChip、ui.theme（Spacing、appColors）、domain（MediaSortField、SortDirection、TagSummary）
[OUTPUT]: 导出 internal FavoritesTagFilterChip、FavoritesSortMenu、FavoritesPlayQueueMenu 与排序文案函数 sortFieldLabel、sortDirectionLabel、sortStateDescription
[POS]: ui/favorites 的标签筛选、排序与播放菜单控件层。FavoritesTagFilterChip 是 48dp 标签下拉芯片（选中显示「标签：名称」，菜单含全部标签与各标签媒体数、Check 高亮、无标签时隐藏）；FavoritesSortMenu 是 48dp 排序图标按钮与五字段加升降序 DropdownMenu（Check 高亮、48dp 项高、stateDescription 描述当前排序），文案与目录页和搜索页一致；FavoritesPlayQueueMenu 是顶栏 48dp 强调色 PlayArrow 入口与「播放全部」「随机播放」DropdownMenu（带当前可见数量 stateDescription，可见收藏为空时不渲染）；只接受状态与回调，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.ChoiceChip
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

internal fun sortStateDescription(field: MediaSortField, direction: SortDirection): String =
    "按${sortFieldLabel(field)}${sortDirectionLabel(direction)}"

@Composable
internal fun FavoritesTagFilterChip(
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
            shape = MaterialTheme.shapes.small,
        )
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = appColors.surfaceElevated,
        ) {
            FavoritesTagMenuOption(
                text = "全部标签",
                trailingText = null,
                selected = selectedTagId == null,
                onClick = {
                    menuExpanded = false
                    onTagFilterChange(null)
                },
            )
            tags.forEach { tag ->
                FavoritesTagMenuOption(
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
private fun FavoritesTagMenuOption(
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
internal fun FavoritesSortMenu(
    sortField: MediaSortField,
    sortDirection: SortDirection,
    onSortFieldChange: (MediaSortField) -> Unit,
    onSortDirectionChange: (SortDirection) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val description = sortStateDescription(sortField, sortDirection)
    Box {
        IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier
                .size(48.dp)
                .semantics { stateDescription = description },
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Sort,
                contentDescription = "排序方式",
                tint = appColors.textSecondary,
            )
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = appColors.surfaceElevated,
        ) {
            MediaSortField.entries.forEach { field ->
                FavoritesSortMenuOption(
                    text = sortFieldLabel(field),
                    selected = sortField == field,
                    onClick = {
                        menuExpanded = false
                        onSortFieldChange(field)
                    },
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = Spacing.s4),
                color = appColors.borderSubtle,
            )
            SortDirection.entries.forEach { direction ->
                FavoritesSortMenuOption(
                    text = sortDirectionLabel(direction),
                    selected = sortDirection == direction,
                    onClick = {
                        menuExpanded = false
                        onSortDirectionChange(direction)
                    },
                )
            }
        }
    }
}

@Composable
private fun FavoritesSortMenuOption(
    text: String,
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
                )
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
internal fun FavoritesPlayQueueMenu(
    mediaCount: Int,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
) {
    if (mediaCount <= 0) return
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier
                .size(48.dp)
                .semantics {
                    stateDescription = "当前可见 $mediaCount 个收藏，可全部播放或随机播放"
                },
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "播放全部或随机播放",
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
                    .semantics { stateDescription = "按当前排序顺序播放全部 $mediaCount 个收藏" },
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
                    .semantics { stateDescription = "打乱后播放全部 $mediaCount 个收藏" },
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
        }
    }
}
