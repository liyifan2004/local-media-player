/*
[INPUT]: 依赖同包的 PipAspectPolicy、PipAspectRatio
[OUTPUT]: 导出 AutoPipPolicy（shouldEnterAutoPip 离开视频时自动画中画判定含 appInitiatedExternalLaunch 否决与 safeAspectRatio 宽高比安全换算、shouldUseLegacyUserLeaveHint 按 API 判定是否回退旧版 onUserLeaveHint、AUTO_ENTER_MIN_SDK）
[POS]: domain 层的自动画中画纯规则。MainActivity 读取设置、PipModeState 视频活跃状态与播放器播放状态后调用 shouldEnterAutoPip 决定是否进入 PiP 或开启 API 31+ 的 AutoEnter，并用 safeAspectRatio 把最近视频尺寸换算为系统允许的宽高比；应用内主动启动外部 Activity（文件选择/授权/通知设置）期间传入 appInitiatedExternalLaunch 跳过自动画中画。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

object AutoPipPolicy {
    const val AUTO_ENTER_MIN_SDK: Int = 31

    /** 仅当用户开启自动画中画、处于视频播放页、正在播放、未在画中画、非配置重建、页面未结束且非应用内主动启动外部 Activity 时才自动进入。 */
    fun shouldEnterAutoPip(
        autoPipEnabled: Boolean,
        videoActive: Boolean,
        isPlaying: Boolean,
        isInPip: Boolean,
        isFinishing: Boolean,
        isChangingConfigurations: Boolean = false,
        appInitiatedExternalLaunch: Boolean = false,
    ): Boolean = autoPipEnabled &&
        videoActive &&
        isPlaying &&
        !isInPip &&
        !isFinishing &&
        !isChangingConfigurations &&
        !appInitiatedExternalLaunch

    /** Android 12（API 31）起优先由系统 AutoEnter 在滑回桌面时进入 PiP，低版本才回退 onUserLeaveHint。 */
    fun shouldUseLegacyUserLeaveHint(sdkInt: Int): Boolean = sdkInt < AUTO_ENTER_MIN_SDK

    /** 把视频宽高换算为 PiP 安全宽高比：未知或非法尺寸回退 16:9，超宽/超窄按系统范围夹取。 */
    fun safeAspectRatio(videoWidth: Int, videoHeight: Int): PipAspectRatio = PipAspectPolicy.computeAspectRatio(videoWidth, videoHeight)
}
