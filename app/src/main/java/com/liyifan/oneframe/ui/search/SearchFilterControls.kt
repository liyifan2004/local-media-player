/*
[INPUT]: 依赖 Compose foundation（FlowRow/布局/selectableGroup）、Material3（DropdownMenuItem/Icon/Text/MaterialTheme）、图标 AppIcons.Check、semantics（Role/stateDescription）、ui.focus（FocusRequester/focusRequester）、runtime（LaunchedEffect）、ui.res.stringResource 与 R.string 搜索筛选资源、ui.components（ChoiceChip、AppDropdownMenu）、ui.theme、domain（MediaSearchFilter、TagSummary）
[OUTPUT]: 导出内部 FilterChips 横向筛选行、mediaSearchFilterLabel 可组合标签映射与文件内私有 TagFilterChip、TagFilterMenuOption
[POS]: ui/search 的筛选控件层。FilterChips 以 FlowRow 换行渲染标签下拉入口（固定行首）＋类型单选芯片（内层 selectableGroup 单选组）＋收藏开关芯片（toggleable Role.Switch，不重复 stateDescription），避免窄屏裁切；全部芯片 48dp 最小触达，标签芯片为 Role.Button，显示「标签：名称」，stateDescription 仅保留「点按打开标签菜单」操作提示，无标签时隐藏标签入口，经 AppDropdownMenu returnFocusRequester 在菜单关闭后归还触发芯片焦点；只接受状态与回调，不持有业务状态；全部用户可见文案取自字符串资源（values 默认中文、values-en 英文）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.MediaSearchFilter
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.AppComponentTokens

@Composable
internal fun mediaSearchFilterLabel(filter: MediaSearchFilter): String = when (filter) {
    MediaSearchFilter.ALL -> stringResource(R.string.search_filter_all)
    MediaSearchFilter.VIDEO -> stringResource(R.string.search_filter_video)
    MediaSearchFilter.AUDIO -> stringResource(R.string.search_filter_audio)
    MediaSearchFilter.UNFINISHED -> stringResource(R.string.search_filter_unfinished)
    MediaSearchFilter.FAVORITES -> stringResource(R.string.search_filter_favorites)
}

@OptIn(ExperimentalLayoutApi::class)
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
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        if (tags.isNotEmpty() || selectedTagId != null) {
            TagFilterChip(
                tags = tags,
                selectedTagId = selectedTagId,
                onTagFilterChange = onTagFilterChange,
            )
        }
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(Spacing.s4),
        ) {
            MediaSearchFilter.entries
                .filter { filter -> filter != MediaSearchFilter.FAVORITES }
                .forEach { filter ->
                    ChoiceChip(
                        text = mediaSearchFilterLabel(filter),
                        selected = filter == selected,
                        onClick = { onSelect(filter) },
                        modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                        shape = MaterialTheme.shapes.small,
                    )
                }
        }
        FavoritesToggleChip(
            label = stringResource(R.string.search_filter_favorites),
            checked = favoritesOnly,
            onCheckedChange = { onToggleFavoritesOnly() },
        )
    }
}

@Composable
private fun FavoritesToggleChip(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (checked) appColors.accent else appColors.surfaceElevated)
            .then(
                if (checked) {
                    Modifier
                } else {
                    Modifier.border(AppComponentTokens.CardBorderWidth, appColors.controlBorder, shape)
                },
            )
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .widthIn(min = AppComponentTokens.ChipMinWidth)
            .heightIn(min = AppComponentTokens.ChipMinHeight)
            .padding(horizontal = Spacing.s16, vertical = Spacing.s8),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
            color = if (checked) appColors.onAccent else appColors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TagFilterChip(
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onTagFilterChange: (Long?) -> Unit,
) {
    val selectedTag = tags.firstOrNull { tag -> tag.id == selectedTagId }
    val selectedTagName = selectedTag?.name
    val chipText = if (selectedTagName != null) {
        stringResource(R.string.search_tag_chip_format, selectedTagName)
    } else {
        stringResource(R.string.search_tag_chip_empty)
    }
    val stateDescriptionText = stringResource(R.string.search_tag_state_hint)
    var menuExpanded by remember { mutableStateOf(false) }
    val triggerFocusRequester = remember { FocusRequester() }
    Box {
        ChoiceChip(
            text = chipText,
            selected = selectedTag != null,
            onClick = { menuExpanded = true },
            role = Role.Button,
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
            returnFocusRequester = triggerFocusRequester,
        ) {
            TagFilterMenuOption(
                text = stringResource(R.string.search_all_tags),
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
                    trailingText = pluralStringResource(
                        R.plurals.search_tag_media_count_format,
                        tag.mediaCount,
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
private fun TagFilterMenuOption(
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
                        contentDescription = stringResource(R.string.search_selected),
                        tint = appColors.accent,
                        modifier = Modifier.size(AppIconSize.s18),
                    )
                }
            }
        },
        onClick = onClick,
    )
}
