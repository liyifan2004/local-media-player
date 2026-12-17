/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.SeekPreviewPolicy
[OUTPUT]: 导出 SeekPreviewPolicyTest（时间桶计算、时间轴预加载采样点、最近缓存桶查找测试）
[POS]: domain 层缩略图时间轴纯规则的单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeekPreviewPolicyTest {
    @Test
    fun bucket_rounds_down_to_400ms_and_clamps_negative() {
        assertEquals(0L, SeekPreviewPolicy.bucketFor(-50L))
        assertEquals(0L, SeekPreviewPolicy.bucketFor(399L))
        assertEquals(1L, SeekPreviewPolicy.bucketFor(400L))
        assertEquals(2L, SeekPreviewPolicy.bucketFor(999L))
        assertEquals(800L, SeekPreviewPolicy.bucketStartMs(2L))
        assertEquals(0L, SeekPreviewPolicy.bucketStartMs(-3L))
    }

    @Test
    fun timeline_buckets_cover_short_video_every_bucket() {
        val buckets = SeekPreviewPolicy.timelineBuckets(1_600L)
        assertEquals(listOf(0L, 1L, 2L, 3L, 4L), buckets)
        assertTrue(SeekPreviewPolicy.timelineBuckets(0L).isEmpty())
        assertTrue(SeekPreviewPolicy.timelineBuckets(-100L).isEmpty())
        assertTrue(SeekPreviewPolicy.timelineBuckets(1_000L, maxFrames = 0).isEmpty())
    }

    @Test
    fun timeline_buckets_are_evenly_sampled_and_bounded_for_long_video() {
        val durationMs = 3_600_000L
        val buckets = SeekPreviewPolicy.timelineBuckets(durationMs, maxFrames = 20)
        assertTrue(buckets.size <= 20)
        assertEquals(0L, buckets.first())
        assertTrue(buckets.last() <= SeekPreviewPolicy.bucketFor(durationMs))
        assertTrue(buckets.zipWithNext().all { (a, b) -> b > a })
        assertEquals(listOf(0L, SeekPreviewPolicy.bucketFor(durationMs)), SeekPreviewPolicy.timelineBuckets(durationMs, 1))
    }

    @Test
    fun nearest_bucket_picks_closest_cached_frame() {
        assertNull(SeekPreviewPolicy.nearestBucket(1_200L, emptyList()))
        assertEquals(5L, SeekPreviewPolicy.nearestBucket(2_050L, listOf(0L, 5L, 10L)))
        assertEquals(10L, SeekPreviewPolicy.nearestBucket(4_000L, listOf(0L, 5L, 10L)))
    }
}
