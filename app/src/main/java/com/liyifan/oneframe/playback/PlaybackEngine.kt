/*
[INPUT]: 依赖 android.content.Context、android.net.Uri、Media3 ExoPlayer/Player、DefaultRenderersFactory、DefaultAudioSink、AudioSink、C、AudioAttributes、MediaItem；依赖同包 GainAudioProcessor、domain.VolumeGainPolicy
[OUTPUT]: 导出 PlaybackEngine（单例播放内核，内置软件增益处理器，支持附加/清除外挂字幕；prepareAndPlay 可写入标题元数据供系统媒体通知显示，自动处理拔耳机暂停）与 LocalPlaybackEngine
[POS]: playback 层的全局播放引擎。AppContainer 创建唯一 ExoPlayer；PlayerScreen 通过 LocalPlaybackEngine 复用它以支持息屏/后台播放，并统一应用 0–200% 应用内音量；外挂字幕以 MediaItem.SubtitleConfiguration 附加到当前媒体项并在原位重建媒体项。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.liyifan.oneframe.domain.VolumeGainPolicy

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackEngine(context: Context) {
    private val appContext: Context = context.applicationContext
    private val gainProcessor = GainAudioProcessor()

    private val renderersFactory = object : DefaultRenderersFactory(appContext) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean,
        ): AudioSink {
            return DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessors(arrayOf<androidx.media3.common.audio.AudioProcessor>(gainProcessor))
                .build()
        }
    }

    val player: ExoPlayer = ExoPlayer.Builder(appContext, renderersFactory)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true,
        )
        .build()
        .apply {
            setWakeMode(C.WAKE_MODE_LOCAL)
            setHandleAudioBecomingNoisy(true)
        }

    /** 当前媒体项附加的外挂字幕配置；无外挂字幕时为 null。 */
    private var externalSubtitleConfig: MediaItem.SubtitleConfiguration? = null

    /** 应用 0–200% 应用内音量：≤100% 调节播放器音量，>100% 额外启用软件增益。 */
    fun applyVolumeLevel(level: Float) {
        player.volume = VolumeGainPolicy.playerVolume(level)
        gainProcessor.setGain(VolumeGainPolicy.softwareGain(level))
    }

    fun prepareAndPlay(
        uri: String,
        startPositionMs: Long,
        speed: Float,
        title: String? = null,
        displayTitle: String? = null,
    ) {
        val mediaItemBuilder = MediaItem.Builder().setUri(uri)
        if (title != null || displayTitle != null) {
            val metadataBuilder = MediaMetadata.Builder()
            if (title != null) metadataBuilder.setTitle(title)
            if (displayTitle != null) metadataBuilder.setDisplayTitle(displayTitle)
            mediaItemBuilder.setMediaMetadata(metadataBuilder.build())
        }
        externalSubtitleConfig?.let { subtitleConfig ->
            mediaItemBuilder.setSubtitleConfigurations(listOf(subtitleConfig))
        }
        player.setMediaItem(mediaItemBuilder.build(), startPositionMs)
        player.setPlaybackSpeed(speed)
        player.prepare()
        player.playWhenReady = true
    }

    /** 为当前媒体项附加外挂字幕，保留当前播放位置与播放状态并强制启用字幕轨道。 */
    fun attachExternalSubtitle(uri: String, mimeType: String, language: String?, label: String) {
        val currentItem = player.currentMediaItem ?: return
        val subtitleConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(uri))
            .setMimeType(mimeType)
            .apply { if (language != null) setLanguage(language) }
            .setLabel(label)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        externalSubtitleConfig = subtitleConfig
        val existing = currentItem.localConfiguration?.subtitleConfigurations.orEmpty()
        val updatedItem = currentItem.buildUpon()
            .setSubtitleConfigurations(existing + subtitleConfig)
            .build()
        replaceCurrentMediaItem(updatedItem, enableTextTracks = true)
    }

    /** 移除当前媒体项的外挂字幕并保留播放位置与播放状态。 */
    fun clearExternalSubtitle() {
        val removed = externalSubtitleConfig ?: return
        externalSubtitleConfig = null
        val currentItem = player.currentMediaItem ?: return
        val existing = currentItem.localConfiguration?.subtitleConfigurations.orEmpty()
        if (existing.none { it.matches(removed) }) return
        val remaining = existing.filterNot { it.matches(removed) }
        val updatedItem = currentItem.buildUpon()
            .setSubtitleConfigurations(remaining)
            .build()
        replaceCurrentMediaItem(updatedItem, enableTextTracks = false)
    }

    fun stopAndClear() {
        externalSubtitleConfig = null
        player.stop()
        player.clearMediaItems()
    }

    private fun replaceCurrentMediaItem(mediaItem: MediaItem, enableTextTracks: Boolean) {
        val positionMs = player.currentPosition.coerceAtLeast(0L)
        val keepPlaying = player.playWhenReady
        val wasPrepared = player.playbackState != Player.STATE_IDLE
        player.setMediaItem(mediaItem, positionMs)
        if (enableTextTracks) {
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .build()
        }
        if (wasPrepared) {
            player.prepare()
        }
        player.playWhenReady = keepPlaying
    }

    private fun MediaItem.SubtitleConfiguration.matches(other: MediaItem.SubtitleConfiguration): Boolean =
        uri == other.uri && mimeType == other.mimeType && label == other.label
}

val LocalPlaybackEngine = staticCompositionLocalOf<PlaybackEngine> {
    error("LocalPlaybackEngine 未提供：请在 MainActivity 注入 AppContainer.playbackEngine")
}
