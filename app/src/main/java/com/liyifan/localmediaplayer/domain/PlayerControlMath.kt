/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库与 java.lang.Math
[OUTPUT]: 导出 PlayerControlMath（手势进度拖动、亮度调节、音量调节的纯计算规则）
[POS]: domain 层的播放器手势计算规则。PlayerScreen 的手势层把位移换算后调用它；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

import kotlin.math.roundToInt

object PlayerControlMath {
    /** 横向滑动手势：整屏宽度对应整个时长，从起始位置按比例偏移并夹在 [0, durationMs]。 */
    fun seekTargetMs(startPositionMs: Long, durationMs: Long, dxFraction: Float): Long {
        if (durationMs <= 0L) return 0L
        val target = startPositionMs + (dxFraction * durationMs).toLong()
        return target.coerceIn(0L, durationMs)
    }

    /** 垂直滑动手势：向上（负位移比例）提高亮度，向下降低，范围 [0.01, 1]。 */
    fun adjustBrightness(startBrightness: Float, dyFraction: Float): Float =
        (startBrightness - dyFraction).coerceIn(0.01f, 1f)

    /** 垂直滑动手势：向上（负位移比例）提高音量，向下降低，结果为整数档位并夹在 [0, maxIndex]。 */
    fun adjustVolumeIndex(startIndex: Int, dyFraction: Float, maxIndex: Int): Int {
        if (maxIndex <= 0) return 0
        return (startIndex - dyFraction * maxIndex).roundToInt().coerceIn(0, maxIndex)
    }
}
