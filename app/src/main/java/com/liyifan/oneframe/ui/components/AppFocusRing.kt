/*
[INPUT]: 依赖 Compose foundation 的 indication 与 interaction.InteractionSource、runtime 的 Composable、ui 的 Modifier、ui.unit.Dp；依赖 ui.theme 的 AppFocusDefaults 与 rememberAppFocusIndication
[OUTPUT]: 导出 internal 的 Modifier.appFocusRing(interactionSource, cornerRadius, drawPressOverlay) 扩展函数
[POS]: ui/components 的焦点环挂载辅助。调用方把同一 InteractionSource 交给焦点/点击/手势处理与 appFocusRing，由 AppFocusIndication 绘制焦点描边；默认 drawPressOverlay = false 保留 Material3 ripple，圆形按钮传尺寸一半圆角并开启按压覆盖层。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.AppFocusDefaults
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndication

@Composable
internal fun Modifier.appFocusRing(
    interactionSource: InteractionSource,
    cornerRadius: Dp = AppFocusDefaults.CornerRadius,
    drawPressOverlay: Boolean = false,
): Modifier = this.indication(
    interactionSource = interactionSource,
    indication = rememberAppFocusIndication(
        cornerRadius = cornerRadius,
        drawPressOverlay = drawPressOverlay,
    ),
)
