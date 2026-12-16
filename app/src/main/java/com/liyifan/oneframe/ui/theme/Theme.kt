/*
[INPUT]: 依赖 androidx.compose.material3.MaterialTheme、androidx.compose.foundation.isSystemInDarkTheme、androidx.compose.runtime.CompositionLocalProvider；依赖同包的 AppThemeId.toPalette、LocalAppColors、toColorScheme、AppTypography、AppShapes；依赖 domain.AppThemeId
[OUTPUT]: 导出 OneFrameTheme（带主题切换与跟随系统深浅参数）可组合函数
[POS]: ui/theme 的唯一主题入口。MainActivity 传入设置中的 AppThemeId 与 followSystemTheme，切换时按系统深浅解析配对主题并同时更新 LocalAppColors 与 Material3 ColorScheme（浅色主题走 lightColorScheme，深色主题走 darkColorScheme）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.liyifan.oneframe.domain.AppThemeId

@Composable
fun OneFrameTheme(
    themeId: AppThemeId = AppThemeId.ZINC_LIGHT,
    followSystemTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveThemeId = if (followSystemTheme) {
        themeId.resolveThemeId(systemDark)
    } else {
        themeId
    }
    val colors = remember(effectiveThemeId) { effectiveThemeId.toPalette() }
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(
            colorScheme = remember(colors) { colors.toColorScheme() },
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
