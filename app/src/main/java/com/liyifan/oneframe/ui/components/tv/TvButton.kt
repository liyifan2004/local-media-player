/*
[INPUT]: 依赖 androidx.tv.material3 的 Button、OutlinedButton、ButtonDefaults、OutlinedButtonDefaults、Border；依赖 Compose foundation（BorderStroke、layout.PaddingValues/Row/Spacer/heightIn/size/width）、Material3（Icon、Text、MaterialTheme 别名 M3MaterialTheme、minimumInteractiveComponentSize）、runtime Composable、ui（Alignment、Modifier、focus.focusProperties、graphics.Color/vector.ImageVector、semantics Role/role/semantics）、ui.theme（AppComponentTokens、AppIconSize、Spacing、controlBorder、appColors）与同包 TvComponentPolicy、TvTheme
[OUTPUT]: 导出内部组合函数 TvButton（强调主按钮）与 TvOutlinedButton（描边次按钮）
[POS]: ui/components/tv 的 TV 按钮组件，映射 tv-material Button 与 OutlinedButton。统一 48dp 最小触控高度、shapes.small 圆角、Role.Button 语义、ButtonDefaults.scale 焦点缩放取自 resolveTvComponentVisualPolicy、3dp 焦点描边与禁用态排除 D-pad 焦点；主按钮使用 accent 底与 onAccent 内容色并以 onAccent 作为焦点描边，次按钮使用 surfaceElevated 底与 controlBorder 描边，均局部经 TvMaterialThemeScope 提供主题。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components.tv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.OutlinedButtonDefaults
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import androidx.compose.material3.MaterialTheme as M3MaterialTheme

@Composable
internal fun TvButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val policy = resolveTvComponentVisualPolicy()
    val shape = M3MaterialTheme.shapes.small
    val focusBorder = Border(
        border = BorderStroke(policy.focusedBorderWidth, appColors.onAccent),
        inset = Spacing.none,
        shape = shape,
    )
    val contentColor = if (enabled) appColors.onAccent else appColors.textTertiary
    TvMaterialThemeScope {
        Button(
            onClick = { if (enabled) onClick() },
            modifier = modifier
                .heightIn(min = AppComponentTokens.TouchTarget)
                .minimumInteractiveComponentSize()
                .focusProperties { canFocus = enabled }
                .semantics { role = Role.Button },
            enabled = enabled,
            scale = ButtonDefaults.scale(focusedScale = policy.focusedScale),
            shape = ButtonDefaults.shape(shape = shape),
            colors = ButtonDefaults.colors(
                containerColor = appColors.accent,
                contentColor = appColors.onAccent,
                focusedContainerColor = appColors.accent,
                focusedContentColor = appColors.onAccent,
                pressedContainerColor = appColors.accent,
                pressedContentColor = appColors.onAccent,
                disabledContainerColor = appColors.surfaceElevated,
                disabledContentColor = appColors.textTertiary,
            ),
            border = ButtonDefaults.border(
                border = Border.None,
                focusedBorder = focusBorder,
                pressedBorder = focusBorder,
                disabledBorder = Border.None,
            ),
            glow = ButtonDefaults.glow(),
            contentPadding = PaddingValues(horizontal = Spacing.s20, vertical = Spacing.s8),
        ) {
            TvButtonContent(text = text, leadingIcon = leadingIcon, contentColor = contentColor)
        }
    }
}

@Composable
internal fun TvOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val policy = resolveTvComponentVisualPolicy()
    val shape = M3MaterialTheme.shapes.small
    val focusBorder = Border(
        border = BorderStroke(policy.focusedBorderWidth, appColors.accent),
        inset = Spacing.none,
        shape = shape,
    )
    val border = Border(
        border = BorderStroke(AppComponentTokens.CardBorderWidth, appColors.controlBorder),
        inset = Spacing.none,
        shape = shape,
    )
    val disabledBorder = Border(
        border = BorderStroke(AppComponentTokens.CardBorderWidth, appColors.borderSubtle),
        inset = Spacing.none,
        shape = shape,
    )
    val contentColor = if (enabled) appColors.textPrimary else appColors.textTertiary
    TvMaterialThemeScope {
        OutlinedButton(
            onClick = { if (enabled) onClick() },
            modifier = modifier
                .heightIn(min = AppComponentTokens.TouchTarget)
                .minimumInteractiveComponentSize()
                .focusProperties { canFocus = enabled }
                .semantics { role = Role.Button },
            enabled = enabled,
            scale = OutlinedButtonDefaults.scale(focusedScale = policy.focusedScale),
            shape = OutlinedButtonDefaults.shape(shape = shape),
            colors = OutlinedButtonDefaults.colors(
                containerColor = appColors.surfaceElevated,
                contentColor = appColors.textPrimary,
                focusedContainerColor = appColors.surfaceElevated,
                focusedContentColor = appColors.textPrimary,
                pressedContainerColor = appColors.surfaceElevated,
                pressedContentColor = appColors.textPrimary,
                disabledContainerColor = appColors.surface,
                disabledContentColor = appColors.textTertiary,
            ),
            border = OutlinedButtonDefaults.border(
                border = border,
                focusedBorder = focusBorder,
                pressedBorder = focusBorder,
                disabledBorder = disabledBorder,
            ),
            glow = OutlinedButtonDefaults.glow(),
            contentPadding = PaddingValues(horizontal = Spacing.s20, vertical = Spacing.s8),
        ) {
            TvButtonContent(text = text, leadingIcon = leadingIcon, contentColor = contentColor)
        }
    }
}

@Composable
private fun TvButtonContent(
    text: String,
    leadingIcon: ImageVector?,
    contentColor: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(AppIconSize.s18),
            )
            Spacer(Modifier.width(Spacing.s8))
        }
        Text(
            text = text,
            style = M3MaterialTheme.typography.labelLarge,
            color = contentColor,
        )
    }
}
