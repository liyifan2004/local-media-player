/*
[INPUT]: 依赖 Compose foundation 的 background、selectable、layout、shape、semantics.Role、LocalIndication；依赖 material3.Text、MaterialTheme；依赖 runtime（Composable、CompositionLocalProvider）；依赖 ui.theme（AppComponentTokens、Spacing、appColors、controlBorder、rememberAppFocusIndicationForShape）
[OUTPUT]: 导出 ChoiceChip 文本简写与内容槽两个重载（实色强调已选态、未选态 controlBorder 1dp 描边、默认 AppShapes.small 圆角、焦点环按 shape 推导圆角、统一 48dp 最小宽度与高度、可配置 role 语义含 Role.Button、文字简写最多两行不截断、内容槽支持图标/计数等自定义内容）
[POS]: ui/components 的选项控件。设置页分段选项、倍速与音量预设、定时选项共用，默认圆角跟随主题形状体系，焦点环经 rememberAppFocusIndicationForShape 按实际 shape 对齐圆角，可选传入其他 Shape 或 role（独立开关可传 Role.Switch 配合 toggleable 语义由调用方提供，操作型芯片可传 Role.Button）；短标签也保证 48dp 最小宽高触控热区；需要图标或计数时使用 content 槽重载。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.AppComponentTokens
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
    expand: Boolean = false,
    role: Role = Role.RadioButton,
) {
    ChoiceChipContent(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        expand = expand,
        role = role,
        content = {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) appColors.onAccent else appColors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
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
    expand: Boolean = false,
    role: Role = Role.RadioButton,
    content: @Composable () -> Unit,
) {
    ChoiceChipContent(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        expand = expand,
        role = role,
        content = content,
    )
}

@Composable
private fun ChoiceChipContent(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    shape: Shape,
    expand: Boolean,
    role: Role,
    content: @Composable () -> Unit,
) {
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = shape,
        drawPressOverlay = true,
    )
    CompositionLocalProvider(LocalIndication provides focusIndication) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(if (selected) appColors.accent else appColors.surfaceElevated)
                .then(
                    if (selected) {
                        Modifier
                    } else {
                        Modifier.border(AppComponentTokens.CardBorderWidth, appColors.controlBorder, shape)
                    },
                )
                .selectable(
                    selected = selected,
                    role = role,
                    onClick = onClick,
                )
                .then(if (expand) Modifier.fillMaxWidth() else Modifier)
                .widthIn(min = AppComponentTokens.ChipMinWidth)
                .heightIn(min = AppComponentTokens.ChipMinHeight)
                .padding(horizontal = Spacing.s16, vertical = Spacing.s8),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}
