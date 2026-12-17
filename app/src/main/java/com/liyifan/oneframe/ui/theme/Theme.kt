/*
[INPUT]: 依赖 android.content.Context、android.provider.Settings、androidx.compose.animation.animateColor、androidx.compose.animation.core.tween、androidx.compose.animation.core.updateTransition、androidx.compose.material3.MaterialTheme、androidx.compose.foundation.isSystemInDarkTheme、androidx.compose.foundation.LocalIndication、androidx.compose.runtime.CompositionLocalProvider、androidx.compose.runtime.getValue、androidx.compose.ui.platform.LocalContext、androidx.compose.ui.platform.LocalDensity、androidx.compose.ui.unit.Density；依赖同包的 AppThemeId.toPalette、withHighContrast、LocalAppColors、toColorScheme、AppTypography、AppShapes、AppFocusIndication、MotionDuration、computeCombinedFontScale；依赖 domain.AppThemeId；依赖 ui.components.rememberTelevisionDevice、rememberTelevisionOrKeyboardInput
[OUTPUT]: 导出 OneFrameTheme(themeId, followSystemTheme, fontScale) 可组合函数
[POS]: ui/theme 的唯一主题入口。MainActivity 传入设置中的 AppThemeId、followSystemTheme 与 fontScale，切换时按系统深浅解析配对主题并同时更新 LocalAppColors 与 Material3 ColorScheme（浅色主题走 lightColorScheme，深色主题走 darkColorScheme）；在 MaterialTheme 内容层注入 LocalIndication 为 drawPressOverlay = true 的 AppFocusIndication，让 foundation clickable/combinedClickable/selectable/toggleable 获得焦点描边与按压覆盖层，同时不触碰 Material3 组件自带的 ripple；经 LocalDensity 把系统密度与系统字体缩放乘以夹取到 0.8–1.4 的应用倍率，TV 设备额外叠加 1.2× 且叠加后总字体倍率封顶 2.0×（保留系统 200% 可读性，避免 1.3× 叠加成 2.6× 裁切布局），仅放大 sp 文字而 dp 布局不变，且不覆盖其他 CompositionLocalProvider；TV/键盘输入下向 AppFocusIndication 启用 enhancedForTv 焦点增强。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput

private const val HIGH_TEXT_CONTRAST_KEY = "high_text_contrast_enabled"

@Composable
private fun animatedColors(target: AppColors): AppColors {
    val transition = updateTransition(targetState = target, label = "theme-colors")
    val spec = tween<androidx.compose.ui.graphics.Color>(durationMillis = MotionDuration.Comfortable)
    val background by transition.animateColor(transitionSpec = { spec }) { it.background }
    val surface by transition.animateColor(transitionSpec = { spec }) { it.surface }
    val surfaceElevated by transition.animateColor(transitionSpec = { spec }) { it.surfaceElevated }
    val surfaceHigh by transition.animateColor(transitionSpec = { spec }) { it.surfaceHigh }
    val outline by transition.animateColor(transitionSpec = { spec }) { it.outline }
    val borderSubtle by transition.animateColor(transitionSpec = { spec }) { it.borderSubtle }
    val accent by transition.animateColor(transitionSpec = { spec }) { it.accent }
    val onAccent by transition.animateColor(transitionSpec = { spec }) { it.onAccent }
    val accentContainer by transition.animateColor(transitionSpec = { spec }) { it.accentContainer }
    val onAccentContainer by transition.animateColor(transitionSpec = { spec }) { it.onAccentContainer }
    val warning by transition.animateColor(transitionSpec = { spec }) { it.warning }
    val error by transition.animateColor(transitionSpec = { spec }) { it.error }
    val textPrimary by transition.animateColor(transitionSpec = { spec }) { it.textPrimary }
    val textSecondary by transition.animateColor(transitionSpec = { spec }) { it.textSecondary }
    val textTertiary by transition.animateColor(transitionSpec = { spec }) { it.textTertiary }
    return AppColors(
        isLight = target.isLight,
        background = background,
        surface = surface,
        surfaceElevated = surfaceElevated,
        surfaceHigh = surfaceHigh,
        outline = outline,
        borderSubtle = borderSubtle,
        accent = accent,
        onAccent = onAccent,
        accentContainer = accentContainer,
        onAccentContainer = onAccentContainer,
        warning = warning,
        error = error,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textTertiary = textTertiary,
    )
}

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
    val context = LocalContext.current
    val highTextContrast = remember(context) {
        val resolver = context.contentResolver
        val secure = runCatching {
            Settings.Secure.getInt(resolver, HIGH_TEXT_CONTRAST_KEY, 0)
        }.getOrDefault(0)
        val global = runCatching {
            Settings.Global.getInt(resolver, HIGH_TEXT_CONTRAST_KEY, 0)
        }.getOrDefault(0)
        secure == 1 || global == 1
    }
    val targetColors = remember(effectiveThemeId, highTextContrast) {
        effectiveThemeId.toPalette().withHighContrast(highTextContrast)
    }
    val colors = animatedColors(targetColors)
    val baseDensity = LocalDensity.current
    val television = rememberTelevisionDevice()
    val televisionOrKeyboard = rememberTelevisionOrKeyboardInput()
    val combinedFontScale = remember(baseDensity.fontScale, fontScale, television) {
        computeCombinedFontScale(
            systemFontScale = baseDensity.fontScale,
            themeFontScale = fontScale,
            television = television,
        )
    }
    val scaledDensity = remember(baseDensity.density, combinedFontScale) {
        Density(
            density = baseDensity.density,
            fontScale = combinedFontScale,
        )
    }
    val focusIndication = remember(colors, televisionOrKeyboard) {
        AppFocusIndication(
            accentColor = colors.accent,
            onAccentColor = colors.onAccent,
            drawPressOverlay = true,
            enhancedForTv = televisionOrKeyboard,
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
