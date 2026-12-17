/*
[INPUT]: 依赖 Compose Material3 CircularProgressIndicator、runtime Composable、ui.Modifier、ui.graphics.Color、ui.unit.Dp；依赖 ui.theme 的 AppComponentTokens 与 appColors
[OUTPUT]: 导出 AppSpinner（Small/Medium/Large 三档尺寸与线宽的加载指示器）与 AppSpinnerDefaults 常量
[POS]: ui/components 的加载指示器统一组件。按钮内加载、行内/卡片加载与页面级延迟加载统一引用三档尺寸与线宽 token，避免各处内联 CircularProgressIndicator 尺寸散落；自身不声明 liveRegion，需要单次播报的调用方经 clearAndSetSemantics 组合描述（DelayedLoadingIndicator / AppPrimaryButton 已处理）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.appColors

object AppSpinnerDefaults {
    val SmallSize: Dp = AppComponentTokens.SpinnerSmallSize
    val SmallStroke: Dp = AppComponentTokens.SpinnerSmallStroke
    val MediumSize: Dp = AppComponentTokens.SpinnerMediumSize
    val MediumStroke: Dp = AppComponentTokens.SpinnerMediumStroke
    val LargeSize: Dp = AppComponentTokens.SpinnerLargeSize
    val LargeStroke: Dp = AppComponentTokens.SpinnerLargeStroke
}

@Composable
fun AppSpinner(
    modifier: Modifier = Modifier,
    size: Dp = AppSpinnerDefaults.MediumSize,
    strokeWidth: Dp = AppSpinnerDefaults.MediumStroke,
    color: Color = appColors.accent,
) {
    CircularProgressIndicator(
        color = color,
        strokeWidth = strokeWidth,
        modifier = modifier.size(size),
    )
}
