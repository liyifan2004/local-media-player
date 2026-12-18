/*
[INPUT]: 依赖 Kotlin 标准库、java.net（URI、URISyntaxException）与同包 MediaTitlePolicy、MediaType；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 NetworkUrlError、NetworkMediaPolicy（validateNetworkUrl、titleFromUrl（接受可选本地化 fallbackTitle）、mediaTypeFromUrl、errorMessage（经 UserFacingText 读取资源）、MAX_URL_LENGTH、MAX_TITLE_CODE_POINTS、经 UserFacingText 读取资源的 FALLBACK_TITLE）
[POS]: domain 层的网络媒体直链纯规则。首页网络媒体对话框实时校验并映射错误文案；播放器用标题与类型构造临时外部媒体条目。仅允许 HTTPS 直链，不依赖 Android 类，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

enum class NetworkUrlError {
    EMPTY,
    TOO_LONG,
    INVALID_FORMAT,
    INSECURE_SCHEME,
    UNSUPPORTED_SCHEME,
    MISSING_HOST,
}

object NetworkMediaPolicy {
    const val MAX_URL_LENGTH: Int = 2048
    const val MAX_TITLE_CODE_POINTS: Int = 80
    val FALLBACK_TITLE: String get() = UserFacingText.string(DomainStringKey.NETWORK_MEDIA)

    private const val HTTPS_PREFIX = "https://"
    private const val HTTP_PREFIX = "http://"
    private const val MAX_PORT: Int = 65535
    private val SCHEME_PATTERN = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")

    private val AUDIO_EXTENSIONS = setOf(
        "mp3",
        "m4a",
        "aac",
        "flac",
        "ogg",
        "opus",
        "wav",
        "wma",
        "amr",
    )

    /** 校验网络媒体直链：仅允许无空白、无控制字符且带主机的 HTTPS 地址。返回 null 表示合法。 */
    fun validateNetworkUrl(raw: String): NetworkUrlError? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return NetworkUrlError.EMPTY
        if (trimmed.length > MAX_URL_LENGTH) return NetworkUrlError.TOO_LONG
        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) {
            return NetworkUrlError.INVALID_FORMAT
        }
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith(HTTP_PREFIX)) return NetworkUrlError.INSECURE_SCHEME
        if (!lower.startsWith(HTTPS_PREFIX)) {
            return if (SCHEME_PATTERN.containsMatchIn(trimmed)) {
                NetworkUrlError.UNSUPPORTED_SCHEME
            } else {
                NetworkUrlError.INVALID_FORMAT
            }
        }
        val authority = trimmed.substring(HTTPS_PREFIX.length)
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
        if (authority.isEmpty()) return NetworkUrlError.MISSING_HOST
        val hostCandidate = authority.substringAfterLast('@').let { hostPart ->
            if (hostPart.startsWith('[')) hostPart.substringBefore(']') else hostPart.substringBefore(':')
        }
        if (hostCandidate.isBlank() || hostCandidate == "[") return NetworkUrlError.MISSING_HOST
        val parsed = try {
            URI(trimmed)
        } catch (_: URISyntaxException) {
            return NetworkUrlError.INVALID_FORMAT
        }
        if (!parsed.isAbsolute) return NetworkUrlError.INVALID_FORMAT
        val host = parsed.host
        if (host.isNullOrBlank()) return NetworkUrlError.INVALID_FORMAT
        val port = parsed.port
        if (port != -1 && (port <= 0 || port > MAX_PORT)) {
            return NetworkUrlError.INVALID_FORMAT
        }
        return null
    }

    /** 从解码后的路径末段生成展示标题；去除查询与片段，清理控制字符并截断到 80 码点。fallbackTitle 供调用层传入当前语言回退标题。 */
    fun titleFromUrl(
        url: String,
        fallbackTitle: String = UserFacingText.string(DomainStringKey.NETWORK_MEDIA),
    ): String {
        val trimmed = url.trim()
        val path = parsePathOrFallback(trimmed)
        val segment = path.substringAfterLast('/')
        val sanitized = buildString(segment.length) {
            for (char in segment) {
                append(if (char.isISOControl()) ' ' else char)
            }
        }
        val normalized = MediaTitlePolicy.normalizeTitle(sanitized)
        if (normalized.isEmpty()) return fallbackTitle.ifBlank { FALLBACK_TITLE }
        return truncateCodePoints(normalized, MAX_TITLE_CODE_POINTS)
    }

    /** 按路径扩展名判断媒体类型：常见音频扩展名返回 AUDIO，其余（含未知与无扩展名）返回 VIDEO。 */
    fun mediaTypeFromUrl(url: String): MediaType {
        val path = parsePathOrFallback(url.trim())
        val fileName = path.substringAfterLast('/')
        val extension = fileName.substringAfterLast('.', missingDelimiterValue = "")
            .lowercase(Locale.ROOT)
        return if (extension in AUDIO_EXTENSIONS) MediaType.AUDIO else MediaType.VIDEO
    }

    /** 错误类别对应的本地化文案；经 UserFacingText 读取当前应用语言资源。 */
    fun errorMessage(error: NetworkUrlError): String = when (error) {
        NetworkUrlError.EMPTY -> UserFacingText.string(DomainStringKey.NETWORK_ERROR_EMPTY)
        NetworkUrlError.TOO_LONG -> UserFacingText.string(DomainStringKey.NETWORK_ERROR_TOO_LONG)
        NetworkUrlError.INVALID_FORMAT -> UserFacingText.string(DomainStringKey.NETWORK_ERROR_INVALID_FORMAT)
        NetworkUrlError.INSECURE_SCHEME -> UserFacingText.string(
            DomainStringKey.NETWORK_ERROR_INSECURE_SCHEME,
        )
        NetworkUrlError.UNSUPPORTED_SCHEME -> UserFacingText.string(
            DomainStringKey.NETWORK_ERROR_UNSUPPORTED_SCHEME,
        )
        NetworkUrlError.MISSING_HOST -> UserFacingText.string(DomainStringKey.NETWORK_ERROR_MISSING_HOST)
    }

    private fun parsePathOrFallback(trimmed: String): String {
        val uriPath = try {
            URI(trimmed).path
        } catch (_: URISyntaxException) {
            null
        }
        return uriPath ?: trimmed.substringBefore('#').substringBefore('?')
    }

    private fun truncateCodePoints(text: String, maxCodePoints: Int): String {
        if (text.codePointCount(0, text.length) <= maxCodePoints) return text
        val endIndex = text.offsetByCodePoints(0, maxCodePoints)
        return text.substring(0, endIndex)
    }
}
