/*
[INPUT]: 依赖 Compose Foundation 手势、runtime 状态、geometry.Offset、kotlinx.coroutines（coroutineScope/launch/delay/CancellationException）与 kotlin.math
[OUTPUT]: 导出 PlayerGestureHandlers（含横/纵/长按取消回调）与 PlayerGestureLayer 可组合函数（单击按下即响应、双击无延迟窗口、长按、横纵拖动、取消回滚、可禁用）
[POS]: ui/components 的播放器手势识别层。统一识别单击（抬起立即触发，不等待双击超时）、双击（系统 doubleTapTimeout 窗口内第二次点击）、长按、横向拖动与纵向拖动（按左右半屏区分），并基于指针事件时间戳判定单击/双击；指针流取消时调用对应 cancel 回调供上层回滚。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    val onHorizontalDragCancel: () -> Unit = {},
    val onVerticalDragCancel: () -> Unit = {},
    val onLongPressCancel: () -> Unit = {},
)

private class TapState {
    var lastTapUpTimeMs: Long = 0L
}

@Composable
fun PlayerGestureLayer(
    handlers: PlayerGestureHandlers,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val currentHandlers by rememberUpdatedState(handlers)
    val tapState = remember { TapState() }
    val gestureModifier = if (enabled) {
        Modifier.pointerInput(Unit) {
            val touchSlop = viewConfiguration.touchSlop
            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
            val doubleTapTimeout = viewConfiguration.doubleTapTimeoutMillis
            var activeMode = MODE_UNDECIDED
            var gestureInProgress = false
            try {
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        gestureInProgress = true
                        activeMode = MODE_UNDECIDED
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
                                activeMode = MODE_LONG_PRESS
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
                                activeMode = mode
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
                            MODE_HORIZONTAL -> {
                                activeMode = MODE_UNDECIDED
                                currentHandlers.onHorizontalDragEnd()
                            }

                            MODE_VERTICAL -> {
                                activeMode = MODE_UNDECIDED
                                currentHandlers.onVerticalDragEnd()
                            }

                            MODE_LONG_PRESS -> {
                                activeMode = MODE_UNDECIDED
                                currentHandlers.onLongPressEnd()
                            }

                            else -> {
                                val isDoubleTap = tapState.lastTapUpTimeMs != 0L &&
                                    down.uptimeMillis - tapState.lastTapUpTimeMs in 0..doubleTapTimeout
                                if (isDoubleTap) {
                                    tapState.lastTapUpTimeMs = 0L
                                    currentHandlers.onDoubleTap(downPosition, width)
                                } else {
                                    tapState.lastTapUpTimeMs = lastEventTimeMs
                                    currentHandlers.onTap()
                                }
                            }
                        }
                        gestureInProgress = false
                        activeMode = MODE_UNDECIDED
                    }
                }
            } catch (cancelled: CancellationException) {
                if (gestureInProgress) {
                    when (activeMode) {
                        MODE_HORIZONTAL -> currentHandlers.onHorizontalDragCancel()
                        MODE_VERTICAL -> currentHandlers.onVerticalDragCancel()
                        MODE_LONG_PRESS -> currentHandlers.onLongPressCancel()
                    }
                }
                throw cancelled
            }
        }
    } else {
        Modifier
    }
    Box(modifier = modifier.then(gestureModifier))
}

private const val MODE_UNDECIDED = 0
private const val MODE_HORIZONTAL = 1
private const val MODE_VERTICAL = 2
private const val MODE_LONG_PRESS = 3
