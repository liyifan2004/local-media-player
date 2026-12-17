/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 ScreenWidthClass（COMPACT <600 / MEDIUM 600–840 / EXPANDED ≥840dp）与 ScreenLayoutPolicy（widthClass、themeGridColumns(widthDp, fontScale)、THEME_GRID_LARGE_FONT_SCALE、contentMaxWidthDp、recentCardWidthDp、横竖屏判断、扣除页面水平内边距与列间距的自适应网格列数、音频封面尺寸）
[POS]: domain 层的横竖屏布局规则。首页/目录网格按宽度计算列数，播放器按横竖屏切换音频封面与控件布局。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import kotlin.math.floor

enum class ScreenWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

object ScreenLayoutPolicy {
    const val COMPACT_MAX_WIDTH_DP: Float = 600f
    const val MEDIUM_MAX_WIDTH_DP: Float = 840f

    fun widthClass(widthDp: Float): ScreenWidthClass = when {
        widthDp < COMPACT_MAX_WIDTH_DP -> ScreenWidthClass.COMPACT
        widthDp < MEDIUM_MAX_WIDTH_DP -> ScreenWidthClass.MEDIUM
        else -> ScreenWidthClass.EXPANDED
    }

    /** 内容区最大宽度：expanded 宽度限制 840dp 可读行宽，其余占满可用宽度。 */
    const val WIDE_CONTENT_MAX_WIDTH_DP: Int = 840

    fun contentMaxWidthDp(widthDp: Float): Int? =
        if (widthClass(widthDp) == ScreenWidthClass.EXPANDED) WIDE_CONTENT_MAX_WIDTH_DP else null

    /** 首页横向轨道卡片宽度：随字体倍率放大，避免大字号标题过度压缩。 */
    fun recentCardWidthDp(fontScale: Float): Int = when {
        fontScale >= 1.25f -> 208
        fontScale >= 1.1f -> 188
        else -> 168
    }

    /** 主题网格降为单列的大字体倍率阈值（约 200% 系统字号或应用超大字号叠加）。 */
    const val THEME_GRID_LARGE_FONT_SCALE: Float = 1.5f

    /** 设置页主题网格列数：大字体倍率降为单列避免标题截断，宽屏 expanded 用 4 列，其余 2 列。 */
    fun themeGridColumns(widthDp: Float, fontScale: Float = 1f): Int = when {
        fontScale >= THEME_GRID_LARGE_FONT_SCALE -> 1
        widthClass(widthDp) == ScreenWidthClass.EXPANDED -> 4
        else -> 2
    }

    fun isLandscape(widthDp: Float, heightDp: Float): Boolean = widthDp > heightDp

    /** 页面左右栅格内边距合计（两侧各 16dp），与 AppSpacing.screenHorizontal 保持一致。 */
    const val GRID_HORIZONTAL_PADDING_DP: Float = 32f

    /** 网格列间间距（12dp），与 AppSpacing.cardGap 保持一致。 */
    const val GRID_SPACING_DP: Float = 12f

    /**
     * 自适应网格列数：先扣除页面左右内边距，再按「列宽 + 列间距」计算可容纳列数，
     * 保证每列实际可用宽度不低于 minTileWidthDp；窄屏最少两列。
     */
    fun gridColumns(
        widthDp: Float,
        minTileWidthDp: Float,
        horizontalPaddingDp: Float = GRID_HORIZONTAL_PADDING_DP,
        spacingDp: Float = GRID_SPACING_DP,
    ): Int {
        if (minTileWidthDp <= 0f) return 2
        val availableWidthDp = widthDp - horizontalPaddingDp
        if (availableWidthDp <= 0f) return 2
        val safeSpacing = spacingDp.coerceAtLeast(0f)
        val columns = floor((availableWidthDp + safeSpacing) / (minTileWidthDp + safeSpacing)).toInt()
        return columns.coerceAtLeast(2)
    }

    fun audioArtworkSizeDp(widthDp: Float, heightDp: Float): Int {
        if (!isLandscape(widthDp, heightDp)) return 196
        return if (heightDp >= 360f) 160 else maxOf(96, (heightDp * 0.375f).toInt())
    }
}
