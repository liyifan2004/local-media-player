/*
[INPUT]: 依赖 Compose foundation（clickable、interaction.MutableInteractionSource、layout.Box、layout.size）、Material3（LocalContentColor、minimumInteractiveComponentSize）、runtime（Composable、CompositionLocalProvider、remember）、ui（Modifier、Alignment）、ui.unit.Dp、semantics.Role；依赖 ui.theme（AppComponentTokens、appColors、rememberAppFocusIndication、tvFocusScale）与同包 AppTooltip、InputDeviceFocus.interactivePointerIcon
[OUTPUT]: 导出 internal 的 AppFocusIconButton(onClick, modifier, enabled, focusCornerRadius, tooltip, tooltipDescription, content) 组合函数
[POS]: ui/components 的图标按钮统一实现。以 48dp 圆形触达容器经 foundation clickable 与共享 AppFocusIndication（drawPressOverlay = true）统一绘制焦点环与 16% accent + 12% onAccent 按压覆盖层且不叠加 Material3 ripple；外层经 tvFocusScale 在 TV/键盘输入下按实际焦点态放大 1.05×（触屏保持 1.0），经 interactivePointerIcon 在桌面鼠标悬停时显示手型指针；禁用态内容色取 appColors.textTertiary，显式 tint 保持优先；供全部页面顶栏、行内图标操作与播放器按钮复用，是 ui/ 下唯一允许的图标按钮实现。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndication
import com.liyifan.oneframe.ui.theme.tvFocusScale

@Composable
internal fun AppFocusIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focusCornerRadius: Dp = AppComponentTokens.IconButtonCornerRadius,
    tooltip: String? = null,
    tooltipDescription: String? = null,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndication(
        cornerRadius = focusCornerRadius,
        drawPressOverlay = true,
    )
    val focusScale = Modifier.tvFocusScale(interactionSource)
    val button: @Composable () -> Unit = {
        val contentColor = if (enabled) LocalContentColor.current else appColors.textTertiary
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box(
                modifier = focusScale
                    .then(modifier)
                    .interactivePointerIcon()
                    .minimumInteractiveComponentSize()
                    .size(AppComponentTokens.IconButtonSize)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = focusIndication,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    }
    if (tooltip.isNullOrBlank()) {
        button()
    } else {
        AppTooltip(label = tooltip, description = tooltipDescription) { button() }
    }
}
