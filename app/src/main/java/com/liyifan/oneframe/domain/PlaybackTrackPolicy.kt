/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库与 java.util.Locale
[OUTPUT]: 导出 TrackDescriptor、TrackChoice、TrackIndex 与 PlaybackTrackPolicy（轨道 id 生成/解析、语言代码归一与偏好匹配、偏好语言中文标签、语言与声道标签映射、音轨/字幕选项构建、排序、去重与关闭字幕选项）
[POS]: domain 层的播放轨道规则。PlayerScreenEffects 把 Media3 Tracks 转成 TrackDescriptor 后交给它生成可读选项，并用偏好匹配规则决定轨道选择参数；PlayerSheets 渲染音轨/字幕弹层。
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
    const val CLOSED_SUBTITLES_LABEL: String = "关闭字幕"
    const val FOLLOW_DEFAULT_LABEL: String = "跟随默认"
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

    private val LANGUAGE_NAMES: Map<String, String> = mapOf(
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

    /** 语言代码映射为中文名；未知代码回退原码（小写规范化）；空、und 与 unknown 返回 null。 */
    fun languageDisplayName(languageCode: String?): String? {
        val normalized = languageCode?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalized.isEmpty() || normalized == "und" || normalized == "unknown") return null
        val primary = normalized.substringBefore('-').substringBefore('_')
        if (primary.isEmpty()) return null
        return LANGUAGE_NAMES[primary] ?: normalized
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

    /** 首选语言码对应的中文标签；空值或未知码回退「跟随默认」。 */
    fun preferredLanguageLabel(code: String?): String = when (normalizeLanguageTag(code)) {
        "zh" -> "中文"
        "en" -> "英语"
        "ja" -> "日语"
        "ko" -> "韩语"
        "fr" -> "法语"
        "de" -> "德语"
        "es" -> "西班牙语"
        "ru" -> "俄语"
        "pt" -> "葡萄牙语"
        "it" -> "意大利语"
        else -> FOLLOW_DEFAULT_LABEL
    }

    fun channelLabel(channelCount: Int): String? = when {
        channelCount <= 0 -> null
        channelCount == 1 -> "单声道"
        channelCount == 2 -> "立体声"
        channelCount == 6 -> "5.1 环绕"
        channelCount == 8 -> "7.1 环绕"
        else -> "${channelCount} 声道"
    }

    fun audioLabel(descriptor: TrackDescriptor): String = buildLabel(descriptor, "音轨")

    fun subtitleLabel(descriptor: TrackDescriptor): String = buildLabel(descriptor, "字幕")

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

    private fun buildLabel(descriptor: TrackDescriptor, fallbackPrefix: String): String {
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
            parts += "$fallbackPrefix ${descriptor.trackIndex + 1}"
        }
        channelLabel(descriptor.channelCount)?.let { parts += it }
        if (descriptor.isForced) {
            parts += "强制"
        }
        if (descriptor.isDefault) {
            parts += "默认"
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
            val candidate = "$baseLabel（$suffix）"
            if (usedLabels.add(candidate)) return candidate
            suffix++
        }
    }
}
