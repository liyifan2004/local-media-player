/*
[INPUT]: 依赖 Compose Material3 IconButton、foundation.interaction.MutableInteractionSource、runtime（Composable、remember）、ui.Modifier、ui.unit.Dp 与同包 appFocusRing
[OUTPUT]: 导出 internal 的 AppFocusIconButton(onClick, modifier, enabled, focusCornerRadius, tooltip, tooltipDescription, content) 组合函数
[POS]: ui/components 的 Material3 IconButton 焦点包装。保留 IconButton 原有启用态与内置 ripple，通过共享 InteractionSource 叠加 drawPressOverlay = false 的 AppFocusIndication 焦点环；供全部页面顶栏、行内图标操作与播放器按钮复用，是 ui/ 下唯一允许的图标按钮实现（AppFocusIconButton 文件本身除外）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.AppComponentTokens

@Composable
internal fun AppFocusIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focusCornerRadius: Dp = AppComponentTokens.IconButtonCornerRadius,
    tooltip: String? = null,
    tooltipDescription: String? = null,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val button: @Composable () -> Unit = {
        IconButton(
            onClick = onClick,
            modifier = modifier.appFocusRing(
                interactionSource = interactionSource,
                cornerRadius = focusCornerRadius,
            ),
            enabled = enabled,
            interactionSource = interactionSource,
            content = content,
        )
    }
    if (tooltip.isNullOrBlank()) {
        button()
    } else {
        AppTooltip(label = tooltip, description = tooltipDescription) { button() }
    }
}
