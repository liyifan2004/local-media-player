/*
[INPUT]: 依赖 android.content.Context、Media3（C、util.UnstableApi）、OneFrameApplication、domain.AppSettings、playback.PlaybackEngine、util.AppLog 与同包 WidgetPlaybackSettings/widgetPlaybackSettings
[OUTPUT]: 导出 internal readWidgetPlaybackSettings(context) 与 applyWidgetPlaybackSettings(engine, settings, resetTrackSelection)
[POS]: widget 子包挂件冷启动共享播放初始化路径。ContinueWatchingWidgetProvider 在 PLAY_CURRENT 的 prepare/play 前与 PLAY_TARGET 的 prepareAndPlay 前调用：经 PlaybackEngine 公开 applyVolumeLevel/restoreEqualizerState 写入应用音量与均衡器状态，并经 Player.trackSelectionParameters 写入首选音轨/字幕语言（resetTrackSelection=true 时先清除会话轨道覆盖并恢复字幕默认启用）；设置读取或写入失败记录 AppLog 后继续播放。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.widget

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.playback.PlaybackEngine
import com.liyifan.oneframe.util.AppLog

internal fun readWidgetPlaybackSettings(context: Context): AppSettings? = runCatching {
    (context.applicationContext as? OneFrameApplication)
        ?.container
        ?.settingsRepository
        ?.settings
        ?.value
}.onFailure { AppLog.w(TAG, "读取挂件播放设置失败", it) }.getOrNull()

@androidx.annotation.OptIn(UnstableApi::class)
internal fun applyWidgetPlaybackSettings(
    engine: PlaybackEngine,
    settings: WidgetPlaybackSettings,
    resetTrackSelection: Boolean,
) {
    val player = engine.player
    runCatching {
        val parameters = player.trackSelectionParameters.buildUpon()
        if (resetTrackSelection) {
            parameters
                .clearOverrides()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
        }
        parameters
            .setPreferredAudioLanguage(settings.preferredAudioLanguage)
            .setPreferredTextLanguage(settings.preferredSubtitleLanguage)
        player.trackSelectionParameters = parameters.build()
    }.onFailure { AppLog.w(TAG, "应用挂件轨道语言偏好失败", it) }
    runCatching { engine.applyVolumeLevel(settings.appVolumeLevel) }
        .onFailure { AppLog.w(TAG, "应用挂件音量设置失败", it) }
    runCatching {
        engine.restoreEqualizerState(
            enabled = settings.equalizerEnabled,
            preset = settings.equalizerPreset,
            bandValues = settings.equalizerBandValues,
        )
    }.onFailure { AppLog.w(TAG, "应用挂件均衡器设置失败", it) }
}

private const val TAG = "WidgetPlaybackInit"
