/*
[INPUT]: 依赖 Compose Material3（Snackbar、SnackbarHost、SnackbarHostState、MaterialTheme）、runtime Composable、ui.Modifier、ui.theme（appColors）
[OUTPUT]: 导出 AppSnackbarHost 可组合函数（主题化 SnackbarHost）
[POS]: ui/components 的轻提示容器。所有页面 Snackbar 统一使用 surfaceElevated 容器、textPrimary 文本、accent 操作色与 small 圆角，保持九套主题一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = MaterialTheme.shapes.small,
            containerColor = appColors.surfaceElevated,
            contentColor = appColors.textPrimary,
            actionColor = appColors.accent,
            actionContentColor = appColors.accent,
            dismissActionContentColor = appColors.textSecondary,
        )
    }
}
