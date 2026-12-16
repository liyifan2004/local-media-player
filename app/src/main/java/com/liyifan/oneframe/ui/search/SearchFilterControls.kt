/*
[INPUT]: 依赖 Compose foundation（horizontalScroll/rememberScrollState/布局）、Material3（DropdownMenu/DropdownMenuItem/Icon/Text）、图标 Check、semantics（stateDescription）、ui.components.ChoiceChip、ui.theme、domain（MediaSearchFilter、TagSummary）
[OUTPUT]: 导出内部 FilterChips 横向筛选行、MediaSearchFilter.label 中文标签与文件内私有 TagFilterChip、TagFilterMenuOption
[POS]: ui/search 的筛选控件层。FilterChips 渲染类型单选芯片、仅收藏开关芯片与标签下拉入口，标签芯片显示「标签：名称」并含 48dp 触达与语义描述，无标签时隐藏标签入口，只接受状态与回调，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import com.liyifan.oneframe.domain.MediaSearchFilter
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

internal val MediaSearchFilter.label: String
    get() = when (this) {
        MediaSearchFilter.ALL -> "全部"
        MediaSearchFilter.VIDEO -> "视频"
        MediaSearchFilter.AUDIO -> "音频"
        MediaSearchFilter.UNFINISHED -> "未看完"
        MediaSearchFilter.FAVORITES -> "仅收藏"
    }

@Composable
internal fun FilterChips(
    selected: MediaSearchFilter,
    favoritesOnly: Boolean,
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onSelect: (MediaSearchFilter) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onTagFilterChange: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MediaSearchFilter.entries
            .filter { filter -> filter != MediaSearchFilter.FAVORITES }
            .forEach { filter ->
                ChoiceChip(
                    text = filter.label,
                    selected = filter == selected,
                    onClick = { onSelect(filter) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.small,
                )
            }
        ChoiceChip(
            text = "仅收藏",
            selected = favoritesOnly,
            onClick = onToggleFavoritesOnly,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics {
                    stateDescription = if (favoritesOnly) {
                        "仅收藏已开启，点按关闭"
                    } else {
                        "仅收藏未开启，点按开启"
                    }
                },
            shape = MaterialTheme.shapes.small,
        )
        if (tags.isNotEmpty() || selectedTagId != null) {
            TagFilterChip(
                tags = tags,
                selectedTagId = selectedTagId,
                onTagFilterChange = onTagFilterChange,
            )
        }
    }
}

@Composable
private fun TagFilterChip(
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onTagFilterChange: (Long?) -> Unit,
) {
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
