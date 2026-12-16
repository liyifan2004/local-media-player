/*
[INPUT]: 依赖 androidx.compose.material3.MaterialTheme、同包的 AppDarkColorScheme、AppTypography、AppShapes
[OUTPUT]: 导出 LocalMediaPlayerTheme 可组合函数
[POS]: ui/theme 的唯一主题入口。MainActivity 在根部包裹所有界面，固定深色配色、字体层级与圆角形状。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun LocalMediaPlayerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
