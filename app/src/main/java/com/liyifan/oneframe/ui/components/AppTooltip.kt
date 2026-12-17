/*
[INPUT]: 依赖 Compose Material3（ExperimentalMaterial3Api、PlainTooltip、TooltipBox、TooltipDefaults、rememberTooltipState、MaterialTheme、Text）、runtime Composable、ui.Modifier
[OUTPUT]: 导出 AppTooltip(label, description, content) 长按显示名称与可选简要说明的统一提示包装
[POS]: ui/components 的统一长按提示层。所有图标按钮与复杂操作按钮可包裹它以在长按时展示名称和一句白话说明；不改变子组件点击行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppTooltip(
    label: String,
    description: String? = null,
    content: @Composable () -> Unit,
) {
    if (label.isBlank()) {
        content()
        return
    }
    val tooltipState = rememberTooltipState(isPersistent = false)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip(
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            ) {
                Text(
                    text = if (description.isNullOrBlank()) label else "$label\n$description",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        state = tooltipState,
    ) {
        content()
    }
}
