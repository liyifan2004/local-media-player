/*
[INPUT]: 依赖 java.io（File、IOException）、java.net（URI、URISyntaxException）、java.security.MessageDigest 与 Kotlin 标准库
[OUTPUT]: 导出 UpdateVerification（更新下载地址白名单 isAllowedDownloadUrl、SHA-256 十六进制摘要 sha256Hex、更新目录路径边界 isPathInsideUpdatesDir）
[POS]: update 包的安全校验纯函数集合。UpdateDownloader 校验下载重定向与 APK 签名摘要；UpdateManager 校验待安装 APK 路径位于 filesDir/updates 内。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import java.io.File
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException
import java.security.MessageDigest

object UpdateVerification {
    private const val GITHUB_HOST = "github.com"
    private const val GITHUB_CONTENT_SUFFIX = ".githubusercontent.com"
    private const val HEX_DIGITS = "0123456789abcdef"

    /** 仅允许 HTTPS 且主机为 github.com 或以 .githubusercontent.com 结尾。 */
    fun isAllowedDownloadUrl(url: String): Boolean {
        return try {
            val uri = URI(url)
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            val host = uri.host?.lowercase() ?: return false
            host == GITHUB_HOST || host.endsWith(GITHUB_CONTENT_SUFFIX)
        } catch (_: URISyntaxException) {
            false
        }
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val builder = StringBuilder(digest.size * 2)
        for (byte in digest) {
            val value = byte.toInt() and 0xFF
            builder.append(HEX_DIGITS[value ushr 4])
            builder.append(HEX_DIGITS[value and 0x0F])
        }
        return builder.toString()
    }

    /** 用 canonicalPath 判断 file 严格位于 updatesDir 目录树内。 */
    fun isPathInsideUpdatesDir(updatesDir: File, file: File): Boolean {
        return try {
            val directoryPath = updatesDir.canonicalPath.trimEnd(File.separatorChar)
            val filePath = file.canonicalPath
            filePath.startsWith(directoryPath + File.separator)
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
