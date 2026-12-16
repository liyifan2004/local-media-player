/*
[INPUT]: 依赖 domain.MediaType、Kotlin 标准库
[OUTPUT]: 导出 EXTERNAL_MEDIA_ID、MAX_EXTERNAL_MEDIA_ITEMS、ExternalMediaItem（uri、title、mediaType）、ExternalMediaRequest（items、startIndex 与单条目兼容构造）、externalMediaItemId、isExternalMediaId 与 ExternalMediaHandoff 单例（set、consume、clear）
[POS]: ui/player 的跨页面一次性外部媒体交接。首页网络媒体对话框写单条目请求，AppNavHost 系统 ACTION_VIEW/ACTION_SEND/ACTION_SEND_MULTIPLE 入口写按顺序排列的多条目请求；PlayerViewModel 初始化时同步消费一次并立即清空，按 externalMediaItemId 为每个条目分配唯一负值临时 id。进程重建或 ViewModel 重建后交接为空，页面展示外部地址失效错误。所有访问经对象锁串行化，set 截断超长队列并夹取 startIndex。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.MediaType

/** 外部媒体首项在播放页使用的哨兵 id：数据库自增主键不会产生负值。 */
const val EXTERNAL_MEDIA_ID: Long = -1L

/** 单个外部媒体队列允许的最大条目数，防止分享大量文件时构造超大播放队列。 */
const val MAX_EXTERNAL_MEDIA_ITEMS: Int = 200

/** 第 index 个外部条目的唯一临时 id：0 为 -1，1 为 -2，依次递减。 */
fun externalMediaItemId(index: Int): Long = EXTERNAL_MEDIA_ID - index.toLong()

/** 判断媒体 id 是否属于外部媒体队列条目（全部为负值）。 */
fun isExternalMediaId(id: Long): Boolean = id < 0L

data class ExternalMediaItem(
    val uri: String,
    val title: String,
    val mediaType: MediaType,
)

data class ExternalMediaRequest(
    val items: List<ExternalMediaItem>,
    val startIndex: Int = 0,
) {
    /** 单条目构造：兼容网络媒体直链与既有单元测试。 */
    constructor(uri: String, title: String, mediaType: MediaType) : this(
        items = listOf(ExternalMediaItem(uri = uri, title = title, mediaType = mediaType)),
        startIndex = 0,
    )
}

object ExternalMediaHandoff {
    private var pending: ExternalMediaRequest? = null

    /** 写入一次性请求；空列表视为无效并清空待消费项，超长列表截断且夹取 startIndex。 */
    @Synchronized
    fun set(request: ExternalMediaRequest) {
        val items = request.items.take(MAX_EXTERNAL_MEDIA_ITEMS)
        pending = if (items.isEmpty()) {
            null
        } else {
            request.copy(
                items = items,
                startIndex = request.startIndex.coerceIn(0, items.lastIndex),
            )
        }
    }

    @Synchronized
    fun consume(): ExternalMediaRequest? {
        val current = pending
        pending = null
        return current
    }

    @Synchronized
    fun clear() {
        pending = null
    }
}
