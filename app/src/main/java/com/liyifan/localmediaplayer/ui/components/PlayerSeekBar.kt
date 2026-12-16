/*
[INPUT]: 依赖 Compose Foundation 手势、Canvas 绘制、androidx.compose.ui.geometry 与 ui.theme 颜色
[OUTPUT]: 导出 PlayerSeekBar 可组合函数（渐变进度条 + 缓冲轨道 + 发光滑块 + 拖动/点击定位）
[POS]: ui/components 的播放器进度条组件。PlayerScreen 传入位置、缓冲、时长与拖动回调，触摸并左右拖动时实时回报比例。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.liyifan.localmediaplayer.ui.theme.AppAccent
import com.liyifan.localmediaplayer.ui.theme.AppAccentGradient

@Composable
fun PlayerSeekBar(
    positionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    isScrubbing: Boolean,
    onScrubStart: (fraction: Float) -> Unit,
    onScrub: (fraction: Float) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val bufferedFraction = if (durationMs > 0L) {
        (bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(fraction, 1f)
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(durationMs) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val width = size.width.toFloat()
                    if (width <= 0f) return@awaitEachGesture
                    fun toFraction(x: Float): Float = (x / width).coerceIn(0f, 1f)
                    onScrubStart(toFraction(down.position.x))
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        onScrub(toFraction(change.position.x))
                        change.consume()
                    }
                    onScrubEnd()
                }
            },
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val width = size.width
            val centerY = size.height / 2f
            val trackHeight = 4.dp.toPx()
            val trackCorner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            val thumbRadius = if (isScrubbing) 7.5.dp.toPx() else 6.dp.toPx()

            drawRoundRect(
                color = Color.White.copy(alpha = 0.18f),
                topLeft = Offset(0f, centerY - trackHeight / 2f),
                size = Size(width, trackHeight),
                cornerRadius = trackCorner,
            )
            val bufferedWidth = width * bufferedFraction
            if (bufferedWidth > 0f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.32f),
                    topLeft = Offset(0f, centerY - trackHeight / 2f),
                    size = Size(bufferedWidth, trackHeight),
                    cornerRadius = trackCorner,
                )
            }
            val activeWidth = width * fraction
            if (activeWidth > 0f) {
                val activeBrush = Brush.horizontalGradient(
                    colors = AppAccentGradient,
                    startX = 0f,
                    endX = width,
                )
                drawRoundRect(
                    brush = activeBrush,
                    topLeft = Offset(0f, centerY - trackHeight / 2f),
                    size = Size(activeWidth, trackHeight),
                    cornerRadius = trackCorner,
                )
            }
            val thumbX = (width * fraction).coerceIn(thumbRadius, (width - thumbRadius).coerceAtLeast(thumbRadius))
            drawCircle(
                color = AppAccent.copy(alpha = if (isScrubbing) 0.35f else 0.22f),
                radius = thumbRadius * 2.4f,
                center = Offset(thumbX, centerY),
            )
            drawCircle(
                color = Color.White,
                radius = thumbRadius,
                center = Offset(thumbX, centerY),
            )
            if (isScrubbing) {
                drawCircle(
                    color = AppAccent,
                    radius = thumbRadius * 0.42f,
                    center = Offset(thumbX, centerY),
                )
            }
        }
    }
}
