/*
[INPUT]: 依赖 Compose foundation（LocalIndication、focusable、indication、interaction.MutableInteractionSource/PressInteraction、gestures.awaitEachGesture/awaitFirstDown）、runtime（Composable、remember、rememberUpdatedState）、ui（Modifier、pointerInput、semantics role/onClick/semantics、Role）、ui.input.key（Key、KeyEventType、key、onKeyEvent、type）、kotlinx.coroutines（coroutineScope、launch、delay）；依赖 domain.PlayerControlMath 的长按重复时序常量
[OUTPUT]: 导出 Modifier.seekPressRepeat(enabled, onClickLabel, onClick) 修饰符
[POS]: ui/player 步长键的按下/长按交互层。PlayerControls.SeekStepButton 用它替换 clickable：按下立即执行一次跳转，按住达到阈值后按固定间隔重复跳转，松手或指针取消立即停止；D-pad 确认键（方向中键/回车/空格）在聚焦时触发单次跳转并消费事件；语义 onClick 独立服务 TalkBack 单次跳转，不参与指针手势，避免双触发。保留按压涟漪与合并语义。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.liyifan.oneframe.domain.PlayerControlMath
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Modifier.seekPressRepeat(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val currentOnClick = rememberUpdatedState(onClick)
    val currentOnClickLabel = rememberUpdatedState(onClickLabel)
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    return this
        .indication(interactionSource, indication)
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            coroutineScope {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val press = PressInteraction.Press(down.position)
                    interactionSource.tryEmit(press)
                    down.consume()
                    currentOnClick.value()
                    var repeating = true
                    val repeatJob = launch {
                        delay(PlayerControlMath.PRESS_REPEAT_DELAY_MS)
                        while (repeating) {
                            currentOnClick.value()
                            delay(PlayerControlMath.PRESS_REPEAT_INTERVAL_MS)
                        }
                    }
                    var completed = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                change?.consume()
                                break
                            }
                            change.consume()
                        }
                        completed = true
                    } finally {
                        repeating = false
                        repeatJob.cancel()
                        interactionSource.tryEmit(
                            if (completed) {
                                PressInteraction.Release(press)
                            } else {
                                PressInteraction.Cancel(press)
                            },
                        )
                    }
                }
            }
        }
        .semantics(mergeDescendants = true) {
            if (enabled) {
                role = Role.Button
                onClick(label = currentOnClickLabel.value) {
                    currentOnClick.value()
                    true
                }
            }
        }
        .onKeyEvent { event ->
            if (!enabled || !event.key.isActivateKey()) return@onKeyEvent false
            if (event.type == KeyEventType.KeyDown) {
                currentOnClick.value()
            }
            true
        }
        .focusable()
}

private fun Key.isActivateKey(): Boolean = this == Key.DirectionCenter ||
    this == Key.Enter ||
    this == Key.NumPadEnter ||
    this == Key.Spacebar
