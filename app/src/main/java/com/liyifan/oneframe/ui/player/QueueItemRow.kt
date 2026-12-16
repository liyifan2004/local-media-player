/*
[INPUT]: 依赖 Compose（Composable、foundation background/clickable/Column/Row/Spacer/fillMaxWidth/height/heightIn/padding/width）、Material3（MaterialTheme、Text）、语义 Role、graphics.Color、TextOverflow、ui.res.stringResource、R.string.player_queue_* 资源、ui.formatDuration、ui.theme（Spacing、appColors、tabular）
[OUTPUT]: 导出 internal 可组合 QueueItemRow
[POS]: ui/player 队列弹层的单条队列行：52dp 最小高度、当前项强调色容器高亮并标记「正在播放」（无障碍操作「播放此条」与文案取自字符串资源）、显示标题与格式化时长，点击回调 onSelectIndex 对应索引；由 QueueSheetContent 的 LazyColumn 调用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

@Composable
internal fun QueueItemRow(
    title: String,
    durationMs: Long,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(if (isCurrent) appColors.accentContainer else Color.Transparent)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.player_queue_play_this),
                onClick = onClick,
            )
            .heightIn(min = 52.dp)
            .padding(horizontal = Spacing.s8, vertical = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isCurrent) appColors.accent else appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isCurrent) {
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = stringResource(R.string.player_queue_now_playing),
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.accent,
                )
            }
        }
        Spacer(Modifier.width(Spacing.s8))
        Text(
            text = formatDuration(durationMs),
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = if (isCurrent) appColors.accent else appColors.textSecondary,
        )
    }
}
