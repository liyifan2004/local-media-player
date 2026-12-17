/*
[INPUT]: 依赖 JUnit 4；依赖 data.ThumbnailCacheFile 与 data.ThumbnailCachePolicy
[OUTPUT]: 导出 ThumbnailCachePolicyTest（上限内不淘汰、超限按最旧修改时间淘汰至 85% 目标、等时间戳按名称稳定排序）
[POS]: test/data 的缩略图磁盘缓存淘汰纯规则测试。锁定 128MB 上限与按最久未修改优先的裁剪行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailCachePolicyTest {
    @Test
    fun total_under_limit_evicts_nothing() {
        val entries = listOf(
            ThumbnailCacheFile("a.jpg", 300L, 1L),
            ThumbnailCacheFile("b.jpg", 300L, 2L),
        )
        assertTrue(ThumbnailCachePolicy.filesToEvict(entries, maxBytes = 1000L).isEmpty())
    }

    @Test
    fun total_over_limit_evicts_oldest_until_trim_target() {
        val entries = listOf(
            ThumbnailCacheFile("oldest.jpg", 300L, 1L),
            ThumbnailCacheFile("middle.jpg", 300L, 2L),
            ThumbnailCacheFile("new.jpg", 300L, 3L),
            ThumbnailCacheFile("newest.jpg", 300L, 4L),
        )
        // 总 1200 超过 1000，目标 850；淘汰两个最旧文件后剩余 600 <= 850。
        assertEquals(
            listOf("oldest.jpg", "middle.jpg"),
            ThumbnailCachePolicy.filesToEvict(entries, maxBytes = 1000L),
        )
    }

    @Test
    fun same_timestamp_evicts_by_name_for_stable_order() {
        val entries = listOf(
            ThumbnailCacheFile("b.jpg", 400L, 5L),
            ThumbnailCacheFile("a.jpg", 400L, 5L),
            ThumbnailCacheFile("c.jpg", 400L, 5L),
        )
        // 总 1200 超过 1000，目标 850；需淘汰一个，同时间按名称选 a.jpg。
        assertEquals(listOf("a.jpg"), ThumbnailCachePolicy.filesToEvict(entries, maxBytes = 1000L))
    }

    @Test
    fun default_limit_is_positive_and_target_below_limit() {
        assertTrue(ThumbnailCachePolicy.MAX_CACHE_BYTES > 0L)
        assertTrue(ThumbnailCachePolicy.TRIM_TARGET_BYTES < ThumbnailCachePolicy.MAX_CACHE_BYTES)
    }
}
