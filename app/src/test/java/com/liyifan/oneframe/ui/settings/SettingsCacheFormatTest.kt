/*
[INPUT]: 依赖 JUnit 4 断言与同包 formatCacheSize
[OUTPUT]: 导出 SettingsCacheFormatTest（formatCacheSize 的 B/KB/MB/GB 与边界值测试）
[POS]: ui/settings 的纯 JVM 单元测试，验证缩略图缓存占用与清理结果文案的字节格式化规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsCacheFormatTest {
    @Test
    fun formats_zero_and_negative_as_zero_bytes() {
        assertEquals("0 B", formatCacheSize(0L))
        assertEquals("0 B", formatCacheSize(-1L))
    }

    @Test
    fun formats_bytes_below_one_kilobyte() {
        assertEquals("512 B", formatCacheSize(512L))
        assertEquals("1023 B", formatCacheSize(1023L))
    }

    @Test
    fun formats_kilobytes() {
        assertEquals("1.0 KB", formatCacheSize(1024L))
        assertEquals("1.5 KB", formatCacheSize(1536L))
    }

    @Test
    fun formats_megabytes() {
        val twelvePointThreeMegabytes = (12.3 * 1024 * 1024).toLong()
        assertEquals("12.3 MB", formatCacheSize(twelvePointThreeMegabytes))
        assertEquals("1.0 MB", formatCacheSize(1024L * 1024L))
    }

    @Test
    fun formats_gigabytes() {
        assertEquals("2.00 GB", formatCacheSize(2L * 1024L * 1024L * 1024L))
    }
}
