/*
[INPUT]: 依赖 Compose Material3（DropdownMenu、MaterialTheme）、runtime（Composable、CompositionLocalProvider）、foundation.LocalIndication、ui.Modifier、ui.focus.FocusRequester、ui.unit.Dp、ui.theme（AppComponentTokens、AppFocusDefaults、appColors、rememberAppFocusIndication）与同包 rememberFocusReturnOnDismiss
[OUTPUT]: 导出 AppDropdownMenu 可组合函数（主题化下拉菜单容器，可选 returnFocusRequester 与 focusCornerRadius；省略时按 shapes.medium 经 AppFocusDefaults.cornerRadiusFor 推导）
[POS]: ui/components 的下拉菜单容器。统一 surfaceElevated 容器、medium 圆角与 AppComponentTokens.MenuShadowElevation 低阴影，各页面菜单复用保持九套主题一致；内部经 LocalIndication 提供按菜单 shape 推导圆角的 AppFocusIndication，使菜单项焦点环贴合菜单圆角；TV/键盘输入下关闭后仅在显式 returnFocusRequester 请求失败时回退到下一个可聚焦节点，未提供时保留调用方自身聚焦逻辑不抢占焦点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppFocusDefaults
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndication

@Composable
fun AppDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    returnFocusRequester: FocusRequester? = null,
    focusCornerRadius: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    rememberFocusReturnOnDismiss(
        visible = expanded,
        restoreRequester = returnFocusRequester,
    )
    val menuShape = MaterialTheme.shapes.medium
    val resolvedFocusCornerRadius = focusCornerRadius
        ?: AppFocusDefaults.cornerRadiusFor(menuShape, MaterialTheme.shapes)
    val menuFocusIndication = rememberAppFocusIndication(
        cornerRadius = resolvedFocusCornerRadius,
        drawPressOverlay = true,
    )
    CompositionLocalProvider(LocalIndication provides menuFocusIndication) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            shape = menuShape,
            containerColor = appColors.surfaceElevated,
            tonalElevation = AppComponentTokens.NoElevation,
            shadowElevation = AppComponentTokens.MenuShadowElevation,
            content = content,
        )
    }
}
