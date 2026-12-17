/*
[INPUT]: 依赖 JUnit 4、domain.TrackDescriptor 与主源码同包 TrackFingerprint、TrackSelectionPreference、TrackSelectionPreferenceCodec、resolveAgainst
[OUTPUT]: 导出 PlayerTrackPreferencesTest（指纹匹配、编解码往返与转义、存在校验、字幕关闭互斥）
[POS]: ui/player 单媒体手动轨道选择纯规则单元测试，锁定轨道持久化与失效回退语义。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.TrackDescriptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerTrackPreferencesTest {
    private val audio = TrackDescriptor(
        groupIndex = 1,
        trackIndex = 0,
        language = "zh-Hans",
        displayName = "中文 | 导演评论",
        channelCount = 2,
        isSelected = false,
    )
    private val subtitle = TrackDescriptor(
        groupIndex = 2,
        trackIndex = 1,
        language = "eng",
        displayName = "English",
        isSelected = false,
    )

    @Test
    fun fingerprintMatchesEquivalentDescriptorOnly() {
        val fingerprint = TrackFingerprint.from(audio)
        assertTrue(fingerprint.matches(audio.copy(language = "zh-hans", isSelected = true)))
        assertFalse(fingerprint.matches(audio.copy(trackIndex = 1)))
        assertFalse(fingerprint.matches(audio.copy(displayName = "其他")))
    }

    @Test
    fun codecRoundTripsFingerprintsWithSpecialCharacters() {
        val preference = TrackSelectionPreference(
            audio = TrackFingerprint.from(audio),
            subtitle = TrackFingerprint.from(subtitle),
            subtitlesOff = false,
        )
        val decoded = TrackSelectionPreferenceCodec.decode(
            TrackSelectionPreferenceCodec.encode(preference),
        )
        assertEquals(preference, decoded)
        val off = TrackSelectionPreference(subtitlesOff = true)
        assertEquals(off, TrackSelectionPreferenceCodec.decode(TrackSelectionPreferenceCodec.encode(off)))
        assertNull(TrackSelectionPreferenceCodec.decode("v1|broken"))
        assertNull(TrackSelectionPreferenceCodec.decode(""))
    }

    @Test
    fun resolveAgainstAppliesOnlyExistingTracks() {
        val preference = TrackSelectionPreference(
            audio = TrackFingerprint.from(audio),
            subtitle = TrackFingerprint.from(subtitle),
        )
        val resolved = preference.resolveAgainst(
            audioDescriptors = listOf(audio),
            subtitleDescriptors = listOf(subtitle),
        )
        assertTrue(resolved.applied)
        assertEquals(audio.id, resolved.audioTrackId)
        assertEquals(subtitle.id, resolved.subtitleTrackId)
        assertFalse(resolved.subtitlesOff)

        val missing = preference.resolveAgainst(
            audioDescriptors = emptyList(),
            subtitleDescriptors = emptyList(),
        )
        assertFalse(missing.applied)
        assertNull(missing.audioTrackId)
        assertNull(missing.subtitleTrackId)
    }

    @Test
    fun subtitlesOffWinsOverStoredSubtitleFingerprint() {
        val preference = TrackSelectionPreference(
            subtitle = TrackFingerprint.from(subtitle),
            subtitlesOff = true,
        )
        val resolved = preference.resolveAgainst(
            audioDescriptors = listOf(audio),
            subtitleDescriptors = listOf(subtitle),
        )
        assertTrue(resolved.applied)
        assertTrue(resolved.subtitlesOff)
        assertNotNull(resolved.subtitleTrackId)
    }
}
