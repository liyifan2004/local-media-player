/*
[INPUT]: 依赖同包 PlaybackTrackPolicy 的语言中文名映射，使用 Kotlin 标准库与 java.util.Locale
[OUTPUT]: 导出 SubtitleFilePolicy（inferMimeType、inferLanguage、displayLabel、associationKey、encodeAssociation、decodeAssociation）与数据类 SubtitleAssociation（uri、mimeType、language、label）
[POS]: domain 层的外挂字幕文件规则与关联编解码。PlayerScreen 的文件选择回调据此判定字幕格式、推断语言标签并生成显示标签；SubtitleAssociationStore 用关联键与编解码把每个媒体 URI 的外挂字幕关联写入 SharedPreferences。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.util.Locale

data class SubtitleAssociation(
    val uri: String,
    val mimeType: String,
    val language: String? = null,
    val label: String,
)

object SubtitleFilePolicy {
    private const val LABEL_SEPARATOR = " · "
    private const val FALLBACK_LABEL = "外挂字幕"
    private const val ASSOCIATION_VERSION = "v1"
    private const val ASSOCIATION_FIELD_SEPARATOR = '|'
    private const val MAX_ASSOCIATION_FIELD_LENGTH = 8192
    private const val ASSOCIATION_KEY_PREFIX = "subtitle:"

    private val MIME_TYPES: Map<String, String> = mapOf(
        "srt" to "application/x-subrip",
        "vtt" to "text/vtt",
        "webvtt" to "text/vtt",
        "ssa" to "text/x-ssa",
        "ass" to "text/x-ssa",
        "ttml" to "application/ttml+xml",
        "xml" to "application/ttml+xml",
    )

    private val SUPPORTED_MIME_TYPES: Set<String> = MIME_TYPES.values.toSet()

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

    /** 生成媒体 URI 对应的存储键；URI 含分隔符时经转义保持唯一映射，空白 URI 返回 null。 */
    fun associationKey(mediaUri: String): String? {
        if (mediaUri.isBlank()) return null
        return ASSOCIATION_KEY_PREFIX + escapeAssociationField(mediaUri)
    }

    /** 将外挂字幕关联编码为单行可存储文本；字段非法时返回 null。 */
    fun encodeAssociation(
        uri: String,
        mimeType: String,
        language: String?,
        label: String,
    ): String? {
        val trimmedUri = uri.trim()
        val trimmedMime = mimeType.trim()
        val trimmedLabel = label.trim()
        val trimmedLanguage = language?.trim()?.takeIf { it.isNotEmpty() }
        if (trimmedUri.isEmpty() || trimmedLabel.isEmpty()) return null
        if (trimmedMime.isEmpty() || trimmedMime !in SUPPORTED_MIME_TYPES) return null
        val fields = listOf(
            ASSOCIATION_VERSION,
            trimmedUri,
            trimmedMime,
            trimmedLanguage.orEmpty(),
            trimmedLabel,
        )
        if (fields.any { it.length > MAX_ASSOCIATION_FIELD_LENGTH }) return null
        return fields.joinToString(ASSOCIATION_FIELD_SEPARATOR.toString()) {
            escapeAssociationField(it)
        }
    }

    /** 解码外挂字幕关联；版本不符、字段缺失、转义损坏或值非法时返回 null。 */
    fun decodeAssociation(encoded: String): SubtitleAssociation? {
        if (encoded.isEmpty() || encoded.length > MAX_ASSOCIATION_FIELD_LENGTH * 5) return null
        val rawFields = ArrayList<String>(5)
        val current = StringBuilder()
        var index = 0
        while (index < encoded.length) {
            val char = encoded[index]
            when {
                char == '\\' -> {
                    if (index + 1 >= encoded.length) return null
                    current.append(char).append(encoded[index + 1])
                    index += 2
                }

                char == ASSOCIATION_FIELD_SEPARATOR -> {
                    rawFields.add(current.toString())
                    current.clear()
                    index++
                }

                else -> {
                    current.append(char)
                    index++
                }
            }
        }
        rawFields.add(current.toString())
        if (rawFields.size != 5) return null
        val fields = ArrayList<String>(rawFields.size)
        for (raw in rawFields) {
            val decoded = unescapeAssociationField(raw) ?: return null
            fields.add(decoded)
        }
        if (fields[0] != ASSOCIATION_VERSION) return null
        val uri = fields[1]
        val mimeType = fields[2]
        val language = fields[3].takeIf { it.isNotEmpty() }
        val label = fields[4]
        if (uri.isBlank() || label.isBlank()) return null
        if (mimeType.isBlank() || mimeType !in SUPPORTED_MIME_TYPES) return null
        return SubtitleAssociation(uri = uri, mimeType = mimeType, language = language, label = label)
    }

    private fun escapeAssociationField(value: String): String = buildString(value.length) {
        for (char in value) {
            when (char) {
                '\\' -> append("\\\\")
                '|' -> append("\\|")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                else -> append(char)
            }
        }
    }

    private fun unescapeAssociationField(value: String): String? {
        val result = StringBuilder(value.length)
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char != '\\') {
                result.append(char)
                index++
                continue
            }
            if (index + 1 >= value.length) return null
            when (value[index + 1]) {
                '\\' -> result.append('\\')
                '|' -> result.append('|')
                'n' -> result.append('\n')
                'r' -> result.append('\r')
                else -> return null
            }
            index += 2
        }
        return result.toString()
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
