/*
[INPUT]: 依赖 Kotlin 标准库与 java.nio.charset（ByteBuffer、Charset、CodingErrorAction）
[OUTPUT]: 导出 internal object ExternalSubtitleValidation（detectCharset、decodeSample、validate 与 MAX_SAMPLE_BYTES）
[POS]: ui/player 外挂字幕内容预检纯规则。PlayerExternalSubtitleController 在选择文件后读取前 64KB 样本交给本对象校验编码与格式特征，避免把图片、损坏文件或不支持格式误判为已添加；不依赖 Android，供纯 JVM 单测覆盖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

internal object ExternalSubtitleValidation {
    const val MAX_SAMPLE_BYTES: Int = 64 * 1024

    private val SRT_TIME_PATTERN = Regex("""\d{1,3}:\d{2}:\d{2}[,.]\d{1,3}\s*-->\s*\d{1,3}:\d{2}:\d{2}[,.]\d{1,3}""")
    private val VTT_TIME_PATTERN = Regex("""\d{2}:\d{2}(?:\.\d{3})?\s*-->\s*\d{2}:\d{2}(?:\.\d{3})?""")

    /** 按 BOM 优先识别编码；无 BOM 时先严格 UTF-8，非法字节回退 GB18030 兼容 GBK。 */
    fun decodeSample(bytes: ByteArray, size: Int = bytes.size): String? {
        val length = size.coerceIn(0, bytes.size)
        if (length == 0) return null
        val bom = when {
            length >= 3 &&
                bytes[0] == 0xEF.toByte() &&
                bytes[1] == 0xBB.toByte() &&
                bytes[2] == 0xBF.toByte() -> Triple(3, Charsets.UTF_8, true)

            length >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                Triple(2, Charsets.UTF_16LE, true)

            length >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                Triple(2, Charsets.UTF_16BE, true)

            else -> Triple(0, Charsets.UTF_8, false)
        }
        val (offset, charset, hasBom) = bom
        if (hasBom) {
            return decodeStrict(bytes, length, charset, offset = offset, allowTrailingIncomplete = true)
                ?.takeUnless { it.indexOf('\u0000') >= 0 }
        }
        val utf8 = decodeStrict(bytes, length, Charsets.UTF_8, allowTrailingIncomplete = true)
        if (utf8 != null && utf8.indexOf('\u0000') < 0) return utf8
        val gb18030 = runCatching { Charset.forName("GB18030") }.getOrDefault(Charsets.UTF_8)
        return decodeStrict(bytes, length, gb18030, allowTrailingIncomplete = true)
            ?.takeUnless { it.indexOf('\u0000') >= 0 }
    }

    /** 校验样本是否符合字幕格式特征；编码无法解码或缺少时间轴/脚本标记即判定无效。 */
    fun validate(sampleBytes: ByteArray, mimeType: String, size: Int = sampleBytes.size): Boolean {
        val text = decodeSample(sampleBytes, size) ?: return false
        val trimmed = text.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        if (trimmed.isEmpty()) return false
        return when (mimeType) {
            "application/x-subrip" -> SRT_TIME_PATTERN.containsMatchIn(trimmed)
            "text/vtt" -> trimmed.startsWith("WEBVTT") && VTT_TIME_PATTERN.containsMatchIn(trimmed)
            "text/x-ssa" -> {
                val lower = trimmed.lowercase()
                (lower.contains("[script info]") || lower.contains("[events]")) &&
                    (lower.contains("dialogue:") || lower.contains("format:"))
            }

            "application/ttml+xml" -> {
                val lower = trimmed.lowercase()
                lower.contains("<tt") ||
                    (lower.contains("<body") && (lower.contains("<p") || lower.contains("<div")))
            }

            else -> false
        }
    }

    private fun decodeStrict(
        bytes: ByteArray,
        length: Int,
        charset: Charset,
        offset: Int = 0,
        allowTrailingIncomplete: Boolean = false,
    ): String? {
        if (length <= offset) return ""
        if (allowTrailingIncomplete) {
            return decodeAllowingTrailingIncomplete(bytes, length, charset, offset)
        }
        val decoder = charset.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return runCatching {
            decoder.decode(ByteBuffer.wrap(bytes, offset, length - offset)).toString()
        }.getOrNull()
    }

    private fun decodeAllowingTrailingIncomplete(
        bytes: ByteArray,
        length: Int,
        charset: Charset,
        offset: Int,
    ): String? {
        var effectiveLength = length
        while (effectiveLength > offset) {
            val decoder = charset.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            val result = runCatching {
                decoder.decode(ByteBuffer.wrap(bytes, offset, effectiveLength - offset)).toString()
            }.getOrNull()
            if (result != null) return result
            // 最多回退 3 个字节处理 UTF-8/UTF-16 截断尾字节；回退过多说明中间存在非法字节。
            if (length - effectiveLength >= 3) return null
            effectiveLength--
        }
        return if (effectiveLength <= offset) "" else null
    }
}
