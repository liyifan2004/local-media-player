/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 FoldDisplayState（FLAT/HALF_OPENED）、FoldDisplayOrientation（HORIZONTAL/VERTICAL）、FoldDisplayFeature、FoldTabletopPartition 与 FoldablePosturePolicy.resolveTabletopPartition(features, windowHeightPx)
[POS]: domain 层的折叠屏姿态分区纯规则。读取窗口折叠特征后仅当 HALF_OPENED 且水平铰链（tabletop）时返回上下分区与铰链带像素边界，非折叠屏、竖直铰链与平坦态返回 avoidHinge=false 保持既有布局。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

enum class FoldDisplayState {
    FLAT,
    HALF_OPENED,
}

enum class FoldDisplayOrientation {
    HORIZONTAL,
    VERTICAL,
}

data class FoldDisplayFeature(
    val state: FoldDisplayState,
    val orientation: FoldDisplayOrientation,
    val boundsStartPx: Int,
    val boundsEndPx: Int,
)

data class FoldTabletopPartition(
    val avoidHinge: Boolean = false,
    val hingeTopPx: Int = 0,
    val hingeBottomPx: Int = 0,
    val topPaneHeightPx: Int = 0,
    val bottomPaneHeightPx: Int = 0,
)

object FoldablePosturePolicy {
    fun resolveTabletopPartition(
        features: List<FoldDisplayFeature>,
        windowHeightPx: Int,
    ): FoldTabletopPartition {
        if (features.isEmpty() || windowHeightPx <= 0) return FoldTabletopPartition()
        val tabletop = features.firstOrNull { feature ->
            feature.state == FoldDisplayState.HALF_OPENED &&
                feature.orientation == FoldDisplayOrientation.HORIZONTAL
        } ?: return FoldTabletopPartition()
        val hingeTop = tabletop.boundsStartPx.coerceIn(0, windowHeightPx)
        val hingeBottom = tabletop.boundsEndPx.coerceIn(hingeTop, windowHeightPx)
        val topPaneHeight = hingeTop
        val bottomPaneHeight = windowHeightPx - hingeBottom
        if (topPaneHeight <= 0 || bottomPaneHeight <= 0) return FoldTabletopPartition()
        return FoldTabletopPartition(
            avoidHinge = true,
            hingeTopPx = hingeTop,
            hingeBottomPx = hingeBottom,
            topPaneHeightPx = topPaneHeight,
            bottomPaneHeightPx = bottomPaneHeight,
        )
    }
}
