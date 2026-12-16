/*
[INPUT]: 依赖 JUnit 4 与主源码 domain.SubtitleFilePolicy
[OUTPUT]: 导出 SubtitleFilePolicyTest（MIME 推断、语言标签推断、显示标签、关联键与关联编解码测试）
[POS]: domain 层外挂字幕文件规则的单元测试。锁定扩展名到 MIME 映射、语言代码规范化、质量标签跳过、未知文件名回退、标签拼接以及外挂字幕关联的单行转义编解码与非法条目过滤。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubtitleFilePolicyTest {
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
}
