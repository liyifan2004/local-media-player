/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库与 kotlin.math.abs
[OUTPUT]: 导出 PipAspectRatio（规范化宽高比）与 PipAspectPolicy（画中画宽高比计算、Android PiP 允许范围夹取与未知尺寸回退）
[POS]: domain 层的画中画宽高比纯规则。PlayerScreen 进入画中画时把 ExoPlayer 视频尺寸交给它换算为 Rational 分子分母。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import kotlin.math.abs

data class PipAspectRatio(val width: Int, val height: Int) {
    val ratio: Float get() = width.toFloat() / height.toFloat()
}

object PipAspectPolicy {
    /** Android 系统 PiP 允许的最小宽高比（1 / 2.39）。 */
    const val MIN_ASPECT_RATIO: Float = 0.418410f

    /** Android 系统 PiP 允许的最大宽高比。 */
    const val MAX_ASPECT_RATIO: Float = 2.39f

    private const val MIN_NUMERATOR: Int = 100
    private const val MIN_DENOMINATOR: Int = 239
    private const val MAX_NUMERATOR: Int = 239
    private const val MAX_DENOMINATOR: Int = 100

    val FALLBACK: PipAspectRatio = PipAspectRatio(16, 9)

    /** 未知尺寸（<= 0）回退 16:9；超出系统允许范围的超宽/超窄视频夹取到边界；其余约分保留。 */
    fun computeAspectRatio(width: Int, height: Int): PipAspectRatio {
        if (width <= 0 || height <= 0) return FALLBACK
        val ratio = width.toDouble() / height.toDouble()
        return when {
            ratio > MAX_ASPECT_RATIO -> reduced(MAX_NUMERATOR, MAX_DENOMINATOR)
            ratio < MIN_ASPECT_RATIO -> reduced(MIN_NUMERATOR, MIN_DENOMINATOR)
            else -> reduced(width, height)
        }
    }

    private fun reduced(width: Int, height: Int): PipAspectRatio {
        val divisor = gcd(width, height)
        return PipAspectRatio(width / divisor, height / divisor)
    }

    private fun gcd(first: Int, second: Int): Int {
        var a = abs(first)
        var b = abs(second)
        while (b != 0) {
            val remainder = a % b
            a = b
            b = remainder
        }
        return if (a == 0) 1 else a
    }
}
