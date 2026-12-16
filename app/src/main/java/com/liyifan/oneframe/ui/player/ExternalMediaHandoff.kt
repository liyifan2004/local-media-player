/*
[INPUT]: 依赖 domain.MediaType、Kotlin 标准库
[OUTPUT]: 导出 EXTERNAL_MEDIA_ID、ExternalMediaRequest（uri、title、mediaType）与 ExternalMediaHandoff 单例（set、consume、clear）
[POS]: ui/player 的跨页面一次性外部媒体交接。首页网络媒体对话框与 AppNavHost 系统 ACTION_VIEW/ACTION_SEND 入口在导航到 player/{mediaId} 前写入本次请求，PlayerViewModel 初始化时同步消费一次并立即清空；进程重建或 ViewModel 重建后交接为空，页面展示外部地址失效错误。所有访问经对象锁串行化。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.MediaType

/** 外部媒体在播放页使用的哨兵 id：数据库自增主键不会产生负值。 */
const val EXTERNAL_MEDIA_ID: Long = -1L

data class ExternalMediaRequest(
    val uri: String,
    val title: String,
    val mediaType: MediaType,
)

object ExternalMediaHandoff {
    private var pending: ExternalMediaRequest? = null

    @Synchronized
    fun set(request: ExternalMediaRequest) {
        pending = request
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
