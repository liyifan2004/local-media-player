/*
[INPUT]: 依赖 Kotlin 标准库 kotlin.random.Random
[OUTPUT]: 导出 PlaybackShufflePolicy（shuffleRemaining、originalIndexOf）
[POS]: domain 层的播放队列洗牌纯规则。PlayerViewModel 在开启随机播放时对当前播放队列保留当前条目原索引位置、对其余条目执行 Fisher-Yates 洗牌；关闭随机播放时用 originalIndexOf 按条目 id 在原始队列中定位当前条目下标。无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import kotlin.random.Random

object PlaybackShufflePolicy {
    /**
     * 洗牌除当前条目外的其余条目并保持当前条目位于原索引位置。
     * randomIndex(bound) 必须返回 [0, bound) 的整数（越界值夹取到合法范围），默认使用 Random.Default。
     * 空列表、单条目列表或 currentIndex 越界时返回原列表的副本且不调用随机源。
     * 返回新列表，不修改入参，不丢失或重复任何条目。
     */
    fun <T> shuffleRemaining(
        items: List<T>,
        currentIndex: Int,
        randomIndex: (bound: Int) -> Int = { bound -> Random.nextInt(bound) },
    ): List<T> {
        if (items.size <= 1 || currentIndex !in items.indices) return items.toList()
        val others = ArrayList<T>(items.size - 1)
        items.forEachIndexed { index, item ->
            if (index != currentIndex) others += item
        }
        for (index in others.lastIndex downTo 1) {
            val swapIndex = randomIndex(index + 1).coerceIn(0, index)
            val current = others[index]
            others[index] = others[swapIndex]
            others[swapIndex] = current
        }
        val result = ArrayList<T>(items.size)
        var otherIndex = 0
        for (index in items.indices) {
            if (index == currentIndex) {
                result += items[index]
            } else {
                result += others[otherIndex]
                otherIndex++
            }
        }
        return result
    }

    /**
     * 在原始队列中按条目 id 查找当前条目下标；不存在时返回 -1。
     */
    fun <T, K> originalIndexOf(
        originalItems: List<T>,
        currentItemId: K,
        idOf: (T) -> K,
    ): Int = originalItems.indexOfFirst { idOf(it) == currentItemId }
}
