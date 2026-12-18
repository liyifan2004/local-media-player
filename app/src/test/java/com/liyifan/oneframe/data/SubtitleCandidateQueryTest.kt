/*
[INPUT]: 依赖 JUnit 4 与主源码 data（SubtitleCandidateScanner 同文件的 internal buildSubtitleCandidateQuery/SubtitleCandidateQuery）、domain.SubtitleAutoMatchPolicy 与 domain.MediaSearchPolicy
[OUTPUT]: 导出 SubtitleCandidateQueryTest（存储根相对目录样例下 API 29 RELATIVE_PATH 查询参数、旧版本 DATA 查询参数、LIKE 通配符转义、平台能力与根目录/空媒体主干不扫描矩阵）
[POS]: test/data 的同目录字幕候选扫描查询参数纯 JVM 单测。锁定查询目录坐标为存储根相对目录（目录带尾随斜杠、不含文件名）、目录与媒体主干转义、API 29 使用 RELATIVE_PATH 等值查询、API 26–28 回落 DATA 前缀查询、Android 11+（API 30+）与空目录根目录不发起查询。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.SubtitleAutoMatchPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleCandidateQueryTest {
    @Test
    fun api_29_query_uses_relative_path_and_real_storage_relative_directory() {
        val query = buildSubtitleCandidateQuery(
            mediaStem = "ep1",
            mediaDirectory = "Show",
            sdkInt = 29,
        )
        assertNotNull(query)
        val resolved = query ?: return
        assertTrue(resolved.useRelativePath)
        assertEquals("Show", resolved.mediaDirectory)
        assertEquals(
            listOf("_id", "_display_name", "relative_path"),
            resolved.projection.toList(),
        )
        assertEquals(
            "relative_path = ? AND _display_name LIKE ? ESCAPE '\\'",
            resolved.selection,
        )
        assertEquals(listOf("Show/", "ep1.%"), resolved.selectionArgs.toList())
    }

    @Test
    fun api_29_query_handles_nested_directory_trailing_slash_and_like_escaping() {
        val nested = buildSubtitleCandidateQuery(
            mediaStem = "ep_1%",
            mediaDirectory = "/Movies//Season 1/",
            sdkInt = 29,
        )
        assertNotNull(nested)
        val resolved = nested ?: return
        assertEquals("Movies/Season 1", resolved.mediaDirectory)
        assertEquals(
            listOf("Movies/Season 1/", "ep\\_1\\%.%"),
            resolved.selectionArgs.toList(),
        )
    }

    @Test
    fun legacy_api_26_to_28_query_uses_data_prefix_with_escaped_directory() {
        val show = buildSubtitleCandidateQuery(
            mediaStem = "ep1",
            mediaDirectory = "Show",
            sdkInt = 28,
        )
        assertNotNull(show)
        val resolved = show ?: return
        assertFalse(resolved.useRelativePath)
        assertEquals(
            listOf("_id", "_display_name", "_data"),
            resolved.projection.toList(),
        )
        assertEquals("_data LIKE ? ESCAPE '\\'", resolved.selection)
        assertEquals(listOf("%/Show/ep1.%"), resolved.selectionArgs.toList())

        val nested = buildSubtitleCandidateQuery(
            mediaStem = "ep1",
            mediaDirectory = "My_Show/Season 1",
            sdkInt = 26,
        )
        assertNotNull(nested)
        assertEquals(
            listOf("%/My\\_Show/Season 1/ep1.%"),
            nested?.selectionArgs?.toList(),
        )
    }

    @Test
    fun unsupported_platforms_and_root_directory_do_not_build_query() {
        assertNull(buildSubtitleCandidateQuery("ep1", "Show", 30))
        assertNull(buildSubtitleCandidateQuery("ep1", "Show", 33))
        assertNull(buildSubtitleCandidateQuery("ep1", "Show", 35))
        assertNull(buildSubtitleCandidateQuery("ep1", "", 29))
        assertNull(buildSubtitleCandidateQuery("ep1", "/", 28))
        assertNull(buildSubtitleCandidateQuery("ep1", " . ", 29))
        assertNull(buildSubtitleCandidateQuery("", "Show", 29))
        assertNull(buildSubtitleCandidateQuery("   ", "Show", 29))
    }

    @Test
    fun scan_capability_matches_shared_domain_rule() {
        for (sdkInt in 26..29) {
            assertTrue(
                "API $sdkInt 应处于共享目录扫描支持范围",
                SubtitleAutoMatchPolicy.isSubtitleDirectoryScanSupported(sdkInt),
            )
            assertNotNull(buildSubtitleCandidateQuery("ep1", "Show", sdkInt))
        }
        for (sdkInt in 30..35) {
            assertFalse(
                "API $sdkInt 不应执行同目录非媒体扫描",
                SubtitleAutoMatchPolicy.isSubtitleDirectoryScanSupported(sdkInt),
            )
            assertNull(buildSubtitleCandidateQuery("ep1", "Show", sdkInt))
        }
    }
}
