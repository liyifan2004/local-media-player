/*
[INPUT]: 依赖 android.content.Context、android.content.res.Configuration（读取系统深浅）、OneFrameApplication 与 AppSettingsRepository（读取主题偏好）、R.drawable.widget_background_*（九套主题背景资源）、domain.AppThemeId、ui.theme.toPalette 与 androidx.compose.ui.graphics.toArgb
[OUTPUT]: 导出 internal WidgetThemeStyle（挂件背景 drawable 与标题/副标题/更新时间/进度轨/进度色 ARGB）与 resolveWidgetThemeStyle(context)
[POS]: widget 子包的主题解析边界。ContinueWatchingWidgetProvider 每次构建 RemoteViews 时按设置中的 themeId + followSystemTheme 与系统深浅解析生效主题，把 App 九套调色板映射到挂件配色；设置读取异常时回退到系统深浅对应的 Zinc 调色板。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.toArgb
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.ui.theme.toPalette
import com.liyifan.oneframe.util.AppLog

internal data class WidgetThemeStyle(
    val themeId: AppThemeId,
    val backgroundDrawableRes: Int,
    val titleColor: Int,
    val subtitleColor: Int,
    val updatedColor: Int,
    val progressTrackColor: Int,
    val progressColor: Int,
)

internal fun resolveWidgetThemeStyle(context: Context): WidgetThemeStyle {
    val appContext = context.applicationContext
    val systemDark = (appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val settings = runCatching {
        (appContext as? OneFrameApplication)
            ?.container
            ?.settingsRepository
            ?.settings
            ?.value
    }.onFailure { AppLog.w(TAG, "读取挂件主题设置失败", it) }.getOrNull()
    val effectiveThemeId = when {
        settings == null -> if (systemDark) AppThemeId.ZINC_DARK else AppThemeId.ZINC_LIGHT
        settings.followSystemTheme -> settings.themeId.resolveThemeId(systemDark)
        else -> settings.themeId
    }
    return widgetThemeStyle(effectiveThemeId)
}

internal fun widgetThemeStyle(themeId: AppThemeId): WidgetThemeStyle {
    val palette = themeId.toPalette()
    return WidgetThemeStyle(
        themeId = themeId,
        backgroundDrawableRes = backgroundDrawableRes(themeId),
        titleColor = palette.textPrimary.toArgb(),
        subtitleColor = palette.textSecondary.toArgb(),
        updatedColor = palette.textTertiary.toArgb(),
        progressTrackColor = palette.surfaceHigh.toArgb(),
        progressColor = palette.accent.toArgb(),
    )
}

private fun backgroundDrawableRes(themeId: AppThemeId): Int = when (themeId) {
    AppThemeId.ZINC_LIGHT -> R.drawable.widget_background_zinc_light
    AppThemeId.ZINC_DARK -> R.drawable.widget_background_zinc_dark
    AppThemeId.PAPER_CINNABAR -> R.drawable.widget_background_paper_cinnabar
    AppThemeId.INK_GILT -> R.drawable.widget_background_ink_gilt
    AppThemeId.PINE_PERSIMMON -> R.drawable.widget_background_pine_persimmon
    AppThemeId.MOON_BAMBOO -> R.drawable.widget_background_moon_bamboo
    AppThemeId.ROSE_PLUM -> R.drawable.widget_background_rose_plum
    AppThemeId.NIGHT_BERRY -> R.drawable.widget_background_night_berry
    AppThemeId.AMOLED_BLACK -> R.drawable.widget_background_amoled_black
}

private const val TAG = "WidgetThemeStyle"
