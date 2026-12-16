/*
[INPUT]: 依赖同包的 PipAspectPolicy、PipAspectRatio
[OUTPUT]: 导出 AutoPipPolicy（shouldEnterAutoPip 离开视频时自动画中画判定与 safeAspectRatio 宽高比安全换算）
[POS]: domain 层的自动画中画纯规则。MainActivity.onUserLeaveHint 读取设置、PipModeState 视频活跃状态与播放器播放状态后调用它决定是否进入 PiP，并用 safeAspectRatio 把最近视频尺寸换算为系统允许的宽高比。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

object AutoPipPolicy {
    /** 仅当用户开启自动画中画、处于视频播放页、正在播放、未在画中画且页面未结束时才自动进入。 */
    fun shouldEnterAutoPip(
        autoPipEnabled: Boolean,
        videoActive: Boolean,
        isPlaying: Boolean,
        isInPip: Boolean,
        isFinishing: Boolean,
    ): Boolean = autoPipEnabled && videoActive && isPlaying && !isInPip && !isFinishing

    /** 把视频宽高换算为 PiP 安全宽高比：未知或非法尺寸回退 16:9，超宽/超窄按系统范围夹取。 */
    fun safeAspectRatio(videoWidth: Int, videoHeight: Int): PipAspectRatio =
        PipAspectPolicy.computeAspectRatio(videoWidth, videoHeight)
}
