/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库与 kotlin.math.roundToInt
[OUTPUT]: 导出 VolumeGainPolicy（0–200% 应用内音量、拖拽调节、关键档位磁吸、播放器音量与软件增益拆分、PCM16 与 PCM Float 增益与削波）
[POS]: domain 层的应用内音量规则。低于 100% 用播放器音量衰减以突破系统最小音量限制；高于 100% 用软件增益突破系统最大音量限制。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import kotlin.math.roundToInt

object VolumeGainPolicy {
    const val MIN_LEVEL: Float = 0f
    const val MAX_LEVEL: Float = 2f
    const val DEFAULT_LEVEL: Float = 1f
    const val DRAG_RANGE: Float = 2f
    const val KEY_LEVEL_SNAP_THRESHOLD: Float = 0.02f

    private val KEY_LEVELS: List<Float> = listOf(MIN_LEVEL, DEFAULT_LEVEL, MAX_LEVEL)

    fun clampLevel(level: Float): Float {
        if (level.isNaN()) return DEFAULT_LEVEL
        return level.coerceIn(MIN_LEVEL, MAX_LEVEL)
    }

    /** 音量滑杆靠近 0% / 100% / 200% 时吸附到整数关键档位。 */
    fun snapToKeyLevel(level: Float, threshold: Float = KEY_LEVEL_SNAP_THRESHOLD): Float {
        if (level.isNaN()) return DEFAULT_LEVEL
        val clamped = clampLevel(level)
        val nearest = KEY_LEVELS.minByOrNull { kotlin.math.abs(it - clamped) } ?: return clamped
        return if (kotlin.math.abs(nearest - clamped) <= threshold.coerceAtLeast(0f)) nearest else clamped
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

    /** PCM Float 采样放大并削波到 [-1, 1]；非有限采样归零，非有限增益回退为 1，负增益归零。 */
    fun applyGainPcmFloat(sample: Float, gain: Float): Float {
        if (!sample.isFinite()) return 0f
        val safeGain = if (gain.isFinite()) gain.coerceAtLeast(0f) else 1f
        if (safeGain == 0f) return 0f
        return (sample * safeGain).coerceIn(-1f, 1f)
    }
}
