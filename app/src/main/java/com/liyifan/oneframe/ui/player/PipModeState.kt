/*
[INPUT]: 依赖 kotlinx.coroutines.flow（MutableStateFlow、StateFlow、asStateFlow）、domain.PipAspectPolicy、domain.AutoPipPolicy、domain.PipAspectRatio 与 playback.AppInitiatedActivityLaunchState
[OUTPUT]: 导出 PipModeState（全局画中画状态单例：isInPip/setInPip；视频播放页活跃状态 videoActive 与最近视频宽高比 videoAspectRatio；setVideoPlayback/setVideoAspectRatio/clearVideoPlayback；应用内主动启动外部 Activity 抑制标记 markAppInitiatedActivityLaunch(pauseSuppression)/clearAppInitiatedActivityLaunch/isAppInitiatedActivityLaunchMarked 与可观察 StateFlow appInitiatedActivityLaunchMarked）
[POS]: ui/player 的画中画模式唯一状态源；应用内主动启动外部 Activity 抑制标记的原子真相存放于 playback.AppInitiatedActivityLaunchState，mark/clear 同步推动可观察 StateFlow，PlaybackEngine 后台暂停与 MainActivity 自动画中画读取同一状态。MainActivity.onPictureInPictureModeChanged 写入 isInPip，PlayerScreen 用 collectAsStateWithLifecycle 读取并隐藏控制层与手势层；MainActivity 收集 isInPip 隐藏 PiP 小窗中的全局更新 UI；PlayerScreen 在视频播放页写入 videoActive 与 videoAspectRatio，MainActivity.onUserLeaveHint 据此决定自动进入画中画，MainActivity 收集 appInitiatedActivityLaunchMarked StateFlow 并在抑制标记变化时刷新 setAutoEnterEnabled，maybeEnterAutoPip 读取原子抑制标记（onResume 清除）跳过误触发；pauseSuppression=false 用于单向外部启动，仅抑制 PiP 不抑制后台暂停。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.AutoPipPolicy
import com.liyifan.oneframe.domain.PipAspectPolicy
import com.liyifan.oneframe.domain.PipAspectRatio
import com.liyifan.oneframe.playback.AppInitiatedActivityLaunchState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object PipModeState {
    private val _isInPip = MutableStateFlow(false)
    val isInPip: StateFlow<Boolean> = _isInPip.asStateFlow()

    private val _videoActive = MutableStateFlow(false)
    val videoActive: StateFlow<Boolean> = _videoActive.asStateFlow()

    private val _videoAspectRatio = MutableStateFlow(PipAspectPolicy.FALLBACK)
    val videoAspectRatio: StateFlow<PipAspectRatio> = _videoAspectRatio.asStateFlow()

    private val _appInitiatedActivityLaunchMarked = MutableStateFlow(false)
    val appInitiatedActivityLaunchMarked: StateFlow<Boolean> =
        _appInitiatedActivityLaunchMarked.asStateFlow()

    fun setInPip(inPip: Boolean) {
        _isInPip.value = inPip
    }

    fun markAppInitiatedActivityLaunch(pauseSuppression: Boolean = true) {
        AppInitiatedActivityLaunchState.mark(suppressPause = pauseSuppression)
        _appInitiatedActivityLaunchMarked.value = true
    }

    fun clearAppInitiatedActivityLaunch() {
        AppInitiatedActivityLaunchState.clear()
        _appInitiatedActivityLaunchMarked.value = false
    }

    fun isAppInitiatedActivityLaunchMarked(): Boolean = AppInitiatedActivityLaunchState.isMarked()

    fun setVideoPlayback(active: Boolean, videoWidth: Int, videoHeight: Int) {
        _videoActive.value = active
        _videoAspectRatio.value = if (active) {
            AutoPipPolicy.safeAspectRatio(videoWidth, videoHeight)
        } else {
            PipAspectPolicy.FALLBACK
        }
    }

    fun setVideoAspectRatio(ratio: PipAspectRatio) {
        _videoAspectRatio.value = ratio
    }

    fun clearVideoPlayback() {
        _videoActive.value = false
        _videoAspectRatio.value = PipAspectPolicy.FALLBACK
    }
}
