/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.FileNameEllipsisPolicy
[OUTPUT]: 导出 FileNameEllipsisPolicyTest（短文件名原样、长文件名中间省略、扩展名与集数尾部保留、emoji 码点安全、路径与边界测试）
[POS]: domain 层长文件名省略规则的单元测试。锁定扩展名保留、按码点省略不拆代理对与非法上限处理。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileNameEllipsisPolicyTest {
    @Test
    fun short_names_are_returned_unchanged() {
        assertEquals("第七集.mp4", FileNameEllipsisPolicy.ellipsizeMiddle("第七集.mp4", 44))
        assertEquals("a".repeat(44), FileNameEllipsisPolicy.ellipsizeMiddle("a".repeat(44), 44))
    }

    @Test
    fun long_names_keep_extension_and_tail_episode() {
        val name = "这是一个非常非常长的电视剧名称.S01E12.1080p.WEB-DL.mkv"
        val result = FileNameEllipsisPolicy.ellipsizeMiddle(name, 24)
        assertTrue(result.length <= 24)
        assertTrue(result.contains("…"))
        assertTrue(result.endsWith(".mkv"))
        assertTrue(result.contains("S01E12"))
    }

    @Test
    fun emoji_are_not_split_and_relative_paths_keep_extension() {
        val name = "😀".repeat(20) + ".mp4"
        val result = FileNameEllipsisPolicy.ellipsizeMiddle(name, 12)
        assertEquals(12, result.codePointCount(0, result.length))
        assertTrue(result.endsWith(".mp4"))
        val path = "Season 01/Subfolder/很长很长的文件名 S01E02.mp4"
        val pathResult = FileNameEllipsisPolicy.ellipsizeMiddle(path, 28)
        assertTrue(pathResult.endsWith(".mp4"))
        assertTrue(pathResult.contains("…"))
    }

    @Test
    fun invalid_limits_fall_back_safely() {
        assertEquals("", FileNameEllipsisPolicy.ellipsizeMiddle("abcdef", 0))
        assertEquals("…", FileNameEllipsisPolicy.ellipsizeMiddle("abcdef", 1))
        assertEquals("a…f", FileNameEllipsisPolicy.ellipsizeMiddle("abcdef", 3))
    }
}
