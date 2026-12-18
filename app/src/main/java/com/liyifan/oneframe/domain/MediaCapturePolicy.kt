/*
[INPUT]: 依赖 java.text.SimpleDateFormat、java.util.Date、java.util.Locale、java.util.TimeZone 与 Kotlin 标准库；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 CaptureImageFormat、CaptureDimensions 与 MediaCapturePolicy（标题清洗与经 UserFacingText 读取资源的回退标题、时间戳文件名、尺寸校验与等比缩放、保存路径与 MIME 常量）
[POS]: domain 层的视频截图纯规则。PlayerCapture 用它生成文件名、计算安全尺寸与保存目录，不依赖 Android。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class CaptureImageFormat(val extension: String, val mimeType: String) {
    PNG("png", "image/png"),
    JPEG("jpg", "image/jpeg"),
}

data class CaptureDimensions(val width: Int, val height: Int) {
    val isValid: Boolean
        get() = width > 0 && height > 0
}

object MediaCapturePolicy {
    const val MAX_EDGE_PX: Int = 4096
    const val MAX_TITLE_LENGTH: Int = 60
    val FALLBACK_TITLE: String get() = UserFacingText.string(DomainStringKey.CAPTURE_FALLBACK_TITLE)
    const val DIRECTORY_NAME: String = "OneFrame"
    const val RELATIVE_PATH: String = "Pictures/OneFrame"
    const val PNG_MIME_TYPE: String = "image/png"
    const val JPEG_MIME_TYPE: String = "image/jpeg"
    const val JPEG_QUALITY: Int = 90
    const val TIMESTAMP_PATTERN: String = "yyyyMMdd_HHmmss"

    private val ILLEGAL_CHARACTERS: Set<Char> = setOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')

    fun sanitizeTitle(title: String): String {
        val builder = StringBuilder(title.length)
        for (character in title) {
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
        if (normalized.isEmpty()) return FALLBACK_TITLE
        return truncateCodePoints(normalized, MAX_TITLE_LENGTH)
            .trimEnd { it.isWhitespace() || it == '.' }
            .ifEmpty { FALLBACK_TITLE }
    }

    fun buildFileName(
        title: String,
        timestampMs: Long,
        format: CaptureImageFormat = CaptureImageFormat.PNG,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.US,
    ): String {
        val formatter = SimpleDateFormat(TIMESTAMP_PATTERN, locale).apply {
            this.timeZone = timeZone
        }
        val timestamp = formatter.format(Date(timestampMs))
        return "${sanitizeTitle(title)}_$timestamp.${format.extension}"
    }

    fun isValidDimensions(width: Int, height: Int): Boolean = width > 0 && height > 0

    fun fitDimensions(
        width: Int,
        height: Int,
        maxEdge: Int = MAX_EDGE_PX,
    ): CaptureDimensions? {
        if (!isValidDimensions(width, height) || maxEdge <= 0) return null
        if (width <= maxEdge && height <= maxEdge) return CaptureDimensions(width, height)
        return if (width >= height) {
            CaptureDimensions(
                width = maxEdge,
                height = ((height.toLong() * maxEdge) / width).toInt().coerceAtLeast(1),
            )
        } else {
            CaptureDimensions(
                width = ((width.toLong() * maxEdge) / height).toInt().coerceAtLeast(1),
                height = maxEdge,
            )
        }
    }

    private fun truncateCodePoints(text: String, maxCodePoints: Int): String {
        if (text.codePointCount(0, text.length) <= maxCodePoints) return text
        val endIndex = text.offsetByCodePoints(0, maxCodePoints)
        return text.substring(0, endIndex)
    }

    private val WHITESPACE_PATTERN = Regex("\\s+")
}
