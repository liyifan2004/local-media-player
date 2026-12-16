/*
[INPUT]: 依赖 android.os.SystemClock；依赖 Compose 图标 Icons.Rounded.Timer；依赖 domain.SleepTimerOption、domain.SleepTimerPolicy、domain.SleepTimerState；依赖同包 PlayerSleepTimerState、PlayerScreenState、PlayerHud
[OUTPUT]: 导出 internal PlayerSleepTimerActions（定时停止预设选择与自定义分钟选择两个回调）
[POS]: ui/player 的定时停止动作委托。PlayerScreenActions 构造它并把 selectSleepTimer、selectCustomSleepTimer 原样转发给定时弹层绑定；状态写入 sleepTimer、HUD 经 showHud，弹层关闭与触控计数由本委托处理。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.os.SystemClock
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timer
import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState

internal class PlayerSleepTimerActions(
    private val sleepTimer: PlayerSleepTimerState,
    private val ui: PlayerScreenState,
    private val showHud: (PlayerHud) -> Unit,
    private val touchControls: () -> Unit,
) {
    private fun applySleepTimerState(newState: SleepTimerState, nowElapsedRealtimeMs: Long, label: String) {
        sleepTimer.optionKey = newState.option?.name
        sleepTimer.deadlineMs = newState.deadlineElapsedRealtimeMs
        sleepTimer.customMinutes = newState.customMinutes
        sleepTimer.remainingText = newState.deadlineElapsedRealtimeMs?.let { deadline ->
            SleepTimerPolicy.formatRemaining(deadline - nowElapsedRealtimeMs)
        }
        showHud(PlayerHud(Icons.Rounded.Timer, label))
    }

    val selectSleepTimer: (SleepTimerOption?) -> Unit = { option ->
        if (option == null) {
            sleepTimer.clear()
            showHud(PlayerHud(Icons.Rounded.Timer, "已关闭定时停止"))
        } else {
            val now = SystemClock.elapsedRealtime()
            if (option == SleepTimerOption.CUSTOM) {
                val newState = SleepTimerPolicy.startCustom(SleepTimerPolicy.CUSTOM_DEFAULT_MINUTES, now)
                applySleepTimerState(
                    newState = newState,
                    nowElapsedRealtimeMs = now,
                    label = "定时停止 · ${newState.customMinutes} 分钟",
                )
            } else {
                val newState = SleepTimerPolicy.start(option, now)
                val label = when (option) {
                    SleepTimerOption.END_OF_CURRENT -> "播完当前媒体后停止"
                    else -> "定时停止 · ${option.durationMinutes} 分钟"
                }
                applySleepTimerState(newState, now, label)
            }
        }
        ui.timerSheetVisible = false
        ui.interactionTick++
    }

    val selectCustomSleepTimer: (Int) -> Unit = { minutes ->
        val now = SystemClock.elapsedRealtime()
        val clamped = SleepTimerPolicy.clampCustomMinutes(minutes)
        val newState = SleepTimerPolicy.startCustom(clamped, now)
        applySleepTimerState(newState, now, "定时停止 · $clamped 分钟")
        ui.timerSheetVisible = false
        ui.interactionTick++
    }
}
