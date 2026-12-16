/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 AbRepeatState、AbRepeatError 与 AbRepeatPolicy（A/B 点设置与校验、最小间隔、循环激活与触发判定、显示格式化与清除）
[POS]: domain 层的 A-B 循环片段规则。PlayerScreen 持有 AbRepeatState 并在进度快照越过 B 点时跳回 A 点，QueueSheetContent 显示 A/B 点并触发设置与清除。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

data class AbRepeatState(
    val aMs: Long? = null,
    val bMs: Long? = null,
)

enum class AbRepeatError {
    NO_A_POINT,
    INVALID_POSITION,
    EXCEEDS_DURATION,
    TOO_CLOSE_TO_A,
}

object AbRepeatPolicy {
    const val MIN_GAP_MS: Long = 1_000L

    fun start(): AbRepeatState = AbRepeatState()

    fun clear(): AbRepeatState = AbRepeatState()

    fun isActive(state: AbRepeatState): Boolean {
        val a = state.aMs ?: return false
        val b = state.bMs ?: return false
        return b > a
    }

    fun validateA(positionMs: Long, durationMs: Long?): AbRepeatError? {
        if (positionMs < 0L) return AbRepeatError.INVALID_POSITION
        if (isKnownDuration(durationMs) && positionMs > durationMs!!) {
            return AbRepeatError.EXCEEDS_DURATION
        }
        return null
    }

    fun setA(
        state: AbRepeatState,
        positionMs: Long,
        durationMs: Long? = null,
    ): AbRepeatState? {
        if (validateA(positionMs, durationMs) != null) return null
        return AbRepeatState(aMs = positionMs, bMs = null)
    }

    fun validateB(
        state: AbRepeatState,
        positionMs: Long,
        durationMs: Long? = null,
    ): AbRepeatError? {
        val a = state.aMs ?: return AbRepeatError.NO_A_POINT
        if (positionMs < 0L) return AbRepeatError.INVALID_POSITION
        if (isKnownDuration(durationMs) && positionMs > durationMs!!) {
            return AbRepeatError.EXCEEDS_DURATION
        }
        if (positionMs - a < MIN_GAP_MS) return AbRepeatError.TOO_CLOSE_TO_A
        return null
    }

    fun setB(
        state: AbRepeatState,
        positionMs: Long,
        durationMs: Long? = null,
    ): AbRepeatState? {
        if (validateB(state, positionMs, durationMs) != null) return null
        return state.copy(bMs = positionMs)
    }

    fun shouldLoop(positionMs: Long, state: AbRepeatState): Boolean {
        if (!isActive(state)) return false
        val b = state.bMs ?: return false
        return positionMs >= b
    }

    fun formatPoint(positionMs: Long?, formatTime: (Long) -> String): String =
        positionMs?.let(formatTime) ?: "--:--"

    fun displayRange(state: AbRepeatState, formatTime: (Long) -> String): String =
        "A ${formatPoint(state.aMs, formatTime)} · B ${formatPoint(state.bMs, formatTime)}"

    private fun isKnownDuration(durationMs: Long?): Boolean =
        durationMs != null && durationMs > 0L
}
