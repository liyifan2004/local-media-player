/*
[INPUT]: 依赖 Compose foundation（Arrangement、Row、layout、LocalIndication、toggleable）、Material3（Icon/MaterialTheme/Text、LocalContentColor）、runtime（Composable、CompositionLocalProvider、getValue、mutableStateOf、remember、setValue）、ui.focus.FocusRequester/focusRequester、semantics（Role、stateDescription、semantics）、ui.res.stringResource/pluralStringResource、domain.TagSummary、ui.theme（AppComponentTokens、AppIcons、AppIconSize、Spacing、appColors、rememberAppFocusIndicationForShape、tabular）、同包 AppDropdownMenu 与 ChoiceChip（appChipColors/appChipContainer/shouldShowChipSelectedMark）
[OUTPUT]: 导出共享 FilterToggleChip（开关型筛选芯片，enabled 参数与禁用态、toggleable Role.Switch、经 appChipColors/appChipContainer 与 ChoiceChip 共用 tonal 选中态与 48dp 触达，启用且选中时显示左侧 AppIconSize.s14 AppIcons.Check 勾选图标并收窄水平内边距）与 TagFilterChip（标签下拉筛选芯片，Role.Button，stateDescription 操作提示、全部标签与媒体数复数且计数使用 tabular() 等宽数字、FocusRequester 归还、48dp 触达）
[POS]: ui/components 的跨页面筛选芯片共享组件。搜索/历史/收藏/目录页/队列弹层复用；开关芯片视觉完全委托 ChoiceChip 的 appChipColors 与 appChipContainer（accentContainer 选中底、onAccentContainer 文字、accent 描边、左侧 Check 勾选非颜色线索，禁用态不显示勾选），保留 toggleable 语义与焦点环；TagFilterChip 以 Role.Button 调用 ChoiceChip，只暴露点击动作与 stateDescription 提示，不带已选中/未选中语义；只持有菜单展开与焦点请求等局部 UI 状态，不持有业务状态；文案取自 strings_components 的 components_filter_* 资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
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
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tabular

/** 开关型筛选芯片：容器与配色委托 ChoiceChip 的 appChipColors/appChipContainer，语义为 Role.Switch，支持 enabled 禁用态。 */
@Composable
fun FilterToggleChip(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
    expand: Boolean = false,
    role: Role = Role.Switch,
    enabled: Boolean = true,
) {
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = shape,
        drawPressOverlay = true,
    )
    val contentColor = appChipColors(selected = checked, enabled = enabled).content
    val showSelectedMark = shouldShowChipSelectedMark(selected = checked, enabled = enabled)
    val horizontalPadding = if (showSelectedMark) Spacing.s8 else Spacing.s16
    CompositionLocalProvider(
        LocalIndication provides focusIndication,
        LocalContentColor provides contentColor,
    ) {
        Box(
            modifier = modifier
                .appChipContainer(selected = checked, enabled = enabled, shape = shape)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = role,
                    onValueChange = onCheckedChange,
                )
                .then(if (expand) Modifier.fillMaxWidth() else Modifier)
                .widthIn(min = AppComponentTokens.ChipMinWidth)
                .heightIn(min = AppComponentTokens.ChipMinHeight)
                .padding(horizontal = horizontalPadding, vertical = Spacing.s8),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (showSelectedMark) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(AppIconSize.s14),
                    )
                    Spacer(Modifier.width(Spacing.s4))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
    AppDropdownMenuItem(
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
                        style = MaterialTheme.typography.bodySmall.tabular(),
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
