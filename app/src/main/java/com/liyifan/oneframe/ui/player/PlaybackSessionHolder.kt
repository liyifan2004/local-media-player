/*
[INPUT]: 依赖 kotlinx.coroutines（CoroutineDispatcher、CoroutineScope、Dispatchers、SupervisorJob、cancel）；依赖 playback.PlaybackSessionLifecycle；依赖同包 PlayerSleepTimerCoordinator 与 SleepTimerStorage
[OUTPUT]: 导出 internal PlaybackSessionHolder 单例（acquireSleepTimer(owner, storage, pausePlayback, applyVolumeLevel, restoreVolumeLevel, baseVolumeLevel, restoreDispatcher)、releaseSleepTimer(owner)、clearSleepTimerSession 与 resetForTest），多播放页 ViewModel 共享同一睡眠定时协调器实例与唯一倒计时协程
[POS]: ui/player 的播放会话共享状态持有器。首个 ViewModel 获取时创建唯一 PlayerSleepTimerCoordinator 并只执行一次持久化恢复，后续 ViewModel 直接复用同一实例与 StateFlow；持久化恢复默认经 Dispatchers.IO 异步执行不阻塞主线程；持有者按 owner 引用计数，最后一个注册者释放或 PlaybackService 会话结束广播时清除持久化、取消倒计时与作用域，避免旧任务残留与退出后定时复活。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.playback.PlaybackSessionLifecycle
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

internal object PlaybackSessionHolder {
    private val lock = Any()
    private val activeOwners = mutableSetOf<Any>()
    private var sleepTimerScope: CoroutineScope? = null
    private var sleepTimerCoordinator: PlayerSleepTimerCoordinator? = null

    init {
        PlaybackSessionLifecycle.addListener { clearSleepTimerSession() }
    }

    fun acquireSleepTimer(
        owner: Any,
        storage: SleepTimerStorage,
        pausePlayback: () -> Unit = {},
        applyVolumeLevel: (Float) -> Unit = {},
        restoreVolumeLevel: () -> Unit = {},
        baseVolumeLevel: () -> Float = { 1f },
        restoreDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): PlayerSleepTimerCoordinator = synchronized(lock) {
        activeOwners.add(owner)
        val existing = sleepTimerCoordinator
        if (existing != null) {
            existing
        } else {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            val created = PlayerSleepTimerCoordinator(
                storage = storage,
                scope = scope,
                pausePlayback = pausePlayback,
                applyVolumeLevel = applyVolumeLevel,
                restoreVolumeLevel = restoreVolumeLevel,
                baseVolumeLevel = baseVolumeLevel,
                restoreDispatcher = restoreDispatcher,
            )
            sleepTimerScope = scope
            sleepTimerCoordinator = created
            created
        }
    }

    fun releaseSleepTimer(owner: Any) {
        val shouldClear = synchronized(lock) {
            activeOwners.remove(owner)
            activeOwners.isEmpty() && sleepTimerCoordinator != null
        }
        if (shouldClear) clearSleepTimerSession()
    }

    fun clearSleepTimerSession() {
        val snapshot = synchronized(lock) {
            val currentCoordinator = sleepTimerCoordinator
            val currentScope = sleepTimerScope
            sleepTimerCoordinator = null
            sleepTimerScope = null
            activeOwners.clear()
            currentCoordinator to currentScope
        }
        snapshot.first?.clear()
        snapshot.second?.cancel()
    }

    internal fun resetForTest() {
        clearSleepTimerSession()
    }
}
