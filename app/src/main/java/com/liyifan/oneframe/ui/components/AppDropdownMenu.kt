/*
[INPUT]: 依赖 Compose Material3（DropdownMenu、MaterialTheme）、runtime Composable、ui.Modifier、ui.theme.appColors
[OUTPUT]: 导出 AppDropdownMenu 可组合函数（主题化下拉菜单容器）
[POS]: ui/components 的下拉菜单容器。统一 surfaceElevated 容器、medium 圆角与 AppComponentTokens.MenuShadowElevation 低阴影，各页面菜单复用保持九套主题一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun AppDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        containerColor = appColors.surfaceElevated,
        tonalElevation = 0.dp,
        shadowElevation = AppComponentTokens.MenuShadowElevation,
        content = content,
    )
}
