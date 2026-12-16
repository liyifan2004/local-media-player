package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaInfoPolicyTest {
    @Test
    fun formatFileSize_usesReadableUnits() {
        assertEquals("未知", MediaInfoPolicy.formatFileSize(-1L))
        assertEquals("0 B", MediaInfoPolicy.formatFileSize(0L))
        assertEquals("512 B", MediaInfoPolicy.formatFileSize(512L))
        assertEquals("1 KB", MediaInfoPolicy.formatFileSize(1_024L))
        assertEquals("1.5 KB", MediaInfoPolicy.formatFileSize(1_536L))
        assertEquals("2 MB", MediaInfoPolicy.formatFileSize(2L * 1_048_576L))
        assertEquals("1.5 GB", MediaInfoPolicy.formatFileSize(1_610_612_736L))
    }

    @Test
    fun formatDuration_handlesMinutesHoursAndInvalid() {
        assertEquals("未知", MediaInfoPolicy.formatDuration(0L))
        assertEquals("未知", MediaInfoPolicy.formatDuration(-5L))
        assertEquals("0:05", MediaInfoPolicy.formatDuration(5_000L))
        assertEquals("3:07", MediaInfoPolicy.formatDuration(187_000L))
        assertEquals("1:02:03", MediaInfoPolicy.formatDuration(3_723_000L))
    }

    @Test
    fun formatDurationVerbose_listsNonZeroUnits() {
        assertEquals("未知", MediaInfoPolicy.formatDurationVerbose(0L))
        assertEquals("45 秒", MediaInfoPolicy.formatDurationVerbose(45_000L))
        assertEquals("2 分钟 5 秒", MediaInfoPolicy.formatDurationVerbose(125_000L))
        assertEquals("1 小时 2 分钟 3 秒", MediaInfoPolicy.formatDurationVerbose(3_723_000L))
        assertEquals("1 小时", MediaInfoPolicy.formatDurationVerbose(3_600_000L))
    }

    @Test
    fun formatResolution_rejectsNonPositiveValues() {
        assertEquals("1920 × 1080", MediaInfoPolicy.formatResolution(1920, 1080))
        assertEquals("未知", MediaInfoPolicy.formatResolution(0, 1080))
        assertEquals("未知", MediaInfoPolicy.formatResolution(1920, -1))
    }

    @Test
    fun codecLabel_mapsKnownMimesAndFallsBackToSuffix() {
        assertEquals("H.265 / HEVC", MediaInfoPolicy.codecLabel("video/hevc"))
        assertEquals("AAC", MediaInfoPolicy.codecLabel("audio/mp4a-latm"))
        assertEquals("DOLBY", MediaInfoPolicy.codecLabel("audio/dolby"))
        assertEquals("未知", MediaInfoPolicy.codecLabel(null))
        assertEquals("未知", MediaInfoPolicy.codecLabel("   "))
    }

    @Test
    fun formatBitrate_andSampleRate_useReadableUnits() {
        assertEquals("未知", MediaInfoPolicy.formatBitrate(0L))
        assertEquals("125 kbps", MediaInfoPolicy.formatBitrate(125_000L))
        assertEquals("1.5 Mbps", MediaInfoPolicy.formatBitrate(1_500_000L))
        assertEquals("未知", MediaInfoPolicy.formatSampleRate(0))
        assertEquals("44.1 kHz", MediaInfoPolicy.formatSampleRate(44_100))
        assertEquals("48 kHz", MediaInfoPolicy.formatSampleRate(48_000))
    }

    @Test
    fun formatChannels_labelsCommonLayouts() {
        assertEquals("未知", MediaInfoPolicy.formatChannels(0))
        assertEquals("单声道", MediaInfoPolicy.formatChannels(1))
        assertEquals("立体声", MediaInfoPolicy.formatChannels(2))
        assertEquals("6 声道", MediaInfoPolicy.formatChannels(6))
    }

    @Test
    fun formatStreamSummary_skipsUnknownFields() {
        assertEquals(
            "AAC · 立体声 · 48 kHz",
            MediaInfoPolicy.formatStreamSummary("audio/mp4a-latm", 2, 48_000)
        )
        assertEquals("未知", MediaInfoPolicy.formatStreamSummary(null, 0, 0))
        assertEquals("FLAC", MediaInfoPolicy.formatStreamSummary("audio/flac", -1, 0))
    }
}
