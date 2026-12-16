/*
[INPUT]: 依赖 kotlinx.coroutines.flow（MutableStateFlow、StateFlow、asStateFlow）、domain.PipAspectPolicy、domain.AutoPipPolicy、domain.PipAspectRatio
[OUTPUT]: 导出 PipModeState（全局画中画状态单例：isInPip/setInPip；视频播放页活跃状态 videoActive 与最近视频宽高比 videoAspectRatio；setVideoPlayback/setVideoAspectRatio/clearVideoPlayback）
[POS]: ui/player 的画中画模式唯一状态源。MainActivity.onPictureInPictureModeChanged 写入 isInPip，PlayerScreen 用 collectAsStateWithLifecycle 读取并隐藏控制层与手势层；PlayerScreen 在视频播放页写入 videoActive 与 videoAspectRatio，MainActivity.onUserLeaveHint 据此决定自动进入画中画。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.AutoPipPolicy
import com.liyifan.oneframe.domain.PipAspectPolicy
import com.liyifan.oneframe.domain.PipAspectRatio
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

    fun setInPip(inPip: Boolean) {
        _isInPip.value = inPip
    }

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
