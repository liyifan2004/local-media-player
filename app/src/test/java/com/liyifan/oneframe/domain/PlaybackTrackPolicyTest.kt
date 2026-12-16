/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.PlaybackTrackPolicy 与同文件 domain.TrackDescriptor/TrackChoice/TrackIndex
[OUTPUT]: 导出 PlaybackTrackPolicyTest（语言映射、声道标签、音轨/字幕标签、排序去重、字幕关闭选项与 id 解析测试）
[POS]: domain 层播放轨道规则的单元测试。锁定中文语言映射、未知语言回退、标签组合、重复标签后缀与关闭字幕选项语义。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackTrackPolicyTest {
    @Test
    fun language_codes_map_to_chinese_names_and_fall_back_to_original_code() {
        assertEquals("中文", PlaybackTrackPolicy.languageDisplayName("zh"))
        assertEquals("中文", PlaybackTrackPolicy.languageDisplayName("chi"))
        assertEquals("中文", PlaybackTrackPolicy.languageDisplayName("zho"))
        assertEquals("中文", PlaybackTrackPolicy.languageDisplayName("zh-Hans"))
        assertEquals("英语", PlaybackTrackPolicy.languageDisplayName("EN"))
        assertEquals("英语", PlaybackTrackPolicy.languageDisplayName("eng"))
        assertEquals("英语", PlaybackTrackPolicy.languageDisplayName("en-US"))
        assertEquals("日语", PlaybackTrackPolicy.languageDisplayName("ja"))
        assertEquals("日语", PlaybackTrackPolicy.languageDisplayName("jpn"))
        assertEquals("xx", PlaybackTrackPolicy.languageDisplayName("XX"))
        assertNull(PlaybackTrackPolicy.languageDisplayName(null))
        assertNull(PlaybackTrackPolicy.languageDisplayName("   "))
        assertNull(PlaybackTrackPolicy.languageDisplayName("und"))
        assertNull(PlaybackTrackPolicy.languageDisplayName("unknown"))
    }

    @Test
    fun channel_count_maps_to_readable_labels() {
        assertEquals("单声道", PlaybackTrackPolicy.channelLabel(1))
        assertEquals("立体声", PlaybackTrackPolicy.channelLabel(2))
        assertEquals("5.1 环绕", PlaybackTrackPolicy.channelLabel(6))
        assertEquals("7.1 环绕", PlaybackTrackPolicy.channelLabel(8))
        assertEquals("4 声道", PlaybackTrackPolicy.channelLabel(4))
        assertNull(PlaybackTrackPolicy.channelLabel(0))
        assertNull(PlaybackTrackPolicy.channelLabel(TrackDescriptor.UNKNOWN_CHANNEL_COUNT))
    }

    @Test
    fun audio_label_combines_name_language_channels_and_flags() {
        val commentary = TrackDescriptor(
            groupIndex = 0,
            trackIndex = 0,
            language = "en",
            displayName = "导演评论",
            channelCount = 6,
            isDefault = true,
        )
        assertEquals("导演评论 · 英语 · 5.1 环绕 · 默认", PlaybackTrackPolicy.audioLabel(commentary))

        val languageOnly = TrackDescriptor(groupIndex = 0, trackIndex = 1, language = "zh")
        assertEquals("中文", PlaybackTrackPolicy.audioLabel(languageOnly))

        val duplicateName = TrackDescriptor(
            groupIndex = 0,
            trackIndex = 2,
            language = "chi",
            displayName = "中文",
        )
        assertEquals("中文", PlaybackTrackPolicy.audioLabel(duplicateName))

        val unknown = TrackDescriptor(groupIndex = 0, trackIndex = 1, language = "xx")
        assertEquals("xx", PlaybackTrackPolicy.audioLabel(unknown))

        val noMetadata = TrackDescriptor(groupIndex = 0, trackIndex = 1)
        assertEquals("音轨 2", PlaybackTrackPolicy.audioLabel(noMetadata))
    }

    @Test
    fun subtitle_label_marks_forced_and_uses_subtitle_fallback() {
        val forced = TrackDescriptor(
            groupIndex = 1,
            trackIndex = 0,
            language = "en",
            isForced = true,
        )
        assertEquals("英语 · 强制", PlaybackTrackPolicy.subtitleLabel(forced))

        val fallback = TrackDescriptor(groupIndex = 1, trackIndex = 2)
        assertEquals("字幕 3", PlaybackTrackPolicy.subtitleLabel(fallback))
    }

    @Test
    fun choices_are_sorted_by_group_and_track_and_duplicate_ids_are_dropped() {
        val choices = PlaybackTrackPolicy.buildAudioChoices(
            listOf(
                TrackDescriptor(groupIndex = 1, trackIndex = 1, language = "ja", isSelected = true),
                TrackDescriptor(groupIndex = 0, trackIndex = 1, language = "en"),
                TrackDescriptor(groupIndex = 0, trackIndex = 0, language = "zh"),
                TrackDescriptor(groupIndex = 0, trackIndex = 0, language = "fr"),
            ),
        )
        assertEquals(listOf("0:0", "0:1", "1:1"), choices.map { it.id })
        assertEquals(listOf("中文", "英语", "日语"), choices.map { it.label })
        assertTrue(choices.last().isSelected)
        assertFalse(choices.first().isSelected)
    }

    @Test
    fun duplicate_labels_receive_stable_numeric_suffixes() {
        val choices = PlaybackTrackPolicy.buildAudioChoices(
            listOf(
                TrackDescriptor(groupIndex = 0, trackIndex = 0, language = "zh"),
                TrackDescriptor(groupIndex = 0, trackIndex = 1, language = "zh"),
                TrackDescriptor(groupIndex = 0, trackIndex = 2, displayName = "中文（2）"),
                TrackDescriptor(groupIndex = 0, trackIndex = 3, language = "zh"),
            ),
        )
        assertEquals(
            listOf("中文", "中文（2）", "中文（2）（2）", "中文（3）"),
            choices.map { it.label },
        )
    }

    @Test
    fun subtitle_choices_prepend_closed_option_and_reflect_disabled_state() {
        val descriptors = listOf(
            TrackDescriptor(groupIndex = 2, trackIndex = 0, language = "zh", isSelected = true),
            TrackDescriptor(groupIndex = 2, trackIndex = 1, language = "en"),
        )
        val enabled = PlaybackTrackPolicy.buildSubtitleChoices(descriptors, subtitlesDisabled = false)
        assertEquals(3, enabled.size)
        assertNull(enabled.first().id)
        assertEquals("关闭字幕", enabled.first().label)
        assertFalse(enabled.first().isSelected)
        assertTrue(enabled[1].isSelected)
        assertFalse(enabled[2].isSelected)

        val disabled = PlaybackTrackPolicy.buildSubtitleChoices(descriptors, subtitlesDisabled = true)
        assertTrue(disabled.first().isSelected)
        assertTrue(disabled.drop(1).none { it.isSelected })
        assertTrue(PlaybackTrackPolicy.hasSubtitles(disabled))
        assertTrue(PlaybackTrackPolicy.hasAlternativeAudio(listOf(
            TrackChoice("0:0", "中文", true),
            TrackChoice("0:1", "英语", false),
        )))
        assertFalse(PlaybackTrackPolicy.hasAlternativeAudio(listOf(TrackChoice("0:0", "中文", true))))
    }

    @Test
    fun subtitle_choices_with_no_embedded_tracks_only_mark_closed_selected() {
        val choices = PlaybackTrackPolicy.buildSubtitleChoices(emptyList(), subtitlesDisabled = false)
        assertEquals(1, choices.size)
        assertNull(choices.first().id)
        assertTrue(choices.first().isSelected)
        assertFalse(PlaybackTrackPolicy.hasSubtitles(choices))
    }

    @Test
    fun track_id_round_trips_and_rejects_invalid_values() {
        assertEquals("2:3", PlaybackTrackPolicy.trackId(2, 3))
        assertEquals(TrackIndex(2, 3), PlaybackTrackPolicy.parseTrackId("2:3"))
        assertEquals(TrackIndex(0, 0), TrackDescriptor(0, 0).let { PlaybackTrackPolicy.parseTrackId(it.id) })
        assertNull(PlaybackTrackPolicy.parseTrackId(null))
        assertNull(PlaybackTrackPolicy.parseTrackId(""))
        assertNull(PlaybackTrackPolicy.parseTrackId("2"))
        assertNull(PlaybackTrackPolicy.parseTrackId("2:3:4"))
        assertNull(PlaybackTrackPolicy.parseTrackId("a:b"))
        assertNull(PlaybackTrackPolicy.parseTrackId("-1:0"))
        assertNull(PlaybackTrackPolicy.parseTrackId("0:-2"))
    }
}
