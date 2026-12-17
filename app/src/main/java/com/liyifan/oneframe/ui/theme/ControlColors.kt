/*
[INPUT]: 依赖 Compose Material3（SwitchDefaults、SwitchColors）、runtime Composable 与 ui.graphics.Color；依赖同包 appColors、AppColors、MediaOverlayTokens
[OUTPUT]: 导出 @Composable appSwitchColors() 统一开关配色、MediaPrimaryButtonColors 数据类与 AppColors.mediaPrimaryButtonColors(onMediaOverlay) token 解析函数
[POS]: ui/theme 的控件配色唯一入口。设置页与播放器弹层的 Switch 共用 appSwitchColors()：关闭轨道边框用 textTertiary、开启轨道与边框用 accent、滑块分别用 textTertiary 与 onAccent，保证关闭/开启边界对表面层 ≥3:1。mediaPrimaryButtonColors 区分媒体覆盖层（白底 82% + PlayIconInk 图标）与主题表面（accent 底 + onAccent 图标），修复浅色音频页白色主播放键与浅底融为一体的对比度缺陷。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun appSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = appColors.onAccent,
    checkedTrackColor = appColors.accent,
    checkedBorderColor = appColors.accent,
    uncheckedThumbColor = appColors.textTertiary,
    uncheckedTrackColor = appColors.surfaceHigh,
    uncheckedBorderColor = appColors.textTertiary,
)

/** 播放器主播放/暂停键的三色 token：底色、前景 icon 色与 1dp 描边色。 */
data class MediaPrimaryButtonColors(
    val background: Color,
    val foreground: Color,
    val border: Color,
)

/**
 * 播放器 72dp 主播放键的语义配色。
 * - onMediaOverlay = true（视频透明覆盖层）：固定 82% 白底 + PlayIconInk 图标，不随主题反转为暗色。
 * - onMediaOverlay = false（浅色/深色音频页等主题表面）：主题 accent 底 + onAccent 图标，
 *   accent 对 background/surfaceElevated 的既有非文本对比 ≥3:1，避免白色圆与浅底融为一体。
 */
fun AppColors.mediaPrimaryButtonColors(onMediaOverlay: Boolean): MediaPrimaryButtonColors =
    if (onMediaOverlay) {
        MediaPrimaryButtonColors(
            background = MediaOverlayTokens.OverlayPlayButtonBackground,
            foreground = MediaOverlayTokens.PlayIconInk,
            border = Color.Transparent,
        )
    } else {
        MediaPrimaryButtonColors(
            background = accent,
            foreground = onAccent,
            border = accent,
        )
    }
