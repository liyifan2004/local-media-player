/*
[INPUT]: 依赖 Compose foundation 的 IndicationNodeFactory、InteractionSource、FocusInteraction、PressInteraction，ui 的 Modifier.Node、DrawModifierNode、invalidateDraw、几何与绘图（CornerRadius、Offset、Size、Color、ContentDrawScope、Stroke）及 Dp；依赖同包 appColors
[OUTPUT]: 导出 AppFocusDefaults 常量、AppFocusIndication（IndicationNodeFactory，焦点双色内描边与可选按压覆盖层）与 rememberAppFocusIndication 组合函数
[POS]: ui/theme 的 TV 与键盘焦点视觉唯一实现。OneFrameTheme 把 drawPressOverlay = true 的实例注入 LocalIndication，供 clickable/combinedClickable/selectable/toggleable 全局生效；需要保留 Material3 内置 ripple 的组件用 drawPressOverlay = false 的实例经 Modifier.indication 叠加焦点环。焦点环在组件边界内侧绘制双色内描边：外圈 2dp accent、内圈 2dp onAccent（两者各 2dp），实色 accent 按钮与选中芯片上 onAccent 内圈 2dp 清晰可见，非实底控件保留 accent 外圈；按压覆盖层叠加 16% accent 与 12% onAccent 圆角矩形（浅色与深色主题下按压变化更清晰）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

object AppFocusDefaults {
    val CornerRadius: Dp = 12.dp
    val StrokeWidth: Dp = 2.dp

    /** 焦点环内圈 onAccent 描边宽度；与 StrokeWidth 同为 2dp，保证 accent 实底上焦点环不退化。 */
    val InnerStrokeWidth: Dp = 2.dp
    const val PressAccentAlpha: Float = 0.16f
    const val PressOnAccentAlpha: Float = 0.12f
}

private val FocusEdgeMargin: Dp = 0.5.dp

class AppFocusIndication(
    private val accentColor: Color,
    private val onAccentColor: Color,
    private val cornerRadius: Dp = AppFocusDefaults.CornerRadius,
    private val strokeWidth: Dp = AppFocusDefaults.StrokeWidth,
    private val drawPressOverlay: Boolean = true,
) : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode =
        AppFocusIndicationNode(
            interactionSource = interactionSource,
            accentColor = accentColor,
            onAccentColor = onAccentColor,
            cornerRadius = cornerRadius,
            strokeWidth = strokeWidth,
            drawPressOverlay = drawPressOverlay,
        )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AppFocusIndication) return false
        return accentColor == other.accentColor &&
            onAccentColor == other.onAccentColor &&
            cornerRadius == other.cornerRadius &&
            strokeWidth == other.strokeWidth &&
            drawPressOverlay == other.drawPressOverlay
    }

    override fun hashCode(): Int {
        var result = accentColor.hashCode()
        result = 31 * result + onAccentColor.hashCode()
        result = 31 * result + cornerRadius.hashCode()
        result = 31 * result + strokeWidth.hashCode()
        result = 31 * result + drawPressOverlay.hashCode()
        return result
    }
}

@Composable
fun rememberAppFocusIndication(
    cornerRadius: Dp = AppFocusDefaults.CornerRadius,
    drawPressOverlay: Boolean = true,
): AppFocusIndication {
    val colors = appColors
    return remember(colors, cornerRadius, drawPressOverlay) {
        AppFocusIndication(
            accentColor = colors.accent,
            onAccentColor = colors.onAccent,
            cornerRadius = cornerRadius,
            drawPressOverlay = drawPressOverlay,
        )
    }
}

private class AppFocusIndicationNode(
    private val interactionSource: InteractionSource,
    private val accentColor: Color,
    private val onAccentColor: Color,
    private val cornerRadius: Dp,
    private val strokeWidth: Dp,
    private val drawPressOverlay: Boolean,
) : Modifier.Node(), DrawModifierNode {

    private var focused = false
    private var pressed = false

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is FocusInteraction.Focus -> {
                        focused = true
                        invalidateDraw()
                    }
                    is FocusInteraction.Unfocus -> {
                        focused = false
                        invalidateDraw()
                    }
                    is PressInteraction.Press -> {
                        if (drawPressOverlay) {
                            pressed = true
                            invalidateDraw()
                        }
                    }
                    is PressInteraction.Release -> {
                        if (pressed) {
                            pressed = false
                            invalidateDraw()
                        }
                    }
                    is PressInteraction.Cancel -> {
                        if (pressed) {
                            pressed = false
                            invalidateDraw()
                        }
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (size.width <= 0f || size.height <= 0f) return
        val radius = cornerRadius.toPx().coerceIn(0f, minOf(size.width, size.height) / 2f)
        if (drawPressOverlay && pressed) {
            drawPressOverlay(radius)
        }
        if (focused) {
            drawFocusRing(radius)
        }
    }

    private fun ContentDrawScope.drawPressOverlay(radius: Float) {
        val corner = CornerRadius(radius, radius)
        drawRoundRect(
            color = onAccentColor.copy(alpha = AppFocusDefaults.PressOnAccentAlpha),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = accentColor.copy(alpha = AppFocusDefaults.PressAccentAlpha),
            cornerRadius = corner,
        )
    }

    private fun ContentDrawScope.drawFocusRing(radius: Float) {
        val stroke = strokeWidth.toPx()
        val accentInset = FocusEdgeMargin.toPx() + stroke / 2f
        val accentWidth = size.width - accentInset * 2f
        val accentHeight = size.height - accentInset * 2f
        if (accentWidth <= 0f || accentHeight <= 0f) return
        val accentCorner = (radius - accentInset).coerceAtLeast(0f)
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(accentInset, accentInset),
            size = Size(accentWidth, accentHeight),
            cornerRadius = CornerRadius(accentCorner, accentCorner),
            style = Stroke(width = stroke),
        )
        val innerStroke = AppFocusDefaults.InnerStrokeWidth.toPx()
        val innerInset = accentInset + stroke / 2f + innerStroke / 2f
        val innerWidth = size.width - innerInset * 2f
        val innerHeight = size.height - innerInset * 2f
        if (innerWidth <= 0f || innerHeight <= 0f) return
        val innerCorner = (radius - innerInset).coerceAtLeast(0f)
        drawRoundRect(
            color = onAccentColor,
            topLeft = Offset(innerInset, innerInset),
            size = Size(innerWidth, innerHeight),
            cornerRadius = CornerRadius(innerCorner, innerCorner),
            style = Stroke(width = innerStroke),
        )
    }
}
