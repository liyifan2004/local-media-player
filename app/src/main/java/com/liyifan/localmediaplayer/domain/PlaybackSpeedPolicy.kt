/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库与 kotlin.math.roundToInt
[OUTPUT]: 导出 PlaybackSpeedPolicy（倍速预设、范围夹取、0.05x 微调、长按临时倍速与格式化）
[POS]: domain 层的播放速度规则。PlayerScreen 与播放速度底部弹层、长按 2x 手势与设置持久化共用它。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

import kotlin.math.roundToInt

object PlaybackSpeedPolicy {
    val PRESET_SPEEDS: List<Float> = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f, 4f)
    const val MIN_SPEED: Float = 0.25f
    const val MAX_SPEED: Float = 4f
    const val FINE_STEP: Float = 0.05f
    const val LONG_PRESS_SPEED: Float = 2f

    fun clamp(speed: Float): Float {
        if (speed.isNaN()) return 1f
        return (speed.coerceIn(MIN_SPEED, MAX_SPEED) * 100f).roundToInt() / 100f
    }

    fun adjust(current: Float, delta: Float): Float = clamp(current + delta)

    fun stepUp(current: Float): Float = adjust(current, FINE_STEP)

    fun stepDown(current: Float): Float = adjust(current, -FINE_STEP)

    fun effectiveSpeed(baseSpeed: Float, isLongPressHolding: Boolean): Float =
        if (isLongPressHolding) LONG_PRESS_SPEED else clamp(baseSpeed)

    fun format(speed: Float): String {
        val rounded = clamp(speed)
        return if (rounded == rounded.toInt().toFloat()) {
            "${rounded.toInt()}x"
        } else {
            "${rounded}x"
        }
    }
}
