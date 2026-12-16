/*
[INPUT]: 依赖 Compose foundation 的 background、selectable、layout、shape、semantics.Role；依赖 material3.Text、MaterialTheme；依赖 ui.theme
[OUTPUT]: 导出 ChoiceChip 单选选项组件（实色强调已选态、无描边、统一 44dp 最小高度与选中语义）
[POS]: ui/components 的选项控件。设置页分段选项、倍速与音量预设、定时选项共用，取代各自手写的描边胶囊。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.localmediaplayer.ui.theme.Spacing
import com.liyifan.localmediaplayer.ui.theme.appColors

@Composable
fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    expand: Boolean = false,
) {
    val contentColor = if (selected) appColors.onAccent else appColors.textSecondary
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) appColors.accent else appColors.surfaceElevated)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .then(if (expand) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = 44.dp)
            .padding(horizontal = Spacing.s16, vertical = Spacing.s8),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
