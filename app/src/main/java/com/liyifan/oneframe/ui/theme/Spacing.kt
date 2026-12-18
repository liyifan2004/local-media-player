/*
[INPUT]: 依赖 androidx.compose.ui.unit.dp 与 Dp
[OUTPUT]: 导出 Spacing（4dp 基础间距阶梯）、AppSpacing（按格式塔关系定义的产品语义间距，含紧凑控件组间距 compactControlGap）
[POS]: ui/theme 的全局间距唯一真相源。所有 padding / 间距 / Spacer 只引用 Spacing 或 AppSpacing，禁止界面散落任意 dp 间距。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 4dp 基础网格阶梯（4 的倍数）。 */
object Spacing {
    val none: Dp = 0.dp
    val s4: Dp = 4.dp
    val s8: Dp = 8.dp
    val s12: Dp = 12.dp
    val s16: Dp = 16.dp
    val s20: Dp = 20.dp
    val s24: Dp = 24.dp
    val s28: Dp = 28.dp
    val s32: Dp = 32.dp
    val s36: Dp = 36.dp
    val s40: Dp = 40.dp
    val s44: Dp = 44.dp
    val s48: Dp = 48.dp
    val s52: Dp = 52.dp
    val s56: Dp = 56.dp
    val s60: Dp = 60.dp
    val s64: Dp = 64.dp
    val s72: Dp = 72.dp
    val s80: Dp = 80.dp
    val s96: Dp = 96.dp
    val s104: Dp = 104.dp
    val s112: Dp = 112.dp
    val s128: Dp = 128.dp
    val s176: Dp = 176.dp
}

/**
 * 语义化间距，按格式塔原则赋值：
 * - 接近性：组内强关联用 tightGap(4) / inlineGap(8)，组件之间用 controlGap(8) / itemGap(12)。
 * - 相似性：同角色容器复用同一 cardPadding(16) 与 cardGap(12)。
 * - 连续性与对齐：所有页面统一 screenHorizontal(16) 作为栅格基线。
 * - 共同区域：卡片内部 16，嵌套子块 12，卡片与独立区块间 16，大区块间 24。
 * - 图底关系：底部弹层左右 20、底部 24，将弹层与底层页面区分开。
 */
object AppSpacing {
    /** 页面左右栅格基线（16） */
    val screenHorizontal: Dp = Spacing.s16

    /** 顶栏下首块内容起始（4） */
    val screenTop: Dp = Spacing.s4

    /** 列表底部安全留白（32） */
    val screenBottom: Dp = Spacing.s32

    /** 独立大区块之间（24，如主题区 → 播放区） */
    val sectionGap: Dp = Spacing.s24

    /** 区块标题与其内容之间（12） */
    val sectionHeaderGap: Dp = Spacing.s12

    /** 独立卡片/模块之间（16） */
    val blockGap: Dp = Spacing.s16

    /** 网格与同级列表项之间（12） */
    val cardGap: Dp = Spacing.s12

    /** 卡片内边距（16） */
    val cardPadding: Dp = Spacing.s16

    /** 紧凑卡片/列表行内边距（12） */
    val cardPaddingCompact: Dp = Spacing.s12

    /** 图标与文字等强关联行内间距（8） */
    val inlineGap: Dp = Spacing.s8

    /** 标题与副标题等极强关联间距（4） */
    val tightGap: Dp = Spacing.s4

    /** 按钮组/控件组之间（8） */
    val controlGap: Dp = Spacing.s8

    /** 窄宽播放器中心控制组紧凑按钮间距（4） */
    val compactControlGap: Dp = Spacing.s4

    /** 底部弹层左右内边距（20） */
    val sheetHorizontal: Dp = Spacing.s20

    /** 底部弹层底部内边距（24） */
    val sheetBottom: Dp = Spacing.s24

    /** 弹层标题与说明（4） */
    val sheetTitleGap: Dp = Spacing.s4

    /** 弹层内选项之间（8） */
    val sheetOptionGap: Dp = Spacing.s8
}
