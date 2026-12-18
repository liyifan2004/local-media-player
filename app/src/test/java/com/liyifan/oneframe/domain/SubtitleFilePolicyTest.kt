/*
[INPUT]: 依赖 JUnit 4、java.nio.charset.Charset 与主源码 domain.SubtitleFilePolicy、domain.SubtitleTextEncoding
[OUTPUT]: 导出 SubtitleFilePolicyTest（MIME 推断、语言标签推断、显示标签、关联键与关联编解码测试、字幕字节编码识别与结构校验测试）
[POS]: domain 层外挂字幕文件规则的单元测试。锁定扩展名到 MIME 映射、语言代码规范化、质量标签跳过、未知文件名回退、标签拼接、外挂字幕关联的单行转义编解码与非法条目过滤，以及 BOM/UTF-8/UTF-16/GB18030 编码识别与 SRT/VTT/SSA/TTML 内容结构校验。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Rule
import com.liyifan.oneframe.testing.DomainStringsTestRule
import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleFilePolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun infer_mime_type_maps_supported_extensions_case_insensitively() {
        assertEquals("application/x-subrip", SubtitleFilePolicy.inferMimeType("movie.srt"))
        assertEquals("application/x-subrip", SubtitleFilePolicy.inferMimeType("MOVIE.SRT"))
        assertEquals("text/vtt", SubtitleFilePolicy.inferMimeType("movie.vtt"))
        assertEquals("text/vtt", SubtitleFilePolicy.inferMimeType("movie.webvtt"))
        assertEquals("text/x-ssa", SubtitleFilePolicy.inferMimeType("movie.ssa"))
        assertEquals("text/x-ssa", SubtitleFilePolicy.inferMimeType("movie.ass"))
        assertEquals("application/ttml+xml", SubtitleFilePolicy.inferMimeType("movie.ttml"))
        assertEquals("application/ttml+xml", SubtitleFilePolicy.inferMimeType("movie.xml"))
    }

    @Test
    fun infer_mime_type_rejects_unknown_extension_and_missing_extension() {
        assertNull(SubtitleFilePolicy.inferMimeType("movie.txt"))
        assertNull(SubtitleFilePolicy.inferMimeType("movie"))
        assertNull(SubtitleFilePolicy.inferMimeType(".srt"))
        assertNull(SubtitleFilePolicy.inferMimeType("movie."))
        assertNull(SubtitleFilePolicy.inferMimeType(""))
    }

    @Test
    fun infer_language_extracts_two_letter_codes() {
        assertEquals("zh", SubtitleFilePolicy.inferLanguage("movie.zh.srt"))
        assertEquals("en", SubtitleFilePolicy.inferLanguage("movie.en.vtt"))
        assertEquals("ja", SubtitleFilePolicy.inferLanguage("movie.ja.ass"))
        assertEquals("ko", SubtitleFilePolicy.inferLanguage("movie.ko.ssa"))
    }

    @Test
    fun infer_language_normalizes_chinese_variants() {
        assertEquals("zh-Hans", SubtitleFilePolicy.inferLanguage("movie.chs.srt"))
        assertEquals("zh-Hant", SubtitleFilePolicy.inferLanguage("movie.cht.srt"))
        assertEquals("zh-Hans", SubtitleFilePolicy.inferLanguage("movie.zh-Hans.srt"))
        assertEquals("zh-Hant", SubtitleFilePolicy.inferLanguage("movie.zh-Hant.srt"))
        assertEquals("zh-Hans", SubtitleFilePolicy.inferLanguage("movie.zh-CN.srt"))
        assertEquals("zh-Hant", SubtitleFilePolicy.inferLanguage("movie.zh-TW.srt"))
    }

    @Test
    fun infer_language_maps_iso_639_two_and_three_letter_aliases() {
        assertEquals("zh", SubtitleFilePolicy.inferLanguage("movie.chi.srt"))
        assertEquals("zh", SubtitleFilePolicy.inferLanguage("movie.zho.srt"))
        assertEquals("en", SubtitleFilePolicy.inferLanguage("movie.eng.srt"))
        assertEquals("ja", SubtitleFilePolicy.inferLanguage("movie.jpn.srt"))
        assertEquals("ko", SubtitleFilePolicy.inferLanguage("movie.kor.srt"))
        assertEquals("en", SubtitleFilePolicy.inferLanguage("Movie.EN.SRT"))
    }

    @Test
    fun infer_language_skips_quality_and_suffix_tokens() {
        assertEquals("en", SubtitleFilePolicy.inferLanguage("Movie.2020.1080p.en.srt"))
        assertEquals("zh-Hans", SubtitleFilePolicy.inferLanguage("movie.chs.forced.srt"))
        assertEquals("en", SubtitleFilePolicy.inferLanguage("movie.en.sdh.vtt"))
        assertEquals("ja", SubtitleFilePolicy.inferLanguage("movie.jpn.default.ass"))
    }

    @Test
    fun infer_language_handles_hyphenated_tokens() {
        assertEquals("zh", SubtitleFilePolicy.inferLanguage("movie-zh.srt"))
        assertEquals("en", SubtitleFilePolicy.inferLanguage("movie-en-US.srt"))
        assertEquals("ja", SubtitleFilePolicy.inferLanguage("movie.ja-JP.ass"))
    }

    @Test
    fun infer_language_accepts_unknown_generic_two_or_three_letter_code() {
        assertEquals("xx", SubtitleFilePolicy.inferLanguage("movie.xx.srt"))
        assertEquals("fil", SubtitleFilePolicy.inferLanguage("movie.fil.vtt"))
    }

    @Test
    fun infer_language_returns_null_without_language_token() {
        assertNull(SubtitleFilePolicy.inferLanguage("movie.srt"))
        assertNull(SubtitleFilePolicy.inferLanguage("the.movie.srt"))
        assertNull(SubtitleFilePolicy.inferLanguage("episode.01.srt"))
        assertNull(SubtitleFilePolicy.inferLanguage(""))
        assertNull(SubtitleFilePolicy.inferLanguage("   "))
    }

    @Test
    fun infer_language_ignores_blocklisted_short_codes() {
        assertNull(SubtitleFilePolicy.inferLanguage("movie.hd.srt"))
        assertNull(SubtitleFilePolicy.inferLanguage("movie.sd.srt"))
        assertNull(SubtitleFilePolicy.inferLanguage("movie.the.srt"))
    }

    @Test
    fun display_label_prefixes_known_language_name() {
        assertEquals("中文 · movie.srt", SubtitleFilePolicy.displayLabel("movie.srt", "zh"))
        assertEquals("中文 · movie.chs.srt", SubtitleFilePolicy.displayLabel("movie.chs.srt", "zh-Hans"))
        assertEquals("英语 · movie.en.vtt", SubtitleFilePolicy.displayLabel("movie.en.vtt", "en"))
        assertEquals("日语 · movie.jpn.ass", SubtitleFilePolicy.displayLabel("movie.jpn.ass", "ja"))
    }

    @Test
    fun display_label_falls_back_to_file_name_without_language() {
        assertEquals("movie.srt", SubtitleFilePolicy.displayLabel("movie.srt", null))
        assertEquals("movie.srt", SubtitleFilePolicy.displayLabel("movie.srt", "und"))
        assertEquals("movie.srt", SubtitleFilePolicy.displayLabel("/storage/emulated/0/movie.srt", null))
        assertEquals("外挂字幕", SubtitleFilePolicy.displayLabel("   ", null))
    }

    @Test
    fun association_round_trips_with_language() {
        val encoded = SubtitleFilePolicy.encodeAssociation(
            uri = "content://com.android.externalstorage.documents/document/primary%3AMovies%2Fa.mkv",
            mimeType = "application/x-subrip",
            language = "zh-Hans",
            label = "中文 · a.chs.srt",
        )
        assertNotEquals(null, encoded)
        val decoded = SubtitleFilePolicy.decodeAssociation(encoded!!)
        assertEquals(
            SubtitleAssociation(
                uri = "content://com.android.externalstorage.documents/document/primary%3AMovies%2Fa.mkv",
                mimeType = "application/x-subrip",
                language = "zh-Hans",
                label = "中文 · a.chs.srt",
            ),
            decoded,
        )
    }

    @Test
    fun association_round_trips_without_language() {
        val encoded = SubtitleFilePolicy.encodeAssociation(
            uri = "content://docs/sub.srt",
            mimeType = "text/vtt",
            language = null,
            label = "sub.srt",
        )!!
        val decoded = SubtitleFilePolicy.decodeAssociation(encoded)
        assertEquals("content://docs/sub.srt", decoded?.uri)
        assertEquals("text/vtt", decoded?.mimeType)
        assertNull(decoded?.language)
        assertEquals("sub.srt", decoded?.label)
    }

    @Test
    fun association_escapes_separators_backslashes_and_newlines() {
        val label = "中文 | 字幕\\new\nline\r tail"
        val uri = "content://docs/a|b\\c.srt"
        val encoded = SubtitleFilePolicy.encodeAssociation(
            uri = uri,
            mimeType = "text/x-ssa",
            language = "en",
            label = label,
        )!!
        val decoded = SubtitleFilePolicy.decodeAssociation(encoded)
        assertEquals(uri, decoded?.uri)
        assertEquals(label, decoded?.label)
        assertEquals("en", decoded?.language)
        assertEquals("text/x-ssa", decoded?.mimeType)
    }

    @Test
    fun association_key_escapes_uri_and_keeps_multiple_media_distinct() {
        val keyA = SubtitleFilePolicy.associationKey("content://media/a|b\\c")
        val keyB = SubtitleFilePolicy.associationKey("content://media/a|b")
        assertNotEquals(null, keyA)
        assertNotEquals(keyA, keyB)
        assertNull(SubtitleFilePolicy.associationKey(""))
        assertNull(SubtitleFilePolicy.associationKey("   "))
    }

    @Test
    fun decode_association_rejects_malformed_or_illegal_entries() {
        assertNull(SubtitleFilePolicy.decodeAssociation(""))
        assertNull(SubtitleFilePolicy.decodeAssociation("v2|content://a|text/vtt||a.srt"))
        assertNull(SubtitleFilePolicy.decodeAssociation("v1|content://a|text/vtt|a.srt"))
        assertNull(SubtitleFilePolicy.decodeAssociation("v1||text/vtt||a.srt"))
        assertNull(SubtitleFilePolicy.decodeAssociation("v1|content://a|text/vtt||   "))
        assertNull(SubtitleFilePolicy.decodeAssociation("v1|content://a|application/pdf||a.srt"))
        assertNull(SubtitleFilePolicy.decodeAssociation("v1|content://a|text/vtt||a\\"))
        assertNull(SubtitleFilePolicy.decodeAssociation("v1|content://a|text/vtt||a\\x.srt"))
    }

    @Test
    fun encode_association_rejects_illegal_inputs() {
        assertNull(SubtitleFilePolicy.encodeAssociation("", "text/vtt", "en", "a.vtt"))
        assertNull(SubtitleFilePolicy.encodeAssociation("content://a", "application/pdf", "en", "a.pdf"))
        assertNull(SubtitleFilePolicy.encodeAssociation("content://a", "text/vtt", "en", "   "))
    }

    @Test
    fun decode_content_recognizes_utf8_and_strips_bom() {
        val plain = SubtitleFilePolicy.decodeContent("1\n00:00:01,000 --> 00:00:02,000\n你好\n".toByteArray(Charsets.UTF_8))
        assertEquals(SubtitleTextEncoding.UTF_8, plain?.encoding)
        assertFalse(plain?.requiresUtf8Rewrite ?: true)
        assertTrue(plain?.text?.contains("你好") == true)

        val withBom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            "WEBVTT\n".toByteArray(Charsets.UTF_8)
        val decodedBom = SubtitleFilePolicy.decodeContent(withBom)
        assertEquals(SubtitleTextEncoding.UTF_8, decodedBom?.encoding)
        assertEquals("WEBVTT\n", decodedBom?.text)
        assertFalse(decodedBom?.text?.startsWith("\uFEFF") ?: true)
    }

    @Test
    fun decode_content_falls_back_to_gb18030_for_gbk_subtitles() {
        val gbkText = "1\n00:00:01,000 --> 00:00:02,000\n中文字幕\n"
        val bytes = gbkText.toByteArray(Charset.forName("GBK"))
        val decoded = SubtitleFilePolicy.decodeContent(bytes)
        assertEquals(SubtitleTextEncoding.GB18030, decoded?.encoding)
        assertTrue(decoded?.requiresUtf8Rewrite == true)
        assertEquals(gbkText, decoded?.text)
        assertTrue(SubtitleFilePolicy.isValidContent("application/x-subrip", decoded!!.text))
    }

    @Test
    fun decode_content_recognizes_utf16_bom_variants() {
        val text = "1\n00:00:01,000 --> 00:00:02,000\nHello\n"
        val le = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) +
            text.toByteArray(Charset.forName("UTF-16LE"))
        val be = byteArrayOf(0xFE.toByte(), 0xFF.toByte()) +
            text.toByteArray(Charset.forName("UTF-16BE"))
        val decodedLe = SubtitleFilePolicy.decodeContent(le)
        val decodedBe = SubtitleFilePolicy.decodeContent(be)
        assertEquals(SubtitleTextEncoding.UTF_16_LE, decodedLe?.encoding)
        assertEquals(SubtitleTextEncoding.UTF_16_BE, decodedBe?.encoding)
        assertEquals(text, decodedLe?.text)
        assertEquals(text, decodedBe?.text)
        assertTrue(decodedLe?.requiresUtf8Rewrite == true)
        assertTrue(decodedBe?.requiresUtf8Rewrite == true)
    }

    @Test
    fun decode_content_returns_null_for_empty_or_binary_garbage() {
        assertNull(SubtitleFilePolicy.decodeContent(ByteArray(0)))
        assertNull(SubtitleFilePolicy.decodeContent(byteArrayOf(0x80.toByte(), 0xFF.toByte(), 0xFE.toByte())))
    }

    @Test
    fun validate_content_accepts_supported_formats_and_rejects_invalid_structures() {
        val srt = "1\n00:00:01,000 --> 00:00:02,500\n字幕\n"
        val vtt = "WEBVTT\n\n00:01.000 --> 00:02.000\nHello\n"
        val ssa = "[Script Info]\nTitle: T\n\n[Events]\nDialogue: 0,0:00:01.00,0:00:02.00,Default,,0,0,0,,Hi\n"
        val ttml = "<?xml version=\"1.0\"?><tt xmlns=\"http://www.w3.org/ns/ttml\"><body><p begin=\"1s\" end=\"2s\">Hi</p></body></tt>"
        assertTrue(SubtitleFilePolicy.isValidContent("application/x-subrip", srt))
        assertTrue(SubtitleFilePolicy.isValidContent("text/vtt", vtt))
        assertTrue(SubtitleFilePolicy.isValidContent("text/x-ssa", ssa))
        assertTrue(SubtitleFilePolicy.isValidContent("application/ttml+xml", ttml))

        assertFalse(SubtitleFilePolicy.isValidContent("application/x-subrip", "just a text file"))
        assertFalse(SubtitleFilePolicy.isValidContent("text/vtt", srt))
        assertFalse(SubtitleFilePolicy.isValidContent("text/x-ssa", "[Script Info]\nTitle: T"))
        assertFalse(SubtitleFilePolicy.isValidContent("application/ttml+xml", "<html><body>x</body></html>"))
        assertFalse(SubtitleFilePolicy.isValidContent("application/x-subrip", "   "))
        assertFalse(SubtitleFilePolicy.isValidContent("application/octet-stream", srt))
    }
}
