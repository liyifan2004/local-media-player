/*
[INPUT]: 依赖 Compose foundation 的 background、border、clickable、interaction.MutableInteractionSource、selectable、layout（Arrangement/Row/Spacer/width/size）、shape、semantics.Role、LocalIndication；依赖 material3（Icon、Text、LocalContentColor、MaterialTheme）；依赖 runtime（Composable、CompositionLocalProvider、remember）；依赖 ui.theme（AppComponentTokens、AppIconSize、AppIcons、Spacing、appColors、controlBorder、rememberAppFocusIndicationForShape）
[OUTPUT]: 导出 ChoiceChip 文本简写与内容槽两个重载、internal chipUsesSelectableSemantics(role) 纯规则（仅 RadioButton/Checkbox 等选择角色启用 selectable；Role.Button 改用仅触发点击的 clickable）、internal ChipVisualState 与 resolveChipVisualState(selected, enabled) 纯规则、internal shouldShowChipSelectedMark(selected, enabled) 纯规则、internal AppChipColors 与 appChipColors(selected, enabled) 共享配色规则、internal Modifier.appChipContainer(selected, enabled, shape) 共享容器绘制（tonal 已选态 accentContainer 底 + onAccentContainer 文字 + accent 1dp 描边与左侧 AppIconSize.s14 AppIcons.Check 勾选图标非颜色选中线索（选中态水平内边距由 Spacing.s16 收为 Spacing.s8 以抵消图标占位保持文字宽度）、未选态 surfaceElevated 底 + textSecondary 文字 + controlBorder 1dp 描边、enabled=false 时 surface 底 + borderSubtle 描边 + textTertiary 内容且隐藏勾选图标、默认 AppShapes.small 圆角、焦点环按 shape 推导圆角、统一 48dp 最小宽度与高度、可配置 role 语义（选择角色经 selectable 暴露已选中/未选中状态，Role.Button 经 clickable 仅暴露点击动作不暴露 Selected 状态）、文字简写使用 labelMedium 默认 12sp Medium 字重且最多三行不截断、内容槽支持图标/计数等自定义内容并经 LocalContentColor 同步禁用/选中文本色）
[POS]: ui/components 的选项与开关芯片共享样式源。ChoiceChip 与同包 FilterToggleChip 共用 appChipColors 与 appChipContainer 绘制容器（底色、描边、禁用态），消除视觉复制的分叉；ChoiceChip 在可选中态选中时额外在文字左侧渲染 14dp Check 勾选图标作为非颜色选中线索（勾选图标不参与语义；选择角色的选中态由 selectable 语义表达，Role.Button 操作型芯片仅经 clickable 暴露点击动作并保留选中视觉，不播报虚假的已选中/未选中状态），禁用优先不显示勾选；设置页分段选项、倍速与音量预设、定时选项、筛选开关共用默认圆角与形状焦点环，焦点环经 rememberAppFocusIndicationForShape 按实际 shape 对齐圆角，可选传入其他 Shape 或 role（独立开关可传 Role.Switch 配合 toggleable 语义由调用方提供，操作型芯片可传 Role.Button）；短标签也保证 48dp 最小宽高触控热区；需要图标或计数时使用 content 槽重载；禁用态（enabled=false）不响应点击/选择并切换为中性禁用底色、边框与文本色，优先级高于选中态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape

@Composable
fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
    role: Role = Role.RadioButton,
    enabled: Boolean = true,
) {
    val textColor = appChipColors(selected = selected, enabled = enabled).content
    ChoiceChipContent(
        selected = selected,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        role = role,
        content = {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
fun ChoiceChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
    role: Role = Role.RadioButton,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    ChoiceChipContent(
        selected = selected,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        role = role,
        content = content,
    )
}

internal enum class ChipVisualState {
    DISABLED,
    SELECTED,
    UNSELECTED,
}

internal fun resolveChipVisualState(selected: Boolean, enabled: Boolean): ChipVisualState = when {
    !enabled -> ChipVisualState.DISABLED
    selected -> ChipVisualState.SELECTED
    else -> ChipVisualState.UNSELECTED
}

/** 选中勾选图标仅为可选中态显示；禁用优先于选中，禁用芯片不渲染勾选线索。 */
internal fun shouldShowChipSelectedMark(selected: Boolean, enabled: Boolean): Boolean =
    selected && enabled

/** 选择角色（RadioButton/Checkbox 等）经 selectable 暴露选中状态；Role.Button 仅触发点击不暴露 Selected 语义。 */
internal fun chipUsesSelectableSemantics(role: Role): Boolean = role != Role.Button

/** ChoiceChip 与 FilterToggleChip 共用的芯片配色：禁用态、选中态与未选态的唯一来源。 */
internal data class AppChipColors(
    val container: Color,
    val content: Color,
    val border: Color,
)

@Composable
internal fun appChipColors(selected: Boolean, enabled: Boolean): AppChipColors {
    val state = resolveChipVisualState(selected = selected, enabled = enabled)
    val containerColor = when (state) {
        ChipVisualState.DISABLED -> appColors.surface
        ChipVisualState.SELECTED -> appColors.accentContainer
        ChipVisualState.UNSELECTED -> appColors.surfaceElevated
    }
    val contentColor = when (state) {
        ChipVisualState.DISABLED -> appColors.textTertiary
        ChipVisualState.SELECTED -> appColors.onAccentContainer
        ChipVisualState.UNSELECTED -> appColors.textSecondary
    }
    val borderColor = when (state) {
        ChipVisualState.DISABLED -> appColors.borderSubtle
        ChipVisualState.SELECTED -> appColors.accent
        ChipVisualState.UNSELECTED -> appColors.controlBorder
    }
    return AppChipColors(
        container = containerColor,
        content = contentColor,
        border = borderColor,
    )
}

/** ChoiceChip 与 FilterToggleChip 共用的芯片容器绘制：圆角裁切、底色与 1dp 描边。 */
@Composable
internal fun Modifier.appChipContainer(
    selected: Boolean,
    enabled: Boolean,
    shape: Shape,
): Modifier {
    val colors = appChipColors(selected = selected, enabled = enabled)
    return clip(shape)
        .background(colors.container)
        .border(AppComponentTokens.CardBorderWidth, colors.border, shape)
}

@Composable
private fun ChoiceChipContent(
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    shape: Shape,
    role: Role,
    content: @Composable () -> Unit,
) {
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = shape,
        drawPressOverlay = true,
    )
    val contentColor = appChipColors(selected = selected, enabled = enabled).content
    val showSelectedMark = shouldShowChipSelectedMark(selected = selected, enabled = enabled)
    val horizontalPadding = if (showSelectedMark) Spacing.s8 else Spacing.s16
    val interactionSource = remember { MutableInteractionSource() }
    CompositionLocalProvider(
        LocalIndication provides focusIndication,
        LocalContentColor provides contentColor,
    ) {
        Box(
            modifier = modifier
                .appChipContainer(selected = selected, enabled = enabled, shape = shape)
                .then(
                    if (chipUsesSelectableSemantics(role)) {
                        Modifier.selectable(
                            selected = selected,
                            enabled = enabled,
                            role = role,
                            onClick = onClick,
                        )
                    } else {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = focusIndication,
                            enabled = enabled,
                            role = Role.Button,
                            onClick = onClick,
                        )
                    }
                )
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
                content()
            }
        }
    }
}
