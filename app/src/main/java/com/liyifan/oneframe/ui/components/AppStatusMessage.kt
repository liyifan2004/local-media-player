/*
[INPUT]: 依赖 Compose Foundation 布局、Material3 Icon/Text/MaterialTheme、图标 ErrorOutline 与 WarningAmber、语义 liveRegion、ui.theme（Spacing、appColors）
[OUTPUT]: 导出 AppMessageSeverity（ERROR/WARNING）与 AppStatusMessage(text, severity, modifier) 内联状态提示组件
[POS]: ui/components 的状态提示原子。表单校验错误与警告说明统一使用它：错误带 ErrorOutline 图标、警告带 WarningAmber 图标，形状与颜色双重编码并自动 polite liveRegion，避免只靠颜色区分。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

enum class AppMessageSeverity {
    ERROR,
    WARNING,
}

@Composable
fun AppStatusMessage(
    text: String,
    severity: AppMessageSeverity,
    modifier: Modifier = Modifier,
) {
    val tint = when (severity) {
        AppMessageSeverity.ERROR -> appColors.error
        AppMessageSeverity.WARNING -> appColors.warning
    }
    val icon = when (severity) {
        AppMessageSeverity.ERROR -> Icons.Rounded.ErrorOutline
        AppMessageSeverity.WARNING -> Icons.Rounded.WarningAmber
    }
    Row(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(AppIconSize.s16),
        )
        Spacer(Modifier.width(Spacing.s4))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = tint,
            modifier = Modifier.weight(1f),
        )
    }
}
