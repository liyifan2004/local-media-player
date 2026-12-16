/*
[INPUT]: 依赖 Compose material3 MaterialTheme、foundation clickable/clip、布局 Box/heightIn/padding、semantics Role 与 ui.theme（Spacing、appColors）
[OUTPUT]: 导出 internal 的可复用文本操作按钮 SheetTextAction（48dp 最小触达高度，禁用态使用三级文字色）
[POS]: ui/player 弹层集合的共享基础组件。被 SpeedSheets、VolumeSheets、BrightnessTimerSheets、TrackSelectionSheet、QueueSheet 引用，统一各弹层底部文本按钮的排版、圆角点击态与禁用配色。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
internal fun SheetTextAction(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = Spacing.s4),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) appColors.accent else appColors.textTertiary,
        )
    }
}
