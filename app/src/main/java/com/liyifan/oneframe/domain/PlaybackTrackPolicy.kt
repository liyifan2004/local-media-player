/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库与 java.util.Locale；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 TrackDescriptor、TrackChoice、TrackIndex 与 PlaybackTrackPolicy（轨道 id 生成/解析、语言代码归一与偏好匹配、偏好语言本地化标签、语言与声道本地化标签映射（经 UserFacingText 读取资源）、legacyLanguageDisplayName 兼容旧存储中文前缀、音轨/字幕选项构建、排序、去重与关闭字幕选项）
[POS]: domain 层的播放轨道规则。PlayerScreenEffects 把 Media3 Tracks 转成 TrackDescriptor 后经自身本地化标签构建选项，并用偏好匹配规则决定轨道选择参数；PlayerSheets 渲染音轨/字幕弹层；PlayerExternalSubtitle 用 legacyLanguageDisplayName 剥离旧版中文前缀存储标签；domain 标签方法共享同一资源键真相源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.util.Locale

data class TrackDescriptor(
    val groupIndex: Int,
    val trackIndex: Int,
    val language: String? = null,
    val displayName: String? = null,
    val channelCount: Int = UNKNOWN_CHANNEL_COUNT,
    val isDefault: Boolean = false,
    val isForced: Boolean = false,
    val isSelected: Boolean = false,
) {
    val id: String get() = PlaybackTrackPolicy.trackId(groupIndex, trackIndex)

    companion object {
        const val UNKNOWN_CHANNEL_COUNT: Int = -1
    }
}

data class TrackChoice(
    val id: String?,
    val label: String,
    val isSelected: Boolean,
)

data class TrackIndex(
    val groupIndex: Int,
    val trackIndex: Int,
)

object PlaybackTrackPolicy {
    val CLOSED_SUBTITLES_LABEL: String get() = UserFacingText.string(DomainStringKey.SUBTITLES_OFF)
    val FOLLOW_DEFAULT_LABEL: String get() = UserFacingText.string(DomainStringKey.FOLLOW_DEFAULT)
    private const val LABEL_SEPARATOR = " · "

    private val NORMALIZED_LANGUAGE_ALIASES: Map<String, String> = mapOf(
        "zh" to "zh",
        "chi" to "zh",
        "zho" to "zh",
        "cmn" to "zh",
        "yue" to "zh",
        "en" to "en",
        "eng" to "en",
        "ja" to "ja",
        "jpn" to "ja",
        "ko" to "ko",
        "kor" to "ko",
        "fr" to "fr",
        "fra" to "fr",
        "fre" to "fr",
        "de" to "de",
        "deu" to "de",
        "ger" to "de",
        "es" to "es",
        "spa" to "es",
        "ru" to "ru",
        "rus" to "ru",
        "pt" to "pt",
        "por" to "pt",
        "it" to "it",
        "ita" to "it",
    )

    private val LANGUAGE_DISPLAY_KEYS: Map<String, DomainStringKey> = mapOf(
        "zh" to DomainStringKey.LANGUAGE_ZH,
        "chi" to DomainStringKey.LANGUAGE_ZH,
        "zho" to DomainStringKey.LANGUAGE_ZH,
        "cmn" to DomainStringKey.LANGUAGE_ZH,
        "yue" to DomainStringKey.LANGUAGE_YUE,
        "en" to DomainStringKey.LANGUAGE_EN,
        "eng" to DomainStringKey.LANGUAGE_EN,
        "ja" to DomainStringKey.LANGUAGE_JA,
        "jpn" to DomainStringKey.LANGUAGE_JA,
        "ko" to DomainStringKey.LANGUAGE_KO,
        "kor" to DomainStringKey.LANGUAGE_KO,
        "fr" to DomainStringKey.LANGUAGE_FR,
        "fra" to DomainStringKey.LANGUAGE_FR,
        "fre" to DomainStringKey.LANGUAGE_FR,
        "de" to DomainStringKey.LANGUAGE_DE,
        "deu" to DomainStringKey.LANGUAGE_DE,
        "ger" to DomainStringKey.LANGUAGE_DE,
        "es" to DomainStringKey.LANGUAGE_ES,
        "spa" to DomainStringKey.LANGUAGE_ES,
        "pt" to DomainStringKey.LANGUAGE_PT,
        "por" to DomainStringKey.LANGUAGE_PT,
        "ru" to DomainStringKey.LANGUAGE_RU,
        "rus" to DomainStringKey.LANGUAGE_RU,
        "it" to DomainStringKey.LANGUAGE_IT,
        "ita" to DomainStringKey.LANGUAGE_IT,
        "ar" to DomainStringKey.LANGUAGE_AR,
        "ara" to DomainStringKey.LANGUAGE_AR,
        "th" to DomainStringKey.LANGUAGE_TH,
        "tha" to DomainStringKey.LANGUAGE_TH,
        "vi" to DomainStringKey.LANGUAGE_VI,
        "vie" to DomainStringKey.LANGUAGE_VI,
        "id" to DomainStringKey.LANGUAGE_ID,
        "ind" to DomainStringKey.LANGUAGE_ID,
        "ms" to DomainStringKey.LANGUAGE_MS,
        "msa" to DomainStringKey.LANGUAGE_MS,
        "may" to DomainStringKey.LANGUAGE_MS,
        "hi" to DomainStringKey.LANGUAGE_HI,
        "hin" to DomainStringKey.LANGUAGE_HI,
        "tr" to DomainStringKey.LANGUAGE_TR,
        "tur" to DomainStringKey.LANGUAGE_TR,
        "nl" to DomainStringKey.LANGUAGE_NL,
        "nld" to DomainStringKey.LANGUAGE_NL,
        "dut" to DomainStringKey.LANGUAGE_NL,
        "pl" to DomainStringKey.LANGUAGE_PL,
        "pol" to DomainStringKey.LANGUAGE_PL,
        "sv" to DomainStringKey.LANGUAGE_SV,
        "swe" to DomainStringKey.LANGUAGE_SV,
        "uk" to DomainStringKey.LANGUAGE_UK,
        "ukr" to DomainStringKey.LANGUAGE_UK,
    )

    /**
     * 旧版外挂字幕关联存储标签使用的语言中文前缀：仅用于兼容读取历史存储值，
     * 不作为界面展示文案（展示统一走 LANGUAGE_DISPLAY_KEYS 资源键）。
     */
    private val LEGACY_LANGUAGE_NAMES: Map<String, String> = mapOf(
        "zh" to "中文",
        "chi" to "中文",
        "zho" to "中文",
        "cmn" to "中文",
        "yue" to "粤语",
        "en" to "英语",
        "eng" to "英语",
        "ja" to "日语",
        "jpn" to "日语",
        "ko" to "韩语",
        "kor" to "韩语",
        "fr" to "法语",
        "fra" to "法语",
        "fre" to "法语",
        "de" to "德语",
        "deu" to "德语",
        "ger" to "德语",
        "es" to "西班牙语",
        "spa" to "西班牙语",
        "pt" to "葡萄牙语",
        "por" to "葡萄牙语",
        "ru" to "俄语",
        "rus" to "俄语",
        "it" to "意大利语",
        "ita" to "意大利语",
        "ar" to "阿拉伯语",
        "ara" to "阿拉伯语",
        "th" to "泰语",
        "tha" to "泰语",
        "vi" to "越南语",
        "vie" to "越南语",
        "id" to "印尼语",
        "ind" to "印尼语",
        "ms" to "马来语",
        "msa" to "马来语",
        "may" to "马来语",
        "hi" to "印地语",
        "hin" to "印地语",
        "tr" to "土耳其语",
        "tur" to "土耳其语",
        "nl" to "荷兰语",
        "nld" to "荷兰语",
        "dut" to "荷兰语",
        "pl" to "波兰语",
        "pol" to "波兰语",
        "sv" to "瑞典语",
        "swe" to "瑞典语",
        "uk" to "乌克兰语",
        "ukr" to "乌克兰语",
    )

    fun trackId(groupIndex: Int, trackIndex: Int): String = "$groupIndex:$trackIndex"

    /** 解析 groupIndex:trackIndex；格式非法或负数返回 null。 */
    fun parseTrackId(id: String?): TrackIndex? {
        if (id == null) return null
        val parts = id.split(':')
        if (parts.size != 2) return null
        val groupIndex = parts[0].toIntOrNull() ?: return null
        val trackIndex = parts[1].toIntOrNull() ?: return null
        if (groupIndex < 0 || trackIndex < 0) return null
        return TrackIndex(groupIndex, trackIndex)
    }

    /** 语言代码映射为当前应用语言名称；未知代码回退原码（小写规范化）；空、und 与 unknown 返回 null。 */
    fun languageDisplayName(languageCode: String?): String? {
        val normalized = languageCode?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalized.isEmpty() || normalized == "und" || normalized == "unknown") return null
        val primary = normalized.substringBefore('-').substringBefore('_')
        if (primary.isEmpty()) return null
        return LANGUAGE_DISPLAY_KEYS[primary]?.let(UserFacingText::string) ?: normalized
    }

    /** 旧版存储标签的中文语言前缀；仅用于解析历史持久化标签，不用于界面展示。 */
    fun legacyLanguageDisplayName(languageCode: String?): String? {
        val normalized = languageCode?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalized.isEmpty() || normalized == "und" || normalized == "unknown") return null
        val primary = normalized.substringBefore('-').substringBefore('_')
        if (primary.isEmpty()) return null
        return LEGACY_LANGUAGE_NAMES[primary] ?: normalized
    }

    /** 将媒体语言标签归一为小写基础语言码（zh-Hans/chi/zho → zh，eng → en，jpn → ja）；空、und、unknown 返回 null。 */
    fun normalizeLanguageTag(tag: String?): String? {
        val normalized = tag?.trim()?.lowercase(Locale.ROOT) ?: return null
        if (normalized.isEmpty()) return null
        val primary = normalized.replace('_', '-').substringBefore('-')
        if (primary.isEmpty() || primary == "und" || primary == "unknown") return null
        return NORMALIZED_LANGUAGE_ALIASES[primary] ?: primary
    }

    /** 两个语言标签归一后是否等价；任一侧为空或无法归一返回 false。 */
    fun languageCodesEquivalent(trackLanguage: String?, preferredLanguage: String?): Boolean {
        val track = normalizeLanguageTag(trackLanguage) ?: return false
        val preferred = normalizeLanguageTag(preferredLanguage) ?: return false
        return track == preferred
    }

    /** 轨道语言是否匹配偏好：偏好为空/null 时返回 true（不覆盖默认）；轨道语言缺失时仅在无偏好下匹配。 */
    fun matchesLanguagePreference(trackLanguage: String?, preferredLanguage: String?): Boolean {
        if (preferredLanguage.isNullOrBlank()) return true
        val preferred = normalizeLanguageTag(preferredLanguage) ?: return true
        val track = normalizeLanguageTag(trackLanguage) ?: return false
        return track == preferred
    }

    /** 首选语言码对应的本地化标签；空值或未知码回退本地化「跟随默认」。 */
    fun preferredLanguageLabel(code: String?): String = when (normalizeLanguageTag(code)) {
        "zh" -> UserFacingText.string(DomainStringKey.LANGUAGE_ZH)
        "en" -> UserFacingText.string(DomainStringKey.LANGUAGE_EN)
        "ja" -> UserFacingText.string(DomainStringKey.LANGUAGE_JA)
        "ko" -> UserFacingText.string(DomainStringKey.LANGUAGE_KO)
        "fr" -> UserFacingText.string(DomainStringKey.LANGUAGE_FR)
        "de" -> UserFacingText.string(DomainStringKey.LANGUAGE_DE)
        "es" -> UserFacingText.string(DomainStringKey.LANGUAGE_ES)
        "ru" -> UserFacingText.string(DomainStringKey.LANGUAGE_RU)
        "pt" -> UserFacingText.string(DomainStringKey.LANGUAGE_PT)
        "it" -> UserFacingText.string(DomainStringKey.LANGUAGE_IT)
        else -> FOLLOW_DEFAULT_LABEL
    }

    fun channelLabel(channelCount: Int): String? = when {
        channelCount <= 0 -> null
        channelCount == 1 -> UserFacingText.string(DomainStringKey.CHANNEL_MONO)
        channelCount == 2 -> UserFacingText.string(DomainStringKey.CHANNEL_STEREO)
        channelCount == 6 -> UserFacingText.string(DomainStringKey.CHANNEL_SURROUND_5_1)
        channelCount == 8 -> UserFacingText.string(DomainStringKey.CHANNEL_SURROUND_7_1)
        else -> UserFacingText.plural(
            DomainPluralKey.CHANNEL_COUNT,
            channelCount,
            channelCount,
        )
    }

    fun audioLabel(descriptor: TrackDescriptor): String =
        buildLabel(descriptor, DomainStringKey.TRACK_AUDIO_FORMAT)

    fun subtitleLabel(descriptor: TrackDescriptor): String =
        buildLabel(descriptor, DomainStringKey.TRACK_SUBTITLE_FORMAT)

    fun buildAudioChoices(descriptors: List<TrackDescriptor>): List<TrackChoice> =
        buildChoices(descriptors, ::audioLabel)

    /** 生成字幕选项：首位固定为「关闭字幕」（id = null），按输入顺序排序并保证标签唯一。 */
    fun buildSubtitleChoices(
        descriptors: List<TrackDescriptor>,
        subtitlesDisabled: Boolean,
    ): List<TrackChoice> {
        val trackChoices = buildChoices(descriptors, ::subtitleLabel).map { choice ->
            if (subtitlesDisabled) choice.copy(isSelected = false) else choice
        }
        val closedSelected = subtitlesDisabled || trackChoices.none { it.isSelected }
        return listOf(
            TrackChoice(
                id = null,
                label = CLOSED_SUBTITLES_LABEL,
                isSelected = closedSelected,
            ),
        ) + trackChoices
    }

    fun hasAlternativeAudio(choices: List<TrackChoice>): Boolean = choices.size > 1

    fun hasSubtitles(choices: List<TrackChoice>): Boolean = choices.any { it.id != null }

    private fun buildLabel(descriptor: TrackDescriptor, fallbackFormatKey: DomainStringKey): String {
        val languageLabel = languageDisplayName(descriptor.language)
        val displayName = descriptor.displayName?.trim().orEmpty()
        val parts = mutableListOf<String>()
        if (displayName.isNotEmpty()) {
            parts += displayName
            if (languageLabel != null && languageLabel != displayName) {
                parts += languageLabel
            }
        } else if (languageLabel != null) {
            parts += languageLabel
        } else {
            parts += UserFacingText.string(fallbackFormatKey, descriptor.trackIndex + 1)
        }
        channelLabel(descriptor.channelCount)?.let { parts += it }
        if (descriptor.isForced) {
            parts += UserFacingText.string(DomainStringKey.TRACK_FORCED_FLAG)
        }
        if (descriptor.isDefault) {
            parts += UserFacingText.string(DomainStringKey.TRACK_DEFAULT_FLAG)
        }
        return parts.joinToString(LABEL_SEPARATOR)
    }

    private fun buildChoices(
        descriptors: List<TrackDescriptor>,
        labelOf: (TrackDescriptor) -> String,
    ): List<TrackChoice> {
        val ordered = descriptors
            .sortedWith(compareBy({ it.groupIndex }, { it.trackIndex }))
            .distinctBy { it.id }
        val usedLabels = mutableSetOf<String>()
        return ordered.map { descriptor ->
            val uniqueLabel = uniqueLabel(labelOf(descriptor), usedLabels)
            TrackChoice(
                id = descriptor.id,
                label = uniqueLabel,
                isSelected = descriptor.isSelected,
            )
        }
    }

    private fun uniqueLabel(baseLabel: String, usedLabels: MutableSet<String>): String {
        if (usedLabels.add(baseLabel)) return baseLabel
        var suffix = 2
        while (true) {
            val candidate = UserFacingText.string(
                DomainStringKey.TRACK_DUPLICATE_FORMAT,
                baseLabel,
                suffix,
            )
            if (usedLabels.add(candidate)) return candidate
            suffix++
        }
    }
}
