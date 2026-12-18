/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库与 java.util.concurrent.atomic.AtomicBoolean
[OUTPUT]: 导出 internal 纯规则 shouldPauseOnActivityStop(backgroundPlayback, isInPictureInPicture, isChangingConfigurations, isAppInitiatedActivityLaunch = false) 与 AppInitiatedActivityLaunchState（mark/clear/isMarked）
[POS]: playback 层的后台暂停判定规则与应用内主动启动外部 Activity 抑制状态。PlaybackEngine 的 ActivityLifecycleCallbacks 在 onActivityStopped 读取 AppInitiatedActivityLaunchState.isMarked() 传入 shouldPauseOnActivityStop 决定是否暂停播放；配置重建、画中画与应用内主动启动外部 Activity 抑制期间不暂停，backgroundPlayback 开启时不暂停。PipModeState 的 mark/clear 同步写入该状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import java.util.concurrent.atomic.AtomicBoolean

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

/** 应用内主动启动外部 Activity（字幕/歌词选择、录屏授权、分享等）期间的全局抑制状态，供 PiP 与后台暂停共用。 */
internal object AppInitiatedActivityLaunchState {
    private val marked = AtomicBoolean(false)

    fun mark() {
        marked.set(true)
    }

    fun clear() {
        marked.set(false)
    }

    fun isMarked(): Boolean = marked.get()
}
