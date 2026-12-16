/*
[INPUT]: 依赖 androidx.compose.material3.MaterialTheme、androidx.compose.runtime.CompositionLocalProvider；依赖同包的 AppThemeId.toPalette、LocalAppColors、toColorScheme、AppTypography、AppShapes；依赖 domain.AppThemeId
[OUTPUT]: 导出 OneFrameTheme（带主题切换参数）可组合函数
[POS]: ui/theme 的唯一主题入口。MainActivity 传入设置中的 AppThemeId，切换时同时更新 LocalAppColors 与 Material3 ColorScheme（浅色主题走 lightColorScheme，深色主题走 darkColorScheme）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.liyifan.oneframe.domain.AppThemeId

@Composable
fun OneFrameTheme(
    themeId: AppThemeId = AppThemeId.ZINC_LIGHT,
    content: @Composable () -> Unit,
) {
    val colors = remember(themeId) { themeId.toPalette() }
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(
            colorScheme = remember(colors) { colors.toColorScheme() },
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
