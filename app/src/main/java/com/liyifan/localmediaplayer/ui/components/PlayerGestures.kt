/*
[INPUT]: 依赖 Compose Foundation 手势、androidx.compose.runtime 状态与 LaunchedEffect、androidx.compose.ui.geometry.Offset、kotlinx.coroutines（coroutineScope/launch/delay）、kotlin.math
[OUTPUT]: 导出 PlayerGestureHandlers 与 PlayerGestureLayer 可组合函数
[POS]: ui/components 的播放器手势识别层。统一识别单击（延迟 300ms 区分双击）、双击、长按、横向拖动与纵向拖动（按左右半屏区分），并基于指针事件时间戳判定单击/双击，把事件与位移比例回调给 PlayerScreen。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlin.math.abs
import kotlin.math.hypot

data class PlayerGestureHandlers(
    val onTap: () -> Unit,
    val onDoubleTap: (position: Offset, width: Float) -> Unit,
    val onLongPressStart: () -> Unit,
    val onLongPressEnd: () -> Unit,
    val onHorizontalDragStart: () -> Unit,
    val onHorizontalDrag: (dxFraction: Float) -> Unit,
    val onHorizontalDragEnd: () -> Unit,
    val onVerticalDragStart: (isLeftHalf: Boolean) -> Unit,
    val onVerticalDrag: (dyFraction: Float) -> Unit,
    val onVerticalDragEnd: () -> Unit,
)

private class TapState {
    var lastUpTimeMs: Long = 0L
    var pendingSingleTap: Boolean = false
    var nonce by mutableIntStateOf(0)
}

@Composable
fun PlayerGestureLayer(
    handlers: PlayerGestureHandlers,
    modifier: Modifier = Modifier,
) {
    val currentHandlers by rememberUpdatedState(handlers)
    val tapState = remember { TapState() }

    LaunchedEffect(tapState.nonce) {
        if (tapState.nonce > 0) {
            delay(300L)
            if (tapState.pendingSingleTap) {
                tapState.pendingSingleTap = false
                currentHandlers.onTap()
            }
        }
    }

    Box(
        modifier = modifier.pointerInput(Unit) {
            val touchSlop = viewConfiguration.touchSlop
            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
            coroutineScope {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPosition = down.position
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val height = size.height.toFloat().coerceAtLeast(1f)
                    var lastPosition = downPosition
                    var totalDx = 0f
                    var totalDy = 0f
                    var lastEventTimeMs = down.uptimeMillis
                    var mode = MODE_UNDECIDED
                    var pointerActive = true
                    val longPressJob = launch {
                        delay(longPressTimeout)
                        if (pointerActive && mode == MODE_UNDECIDED) {
                            mode = MODE_LONG_PRESS
                            currentHandlers.onLongPressStart()
                        }
                    }
                    while (pointerActive) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            if (change != null) lastEventTimeMs = change.uptimeMillis
                            pointerActive = false
                            break
                        }
                        lastEventTimeMs = change.uptimeMillis
                        val delta = change.position - lastPosition
                        lastPosition = change.position
                        totalDx += delta.x
                        totalDy += delta.y
                        if (mode == MODE_UNDECIDED &&
                            hypot(totalDx.toDouble(), totalDy.toDouble()) > touchSlop
                        ) {
                            longPressJob.cancel()
                            mode = if (abs(totalDx) > abs(totalDy)) MODE_HORIZONTAL else MODE_VERTICAL
                            if (mode == MODE_HORIZONTAL) {
                                currentHandlers.onHorizontalDragStart()
                                currentHandlers.onHorizontalDrag(totalDx / width)
                            } else {
                                currentHandlers.onVerticalDragStart(downPosition.x < width / 2f)
                                currentHandlers.onVerticalDrag(totalDy / height)
                            }
                            change.consume()
                        } else if (mode == MODE_HORIZONTAL) {
                            currentHandlers.onHorizontalDrag(totalDx / width)
                            change.consume()
                        } else if (mode == MODE_VERTICAL) {
                            currentHandlers.onVerticalDrag(totalDy / height)
                            change.consume()
                        } else if (mode == MODE_LONG_PRESS) {
                            change.consume()
                        }
                    }
                    pointerActive = false
                    longPressJob.cancel()
                    when (mode) {
                        MODE_HORIZONTAL -> currentHandlers.onHorizontalDragEnd()
                        MODE_VERTICAL -> currentHandlers.onVerticalDragEnd()
                        MODE_LONG_PRESS -> currentHandlers.onLongPressEnd()
                        else -> {
                            val upTimeMs = lastEventTimeMs
                            if (upTimeMs - down.uptimeMillis < 300L) {
                                val isDoubleTap = tapState.lastUpTimeMs != 0L &&
                                    upTimeMs - tapState.lastUpTimeMs in 0..320L
                                if (isDoubleTap) {
                                    tapState.lastUpTimeMs = 0L
                                    tapState.pendingSingleTap = false
                                    tapState.nonce++
                                    currentHandlers.onDoubleTap(downPosition, width)
                                } else {
                                    tapState.lastUpTimeMs = upTimeMs
                                    tapState.pendingSingleTap = true
                                    tapState.nonce++
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}

private const val MODE_UNDECIDED = 0
private const val MODE_HORIZONTAL = 1
private const val MODE_VERTICAL = 2
private const val MODE_LONG_PRESS = 3
