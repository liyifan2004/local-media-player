/*
[INPUT]: 依赖 androidx.compose.ui.graphics.Color
[OUTPUT]: 导出全部界面颜色常量与 darkColorScheme
[POS]: ui/theme 的颜色真相源。所有界面只引用这里的 MaterialTheme.colorScheme，不直接写十六进制色值。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

val AppBackground = Color(0xFF0E1116)
val AppSurface = Color(0xFF141A22)
val AppSurfaceVariant = Color(0xFF1E2733)
val AppAccent = Color(0xFF4CC9F0)
val AppAccentDim = Color(0xFF123B4A)
val AppTextPrimary = Color(0xFFE6EDF3)
val AppTextSecondary = Color(0xFF9AA7B5)
val AppOutline = Color(0xFF354150)
val AppWarning = Color(0xFFF4A261)
val AppError = Color(0xFFFF6B6B)
val AppGradientStart = Color(0xFF14566B)
val AppGradientEnd = Color(0xFF2A3A73)
val AppGradientAccent = Color(0xFF7FE3FF)
val AppOnGradient = Color(0xFFF2FAFF)
val AppOverlayScrim = Color(0x99000000)

val AppDarkColorScheme = darkColorScheme(
    primary = AppAccent,
    onPrimary = Color(0xFF052430),
    primaryContainer = AppAccentDim,
    onPrimaryContainer = Color(0xFFBDEBFA),
    secondary = AppWarning,
    onSecondary = Color(0xFF2E1A05),
    background = AppBackground,
    onBackground = AppTextPrimary,
    surface = AppSurface,
    onSurface = AppTextPrimary,
    surfaceVariant = AppSurfaceVariant,
    onSurfaceVariant = AppTextSecondary,
    outline = AppOutline,
    error = AppError,
    onError = Color(0xFF2B0606),
)
