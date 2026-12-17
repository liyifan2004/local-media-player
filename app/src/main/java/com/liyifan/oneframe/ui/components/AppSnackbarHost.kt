/*
[INPUT]: 依赖 Compose Material3（Snackbar、SnackbarHost、SnackbarHostState、MaterialTheme）、runtime Composable、ui.Modifier
[OUTPUT]: 导出 AppSnackbarHost 可组合函数（主题化 SnackbarHost）
[POS]: ui/components 的轻提示容器。所有页面 Snackbar 统一使用 Material3 inverseSurface 反色容器、inverseOnSurface 文本、inversePrimary 操作色与 small 圆角；inversePrimary 由 Color.kt 按主题 accent 混色推导至对 inverseSurface ≥4.5:1，与正文区分明确且九套主题均通过对比断言。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = MaterialTheme.shapes.small,
            containerColor = colorScheme.inverseSurface,
            contentColor = colorScheme.inverseOnSurface,
            actionColor = colorScheme.inversePrimary,
            actionContentColor = colorScheme.inversePrimary,
            dismissActionContentColor = colorScheme.inverseOnSurface,
        )
    }
}
