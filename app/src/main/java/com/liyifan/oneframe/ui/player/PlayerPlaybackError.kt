/*
[INPUT]: 依赖 Media3 PlaybackException（errorCodeName 与 message）、androidx.annotation.StringRes、R.string.player_error_* 资源、domain（PlaybackErrorCategory、PlaybackErrorPolicy）与同包 PlayerScreenState
[OUTPUT]: 导出 internal 扩展 PlayerScreenState.showPlaybackError(error: PlaybackException) 与 PlayerScreenState.clearPlaybackError()，以及错误类别到字符串资源 id 的映射 playbackErrorMessageRes(category)
[POS]: ui/player 的播放错误状态转换与文案映射。PlayerPlaybackLifecycleEffect 将 ExoPlayer 的 PlaybackException 交给 PlayerScreen，经本扩展归类为错误类别与截断后的原始详情并写入 PlayerScreenState；组合层按当前资源语言把类别映射为友好文案；重试或重新准备前由 clearPlaybackError 同时清空两项并展示控制层。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.annotation.StringRes
import androidx.media3.common.PlaybackException
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.PlaybackErrorCategory
import com.liyifan.oneframe.domain.PlaybackErrorPolicy

internal fun PlayerScreenState.showPlaybackError(error: PlaybackException) {
    val classification = PlaybackErrorPolicy.classifyErrorCode(
        errorCodeName = error.errorCodeName,
        message = error.message,
    )
    playbackErrorCategory = classification.category
    playbackErrorDetail = classification.rawDetail
    controlsVisible = true
}

internal fun PlayerScreenState.clearPlaybackError() {
    playbackErrorCategory = null
    playbackErrorDetail = null
}

@StringRes
internal fun playbackErrorMessageRes(category: PlaybackErrorCategory): Int = when (category) {
    PlaybackErrorCategory.FILE_UNAVAILABLE -> R.string.player_error_file_unavailable
    PlaybackErrorCategory.UNSUPPORTED_FORMAT -> R.string.player_error_unsupported_format
    PlaybackErrorCategory.READ_FAILED -> R.string.player_error_read_failed
    PlaybackErrorCategory.UNKNOWN -> R.string.player_error_unknown
}
