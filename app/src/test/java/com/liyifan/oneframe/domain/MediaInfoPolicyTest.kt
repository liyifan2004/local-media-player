/*
[INPUT]: 依赖 JUnit4 与同包 MediaInfoPolicy 及 TrackFormatCandidate/MediaTrackKind/TrackFormatSelection
[OUTPUT]: 导出 MediaInfoPolicyTest（媒体属性格式化、画面/声音技术行、轨道摘要与轨道格式选取规则单元测试）
[POS]: domain 单元测试，覆盖 MediaInfoPolicy 全部纯规则输出与回退语义。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MediaInfoPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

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
            MediaInfoPolicy.formatStreamSummary("audio/mp4a-latm", 2, 48_000),
        )
        assertEquals("未知", MediaInfoPolicy.formatStreamSummary(null, 0, 0))
        assertEquals("FLAC", MediaInfoPolicy.formatStreamSummary("audio/flac", -1, 0))
    }

    @Test
    fun formatVideoTechLine_joinsResolutionCodecAndBitrate() {
        assertEquals(
            "1920 × 1080 · H.264 / AVC · 4.2 Mbps",
            MediaInfoPolicy.formatVideoTechLine(1920, 1080, "video/avc", 4_200_000L),
        )
        assertEquals(
            "1280 × 720 · H.265 / HEVC · 850 kbps",
            MediaInfoPolicy.formatVideoTechLine(1280, 720, "video/hevc", 850_000L),
        )
    }

    @Test
    fun formatVideoTechLine_skipsUnknownPartsWithoutDuplicatingUnknown() {
        assertEquals(
            "1920 × 1080 · 4.2 Mbps",
            MediaInfoPolicy.formatVideoTechLine(1920, 1080, null, 4_200_000L),
        )
        assertEquals(
            "1920 × 1080",
            MediaInfoPolicy.formatVideoTechLine(1920, 1080, "   ", 0L),
        )
        assertEquals(
            "H.264 / AVC",
            MediaInfoPolicy.formatVideoTechLine(0, 1080, "video/avc", -1L),
        )
        assertEquals("4 Mbps", MediaInfoPolicy.formatVideoTechLine(-1, -2, null, 4_000_000L))
        assertEquals("未知", MediaInfoPolicy.formatVideoTechLine(0, 0, null, 0L))
    }

    @Test
    fun formatAudioTechLine_joinsCodecChannelsSampleRateAndBitrate() {
        assertEquals(
            "AAC · 立体声 · 48 kHz · 128 kbps",
            MediaInfoPolicy.formatAudioTechLine("audio/mp4a-latm", 48_000, 2, 128_000L),
        )
        assertEquals(
            "FLAC · 单声道 · 44.1 kHz",
            MediaInfoPolicy.formatAudioTechLine("audio/flac", 44_100, 1, 0L),
        )
    }

    @Test
    fun formatAudioTechLine_skipsUnknownPartsAndReturnsUnknownWhenAllMissing() {
        assertEquals(
            "立体声 · 128 kbps",
            MediaInfoPolicy.formatAudioTechLine(null, 0, 2, 128_000L),
        )
        assertEquals("Opus", MediaInfoPolicy.formatAudioTechLine("audio/opus", -1, 0, -5L))
        assertEquals("未知", MediaInfoPolicy.formatAudioTechLine(null, 0, 0, 0L))
        assertEquals("未知", MediaInfoPolicy.formatAudioTechLine("  ", 0, 0, -1L))
    }

    @Test
    fun formatTrackSummary_formatsVideoAndAudioSelections() {
        val summary = MediaInfoPolicy.formatTrackSummary(
            video = TrackFormatSelection(
                width = 1920,
                height = 1080,
                mimeType = "video/avc",
                bitrateBps = 4_200_000L,
            ),
            audio = TrackFormatSelection(
                mimeType = "audio/mp4a-latm",
                sampleRateHz = 48_000,
                channelCount = 2,
                bitrateBps = 128_000L,
            ),
        )
        assertEquals("1920 × 1080 · H.264 / AVC · 4.2 Mbps", summary.videoLine)
        assertEquals("AAC · 立体声 · 48 kHz · 128 kbps", summary.audioLine)

        val audioOnly = MediaInfoPolicy.formatTrackSummary(video = null, audio = null)
        assertEquals(null, audioOnly.videoLine)
        assertEquals(null, audioOnly.audioLine)
    }

    @Test
    fun selectTrackFormat_prefersSelectedUsableTrack() {
        val candidates = listOf(
            TrackFormatCandidate(
                kind = MediaTrackKind.VIDEO,
                selected = false,
                width = 1280,
                height = 720,
                mimeType = "video/avc",
            ),
            TrackFormatCandidate(
                kind = MediaTrackKind.VIDEO,
                selected = true,
                width = 1920,
                height = 1080,
                mimeType = "video/hevc",
                bitrateBps = 2_500_000L,
            ),
        )
        assertEquals(
            TrackFormatSelection(
                width = 1920,
                height = 1080,
                mimeType = "video/hevc",
                bitrateBps = 2_500_000L,
            ),
            MediaInfoPolicy.selectTrackFormat(candidates, MediaTrackKind.VIDEO),
        )
    }

    @Test
    fun selectTrackFormat_fallsBackToFirstUsableTrackAndIgnoresInvalid() {
        val audioCandidates = listOf(
            TrackFormatCandidate(
                kind = MediaTrackKind.AUDIO,
                selected = true,
                width = 0,
                height = 0,
                mimeType = null,
            ),
            TrackFormatCandidate(
                kind = MediaTrackKind.AUDIO,
                selected = false,
                mimeType = null,
                sampleRateHz = 48_000,
                channelCount = 2,
            ),
            TrackFormatCandidate(
                kind = MediaTrackKind.AUDIO,
                selected = false,
                mimeType = "audio/opus",
                sampleRateHz = 44_100,
                channelCount = 1,
            ),
        )
        assertEquals(
            TrackFormatSelection(
                sampleRateHz = 48_000,
                channelCount = 2,
            ),
            MediaInfoPolicy.selectTrackFormat(audioCandidates, MediaTrackKind.AUDIO),
        )
        assertEquals(
            null,
            MediaInfoPolicy.selectTrackFormat(audioCandidates, MediaTrackKind.VIDEO),
        )
    }

    @Test
    fun selectTrackFormat_keepsSelectedTrackWhenUsableAndNormalizesNegativeValues() {
        val candidates = listOf(
            TrackFormatCandidate(
                kind = MediaTrackKind.AUDIO,
                selected = true,
                mimeType = "audio/mp4a-latm",
                sampleRateHz = 48_000,
                channelCount = 2,
                bitrateBps = -1L,
            ),
            TrackFormatCandidate(
                kind = MediaTrackKind.AUDIO,
                selected = false,
                mimeType = "audio/flac",
                sampleRateHz = 44_100,
                channelCount = 1,
            ),
        )
        assertEquals(
            TrackFormatSelection(
                mimeType = "audio/mp4a-latm",
                sampleRateHz = 48_000,
                channelCount = 2,
                bitrateBps = 0L,
            ),
            MediaInfoPolicy.selectTrackFormat(candidates, MediaTrackKind.AUDIO),
        )
        assertEquals(null, MediaInfoPolicy.selectTrackFormat(emptyList(), MediaTrackKind.AUDIO))
    }
}
