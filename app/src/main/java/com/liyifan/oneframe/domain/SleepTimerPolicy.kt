/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库与 kotlin.math.ceil
[OUTPUT]: 导出 SleepTimerOption（含 CUSTOM）、SleepTimerState（含 customMinutes）、SleepTimerPolicy（自定义分钟夹取、startCustom、定时截止时间、剩余时间、到期判断与倒计时格式化）
[POS]: domain 层的定时停止规则。PlayerScreen 用 elapsedRealtime 截止时间驱动倒计时与到期自动暂停，END_OF_CURRENT 在播完时触发，CUSTOM 由自定义分钟数计算截止时间。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import kotlin.math.ceil

enum class SleepTimerOption(val durationMinutes: Int?) {
    FIFTEEN(15),
    THIRTY(30),
    FORTY_FIVE(45),
    SIXTY(60),
    END_OF_CURRENT(null),
    CUSTOM(null),
}

data class SleepTimerState(
    val option: SleepTimerOption? = null,
    val deadlineElapsedRealtimeMs: Long? = null,
    val customMinutes: Int? = null,
) {
    val isActive: Boolean get() = option != null
}

object SleepTimerPolicy {
    const val FADE_DURATION_MS: Long = 3_000L
    const val FADE_STEPS: Int = 15
    const val FADE_STEP_INTERVAL_MS: Long = FADE_DURATION_MS / FADE_STEPS
    const val CUSTOM_MIN_MINUTES: Int = 1
    const val CUSTOM_MAX_MINUTES: Int = 180
    const val CUSTOM_DEFAULT_MINUTES: Int = 30

    fun clampCustomMinutes(minutes: Int): Int =
        minutes.coerceIn(CUSTOM_MIN_MINUTES, CUSTOM_MAX_MINUTES)

    /** 渐弱进度因子：0ms 为 1f，随耗时线性降到 0f，超出与负值分别夹取到 0f 与 1f。 */
    fun fadeVolumeFactor(elapsedInFadeMs: Long): Float {
        if (elapsedInFadeMs <= 0L) return 1f
        if (elapsedInFadeMs >= FADE_DURATION_MS) return 0f
        return 1f - elapsedInFadeMs.toFloat() / FADE_DURATION_MS.toFloat()
    }

    fun shouldPauseAfterFade(elapsedInFadeMs: Long): Boolean =
        elapsedInFadeMs >= FADE_DURATION_MS

    fun start(option: SleepTimerOption, nowElapsedRealtimeMs: Long): SleepTimerState {
        val durationMinutes = option.durationMinutes
        return SleepTimerState(
            option = option,
            deadlineElapsedRealtimeMs = durationMinutes?.let { nowElapsedRealtimeMs + it * 60_000L },
        )
    }

    fun startCustom(minutes: Int, nowElapsedRealtimeMs: Long): SleepTimerState {
        val clamped = clampCustomMinutes(minutes)
        return SleepTimerState(
            option = SleepTimerOption.CUSTOM,
            deadlineElapsedRealtimeMs = nowElapsedRealtimeMs + clamped * 60_000L,
            customMinutes = clamped,
        )
    }

    fun remainingMs(state: SleepTimerState, nowElapsedRealtimeMs: Long): Long? {
        val deadline = state.deadlineElapsedRealtimeMs ?: return null
        return (deadline - nowElapsedRealtimeMs).coerceAtLeast(0L)
    }

    fun isExpired(state: SleepTimerState, nowElapsedRealtimeMs: Long): Boolean {
        val deadline = state.deadlineElapsedRealtimeMs ?: return false
        return nowElapsedRealtimeMs >= deadline
    }

    fun isEndOfCurrent(state: SleepTimerState): Boolean = state.option == SleepTimerOption.END_OF_CURRENT

    fun formatRemaining(remainingMs: Long): String {
        val totalSeconds = ceil(remainingMs.coerceAtLeast(0L) / 1_000.0).toLong()
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }
}
