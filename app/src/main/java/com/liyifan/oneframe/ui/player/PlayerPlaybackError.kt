/*
[INPUT]: 依赖 Media3 PlaybackException（errorCodeName 与 message）、domain.PlaybackErrorPolicy 与同包 PlayerScreenState
[OUTPUT]: 导出 internal 扩展 PlayerScreenState.showPlaybackError(error: PlaybackException) 与 PlayerScreenState.clearPlaybackError()
[POS]: ui/player 的播放错误界面状态转换。PlayerPlaybackLifecycleEffect 将 ExoPlayer 的 PlaybackException 交给 PlayerScreen，经本扩展归类为友好主文案与截断后的原始详情并写入 PlayerScreenState；重试或重新准备前由 clearPlaybackError 同时清空两项并展示控制层。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.media3.common.PlaybackException
import com.liyifan.oneframe.domain.PlaybackErrorPolicy

internal fun PlayerScreenState.showPlaybackError(error: PlaybackException) {
    val classification = PlaybackErrorPolicy.classifyErrorCode(
        errorCodeName = error.errorCodeName,
        message = error.message,
    )
    playbackErrorMessage = classification.friendlyMessage
    playbackErrorDetail = classification.rawDetail
    controlsVisible = true
}

internal fun PlayerScreenState.clearPlaybackError() {
    playbackErrorMessage = null
    playbackErrorDetail = null
}
