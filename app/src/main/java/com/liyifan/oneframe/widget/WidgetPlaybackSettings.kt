/*
[INPUT]: 依赖 domain（AppSettings、EqualizerPreset、SettingsCodec）
[OUTPUT]: 导出 internal WidgetPlaybackSettings 不可变快照与 widgetPlaybackSettings(settings) 纯映射函数（应用音量、均衡器启用/预设/5 段增益、经 SettingsCodec 规范化的首选音轨/字幕语言）
[POS]: widget 子包挂件冷启动播放设置的纯值映射。WidgetPlaybackInitialization 按此快照写入引擎设置，JVM 单测锁定语言空串转 null 与字段透传。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.widget

import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.domain.SettingsCodec

internal data class WidgetPlaybackSettings(
    val appVolumeLevel: Float,
    val equalizerEnabled: Boolean,
    val equalizerPreset: EqualizerPreset,
    val equalizerBandValues: List<Int>,
    val preferredAudioLanguage: String?,
    val preferredSubtitleLanguage: String?,
)

internal fun widgetPlaybackSettings(settings: AppSettings): WidgetPlaybackSettings =
    WidgetPlaybackSettings(
        appVolumeLevel = settings.appVolumeLevel,
        equalizerEnabled = settings.equalizerEnabled,
        equalizerPreset = settings.equalizerPreset,
        equalizerBandValues = settings.equalizerBandValues,
        preferredAudioLanguage = SettingsCodec
            .parseLanguagePreference(settings.preferredAudioLanguage)
            .takeIf { it.isNotEmpty() },
        preferredSubtitleLanguage = SettingsCodec
            .parseLanguagePreference(settings.preferredSubtitleLanguage)
            .takeIf { it.isNotEmpty() },
    )
