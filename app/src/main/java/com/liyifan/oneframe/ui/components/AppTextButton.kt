/*
[INPUT]: 依赖 Compose Material3（ButtonDefaults、ButtonColors、Surface、MaterialTheme、ProvideTextStyle、minimumInteractiveComponentSize）、foundation（BorderStroke、clickable、interaction.MutableInteractionSource、layout.PaddingValues、layout.RowScope、layout.defaultMinSize、layout.Row、layout.Arrangement、layout.padding）、runtime（Composable、remember）、ui（Modifier、Alignment、semantics Role.Button/role/semantics）、graphics.Shape；依赖 ui.theme（AppFocusDefaults、appColors、rememberAppFocusIndication、tvFocusScale）与同包 InputDeviceFocus.interactivePointerIcon
[OUTPUT]: 导出 AppTextButton(onClick, modifier, enabled, shape, colors（默认禁用内容色 appColors.textTertiary，可显式覆盖）, border, contentPadding, content) 组合函数
[POS]: ui/components 的文本按钮焦点包装。默认形状取 MaterialTheme.shapes.small（10dp，不再为 M3 胶囊），焦点环圆角经 AppFocusDefaults.cornerRadiusFor 按实际 shape 推导；默认 colors 的禁用内容色取 appColors.textTertiary（随主题动态解析），显式 colors 覆盖保持不变；内容外层经 ProvideTextStyle 提供 MaterialTheme.typography.labelLarge（14sp SemiBold），未指定 style 的 Text 默认继承 labelLarge 与 AppPrimaryButton 及 M3 TextButton 一致，调用方显式 style/colors 覆盖仍生效；以非点击 Material3 Surface 容器 + Row 复刻 TextButton 的文字/容器/描边/内容内边距与 48dp 最小触控，经 foundation clickable 与共享 AppFocusIndication（drawPressOverlay = true）统一绘制焦点环与 16% accent + 12% onAccent 按压覆盖层且不叠加 Material3 ripple，显式声明 Role.Button；外层经 tvFocusScale 在 TV/键盘输入下按实际焦点态放大 1.05×（触屏保持 1.0）并经 interactivePointerIcon 显示桌面手型指针；供全部对话框确认取消、空态操作与文本操作按钮复用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.liyifan.oneframe.ui.theme.AppFocusDefaults
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndication
import com.liyifan.oneframe.ui.theme.tvFocusScale

@Composable
fun AppTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    colors: ButtonColors = ButtonDefaults.textButtonColors(
        disabledContentColor = appColors.textTertiary,
    ),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndication(
        cornerRadius = AppFocusDefaults.cornerRadiusFor(shape, MaterialTheme.shapes),
        drawPressOverlay = true,
    )
    val containerColor = if (enabled) colors.containerColor else colors.disabledContainerColor
    val contentColor = if (enabled) colors.contentColor else colors.disabledContentColor
    val focusScale = Modifier.tvFocusScale(interactionSource)
    Surface(
        modifier = focusScale
            .then(modifier)
            .interactivePointerIcon()
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = focusIndication,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { role = Role.Button },
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        ProvideTextStyle(value = MaterialTheme.typography.labelLarge) {
            Row(
                modifier = Modifier
                    .defaultMinSize(
                        minWidth = ButtonDefaults.MinWidth,
                        minHeight = ButtonDefaults.MinHeight,
                    )
                    .padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}
