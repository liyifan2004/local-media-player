/*
[INPUT]: 依赖 java.text.SimpleDateFormat、java.util.Date、java.util.Locale、java.util.TimeZone 与 Kotlin 标准库；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 M3uEntry、M3uMatchResult 与 M3uPlaylistPolicy（buildM3u、parseM3u、matchEntries、sanitizeTitle、sanitizeUri、durationSeconds、sanitizeFileNameStem、suggestedFileName（默认回退词经 UserFacingText 读取资源，并接受可选本地化回退标题/文件名主干）与格式/安全上限常量）
[POS]: domain 层的 M3U8 播放列表纯规则。buildM3u、sanitizeFileNameStem 与 suggestedFileName 供 FolderPlaylistExporter 生成 UTF-8 文本与文件名；parseM3u 与 matchEntries 供 FolderPlaylistImporter 解析导入文件并按 URI 顺序匹配当前文件夹媒体；不依赖 Android。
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

data class M3uMatchResult(
    val matched: List<M3uEntry>,
    val unmatchedCount: Int,
    val duplicateCount: Int = 0,
)

object M3uPlaylistPolicy {
    const val HEADER: String = "#EXTM3U"
    val FALLBACK_TITLE: String get() = UserFacingText.string(DomainStringKey.UNTITLED_MEDIA)
    val FALLBACK_FILE_NAME_STEM: String
        get() = UserFacingText.string(DomainStringKey.PLAYLIST_FILE_STEM)
    const val MAX_TITLE_CODE_POINTS: Int = 120
    const val MAX_FILE_NAME_STEM_CODE_POINTS: Int = 40
    const val MAX_ENTRY_COUNT: Int = 2_000
    const val MAX_LINE_LENGTH: Int = 4_096
    const val FILE_NAME_TIMESTAMP_PATTERN: String = "yyyyMMdd_HHmm"
    const val FILE_EXTENSION: String = "m3u8"
    const val UNKNOWN_DURATION_SECONDS: Long = -1L
    const val UNKNOWN_DURATION_MS: Long = -1L

    private const val EXTINF_PREFIX = "#EXTINF:"
    private const val BOM = "\uFEFF"

    private val ILLEGAL_FILE_NAME_CHARACTERS: Set<Char> =
        setOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')

    private val WHITESPACE_PATTERN = Regex("\\s+")

    fun buildM3u(
        entries: List<M3uEntry>,
        fallbackTitle: String = UserFacingText.string(DomainStringKey.UNTITLED_MEDIA),
    ): String {
        val builder = StringBuilder()
        builder.append(HEADER).append('\n')
        for (entry in entries) {
            val uri = sanitizeUri(entry.uri) ?: continue
            val title = sanitizeTitle(entry.title, fallbackTitle)
            val seconds = durationSeconds(entry.durationMs)
            builder.append("#EXTINF:").append(seconds).append(',').append(title).append('\n')
            builder.append(uri).append('\n')
        }
        return builder.toString()
    }

    fun parseM3u(text: String): List<M3uEntry> {
        if (text.isEmpty()) return emptyList()
        val content = text.removePrefix(BOM)
        val entries = ArrayList<M3uEntry>()
        var hasPending = false
        var pendingTitle = ""
        var pendingDurationMs = UNKNOWN_DURATION_MS
        for (rawLine in content.lineSequence()) {
            if (entries.size >= MAX_ENTRY_COUNT) break
            val line = rawLine.removeSuffix("\r")
            if (line.length > MAX_LINE_LENGTH) {
                hasPending = false
                pendingTitle = ""
                pendingDurationMs = UNKNOWN_DURATION_MS
                continue
            }
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            if (trimmed.startsWith("#")) {
                if (trimmed.startsWith(EXTINF_PREFIX, ignoreCase = true)) {
                    val parsed = parseExtInf(trimmed.substring(EXTINF_PREFIX.length))
                    hasPending = true
                    pendingTitle = parsed.first
                    pendingDurationMs = parsed.second
                }
                continue
            }
            val uri = sanitizeUri(trimmed)
            if (uri == null) {
                hasPending = false
                pendingTitle = ""
                pendingDurationMs = UNKNOWN_DURATION_MS
                continue
            }
            entries += M3uEntry(
                title = if (hasPending) pendingTitle else "",
                uri = uri,
                durationMs = if (hasPending) pendingDurationMs else UNKNOWN_DURATION_MS,
            )
            hasPending = false
            pendingTitle = ""
            pendingDurationMs = UNKNOWN_DURATION_MS
        }
        return entries
    }

    fun matchEntries(entries: List<M3uEntry>, libraryUris: Set<String>): M3uMatchResult {
        if (entries.isEmpty()) return M3uMatchResult(emptyList(), 0, 0)
        val normalizedLibrary = HashSet<String>(libraryUris.size)
        for (uri in libraryUris) {
            sanitizeUri(uri)?.let { normalizedLibrary += it }
        }
        val matched = ArrayList<M3uEntry>()
        val seen = HashSet<String>()
        var unmatchedCount = 0
        var duplicateCount = 0
        for (entry in entries) {
            val uri = sanitizeUri(entry.uri)
            if (uri == null || uri !in normalizedLibrary) {
                unmatchedCount++
                continue
            }
            if (!seen.add(uri)) {
                duplicateCount++
                continue
            }
            matched += entry.copy(uri = uri)
        }
        return M3uMatchResult(
            matched = matched,
            unmatchedCount = unmatchedCount,
            duplicateCount = duplicateCount,
        )
    }

    fun durationSeconds(durationMs: Long): Long =
        if (durationMs <= 0L) UNKNOWN_DURATION_SECONDS else durationMs / 1_000L

    fun sanitizeTitle(
        title: String,
        fallbackTitle: String = UserFacingText.string(DomainStringKey.UNTITLED_MEDIA),
    ): String =
        normalizeTitle(title).ifEmpty { fallbackTitle.ifBlank { FALLBACK_TITLE } }

    private fun normalizeTitle(title: String): String {
        val builder = StringBuilder(title.length)
        for (character in title) {
            val isControl = character.code < 0x20 || character.code == 0x7F
            builder.append(if (isControl) ' ' else character)
        }
        val normalized = builder.toString()
            .replace(WHITESPACE_PATTERN, " ")
            .trim()
        if (normalized.isEmpty()) return ""
        return truncateCodePoints(normalized, MAX_TITLE_CODE_POINTS).trimEnd()
    }

    private fun parseExtInf(payload: String): Pair<String, Long> {
        val commaIndex = payload.indexOf(',')
        val durationText = if (commaIndex >= 0) payload.substring(0, commaIndex) else payload
        val rawTitle = if (commaIndex >= 0) payload.substring(commaIndex + 1) else ""
        return normalizeTitle(rawTitle) to parseDurationMs(durationText)
    }

    private fun parseDurationMs(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return UNKNOWN_DURATION_MS
        val seconds = trimmed.toLongOrNull()
            ?: trimmed.toDoubleOrNull()?.takeIf { it.isFinite() }?.toLong()
            ?: return UNKNOWN_DURATION_MS
        if (seconds < 0L) return UNKNOWN_DURATION_MS
        return if (seconds > Long.MAX_VALUE / 1_000L) Long.MAX_VALUE else seconds * 1_000L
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

    fun sanitizeFileNameStem(
        fileName: String,
        fallbackStem: String = UserFacingText.string(DomainStringKey.PLAYLIST_FILE_STEM),
    ): String {
        val fallback = fallbackStem.ifBlank { FALLBACK_FILE_NAME_STEM }
        val builder = StringBuilder(fileName.length)
        for (character in fileName) {
            if (character in ILLEGAL_FILE_NAME_CHARACTERS) continue
            val isControl = character.code < 0x20 || character.code == 0x7F
            builder.append(if (isControl) ' ' else character)
        }
        val normalized = builder.toString()
            .replace(WHITESPACE_PATTERN, " ")
            .trim { it.isWhitespace() || it == '.' }
        if (normalized.isEmpty()) return fallback
        return truncateCodePoints(normalized, MAX_FILE_NAME_STEM_CODE_POINTS)
            .trimEnd { it.isWhitespace() || it == '.' }
            .ifEmpty { fallback }
    }

    fun suggestedFileName(
        folderName: String,
        nowMs: Long,
        timeZone: TimeZone,
        fallbackStem: String = UserFacingText.string(DomainStringKey.PLAYLIST_FILE_STEM),
    ): String {
        val formatter = SimpleDateFormat(FILE_NAME_TIMESTAMP_PATTERN, Locale.US).apply {
            this.timeZone = timeZone
        }
        val timestamp = formatter.format(Date(nowMs))
        return "${sanitizeFileNameStem(folderName, fallbackStem)}_$timestamp.$FILE_EXTENSION"
    }

    private fun truncateCodePoints(text: String, maxCodePoints: Int): String {
        if (text.codePointCount(0, text.length) <= maxCodePoints) return text
        val endIndex = text.offsetByCodePoints(0, maxCodePoints)
        return text.substring(0, endIndex)
    }
}
