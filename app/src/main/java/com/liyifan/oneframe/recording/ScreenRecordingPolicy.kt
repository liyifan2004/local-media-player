/*
[INPUT]: 依赖 java.text.SimpleDateFormat、java.util（Date、Locale、TimeZone）与 Kotlin 标准库
[OUTPUT]: 导出 ScreenRecordingError、ScreenRecordingOutcome、ScreenRecordingForegroundMode、ScreenRecordingAudioMode、PendingMediaDisposition、RecordingDimensions 与 ScreenRecordingPolicy（文件名生成与分段唯一文件名、前缀净化、按旋转方向计算偶数尺寸、偶数尺寸缩放、MediaStore 判定、内部播放音频编码常量与 audioMode/shouldRecordAudio/requiresRecordAudioPermission 判定、暂停继续计时起点修正 adjustedChronometerStartMs、前台服务类型模式判定、MIME/目录/编码/通知常量、错误到结果映射、遗留 IS_PENDING 条目处置判定与幂等剩余集合计算 remainingPendingUris）
[POS]: recording 包的屏幕录制纯规则。ScreenRecordingService 用其生成输出文件名与分段文件名、计算安全偶数分辨率与按旋转后方向尺寸、按 API 选择内部声音采集模式与前台服务类型、映射失败结果；Controller 与 PlayerScreen 用音频模式决定 API 26–28 版本提示、用结果枚举驱动 HUD 文案；不依赖 Android。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class ScreenRecordingError {
    PERMISSION_DENIED,
    PROJECTION_UNAVAILABLE,
    RECORDER_CONFIGURATION_FAILED,
    STORAGE_UNAVAILABLE,
    RECORDING_FAILED,
}

enum class ScreenRecordingOutcome {
    STARTED,
    SAVED,
    SAVED_APP_STORAGE,
    FAILED,
    PERMISSION_DENIED,
}

enum class ScreenRecordingForegroundMode {
    NONE,
    MEDIA_PROJECTION,
}

/** 录屏音频模式：API 29+ 采集内部播放声音（AudioPlaybackCapture），API 26–28 仅录画面。 */
enum class ScreenRecordingAudioMode {
    NONE,
    INTERNAL_PLAYBACK,
}

fun ScreenRecordingError.toOutcome(): ScreenRecordingOutcome = when (this) {
    ScreenRecordingError.PERMISSION_DENIED -> ScreenRecordingOutcome.PERMISSION_DENIED
    else -> ScreenRecordingOutcome.FAILED
}

enum class PendingMediaDisposition {
    DELETE,
    FORGET,
    KEEP,
}

data class RecordingDimensions(val width: Int, val height: Int) {
    val isValid: Boolean
        get() = width > 0 && height > 0
}

object ScreenRecordingPolicy {
    const val FILE_NAME_PREFIX: String = "OneFrame"
    const val FILE_EXTENSION: String = "mp4"
    const val MIME_TYPE: String = "video/mp4"
    const val DIRECTORY_NAME: String = "OneFrame"
    const val RELATIVE_PATH: String = "Movies/OneFrame"
    const val TIMESTAMP_PATTERN: String = "yyyyMMdd_HHmmss"
    const val MAX_PREFIX_CODE_POINTS: Int = 60
    const val MAX_EDGE_PX: Int = 1920
    const val MIN_EDGE_PX: Int = 2
    const val VIDEO_BITRATE_BPS: Int = 6_000_000
    const val VIDEO_FRAME_RATE: Int = 30
    const val VIDEO_IFRAME_INTERVAL_SECONDS: Int = 1
    const val AUDIO_SAMPLING_RATE_HZ: Int = 44_100
    const val AUDIO_ENCODING_BITRATE_BPS: Int = 128_000
    const val AUDIO_CHANNEL_COUNT: Int = 1
    const val MEDIASTORE_MIN_SDK: Int = 29
    const val FOREGROUND_SERVICE_TYPE_MIN_SDK: Int = 29
    const val AUDIO_PLAYBACK_CAPTURE_MIN_SDK: Int = 29
    const val NOTIFICATION_CHANNEL_ID: String = "screen_recording"
    const val NOTIFICATION_ID: Int = 2002

    private val ILLEGAL_CHARACTERS: Set<Char> = setOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')
    private val WHITESPACE_PATTERN = Regex("\\s+")

    fun sanitizePrefix(prefix: String): String {
        val builder = StringBuilder(prefix.length)
        for (character in prefix) {
            val isControl = character.code < 0x20 || character.code == 0x7F
            if (character in ILLEGAL_CHARACTERS) continue
            if (isControl) {
                builder.append(' ')
                continue
            }
            builder.append(character)
        }
        val normalized = builder.toString()
            .replace(WHITESPACE_PATTERN, " ")
            .trim { it.isWhitespace() || it == '.' }
        if (normalized.isEmpty()) return FILE_NAME_PREFIX
        return truncateCodePoints(normalized, MAX_PREFIX_CODE_POINTS)
            .trimEnd { it.isWhitespace() || it == '.' }
            .ifEmpty { FILE_NAME_PREFIX }
    }

    fun buildFileName(
        timestampMs: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.US,
        prefix: String = FILE_NAME_PREFIX,
    ): String {
        val formatter = SimpleDateFormat(TIMESTAMP_PATTERN, locale).apply {
            this.timeZone = timeZone
        }
        val timestamp = formatter.format(Date(timestampMs))
        return "${sanitizePrefix(prefix)}_$timestamp.$FILE_EXTENSION"
    }

    fun uniqueSegmentFileName(baseFileName: String, segmentIndex: Int): String {
        if (segmentIndex <= 1 || baseFileName.isBlank()) return baseFileName
        val dotIndex = baseFileName.lastIndexOf('.')
        if (dotIndex <= 0) return "${baseFileName}_$segmentIndex"
        return "${baseFileName.substring(0, dotIndex)}_$segmentIndex${baseFileName.substring(dotIndex)}"
    }

    fun orientedSize(
        width: Int,
        height: Int,
        rotation: Int,
        maxEdge: Int = MAX_EDGE_PX,
    ): RecordingDimensions? {
        if (rotation !in 0..3) return null
        val swapsAxes = rotation == 1 || rotation == 3
        return if (swapsAxes) scaleEven(height, width, maxEdge) else scaleEven(width, height, maxEdge)
    }

    fun scaleEven(
        width: Int,
        height: Int,
        maxEdge: Int = MAX_EDGE_PX,
    ): RecordingDimensions? {
        if (width <= 0 || height <= 0 || maxEdge < MIN_EDGE_PX) return null
        val scaledWidth: Int
        val scaledHeight: Int
        if (maxOf(width, height) > maxEdge) {
            if (width >= height) {
                scaledWidth = maxEdge
                scaledHeight = ((height.toLong() * maxEdge) / width).toInt().coerceAtLeast(1)
            } else {
                scaledWidth = ((width.toLong() * maxEdge) / height).toInt().coerceAtLeast(1)
                scaledHeight = maxEdge
            }
        } else {
            scaledWidth = width
            scaledHeight = height
        }
        return RecordingDimensions(
            width = scaledWidth.toEvenAtLeastTwo(),
            height = scaledHeight.toEvenAtLeastTwo(),
        )
    }

    fun usesMediaStore(sdkInt: Int): Boolean = sdkInt >= MEDIASTORE_MIN_SDK

    fun audioMode(sdkInt: Int): ScreenRecordingAudioMode = if (sdkInt >= AUDIO_PLAYBACK_CAPTURE_MIN_SDK) {
        ScreenRecordingAudioMode.INTERNAL_PLAYBACK
    } else {
        ScreenRecordingAudioMode.NONE
    }

    fun shouldRecordAudio(sdkInt: Int): Boolean = audioMode(sdkInt) == ScreenRecordingAudioMode.INTERNAL_PLAYBACK

    /** 内部播放采集的 AudioPlaybackCapture 配置构建要求 RECORD_AUDIO 权限（应用不采集麦克风）；仅画面模式不需要。 */
    fun requiresRecordAudioPermission(audioMode: ScreenRecordingAudioMode): Boolean = when (audioMode) {
        ScreenRecordingAudioMode.NONE -> false
        ScreenRecordingAudioMode.INTERNAL_PLAYBACK -> true
    }

    /**
     * 暂停后继续录制时修正通知计时起点：把暂停时长从起点后移，使 chronometer 显示的已录时长不含暂停时间。
     * 起点或暂停时间为非正数、继续时间早于暂停时间时原样返回起点。
     */
    fun adjustedChronometerStartMs(
        startedAtWallMs: Long,
        pausedAtWallMs: Long,
        resumedAtWallMs: Long,
    ): Long {
        if (startedAtWallMs <= 0L) return startedAtWallMs
        if (pausedAtWallMs <= 0L || resumedAtWallMs <= pausedAtWallMs) return startedAtWallMs
        return startedAtWallMs + (resumedAtWallMs - pausedAtWallMs)
    }

    fun foregroundMode(sdkInt: Int): ScreenRecordingForegroundMode = if (sdkInt < FOREGROUND_SERVICE_TYPE_MIN_SDK) {
        ScreenRecordingForegroundMode.NONE
    } else {
        ScreenRecordingForegroundMode.MEDIA_PROJECTION
    }

    /** 遗留待清理 MediaStore 条目处置：查询失败保留待下次重试，条目已不存在则遗忘记录，仍处于 pending 则删除。 */
    fun pendingMediaDisposition(
        queryFailed: Boolean,
        entryFound: Boolean,
        isPending: Boolean,
    ): PendingMediaDisposition = when {
        queryFailed -> PendingMediaDisposition.KEEP
        !entryFound -> PendingMediaDisposition.FORGET
        isPending -> PendingMediaDisposition.DELETE
        else -> PendingMediaDisposition.FORGET
    }

    /** 清理完成后的待处理集合：仅移除本次已处置 URI，保留未处置与并发新增 URI，重复调用结果一致。 */
    fun remainingPendingUris(
        current: Set<String>,
        resolved: Set<String>,
    ): Set<String> = if (resolved.isEmpty()) current.toSet() else (current - resolved).toSet()

    private fun Int.toEvenAtLeastTwo(): Int = (this and 1.inv()).coerceAtLeast(MIN_EDGE_PX)

    private fun truncateCodePoints(text: String, maxCodePoints: Int): String {
        if (text.codePointCount(0, text.length) <= maxCodePoints) return text
        val endIndex = text.offsetByCodePoints(0, maxCodePoints)
        return text.substring(0, endIndex)
    }
}
