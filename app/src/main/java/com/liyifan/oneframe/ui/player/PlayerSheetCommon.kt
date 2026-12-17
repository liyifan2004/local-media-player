/*
[INPUT]: 依赖 Compose Material3 ButtonDefaults/MaterialTheme/Text、foundation.layout.PaddingValues/heightIn、runtime.Composable、ui.Modifier、ui.components.AppTextButton 与 ui.theme（Spacing、appColors）
[OUTPUT]: 导出 internal 的可复用文本操作按钮 SheetTextAction（48dp 最小触达高度，禁用态使用三级文字色，复用 AppTextButton 统一焦点环与内置 ripple）
[POS]: ui/player 弹层集合的共享基础组件。被 SpeedSheets、VolumeSheets、BrightnessTimerSheets、TrackSelectionSheet、QueueSheet 与错误遮罩引用，统一各弹层底部文本按钮的排版、圆角点击态与禁用配色，不再维护自定义 indication=null 与局部圆角常量。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.AppComponentTokens

@Composable
internal fun SheetTextAction(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    AppTextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = appColors.accent,
            disabledContentColor = appColors.textTertiary,
        ),
        contentPadding = PaddingValues(horizontal = Spacing.s8),
        modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
