/*
[INPUT]: 依赖 domain.SubtitleFilePolicy（decodeContent、isValidContent）与 Kotlin 标准库、java.nio.charset、java.util.Locale
[OUTPUT]: 导出 SubtitleEncodingOption、SubtitleTransformPreference、SubtitleTransformPickResolution、resolveSubtitleTransformForPick、ExternalSubtitleTransformStore 接口、SubtitleTransformCodec 与 ExternalSubtitleTransform（decode、applyTimeOffset、coerceOffset、formatOffsetLabel、MAX_OFFSET_MS）
[POS]: ui/player 的外挂字幕编码选择与时间轴偏移纯规则。PlayerExternalSubtitleController 按用户选择的编码将字幕转为 UTF-8 并偏移 SRT/VTT/ASS/TTML 时间轴后写入缓存副本；编码与偏移按媒体 URI 记住；选择新字幕经 resolveSubtitleTransformForPick 判定仅同一字幕沿用已存偏好，换新字幕回到 AUTO/0 并清除旧偏好。不依赖 Android，供 JVM 单测覆盖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.SubtitleFilePolicy
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.Locale

internal enum class SubtitleEncodingOption(val storageKey: String) {
    AUTO("auto"),
    UTF_8("utf8"),
    GBK("gbk"),
    BIG5("big5"),
    ;

    companion object {
        fun parse(raw: String?): SubtitleEncodingOption =
            entries.firstOrNull { it.storageKey == raw } ?: AUTO
    }
}

internal data class SubtitleTransformPreference(
    val encoding: SubtitleEncodingOption = SubtitleEncodingOption.AUTO,
    val offsetMs: Long = 0L,
) {
    val isDefault: Boolean
        get() = encoding == SubtitleEncodingOption.AUTO && offsetMs == 0L
}

internal interface ExternalSubtitleTransformStore {
    fun load(mediaUri: String): SubtitleTransformPreference?

    fun save(mediaUri: String, preference: SubtitleTransformPreference)

    fun clear(mediaUri: String)
}

/** 选择外挂字幕时的偏好决议：本次使用的编码/偏移，以及成功后是否清除旧字幕遗留的已存偏好。 */
internal data class SubtitleTransformPickResolution(
    val preference: SubtitleTransformPreference,
    val clearStoredPreference: Boolean,
)

/**
 * 选择外挂字幕文件的编码/偏移规则：仅重新选择同一字幕（与已有字幕关联 URI 相同）时沿用已存偏好；
 * 换新字幕一律回到 AUTO/0，并清除旧字幕遗留的偏好，避免新字幕乱码或错位。
 */
internal fun resolveSubtitleTransformForPick(
    pickedUri: String,
    existingAssociationUri: String?,
    storedPreference: SubtitleTransformPreference?,
): SubtitleTransformPickResolution {
    val sameSubtitle = existingAssociationUri != null && pickedUri == existingAssociationUri
    if (sameSubtitle) {
        return SubtitleTransformPickResolution(
            preference = storedPreference ?: SubtitleTransformPreference(),
            clearStoredPreference = false,
        )
    }
    return SubtitleTransformPickResolution(
        preference = SubtitleTransformPreference(),
        clearStoredPreference = existingAssociationUri != null || storedPreference != null,
    )
}

internal object SubtitleTransformCodec {
    private const val VERSION = "v1"
    private const val SEPARATOR = '|'

    fun encode(preference: SubtitleTransformPreference): String =
        listOf(
            VERSION,
            preference.encoding.storageKey,
            ExternalSubtitleTransform.coerceOffset(preference.offsetMs).toString(),
        ).joinToString(SEPARATOR.toString())

    fun decode(raw: String?): SubtitleTransformPreference? {
        if (raw.isNullOrEmpty()) return null
        val fields = raw.split(SEPARATOR)
        if (fields.size != 3 || fields[0] != VERSION) return null
        val encoding = SubtitleEncodingOption.entries.firstOrNull { it.storageKey == fields[1] }
            ?: return null
        val offsetMs = fields[2].toLongOrNull() ?: return null
        return SubtitleTransformPreference(
            encoding = encoding,
            offsetMs = ExternalSubtitleTransform.coerceOffset(offsetMs),
        )
    }
}

internal object ExternalSubtitleTransform {
    const val MAX_OFFSET_MS: Long = 30_000L
    private const val SRT_TIMESTAMP_PATTERN =
        """(\d{1,3}):(\d{2}):(\d{2})([,.])(\d{1,3})"""
    private val SRT_TIMESTAMP_REGEX = Regex(SRT_TIMESTAMP_PATTERN)
    private val VTT_TIMESTAMP_REGEX = Regex(
        """(?<![0-9:])(?:(\d{1,3}):)?(\d{2}):(\d{2})\.(\d{3})(?![0-9])""",
    )
    private val ASS_DIALOGUE_REGEX = Regex(
        """^(\s*Dialogue\s*:[^,]*,\s*)(\d+):(\d{2}):(\d{2})\.(\d{2})(\s*,\s*)(\d+):(\d{2}):(\d{2})\.(\d{2})(.*)$""",
        RegexOption.IGNORE_CASE,
    )
    private val TTML_TIME_ATTRIBUTE_REGEX = Regex("""(?i)\b(begin|end)\s*=\s*"([^"]+)"""")
    private val TTML_CLOCK_REGEX = Regex("""^(\d{2,}):(\d{2}):(\d{2})(?:\.(\d{1,3}))?$""")

    fun coerceOffset(offsetMs: Long): Long = offsetMs.coerceIn(-MAX_OFFSET_MS, MAX_OFFSET_MS)

    fun formatOffsetLabel(offsetMs: Long): String {
        val clamped = coerceOffset(offsetMs)
        if (clamped == 0L) return "0s"
        val sign = if (clamped > 0L) "+" else "-"
        val absolute = kotlin.math.abs(clamped)
        return if (absolute % 1_000L == 0L) {
            "${sign}${absolute / 1_000L}s"
        } else {
            String.format(Locale.US, "%s%.1fs", sign, absolute / 1_000f)
        }
    }

    /** 按用户选择的编码解码字幕全文；自动模式沿用 domain 的 BOM/UTF-8/GB18030 回退。 */
    fun decode(bytes: ByteArray, option: SubtitleEncodingOption): String? {
        if (bytes.isEmpty()) return null
        val text = when (option) {
            SubtitleEncodingOption.AUTO -> SubtitleFilePolicy.decodeContent(bytes)?.text
            SubtitleEncodingOption.UTF_8 -> decodeStrict(bytes, Charsets.UTF_8)
            SubtitleEncodingOption.GBK -> runCatching {
                decodeStrict(bytes, Charset.forName("GBK"))
            }.getOrNull()
            SubtitleEncodingOption.BIG5 -> runCatching {
                decodeStrict(bytes, Charset.forName("Big5"))
            }.getOrNull()
        } ?: return null
        val cleaned = text.removePrefix("\uFEFF")
        if (cleaned.isEmpty() || cleaned.indexOf('\u0000') >= 0) return null
        return cleaned
    }

    /** 校验并应用时间偏移；偏移为正表示字幕延后出现。 */
    fun applyTimeOffset(text: String, mimeType: String, offsetMs: Long): String {
        val offset = coerceOffset(offsetMs)
        if (offset == 0L) return text
        return when (mimeType) {
            "application/x-subrip" -> shiftSrt(text, offset)
            "text/vtt" -> shiftVtt(text, offset)
            "text/x-ssa" -> shiftAss(text, offset)
            "application/ttml+xml" -> shiftTtml(text, offset)
            else -> text
        }
    }

    private fun decodeStrict(bytes: ByteArray, charset: Charset): String? {
        val decoder = charset.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return runCatching {
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        }.getOrNull()
    }

    private fun shiftSrt(text: String, offsetMs: Long): String =
        text.split('\n').joinToString("\n") { line ->
            if (!line.contains("-->")) {
                line
            } else {
                SRT_TIMESTAMP_REGEX.replace(line) { match ->
                    val hours = match.groupValues[1].toInt()
                    val minutes = match.groupValues[2].toInt()
                    val seconds = match.groupValues[3].toInt()
                    val separator = match.groupValues[4]
                    val millis = fractionToMillis(match.groupValues[5])
                    val total = shiftTotalMs(hours, minutes, seconds, millis, offsetMs)
                    formatTimestamp(total, separator, includeHoursAlways = true)
                }
            }
        }

    private fun shiftVtt(text: String, offsetMs: Long): String =
        text.split('\n').joinToString("\n") { line ->
            if (!line.contains("-->")) {
                line
            } else {
                VTT_TIMESTAMP_REGEX.replace(line) { match ->
                    val hours = match.groupValues[1].toIntOrNull()
                    val minutes = match.groupValues[2].toInt()
                    val seconds = match.groupValues[3].toInt()
                    val millis = match.groupValues[4].toInt()
                    val total = shiftTotalMs(hours ?: 0, minutes, seconds, millis, offsetMs)
                    val totalHours = total / 3_600_000L
                    val totalMinutes = (total / 60_000L) % 60L
                    val totalSeconds = (total / 1_000L) % 60L
                    val remainingMillis = total % 1_000L
                    if (hours != null || totalHours > 0L) {
                        String.format(
                            Locale.US,
                            "%02d:%02d:%02d.%03d",
                            totalHours,
                            totalMinutes,
                            totalSeconds,
                            remainingMillis,
                        )
                    } else {
                        String.format(
                            Locale.US,
                            "%02d:%02d.%03d",
                            total / 60_000L,
                            totalSeconds,
                            remainingMillis,
                        )
                    }
                }
            }
        }

    private fun shiftAss(text: String, offsetMs: Long): String =
        text.split('\n').joinToString("\n") { line ->
            val match = ASS_DIALOGUE_REGEX.matchEntire(line.removeSuffix("\r"))
                ?: return@joinToString line
            val suffix = if (line.endsWith("\r")) "\r" else ""
            val startTotal = shiftTotalMs(
                match.groupValues[2].toInt(),
                match.groupValues[3].toInt(),
                match.groupValues[4].toInt(),
                match.groupValues[5].toInt() * 10,
                offsetMs,
            )
            val endTotal = shiftTotalMs(
                match.groupValues[7].toInt(),
                match.groupValues[8].toInt(),
                match.groupValues[9].toInt(),
                match.groupValues[10].toInt() * 10,
                offsetMs,
            )
            match.groupValues[1] +
                formatAssTimestamp(startTotal) +
                match.groupValues[6] +
                formatAssTimestamp(endTotal) +
                match.groupValues[11] +
                suffix
        }

    private fun shiftTtml(text: String, offsetMs: Long): String =
        TTML_TIME_ATTRIBUTE_REGEX.replace(text) { match ->
            val attribute = match.groupValues[1]
            val value = match.groupValues[2]
            val clock = TTML_CLOCK_REGEX.matchEntire(value)
                ?: return@replace match.value
            val hours = clock.groupValues[1].toInt()
            val minutes = clock.groupValues[2].toInt()
            val seconds = clock.groupValues[3].toInt()
            val millis = fractionToMillis(clock.groupValues[4].ifEmpty { "0" })
            val total = shiftTotalMs(hours, minutes, seconds, millis, offsetMs)
            val totalHours = total / 3_600_000L
            val totalMinutes = (total / 60_000L) % 60L
            val totalSeconds = (total / 1_000L) % 60L
            val remainingMillis = total % 1_000L
            val shifted = String.format(
                Locale.US,
                "%02d:%02d:%02d.%03d",
                totalHours,
                totalMinutes,
                totalSeconds,
                remainingMillis,
            )
            "$attribute=\"$shifted\""
        }

    private fun fractionToMillis(raw: String): Int = when (raw.length) {
        1 -> raw.toInt() * 100
        2 -> raw.toInt() * 10
        else -> raw.take(3).toInt()
    }

    private fun shiftTotalMs(
        hours: Int,
        minutes: Int,
        seconds: Int,
        millis: Int,
        offsetMs: Long,
    ): Long {
        val total = ((hours.toLong() * 60L + minutes) * 60L + seconds) * 1_000L + millis + offsetMs
        return total.coerceAtLeast(0L)
    }

    private fun formatTimestamp(totalMs: Long, separator: String, includeHoursAlways: Boolean): String {
        val hours = totalMs / 3_600_000L
        val minutes = (totalMs / 60_000L) % 60L
        val seconds = (totalMs / 1_000L) % 60L
        val millis = totalMs % 1_000L
        return if (includeHoursAlways || hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d%s%03d", hours, minutes, seconds, separator, millis)
        } else {
            String.format(Locale.US, "%02d:%02d%s%03d", minutes, seconds, separator, millis)
        }
    }

    private fun formatAssTimestamp(totalMs: Long): String {
        val hours = totalMs / 3_600_000L
        val minutes = (totalMs / 60_000L) % 60L
        val seconds = (totalMs / 1_000L) % 60L
        val centis = (totalMs % 1_000L) / 10L
        return String.format(Locale.US, "%d:%02d:%02d.%02d", hours, minutes, seconds, centis)
    }
}
