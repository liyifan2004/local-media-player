/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 ScreenLayoutPolicy（横竖屏判断、自适应网格列数与音频封面尺寸）
[POS]: domain 层的横竖屏布局规则。首页/目录网格按宽度计算列数，播放器按横竖屏切换音频封面与控件布局。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

import kotlin.math.floor

object ScreenLayoutPolicy {
    fun isLandscape(widthDp: Float, heightDp: Float): Boolean = widthDp > heightDp

    fun gridColumns(widthDp: Float, minTileWidthDp: Float): Int =
        maxOf(2, floor(widthDp / minTileWidthDp).toInt())

    fun audioArtworkSizeDp(widthDp: Float, heightDp: Float): Int {
        if (!isLandscape(widthDp, heightDp)) return 196
        return if (heightDp >= 360f) 160 else maxOf(96, (heightDp * 0.375f).toInt())
    }
}
