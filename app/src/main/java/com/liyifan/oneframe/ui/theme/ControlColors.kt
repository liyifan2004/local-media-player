/*
[INPUT]: 依赖 Compose Material3（SwitchDefaults、SwitchColors）与 runtime Composable；依赖同包 appColors
[OUTPUT]: 导出 @Composable appSwitchColors() 统一开关配色
[POS]: ui/theme 的控件配色唯一入口。设置页与播放器弹层的 Switch 共用它：关闭轨道边框用 textTertiary、开启轨道与边框用 accent、滑块分别用 textTertiary 与 onAccent，保证关闭/开启边界对表面层 ≥3:1。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable

@Composable
fun appSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = appColors.onAccent,
    checkedTrackColor = appColors.accent,
    checkedBorderColor = appColors.accent,
    uncheckedThumbColor = appColors.textTertiary,
    uncheckedTrackColor = appColors.surfaceHigh,
    uncheckedBorderColor = appColors.textTertiary,
)
