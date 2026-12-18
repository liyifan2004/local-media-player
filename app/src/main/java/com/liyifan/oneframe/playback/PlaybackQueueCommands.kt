/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库与 java.util.concurrent.CopyOnWriteArrayList
[OUTPUT]: 导出 PlaybackQueueCommands 单例（register/unregister 队列命令处理器，多处理器按注册顺序后进先出生效，addListener/removeListener 命令可用性变化监听，notifyChanged 显式广播可用性变化，goNext/goPrevious/canGoNext/canGoPrevious 转发当前播放会话队列）与 PlaybackQueueCommandHandler 接口
[POS]: playback 层的队列命令桥。PlaybackService 的 MediaSession 回调（系统/蓝牙/通知上一首下一首）经此转发到随 PlayerViewModel 存活或经 PlaybackSessionHolder 保留的队列处理器，离开播放页或系统回收后台页面仍可后台切集；多个播放页实例共存时最近注册者生效，旧实例注销后回退到先前实例；监听器让服务在处理器注册/可用性变化时动态刷新 MediaSession 上一首/下一首命令；未注册处理器时全部调用安全返回 false，不持有界面引用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import java.util.concurrent.CopyOnWriteArrayList

/** 播放页队列命令处理器；由 PlayerViewModel 随生命周期注册与注销，系统回收后台页面保留会话时经 PlaybackSessionHolder 保留至会话结束或前台恢复。 */
interface PlaybackQueueCommandHandler {
    fun canGoNext(): Boolean

    fun canGoPrevious(): Boolean

    fun goNext(): Boolean

    fun goPrevious(): Boolean
}

object PlaybackQueueCommands {
    private val handlers = CopyOnWriteArrayList<PlaybackQueueCommandHandler>()
    private val listeners = CopyOnWriteArrayList<() -> Unit>()

    private val currentHandler: PlaybackQueueCommandHandler?
        get() = handlers.lastOrNull()

    fun register(newHandler: PlaybackQueueCommandHandler) {
        synchronized(this) {
            handlers.remove(newHandler)
            handlers.add(newHandler)
        }
        notifyListeners()
    }

    fun unregister(expected: PlaybackQueueCommandHandler) {
        val removed = synchronized(this) { handlers.remove(expected) }
        if (removed) notifyListeners()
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

    fun canGoNext(): Boolean = currentHandler?.canGoNext() == true

    fun canGoPrevious(): Boolean = currentHandler?.canGoPrevious() == true

    fun goNext(): Boolean = currentHandler?.goNext() == true

    fun goPrevious(): Boolean = currentHandler?.goPrevious() == true

    internal fun clearForTest() {
        handlers.clear()
        listeners.clear()
    }
}
