/*
[INPUT]: 不依赖 Android，仅使用 Kotlin 标准库
[OUTPUT]: 导出 ThumbnailFramePolicy（candidateTimesUs、isBlankFrame）
[POS]: data 层的缩略图取帧纯规则。给出按顺序尝试的取帧时间点，并判定一帧是否为黑场或纯色空帧；ThumbnailStore 据此避开黑场，全部为黑场时放弃缩略图改用生成封面
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
*/

package com.liyifan.oneframe.data

internal object ThumbnailFramePolicy {
    const val FIRST_FRAME_TIME_US: Long = 1_000_000L
    private const val FRACTION_TENTH: Double = 0.1
    private const val FRACTION_THREE_TENTHS: Double = 0.3
    private const val FRACTION_HALF: Double = 0.5
    private const val FRACTION_SEVEN_TENTHS: Double = 0.7
    private val FALLBACK_FRACTIONS: List<Double> =
        listOf(FRACTION_TENTH, FRACTION_THREE_TENTHS, FRACTION_HALF, FRACTION_SEVEN_TENTHS)
    private const val MILLIS_TO_MICROS: Long = 1_000L
    private const val MAX_LUMA: Int = 255
    private const val MIN_MEAN_LUMA: Double = 20.0
    private const val MIN_LUMA_RANGE: Int = 16

    /** 取帧时间点（微秒）：先取 1 秒处，再按时长比例取四个点；时长未知时只取 1 秒处。 */
    fun candidateTimesUs(durationMs: Long): List<Long> {
        if (durationMs <= 0L) return listOf(FIRST_FRAME_TIME_US)
        val lastUs = durationMs * MILLIS_TO_MICROS
        val times = LinkedHashSet<Long>()
        times += FIRST_FRAME_TIME_US.coerceAtMost(lastUs)
        FALLBACK_FRACTIONS.forEach { fraction ->
            val timeUs = (lastUs * fraction).toLong()
            if (timeUs > FIRST_FRAME_TIME_US) times += timeUs
        }
        return times.toList()
    }

    /** 黑场或纯色空帧：平均亮度过低，或整帧几乎没有明暗变化。 */
    fun isBlankFrame(luma: IntArray): Boolean {
        if (luma.isEmpty()) return true
        var sum = 0L
        var min = MAX_LUMA
        var max = 0
        luma.forEach { value ->
            sum += value
            if (value < min) min = value
            if (value > max) max = value
        }
        val mean = sum.toDouble() / luma.size
        return mean < MIN_MEAN_LUMA || (max - min) < MIN_LUMA_RANGE
    }
}
