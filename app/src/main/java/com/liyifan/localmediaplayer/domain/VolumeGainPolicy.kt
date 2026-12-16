/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库与 kotlin.math.roundToInt
[OUTPUT]: 导出 VolumeGainPolicy（0–200% 应用内音量、拖拽调节、播放器音量与软件增益拆分、PCM16 增益与削波）
[POS]: domain 层的应用内音量规则。低于 100% 用播放器音量衰减以突破系统最小音量限制；高于 100% 用软件增益突破系统最大音量限制。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

import kotlin.math.roundToInt

object VolumeGainPolicy {
    const val MIN_LEVEL: Float = 0f
    const val MAX_LEVEL: Float = 2f
    const val DEFAULT_LEVEL: Float = 1f
    const val DRAG_RANGE: Float = 2f

    fun clampLevel(level: Float): Float {
        if (level.isNaN()) return DEFAULT_LEVEL
        return level.coerceIn(MIN_LEVEL, MAX_LEVEL)
    }

    fun adjustByDrag(startLevel: Float, dyFraction: Float): Float =
        clampLevel(startLevel - dyFraction * DRAG_RANGE)

    fun playerVolume(level: Float): Float = clampLevel(level).coerceAtMost(1f)

    fun softwareGain(level: Float): Float {
        val clamped = clampLevel(level)
        return if (clamped > 1f) clamped else 1f
    }

    fun percentLabel(level: Float): String =
        "${(clampLevel(level) * 100f).roundToInt()}%"

    fun applyGainPcm16(sample: Short, gain: Float): Short {
        val safeGain = if (gain.isNaN()) 1f else gain.coerceAtLeast(0f)
        return (sample * safeGain).roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }

    fun applyGain(samples: ShortArray, gain: Float): ShortArray =
        ShortArray(samples.size) { index -> applyGainPcm16(samples[index], gain) }
}
