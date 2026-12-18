/*
[INPUT]: 依赖 Compose Material3（Surface、Icon、Text、MaterialTheme、minimumInteractiveComponentSize），foundation（BorderStroke、clickable、interaction.MutableInteractionSource）、布局与 semantics（Role.Button、stateDescription、liveRegion）、runtime（Composable、remember）、ui.res.stringResource 与 R.string.components_processing；依赖 ui.theme（Spacing、AppComponentTokens、AppFocusDefaults、appColors、rememberAppFocusIndication、tvFocusScale）与同包 InputDeviceFocus.interactivePointerIcon
[OUTPUT]: 导出 AppPrimaryButton（实色强调主按钮，支持加载态、前置图标与「正在处理」无障碍播报）与 AppSecondaryButton（描边次按钮，支持 destructive 危险语义变体）
[POS]: ui/components 的按钮统一组件。首页空态与主卡片、导入确认、目录空态、播放器弹层与播完/错误弹层共用，统一最小高度 48dp（heightIn(min = height)，大字号随内容撑高不裁切文字，垂直内边距 8dp、内容居中对齐）、shapes.small 10dp 圆角与禁用/加载态配色，并显式声明 Role.Button 供 TalkBack 与辅助技术识别；加载中保持强调色底与 onAccent 的 AppSpinner Small 指示器以保证对比度，指示器经 clearAndSetSemantics 清空自身进度语义只由按钮 stateDescription 播报。两者以非点击 Material3 Surface 容器 + foundation clickable 叠加共享 AppFocusIndication（drawPressOverlay = true）统一绘制焦点描边与 16% accent + 12% onAccent 按压覆盖层且不叠加 Material3 ripple，焦点环圆角经 AppFocusDefaults.cornerRadiusFor 由同一 shape 推导；外层经 tvFocusScale 在 TV/键盘输入下按实际焦点态放大 1.05×（触屏保持 1.0）并经 interactivePointerIcon 显示桌面手型指针。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppFocusDefaults
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndication
import com.liyifan.oneframe.ui.theme.tvFocusScale

@Composable
fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    height: Dp = AppComponentTokens.ButtonHeight,
) {
    val active = enabled && !loading
    val emphasized = enabled || loading
    val processingDescription = stringResource(R.string.components_processing)
    val shape = MaterialTheme.shapes.small
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndication(
        cornerRadius = AppFocusDefaults.cornerRadiusFor(shape, MaterialTheme.shapes),
        drawPressOverlay = true,
    )
    val focusScale = Modifier.tvFocusScale(interactionSource)
    Surface(
        modifier = focusScale
            .then(modifier)
            .interactivePointerIcon()
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = focusIndication,
                enabled = active,
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = height)
            .semantics { role = Role.Button }
            .then(
                if (loading) {
                    Modifier.semantics {
                        stateDescription = processingDescription
                        liveRegion = LiveRegionMode.Polite
                    }
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = if (emphasized) appColors.accent else appColors.surfaceElevated,
        contentColor = if (emphasized) appColors.onAccent else appColors.textTertiary,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s20, vertical = Spacing.s8),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                AppSpinner(
                    size = AppSpinnerDefaults.SmallSize,
                    strokeWidth = AppSpinnerDefaults.SmallStroke,
                    color = appColors.onAccent,
                    modifier = Modifier.clearAndSetSemantics { },
                )
                Spacer(Modifier.width(Spacing.s8))
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(AppIconSize.s18),
                )
                Spacer(Modifier.width(Spacing.s8))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
fun AppSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    height: Dp = AppComponentTokens.ButtonHeight,
    destructive: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.small
    val focusIndication = rememberAppFocusIndication(
        cornerRadius = AppFocusDefaults.cornerRadiusFor(shape, MaterialTheme.shapes),
        drawPressOverlay = true,
    )
    val focusScale = Modifier.tvFocusScale(interactionSource)
    val contentColor = when {
        !enabled -> appColors.textTertiary
        destructive -> appColors.error
        else -> appColors.textPrimary
    }
    val borderColor = if (destructive && enabled) appColors.error else appColors.controlBorder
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
            .heightIn(min = height)
            .semantics { role = Role.Button },
        shape = shape,
        color = appColors.surfaceElevated,
        contentColor = contentColor,
        border = BorderStroke(AppComponentTokens.CardBorderWidth, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s20, vertical = Spacing.s8),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(AppIconSize.s18),
                )
                Spacer(Modifier.width(Spacing.s8))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
