/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库与 java.util.Locale；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 PlaybackErrorCategory、PlaybackErrorClassification 与 PlaybackErrorPolicy（classifyErrorCode、friendlyErrorMessage、isRetryable、truncateRawDetail 与经 UserFacingText 读取资源的本地化错误文案属性）
[POS]: domain 层的播放错误归类纯规则。PlayerScreen 在 ExoPlayer onPlayerError 时传入 Media3 errorCodeName 与原始 message，得到用户可读主文案与截断后的原始详情；按文件不可访问、格式或解码不支持、网络连接失败、网络超时、网络 HTTP 错误、IO 读取失败、未知七类给出本地化固定提示与恢复方向；isRetryable 把文件不可访问与格式不支持判定为不可重试，供错误弹层隐藏重试并改提供恢复动作。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.util.Locale

enum class PlaybackErrorCategory {
    FILE_UNAVAILABLE,
    UNSUPPORTED_FORMAT,
    NETWORK_CONNECTION_FAILED,
    NETWORK_TIMEOUT,
    NETWORK_HTTP_ERROR,
    READ_FAILED,
    UNKNOWN,
}

data class PlaybackErrorClassification(
    val category: PlaybackErrorCategory,
    val friendlyMessage: String,
    val rawDetail: String?,
)

object PlaybackErrorPolicy {
    const val MAX_RAW_DETAIL_CODE_POINTS: Int = 120

    val MESSAGE_FILE_UNAVAILABLE: String
        get() = UserFacingText.string(DomainStringKey.PLAYBACK_ERROR_FILE_UNAVAILABLE)
    val MESSAGE_UNSUPPORTED_FORMAT: String
        get() = UserFacingText.string(DomainStringKey.PLAYBACK_ERROR_UNSUPPORTED_FORMAT)
    val MESSAGE_NETWORK_CONNECTION_FAILED: String
        get() = UserFacingText.string(DomainStringKey.PLAYBACK_ERROR_NETWORK_CONNECTION)
    val MESSAGE_NETWORK_TIMEOUT: String
        get() = UserFacingText.string(DomainStringKey.PLAYBACK_ERROR_NETWORK_TIMEOUT)
    val MESSAGE_NETWORK_HTTP_ERROR: String
        get() = UserFacingText.string(DomainStringKey.PLAYBACK_ERROR_NETWORK_HTTP)
    val MESSAGE_READ_FAILED: String
        get() = UserFacingText.string(DomainStringKey.PLAYBACK_ERROR_READ_FAILED)
    val MESSAGE_UNKNOWN: String
        get() = UserFacingText.string(DomainStringKey.PLAYBACK_ERROR_UNKNOWN)

    private val WHITESPACE_REGEX = Regex("\\s+")

    private val FILE_UNAVAILABLE_KEYWORDS = listOf(
        "file not found",
        "no such file",
        "does not exist",
        "permission denied",
        "enoent",
        "eacces",
        "文件不存在",
        "文件已被",
        "无法访问",
        "无权限",
    )

    private val UNSUPPORTED_FORMAT_KEYWORDS = listOf(
        "unsupported",
        "not supported",
        "decoder",
        "decode",
        "decoding",
        "malformed",
        "codec",
        "format",
        "无法解码",
        "不支持",
        "格式",
    )

    private val NETWORK_TIMEOUT_KEYWORDS = listOf(
        "timeout",
        "timed out",
        "超时",
    )

    private val NETWORK_HTTP_KEYWORDS = listOf(
        "http",
        "status code",
        "status=",
        "server returned",
        "服务器",
    )

    private val NETWORK_CONNECTION_KEYWORDS = listOf(
        "network",
        "connection",
        "socket",
        "connect failed",
        "unreachable",
        "网络",
        "连接",
    )

    private val READ_FAILED_KEYWORDS = listOf(
        "i/o",
        "ioexception",
        "io error",
        "input/output",
        "failed to read",
        "read error",
        "读取",
    )

    /**
     * 先将 Media3 errorCodeName 归类；code 为空或未识别时按原始 message 关键词兜底；
     * 两者均无法判定时归为 UNKNOWN。原始详情折叠空白并按码点截断至 120 字符。
     */
    fun classifyErrorCode(
        errorCodeName: String?,
        message: String?,
        isRemoteMedia: Boolean = true,
    ): PlaybackErrorClassification {
        val rawCategory = categoryFromCodeName(errorCodeName)
            ?: categoryFromMessage(message)
            ?: PlaybackErrorCategory.UNKNOWN
        val category = if (!isRemoteMedia && rawCategory.isNetworkCategory()) {
            PlaybackErrorCategory.READ_FAILED
        } else {
            rawCategory
        }
        return PlaybackErrorClassification(
            category = category,
            friendlyMessage = friendlyMessageFor(category),
            rawDetail = truncateRawDetail(message),
        )
    }

    /** 文件不可访问与格式不支持属于不可重试错误：隐藏重试入口并提供恢复动作。 */
    fun isRetryable(category: PlaybackErrorCategory?): Boolean = category != PlaybackErrorCategory.FILE_UNAVAILABLE &&
        category != PlaybackErrorCategory.UNSUPPORTED_FORMAT

    fun friendlyErrorMessage(errorCodeName: String?, message: String?): String = classifyErrorCode(errorCodeName, message).friendlyMessage

    fun friendlyErrorMessage(rawMessage: String?): String = classifyErrorCode(errorCodeName = null, message = rawMessage).friendlyMessage

    /** 折叠连续空白与换行；空白返回 null；超过 120 码点时截取前 119 码点并补省略号。 */
    fun truncateRawDetail(rawMessage: String?): String? {
        val normalized = rawMessage
            ?.replace(WHITESPACE_REGEX, " ")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return null
        if (normalized.codePointCount(0, normalized.length) <= MAX_RAW_DETAIL_CODE_POINTS) {
            return normalized
        }
        val endIndex = normalized.offsetByCodePoints(0, MAX_RAW_DETAIL_CODE_POINTS - 1)
        return normalized.substring(0, endIndex) + "…"
    }

    private fun friendlyMessageFor(category: PlaybackErrorCategory): String = when (category) {
        PlaybackErrorCategory.FILE_UNAVAILABLE -> MESSAGE_FILE_UNAVAILABLE
        PlaybackErrorCategory.UNSUPPORTED_FORMAT -> MESSAGE_UNSUPPORTED_FORMAT
        PlaybackErrorCategory.NETWORK_CONNECTION_FAILED -> MESSAGE_NETWORK_CONNECTION_FAILED
        PlaybackErrorCategory.NETWORK_TIMEOUT -> MESSAGE_NETWORK_TIMEOUT
        PlaybackErrorCategory.NETWORK_HTTP_ERROR -> MESSAGE_NETWORK_HTTP_ERROR
        PlaybackErrorCategory.READ_FAILED -> MESSAGE_READ_FAILED
        PlaybackErrorCategory.UNKNOWN -> MESSAGE_UNKNOWN
    }

    private fun categoryFromCodeName(errorCodeName: String?): PlaybackErrorCategory? {
        val code = errorCodeName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return when (code.uppercase(Locale.ROOT)) {
            "ERROR_CODE_IO_FILE_NOT_FOUND",
            "ERROR_CODE_IO_NO_PERMISSION",
            "ERROR_CODE_PERMISSION_DENIED",
            -> PlaybackErrorCategory.FILE_UNAVAILABLE

            "ERROR_CODE_DECODING_FORMAT_UNSUPPORTED",
            "ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES",
            "ERROR_CODE_DECODING_FAILED",
            "ERROR_CODE_DECODING_RESOURCES_RECLAIMED",
            "ERROR_CODE_DECODER_INIT_FAILED",
            "ERROR_CODE_DECODER_QUERY_FAILED",
            "ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED",
            "ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED",
            "ERROR_CODE_PARSING_CONTAINER_MALFORMED",
            "ERROR_CODE_PARSING_MANIFEST_MALFORMED",
            "ERROR_CODE_AUDIO_TRACK_INIT_FAILED",
            "ERROR_CODE_AUDIO_TRACK_WRITE_FAILED",
            "ERROR_CODE_AUDIO_TRACK_OFFLOAD_INIT_FAILED",
            "ERROR_CODE_AUDIO_TRACK_OFFLOAD_WRITE_FAILED",
            "ERROR_CODE_VIDEO_FRAME_PROCESSOR_INIT_FAILED",
            "ERROR_CODE_VIDEO_FRAME_PROCESSING_FAILED",
            "ERROR_CODE_NOT_SUPPORTED",
            -> PlaybackErrorCategory.UNSUPPORTED_FORMAT

            "ERROR_CODE_IO_NETWORK_CONNECTION_FAILED",
            "ERROR_CODE_DISCONNECTED",
            -> PlaybackErrorCategory.NETWORK_CONNECTION_FAILED

            "ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT",
            "ERROR_CODE_TIMEOUT",
            -> PlaybackErrorCategory.NETWORK_TIMEOUT

            "ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE",
            "ERROR_CODE_IO_BAD_HTTP_STATUS",
            "ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED",
            -> PlaybackErrorCategory.NETWORK_HTTP_ERROR

            "ERROR_CODE_IO_UNSPECIFIED",
            "ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE",
            -> PlaybackErrorCategory.READ_FAILED

            else -> null
        }
    }

    private fun categoryFromMessage(message: String?): PlaybackErrorCategory? {
        val normalized = message?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() } ?: return null
        return when {
            FILE_UNAVAILABLE_KEYWORDS.any(normalized::contains) -> {
                PlaybackErrorCategory.FILE_UNAVAILABLE
            }

            UNSUPPORTED_FORMAT_KEYWORDS.any(normalized::contains) -> {
                PlaybackErrorCategory.UNSUPPORTED_FORMAT
            }

            NETWORK_TIMEOUT_KEYWORDS.any(normalized::contains) -> {
                PlaybackErrorCategory.NETWORK_TIMEOUT
            }

            NETWORK_HTTP_KEYWORDS.any(normalized::contains) -> {
                PlaybackErrorCategory.NETWORK_HTTP_ERROR
            }

            NETWORK_CONNECTION_KEYWORDS.any(normalized::contains) -> {
                PlaybackErrorCategory.NETWORK_CONNECTION_FAILED
            }

            READ_FAILED_KEYWORDS.any(normalized::contains) -> {
                PlaybackErrorCategory.READ_FAILED
            }

            else -> null
        }
    }

    private fun PlaybackErrorCategory.isNetworkCategory(): Boolean = when (this) {
        PlaybackErrorCategory.NETWORK_CONNECTION_FAILED,
        PlaybackErrorCategory.NETWORK_TIMEOUT,
        PlaybackErrorCategory.NETWORK_HTTP_ERROR,
        -> true
        else -> false
    }
}
