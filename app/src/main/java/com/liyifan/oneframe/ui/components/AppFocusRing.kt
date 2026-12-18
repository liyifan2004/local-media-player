/*
[INPUT]: 依赖 Compose foundation 的 indication 与 interaction.InteractionSource、runtime 的 Composable、ui 的 Modifier、graphics.Shape、ui.unit.Dp；依赖 ui.theme 的 AppFocusDefaults、rememberAppFocusIndication 与 rememberAppFocusIndicationForShape
[OUTPUT]: 导出 internal 的 Modifier.appFocusRing(interactionSource, cornerRadius, drawPressOverlay) 与 Modifier.appFocusRingForShape(interactionSource, shape, drawPressOverlay) 扩展函数
[POS]: ui/components 的焦点环挂载辅助。调用方把同一 InteractionSource 交给焦点/手势处理与 appFocusRing/appFocusRingForShape，由 AppFocusIndication 绘制焦点描边；appFocusRing 接受显式圆角，appFocusRingForShape 经 rememberAppFocusIndicationForShape 按 MaterialTheme.shapes 推导圆角，供滑块与可聚焦状态等仅需焦点环的控件复用；默认 drawPressOverlay = false 只叠加焦点环，可点击/可选择控件应把 drawPressOverlay = true 的 AppFocusIndication 直接交给 clickable/selectable(indication = focusIndication)（首页导航项即如此）统一绘制 16% accent + 12% onAccent 按压覆盖层且不叠加 Material3 ripple。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.AppFocusDefaults
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndication
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape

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

/**
 * 按控件实体 Shape 推导焦点环圆角的便捷挂载：与 rememberAppFocusIndicationForShape 同源，
 * 经 AppFocusDefaults.cornerRadiusFor 把 MaterialTheme.shapes 各档圆角映射为焦点环半径（RectangleShape 为 0dp），
 * 供页面自定义可点击/可选择控件直接复用。调用方把同一 InteractionSource 交给点击/选择/手势处理；
 * 焦点描边内缩在布局边界内绘制，可安全置于实体的 clip 内；默认 drawPressOverlay = false 仅叠加焦点环。
 */
@Composable
internal fun Modifier.appFocusRingForShape(
    interactionSource: InteractionSource,
    shape: Shape,
    drawPressOverlay: Boolean = false,
): Modifier = this.indication(
    interactionSource = interactionSource,
    indication = rememberAppFocusIndicationForShape(
        shape = shape,
        drawPressOverlay = drawPressOverlay,
    ),
)
