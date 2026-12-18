/*
[INPUT]: 依赖 Compose Material3（Snackbar、SnackbarHost、SnackbarHostState、MaterialTheme、ButtonDefaults、Icon、Text）、runtime（Composable、CompositionLocalProvider）、ui.Modifier、semantics（LiveRegionMode、liveRegion、semantics）、ui.res.stringResource 与 R.string.components_dismiss；依赖同包 AppTextButton、AppFocusIconButton 与 ui.theme（AppIcons、LocalAppColors、appColors）
[OUTPUT]: 导出 AppSnackbarHost 可组合函数（主题化 SnackbarHost）
[POS]: ui/components 的轻提示容器。所有页面 Snackbar 统一使用 Material3 inverseSurface 反色容器、inverseOnSurface 文本、inversePrimary 操作色与 small 圆角，宿主四周内缩 Spacing.s12/s8 呈浮动轻提示形态；根容器声明 mergeDescendants + polite liveRegion，使 TalkBack 一次播报消息与撤销/导入操作，操作按钮改用带焦点环的 AppTextButton 并在局部 LocalAppColors 中把焦点环设为 inversePrimary/inverseSurface 以在反色底上保持可见，关闭按钮改用带焦点环的 AppFocusIconButton；inversePrimary 由 Color.kt 按主题 accent 混色推导至对 inverseSurface ≥4.5:1，与正文区分明确且九套主题均通过对比断言。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.LocalAppColors
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val actionColors = ButtonDefaults.textButtonColors(contentColor = colorScheme.inversePrimary)
    val snackbarFocusColors = appColors.copy(
        accent = colorScheme.inversePrimary,
        onAccent = colorScheme.inverseSurface,
    )
    val dismissDescription = stringResource(R.string.components_dismiss)
    SnackbarHost(
        hostState = hostState,
        modifier = modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s8),
    ) { data ->
        val actionLabel = data.visuals.actionLabel
        val action: (@Composable () -> Unit)? = if (actionLabel != null) {
            {
                CompositionLocalProvider(LocalAppColors provides snackbarFocusColors) {
                    AppTextButton(
                        onClick = { data.performAction() },
                        colors = actionColors,
                    ) {
                        Text(text = actionLabel)
                    }
                }
            }
        } else {
            null
        }
        val dismissAction: (@Composable () -> Unit)? = if (data.visuals.withDismissAction) {
            {
                CompositionLocalProvider(LocalAppColors provides snackbarFocusColors) {
                    AppFocusIconButton(onClick = { data.dismiss() }) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = dismissDescription,
                            tint = colorScheme.inverseOnSurface,
                        )
                    }
                }
            }
        } else {
            null
        }
        Snackbar(
            modifier = Modifier.semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
            },
            action = action,
            dismissAction = dismissAction,
            shape = MaterialTheme.shapes.small,
            containerColor = colorScheme.inverseSurface,
            contentColor = colorScheme.inverseOnSurface,
            actionContentColor = colorScheme.inversePrimary,
            content = {
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.inverseOnSurface,
                )
            },
        )
    }
}
