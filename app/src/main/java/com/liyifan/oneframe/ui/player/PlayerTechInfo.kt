/*
[INPUT]: 依赖 Compose runtime（Composable、DisposableEffect、remember、mutableStateOf、getValue、setValue）、Media3（C、Player、Tracks、VideoSize、UnstableApi）、domain.MediaInfoPolicy（MediaTrackKind、TrackFormatCandidate、TrackFormatSelection、selectTrackFormat）
[OUTPUT]: 导出 PlayerTechInfoState 与 Tracks.toTrackFormatCandidates；导出 internal rememberPlayerTechInfoState（监听当前媒体轨道与视频尺寸并输出可观察状态）、buildPlayerTechInfoState 与 resolveVideoFrameRate（从当前视频轨 Format.frameRate 读取帧率，未知返回 null）
[POS]: ui/player 的当前媒体技术信息状态层。rememberPlayerTrackUiState 调用它把轨道格式与画面尺寸汇入 PlayerTrackUiState.techInfo，供队列弹层 MediaInfoSection 渲染画面/声音技术行；resolveVideoFrameRate 供 PlayerScreenActions 逐帧步进读取当前视频轨帧率；独立添加并清理 Player.Listener，不触碰轨道选项监听与 PiP 状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import com.liyifan.oneframe.domain.MediaInfoPolicy
import com.liyifan.oneframe.domain.MediaTrackKind
import com.liyifan.oneframe.domain.TrackFormatCandidate
import com.liyifan.oneframe.domain.TrackFormatSelection

/** 当前媒体的画面与声音技术信息；tracksLoaded 区分「尚未解析出轨道」与「轨道已就绪但字段未知」。 */
data class PlayerTechInfoState(
    val video: TrackFormatSelection? = null,
    val audio: TrackFormatSelection? = null,
    val tracksLoaded: Boolean = false,
)

@androidx.annotation.OptIn(UnstableApi::class)
internal fun Tracks.toTrackFormatCandidates(): List<TrackFormatCandidate> {
    val candidates = mutableListOf<TrackFormatCandidate>()
    groups.forEach { group ->
        val kind = when (group.type) {
            C.TRACK_TYPE_VIDEO -> MediaTrackKind.VIDEO
            C.TRACK_TYPE_AUDIO -> MediaTrackKind.AUDIO
            else -> return@forEach
        }
        for (trackIndex in 0 until group.length) {
            val format = group.getTrackFormat(trackIndex)
            candidates += TrackFormatCandidate(
                kind = kind,
                selected = group.isTrackSelected(trackIndex),
                width = format.width,
                height = format.height,
                mimeType = format.sampleMimeType,
                bitrateBps = format.bitrate.toLong(),
                sampleRateHz = format.sampleRate,
                channelCount = format.channelCount,
            )
        }
    }
    return candidates
}

/** 读取当前视频轨帧率：优先已选视频轨，其次首个有效帧率视频轨；缺失或非法返回 null，由 FrameStepPolicy 回退 30fps。 */
@androidx.annotation.OptIn(UnstableApi::class)
internal fun resolveVideoFrameRate(player: Player): Float? {
    var fallbackFrameRate: Float? = null
    player.currentTracks.groups.forEach { group ->
        if (group.type != C.TRACK_TYPE_VIDEO) return@forEach
        for (trackIndex in 0 until group.length) {
            val frameRate = group.getTrackFormat(trackIndex).frameRate
            if (!frameRate.isFinite() || frameRate <= 0f) continue
            if (group.isTrackSelected(trackIndex)) return frameRate
            if (fallbackFrameRate == null) fallbackFrameRate = frameRate
        }
    }
    return fallbackFrameRate
}

/** 由轨道与视频尺寸构建技术信息状态；视频分辨率优先取解码输出尺寸，缺失时回退轨道格式宽高。 */
@androidx.annotation.OptIn(UnstableApi::class)
internal fun buildPlayerTechInfoState(
    tracks: Tracks?,
    videoSize: VideoSize?,
): PlayerTechInfoState {
    val candidates = tracks?.toTrackFormatCandidates().orEmpty()
    val rawVideo = MediaInfoPolicy.selectTrackFormat(candidates, MediaTrackKind.VIDEO)
    val videoWidth = videoSize?.width?.takeIf { it > 0 } ?: rawVideo?.width?.takeIf { it > 0 } ?: 0
    val videoHeight = videoSize?.height?.takeIf { it > 0 } ?: rawVideo?.height?.takeIf { it > 0 } ?: 0
    val video = if (rawVideo != null || (videoWidth > 0 && videoHeight > 0)) {
        (rawVideo ?: TrackFormatSelection()).copy(width = videoWidth, height = videoHeight)
    } else {
        null
    }
    return PlayerTechInfoState(
        video = video,
        audio = MediaInfoPolicy.selectTrackFormat(candidates, MediaTrackKind.AUDIO),
        tracksLoaded = tracks?.groups?.isNotEmpty() == true,
    )
}

/** 监听当前媒体的轨道与视频尺寸变化；切集或离开组合时移除监听并复位状态。 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun rememberPlayerTechInfoState(player: Player, itemId: Long): PlayerTechInfoState {
    var state by remember(itemId) { mutableStateOf(PlayerTechInfoState()) }
    DisposableEffect(player, itemId) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                state = buildPlayerTechInfoState(tracks, player.videoSize)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                state = buildPlayerTechInfoState(player.currentTracks, videoSize)
            }
        }
        player.addListener(listener)
        state = buildPlayerTechInfoState(player.currentTracks, player.videoSize)
        onDispose {
            player.removeListener(listener)
        }
    }
    return state
}
