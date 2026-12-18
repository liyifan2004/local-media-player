/*
[INPUT]: 无外部依赖（纯 Kotlin），仅使用 kotlin.math.roundToInt；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 MediaInfoPolicy（媒体属性展示纯规则：文件大小、时长、分辨率、码率、采样率、声道、编码友好名称与经 UserFacingText 读取资源的未知/声道/时长/分隔符文案，画面/声音技术信息行与轨道格式摘要，以及 MediaTrackKind/TrackFormatCandidate/TrackFormatSelection 与 selectTrackFormat 轨道选取规则）
[POS]: domain 层的媒体属性格式化唯一入口。供播放页与目录页的媒体信息弹层复用；不依赖 Android，也不接触 data 层实体或 Media3 类型。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import kotlin.math.roundToInt

object MediaInfoPolicy {
    val UNKNOWN_LABEL: String get() = UserFacingText.string(DomainStringKey.UNKNOWN)

    private const val BYTES_PER_KB = 1_024.0
    private const val BYTES_PER_MB = 1_048_576.0
    private const val BYTES_PER_GB = 1_073_741_824.0
    private const val MILLIS_PER_HOUR = 3_600_000L
    private const val MILLIS_PER_MINUTE = 60_000L

    private val CODEC_LABELS: Map<String, String> = mapOf(
        "video/avc" to "H.264 / AVC",
        "video/hevc" to "H.265 / HEVC",
        "video/x-vnd.on2.vp9" to "VP9",
        "video/av01" to "AV1",
        "video/mp4v-es" to "MPEG-4",
        "video/3gpp" to "H.263",
        "audio/mp4a-latm" to "AAC",
        "audio/mpeg" to "MP3",
        "audio/flac" to "FLAC",
        "audio/opus" to "Opus",
        "audio/vorbis" to "Vorbis",
        "audio/ac3" to "AC-3",
        "audio/eac3" to "E-AC-3",
        "audio/raw" to "PCM",
        "audio/amr-wb" to "AMR-WB",
        "audio/amr-nb" to "AMR-NB"
    )

    /** 编码 MIME 转友好名称；未知 MIME 返回最后一段大写名称，空串返回「未知」。 */
    fun codecLabel(mimeType: String?): String {
        val normalized = mimeType?.trim()?.lowercase().orEmpty()
        if (normalized.isEmpty()) return UNKNOWN_LABEL
        CODEC_LABELS[normalized]?.let { return it }
        val suffix = normalized.substringAfter('/', missingDelimiterValue = normalized)
        return suffix.uppercase().ifEmpty { UNKNOWN_LABEL }
    }

    /** 字节数格式化为 B / KB / MB / GB，保留一位小数；负数返回「未知」，0 返回「0 B」。 */
    fun formatFileSize(bytes: Long): String {
        if (bytes < 0L) return UNKNOWN_LABEL
        if (bytes == 0L) return "0 B"
        return when {
            bytes < 1_024L -> "$bytes B"
            bytes < 1_048_576L -> "${oneDecimal(bytes / BYTES_PER_KB)} KB"
            bytes < 1_073_741_824L -> "${oneDecimal(bytes / BYTES_PER_MB)} MB"
            else -> "${oneDecimal(bytes / BYTES_PER_GB)} GB"
        }
    }

    /** 毫秒时长格式化为 mm:ss 或 h:mm:ss；非正数返回「未知」。 */
    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return UNKNOWN_LABEL
        val totalSeconds = durationMs / 1_000L
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "$hours:${minutes.twoDigits()}:${seconds.twoDigits()}"
        } else {
            "$minutes:${seconds.twoDigits()}"
        }
    }

    /** 宽高格式化为「1920 × 1080」；任一非正返回「未知」。 */
    fun formatResolution(width: Int, height: Int): String {
        if (width <= 0 || height <= 0) return UNKNOWN_LABEL
        return "$width × $height"
    }

    /** 比特率格式化为 kbps / Mbps；非正返回「未知」。 */
    fun formatBitrate(bitsPerSecond: Long): String {
        if (bitsPerSecond <= 0L) return UNKNOWN_LABEL
        if (bitsPerSecond < 1_000_000L) {
            return "${(bitsPerSecond / 1_000.0).roundToInt()} kbps"
        }
        return "${oneDecimal(bitsPerSecond / 1_000_000.0)} Mbps"
    }

    /** 采样率格式化为 kHz；非正返回「未知」。 */
    fun formatSampleRate(sampleRateHz: Int): String {
        if (sampleRateHz <= 0) return UNKNOWN_LABEL
        return "${oneDecimal(sampleRateHz / 1_000.0)} kHz"
    }

    /** 声道数转本地化标签；0 或负数返回本地化未知文案。 */
    fun formatChannels(channelCount: Int): String = when {
        channelCount <= 0 -> UNKNOWN_LABEL
        channelCount == 1 -> UserFacingText.string(DomainStringKey.CHANNEL_MONO)
        channelCount == 2 -> UserFacingText.string(DomainStringKey.CHANNEL_STEREO)
        else -> UserFacingText.plural(
            DomainPluralKey.CHANNEL_COUNT,
            channelCount,
            channelCount,
        )
    }

    /** 音视频流摘要：未知字段安全跳过，全未知返回「未知」。 */
    fun formatStreamSummary(codecMimeType: String?, channels: Int, sampleRateHz: Int): String {
        val parts = buildList {
            codecMimeType?.takeIf { it.isNotBlank() }?.let { add(codecLabel(it)) }
            if (channels > 0) add(formatChannels(channels))
            if (sampleRateHz > 0) add(formatSampleRate(sampleRateHz))
        }
        return parts.joinToString(infoSeparator()).ifEmpty { UNKNOWN_LABEL }
    }

    /** 把总时长毫秒拆为小时/分钟/秒展示文本，用于详情行。 */
    fun formatDurationVerbose(durationMs: Long): String {
        if (durationMs <= 0L) return UNKNOWN_LABEL
        val hours = durationMs / MILLIS_PER_HOUR
        val minutes = (durationMs % MILLIS_PER_HOUR) / MILLIS_PER_MINUTE
        val seconds = (durationMs % MILLIS_PER_MINUTE) / 1_000L
        return buildList {
            if (hours > 0L) {
                add(UserFacingText.string(DomainStringKey.DURATION_HOURS_FORMAT, hours))
            }
            if (minutes > 0L) {
                add(UserFacingText.string(DomainStringKey.DURATION_MINUTES_FORMAT, minutes))
            }
            if (seconds > 0L || isEmpty()) {
                add(UserFacingText.string(DomainStringKey.DURATION_SECONDS_FORMAT, seconds))
            }
        }.joinToString(" ")
    }

    /** 画面技术行：分辨率 · 视频编码 · 码率；未知项跳过，全未知返回「未知」。 */
    fun formatVideoTechLine(
        width: Int,
        height: Int,
        mimeType: String?,
        bitrateBps: Long,
    ): String {
        val parts = buildList {
            if (width > 0 && height > 0) add(formatResolution(width, height))
            if (!mimeType.isNullOrBlank()) add(codecLabel(mimeType))
            if (bitrateBps > 0L) add(formatBitrate(bitrateBps))
        }
        return parts.joinToString(infoSeparator()).ifEmpty { UNKNOWN_LABEL }
    }

    /** 声音技术行：音频编码 · 声道 · 采样率 · 码率；未知项跳过，全未知返回「未知」。 */
    fun formatAudioTechLine(
        mimeType: String?,
        sampleRateHz: Int,
        channelCount: Int,
        bitrateBps: Long,
    ): String {
        val parts = buildList {
            if (!mimeType.isNullOrBlank()) add(codecLabel(mimeType))
            if (channelCount > 0) add(formatChannels(channelCount))
            if (sampleRateHz > 0) add(formatSampleRate(sampleRateHz))
            if (bitrateBps > 0L) add(formatBitrate(bitrateBps))
        }
        return parts.joinToString(infoSeparator()).ifEmpty { UNKNOWN_LABEL }
    }

    /** 由已选轨道格式生成画面行与声音行；轨道缺失对应行为 null。 */
    fun formatTrackSummary(
        video: TrackFormatSelection?,
        audio: TrackFormatSelection?,
    ): MediaTechSummary = MediaTechSummary(
        videoLine = video?.let {
            formatVideoTechLine(it.width, it.height, it.mimeType, it.bitrateBps)
        },
        audioLine = audio?.let {
            formatAudioTechLine(it.mimeType, it.sampleRateHz, it.channelCount, it.bitrateBps)
        },
    )

    /** 选择指定类型的轨道格式：优先已选且格式有效的轨道，否则首个格式有效的轨道。 */
    fun selectTrackFormat(
        candidates: List<TrackFormatCandidate>,
        kind: MediaTrackKind,
    ): TrackFormatSelection? {
        val usable = candidates.filter { it.kind == kind && it.hasUsableFormat(kind) }
        val chosen = usable.firstOrNull { it.selected } ?: usable.firstOrNull() ?: return null
        return TrackFormatSelection(
            width = chosen.width.coerceAtLeast(0),
            height = chosen.height.coerceAtLeast(0),
            mimeType = chosen.mimeType?.takeIf { it.isNotBlank() },
            bitrateBps = chosen.bitrateBps.coerceAtLeast(0L),
            sampleRateHz = chosen.sampleRateHz.coerceAtLeast(0),
            channelCount = chosen.channelCount.coerceAtLeast(0),
        )
    }

    private fun TrackFormatCandidate.hasUsableFormat(kind: MediaTrackKind): Boolean =
        when (kind) {
            MediaTrackKind.VIDEO -> (width > 0 && height > 0) ||
                !mimeType.isNullOrBlank() ||
                bitrateBps > 0L

            MediaTrackKind.AUDIO -> !mimeType.isNullOrBlank() ||
                sampleRateHz > 0 ||
                channelCount > 0 ||
                bitrateBps > 0L
        }

    private fun infoSeparator(): String = UserFacingText.string(DomainStringKey.MEDIA_INFO_SEPARATOR)

    private fun oneDecimal(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
    }

    private fun Long.twoDigits(): String = if (this < 10L) "0$this" else toString()
}

/** 技术信息轨道类型。 */
enum class MediaTrackKind { VIDEO, AUDIO }

/** 轨道格式候选：由播放层从 Media3 轨道转换而来，供纯规则挑选。 */
data class TrackFormatCandidate(
    val kind: MediaTrackKind,
    val selected: Boolean = false,
    val width: Int = 0,
    val height: Int = 0,
    val mimeType: String? = null,
    val bitrateBps: Long = 0L,
    val sampleRateHz: Int = 0,
    val channelCount: Int = 0,
)

/** 选中的轨道格式：承载画面与声音技术行所需的全部字段。 */
data class TrackFormatSelection(
    val width: Int = 0,
    val height: Int = 0,
    val mimeType: String? = null,
    val bitrateBps: Long = 0L,
    val sampleRateHz: Int = 0,
    val channelCount: Int = 0,
)

/** 技术信息摘要：videoLine 与 audioLine 在对应轨道缺失时为 null。 */
data class MediaTechSummary(
    val videoLine: String? = null,
    val audioLine: String? = null,
)
