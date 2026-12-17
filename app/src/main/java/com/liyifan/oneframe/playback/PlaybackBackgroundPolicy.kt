/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库
[OUTPUT]: 导出 internal 纯规则 shouldPauseOnActivityStop(backgroundPlayback, isInPictureInPicture, isChangingConfigurations)
[POS]: playback 层的后台暂停判定规则。PlaybackEngine 的 ActivityLifecycleCallbacks 在 onActivityStopped 调用它决定是否暂停播放；配置重建与画中画不暂停，backgroundPlayback 开启时不暂停。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

/** Activity 真正退到后台时是否应暂停播放：关闭后台播放、非画中画且非配置重建。 */
internal fun shouldPauseOnActivityStop(
    backgroundPlayback: Boolean,
    isInPictureInPicture: Boolean,
    isChangingConfigurations: Boolean,
): Boolean = !backgroundPlayback && !isInPictureInPicture && !isChangingConfigurations
