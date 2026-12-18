/*
[INPUT]: 依赖 java.io.ByteArrayOutputStream、java.net（URI、URISyntaxException）、java.util.Locale；依赖同包 MediaType、MediaTitlePolicy、NetworkMediaPolicy；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 ExternalFilePolicy（MAX_URI_LENGTH、MAX_TITLE_CODE_POINTS、FALLBACK_TITLE/SHARED_FALLBACK_TITLE 本地化回退词属性、isSupportedIncomingUri、supportedIncomingUris、selectIncomingUris 截断结果与丢弃计数、firstSupportedIncomingUri、displayTitleFromUri（接受可选 fallbackTitle/sharedFallbackTitle）、mediaTypeFromMime）
[POS]: domain 层的系统「打开方式」与分享音视频纯规则。MainActivity 校验 URI 并筛选多文件；AppNavHost 查询 displayName 与 MIME 后调用本规则生成标题与媒体类型并写入 ExternalMediaHandoff；content:// 要求非空 authority，file:// 仅接受共享存储根（/sdcard/、/storage/、/mnt/sdcard/）下的绝对路径并拒绝 authority、查询/片段、. 与 .. 路径段及编码穿越，防止读取任意应用私有路径；不依赖 Android 类，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

object ExternalFilePolicy {
    const val MAX_URI_LENGTH: Int = 4096
    const val MAX_TITLE_CODE_POINTS: Int = 80
    val FALLBACK_TITLE: String get() = UserFacingText.string(DomainStringKey.UNTITLED_MEDIA)
    val SHARED_FALLBACK_TITLE: String get() = UserFacingText.string(DomainStringKey.SHARED_MEDIA)

    private const val CONTENT_PREFIX = "content://"
    private const val FILE_PREFIX = "file://"

    /** file:// 仅允许共享存储根下的绝对文件路径，拒绝应用私有目录与系统目录。 */
    private val FILE_URI_ALLOWED_ROOTS = listOf(
        "/sdcard/",
        "/storage/",
        "/mnt/sdcard/",
    )

    private val VIDEO_APPLICATION_MIME_TYPES = setOf(
        "application/x-matroska",
        "application/x-mpegurl",
        "application/vnd.apple.mpegurl",
    )

    /** 校验外部传入 URI：仅接受长度合理、无控制字符的 content:// 或 file://。 */
    fun isSupportedIncomingUri(raw: String?): Boolean {
        val trimmed = raw?.trim() ?: return false
        if (trimmed.isEmpty() || trimmed.length > MAX_URI_LENGTH) return false
        if (trimmed.any { it.isISOControl() }) return false
        val lower = trimmed.lowercase(Locale.ROOT)
        return when {
            lower.startsWith(CONTENT_PREFIX) -> {
                val remainder = trimmed.substring(CONTENT_PREFIX.length)
                val authority = remainder
                    .substringBefore('/')
                    .substringBefore('?')
                    .substringBefore('#')
                authority.isNotEmpty() && authority.none { it.isWhitespace() }
            }

            lower.startsWith(FILE_PREFIX) -> isSafeFileUri(trimmed)

            else -> false
        }
    }

    /**
     * 校验 file:// URI：必须为共享存储根下的绝对路径，禁止远程/本地 authority、查询与片段，
     * 拒绝「.」「..」路径段（含百分号编码穿越），避免通过外部打开读取任意应用私有或系统文件。
     */
    private fun isSafeFileUri(trimmed: String): Boolean {
        val parsed = try {
            URI(trimmed)
        } catch (_: URISyntaxException) {
            return false
        }
        if (!"file".equals(parsed.scheme, ignoreCase = true)) return false
        if (!parsed.authority.isNullOrEmpty()) return false
        if (parsed.rawQuery != null || parsed.rawFragment != null) return false
        val path = parsed.path ?: return false
        if (!path.startsWith("/")) return false
        val segments = path.split('/')
        if (segments.any { segment -> segment == "." || segment == ".." }) return false
        return FILE_URI_ALLOWED_ROOTS.any { root ->
            path.startsWith(root) &&
                path.length > root.length &&
                path.substring(root.length).trim('/').isNotEmpty()
        }
    }

    /** 从候选 URI 列表中按原顺序取全部受支持 URI（去首尾空白并去重）；没有则返回空列表。 */
    fun supportedIncomingUris(candidates: List<String?>): List<String> {
        val supported = LinkedHashSet<String>()
        for (candidate in candidates) {
            val trimmed = candidate?.trim() ?: continue
            if (isSupportedIncomingUri(trimmed)) supported += trimmed
        }
        return supported.toList()
    }

    /** 筛选并按上限截断外部媒体 URI 的结果：保留列表与超过上限被丢弃的数量。 */
    data class IncomingUriSelection(
        val uris: List<String>,
        val droppedCount: Int,
    )

    /**
     * 按原顺序筛出受支持 URI 并最多保留 maxItems 条；
     * droppedCount 统计受支持但被上限截断的数量，供调用方提示用户或记录诊断日志。
     */
    fun selectIncomingUris(
        candidates: List<String?>,
        maxItems: Int,
    ): IncomingUriSelection {
        val supported = supportedIncomingUris(candidates)
        val limit = maxItems.coerceAtLeast(0)
        val uris = supported.take(limit)
        return IncomingUriSelection(uris = uris, droppedCount = supported.size - uris.size)
    }

    /** 从候选 URI 列表中取第一个受支持的 URI（去首尾空白）；没有则返回 null。 */
    fun firstSupportedIncomingUri(candidates: List<String?>): String? =
        supportedIncomingUris(candidates).firstOrNull()

    /** 生成展示标题：优先 displayName，其次 URI 路径末段，均无有效文本时按来源回退；回退文案可由调用层本地化传入。 */
    fun displayTitleFromUri(
        uriString: String,
        displayName: String?,
        fallbackType: MediaType,
        fallbackTitle: String = UserFacingText.string(DomainStringKey.UNTITLED_MEDIA),
        sharedFallbackTitle: String = UserFacingText.string(DomainStringKey.SHARED_MEDIA),
    ): String {
        val fromDisplayName = cleanTitle(displayName)
        if (fromDisplayName.isNotEmpty()) {
            return truncateCodePoints(fromDisplayName, MAX_TITLE_CODE_POINTS)
        }
        val fromPath = cleanTitle(extractLastPathSegment(uriString))
        if (fromPath.isNotEmpty()) {
            return truncateCodePoints(fromPath, MAX_TITLE_CODE_POINTS)
        }
        return if (uriString.trim().startsWith(CONTENT_PREFIX, ignoreCase = true)) {
            sharedFallbackTitle.ifBlank { SHARED_FALLBACK_TITLE }
        } else {
            fallbackTitle.ifBlank { FALLBACK_TITLE }
        }
    }

    /** 从 MIME 推断媒体类型；MIME 缺失、通配或 application/octet-stream 时按 URI/文件名扩展名回退。 */
    fun mediaTypeFromMime(
        mimeType: String?,
        fallbackTitle: String?,
        uri: String,
    ): MediaType {
        val normalized = mimeType
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase(Locale.ROOT)
            .orEmpty()
        if (normalized.startsWith("audio/")) return MediaType.AUDIO
        if (normalized.startsWith("video/")) return MediaType.VIDEO
        if (normalized in VIDEO_APPLICATION_MIME_TYPES) return MediaType.VIDEO
        if (NetworkMediaPolicy.mediaTypeFromUrl(uri) == MediaType.AUDIO) {
            return MediaType.AUDIO
        }
        val title = fallbackTitle?.trim().orEmpty()
        if (title.isNotEmpty() &&
            NetworkMediaPolicy.mediaTypeFromUrl(title) == MediaType.AUDIO
        ) {
            return MediaType.AUDIO
        }
        return MediaType.VIDEO
    }

    private fun cleanTitle(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val withoutExtension = stripExtension(trimmed)
        if (withoutExtension.isEmpty()) return ""
        val sanitized = buildString(withoutExtension.length) {
            for (char in withoutExtension) {
                append(if (char.isISOControl()) ' ' else char)
            }
        }
        return MediaTitlePolicy.normalizeTitle(sanitized)
    }

    private fun stripExtension(name: String): String {
        val dotIndex = name.lastIndexOf('.')
        if (dotIndex < 0) return name
        if (dotIndex == 0) return ""
        return name.substring(0, dotIndex)
    }

    private fun extractLastPathSegment(uriString: String): String {
        val trimmed = uriString.trim()
        val parsedPath = try {
            URI(trimmed).path
        } catch (_: URISyntaxException) {
            null
        }
        if (!parsedPath.isNullOrEmpty()) {
            return parsedPath.substringAfterLast('/')
        }
        val withoutFragment = trimmed.substringBefore('#')
        val withoutQuery = withoutFragment.substringBefore('?')
        val schemeSeparator = withoutQuery.indexOf("://")
        val afterScheme = if (schemeSeparator >= 0) {
            withoutQuery.substring(schemeSeparator + 3)
        } else {
            withoutQuery
        }
        val pathPart = afterScheme.substringAfter('/', missingDelimiterValue = "")
        val rawSegment = pathPart.substringAfterLast('/')
        return percentDecode(rawSegment)
    }

    private fun percentDecode(raw: String): String {
        if ('%' !in raw) return raw
        val bytes = ByteArrayOutputStream(raw.length)
        var index = 0
        while (index < raw.length) {
            val char = raw[index]
            if (char == '%' && index + 2 < raw.length) {
                val value = raw.substring(index + 1, index + 3).toIntOrNull(16)
                if (value != null) {
                    bytes.write(value)
                    index += 3
                    continue
                }
            }
            val codePoint = raw.codePointAt(index)
            val charCount = Character.charCount(codePoint)
            val encoded = raw.substring(index, index + charCount).toByteArray(Charsets.UTF_8)
            bytes.write(encoded, 0, encoded.size)
            index += charCount
        }
        return bytes.toByteArray().toString(Charsets.UTF_8)
    }

    private fun truncateCodePoints(text: String, maxCodePoints: Int): String {
        if (text.codePointCount(0, text.length) <= maxCodePoints) return text
        val endIndex = text.offsetByCodePoints(0, maxCodePoints)
        return text.substring(0, endIndex)
    }
}
