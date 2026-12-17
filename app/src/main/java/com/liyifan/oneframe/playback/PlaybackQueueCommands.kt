/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库
[OUTPUT]: 导出 PlaybackQueueCommands 单例（register/unregister 队列命令处理器，goNext/goPrevious/canGoNext/canGoPrevious 转发当前播放会话队列）与 PlaybackQueueCommandHandler 接口
[POS]: playback 层的队列命令桥。PlaybackService 的 MediaSession 回调（系统/蓝牙/通知上一首下一首）经此转发到前台播放页持有的 PlayerViewModel 队列；未注册处理器时全部调用安全返回 false，不持有界面引用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

/** 播放页队列命令处理器；由 PlayerScreen 在组合生命周期内注册。 */
interface PlaybackQueueCommandHandler {
    fun canGoNext(): Boolean

    fun canGoPrevious(): Boolean

    fun goNext(): Boolean

    fun goPrevious(): Boolean
}

object PlaybackQueueCommands {
    @Volatile
    private var handler: PlaybackQueueCommandHandler? = null

    @Synchronized
    fun register(newHandler: PlaybackQueueCommandHandler) {
        handler = newHandler
    }

    @Synchronized
    fun unregister(expected: PlaybackQueueCommandHandler) {
        if (handler === expected) {
            handler = null
        }
    }

    fun canGoNext(): Boolean = handler?.canGoNext() == true

    fun canGoPrevious(): Boolean = handler?.canGoPrevious() == true

    fun goNext(): Boolean = handler?.goNext() == true

    fun goPrevious(): Boolean = handler?.goPrevious() == true

    internal fun clearForTest() {
        handler = null
    }
}
