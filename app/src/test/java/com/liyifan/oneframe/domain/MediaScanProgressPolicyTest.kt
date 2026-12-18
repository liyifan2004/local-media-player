/*
[INPUT]: 依赖 JUnit 4 与主源码 domain（MediaScanStage、MediaScanProgress、MediaScanProgressPolicy）
[OUTPUT]: 导出 MediaScanProgressPolicyTest（初始视频阶段、视频阶段负值夹取、音频阶段累计视频与音频数量、上报间隔节流边界，4 个用例）
[POS]: test/domain 的扫描进度纯规则单元测试。锁定导入页扫描进度的阶段模型与每 50 条上报间隔，无 Android 依赖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaScanProgressPolicyTest {
    @Test
    fun initial_progress_starts_at_video_with_zero_scanned() {
        assertEquals(
            MediaScanProgress(stage = MediaScanStage.VIDEO, scannedCount = 0),
            MediaScanProgressPolicy.initial(),
        )
    }

    @Test
    fun video_progress_clamps_negative_counts_and_keeps_video_stage() {
        assertEquals(
            MediaScanProgress(stage = MediaScanStage.VIDEO, scannedCount = 0),
            MediaScanProgressPolicy.video(-5),
        )
        assertEquals(
            MediaScanProgress(stage = MediaScanStage.VIDEO, scannedCount = 120),
            MediaScanProgressPolicy.video(120),
        )
    }

    @Test
    fun audio_progress_accumulates_video_and_audio_counts() {
        assertEquals(
            MediaScanProgress(stage = MediaScanStage.AUDIO, scannedCount = 30),
            MediaScanProgressPolicy.audio(videoCount = 30, audioScannedCount = 0),
        )
        assertEquals(
            MediaScanProgress(stage = MediaScanStage.AUDIO, scannedCount = 55),
            MediaScanProgressPolicy.audio(videoCount = 30, audioScannedCount = 25),
        )
        assertEquals(
            MediaScanProgress(stage = MediaScanStage.AUDIO, scannedCount = 0),
            MediaScanProgressPolicy.audio(videoCount = -3, audioScannedCount = -1),
        )
    }

    @Test
    fun progress_reports_on_positive_multiples_of_report_interval_only() {
        assertFalse(MediaScanProgressPolicy.shouldReport(0))
        assertFalse(MediaScanProgressPolicy.shouldReport(-50))
        assertFalse(MediaScanProgressPolicy.shouldReport(1))
        assertFalse(MediaScanProgressPolicy.shouldReport(MediaScanProgressPolicy.REPORT_INTERVAL - 1))
        assertTrue(MediaScanProgressPolicy.shouldReport(MediaScanProgressPolicy.REPORT_INTERVAL))
        assertTrue(MediaScanProgressPolicy.shouldReport(MediaScanProgressPolicy.REPORT_INTERVAL * 2))
        assertFalse(MediaScanProgressPolicy.shouldReport(MediaScanProgressPolicy.REPORT_INTERVAL + 1))
    }
}
