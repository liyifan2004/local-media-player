/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库与 java.util.concurrent.CopyOnWriteArrayList
[OUTPUT]: 导出 PlaybackSessionLifecycle 单例（addListener/removeListener/notifySessionStopped 与 internal clearForTest）
[POS]: playback 层的播放会话结束广播边界。PlaybackService.onDestroy 在停止播放会话时经此通知已注册监听者（如 ui/player 的共享睡眠定时持有器）清除持久化并取消后台任务；无监听者时安全空转，监听者异常经 runCatching 隔离。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import java.util.concurrent.CopyOnWriteArrayList

object PlaybackSessionLifecycle {
    private val listeners = CopyOnWriteArrayList<() -> Unit>()

    fun addListener(listener: () -> Unit) {
        listeners.addIfAbsent(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    fun notifySessionStopped() {
        listeners.forEach { listener ->
            runCatching { listener() }
        }
    }

    internal fun clearForTest() {
        listeners.clear()
    }
}
