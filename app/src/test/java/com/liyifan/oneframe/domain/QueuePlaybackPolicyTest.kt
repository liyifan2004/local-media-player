/*
[INPUT]: 依赖 JUnit 4 与同主源码包 domain.QueuePlaybackPolicy
[OUTPUT]: 导出 QueuePlaybackPolicyTest（顺序播放保序、去重、非法 id 过滤、空列表、确定性洗牌、洗牌置换与首项可随机、起始媒体解析与下标查询共 17 个用例）
[POS]: domain 层的单元测试。锁定目录可见媒体列表的播放顺序构建、Fisher-Yates 洗牌确定性、起始媒体解析与起始下标规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueuePlaybackPolicyTest {
    @Test
    fun sequential_preservesInputOrder() {
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = listOf(30L, 10L, 20L),
            shuffle = false,
        )
        assertEquals(listOf(30L, 10L, 20L), order)
    }

    @Test
    fun sequential_deduplicatesKeepingFirstOccurrence() {
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = listOf(3L, 1L, 3L, 2L, 1L),
            shuffle = false,
        )
        assertEquals(listOf(3L, 1L, 2L), order)
    }

    @Test
    fun sequential_ignoresNonPositiveIds() {
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = listOf(0L, 5L, -2L, 7L),
            shuffle = false,
        )
        assertEquals(listOf(5L, 7L), order)
    }

    @Test
    fun emptyInput_returnsEmptyForBothModes() {
        assertTrue(QueuePlaybackPolicy.buildPlayOrder(emptyList(), shuffle = false).isEmpty())
        assertTrue(QueuePlaybackPolicy.buildPlayOrder(emptyList(), shuffle = true).isEmpty())
    }

    @Test
    fun onlyInvalidIds_returnsEmpty() {
        assertTrue(QueuePlaybackPolicy.buildPlayOrder(listOf(0L, -1L), shuffle = true).isEmpty())
    }

    @Test
    fun sequential_doesNotInvokeRandomSource() {
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = listOf(1L, 2L, 3L),
            shuffle = false,
            randomIndex = { error("顺序播放不应调用随机源") },
        )
        assertEquals(listOf(1L, 2L, 3L), order)
    }

    @Test
    fun shuffle_withAlwaysZeroSwapsFromFront_producesDeterministicOrder() {
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = listOf(1L, 2L, 3L, 4L),
            shuffle = true,
            randomIndex = { 0 },
        )
        assertEquals(listOf(2L, 3L, 4L, 1L), order)
    }

    @Test
    fun shuffle_withAlwaysLastIndex_keepsOriginalOrder() {
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = listOf(1L, 2L, 3L, 4L),
            shuffle = true,
            randomIndex = { bound -> bound - 1 },
        )
        assertEquals(listOf(1L, 2L, 3L, 4L), order)
    }

    @Test
    fun shuffle_containsEveryDistinctElementOnce() {
        var seed = 7L
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = listOf(1L, 2L, 3L, 4L, 5L, 6L, 2L),
            shuffle = true,
            randomIndex = { bound ->
                seed = (seed * 1_103_515_245L + 12_345L) and 0x7FFFFFFFL
                (seed % bound).toInt()
            },
        )
        assertEquals(setOf(1L, 2L, 3L, 4L, 5L, 6L), order.toSet())
        assertEquals(6, order.size)
    }

    @Test
    fun shuffle_canChangeFirstItem() {
        val input = listOf(1L, 2L, 3L, 4L)
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = input,
            shuffle = true,
            randomIndex = { 0 },
        )
        assertTrue(input.first() != order.first())
        assertEquals(input.toSet(), order.toSet())
    }

    @Test
    fun shuffle_singleItemReturnsSameItem() {
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = listOf(9L),
            shuffle = true,
            randomIndex = { error("单元素无需调用随机源") },
        )
        assertEquals(listOf(9L), order)
    }

    @Test
    fun shuffle_clampsOutOfRangeRandomIndex() {
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = listOf(1L, 2L, 3L),
            shuffle = true,
            randomIndex = { 99 },
        )
        assertEquals(listOf(1L, 2L, 3L), order)
        val negativeOrder = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = listOf(1L, 2L, 3L),
            shuffle = true,
            randomIndex = { -5 },
        )
        assertEquals(listOf(2L, 3L, 1L), negativeOrder)
    }

    @Test
    fun resolveInitialMediaId_prefersRequestedWhenContained() {
        val order = listOf(4L, 2L, 7L)
        assertEquals(
            2L,
            QueuePlaybackPolicy.resolveInitialMediaId(
                playOrder = order,
                requestedMediaId = 2L,
                initialMediaId = 7L,
            ),
        )
    }

    @Test
    fun resolveInitialMediaId_fallsBackToInitialWhenRequestedMissing() {
        val order = listOf(4L, 2L, 7L)
        assertEquals(
            7L,
            QueuePlaybackPolicy.resolveInitialMediaId(
                playOrder = order,
                requestedMediaId = 99L,
                initialMediaId = 7L,
            ),
        )
        assertEquals(
            4L,
            QueuePlaybackPolicy.resolveInitialMediaId(
                playOrder = order,
                requestedMediaId = null,
                initialMediaId = 4L,
            ),
        )
    }

    @Test
    fun resolveInitialMediaId_returnsNullWhenNeitherContainedOrOrderEmpty() {
        val order = listOf(4L, 2L, 7L)
        assertNull(QueuePlaybackPolicy.resolveInitialMediaId(order, 99L, 98L))
        assertNull(QueuePlaybackPolicy.resolveInitialMediaId(order, 99L))
        assertNull(QueuePlaybackPolicy.resolveInitialMediaId(emptyList(), 4L, 4L))
    }

    @Test
    fun initialIndexOf_returnsPositionOrMinusOne() {
        val order = listOf(4L, 2L, 7L)
        assertEquals(0, QueuePlaybackPolicy.initialIndexOf(order, 4L))
        assertEquals(2, QueuePlaybackPolicy.initialIndexOf(order, 7L))
        assertEquals(-1, QueuePlaybackPolicy.initialIndexOf(order, 99L))
        assertEquals(-1, QueuePlaybackPolicy.initialIndexOf(emptyList(), 4L))
    }

    @Test
    fun shuffledOrder_firstElementIsStartMediaWithoutSeparateInitialId() {
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = listOf(1L, 2L, 3L, 4L),
            shuffle = true,
            randomIndex = { 0 },
        )
        val firstId = order.first()
        assertEquals(2L, firstId)
        assertEquals(
            firstId,
            QueuePlaybackPolicy.resolveInitialMediaId(
                playOrder = order,
                requestedMediaId = firstId,
                initialMediaId = null,
            ),
        )
        assertEquals(0, QueuePlaybackPolicy.initialIndexOf(order, firstId))
    }
}
