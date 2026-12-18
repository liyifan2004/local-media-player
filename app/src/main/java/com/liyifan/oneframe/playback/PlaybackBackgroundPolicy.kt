/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库与 java.util.concurrent.atomic.AtomicLong
[OUTPUT]: 导出 internal 纯规则 shouldPauseOnActivityStop(backgroundPlayback, isInPictureInPicture, isChangingConfigurations, isAppInitiatedActivityLaunch = false) 与 AppInitiatedActivityLaunchState（PAUSE_SUPPRESSION_WINDOW_MS、mark(suppressPause, nowMs)/clear/isMarked/isMarkedForPauseSuppression/consumeForPauseSuppression）
[POS]: playback 层的后台暂停判定规则与应用内主动启动外部 Activity 抑制状态。PlaybackEngine 的 ActivityLifecycleCallbacks 在 onActivityStopped 经 consumeForPauseSuppression 读取短窗口内的暂停抑制并一次性消费后传入 shouldPauseOnActivityStop；配置重建、画中画与应用内主动启动结果型外部 Activity（文档选择器/权限授权）短窗口内不暂停，backgroundPlayback 开启时不暂停；单向启动（分享/外部打开/浏览器/系统设置）标记仅抑制自动画中画不抑制暂停，标记过期或消费后自动失效避免长期残留。PipModeState 的 mark/clear 同步写入该状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import java.util.concurrent.atomic.AtomicLong

/** Activity 真正退到后台时是否应暂停播放：关闭后台播放、非画中画、非配置重建且非应用内主动启动外部 Activity。 */
internal fun shouldPauseOnActivityStop(
    backgroundPlayback: Boolean,
    isInPictureInPicture: Boolean,
    isChangingConfigurations: Boolean,
    isAppInitiatedActivityLaunch: Boolean = false,
): Boolean = !backgroundPlayback &&
    !isInPictureInPicture &&
    !isChangingConfigurations &&
    !isAppInitiatedActivityLaunch

/**
 * 应用内主动启动外部 Activity 的全局抑制状态，供 PiP 与后台暂停共用：
 * - mark(suppressPause = true) 用于文档选择器/权限授权等结果型启动，短窗口内抑制一次后台暂停；
 * - mark(suppressPause = false) 用于分享/外部打开/浏览器/系统设置等单向启动，仅抑制 PiP 不抑制暂停；
 * - 暂停抑制带时间戳并在 onStop 消费一次，过期后自动失效，避免一次外部跳转长期导致后台播放不暂停。
 */
internal object AppInitiatedActivityLaunchState {
    const val PAUSE_SUPPRESSION_WINDOW_MS: Long = 3_000L
    private const val NO_MARK: Long = Long.MIN_VALUE
    private val markedAtMs = AtomicLong(NO_MARK)
    private val pauseSuppressionMarkedAtMs = AtomicLong(NO_MARK)

    fun mark(
        suppressPause: Boolean = true,
        nowMs: Long = monotonicNowMs(),
    ) {
        markedAtMs.set(nowMs)
        pauseSuppressionMarkedAtMs.set(if (suppressPause) nowMs else NO_MARK)
    }

    fun clear() {
        markedAtMs.set(NO_MARK)
        pauseSuppressionMarkedAtMs.set(NO_MARK)
    }

    fun isMarked(): Boolean = markedAtMs.get() != NO_MARK

    /** 暂停抑制仅在标记后的短窗口内有效；超时、已清除或单向启动返回 false。 */
    fun isMarkedForPauseSuppression(
        windowMs: Long = PAUSE_SUPPRESSION_WINDOW_MS,
        nowMs: Long = monotonicNowMs(),
    ): Boolean {
        val markedAt = pauseSuppressionMarkedAtMs.get()
        if (markedAt == NO_MARK || windowMs <= 0L) return false
        val elapsed = nowMs - markedAt
        return elapsed in 0 until windowMs
    }

    /** 单次消费暂停抑制：窗口内首次后台 STOP 返回 true 并清除，后续后台 STOP 恢复正常暂停。 */
    fun consumeForPauseSuppression(
        windowMs: Long = PAUSE_SUPPRESSION_WINDOW_MS,
        nowMs: Long = monotonicNowMs(),
    ): Boolean {
        val markedAt = pauseSuppressionMarkedAtMs.getAndSet(NO_MARK)
        if (markedAt == NO_MARK || windowMs <= 0L) return false
        val elapsed = nowMs - markedAt
        return elapsed in 0 until windowMs
    }

    private fun monotonicNowMs(): Long = System.nanoTime() / 1_000_000L
}
