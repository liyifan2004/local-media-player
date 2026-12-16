/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 ScreenWidthClass（COMPACT <600 / MEDIUM 600–840 / EXPANDED ≥840dp）与 ScreenLayoutPolicy（widthClass、themeGridColumns、contentMaxWidthDp、recentCardWidthDp、横竖屏判断、自适应网格列数与音频封面尺寸）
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

    /** 设置页主题网格列数：宽屏 expanded 用 4 列，其余 2 列。 */
    fun themeGridColumns(widthDp: Float): Int =
        if (widthClass(widthDp) == ScreenWidthClass.EXPANDED) 4 else 2

    fun isLandscape(widthDp: Float, heightDp: Float): Boolean = widthDp > heightDp

    fun gridColumns(widthDp: Float, minTileWidthDp: Float): Int =
        maxOf(2, floor(widthDp / minTileWidthDp).toInt())

    fun audioArtworkSizeDp(widthDp: Float, heightDp: Float): Int {
        if (!isLandscape(widthDp, heightDp)) return 196
        return if (heightDp >= 360f) 160 else maxOf(96, (heightDp * 0.375f).toInt())
    }
}
