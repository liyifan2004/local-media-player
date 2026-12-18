/*
[INPUT]: 依赖 android.os.SystemClock；依赖 Kotlin 标准库；依赖 domain（SleepTimerOption、SleepTimerPolicy、SleepTimerState）；依赖同包 SleepTimerStorage、NoOpSleepTimerStorage、SleepTimerPersistence；依赖 util.AppLog；依赖 kotlinx.coroutines（CoroutineDispatcher、CoroutineScope、Dispatchers、Job、delay、isActive、launch、withContext）
[OUTPUT]: 导出 PlayerSleepTimerCoordinator（state/remainingText/finishedRevision 状态流、applyTimerState/clear/restoreFromStorageIfNeeded、isEndOfCurrent/consumeEndOfCurrentStop、到期渐弱并暂停与清理持久化）、SleepTimerRestoreOutcome 与纯函数 resolveSleepTimerRestore
[POS]: ui/player 的睡眠定时后台协调器。由 PlayerViewModel 构造并随 ViewModel 存活，不依赖播放页组合；持久化恢复协程直接在注入的 restoreDispatcher（默认 Dispatchers.IO）上运行并异步 load，首帧先使用安全空定时状态，用户写入定时后以代际丢弃过期恢复结果；离开播放页到设置/目录或配置重建后倒计时与到期暂停仍持续生效，播放结束时按 END_OF_CURRENT 消费并阻止后台自动连播。纯恢复解析 resolveSleepTimerRestore 与时钟/播放回调可注入，供 JVM 单测验证。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.os.SystemClock
import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 睡眠定时持久化恢复解析结果：无需处理、无效需清理，或恢复出的定时状态与剩余文案。 */
internal sealed interface SleepTimerRestoreOutcome {
    data object None : SleepTimerRestoreOutcome
    data object Invalid : SleepTimerRestoreOutcome
    data class Restore(
        val state: SleepTimerState,
        val remainingText: String?,
    ) : SleepTimerRestoreOutcome
}

/** 解析持久化定时记录：仅有效的 wall 截止或「播完当前停止」可恢复，过期、损坏或缺失截止返回无效。 */
internal fun resolveSleepTimerRestore(
    stored: StoredSleepTimer?,
    nowElapsedRealtimeMs: Long,
    nowWallMs: Long,
): SleepTimerRestoreOutcome {
    if (stored == null) return SleepTimerRestoreOutcome.None
    val restoredOption = stored.optionKey?.let { key ->
        SleepTimerOption.entries.firstOrNull { it.name == key }
    }
    if (restoredOption == null && stored.wallDeadlineMs == null) {
        return SleepTimerRestoreOutcome.Invalid
    }
    if (stored.wallDeadlineMs != null) {
        val restoredDeadline = SleepTimerPersistence.elapsedDeadlineFromWall(
            wallDeadlineMs = stored.wallDeadlineMs,
            nowElapsedRealtimeMs = nowElapsedRealtimeMs,
            nowWallMs = nowWallMs,
        )
        if (restoredDeadline == null || restoredOption == null) {
            return SleepTimerRestoreOutcome.Invalid
        }
        return SleepTimerRestoreOutcome.Restore(
            state = SleepTimerState(
                option = restoredOption,
                deadlineElapsedRealtimeMs = restoredDeadline,
                customMinutes = stored.customMinutes,
            ),
            remainingText = SleepTimerPolicy.formatRemaining(
                (restoredDeadline - nowElapsedRealtimeMs).coerceAtLeast(0L),
            ),
        )
    }
    if (restoredOption == SleepTimerOption.END_OF_CURRENT) {
        return SleepTimerRestoreOutcome.Restore(
            state = SleepTimerState(
                option = restoredOption,
                deadlineElapsedRealtimeMs = null,
                customMinutes = stored.customMinutes,
            ),
            remainingText = null,
        )
    }
    // 只有「播完当前停止」允许无截止时间；其余缺失截止时间的残留记录直接清理。
    return SleepTimerRestoreOutcome.Invalid
}

class PlayerSleepTimerCoordinator(
    private val storage: SleepTimerStorage = NoOpSleepTimerStorage,
    private val scope: CoroutineScope,
    private val pausePlayback: () -> Unit = {},
    private val applyVolumeLevel: (Float) -> Unit = {},
    private val restoreVolumeLevel: () -> Unit = {},
    private val baseVolumeLevel: () -> Float = { 1f },
    private val nowElapsedRealtime: () -> Long = { runCatching { SystemClock.elapsedRealtime() }.getOrDefault(System.nanoTime() / 1_000_000L) },
    private val nowWall: () -> Long = System::currentTimeMillis,
    private val restoreDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    private val _remainingText = MutableStateFlow<String?>(null)
    val remainingText: StateFlow<String?> = _remainingText.asStateFlow()

    private val _finishedRevision = MutableStateFlow(0)
    val finishedRevision: StateFlow<Int> = _finishedRevision.asStateFlow()

    private var countdownJob: Job? = null
    private var restoreEpoch: Int = 0

    init {
        restoreFromStorageIfNeeded()
    }

    /** 写入计时器选项、剩余文案与 wall-clock 持久化，并立即重启倒计时协程。 */
    fun applyTimerState(
        newState: SleepTimerState,
        remainingLabel: String?,
        nowElapsedRealtimeMs: Long = nowElapsedRealtime(),
        nowWallMs: Long = nowWall(),
    ) {
        if (newState.option == null) {
            clear()
            return
        }
        restoreEpoch++
        _state.value = newState
        _remainingText.value = remainingLabel ?: newState.deadlineElapsedRealtimeMs?.let { deadline ->
            SleepTimerPolicy.formatRemaining((deadline - nowElapsedRealtimeMs).coerceAtLeast(0L))
        }
        val wallDeadlineMs = newState.deadlineElapsedRealtimeMs?.let { deadline ->
            SleepTimerPersistence.wallDeadlineFromElapsed(
                deadlineElapsedRealtimeMs = deadline,
                nowElapsedRealtimeMs = nowElapsedRealtimeMs,
                nowWallMs = nowWallMs,
            )
        }
        storage.save(
            optionKey = newState.option.name,
            wallDeadlineMs = wallDeadlineMs,
            customMinutes = newState.customMinutes,
        )
        restartCountdown()
    }

    /**
     * 进程重建或重启后异步从持久化 wall-clock 截止时间恢复定时：load 在 restoreDispatcher 执行，
     * 不阻塞首帧；加载期间保持无定时安全默认，期间用户写入定时则丢弃过期恢复结果。
     */
    fun restoreFromStorageIfNeeded(
        nowElapsedRealtimeMs: Long = nowElapsedRealtime(),
        nowWallMs: Long = nowWall(),
    ) {
        if (_state.value.isActive) return
        val epoch = restoreEpoch
        // 恢复协程直接在 restoreDispatcher 上运行：读取与状态写回都不经过作用域主调度器，
        // 避免作用域在后台线程恢复时被已失效的主调度器拦截。
        scope.launch(restoreDispatcher) {
            val outcome = withContext(restoreDispatcher) {
                val stored = runCatching { storage.load() }
                    .onFailure { AppLog.w(TAG, "读取睡眠定时记录失败", it) }
                    .getOrNull()
                val resolved = resolveSleepTimerRestore(stored, nowElapsedRealtimeMs, nowWallMs)
                if (resolved is SleepTimerRestoreOutcome.Invalid) {
                    runCatching { storage.clear() }
                        .onFailure { AppLog.w(TAG, "清理无效睡眠定时记录失败", it) }
                }
                resolved
            }
            if (epoch != restoreEpoch || _state.value.isActive) return@launch
            when (outcome) {
                SleepTimerRestoreOutcome.None,
                SleepTimerRestoreOutcome.Invalid,
                -> Unit

                is SleepTimerRestoreOutcome.Restore -> {
                    _state.value = outcome.state
                    _remainingText.value = outcome.remainingText
                    if (outcome.state.deadlineElapsedRealtimeMs != null) {
                        restartCountdown()
                    }
                }
            }
        }
    }

    fun isEndOfCurrent(): Boolean = SleepTimerPolicy.isEndOfCurrent(_state.value)

    /** 播放结束时消费 END_OF_CURRENT：命中则清除定时并返回 true，供调用方阻止自动连播。 */
    fun consumeEndOfCurrentStop(): Boolean {
        if (!isEndOfCurrent()) return false
        clear()
        return true
    }

    fun clear() {
        restoreEpoch++
        countdownJob?.cancel()
        countdownJob = null
        _state.value = SleepTimerState()
        _remainingText.value = null
        storage.clear()
    }

    private fun restartCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        val deadline = _state.value.deadlineElapsedRealtimeMs
        if (deadline == null) {
            _remainingText.value = null
            return
        }
        countdownJob = scope.launch {
            var fadeStarted = false
            try {
                while (isActive) {
                    val remaining = (deadline - nowElapsedRealtime()).coerceAtLeast(0L)
                    if (remaining <= 0L) {
                        fadeStarted = true
                        val fadeStartMs = nowElapsedRealtime()
                        while (isActive) {
                            val elapsedInFadeMs = nowElapsedRealtime() - fadeStartMs
                            applyVolumeLevel(
                                baseVolumeLevel() * SleepTimerPolicy.fadeVolumeFactor(elapsedInFadeMs),
                            )
                            if (SleepTimerPolicy.shouldPauseAfterFade(elapsedInFadeMs)) break
                            delay(SleepTimerPolicy.FADE_STEP_INTERVAL_MS)
                        }
                        if (isActive) {
                            pausePlayback()
                            _state.value = SleepTimerState()
                            _remainingText.value = null
                            storage.clear()
                            _finishedRevision.value = _finishedRevision.value + 1
                        }
                        break
                    }
                    val text = SleepTimerPolicy.formatRemaining(remaining)
                    if (_remainingText.value != text) {
                        _remainingText.value = text
                    }
                    delay(((remaining - 1L) % 1_000L + 1L).coerceAtLeast(1L))
                }
            } finally {
                // 正常暂停、用户关闭定时与协程取消统一经 finally 恢复音量一次。
                if (fadeStarted) restoreVolumeLevel()
            }
        }
    }

    private companion object {
        const val TAG = "PlayerSleepTimerCoordinator"
    }
}
