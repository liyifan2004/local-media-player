/*
[INPUT]: 依赖 Media3 PlaybackException（errorCodeName 与 message）、androidx.annotation.StringRes、R.string.player_error_* 资源、domain（PlaybackErrorCategory、PlaybackErrorPolicy）与同包 PlayerScreenState
[OUTPUT]: 导出 internal 扩展 PlayerScreenState.showPlaybackError(error, playRequestId) 与 clearPlaybackError()，以及 playbackErrorMessageRes(category)
[POS]: ui/player 的播放错误状态转换与文案映射。PlaybackErrorPolicy 归类错误后经 PlayerScreenState.setPlaybackError（同时展示控制层）写入类别、截断详情与关联 playRequestId（旋转/返回时识别同一次失败避免自动重试）；clearPlaybackError 经 clearPlaybackErrorState 清空三项；组合层按当前资源语言把七类（含网络连接失败/网络超时/网络 HTTP 错误）映射为友好文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.annotation.StringRes
import androidx.media3.common.PlaybackException
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.PlaybackErrorCategory
import com.liyifan.oneframe.domain.PlaybackErrorPolicy

internal fun PlayerScreenState.showPlaybackError(
    error: PlaybackException,
    playRequestId: Int,
    isRemoteMedia: Boolean = true,
) {
    val classification = PlaybackErrorPolicy.classifyErrorCode(
        errorCodeName = error.errorCodeName,
        message = error.message,
        isRemoteMedia = isRemoteMedia,
    )
    setPlaybackError(
        category = classification.category,
        detail = classification.rawDetail,
        showControls = true,
        playRequestId = playRequestId,
    )
}

internal fun PlayerScreenState.clearPlaybackError() {
    clearPlaybackErrorState()
}

@StringRes
internal fun playbackErrorMessageRes(category: PlaybackErrorCategory): Int = when (category) {
    PlaybackErrorCategory.FILE_UNAVAILABLE -> R.string.player_error_file_unavailable
    PlaybackErrorCategory.UNSUPPORTED_FORMAT -> R.string.player_error_unsupported_format
    PlaybackErrorCategory.NETWORK_CONNECTION_FAILED -> R.string.player_error_network_connection
    PlaybackErrorCategory.NETWORK_TIMEOUT -> R.string.player_error_network_timeout
    PlaybackErrorCategory.NETWORK_HTTP_ERROR -> R.string.player_error_network_http
    PlaybackErrorCategory.READ_FAILED -> R.string.player_error_read_failed
    PlaybackErrorCategory.UNKNOWN -> R.string.player_error_unknown
}
