/*
[INPUT]: 依赖 JUnit 4；依赖主源码 update.UpdateDownloader 的纯函数 shouldReportProgress 与 parseContentRangeTotal
[OUTPUT]: 导出 UpdateDownloaderRulesTest（进度回调时间/字节阈值边界与从上次上报值累计、Content-Range 总长解析正常与异常边界）
[POS]: update 层下载器纯规则边界单元测试。UpdateDownloader.download 依赖 Android Context/HttpURLConnection/包管理签名校验，JVM 单测仅覆盖其可独立验证的纯解析与节流规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateDownloaderRulesTest {
    @Test
    fun progress_threshold_boundaries_use_time_and_bytes_since_last_report() {
        assertFalse(
            UpdateDownloader.shouldReportProgress(
                downloadedBytes = 64L * 1024L - 1L,
                lastReportedBytes = 0L,
                elapsedSinceLastReportMs = 99L,
            ),
        )
        assertTrue(
            UpdateDownloader.shouldReportProgress(
                downloadedBytes = 0L,
                lastReportedBytes = 0L,
                elapsedSinceLastReportMs = 100L,
            ),
        )
        assertTrue(
            UpdateDownloader.shouldReportProgress(
                downloadedBytes = 64L * 1024L,
                lastReportedBytes = 0L,
                elapsedSinceLastReportMs = 0L,
            ),
        )
        assertTrue(
            UpdateDownloader.shouldReportProgress(
                downloadedBytes = 128L * 1024L,
                lastReportedBytes = 64L * 1024L,
                elapsedSinceLastReportMs = 10L,
            ),
        )
        assertFalse(
            UpdateDownloader.shouldReportProgress(
                downloadedBytes = 100L * 1024L,
                lastReportedBytes = 64L * 1024L,
                elapsedSinceLastReportMs = 10L,
            ),
        )
    }

    @Test
    fun content_range_total_parses_valid_and_rejects_malformed_headers() {
        assertEquals(1000L, UpdateDownloader.parseContentRangeTotal("bytes 100-999/1000"))
        assertEquals(1000L, UpdateDownloader.parseContentRangeTotal("bytes 0-0/1000"))
        assertEquals(1000L, UpdateDownloader.parseContentRangeTotal("bytes 0-99/1000  "))
        assertNull(UpdateDownloader.parseContentRangeTotal("bytes 0-99/*"))
        assertNull(UpdateDownloader.parseContentRangeTotal("bytes 0-99/0"))
        assertNull(UpdateDownloader.parseContentRangeTotal("bytes 0-99/-5"))
        assertNull(UpdateDownloader.parseContentRangeTotal("bytes 0-99/abc"))
        assertNull(UpdateDownloader.parseContentRangeTotal("bytes 0-99/"))
        assertNull(UpdateDownloader.parseContentRangeTotal("bytes 0-99"))
        assertNull(UpdateDownloader.parseContentRangeTotal(null))
    }
}
