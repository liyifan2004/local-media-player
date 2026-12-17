/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库与 java.util.concurrent.CopyOnWriteArrayList
[OUTPUT]: 导出 PlaybackQueueCommands 单例（register/unregister 队列命令处理器，addListener/removeListener 命令可用性变化监听，notifyChanged 显式广播可用性变化，goNext/goPrevious/canGoNext/canGoPrevious 转发当前播放会话队列）与 PlaybackQueueCommandHandler 接口
[POS]: playback 层的队列命令桥。PlaybackService 的 MediaSession 回调（系统/蓝牙/通知上一首下一首）经此转发到前台播放页持有的 PlayerViewModel 队列；监听器让服务在处理器注册/可用性变化时动态刷新 MediaSession 上一首/下一首命令；未注册处理器时全部调用安全返回 false，不持有界面引用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import java.util.concurrent.CopyOnWriteArrayList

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
    private val listeners = CopyOnWriteArrayList<() -> Unit>()

    fun register(newHandler: PlaybackQueueCommandHandler) {
        synchronized(this) { handler = newHandler }
        notifyListeners()
    }

    fun unregister(expected: PlaybackQueueCommandHandler) {
        val cleared = synchronized(this) {
            if (handler === expected) {
                handler = null
                true
            } else {
                false
            }
        }
        if (cleared) notifyListeners()
    }

    fun addListener(listener: () -> Unit) {
        listeners.addIfAbsent(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    /** 队列可上一首/下一首状态变化时通知监听者刷新 MediaSession 可用命令。 */
    fun notifyChanged() {
        notifyListeners()
    }

    private fun notifyListeners() {
        listeners.forEach { listener ->
            runCatching { listener() }
        }
    }

    fun canGoNext(): Boolean = handler?.canGoNext() == true

    fun canGoPrevious(): Boolean = handler?.canGoPrevious() == true

    fun goNext(): Boolean = handler?.goNext() == true

    fun goPrevious(): Boolean = handler?.goPrevious() == true

    internal fun clearForTest() {
        handler = null
        listeners.clear()
    }
}
