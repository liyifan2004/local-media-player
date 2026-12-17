/*
[INPUT]: 依赖 Compose ui.unit.Dp 与 ui.theme.Spacing；不依赖 Android 运行时与 Material3
[OUTPUT]: 导出 MediaRowStackPolicy（compactWidthThreshold、largeFontScaleThreshold 与 shouldStackActions）
[POS]: ui/components 的平铺媒体行紧凑堆叠阈值唯一来源。搜索、收藏、历史、隐藏与目录列表容器按同一可用宽度和字体倍率计算一次紧凑标志并传入行；可用宽度低于 308dp 或字体倍率 ≥1.3 时把尾部操作移至正文下方。纯 JVM 规则，可直接单测。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.Spacing

internal object MediaRowStackPolicy {
    /** 行正文与尾部操作并排所需的最小可用宽度（176 + 128 + 4 = 308dp）。 */
    val compactWidthThreshold: Dp = Spacing.s176 + Spacing.s128 + Spacing.s4

    /** 触发尾部操作下移的字体倍率阈值（应用最大档 1.3×）。 */
    const val largeFontScaleThreshold: Float = 1.3f

    fun shouldStackActions(availableWidthDp: Float, fontScale: Float): Boolean =
        availableWidthDp < compactWidthThreshold.value || fontScale >= largeFontScaleThreshold
}
