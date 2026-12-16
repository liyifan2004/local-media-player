/*
[INPUT]: 依赖同包的 SpeedApplyScope、PlaybackSpeedPolicy
[OUTPUT]: 导出 AppThemeId（八套主题：锌白石墨/锌夜石墨/宣纸朱砂/墨夜鎏金/松烟柿渋/月白竹青/藕粉梅子/夜莓酒红）、AppSettings（含 appVolumeLevel）与 SettingsCodec（设置模型、默认值与存储字符串解析回退）
[POS]: domain 层的设置模型与编解码规则。data.AppSettingsRepository 用 SharedPreferences 持久化，UI 通过 StateFlow 读取并调用它解析/清洗数值；默认主题为锌白石墨，旧主题存储键解析时回落到默认主题。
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
    NIGHT_BERRY("night_berry", "夜莓酒红", "近黑紫底 · 莓果玫瑰强调"),
}

data class AppSettings(
    val themeId: AppThemeId = AppThemeId.ZINC_LIGHT,
    val speedScope: SpeedApplyScope = SpeedApplyScope.REMEMBER_GLOBALLY,
    val rememberedSpeed: Float = 1f,
    val doubleTapSeekStepMs: Long = 10_000L,
    val keepScreenOnVideo: Boolean = true,
    val backgroundPlayback: Boolean = true,
    val longPressSpeed: Float = 2f,
    val appVolumeLevel: Float = VolumeGainPolicy.DEFAULT_LEVEL,
)

object SettingsCodec {
    val DOUBLE_TAP_STEPS_MS: List<Long> = listOf(5_000L, 10_000L, 15_000L, 30_000L)
    const val DEFAULT_DOUBLE_TAP_STEP_MS: Long = 10_000L

    fun parseThemeId(raw: String?): AppThemeId =
        AppThemeId.entries.firstOrNull { it.storageKey == raw } ?: AppThemeId.ZINC_LIGHT

    fun parseSpeedScope(raw: String?): SpeedApplyScope = when (raw) {
        "current_media" -> SpeedApplyScope.CURRENT_MEDIA
        "remember_globally" -> SpeedApplyScope.REMEMBER_GLOBALLY
        else -> SpeedApplyScope.REMEMBER_GLOBALLY
    }

    fun parseDoubleTapStep(raw: Long?): Long =
        if (raw != null && raw in DOUBLE_TAP_STEPS_MS) raw else DEFAULT_DOUBLE_TAP_STEP_MS

    fun parseBoolean(raw: Boolean?, default: Boolean): Boolean = raw ?: default

    fun sanitizeSpeed(raw: Float): Float = PlaybackSpeedPolicy.clamp(raw)

    fun parseAppVolumeLevel(raw: Float?): Float {
        if (raw == null || raw.isNaN()) return VolumeGainPolicy.DEFAULT_LEVEL
        return VolumeGainPolicy.clampLevel(raw)
    }
}
