/*
[INPUT]: 依赖 androidx.compose.ui.unit.dp 与 Dp
[OUTPUT]: 导出 AppComponentTokens（ButtonHeight 48dp、ChipMinHeight 44dp、IconButtonSize 48dp、CardBorderWidth 1dp、BadgeRadius 6dp）
[POS]: ui/theme 的组件级 token 真相源。按钮、芯片、图标按钮、描边与角标尺寸统一引用，避免界面散落魔法常量。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AppComponentTokens {
    /** 主/次按钮与顶部操作按钮高度。 */
    val ButtonHeight: Dp = 48.dp

    /** ChoiceChip 最小高度（可触达性下限）。 */
    val ChipMinHeight: Dp = 44.dp

    /** 独立图标按钮触达尺寸。 */
    val IconButtonSize: Dp = 48.dp

    /** 卡片/控件 1dp 边框宽度。 */
    val CardBorderWidth: Dp = 1.dp

    /** 角标与小容器圆角。 */
    val BadgeRadius: Dp = 6.dp
}
