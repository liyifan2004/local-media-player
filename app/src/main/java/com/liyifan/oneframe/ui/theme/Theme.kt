/*
[INPUT]: 依赖 androidx.compose.material3.MaterialTheme、androidx.compose.foundation.isSystemInDarkTheme、androidx.compose.foundation.LocalIndication、androidx.compose.runtime.CompositionLocalProvider、androidx.compose.ui.platform.LocalDensity、androidx.compose.ui.unit.Density；依赖同包的 AppThemeId.toPalette、LocalAppColors、toColorScheme、AppTypography、AppShapes、AppFocusIndication；依赖 domain.AppThemeId、FontScalePolicy
[OUTPUT]: 导出 OneFrameTheme(themeId, followSystemTheme, fontScale) 可组合函数
[POS]: ui/theme 的唯一主题入口。MainActivity 传入设置中的 AppThemeId、followSystemTheme 与 fontScale，切换时按系统深浅解析配对主题并同时更新 LocalAppColors 与 Material3 ColorScheme（浅色主题走 lightColorScheme，深色主题走 darkColorScheme）；在 MaterialTheme 内容层注入 LocalIndication 为 drawPressOverlay = true 的 AppFocusIndication，让 foundation clickable/combinedClickable/selectable/toggleable 获得焦点描边与按压覆盖层，同时不触碰 Material3 组件自带的 ripple；经 LocalDensity 把系统密度与系统字体缩放乘以夹取到 0.8–1.4 的应用倍率，仅放大 sp 文字而 dp 布局不变，且不覆盖其他 CompositionLocalProvider。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.FontScalePolicy

@Composable
fun OneFrameTheme(
    themeId: AppThemeId = AppThemeId.ZINC_LIGHT,
    followSystemTheme: Boolean = false,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveThemeId = if (followSystemTheme) {
        themeId.resolveThemeId(systemDark)
    } else {
        themeId
    }
    val colors = remember(effectiveThemeId) { effectiveThemeId.toPalette() }
    val baseDensity = LocalDensity.current
    val effectiveFontScale = FontScalePolicy.clampedThemeScale(fontScale)
    val scaledDensity = remember(baseDensity.density, baseDensity.fontScale, effectiveFontScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * effectiveFontScale,
        )
    }
    val focusIndication = remember(colors) {
        AppFocusIndication(
            accentColor = colors.accent,
            onAccentColor = colors.onAccent,
            drawPressOverlay = true,
        )
    }
    CompositionLocalProvider(
        LocalAppColors provides colors,
        LocalDensity provides scaledDensity,
    ) {
        MaterialTheme(
            colorScheme = remember(colors) { colors.toColorScheme() },
            typography = AppTypography,
            shapes = AppShapes,
        ) {
            CompositionLocalProvider(LocalIndication provides focusIndication) {
                content()
            }
        }
    }
}
