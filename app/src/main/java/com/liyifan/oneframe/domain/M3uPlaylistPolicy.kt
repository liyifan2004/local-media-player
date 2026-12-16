/*
[INPUT]: 依赖 java.text.SimpleDateFormat、java.util.Date、java.util.Locale、java.util.TimeZone 与 Kotlin 标准库
[OUTPUT]: 导出 M3uEntry 与 M3uPlaylistPolicy（buildM3u、sanitizeTitle、sanitizeUri、durationSeconds、sanitizeFileNameStem、suggestedFileName 与格式常量）
[POS]: domain 层的 M3U8 播放列表导出纯规则。FolderPlaylistExporter 用它生成 UTF-8 播放列表文本与安全文件名；不依赖 Android。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class M3uEntry(
    val title: String,
    val uri: String,
    val durationMs: Long = -1L,
)

object M3uPlaylistPolicy {
    const val HEADER: String = "#EXTM3U"
    const val FALLBACK_TITLE: String = "未命名媒体"
    const val FALLBACK_FILE_NAME_STEM: String = "播放列表"
    const val MAX_TITLE_CODE_POINTS: Int = 120
    const val MAX_FILE_NAME_STEM_CODE_POINTS: Int = 40
    const val FILE_NAME_TIMESTAMP_PATTERN: String = "yyyyMMdd_HHmm"
    const val FILE_EXTENSION: String = "m3u8"
    const val UNKNOWN_DURATION_SECONDS: Long = -1L

    private val ILLEGAL_FILE_NAME_CHARACTERS: Set<Char> =
        setOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')

    private val WHITESPACE_PATTERN = Regex("\\s+")

    fun buildM3u(entries: List<M3uEntry>): String {
        val builder = StringBuilder()
        builder.append(HEADER).append('\n')
        for (entry in entries) {
            val uri = sanitizeUri(entry.uri) ?: continue
            val title = sanitizeTitle(entry.title)
            val seconds = durationSeconds(entry.durationMs)
            builder.append("#EXTINF:").append(seconds).append(',').append(title).append('\n')
            builder.append(uri).append('\n')
        }
        return builder.toString()
    }

    fun durationSeconds(durationMs: Long): Long =
        if (durationMs <= 0L) UNKNOWN_DURATION_SECONDS else durationMs / 1_000L

    fun sanitizeTitle(title: String): String {
        val builder = StringBuilder(title.length)
        for (character in title) {
            val isControl = character.code < 0x20 || character.code == 0x7F
            builder.append(if (isControl) ' ' else character)
        }
        val normalized = builder.toString()
            .replace(WHITESPACE_PATTERN, " ")
            .trim()
        if (normalized.isEmpty()) return FALLBACK_TITLE
        return truncateCodePoints(normalized, MAX_TITLE_CODE_POINTS)
            .trimEnd()
            .ifEmpty { FALLBACK_TITLE }
    }

    fun sanitizeUri(uri: String): String? {
        val trimmed = uri.trim()
        if (trimmed.isEmpty()) return null
        for (character in trimmed) {
            val isControl = character.code < 0x20 || character.code == 0x7F
            if (isControl) return null
        }
        return trimmed
    }

    fun sanitizeFileNameStem(fileName: String): String {
        val builder = StringBuilder(fileName.length)
        for (character in fileName) {
            if (character in ILLEGAL_FILE_NAME_CHARACTERS) continue
            val isControl = character.code < 0x20 || character.code == 0x7F
            builder.append(if (isControl) ' ' else character)
        }
        val normalized = builder.toString()
            .replace(WHITESPACE_PATTERN, " ")
            .trim { it.isWhitespace() || it == '.' }
        if (normalized.isEmpty()) return FALLBACK_FILE_NAME_STEM
        return truncateCodePoints(normalized, MAX_FILE_NAME_STEM_CODE_POINTS)
            .trimEnd { it.isWhitespace() || it == '.' }
            .ifEmpty { FALLBACK_FILE_NAME_STEM }
    }

    fun suggestedFileName(
        folderName: String,
        nowMs: Long,
        timeZone: TimeZone,
    ): String {
        val formatter = SimpleDateFormat(FILE_NAME_TIMESTAMP_PATTERN, Locale.US).apply {
            this.timeZone = timeZone
        }
        val timestamp = formatter.format(Date(nowMs))
        return "${sanitizeFileNameStem(folderName)}_$timestamp.$FILE_EXTENSION"
    }

    private fun truncateCodePoints(text: String, maxCodePoints: Int): String {
        if (text.codePointCount(0, text.length) <= maxCodePoints) return text
        val endIndex = text.offsetByCodePoints(0, maxCodePoints)
        return text.substring(0, endIndex)
    }
}
