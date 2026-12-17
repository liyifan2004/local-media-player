/*
[INPUT]: 依赖 Kotlin 标准库、java.net.URI、java.net.URISyntaxException 与 java.nio.charset（StandardCharsets、CharacterCodingException）
[OUTPUT]: 导出 DeepLinkTarget（Player/Folder 密封目标）、DeepLinkPolicy（parseDeepLink、encodeFolderPath、SCHEME、MAX_PATH_LENGTH）
[POS]: domain 层的应用内 Deep Link 纯规则。MainActivity 转发 oneframe:// 原始 URI 字符串，AppNavHost 调用 parseDeepLink 映射到播放器或目录路由；Routes.folder 复用 encodeFolderPath 生成路径参数。不依赖 Android 类，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.URISyntaxException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.util.Locale

sealed interface DeepLinkTarget {
    data class Player(val mediaId: Long) : DeepLinkTarget
    data class Folder(val folderId: Long, val path: String = "") : DeepLinkTarget
}

object DeepLinkPolicy {
    const val SCHEME: String = "oneframe"
    const val MAX_PATH_LENGTH: Int = 1024

    private const val HOST_PLAYER = "player"
    private const val HOST_FOLDER = "folder"
    private const val PATH_PARAM = "path"
    private const val HEX_DIGITS = "0123456789ABCDEF"

    /**
     * 解析 oneframe 深链：
     * - oneframe://player/{正整数 mediaId}
     * - oneframe://folder/{正整数 folderId}[?path=<相对路径>]
     * 仅接受无 userinfo/端口/片段的规范层级 URI；任何非法或溢出输入返回 null，不抛异常。
     */
    fun parseDeepLink(raw: String?): DeepLinkTarget? {
        if (raw.isNullOrBlank()) return null
        val uri = try {
            URI(raw)
        } catch (_: URISyntaxException) {
            return null
        }
        val scheme = uri.scheme ?: return null
        if (!scheme.equals(SCHEME, ignoreCase = true)) return null
        if (uri.isOpaque) return null
        if (uri.rawUserInfo != null || uri.port != -1 || uri.rawFragment != null) return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        val id = parsePositiveId(uri.rawPath) ?: return null
        return when (host) {
            HOST_PLAYER -> DeepLinkTarget.Player(id)
            HOST_FOLDER -> {
                val path = parseFolderPath(uri.rawQuery) ?: return null
                DeepLinkTarget.Folder(folderId = id, path = path)
            }
            else -> null
        }
    }

    /** 将相对目录路径按 UTF-8 百分号编码（斜杠也编码为 %2F），与 Routes.folder 参数兼容。 */
    fun encodeFolderPath(path: String): String {
        val bytes = path.toByteArray(StandardCharsets.UTF_8)
        val builder = StringBuilder(bytes.size * 3)
        for (byte in bytes) {
            val value = byte.toInt() and 0xFF
            val char = value.toChar()
            if (char in 'A'..'Z' || char in 'a'..'z' || char in '0'..'9' ||
                char == '-' || char == '_' || char == '.' || char == '~'
            ) {
                builder.append(char)
            } else {
                builder.append('%')
                builder.append(HEX_DIGITS[value shr 4])
                builder.append(HEX_DIGITS[value and 0x0F])
            }
        }
        return builder.toString()
    }

    private fun parsePositiveId(rawPath: String?): Long? {
        if (rawPath.isNullOrEmpty() || !rawPath.startsWith('/')) return null
        val normalized = if (rawPath.length > 1 && rawPath.endsWith('/')) {
            rawPath.dropLast(1)
        } else {
            rawPath
        }
        val segment = normalized.substring(1)
        if (segment.isEmpty() || segment.contains('/')) return null
        if (!segment.all { it in '0'..'9' }) return null
        val id = segment.toLongOrNull() ?: return null
        return id.takeIf { it > 0L }
    }

    private fun parseFolderPath(rawQuery: String?): String? {
        if (rawQuery.isNullOrEmpty()) return ""
        for (part in rawQuery.split('&')) {
            if (part.isEmpty()) continue
            val key = part.substringBefore('=')
            if (key != PATH_PARAM) continue
            val rawValue = if (part.contains('=')) part.substringAfter('=') else ""
            val decoded = percentDecode(rawValue) ?: return null
            if (decoded.length > MAX_PATH_LENGTH) return null
            if (decoded.any { it.isISOControl() }) return null
            return decoded
        }
        return ""
    }

    private fun percentDecode(input: String): String? {
        val bytes = ByteArrayOutputStream(input.length)
        var index = 0
        while (index < input.length) {
            val char = input[index]
            if (char == '%') {
                if (index + 2 >= input.length) return null
                val high = hexValue(input[index + 1]) ?: return null
                val low = hexValue(input[index + 2]) ?: return null
                bytes.write((high shl 4) or low)
                index += 3
            } else {
                val codePoint = input.codePointAt(index)
                val charCount = Character.charCount(codePoint)
                bytes.write(input.substring(index, index + charCount).toByteArray(StandardCharsets.UTF_8))
                index += charCount
            }
        }
        return try {
            val decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes.toByteArray())).toString()
        } catch (_: CharacterCodingException) {
            null
        }
    }

    private fun hexValue(char: Char): Int? = when (char) {
        in '0'..'9' -> char - '0'
        in 'a'..'f' -> char - 'a' + 10
        in 'A'..'F' -> char - 'A' + 10
        else -> null
    }
}
