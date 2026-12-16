/*
[INPUT]: 依赖同包的 SpeedApplyScope、PlaybackSpeedPolicy
[OUTPUT]: 导出 AppThemeId、AppSettings（含 appVolumeLevel）与 SettingsCodec（设置模型、默认值与存储字符串解析回退）
[POS]: domain 层的设置模型与编解码规则。data.AppSettingsRepository 用 SharedPreferences 持久化，UI 通过 StateFlow 读取并调用它解析/清洗数值。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

enum class AppThemeId(
    val storageKey: String,
    val title: String,
    val description: String,
) {
    AURORA("aurora", "极光夜色", "冷灰中性色搭配天蓝强调色"),
    OBSIDIAN("obsidian", "曜石纯黑", "近黑中性色搭配蓝色强调色"),
    AMBER_DUSK("amber_dusk", "暖琥珀", "暖灰中性色搭配琥珀强调色"),
    JADE_MIST("jade_mist", "青瓷薄雾", "中性灰搭配青绿强调色"),
}

data class AppSettings(
    val themeId: AppThemeId = AppThemeId.AURORA,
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
        AppThemeId.entries.firstOrNull { it.storageKey == raw } ?: AppThemeId.AURORA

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
