/*
[INPUT]: 依赖 androidx.compose.ui.unit.dp 与 Dp
[OUTPUT]: 导出 AppComponentTokens（ButtonHeight 48dp、ButtonCornerRadius 10dp、FieldLeadingIconSize 20dp、ChipMinHeight 48dp、IconButtonSize 48dp、CardBorderWidth 1dp、SelectionBorderWidth 2dp、BadgeRadius 6dp、ProgressHeight 4dp、ProgressThinHeight 2dp、MenuShadowElevation 3dp、Spinner 小/中/大三档尺寸与线宽、ScrubBubbleWidth 76dp/ScrubBubblePreviewWidth 188dp/ScrubPreviewWidth 176dp/ScrubPreviewHeight 99dp/ScrubPreviewLift 140dp）、AppLayout（页面左右/底部基线、顶栏分隔线间距、分组 inset）、AppList（列表行最小高度/内边距/行距/媒体缩略图尺寸）、AppCard（卡片内边距与行内边距）、AppSettingsLayout（设置一级菜单与入口行尺寸）、AppPlayerLayout（播放器布局保留尺寸）
[POS]: ui/theme 的组件级 token 真相源。按钮、芯片、图标按钮、描边与角标尺寸统一引用，避免界面散落魔法常量。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AppComponentTokens {
    /** 主/次按钮与顶部操作按钮高度。 */
    val ButtonHeight: Dp = 48.dp

    /** ChoiceChip 最小高度（与全局 48dp 触控基线一致）。 */
    val ChipMinHeight: Dp = 48.dp

    /** 独立图标按钮触达尺寸。 */
    val IconButtonSize: Dp = 48.dp

    /** 卡片/控件 1dp 边框宽度。 */
    val CardBorderWidth: Dp = 1.dp

    /** 选中态强调边框宽度（跨页面统一的选中描边）。 */
    val SelectionBorderWidth: Dp = 2.dp

    /** 角标与小容器圆角。 */
    val BadgeRadius: Dp = 6.dp

    /** 按钮圆角（与 MaterialTheme.shapes.small 的 10dp 一致）。 */
    val ButtonCornerRadius: Dp = 10.dp

    /** 输入框前置/后置图标标准尺寸。 */
    val FieldLeadingIconSize: Dp = AppIconSize.s20

    /** 媒体卡与更新进度条标准高度。 */
    val ProgressHeight: Dp = 4.dp

    /** 常驻播放细进度条高度。 */
    val ProgressThinHeight: Dp = 2.dp

    /** 下拉菜单投影（M3 菜单 3dp 例外）。 */
    val MenuShadowElevation: Dp = 3.dp

    /** 按钮内加载指示器。 */
    val SpinnerSmallSize: Dp = AppIconSize.s18
    val SpinnerSmallStroke: Dp = 2.dp

    /** 行内/卡片加载指示器。 */
    val SpinnerMediumSize: Dp = AppIconSize.s24
    val SpinnerMediumStroke: Dp = 2.5.dp

    /** 页面级加载指示器。 */
    val SpinnerLargeSize: Dp = 40.dp
    val SpinnerLargeStroke: Dp = 3.dp

    /** 进度条拖动时间气泡宽度（纯时间文案）。 */
    val ScrubBubbleWidth: Dp = 76.dp

    /** 含帧预览时的时间气泡宽度。 */
    val ScrubBubblePreviewWidth: Dp = 188.dp

    /** 帧预览缩略图尺寸。 */
    val ScrubPreviewWidth: Dp = 176.dp
    val ScrubPreviewHeight: Dp = 99.dp

    /** 含帧预览气泡相对进度条的上移距离。 */
    val ScrubPreviewLift: Dp = 140.dp
}

/** 页面级布局基线。 */
object AppLayout {
    val screenHorizontal: Dp = AppSpacing.screenHorizontal
    val screenBottom: Dp = AppSpacing.screenBottom
    val topBarDividerGap: Dp = Spacing.s8
    val groupedInset: Dp = Spacing.s8
    val rowContentInset: Dp = Spacing.s8
}

/** 列表与媒体行统一尺寸。 */
object AppList {
    val rowMinHeight: Dp = 52.dp
    val rowPaddingHorizontal: Dp = Spacing.s8
    val rowPaddingVertical: Dp = Spacing.s8
    val rowGapCompact: Dp = Spacing.s4
    val rowGapCard: Dp = AppSpacing.cardGap
    val mediaThumbWidth: Dp = 112.dp
    val mediaThumbHeight: Dp = 63.dp
    val compactThumbWidth: Dp = 84.dp
    val compactThumbHeight: Dp = 48.dp
}

/** 卡片统一内边距。 */
object AppCard {
    val padding: Dp = AppSpacing.cardPadding
    val paddingDense: Dp = AppSpacing.cardPaddingCompact
    val rowPaddingHorizontal: Dp = Spacing.s16
    val rowPaddingVertical: Dp = Spacing.s12
}

/** 设置页列表与入口行统一尺寸。 */
object AppSettingsLayout {
    val menuRowMinHeight: Dp = 56.dp
    val menuRowPaddingHorizontal: Dp = Spacing.s16
    val menuRowPaddingVertical: Dp = Spacing.s12
    val menuRowGap: Dp = AppSpacing.cardGap
    val entryRowMinHeight: Dp = 52.dp
    val entryRowPaddingVertical: Dp = Spacing.s12
    val entryRowPaddingHorizontal: Dp = Spacing.s16
}

/** 播放器专用布局保留尺寸。 */
object AppPlayerLayout {
    val topClearance: Dp = 56.dp
    val contentHorizontal: Dp = 24.dp
    val bottomReserved: Dp = 148.dp
    val topControlsClearance: Dp = 44.dp
}
