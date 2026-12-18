/*
[INPUT]: 依赖 kotlinx.coroutines（CoroutineDispatcher、CoroutineScope、Dispatchers、SupervisorJob、cancel）；依赖 playback（PlaybackSessionLifecycle、PlaybackQueueCommands、PlaybackQueueCommandHandler）；依赖同包 PlayerSleepTimerCoordinator 与 SleepTimerStorage
[OUTPUT]: 导出 internal PlaybackSessionHolder 单例（acquireSleepTimer(owner, storage, pausePlayback, applyVolumeLevel, restoreVolumeLevel, baseVolumeLevel, restoreDispatcher)、releaseSleepTimer(owner, keepSession)、retainQueueHandler、releaseRetainedQueueHandler、attachBackgroundController、releaseBackgroundController、clearSleepTimerSession 与 resetForTest），多播放页 ViewModel 共享同一睡眠定时协调器实例与唯一倒计时协程，并持有跨页面存活的后台播放结束协调器与队列命令处理器
[POS]: ui/player 的播放会话共享状态持有器。首个 ViewModel 获取时创建唯一 PlayerSleepTimerCoordinator 并只执行一次持久化恢复，后续 ViewModel 直接复用同一实例与 StateFlow；持久化恢复默认经 Dispatchers.IO 异步执行不阻塞主线程；持有者按 owner 引用计数，最后一个注册者释放且 keepSession 为 false 时清除持久化、取消倒计时与作用域并释放后台播放结束协调器，keepSession 为 true 时保留会话供系统回收后台 Activity 后继续后台播放与定时并接管队列命令处理器（retainQueueHandler），使会话存活期间 MediaSession 上一首/下一首仍可切集；PlaybackSessionLifecycle 会话结束广播仅在 activeOwners 为空时清理，仍有活跃 PlayerViewModel 持有者时保留定时与后台协调器；用户退出路径显式调用 clearSleepTimerSession 无条件清理；前台恢复的新 ViewModel 在注册自身处理器前经 releaseRetainedQueueHandler 注销保留的旧处理器避免重复注册；后台播放结束协调器由最近注册的 ViewModel 持有，注册新实例时释放旧监听器。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.playback.PlaybackQueueCommandHandler
import com.liyifan.oneframe.playback.PlaybackQueueCommands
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
    private var backgroundController: PlayerBackgroundPlaybackController? = null
    private var retainedQueueHandler: PlaybackQueueCommandHandler? = null

    private data class SessionSnapshot(
        val coordinator: PlayerSleepTimerCoordinator?,
        val scope: CoroutineScope?,
        val controller: PlayerBackgroundPlaybackController?,
        val queueHandler: PlaybackQueueCommandHandler?,
    )

    init {
        PlaybackSessionLifecycle.addListener { clearSleepTimerSessionIfNoActiveOwners() }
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

    fun releaseSleepTimer(owner: Any, keepSession: Boolean = false) {
        val shouldClear = synchronized(lock) {
            activeOwners.remove(owner)
            !keepSession && activeOwners.isEmpty() && sleepTimerCoordinator != null
        }
        if (shouldClear) clearSleepTimerSession()
    }

    /**
     * 系统回收后台 Activity 后保留队列命令处理器：MediaSession 上一首/下一首继续转发到该处理器，
     * 直到前台恢复时释放或会话真正结束（clearSleepTimerSession / PlaybackSessionLifecycle）才注销。
     */
    fun retainQueueHandler(handler: PlaybackQueueCommandHandler) {
        val previous = synchronized(lock) {
            val old = retainedQueueHandler
            retainedQueueHandler = handler
            old
        }
        if (previous != null && previous !== handler) PlaybackQueueCommands.unregister(previous)
    }

    /** 注销保留的队列命令处理器；传入 handler 时仅当为当前保留实例才注销。 */
    fun releaseRetainedQueueHandler(handler: PlaybackQueueCommandHandler? = null) {
        val target = synchronized(lock) {
            val current = retainedQueueHandler
            if (current != null && (handler == null || current === handler)) {
                retainedQueueHandler = null
                current
            } else {
                null
            }
        }
        if (target != null) PlaybackQueueCommands.unregister(target)
    }

    /** 登记当前播放页的后台播放结束协调器；替换旧实例时立即释放旧监听器避免重复处理播完事件。 */
    fun attachBackgroundController(controller: PlayerBackgroundPlaybackController?) {
        val previous = synchronized(lock) {
            val old = backgroundController
            backgroundController = controller
            old
        }
        if (previous != null && previous !== controller) previous.release()
    }

    /** 仅释放当前登记的协调器；已被替换或已随会话清理的旧实例不重复释放。 */
    fun releaseBackgroundController(controller: PlayerBackgroundPlaybackController?) {
        if (controller == null) return
        val shouldRelease = synchronized(lock) {
            if (backgroundController === controller) {
                backgroundController = null
                true
            } else {
                false
            }
        }
        if (shouldRelease) controller.release()
    }

    /**
     * 播放服务销毁广播的会话结束清理：仍有活跃 ViewModel 持有者时保留共享睡眠定时与后台播放协调器，
     * 避免服务前后台回收清空残留 ViewModel 的定时与播完处理，但会话结束后保留的旧队列处理器已无意义
     * （活跃持有者自有处理器）立即注销；无持有者时释放全部会话资源。
     */
    private fun clearSleepTimerSessionIfNoActiveOwners() {
        var snapshot: SessionSnapshot? = null
        var releasedQueueHandler: PlaybackQueueCommandHandler? = null
        synchronized(lock) {
            if (activeOwners.isNotEmpty()) {
                releasedQueueHandler = retainedQueueHandler
                retainedQueueHandler = null
            } else {
                snapshot = detachSessionLocked()
            }
        }
        snapshot?.let(::releaseSessionSnapshot)
        releasedQueueHandler?.let { PlaybackQueueCommands.unregister(it) }
    }

    /** 用户退出会话路径显式清理：无条件释放定时持久化、倒计时协程与后台播放协调器。 */
    fun clearSleepTimerSession() {
        val snapshot = synchronized(lock) { detachSessionLocked() }
        releaseSessionSnapshot(snapshot)
    }

    private fun detachSessionLocked(): SessionSnapshot {
        val snapshot = SessionSnapshot(
            coordinator = sleepTimerCoordinator,
            scope = sleepTimerScope,
            controller = backgroundController,
            queueHandler = retainedQueueHandler,
        )
        sleepTimerCoordinator = null
        sleepTimerScope = null
        backgroundController = null
        retainedQueueHandler = null
        activeOwners.clear()
        return snapshot
    }

    private fun releaseSessionSnapshot(snapshot: SessionSnapshot) {
        snapshot.coordinator?.clear()
        snapshot.scope?.cancel()
        snapshot.controller?.release()
        snapshot.queueHandler?.let { PlaybackQueueCommands.unregister(it) }
    }

    internal fun resetForTest() {
        clearSleepTimerSession()
    }
}
