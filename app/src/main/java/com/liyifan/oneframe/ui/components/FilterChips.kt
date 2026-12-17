/*
[INPUT]: 依赖 Compose foundation（background/border/clip、layout、LocalIndication）、Material3（DropdownMenuItem/Icon/MaterialTheme/Text）、runtime（Composable、CompositionLocalProvider、getValue、mutableStateOf、remember、setValue）、ui.focus.FocusRequester/focusRequester、semantics（Role、stateDescription、semantics）、ui.res.stringResource/pluralStringResource、domain.TagSummary、ui.theme（AppComponentTokens、AppIcons、AppIconSize、Spacing、appColors、controlBorder、rememberAppFocusIndicationForShape）、同包 AppDropdownMenu 与 ChoiceChip
[OUTPUT]: 导出共享 FilterToggleChip（开关型筛选芯片，toggleable Role.Switch，与 ChoiceChip 同视觉与 48dp 触达）与 TagFilterChip（标签下拉筛选芯片，Role.Button，stateDescription 操作提示、全部标签与媒体数复数、FocusRequester 归还、48dp 触达）
[POS]: ui/components 的跨页面筛选芯片共享组件。搜索/历史/收藏/目录页可迁移以消除重复私有实现；只持有菜单展开与焦点请求等局部 UI 状态，不持有业务状态；文案取自 strings_components 的 components_filter_* 资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape

/** 开关型筛选芯片：视觉与 ChoiceChip 一致，语义为 Role.Switch（供收藏筛选等 toggleable 入口迁移复用）。 */
@Composable
fun FilterToggleChip(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
    expand: Boolean = false,
    role: Role = Role.Switch,
) {
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = shape,
        drawPressOverlay = true,
    )
    CompositionLocalProvider(LocalIndication provides focusIndication) {
        Box(
            modifier = modifier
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
                    role = role,
                    onValueChange = onCheckedChange,
                )
                .then(if (expand) Modifier.fillMaxWidth() else Modifier)
                .widthIn(min = AppComponentTokens.ChipMinWidth)
                .heightIn(min = AppComponentTokens.ChipMinHeight)
                .padding(horizontal = Spacing.s16, vertical = Spacing.s8),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (checked) appColors.onAccent else appColors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 标签下拉筛选芯片：选中态显示「标签：名称」，菜单含全部标签与各标签媒体数，关闭后归还焦点。 */
@Composable
fun TagFilterChip(
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onTagFilterChange: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedTag = tags.firstOrNull { tag -> tag.id == selectedTagId }
    val chipText = if (selectedTag != null) {
        stringResource(R.string.components_filter_tag_label_selected, selectedTag.name)
    } else {
        stringResource(R.string.components_filter_tag_label)
    }
    val stateDescriptionText = stringResource(R.string.components_filter_tag_state_hint)
    val selectedDescription = stringResource(R.string.components_filter_selected)
    var menuExpanded by remember { mutableStateOf(false) }
    val triggerFocusRequester = remember { FocusRequester() }
    Box(modifier = modifier) {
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
                text = stringResource(R.string.components_filter_all_tags),
                trailingText = null,
                selected = selectedTagId == null,
                selectedDescription = selectedDescription,
                onClick = {
                    menuExpanded = false
                    onTagFilterChange(null)
                },
            )
            tags.forEach { tag ->
                TagFilterMenuOption(
                    text = tag.name,
                    trailingText = pluralStringResource(
                        R.plurals.components_filter_tag_media_count,
                        tag.mediaCount,
                        tag.mediaCount,
                    ),
                    selected = tag.id == selectedTagId,
                    selectedDescription = selectedDescription,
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
    selectedDescription: String,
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
                        contentDescription = selectedDescription,
                        tint = appColors.accent,
                        modifier = Modifier.size(AppIconSize.s18),
                    )
                }
            }
        },
        onClick = onClick,
    )
}
