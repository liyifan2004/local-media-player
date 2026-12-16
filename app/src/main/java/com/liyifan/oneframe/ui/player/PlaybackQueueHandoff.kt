/*
[INPUT]: 不依赖其他模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 PlaybackQueueHandoff 单例（PendingQueue、set、consume、clear）
[POS]: ui/player 的跨页面一次性播放队列交接。FolderRoute 在「播放全部」或「随机播放」时写入本次队列 id 顺序，导航到 player/{mediaId} 后由 PlayerViewModel 初始化时同步消费一次并立即清空；单条点击播放前清空旧队列，避免残留队列影响其他入口。队列只保存 id，不持有 MediaItemEntity，消费后无内存驻留；进程重建或 ViewModel 重建后交接为空，自动回退兄弟队列。所有访问经对象锁串行化。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

object PlaybackQueueHandoff {
    /** 待消费队列：mediaIds 按期望播放顺序排列，首项为默认起始媒体；initialMediaId 为可选显式起始媒体。 */
    data class PendingQueue(
        val mediaIds: List<Long>,
        val initialMediaId: Long? = null,
    )

    private var pending: PendingQueue? = null

    /** 写入一次性队列并覆盖旧值；空列表等价于清空。 */
    @Synchronized
    fun set(mediaIds: List<Long>, initialMediaId: Long? = null) {
        pending = if (mediaIds.isEmpty()) {
            null
        } else {
            PendingQueue(mediaIds = mediaIds.toList(), initialMediaId = initialMediaId)
        }
    }

    /** 取出待消费队列并立即清空；无队列返回 null。 */
    @Synchronized
    fun consume(): PendingQueue? {
        val current = pending
        pending = null
        return current
    }

    /** 清空待消费队列。 */
    @Synchronized
    fun clear() {
        pending = null
    }
}
