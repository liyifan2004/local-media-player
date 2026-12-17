/*
[INPUT]: 依赖 domain.TrackDescriptor 与 Kotlin 标准库（Locale）
[OUTPUT]: 导出 TrackFingerprint、TrackSelectionPreference、ResolvedTrackSelection、PlayerTrackPreferenceStorage 接口、TrackSelectionPreferenceCodec（encode/decode）与 resolveAgainst 扩展
[POS]: ui/player 的单媒体手动轨道选择纯规则。按 URI 记住音轨与字幕轨指纹（groupIndex/trackIndex/语言/标签），恢复时用 resolveAgainst 核对当前轨道仍存在；字幕关闭以独立标志保存，避免与「无记忆」混淆。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.TrackDescriptor
import java.util.Locale

internal data class TrackFingerprint(
    val groupIndex: Int,
    val trackIndex: Int,
    val language: String?,
    val displayName: String?,
) {
    fun matches(descriptor: TrackDescriptor): Boolean =
        descriptor.groupIndex == groupIndex &&
            descriptor.trackIndex == trackIndex &&
            normalizeLanguage(descriptor.language) == normalizeLanguage(language) &&
            descriptor.displayName?.trim().orEmpty() == displayName?.trim().orEmpty()

    companion object {
        fun from(descriptor: TrackDescriptor): TrackFingerprint = TrackFingerprint(
            groupIndex = descriptor.groupIndex,
            trackIndex = descriptor.trackIndex,
            language = normalizeLanguage(descriptor.language),
            displayName = descriptor.displayName?.trim()?.takeIf { it.isNotEmpty() },
        )

        private fun normalizeLanguage(language: String?): String? =
            language?.trim()?.lowercase(Locale.ROOT)?.takeIf {
                it.isNotEmpty() && it != "und" && it != "unknown"
            }
    }
}

internal data class TrackSelectionPreference(
    val audio: TrackFingerprint? = null,
    val subtitle: TrackFingerprint? = null,
    val subtitlesOff: Boolean = false,
)

internal data class ResolvedTrackSelection(
    val audioTrackId: String?,
    val subtitleTrackId: String?,
    val subtitlesOff: Boolean,
    val applied: Boolean,
)

internal interface PlayerTrackPreferenceStorage {
    fun load(mediaUri: String): TrackSelectionPreference?

    fun save(mediaUri: String, preference: TrackSelectionPreference)

    fun clear(mediaUri: String)

    /** 读取当前记录后再合并写入，避免音频与字幕并发选择互相覆盖。 */
    fun update(mediaUri: String, transform: (TrackSelectionPreference) -> TrackSelectionPreference) {
        val current = load(mediaUri) ?: TrackSelectionPreference()
        save(mediaUri, transform(current))
    }
}

internal object TrackSelectionPreferenceCodec {
    private const val VERSION = "v1"
    private const val FIELD_SEPARATOR = '|'
    private const val ABSENT = "-"

    fun encode(preference: TrackSelectionPreference): String {
        val fields = buildList {
            add(VERSION)
            addFingerprint(preference.audio)
            addFingerprint(preference.subtitle)
            add(if (preference.subtitlesOff) "1" else "0")
        }
        return fields.joinToString(FIELD_SEPARATOR.toString()) { escape(it) }
    }

    fun decode(raw: String?): TrackSelectionPreference? {
        if (raw.isNullOrEmpty()) return null
        val rawFields = splitEscapedFields(raw) ?: return null
        if (rawFields.size != 10) return null
        val fields = rawFields.map { unescape(it) ?: return null }
        if (fields[0] != VERSION) return null
        val audioResult = runCatching {
            decodeFingerprint(fields[1], fields[2], fields[3], fields[4])
        }
        if (audioResult.isFailure) return null
        val subtitleResult = runCatching {
            decodeFingerprint(fields[5], fields[6], fields[7], fields[8])
        }
        if (subtitleResult.isFailure) return null
        val audio = audioResult.getOrNull()
        val subtitle = subtitleResult.getOrNull()
        val subtitlesOff = when (fields[9]) {
            "1" -> true
            "0" -> false
            else -> return null
        }
        return TrackSelectionPreference(
            audio = audio,
            subtitle = subtitle,
            subtitlesOff = subtitlesOff,
        )
    }

    private fun splitEscapedFields(raw: String): List<String>? {
        val fields = ArrayList<String>()
        val current = StringBuilder()
        var index = 0
        while (index < raw.length) {
            val char = raw[index]
            when {
                char == '\\' -> {
                    if (index + 1 >= raw.length) return null
                    current.append(char).append(raw[index + 1])
                    index += 2
                }

                char == FIELD_SEPARATOR -> {
                    fields.add(current.toString())
                    current.clear()
                    index++
                }

                else -> {
                    current.append(char)
                    index++
                }
            }
        }
        fields.add(current.toString())
        return fields
    }

    private fun MutableList<String>.addFingerprint(fingerprint: TrackFingerprint?) {
        if (fingerprint == null) {
            add(ABSENT)
            add(ABSENT)
            add(ABSENT)
            add(ABSENT)
        } else {
            add(fingerprint.groupIndex.toString())
            add(fingerprint.trackIndex.toString())
            add(fingerprint.language ?: "")
            add(fingerprint.displayName ?: "")
        }
    }

    private fun decodeFingerprint(
        group: String,
        track: String,
        language: String,
        displayName: String,
    ): TrackFingerprint? {
        if (group == ABSENT) return null
        val groupIndex = group.toIntOrNull() ?: error("invalid group index")
        val trackIndex = track.toIntOrNull() ?: error("invalid track index")
        if (groupIndex < 0 || trackIndex < 0) error("negative track index")
        return TrackFingerprint(
            groupIndex = groupIndex,
            trackIndex = trackIndex,
            language = language.takeIf { it.isNotEmpty() },
            displayName = displayName.takeIf { it.isNotEmpty() },
        )
    }

    private fun escape(value: String): String = buildString(value.length) {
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

    private fun unescape(value: String): String? {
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
}

internal fun TrackSelectionPreference.resolveAgainst(
    audioDescriptors: List<TrackDescriptor>,
    subtitleDescriptors: List<TrackDescriptor>,
): ResolvedTrackSelection {
    val audioMatch = audio?.let { fingerprint ->
        audioDescriptors.firstOrNull { fingerprint.matches(it) }
    }
    val subtitleMatch = subtitle?.let { fingerprint ->
        subtitleDescriptors.firstOrNull { fingerprint.matches(it) }
    }
    val applyAudio = audioMatch != null
    val applySubtitleOff = subtitlesOff
    val applySubtitleTrack = !subtitlesOff && subtitleMatch != null
    return ResolvedTrackSelection(
        audioTrackId = audioMatch?.id,
        subtitleTrackId = subtitleMatch?.id,
        subtitlesOff = applySubtitleOff,
        applied = applyAudio || applySubtitleOff || applySubtitleTrack,
    )
}
