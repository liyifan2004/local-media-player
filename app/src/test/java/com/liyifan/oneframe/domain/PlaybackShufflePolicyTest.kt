/*
[INPUT]: 依赖 JUnit 4 与同主源码包 domain.PlaybackShufflePolicy
[OUTPUT]: 导出 PlaybackShufflePolicyTest（空列表/单条目/越界索引、当前条目位置保留、元素完整性、注入随机源确定性、随机源越界夹取、重复调用与 originalIndexOf 共 12 个用例）
[POS]: domain 层的单元测试。锁定播放队列随机播放洗牌规则与恢复原始顺序时的当前条目定位规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackShufflePolicyTest {
    @Test
    fun emptyList_returnsEmptyCopy() {
        val input = emptyList<Int>()
        val result = PlaybackShufflePolicy.shuffleRemaining(input, currentIndex = 0)
        assertTrue(result.isEmpty())
    }

    @Test
    fun singleItem_returnsCopyWithoutCallingRandomSource() {
        val input = listOf("only")
        val result = PlaybackShufflePolicy.shuffleRemaining(
            items = input,
            currentIndex = 0,
            randomIndex = { error("单条目不应调用随机源") },
        )
        assertEquals(listOf("only"), result)
    }

    @Test
    fun outOfRangeIndex_returnsOriginalCopyWithoutCallingRandomSource() {
        val input = listOf(1, 2, 3)
        listOf(-1, 3, 99).forEach { invalidIndex ->
            val result = PlaybackShufflePolicy.shuffleRemaining(
                items = input,
                currentIndex = invalidIndex,
                randomIndex = { error("越界索引不应调用随机源") },
            )
            assertEquals(input, result)
            assertTrue(result !== input)
        }
    }

    @Test
    fun currentItem_staysAtOriginalIndex() {
        val input = listOf("a", "b", "c", "d", "e")
        listOf(0, 2, 4).forEach { currentIndex ->
            val result = PlaybackShufflePolicy.shuffleRemaining(
                items = input,
                currentIndex = currentIndex,
                randomIndex = { 0 },
            )
            assertEquals(input[currentIndex], result[currentIndex])
        }
    }

    @Test
    fun shuffle_preservesEveryElementExactlyOnce() {
        val input = (1..8).toList()
        var seed = 11L
        val result = PlaybackShufflePolicy.shuffleRemaining(
            items = input,
            currentIndex = 3,
            randomIndex = { bound ->
                seed = (seed * 1_103_515_245L + 12_345L) and 0x7FFFFFFFL
                (seed % bound).toInt()
            },
        )
        assertEquals(input.size, result.size)
        assertEquals(input.toSet(), result.toSet())
        assertEquals(input.groupingBy { it }.eachCount(), result.groupingBy { it }.eachCount())
        assertEquals(4, result[3])
    }

    @Test
    fun duplicateItems_areNotLostOrDuplicated() {
        val input = listOf("x", "y", "x", "z", "y")
        val result = PlaybackShufflePolicy.shuffleRemaining(
            items = input,
            currentIndex = 2,
            randomIndex = { 0 },
        )
        assertEquals("x", result[2])
        assertEquals(input.groupingBy { it }.eachCount(), result.groupingBy { it }.eachCount())
    }

    @Test
    fun deterministic_randomZero_producesExpectedOrder() {
        val result = PlaybackShufflePolicy.shuffleRemaining(
            items = listOf(1, 2, 3, 4),
            currentIndex = 1,
            randomIndex = { 0 },
        )
        assertEquals(listOf(3, 2, 4, 1), result)
    }

    @Test
    fun deterministic_randomLastIndex_keepsOriginalOrder() {
        val input = listOf(1, 2, 3, 4)
        val result = PlaybackShufflePolicy.shuffleRemaining(
            items = input,
            currentIndex = 1,
            randomIndex = { bound -> bound - 1 },
        )
        assertEquals(input, result)
    }

    @Test
    fun randomSourceOutOfRangeValues_areClamped() {
        val input = listOf(1, 2, 3, 4)
        val high = PlaybackShufflePolicy.shuffleRemaining(
            items = input,
            currentIndex = 1,
            randomIndex = { 99 },
        )
        assertEquals(input, high)
        val low = PlaybackShufflePolicy.shuffleRemaining(
            items = input,
            currentIndex = 1,
            randomIndex = { -5 },
        )
        assertEquals(listOf(3, 2, 4, 1), low)
    }

    @Test
    fun repeatedCalls_withSameSource_areIndependentAndDeterministic() {
        val input = listOf(1, 2, 3, 4)
        val first = PlaybackShufflePolicy.shuffleRemaining(input, 1) { 0 }
        val second = PlaybackShufflePolicy.shuffleRemaining(input, 1) { 0 }
        assertEquals(first, second)
        assertEquals(input, input)
    }

    @Test
    fun originalIndexOf_findsCurrentItemOrMinusOne() {
        val original = listOf("a", "b", "c")
        assertEquals(1, PlaybackShufflePolicy.originalIndexOf(original, "b") { it })
        assertEquals(-1, PlaybackShufflePolicy.originalIndexOf(original, "z") { it })
        assertEquals(-1, PlaybackShufflePolicy.originalIndexOf(emptyList<String>(), "a") { it })
    }

    @Test
    fun shuttingDownAfterSwitchingItem_restoresThatItemIndex() {
        val original = listOf(
            Triple(1L, "第一集", "one"),
            Triple(2L, "第二集", "two"),
            Triple(3L, "第三集", "three"),
        )
        val shuffled = PlaybackShufflePolicy.shuffleRemaining(original, currentIndex = 0) { 0 }
        val switchedItem = shuffled[2]
        val restoredIndex = PlaybackShufflePolicy.originalIndexOf(original, switchedItem.first) { it.first }
        assertEquals(1, restoredIndex)
        assertEquals(switchedItem, original[restoredIndex])
    }
}
