/*
[INPUT]: 依赖 android.content.Context、Media3 ExoPlayer、DefaultRenderersFactory、DefaultAudioSink、AudioSink、C、AudioAttributes；依赖同包 GainAudioProcessor、domain.VolumeGainPolicy
[OUTPUT]: 导出 PlaybackEngine（单例播放内核，内置软件增益处理器）与 LocalPlaybackEngine
[POS]: playback 层的全局播放引擎。AppContainer 创建唯一 ExoPlayer；PlayerScreen 通过 LocalPlaybackEngine 复用它以支持息屏/后台播放，并统一应用 0–200% 应用内音量。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.playback

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.liyifan.localmediaplayer.domain.VolumeGainPolicy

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
        }

    /** 应用 0–200% 应用内音量：≤100% 调节播放器音量，>100% 额外启用软件增益。 */
    fun applyVolumeLevel(level: Float) {
        player.volume = VolumeGainPolicy.playerVolume(level)
        gainProcessor.setGain(VolumeGainPolicy.softwareGain(level))
    }

    fun prepareAndPlay(uri: String, startPositionMs: Long, speed: Float) {
        player.setMediaItem(MediaItem.fromUri(uri), startPositionMs)
        player.setPlaybackSpeed(speed)
        player.prepare()
        player.playWhenReady = true
    }

    fun stopAndClear() {
        player.stop()
        player.clearMediaItems()
    }
}

val LocalPlaybackEngine = staticCompositionLocalOf<PlaybackEngine> {
    error("LocalPlaybackEngine 未提供：请在 MainActivity 注入 AppContainer.playbackEngine")
}
