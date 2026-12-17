/*
[INPUT]: 依赖 android.content.Context、android.os.SystemClock；依赖 Compose 图标 AppIcons.Timer；依赖 domain.SleepTimerOption、domain.SleepTimerPolicy、domain.SleepTimerState、R.string.player_hud_timer_* 与 player_timer_end_of_current 资源；依赖同包 PlayerSleepTimerCoordinator、PlayerScreenState、PlayerHud、PlayerSheet 与 SleepTimerPersistence
[OUTPUT]: 导出 internal PlayerSleepTimerActions（定时停止预设选择与自定义分钟选择两个回调）
[POS]: ui/player 的定时停止动作委托。PlayerScreenActions 构造它并把 selectSleepTimer、selectCustomSleepTimer 原样转发给定时弹层绑定；状态写入随 PlayerViewModel 存活的 PlayerSleepTimerCoordinator 并持久化 wall-clock 截止时间、立即启动后台倒计时，HUD 经 showHud（文案经 Context 取自字符串资源），弹层关闭与触控计数由本委托处理。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.os.SystemClock
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState

internal class PlayerSleepTimerActions(
    private val context: Context,
    private val sleepTimer: PlayerSleepTimerCoordinator,
    private val ui: PlayerScreenState,
    private val showHud: (PlayerHud) -> Unit,
    private val touchControls: () -> Unit,
) {
    private fun applySleepTimerState(newState: SleepTimerState, nowElapsedRealtimeMs: Long, label: String) {
        val remainingLabel = newState.deadlineElapsedRealtimeMs?.let { deadline ->
            SleepTimerPolicy.formatRemaining(deadline - nowElapsedRealtimeMs)
        }
        sleepTimer.applyTimerState(
            newState = newState,
            remainingLabel = remainingLabel,
            nowElapsedRealtimeMs = nowElapsedRealtimeMs,
            nowWallMs = System.currentTimeMillis(),
        )
        showHud(PlayerHud(AppIcons.Timer, label))
    }

    val selectSleepTimer: (SleepTimerOption?) -> Unit = { option ->
        if (option == null) {
            sleepTimer.clear()
            showHud(PlayerHud(AppIcons.Timer, context.getString(R.string.player_hud_timer_off)))
        } else {
            val now = SystemClock.elapsedRealtime()
            if (option == SleepTimerOption.CUSTOM) {
                val newState = SleepTimerPolicy.startCustom(SleepTimerPolicy.CUSTOM_DEFAULT_MINUTES, now)
                applySleepTimerState(
                    newState = newState,
                    nowElapsedRealtimeMs = now,
                    label = context.getString(
                        R.string.player_hud_timer_set,
                        newState.customMinutes ?: 0,
                    ),
                )
            } else {
                val newState = SleepTimerPolicy.start(option, now)
                val label = when (option) {
                    SleepTimerOption.END_OF_CURRENT ->
                        context.getString(R.string.player_timer_end_of_current)
                    else -> context.getString(
                        R.string.player_hud_timer_set,
                        option.durationMinutes ?: 0,
                    )
                }
                applySleepTimerState(newState, now, label)
            }
        }
        ui.closeSheet(PlayerSheet.TIMER)
        ui.noteInteraction()
    }

    val selectCustomSleepTimer: (Int) -> Unit = { minutes ->
        val now = SystemClock.elapsedRealtime()
        val clamped = SleepTimerPolicy.clampCustomMinutes(minutes)
        val newState = SleepTimerPolicy.startCustom(clamped, now)
        applySleepTimerState(
            newState,
            now,
            context.getString(R.string.player_hud_timer_set, clamped),
        )
        ui.closeSheet(PlayerSheet.TIMER)
        ui.noteInteraction()
    }
}
