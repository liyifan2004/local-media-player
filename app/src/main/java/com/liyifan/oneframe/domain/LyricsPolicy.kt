/*
[INPUT]: 依赖 Kotlin 标准库（正则、稳定排序）与 java.util.Locale
[OUTPUT]: 导出 LrcLine 数据类与 LyricsPolicy（parseLrc、currentLineIndex、nextLine）
[POS]: domain 层的 LRC 外挂歌词纯规则。parseLrc 把带时间标签的文本解析为按时间升序稳定的歌词行并应用文件内 offset；currentLineIndex 用二分查找当前播放位置命中的行，nextLine 返回下一行或前奏首行；ui/player 的歌词控制器与音频页歌词展示只经此规则计算。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

data class LrcLine(
    val timestampMs: Long,
    val text: String,
)

object LyricsPolicy {
    private val LINE_SEPARATOR = Regex("\\r\\n|\\r|\\n")
    private val LEADING_TAG = Regex("^\\s*\\[([^\\]]*)]")
    private val TIME_TAG = Regex("^(\\d{1,4}):(\\d{1,2})(?:\\.(\\d{1,3}))?$")
    private val OFFSET_TAG = Regex("^offset\\s*:\\s*([+-]?\\d+)$", RegexOption.IGNORE_CASE)

    private data class RawEntry(val timestampMs: Long, val text: String)

    /**
     * 解析 LRC 文本为按 timestampMs 升序稳定排列的歌词行。
     *
     * - 支持 `[mm:ss]`、`[mm:ss.xx]`（1–3 位小数按位数换算毫秒）与一行多个时间标签。
     * - 忽略元数据标签（如 `[ti:]`/`[ar:]`/`[al:]`/`[by:]`）；`[offset:]` 全部时间标签解析完成后统一调整：
     *   正 offset 让歌词提前（timestampMs - offset），负 offset 延后，结果夹取为不小于 0。
     * - 去除文本首尾空白；保留有有效时间标签的空文本行作为间奏清屏；无有效时间标签的行忽略。
     * - 同时间戳多行保持原文件顺序；兼容 UTF-8 BOM 与 `\r\n`/`\r`/`\n` 换行。
     * - 文件大小与行数上限由调用方约束。
     */
    fun parseLrc(raw: String): List<LrcLine> {
        val content = raw.removePrefix("\uFEFF")
        if (content.isBlank()) return emptyList()
        var offsetMs = 0L
        val entries = mutableListOf<RawEntry>()
        for (line in content.split(LINE_SEPARATOR)) {
            var remaining = line
            val timestamps = mutableListOf<Long>()
            while (true) {
                val tagMatch = LEADING_TAG.find(remaining) ?: break
                val tagContent = tagMatch.groupValues[1].trim()
                val timeMatch = TIME_TAG.matchEntire(tagContent)
                if (timeMatch != null) {
                    parseTimestamp(
                        minuteText = timeMatch.groupValues[1],
                        secondText = timeMatch.groupValues[2],
                        fractionText = timeMatch.groupValues[3],
                    )?.let { timestamps += it }
                } else {
                    val offsetMatch = OFFSET_TAG.matchEntire(tagContent)
                    if (offsetMatch != null) {
                        offsetMatch.groupValues[1].toLongOrNull()?.let { offsetMs = it }
                    }
                }
                remaining = remaining.substring(tagMatch.range.last + 1)
            }
            if (timestamps.isEmpty()) continue
            val lyricText = remaining.trim()
            for (timestamp in timestamps) {
                entries += RawEntry(timestampMs = timestamp, text = lyricText)
            }
        }
        return entries
            .map { entry ->
                LrcLine(
                    timestampMs = (entry.timestampMs - offsetMs).coerceAtLeast(0L),
                    text = entry.text,
                )
            }
            .sortedBy { it.timestampMs }
    }

    /**
     * 返回 positionMs 命中的歌词行下标：无行或位置早于首行返回 -1，
     * 否则返回 timestampMs <= positionMs 的最大下标（重复时间戳取最后一条）。
     * lines 需按 timestampMs 升序（parseLrc 的输出满足）。
     */
    fun currentLineIndex(lines: List<LrcLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var result = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timestampMs <= positionMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }

    /** 返回当前行的下一行；前奏阶段（无当前行）返回首行；无行返回 null。 */
    fun nextLine(lines: List<LrcLine>, positionMs: Long): LrcLine? {
        if (lines.isEmpty()) return null
        val index = currentLineIndex(lines, positionMs)
        return if (index < 0) lines.first() else lines.getOrNull(index + 1)
    }

    private fun parseTimestamp(
        minuteText: String,
        secondText: String,
        fractionText: String,
    ): Long? {
        val minutes = minuteText.toLongOrNull() ?: return null
        val seconds = secondText.toLongOrNull() ?: return null
        if (seconds !in 0L..59L) return null
        val fractionMs = when (fractionText.length) {
            0 -> 0L
            1 -> fractionText.toLong() * 100L
            2 -> fractionText.toLong() * 10L
            3 -> fractionText.toLong()
            else -> return null
        }
        return minutes * 60_000L + seconds * 1_000L + fractionMs
    }
}
