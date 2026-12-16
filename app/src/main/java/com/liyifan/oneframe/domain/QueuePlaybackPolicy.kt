/*
[INPUT]: 依赖 Kotlin 标准库 kotlin.random.Random
[OUTPUT]: 导出 QueuePlaybackPolicy（buildPlayOrder、resolveInitialMediaId、initialIndexOf）
[POS]: domain 层的目录可见列表播放计划纯规则。FolderRoute 用 buildPlayOrder 把当前可见媒体 id 归一为顺序或 Fisher-Yates 洗牌后的播放队列并交给播放页；PlayerViewModel 用 resolveInitialMediaId 与 initialIndexOf 在与交接队列不一致时回退兄弟队列。洗牌后的列表顺序即播放顺序，首项即起始媒体。无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import kotlin.random.Random

object QueuePlaybackPolicy {
    /**
     * 构建目录可见列表的播放顺序：过滤非正 id 并去重（保留首次出现），保持稳定。
     * shuffle = false 返回原顺序；shuffle = true 执行 Fisher-Yates 洗牌，randomIndex(bound) 必须返回 [0, bound) 的整数（越界值会被夹取到合法范围），默认使用 Random.Default。
     * 空输入或仅含非法 id 返回空列表；单元素列表直接返回，不调用 randomIndex。
     */
    fun buildPlayOrder(
        mediaIds: List<Long>,
        shuffle: Boolean,
        randomIndex: (bound: Int) -> Int = { bound -> Random.nextInt(bound) },
    ): List<Long> {
        val distinctIds = mediaIds.filter { id -> id > 0L }.distinct()
        if (!shuffle || distinctIds.size <= 1) return distinctIds
        val order = distinctIds.toMutableList()
        for (index in order.lastIndex downTo 1) {
            val swapIndex = randomIndex(index + 1).coerceIn(0, index)
            val current = order[index]
            order[index] = order[swapIndex]
            order[swapIndex] = current
        }
        return order
    }

    /**
     * 解析队列起始媒体 id：优先当前路由请求的 mediaId，其次调度方指定的 initialMediaId；两者都不在队列中或队列为空时返回 null。
     * 洗牌队列的调用方直接把队列首项作为路由 mediaId，故不依赖 initialMediaId。
     */
    fun resolveInitialMediaId(
        playOrder: List<Long>,
        requestedMediaId: Long?,
        initialMediaId: Long? = null,
    ): Long? {
        if (playOrder.isEmpty()) return null
        if (requestedMediaId != null && requestedMediaId in playOrder) return requestedMediaId
        if (initialMediaId != null && initialMediaId in playOrder) return initialMediaId
        return null
    }

    /** 返回媒体 id 在播放顺序中的下标；不存在返回 -1。 */
    fun initialIndexOf(playOrder: List<Long>, mediaId: Long): Int =
        playOrder.indexOf(mediaId)
}
