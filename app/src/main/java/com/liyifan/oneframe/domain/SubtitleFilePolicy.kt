/*
[INPUT]: 依赖同包 PlaybackTrackPolicy 的语言中文名映射，使用 Kotlin 标准库与 java.util.Locale
[OUTPUT]: 导出 SubtitleFilePolicy（inferMimeType、inferLanguage、displayLabel）
[POS]: domain 层的外挂字幕文件规则。PlayerScreen 的文件选择回调据此判定字幕格式、推断语言标签并生成弹层与 HUD 显示标签。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.util.Locale

object SubtitleFilePolicy {
    private const val LABEL_SEPARATOR = " · "
    private const val FALLBACK_LABEL = "外挂字幕"

    private val MIME_TYPES: Map<String, String> = mapOf(
        "srt" to "application/x-subrip",
        "vtt" to "text/vtt",
        "webvtt" to "text/vtt",
        "ssa" to "text/x-ssa",
        "ass" to "text/x-ssa",
        "ttml" to "application/ttml+xml",
        "xml" to "application/ttml+xml",
    )

    private val LANGUAGE_TAGS: Map<String, String> = mapOf(
        "chs" to "zh-Hans",
        "cht" to "zh-Hant",
        "zh" to "zh",
        "chi" to "zh",
        "zho" to "zh",
        "cmn" to "zh",
        "zh-hans" to "zh-Hans",
        "zh-hant" to "zh-Hant",
        "zh-cn" to "zh-Hans",
        "zh-sg" to "zh-Hans",
        "zh-tw" to "zh-Hant",
        "zh-hk" to "zh-Hant",
        "en" to "en",
        "eng" to "en",
        "ja" to "ja",
        "jpn" to "ja",
        "ko" to "ko",
        "kor" to "ko",
    )

    private val QUALIFIER_TOKENS: Set<String> = setOf(
        "forced",
        "default",
        "full",
        "cc",
        "sdh",
        "hi",
        "sub",
        "subs",
        "track",
        "dub",
    )

    private val NON_LANGUAGE_CODES: Set<String> = setOf(
        "the",
        "and",
        "for",
        "with",
        "hd",
        "sd",
        "fhd",
        "uhd",
        "dvd",
        "rip",
        "web",
        "new",
        "old",
        "ext",
        "part",
    )

    private val TOKEN_SEPARATOR = Regex("[._\\s\\[\\]()]+")

    /** 按扩展名推断字幕 MIME；未知或无扩展名返回 null，大小写不敏感。 */
    fun inferMimeType(fileName: String): String? {
        val trimmed = fileName.trim()
        val dotIndex = trimmed.lastIndexOf('.')
        if (dotIndex <= 0 || dotIndex == trimmed.length - 1) return null
        val extension = trimmed.substring(dotIndex + 1).lowercase(Locale.ROOT)
        return MIME_TYPES[extension]
    }

    /** 从文件名提取语言标签并规范化；无法识别返回 null。 */
    fun inferLanguage(fileName: String): String? {
        val baseName = fileName.trim().substringAfterLast('/').substringAfterLast('\\')
        val stem = baseName.substringBeforeLast('.', missingDelimiterValue = baseName)
        if (stem.isBlank()) return null
        val tokens = stem.split(TOKEN_SEPARATOR).filter { it.isNotEmpty() }
        for (token in tokens.asReversed()) {
            val lower = token.lowercase(Locale.ROOT)
            if (lower in QUALIFIER_TOKENS) continue
            return resolveLanguageToken(lower)
        }
        return null
    }

    /** 生成字幕标签：已知语言加中文前缀，如「中文 · movie.srt」；否则返回文件名。 */
    fun displayLabel(fileName: String, language: String?): String {
        val baseName = fileName.trim()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .ifEmpty { FALLBACK_LABEL }
        val languageName = PlaybackTrackPolicy.languageDisplayName(language) ?: return baseName
        return languageName + LABEL_SEPARATOR + baseName
    }

    private fun resolveLanguageToken(token: String): String? {
        LANGUAGE_TAGS[token]?.let { return it }
        if (token.contains('-')) {
            val parts = token.split('-').filter { it.isNotEmpty() }
            if (parts.isEmpty()) return null
            if (parts.size >= 2) {
                LANGUAGE_TAGS[parts.takeLast(2).joinToString("-")]?.let { return it }
            }
            parts.forEach { part ->
                LANGUAGE_TAGS[part]?.let { return it }
            }
            val suffix = parts.last()
            return if (isGenericLanguageCode(suffix)) suffix else null
        }
        return if (isGenericLanguageCode(token)) token else null
    }

    private fun isGenericLanguageCode(token: String): Boolean =
        token.length in 2..3 &&
            token.all { it in 'a'..'z' } &&
            token !in NON_LANGUAGE_CODES &&
            token !in QUALIFIER_TOKENS
}
