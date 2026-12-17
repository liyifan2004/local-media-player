/*
[INPUT]: 依赖 androidx.compose.ui.unit.dp 与 Dp
[OUTPUT]: 导出 AppIconSize（s12/s14/s16/s18/s20/s22/s24/s28/s32/s36/s40/s44/s48）图标尺寸 token 与 inline/compact/standard/large/extraLarge 语义别名
[POS]: ui/theme 的图标尺寸唯一真相源。界面图标统一引用 AppIconSize，DesignSystemGateTest 禁止界面继续散落数字 dp 图标尺寸。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AppIconSize {
    val s12: Dp = 12.dp
    val s14: Dp = 14.dp
    val s16: Dp = 16.dp
    val s18: Dp = 18.dp
    val s20: Dp = 20.dp
    val s22: Dp = 22.dp
    val s24: Dp = 24.dp
    val s28: Dp = 28.dp
    val s32: Dp = 32.dp
    val s36: Dp = 36.dp
    val s40: Dp = 40.dp
    val s44: Dp = 44.dp
    val s48: Dp = 48.dp

    /** 行内提示图标（16dp）。 */
    val inline: Dp = s16

    /** 紧凑图标（20dp）。 */
    val compact: Dp = s20

    /** 标准图标（24dp）。 */
    val standard: Dp = s24

    /** 大图标（28dp）。 */
    val large: Dp = s28

    /** 特大图标（36dp）。 */
    val extraLarge: Dp = s36
}
