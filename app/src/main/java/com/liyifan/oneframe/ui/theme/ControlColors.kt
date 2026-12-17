/*
[INPUT]: 依赖 Compose Material3（SwitchDefaults/SwitchColors、CheckboxDefaults/CheckboxColors、RadioButtonDefaults/RadioButtonColors、SliderDefaults/SliderColors、OutlinedTextFieldDefaults/TextFieldColors）、runtime Composable 与 ui.graphics.Color；依赖同包 appColors、controlBorder、AppColors、MediaOverlayTokens
[OUTPUT]: 导出 @Composable appSwitchColors() 统一开关配色、appCheckboxColors()、appRadioButtonColors()、appSliderColors() 表单控件配色、appOutlinedTextFieldColors() 统一输入框配色、MediaPrimaryButtonColors 数据类与 AppColors.mediaPrimaryButtonColors(onMediaOverlay) token 解析函数
[POS]: ui/theme 的控件配色唯一入口。Switch 关闭轨道边框用 textTertiary、开启轨道与边框用 accent、滑块分别用 textTertiary 与 onAccent；Checkbox 选中/未选/勾选标记用 accent/textSecondary/onAccent；RadioButton 选中/未选用 accent/textSecondary；Slider 滑块与激活轨道用 accent、未激活轨道用高对比 inactiveTrack（对 surface/background/surfaceElevated ≥3:1，与 accent 以亮度/彩度区分，双色进度组件另用 inactiveTrackSeparator 分隔）；输入框统一 surfaceElevated 容器、controlBorder 未聚焦边框、accent 聚焦边框与光标、error 错误边框/标签/图标，均保证非文本对比 ≥3:1。mediaPrimaryButtonColors 区分媒体覆盖层（白底 82% + PlayIconInk 图标）与主题表面（accent 底 + onAccent 图标）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.RadioButtonColors
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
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

@Composable
fun appCheckboxColors(): CheckboxColors = CheckboxDefaults.colors(
    checkedColor = appColors.accent,
    uncheckedColor = appColors.textSecondary,
    checkmarkColor = appColors.onAccent,
)

@Composable
fun appRadioButtonColors(): RadioButtonColors = RadioButtonDefaults.colors(
    selectedColor = appColors.accent,
    unselectedColor = appColors.textSecondary,
)

@Composable
fun appSliderColors(): SliderColors = SliderDefaults.colors(
    thumbColor = appColors.accent,
    activeTrackColor = appColors.accent,
    inactiveTrackColor = appColors.inactiveTrack,
)

@Composable
fun appOutlinedTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = appColors.textPrimary,
    unfocusedTextColor = appColors.textPrimary,
    disabledTextColor = appColors.textTertiary,
    errorTextColor = appColors.textPrimary,
    focusedContainerColor = appColors.surfaceElevated,
    unfocusedContainerColor = appColors.surfaceElevated,
    disabledContainerColor = appColors.surfaceElevated,
    errorContainerColor = appColors.surfaceElevated,
    cursorColor = appColors.accent,
    errorCursorColor = appColors.error,
    focusedBorderColor = appColors.accent,
    unfocusedBorderColor = appColors.controlBorder,
    disabledBorderColor = appColors.borderSubtle,
    errorBorderColor = appColors.error,
    focusedLabelColor = appColors.textSecondary,
    unfocusedLabelColor = appColors.textTertiary,
    disabledLabelColor = appColors.textTertiary,
    errorLabelColor = appColors.error,
    focusedPlaceholderColor = appColors.textTertiary,
    unfocusedPlaceholderColor = appColors.textTertiary,
    disabledPlaceholderColor = appColors.textTertiary,
    focusedLeadingIconColor = appColors.textSecondary,
    unfocusedLeadingIconColor = appColors.textSecondary,
    disabledLeadingIconColor = appColors.textTertiary,
    errorLeadingIconColor = appColors.error,
    focusedTrailingIconColor = appColors.textSecondary,
    unfocusedTrailingIconColor = appColors.textSecondary,
    disabledTrailingIconColor = appColors.textTertiary,
    errorTrailingIconColor = appColors.error,
    focusedSupportingTextColor = appColors.textTertiary,
    unfocusedSupportingTextColor = appColors.textTertiary,
    disabledSupportingTextColor = appColors.textTertiary,
    errorSupportingTextColor = appColors.error,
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
