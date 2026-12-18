/*
[INPUT]: 依赖 Compose Material3（ExperimentalMaterial3Api、PlainTooltip、TooltipBox、TooltipDefaults、rememberTooltipState、MaterialTheme、Text）、foundation（Box、hoverable、interaction.MutableInteractionSource、interaction.collectIsHoveredAsState）、runtime（Composable、LaunchedEffect、getValue、remember、mutableStateOf）、ui.Modifier 与 focus.onFocusChanged
[OUTPUT]: 导出 AppTooltip(label, description, content) 长按、鼠标悬停或焦点进入时显示名称与可选简要说明的统一提示包装
[POS]: ui/components 的统一提示层。长按、桌面鼠标悬停（hoverable 仅响应鼠标指针，不改变触屏行为）或键盘/TV 焦点进入时展示名称和一句白话说明；不改变子组件点击行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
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
    val hoverInteractionSource = remember { MutableInteractionSource() }
    val hovered by hoverInteractionSource.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(focused, hovered) {
        runCatching {
            if (focused || hovered) tooltipState.show() else tooltipState.dismiss()
        }
    }
    Box(
        modifier = Modifier
            .hoverable(hoverInteractionSource)
            .onFocusChanged { focused = it.hasFocus },
    ) {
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
}
