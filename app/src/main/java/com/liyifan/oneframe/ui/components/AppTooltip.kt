/*
[INPUT]: 依赖 Compose foundation（border、clickable? 无、hoverable、gestures.awaitEachGesture/awaitFirstDown、interaction.MutableInteractionSource、collectIsHoveredAsState、layout（Arrangement、Box、Column、padding、widthIn）、background、clip）、Material3（MaterialTheme、Text）、runtime（Composable、LaunchedEffect、getValue、mutableStateOf、remember、setValue）、ui（Modifier、focus.onFocusChanged、graphics.Shape? 无、input.pointer.PointerEventPass、platform.LocalDensity、unit.IntOffset）、window（Popup、PopupPositionProvider）、ui.geometry.IntRect/IntSize、ui.unit.LayoutDirection、kotlinx.coroutines（delay、withTimeoutOrNull）；依赖 ui.theme（AppComponentTokens、AppLayout、AppSpacing、AppTextStyles、Spacing、appDesignPalette）
[OUTPUT]: 导出 internal AppTooltip(label, description, content)、internal 常量 APP_TOOLTIP_LONG_PRESS_MS（400ms）与 APP_TOOLTIP_HOVER_MS（500ms）
[POS]: ui/components 的统一提示气泡。自建气泡取代 Material3 PlainTooltip：surface 底 + 1dp borderHairline + radiusSmall 8dp、caption 字、无投影；长按 400ms、鼠标悬停 500ms 或焦点进入时在锚点下方居中显示名称与可选说明，不改变子组件点击行为且不消费指针事件。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppLayout
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.AppTextStyles
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appDesignPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

internal const val APP_TOOLTIP_LONG_PRESS_MS: Long = 400L
internal const val APP_TOOLTIP_HOVER_MS: Long = 500L

@Composable
internal fun AppTooltip(
    label: String,
    description: String? = null,
    content: @Composable () -> Unit,
) {
    if (label.isBlank()) {
        content()
        return
    }
    val palette = appDesignPalette
    val hoverInteractionSource = remember { MutableInteractionSource() }
    val hovered by hoverInteractionSource.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    var longPressVisible by remember { mutableStateOf(false) }
    var hoverVisible by remember { mutableStateOf(false) }
    LaunchedEffect(hovered) {
        if (hovered) {
            delay(APP_TOOLTIP_HOVER_MS)
            hoverVisible = true
        } else {
            hoverVisible = false
        }
    }
    val visible = hoverVisible || focused || longPressVisible
    Box(
        modifier = Modifier
            .hoverable(hoverInteractionSource)
            .onFocusChanged { focused = it.hasFocus }
            .pointerInput(label) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    val upEvent = withTimeoutOrNull(APP_TOOLTIP_LONG_PRESS_MS) {
                        var event = awaitPointerEvent(PointerEventPass.Initial)
                        while (event.changes.any { it.pressed }) {
                            event = awaitPointerEvent(PointerEventPass.Initial)
                        }
                        event
                    }
                    val heldLongEnough = upEvent == null ||
                        (upEvent.changes.firstOrNull()?.let { it.uptimeMillis - down.uptimeMillis } ?: 0L) >=
                        APP_TOOLTIP_LONG_PRESS_MS
                    if (heldLongEnough) {
                        longPressVisible = true
                    }
                }
            },
    ) {
        content()
        if (visible) {
            val gapPx = with(LocalDensity.current) { AppSpacing.inlineGap.roundToPx() }
            Popup(
                popupPositionProvider = remember(gapPx) { TooltipPositionProvider(gapPx) },
            ) {
                TooltipBubble(label = label, description = description, palette = palette)
            }
        }
    }
}

@Composable
private fun TooltipBubble(
    label: String,
    description: String?,
    palette: com.liyifan.oneframe.ui.theme.AppDesignPalette,
) {
    val shape = AppShapeSmall
    Column(
        modifier = Modifier
            .widthIn(max = AppLayout.singleColumnMaxWidth)
            .clip(shape)
            .background(palette.surface)
            .border(AppComponentTokens.HairlineWidth, palette.borderHairline, shape)
            .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        Text(
            text = label,
            style = AppTextStyles.caption,
            color = palette.textPrimary,
        )
        if (!description.isNullOrBlank()) {
            Text(
                text = description,
                style = AppTextStyles.caption,
                color = palette.textSecondary,
            )
        }
    }
}

private class TooltipPositionProvider(private val gapPx: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val centeredX = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val x = centeredX.coerceIn(0, maxX)
        val below = anchorBounds.bottom + gapPx
        val above = anchorBounds.top - popupContentSize.height - gapPx
        val y = if (below + popupContentSize.height <= windowSize.height) {
            below
        } else {
            above.coerceAtLeast(0)
        }
        return IntOffset(x, y)
    }
}
