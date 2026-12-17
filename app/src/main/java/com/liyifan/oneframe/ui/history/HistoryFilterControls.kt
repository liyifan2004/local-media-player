/*
[INPUT]: 依赖 Compose foundation（horizontalScroll/rememberScrollState/布局/selectableGroup）、Material3（DropdownMenu/DropdownMenuItem/Icon/Text/MaterialTheme）、图标 AppIcons.Check、semantics.stateDescription、ui.focus（FocusRequester/focusRequester）、runtime（LaunchedEffect）、ui.res.stringResource 与 R.string 的 history_* 字符串资源；依赖 ui.components.ChoiceChip、ui.theme（AppSpacing、Spacing、appColors）、domain（HistoryFilter、TagSummary）
[OUTPUT]: 导出内部可组合 HistoryFilterChips、historyFilterLabel 与文件内私有 HistoryTagFilterChip、HistoryTagMenuOption
[POS]: ui/history 的筛选控件层。HistoryFilterChips 渲染横向滚动的标签下拉入口（固定行首）与类型单选芯片（全部/视频/音频/收藏/未看完，内层 selectableGroup 单选组、48dp 最小触达）；标签芯片显示「标签」或「标签：名称」并含 48dp 触达与语义描述，菜单含全部标签与各标签媒体数、Check 高亮、48dp 项高，关闭后把焦点归还触发芯片；无标签且未选中标签时隐藏入口；全部用户可见文案取自 strings_history 中英资源，只接受状态与回调，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.HistoryFilter
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.AppComponentTokens

@Composable
internal fun historyFilterLabel(filter: HistoryFilter): String = stringResource(
    when (filter) {
        HistoryFilter.ALL -> R.string.history_filter_all
        HistoryFilter.VIDEO -> R.string.history_filter_video
        HistoryFilter.AUDIO -> R.string.history_filter_audio
        HistoryFilter.FAVORITE -> R.string.history_filter_favorite
        HistoryFilter.UNFINISHED -> R.string.history_filter_unfinished
    },
)

@Composable
internal fun HistoryFilterChips(
    selected: HistoryFilter,
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onSelect: (HistoryFilter) -> Unit,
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
        if (tags.isNotEmpty() || selectedTagId != null) {
            HistoryTagFilterChip(
                tags = tags,
                selectedTagId = selectedTagId,
                onTagFilterChange = onTagFilterChange,
            )
        }
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HistoryFilter.entries.forEach { filter ->
                ChoiceChip(
                    text = historyFilterLabel(filter),
                    selected = filter == selected,
                    onClick = { onSelect(filter) },
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                    shape = MaterialTheme.shapes.small,
                )
            }
        }
    }
}

@Composable
private fun HistoryTagFilterChip(
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onTagFilterChange: (Long?) -> Unit,
) {
    val selectedTag = tags.firstOrNull { tag -> tag.id == selectedTagId }
    val chipText = if (selectedTag != null) {
        stringResource(R.string.history_tag_filter_selected_format, selectedTag.name)
    } else {
        stringResource(R.string.history_tag_filter_label)
    }
    val stateDescriptionText = if (selectedTag != null) {
        stringResource(R.string.history_tag_state_selected, selectedTag.name)
    } else {
        stringResource(R.string.history_tag_state_unselected)
    }
    var menuExpanded by remember { mutableStateOf(false) }
    var openedOnce by remember { mutableStateOf(false) }
    val triggerFocusRequester = remember { FocusRequester() }
    LaunchedEffect(menuExpanded) {
        if (menuExpanded) {
            openedOnce = true
        } else if (openedOnce) {
            runCatching { triggerFocusRequester.requestFocus() }
        }
    }
    Box {
        ChoiceChip(
            text = chipText,
            selected = selectedTag != null,
            onClick = { menuExpanded = true },
            modifier = Modifier
                .heightIn(min = AppComponentTokens.TouchTarget)
                .focusRequester(triggerFocusRequester)
                .semantics {
                    stateDescription = stateDescriptionText
                },
            shape = MaterialTheme.shapes.small,
        )
        AppDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            HistoryTagMenuOption(
                text = stringResource(R.string.history_tag_all),
                trailingText = null,
                selected = selectedTagId == null,
                onClick = {
                    menuExpanded = false
                    onTagFilterChange(null)
                },
            )
            tags.forEach { tag ->
                HistoryTagMenuOption(
                    text = tag.name,
                    trailingText = stringResource(
                        R.string.history_tag_media_count_format,
                        tag.mediaCount,
                    ),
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
private fun HistoryTagMenuOption(
    text: String,
    trailingText: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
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
                modifier = Modifier.size(AppIconSize.s20),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = stringResource(R.string.history_tag_selected),
                        tint = appColors.accent,
                        modifier = Modifier.size(AppIconSize.s18),
                    )
                }
            }
        },
        onClick = onClick,
    )
}
