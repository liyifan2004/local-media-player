/*
[INPUT]: 依赖 Compose Foundation 手势、runtime 状态、geometry.Offset、kotlinx.coroutines（coroutineScope/launch/delay/CancellationException）与 kotlin.math
[OUTPUT]: 导出 PlayerGestureHandlers（含横/纵/长按取消回调）与 PlayerGestureLayer 可组合函数（开启双击时单击延迟到 doubleTapTimeout 触发；双击使用第一击坐标并取消待定单击；长按、横纵拖动、取消回滚、多指忽略、可禁用；horizontalSeekEnabled/doubleTapEnabled/longPressEnabled 默认 true 分别关闭对应手势）
[POS]: ui/components 的播放器手势识别层。开启双击时单击延迟到系统 doubleTapTimeout 后触发，确保双击不会误触发单击；双击在窗口内触发 onDoubleTap 并取消待定单击；关闭双击时单击立即触发；并识别、长按、横向拖动与纵向拖动（按左右半屏区分），并基于指针事件时间戳判定单击/双击；关闭横向滑动时横向拖动进入忽略模式且不锁定为横向，纵向亮度/音量保持可用；关闭双击时每次抬起只回调 onTap；关闭长按时不启动长按计时；检测到第二根手指按下时立即回滚已触发的拖动/长按并进入多指忽略模式直至全部指针抬起，不触发单击；指针流取消时调用对应 cancel 回调供上层回滚；pointerInput 以三个手势开关为 key 保证运行时切换立即生效。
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
import kotlinx.coroutines.Job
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
    var firstTapPosition: Offset? = null
    var firstTapWidth: Float = 0f
}

@Composable
fun PlayerGestureLayer(
    handlers: PlayerGestureHandlers,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    horizontalSeekEnabled: Boolean = true,
    doubleTapEnabled: Boolean = true,
    longPressEnabled: Boolean = true,
) {
    val currentHandlers by rememberUpdatedState(handlers)
    val tapState = remember { TapState() }
    val gestureModifier = if (enabled) {
        Modifier.pointerInput(horizontalSeekEnabled, doubleTapEnabled, longPressEnabled) {
            tapState.lastTapUpTimeMs = 0L
            val touchSlop = viewConfiguration.touchSlop
            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
            val doubleTapTimeout = viewConfiguration.doubleTapTimeoutMillis
            var activeMode = MODE_UNDECIDED
            var gestureInProgress = false
            try {
                coroutineScope {
                    var pendingTapJob: Job? = null
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        pendingTapJob?.cancel()
                        pendingTapJob = null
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
                            if (!longPressEnabled) return@launch
                            delay(longPressTimeout)
                            if (pointerActive && mode == MODE_UNDECIDED) {
                                mode = MODE_LONG_PRESS
                                activeMode = MODE_LONG_PRESS
                                tapState.lastTapUpTimeMs = 0L
                                tapState.firstTapPosition = null
                                currentHandlers.onLongPressStart()
                            }
                        }
                        while (pointerActive) {
                            val event = awaitPointerEvent()
                            val foreignPointerPressed = event.changes.any { it.id != down.id && it.pressed }
                            if (foreignPointerPressed || event.changes.count { it.pressed } > 1) {
                                longPressJob.cancel()
                                tapState.lastTapUpTimeMs = 0L
                                tapState.firstTapPosition = null
                                tapState.firstTapWidth = 0f
                                when (mode) {
                                    MODE_HORIZONTAL -> currentHandlers.onHorizontalDragCancel()
                                    MODE_VERTICAL -> currentHandlers.onVerticalDragCancel()
                                    MODE_LONG_PRESS -> currentHandlers.onLongPressCancel()
                                    else -> Unit
                                }
                                activeMode = MODE_UNDECIDED
                                mode = MODE_MULTI_TOUCH
                                event.changes.forEach { it.consume() }
                                pointerActive = false
                                break
                            }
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
                                tapState.lastTapUpTimeMs = 0L
                                tapState.firstTapPosition = null
                                val isHorizontal = abs(totalDx) > abs(totalDy)
                                mode = when {
                                    isHorizontal && !horizontalSeekEnabled -> MODE_IGNORED
                                    isHorizontal -> MODE_HORIZONTAL
                                    else -> MODE_VERTICAL
                                }
                                activeMode = mode
                                when (mode) {
                                    MODE_HORIZONTAL -> {
                                        currentHandlers.onHorizontalDragStart()
                                        currentHandlers.onHorizontalDrag(totalDx / width)
                                    }

                                    MODE_VERTICAL -> {
                                        currentHandlers.onVerticalDragStart(downPosition.x < width / 2f)
                                        currentHandlers.onVerticalDrag(totalDy / height)
                                    }

                                    else -> Unit
                                }
                                change.consume()
                            } else if (mode == MODE_HORIZONTAL) {
                                currentHandlers.onHorizontalDrag(totalDx / width)
                                change.consume()
                            } else if (mode == MODE_VERTICAL) {
                                currentHandlers.onVerticalDrag(totalDy / height)
                                change.consume()
                            } else if (mode == MODE_LONG_PRESS || mode == MODE_IGNORED) {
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

                            MODE_IGNORED, MODE_MULTI_TOUCH -> Unit

                            else -> {
                                val isDoubleTap = doubleTapEnabled &&
                                    tapState.lastTapUpTimeMs != 0L &&
                                    down.uptimeMillis - tapState.lastTapUpTimeMs in 0..doubleTapTimeout
                                if (isDoubleTap) {
                                    val tapPosition = tapState.firstTapPosition ?: downPosition
                                    val tapWidth = tapState.firstTapWidth.takeIf { it > 0f } ?: width
                                    tapState.lastTapUpTimeMs = 0L
                                    tapState.firstTapPosition = null
                                    tapState.firstTapWidth = 0f
                                    currentHandlers.onDoubleTap(tapPosition, tapWidth)
                                } else if (doubleTapEnabled) {
                                    tapState.lastTapUpTimeMs = lastEventTimeMs
                                    tapState.firstTapPosition = downPosition
                                    tapState.firstTapWidth = width
                                    val expectedTapTime = lastEventTimeMs
                                    pendingTapJob = launch {
                                        delay(doubleTapTimeout)
                                        if (tapState.lastTapUpTimeMs == expectedTapTime) {
                                            tapState.lastTapUpTimeMs = 0L
                                            tapState.firstTapPosition = null
                                            tapState.firstTapWidth = 0f
                                            currentHandlers.onTap()
                                        }
                                    }
                                } else {
                                    tapState.lastTapUpTimeMs = 0L
                                    tapState.firstTapPosition = null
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
private const val MODE_IGNORED = 4
private const val MODE_MULTI_TOUCH = 5
