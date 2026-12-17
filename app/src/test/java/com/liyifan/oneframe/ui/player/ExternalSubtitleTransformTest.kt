/*
[INPUT]: 依赖 JUnit 4、java.nio.charset.Charset 与主源码同包 ExternalSubtitleTransform、SubtitleEncodingOption、SubtitleTransformPreference、SubtitleTransformCodec、resolveSubtitleTransformForPick
[OUTPUT]: 导出 ExternalSubtitleTransformTest（GBK/Big5/UTF-8 解码与 BOM、SRT/VTT/ASS/TTML 时间偏移、负偏移夹取、偏好编解码与偏移标签、换新字幕重置编码偏移偏好与同字幕沿用）
[POS]: ui/player 外挂字幕编码与时间轴偏移纯规则单元测试，锁定常见字幕格式变换、编码回退与换字幕偏好重置。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalSubtitleTransformTest {
    @Test
    fun decodesGbkBig5AndUtf8Bom() {
        val gbkText = "1\n00:00:01,000 --> 00:00:02,000\n中文字幕\n"
        val gbkBytes = gbkText.toByteArray(Charset.forName("GBK"))
        assertEquals(gbkText, ExternalSubtitleTransform.decode(gbkBytes, SubtitleEncodingOption.GBK))

        val big5Text = "1\n00:00:01,000 --> 00:00:02,000\n中文字幕\n"
        val big5Bytes = big5Text.toByteArray(Charset.forName("Big5"))
        assertEquals(big5Text, ExternalSubtitleTransform.decode(big5Bytes, SubtitleEncodingOption.BIG5))

        val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            "Hello".toByteArray(Charsets.UTF_8)
        assertEquals("Hello", ExternalSubtitleTransform.decode(utf8Bom, SubtitleEncodingOption.UTF_8))
    }

    @Test
    fun shiftsSrtAndClampsAtZero() {
        val srt = "1\n00:00:01,000 --> 00:00:03,000\nHello\n"
        val delayed = ExternalSubtitleTransform.applyTimeOffset(srt, "application/x-subrip", 1_500L)
        assertTrue(delayed.contains("00:00:02,500 --> 00:00:04,500"))
        val earlier = ExternalSubtitleTransform.applyTimeOffset(srt, "application/x-subrip", -2_000L)
        assertTrue(earlier.contains("00:00:00,000 --> 00:00:01,000"))
    }

    @Test
    fun shiftsVttAndAssDialogueLines() {
        val vtt = "WEBVTT\n\n00:01.000 --> 00:02.000\nHi\n"
        val shiftedVtt = ExternalSubtitleTransform.applyTimeOffset(vtt, "text/vtt", 500L)
        assertTrue(shiftedVtt.contains("00:01.500 --> 00:02.500"))

        val ass = "[Events]\nFormat: Layer, Start, End, Style, Text\n" +
            "Dialogue: 0,0:00:01.00,0:00:03.50,Default,Hello\n"
        val shiftedAss = ExternalSubtitleTransform.applyTimeOffset(ass, "text/x-ssa", 1_000L)
        assertTrue(shiftedAss.contains("Dialogue: 0,0:00:02.00,0:00:04.50,Default,Hello"))
    }

    @Test
    fun shiftsTtmlClockAttributes() {
        val ttml = "<tt><body><p begin=\"00:00:01.000\" end=\"00:00:02.500\">Hi</p></body></tt>"
        val shifted = ExternalSubtitleTransform.applyTimeOffset(ttml, "application/ttml+xml", 500L)
        assertTrue(shifted.contains("begin=\"00:00:01.500\""))
        assertTrue(shifted.contains("end=\"00:00:03.000\""))
    }

    @Test
    fun codecClampsOffsetAndRoundTrips() {
        val preference = SubtitleTransformPreference(
            encoding = SubtitleEncodingOption.GBK,
            offsetMs = 600_000L,
        )
        val encoded = SubtitleTransformCodec.encode(preference)
        val decoded = SubtitleTransformCodec.decode(encoded)
        assertEquals(SubtitleEncodingOption.GBK, decoded?.encoding)
        assertEquals(ExternalSubtitleTransform.MAX_OFFSET_MS, decoded?.offsetMs)
        assertNull(SubtitleTransformCodec.decode("v1|unknown|0"))
        assertNull(SubtitleTransformCodec.decode("bad"))
    }

    @Test
    fun formatOffsetLabelUsesSignedSeconds() {
        assertEquals("0s", ExternalSubtitleTransform.formatOffsetLabel(0L))
        assertEquals("+0.5s", ExternalSubtitleTransform.formatOffsetLabel(500L))
        assertEquals("-1s", ExternalSubtitleTransform.formatOffsetLabel(-1_000L))
        assertEquals("+1.5s", ExternalSubtitleTransform.formatOffsetLabel(1_500L))
    }

    @Test
    fun newSubtitlePickResetsTransformWhileSameSubtitleKeepsStoredPreference() {
        val stored = SubtitleTransformPreference(
            encoding = SubtitleEncodingOption.GBK,
            offsetMs = 1_500L,
        )
        val switched = resolveSubtitleTransformForPick(
            pickedUri = "content://docs/new.srt",
            existingAssociationUri = "content://docs/old.srt",
            storedPreference = stored,
        )
        assertEquals(SubtitleTransformPreference(), switched.preference)
        assertTrue(switched.clearStoredPreference)

        val same = resolveSubtitleTransformForPick(
            pickedUri = "content://docs/old.srt",
            existingAssociationUri = "content://docs/old.srt",
            storedPreference = stored,
        )
        assertEquals(stored, same.preference)
        assertFalse(same.clearStoredPreference)

        val sameWithoutStored = resolveSubtitleTransformForPick(
            pickedUri = "content://docs/old.srt",
            existingAssociationUri = "content://docs/old.srt",
            storedPreference = null,
        )
        assertEquals(SubtitleTransformPreference(), sameWithoutStored.preference)
        assertFalse(sameWithoutStored.clearStoredPreference)

        val staleStored = resolveSubtitleTransformForPick(
            pickedUri = "content://docs/new.srt",
            existingAssociationUri = null,
            storedPreference = stored,
        )
        assertEquals(SubtitleTransformPreference(), staleStored.preference)
        assertTrue(staleStored.clearStoredPreference)
    }
}
