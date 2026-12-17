/*
[INPUT]: 依赖 JUnit 4 与主源码同包 ExternalSubtitleValidation
[OUTPUT]: 导出 ExternalSubtitleValidationTest（SRT/VTT/ASS/TTML 有效样本、GB18030 回退、UTF-16 BOM、二进制拒绝与截断尾字节容错）
[POS]: ui/player 外挂字幕内容预检纯规则单元测试。锁定编码探测与各字幕格式特征校验，避免图片或损坏文件被误判为可附加字幕。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import java.nio.charset.Charset
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalSubtitleValidationTest {

    @Test
    fun acceptsValidUtf8Srt() {
        val sample = "1\n00:00:01,000 --> 00:00:03,000\n你好，世界\n".toByteArray(Charsets.UTF_8)
        assertTrue(ExternalSubtitleValidation.validate(sample, "application/x-subrip"))
    }

    @Test
    fun acceptsGb18030SrtWithCommaOrDotTimestamps() {
        val text = "1\r\n00:00:01.500 --> 00:00:04.000\r\n中文 GBK 字幕\r\n"
        val sample = text.toByteArray(Charset.forName("GB18030"))
        assertTrue(ExternalSubtitleValidation.validate(sample, "application/x-subrip"))
    }

    @Test
    fun acceptsUtf16BomSrt() {
        val text = "1\n00:00:02,000 --> 00:00:05,000\nCaption\n"
        val bom = byteArrayOf(0xFF.toByte(), 0xFE.toByte())
        val sample = bom + text.toByteArray(Charsets.UTF_16LE)
        assertTrue(ExternalSubtitleValidation.validate(sample, "application/x-subrip"))
    }

    @Test
    fun acceptsWebVttWithHeaderAndCue() {
        val sample = "WEBVTT\n\n00:01.000 --> 00:02.000\nHello\n".toByteArray(Charsets.UTF_8)
        assertTrue(ExternalSubtitleValidation.validate(sample, "text/vtt"))
    }

    @Test
    fun rejectsWebVttWithoutHeader() {
        val sample = "00:01.000 --> 00:02.000\nHello\n".toByteArray(Charsets.UTF_8)
        assertFalse(ExternalSubtitleValidation.validate(sample, "text/vtt"))
    }

    @Test
    fun acceptsAssScript() {
        val sample = """
            [Script Info]
            ScriptType: v4.00+

            [Events]
            Format: Layer, Start, End, Style, Text
            Dialogue: 0,0:00:01.00,0:00:03.00,Default,Hello
        """.trimIndent().toByteArray(Charsets.UTF_8)
        assertTrue(ExternalSubtitleValidation.validate(sample, "text/x-ssa"))
    }

    @Test
    fun acceptsTtmlDocument() {
        val sample = "<?xml version=\"1.0\"?><tt xmlns=\"http://www.w3.org/ns/ttml\"><body><p>Hi</p></body></tt>"
            .toByteArray(Charsets.UTF_8)
        assertTrue(ExternalSubtitleValidation.validate(sample, "application/ttml+xml"))
    }

    @Test
    fun rejectsBinaryImageAndEmptySamples() {
        val pngHeader = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0,
        )
        assertFalse(ExternalSubtitleValidation.validate(pngHeader, "application/x-subrip"))
        assertFalse(ExternalSubtitleValidation.validate(ByteArray(0), "application/x-subrip"))
        assertFalse(ExternalSubtitleValidation.validate("not a subtitle".toByteArray(), "application/x-subrip"))
    }

    @Test
    fun acceptsSampleTruncatedInsideTrailingMultibyteCharacter() {
        val full = "1\n00:00:01,000 --> 00:00:02,000\n字幕".toByteArray(Charsets.UTF_8)
        val truncated = full.copyOfRange(0, full.size - 1)
        assertTrue(ExternalSubtitleValidation.validate(truncated, "application/x-subrip"))
    }
}
