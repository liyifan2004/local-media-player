/*
[INPUT]: 依赖 Compose foundation（BorderStroke、clickable、interaction.MutableInteractionSource）、Material3（Surface、MaterialTheme、contentColorFor、minimumInteractiveComponentSize）、runtime（Composable、remember）、ui.Modifier、graphics（Color、Shape、RectangleShape）、semantics（Role.Button、onClick、role、semantics）、unit.Dp；依赖 ui.theme（AppFocusDefaults、rememberAppFocusIndication、tvFocusScale）与同包 InputDeviceFocus.interactivePointerIcon
[OUTPUT]: 导出 AppClickableSurface(onClick, modifier, enabled, shape, color, contentColor, border, focusCornerRadius = null, onClickLabel = null, content) 组合函数
[POS]: ui/components 的可点击 Material3 Surface 焦点包装。保留 Surface 原色/形状/边框/启用态，以非点击 Surface 容器叠加共享 AppFocusIndication（drawPressOverlay = true）经 foundation clickable 统一绘制焦点环与 16% accent + 12% onAccent 按压覆盖层且不叠加 Material3 ripple；外层经 tvFocusScale 读取实际焦点态在 TV/键盘输入下放大 1.05×（触屏保持 1.0），经 interactivePointerIcon 在桌面鼠标悬停时显示手型指针；显式声明 Role.Button 语义，focusCornerRadius 为空时按 shape 经 AppFocusDefaults.cornerRadiusFor 推导圆角（显式参数优先），使 shapes.medium/extraSmall 等卡片的焦点环与实体圆角对齐；提供可选 onClickLabel 并写入语义 onClick 标签供 TalkBack 在「双击即可激活」前播报具体动作；供文件夹卡、Hero 次级按钮、设置分类行与重置入口等须可被 D-pad/键盘聚焦的卡片复用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.AppFocusDefaults
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndication
import com.liyifan.oneframe.ui.theme.tvFocusScale

@Composable
fun AppClickableSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(color),
    border: BorderStroke? = null,
    focusCornerRadius: Dp? = null,
    onClickLabel: String? = null,
    content: @Composable () -> Unit,
) {
    val resolvedFocusCornerRadius = focusCornerRadius
        ?: AppFocusDefaults.cornerRadiusFor(shape, MaterialTheme.shapes)
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndication(
        cornerRadius = resolvedFocusCornerRadius,
        drawPressOverlay = true,
    )
    val performClick = onClick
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
            .semantics {
                role = Role.Button
                if (enabled && onClickLabel != null) {
                    onClick(label = onClickLabel) {
                        performClick()
                        true
                    }
                }
            },
        shape = shape,
        color = color,
        contentColor = contentColor,
        border = border,
        content = content,
    )
}
