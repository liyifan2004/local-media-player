/*
[INPUT]: 依赖 java.util.concurrent.atomic.AtomicReference（纯 Kotlin 数据类快照不可变）
[OUTPUT]: 导出 PlaybackStateSnapshot（isPlaying、hasLoadedMedia）与 PlaybackStateSnapshotStore（record、snapshot、isEngineObserved、noteEngineObserved、resetForTest）
[POS]: data 层的进程内轻量播放状态快照。PlaybackEngine 状态事件触发挂件刷新或挂件/磁贴自身访问播放器时由主线程写入快照；ContinueWatchingWidgetProvider 与 PlaybackTileService 在 engine 未被观测前只读快照判断按钮/磁贴状态，避免冷启动主线程构造 ExoPlayer；观测标记与快照合并为单一原子不可变状态，并发 record/noteEngineObserved/snapshot 始终读到一致快照，进程结束即清空，不持久化跨进程陈旧状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import java.util.concurrent.atomic.AtomicReference

/** 进程内播放快照：当前是否播放中与是否已加载媒体项。 */
data class PlaybackStateSnapshot(
    val isPlaying: Boolean,
    val hasLoadedMedia: Boolean,
)

/**
 * 进程内轻量播放状态存储。读取只触碰原子引用，不构造播放器；
 * [isEngineObserved] 一旦为 true 即表示本进程已访问过应用级播放器，可安全继续访问。
 */
object PlaybackStateSnapshotStore {
    private data class StoreState(
        val engineObserved: Boolean = false,
        val snapshot: PlaybackStateSnapshot? = null,
    )

    private val state = AtomicReference(StoreState())

    /** 原子写入最新快照并标记本进程已观测播放器。 */
    fun record(snapshot: PlaybackStateSnapshot) {
        state.set(StoreState(engineObserved = true, snapshot = snapshot))
    }

    /** 读取最新快照；本进程尚未观测播放器时返回 null。 */
    fun snapshot(): PlaybackStateSnapshot? = state.get().snapshot

    /** 本进程是否已访问过应用级播放器（用于判定访问引擎不会触发冷启动构造）。 */
    fun isEngineObserved(): Boolean = state.get().engineObserved

    /** 标记本进程已访问播放器（尚未拿到状态时使用），保留既有快照。 */
    fun noteEngineObserved() {
        state.updateAndGet { current -> current.copy(engineObserved = true) }
    }

    /** 仅供测试重置进程内状态。 */
    fun resetForTest() {
        state.set(StoreState())
    }
}
