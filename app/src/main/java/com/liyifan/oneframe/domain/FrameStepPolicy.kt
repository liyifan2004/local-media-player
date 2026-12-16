/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库与 kotlin.math.roundToLong
[OUTPUT]: 导出 FrameStepPolicy（帧率清洗、单帧毫秒换算与逐帧步进目标位置夹取）与常量 DEFAULT_FRAME_RATE、MIN_FRAME_RATE、MAX_FRAME_RATE
[POS]: domain 层的视频逐帧步进纯规则。PlayerScreenActions 读取视频轨帧率后调用它计算目标位置；Progress 夹取到 [0, duration]。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import kotlin.math.roundToLong

object FrameStepPolicy {
    const val DEFAULT_FRAME_RATE: Float = 30f
    const val MIN_FRAME_RATE: Float = 1f
    const val MAX_FRAME_RATE: Float = 240f
    private const val MILLIS_PER_SECOND: Double = 1_000.0

    /** 清洗帧率：缺失、非有限、低于 1fps 或高于 240fps 时回退 30fps。 */
    fun sanitizeFrameRate(frameRate: Float?): Float {
        if (frameRate == null) return DEFAULT_FRAME_RATE
        if (!frameRate.isFinite()) return DEFAULT_FRAME_RATE
        if (frameRate < MIN_FRAME_RATE) return DEFAULT_FRAME_RATE
        if (frameRate > MAX_FRAME_RATE) return DEFAULT_FRAME_RATE
        return frameRate
    }

    /** 单帧时长毫秒：按清洗后的帧率四舍五入，至少 1ms（30fps→33ms，25fps→40ms，60fps→17ms）。 */
    fun frameDurationMs(frameRate: Float?): Long {
        val safeFrameRate = sanitizeFrameRate(frameRate)
        return (MILLIS_PER_SECOND / safeFrameRate).roundToLong().coerceAtLeast(1L)
    }

    /** 逐帧步进目标位置：按 direction 正负以帧为单位偏移并夹取到 [0, durationMs]（未知时长仅保证 >=0）。 */
    fun stepTargetMs(
        currentPositionMs: Long,
        durationMs: Long,
        direction: Int,
        frameRate: Float?,
    ): Long {
        val deltaMs = frameDurationMs(frameRate) * direction.toLong()
        val target = saturatingAdd(currentPositionMs, deltaMs)
        return if (durationMs > 0L) {
            target.coerceIn(0L, durationMs)
        } else {
            target.coerceAtLeast(0L)
        }
    }

    private fun saturatingAdd(left: Long, right: Long): Long = when {
        right > 0L && left > Long.MAX_VALUE - right -> Long.MAX_VALUE
        right < 0L && left < Long.MIN_VALUE - right -> Long.MIN_VALUE
        else -> left + right
    }
}
