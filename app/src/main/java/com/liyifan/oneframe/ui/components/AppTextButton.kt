/*
[INPUT]: 依赖 Compose Material3 TextButton、ButtonDefaults、ButtonColors、ButtonElevation、MaterialTheme、foundation（BorderStroke、indication、interaction.MutableInteractionSource、layout.PaddingValues、layout.RowScope）、runtime（Composable、remember）、ui.Modifier、graphics.Shape；依赖 ui.theme（AppFocusDefaults、appColors、rememberAppFocusIndication）
[OUTPUT]: 导出 AppTextButton(onClick, modifier, enabled, shape, colors（默认禁用内容色 appColors.textTertiary，可显式覆盖）, elevation, border, contentPadding, content) 组合函数
[POS]: ui/components 的 Material3 TextButton 焦点包装。默认形状取 MaterialTheme.shapes.small（10dp，不再为 M3 胶囊），焦点环圆角经 AppFocusDefaults.cornerRadiusFor 按实际 shape 推导；默认 colors 的禁用内容色取 appColors.textTertiary（随主题动态解析），显式 colors 覆盖保持不变；保留 TextButton 原有文字/颜色/形状/48dp 触控与内置 ripple，通过共享 InteractionSource 叠加 drawPressOverlay = false 的 AppFocusIndication 焦点环；供全部对话框确认取消、空态操作与文本操作按钮复用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.liyifan.oneframe.ui.theme.AppFocusDefaults
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndication

@Composable
fun AppTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    colors: ButtonColors = ButtonDefaults.textButtonColors(
        disabledContentColor = appColors.textTertiary,
    ),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndication(
        cornerRadius = AppFocusDefaults.cornerRadiusFor(shape, MaterialTheme.shapes),
        drawPressOverlay = false,
    )
    TextButton(
        onClick = onClick,
        modifier = modifier.indication(interactionSource, focusIndication),
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}
