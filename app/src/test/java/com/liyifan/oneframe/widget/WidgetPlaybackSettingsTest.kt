/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（AppSettings、EqualizerPreset）与 widget.widgetPlaybackSettings
[OUTPUT]: 导出 WidgetPlaybackSettingsTest（应用音量/均衡器字段透传、音轨与字幕语言规范化、空串与不支持语言转 null 3 个用例）
[POS]: test/widget 的挂件冷启动播放设置纯映射单测。锁定挂件在 prepareAndPlay/play 前取用的音量、均衡器与首选语言快照，防止设置漏传或语言未规范化。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.widget

import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.EqualizerPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetPlaybackSettingsTest {
    @Test
    fun maps_volume_and_equalizer_fields() {
        val settings = AppSettings(
            appVolumeLevel = 1.5f,
            equalizerEnabled = true,
            equalizerPreset = EqualizerPreset.ROCK,
            equalizerBandValues = listOf(1, 2, 3, 4, 5),
        )
        val mapped = widgetPlaybackSettings(settings)
        assertEquals(1.5f, mapped.appVolumeLevel, 0.0001f)
        assertTrue(mapped.equalizerEnabled)
        assertEquals(EqualizerPreset.ROCK, mapped.equalizerPreset)
        assertEquals(listOf(1, 2, 3, 4, 5), mapped.equalizerBandValues)
    }

    @Test
    fun keeps_supported_language_preferences() {
        val settings = AppSettings(
            preferredAudioLanguage = "zh",
            preferredSubtitleLanguage = "en",
        )
        val mapped = widgetPlaybackSettings(settings)
        assertEquals("zh", mapped.preferredAudioLanguage)
        assertEquals("en", mapped.preferredSubtitleLanguage)
    }

    @Test
    fun blank_or_unsupported_language_preferences_become_null() {
        val settings = AppSettings(
            preferredAudioLanguage = "",
            preferredSubtitleLanguage = "xx",
            equalizerEnabled = false,
            equalizerPreset = EqualizerPreset.FLAT,
        )
        val mapped = widgetPlaybackSettings(settings)
        assertNull(mapped.preferredAudioLanguage)
        assertNull(mapped.preferredSubtitleLanguage)
        assertFalse(mapped.equalizerEnabled)
    }

    @Test
    fun keeps_expanded_language_preferences() {
        val settings = AppSettings(
            preferredAudioLanguage = "ko",
            preferredSubtitleLanguage = "pt",
        )
        val mapped = widgetPlaybackSettings(settings)
        assertEquals("ko", mapped.preferredAudioLanguage)
        assertEquals("pt", mapped.preferredSubtitleLanguage)
    }
}
