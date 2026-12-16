/*
[INPUT]: 依赖同包的 SpeedApplyScope、PlaybackSpeedPolicy、PlaybackTrackPolicy、SubtitleSize、SubtitleBackground、SubtitleStylePolicy
[OUTPUT]: 导出 AppThemeId（八套主题与明暗配对解析 darkCounterpart/lightCounterpart/resolveThemeId）、AppSettings（含 followSystemTheme、longPressSpeed、appVolumeLevel、preferredAudioLanguage、preferredSubtitleLanguage、resumeRewindSeconds、offlineMode、incognitoPlayback、autoPipEnabled、subtitleSize、subtitleBackground）与 SettingsCodec（设置模型、默认值、续播回退选项 RESUME_REWIND_OPTIONS、语言偏好规范化、字幕大小/背景解析回退、app_settings 存储键常量与解析回退）
[POS]: domain 层的设置模型与编解码规则。data.AppSettingsRepository 用 SharedPreferences 持久化，UI 通过 StateFlow 读取并调用它解析/清洗数值；默认主题为锌白石墨，旧主题存储键解析时回落到默认主题；跟随系统深浅时按浅深配对主题解析生效主题；首选音轨/字幕语言只接受 zh/en/ja 规范码，其余回退空串（跟随默认）；offlineMode、incognitoPlayback 与 autoPipEnabled 默认关闭，subtitleSize 默认 STANDARD、subtitleBackground 默认 SEMI（半透明黑），UpdateManager 直接读取 SettingsCodec 的 app_settings 离线键，MainActivity 用 autoPipEnabled 判断离开视频时是否自动进入画中画。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

enum class AppThemeId(
    val storageKey: String,
    val title: String,
    val description: String,
) {
    ZINC_LIGHT("zinc_light", "锌白石墨", "中性 Zinc 灰阶 · 近黑主色 · 发丝描边"),
    ZINC_DARK("zinc_dark", "锌夜石墨", "深 Zinc 灰阶 · 近白主色 · 低对比描边"),
    PAPER_CINNABAR("paper_cinnabar", "宣纸朱砂", "暖纸底 · 墨色文字 · 朱砂强调"),
    INK_GILT("ink_gilt", "墨夜鎏金", "暖墨底 · 黄铜强调 · 影院感"),
    PINE_PERSIMMON("pine_persimmon", "松烟柿渋", "松墨绿底 · 柿渋橘强调"),
    MOON_BAMBOO("moon_bamboo", "月白竹青", "月白底 · 深竹青强调"),
    ROSE_PLUM("rose_plum", "藕粉梅子", "灰粉纸底 · 梅子紫红强调"),
    NIGHT_BERRY("night_berry", "夜莓酒红", "近黑紫底 · 莓果玫瑰强调");

    fun darkCounterpart(): AppThemeId = when (this) {
        ZINC_LIGHT, ZINC_DARK -> ZINC_DARK
        PAPER_CINNABAR, INK_GILT -> INK_GILT
        MOON_BAMBOO, PINE_PERSIMMON -> PINE_PERSIMMON
        ROSE_PLUM, NIGHT_BERRY -> NIGHT_BERRY
    }

    fun lightCounterpart(): AppThemeId = when (this) {
        ZINC_LIGHT, ZINC_DARK -> ZINC_LIGHT
        PAPER_CINNABAR, INK_GILT -> PAPER_CINNABAR
        MOON_BAMBOO, PINE_PERSIMMON -> MOON_BAMBOO
        ROSE_PLUM, NIGHT_BERRY -> ROSE_PLUM
    }

    fun resolveThemeId(systemDark: Boolean): AppThemeId =
        if (systemDark) darkCounterpart() else lightCounterpart()

    companion object {
        fun resolveThemeId(themeId: AppThemeId, systemDark: Boolean): AppThemeId =
            themeId.resolveThemeId(systemDark)
    }
}

data class AppSettings(
    val themeId: AppThemeId = AppThemeId.ZINC_LIGHT,
    val followSystemTheme: Boolean = false,
    val speedScope: SpeedApplyScope = SpeedApplyScope.REMEMBER_GLOBALLY,
    val rememberedSpeed: Float = 1f,
    val doubleTapSeekStepMs: Long = 10_000L,
    val keepScreenOnVideo: Boolean = true,
    val backgroundPlayback: Boolean = true,
    val longPressSpeed: Float = 2f,
    val appVolumeLevel: Float = VolumeGainPolicy.DEFAULT_LEVEL,
    val preferredAudioLanguage: String = SettingsCodec.DEFAULT_PREFERRED_LANGUAGE,
    val preferredSubtitleLanguage: String = SettingsCodec.DEFAULT_PREFERRED_LANGUAGE,
    val resumeRewindSeconds: Int = SettingsCodec.DEFAULT_RESUME_REWIND_SECONDS,
    val offlineMode: Boolean = false,
    val incognitoPlayback: Boolean = false,
    val autoPipEnabled: Boolean = false,
    val subtitleSize: SubtitleSize = SubtitleStylePolicy.DEFAULT_SIZE,
    val subtitleBackground: SubtitleBackground = SubtitleStylePolicy.DEFAULT_BACKGROUND,
)

object SettingsCodec {
    val DOUBLE_TAP_STEPS_MS: List<Long> = listOf(5_000L, 10_000L, 15_000L, 30_000L)
    const val DEFAULT_DOUBLE_TAP_STEP_MS: Long = 10_000L
    val LONG_PRESS_SPEED_OPTIONS: List<Float> = listOf(1.5f, PlaybackSpeedPolicy.LONG_PRESS_SPEED, 3f)
    const val DEFAULT_FOLLOW_SYSTEM_THEME: Boolean = false
    const val DEFAULT_PREFERRED_LANGUAGE: String = ""
    val PREFERRED_LANGUAGE_CODES: List<String> = listOf("", "zh", "en", "ja")
    val RESUME_REWIND_OPTIONS: List<Int> = listOf(0, 3, 5, 10)
    const val DEFAULT_RESUME_REWIND_SECONDS: Int = 0
    const val DEFAULT_OFFLINE_MODE: Boolean = false
    const val DEFAULT_INCOGNITO_PLAYBACK: Boolean = false
    const val DEFAULT_AUTO_PIP_ENABLED: Boolean = false
    const val PREFERENCES_NAME: String = "app_settings"
    const val KEY_OFFLINE_MODE: String = "offline_mode"
    const val KEY_INCOGNITO_PLAYBACK: String = "incognito_playback"
    const val KEY_AUTO_PIP_ENABLED: String = "auto_pip_enabled"
    const val KEY_SUBTITLE_SIZE: String = "subtitle_size"
    const val KEY_SUBTITLE_BACKGROUND: String = "subtitle_background"
    val DEFAULT_SUBTITLE_SIZE: SubtitleSize = SubtitleStylePolicy.DEFAULT_SIZE
    val DEFAULT_SUBTITLE_BACKGROUND: SubtitleBackground = SubtitleStylePolicy.DEFAULT_BACKGROUND

    fun parseThemeId(raw: String?): AppThemeId =
        AppThemeId.entries.firstOrNull { it.storageKey == raw } ?: AppThemeId.ZINC_LIGHT

    fun parseSpeedScope(raw: String?): SpeedApplyScope = when (raw) {
        "current_media" -> SpeedApplyScope.CURRENT_MEDIA
        "remember_globally" -> SpeedApplyScope.REMEMBER_GLOBALLY
        else -> SpeedApplyScope.REMEMBER_GLOBALLY
    }

    fun parseDoubleTapStep(raw: Long?): Long =
        if (raw != null && raw in DOUBLE_TAP_STEPS_MS) raw else DEFAULT_DOUBLE_TAP_STEP_MS

    fun parseResumeRewindSeconds(raw: Int?): Int =
        if (raw != null && raw in RESUME_REWIND_OPTIONS) raw else DEFAULT_RESUME_REWIND_SECONDS

    fun parseBoolean(raw: Boolean?, default: Boolean): Boolean = raw ?: default

    fun parseFollowSystemTheme(raw: Boolean?): Boolean =
        parseBoolean(raw, default = DEFAULT_FOLLOW_SYSTEM_THEME)

    fun parseOfflineMode(raw: Boolean?): Boolean =
        parseBoolean(raw, default = DEFAULT_OFFLINE_MODE)

    fun parseIncognitoPlayback(raw: Boolean?): Boolean =
        parseBoolean(raw, default = DEFAULT_INCOGNITO_PLAYBACK)

    fun parseAutoPipEnabled(raw: Boolean?): Boolean =
        parseBoolean(raw, default = DEFAULT_AUTO_PIP_ENABLED)

    fun parseSubtitleSize(raw: String?): SubtitleSize = SubtitleStylePolicy.parseSize(raw)

    fun parseSubtitleBackground(raw: String?): SubtitleBackground =
        SubtitleStylePolicy.parseBackground(raw)

    fun parseLongPressSpeed(raw: Float?): Float {
        if (raw == null || raw.isNaN()) return PlaybackSpeedPolicy.LONG_PRESS_SPEED
        return LONG_PRESS_SPEED_OPTIONS.firstOrNull { kotlin.math.abs(it - raw) < 0.001f }
            ?: PlaybackSpeedPolicy.LONG_PRESS_SPEED
    }

    fun sanitizeSpeed(raw: Float): Float = PlaybackSpeedPolicy.clamp(raw)

    fun parseAppVolumeLevel(raw: Float?): Float {
        if (raw == null || raw.isNaN()) return VolumeGainPolicy.DEFAULT_LEVEL
        return VolumeGainPolicy.clampLevel(raw)
    }

    /** 解析首选语言：接受别名/区域变体并归一为 zh/en/ja，空值与未知值统一回退空串（跟随默认）。 */
    fun parseLanguagePreference(raw: String?): String {
        val normalized = PlaybackTrackPolicy.normalizeLanguageTag(raw) ?: return DEFAULT_PREFERRED_LANGUAGE
        return if (normalized in PREFERRED_LANGUAGE_CODES) normalized else DEFAULT_PREFERRED_LANGUAGE
    }
}
