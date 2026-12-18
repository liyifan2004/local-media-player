/*
[INPUT]: 依赖 androidx.annotation.StringRes、R.string 的 settings_* 字符串资源与 domain（AppLanguage、AppThemeId、FontScaleOption、PlayerOrientationOption、SubtitleBackground、SubtitlePosition、SubtitleSize、SubtitleTextColor）
[OUTPUT]: 导出 themeTitleRes、themeDescriptionRes、fontScaleLabelRes、subtitleSizeLabelRes、subtitlePositionLabelRes、subtitleBackgroundLabelRes、subtitleBackgroundSummaryRes、subtitleColorLabelRes、playerOrientationLabelRes、appLanguageLabelRes 与 preferredLanguageLabelRes 资源映射函数
[POS]: ui/settings 的标签资源映射层。把主题、字体倍率、字幕大小/位置/背景/颜色、播放器方向、应用语言与首选语言枚举（跟随默认与 zh/en/ja/ko/fr/de/es/ru/pt/it）映射为 settings_* 字符串资源 id，供 SettingsScreen 与 SettingsComponents 共同调用；subtitleBackgroundSummaryRes 提供带标签的字幕概览摘要用背景文案，不持有状态、无 Compose 依赖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.annotation.StringRes
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AppLanguage
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.FontScaleOption
import com.liyifan.oneframe.domain.PlayerOrientationOption
import com.liyifan.oneframe.domain.SubtitleBackground
import com.liyifan.oneframe.domain.SubtitlePosition
import com.liyifan.oneframe.domain.SubtitleSize
import com.liyifan.oneframe.domain.SubtitleTextColor

@StringRes
internal fun themeTitleRes(theme: AppThemeId): Int = when (theme) {
    AppThemeId.ZINC_LIGHT -> R.string.settings_theme_zinc_light_title
    AppThemeId.ZINC_DARK -> R.string.settings_theme_zinc_dark_title
    AppThemeId.PAPER_CINNABAR -> R.string.settings_theme_paper_cinnabar_title
    AppThemeId.INK_GILT -> R.string.settings_theme_ink_gilt_title
    AppThemeId.PINE_PERSIMMON -> R.string.settings_theme_pine_persimmon_title
    AppThemeId.MOON_BAMBOO -> R.string.settings_theme_moon_bamboo_title
    AppThemeId.ROSE_PLUM -> R.string.settings_theme_rose_plum_title
    AppThemeId.NIGHT_BERRY -> R.string.settings_theme_night_berry_title
    AppThemeId.AMOLED_BLACK -> R.string.settings_theme_amoled_black_title
}

@StringRes
internal fun themeDescriptionRes(theme: AppThemeId): Int = when (theme) {
    AppThemeId.ZINC_LIGHT -> R.string.settings_theme_zinc_light_description
    AppThemeId.ZINC_DARK -> R.string.settings_theme_zinc_dark_description
    AppThemeId.PAPER_CINNABAR -> R.string.settings_theme_paper_cinnabar_description
    AppThemeId.INK_GILT -> R.string.settings_theme_ink_gilt_description
    AppThemeId.PINE_PERSIMMON -> R.string.settings_theme_pine_persimmon_description
    AppThemeId.MOON_BAMBOO -> R.string.settings_theme_moon_bamboo_description
    AppThemeId.ROSE_PLUM -> R.string.settings_theme_rose_plum_description
    AppThemeId.NIGHT_BERRY -> R.string.settings_theme_night_berry_description
    AppThemeId.AMOLED_BLACK -> R.string.settings_theme_amoled_black_description
}

@StringRes
internal fun fontScaleLabelRes(option: FontScaleOption): Int = when (option) {
    FontScaleOption.SMALL -> R.string.settings_font_size_small
    FontScaleOption.STANDARD -> R.string.settings_font_size_standard
    FontScaleOption.LARGE -> R.string.settings_font_size_large
    FontScaleOption.XLARGE -> R.string.settings_font_size_xlarge
}

@StringRes
internal fun subtitleSizeLabelRes(size: SubtitleSize): Int = when (size) {
    SubtitleSize.SMALL -> R.string.settings_subtitle_size_small
    SubtitleSize.STANDARD -> R.string.settings_subtitle_size_standard
    SubtitleSize.LARGE -> R.string.settings_subtitle_size_large
    SubtitleSize.XLARGE -> R.string.settings_subtitle_size_xlarge
}

@StringRes
internal fun subtitlePositionLabelRes(position: SubtitlePosition): Int = when (position) {
    SubtitlePosition.LOW -> R.string.settings_subtitle_position_low
    SubtitlePosition.STANDARD -> R.string.settings_subtitle_position_standard
    SubtitlePosition.HIGH -> R.string.settings_subtitle_position_high
}

@StringRes
internal fun subtitleBackgroundLabelRes(background: SubtitleBackground): Int = when (background) {
    SubtitleBackground.NONE -> R.string.settings_subtitle_background_none
    SubtitleBackground.OUTLINE -> R.string.settings_subtitle_background_outline
    SubtitleBackground.SEMI -> R.string.settings_subtitle_background_semi
    SubtitleBackground.SOLID -> R.string.settings_subtitle_background_solid
}

@StringRes
internal fun subtitleBackgroundSummaryRes(background: SubtitleBackground): Int = when (background) {
    SubtitleBackground.NONE -> R.string.settings_subtitle_background_none_summary
    SubtitleBackground.OUTLINE -> R.string.settings_subtitle_background_outline_summary
    SubtitleBackground.SEMI -> R.string.settings_subtitle_background_semi_summary
    SubtitleBackground.SOLID -> R.string.settings_subtitle_background_solid_summary
}

@StringRes
internal fun subtitleColorLabelRes(color: SubtitleTextColor): Int = when (color) {
    SubtitleTextColor.WHITE -> R.string.settings_subtitle_color_white
    SubtitleTextColor.YELLOW -> R.string.settings_subtitle_color_yellow
    SubtitleTextColor.AMBER -> R.string.settings_subtitle_color_amber
    SubtitleTextColor.GREEN -> R.string.settings_subtitle_color_green
}

@StringRes
internal fun playerOrientationLabelRes(option: PlayerOrientationOption): Int = when (option) {
    PlayerOrientationOption.AUTO -> R.string.settings_orientation_auto
    PlayerOrientationOption.LANDSCAPE -> R.string.settings_orientation_landscape
    PlayerOrientationOption.PORTRAIT -> R.string.settings_orientation_portrait
}

@StringRes
internal fun appLanguageLabelRes(language: AppLanguage): Int = when (language) {
    AppLanguage.SYSTEM -> R.string.settings_app_language_system
    AppLanguage.CHINESE -> R.string.settings_app_language_chinese
    AppLanguage.ENGLISH -> R.string.settings_app_language_english
}

@StringRes
internal fun preferredLanguageLabelRes(code: String): Int = when (code) {
    "zh" -> R.string.settings_language_chinese
    "en" -> R.string.settings_language_english
    "ja" -> R.string.settings_language_japanese
    "ko" -> R.string.settings_language_korean
    "fr" -> R.string.settings_language_french
    "de" -> R.string.settings_language_german
    "es" -> R.string.settings_language_spanish
    "ru" -> R.string.settings_language_russian
    "pt" -> R.string.settings_language_portuguese
    "it" -> R.string.settings_language_italian
    else -> R.string.settings_language_follow_default
}
