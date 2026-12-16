/*
[INPUT]: 依赖 Compose Material3 MaterialTheme、foundation FlowRow/LazyColumn/itemsIndexed/clickable、ui.components.ChoiceChip、ui.formatDuration/formatPlaybackTime、data.MediaItemEntity、domain（AbRepeatPolicy、AbRepeatState、AbRepeatError、RepeatMode）与同包 PlayerSheetCommon.SheetTextAction
[OUTPUT]: 导出 QueueSheetContent（播放队列弹层内容）与文件内私有 AbRepeatSection、abRepeatErrorLabel、QueueItemRow
[POS]: ui/player 弹层集合的播放队列层。显示同目录同类型条目数、循环模式 ChoiceChip、A-B 循环控制区（A/B 点时间、当前位置、设为 A/B 点、清除循环、B 点非法内联提示）与最高 240dp 的条目列表，当前项强调色高亮并标记「正在播放」。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AbRepeatError
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.domain.RepeatMode
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QueueSheetContent(
    items: List<MediaItemEntity>,
    currentMediaId: Long,
    repeatMode: RepeatMode,
    onRepeatModeChange: (RepeatMode) -> Unit,
    onSelectIndex: (Int) -> Unit,
    abRepeatState: AbRepeatState = AbRepeatPolicy.start(),
    currentPositionMs: Long = 0L,
    durationMs: Long = 0L,
    onSetA: () -> Unit = {},
    onSetB: () -> Unit = {},
    onClearAb: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = AppSpacing.sheetHorizontal,
                end = AppSpacing.sheetHorizontal,
                bottom = AppSpacing.sheetBottom,
            ),
    ) {
        Text(
            text = "播放队列",
            style = MaterialTheme.typography.titleLarge,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = "同目录同类型 · 共 ${items.size} 个",
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        ) {
            RepeatMode.entries.forEach { mode ->
                ChoiceChip(
                    text = mode.labelZh,
                    selected = mode == repeatMode,
                    onClick = { onRepeatModeChange(mode) },
                )
            }
        }
        Spacer(Modifier.height(AppSpacing.sectionGap))
        AbRepeatSection(
            state = abRepeatState,
            currentPositionMs = currentPositionMs,
            durationMs = durationMs,
            onSetA = onSetA,
            onSetB = onSetB,
            onClearAb = onClearAb,
        )
        Spacer(Modifier.height(AppSpacing.sectionGap))
        if (items.isEmpty()) {
            Text(
                text = "当前队列为空",
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
            ) {
                itemsIndexed(items) { index, queueItem ->
                    QueueItemRow(
                        title = queueItem.title,
                        durationMs = queueItem.durationMs,
                        isCurrent = queueItem.id == currentMediaId,
                        onClick = { onSelectIndex(index) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AbRepeatSection(
    state: AbRepeatState,
    currentPositionMs: Long,
    durationMs: Long,
    onSetA: () -> Unit,
    onSetB: () -> Unit,
    onClearAb: () -> Unit,
) {
    val formatter: (Long) -> String = ::formatPlaybackTime
    val knownDuration = durationMs.takeIf { it > 0L }
    var attemptedB by remember(state.aMs) { mutableStateOf(false) }
    val pendingError = if (attemptedB && state.aMs != null && state.bMs == null) {
        AbRepeatPolicy.validateB(state, currentPositionMs, knownDuration)
    } else {
        null
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "A-B 循环",
            style = MaterialTheme.typography.titleMedium,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = "选择片段后将循环播放 A 到 B 之间内容",
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "A 点 ${AbRepeatPolicy.formatPoint(state.aMs, formatter)}",
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = if (state.aMs != null) appColors.accent else appColors.textSecondary,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "B 点 ${AbRepeatPolicy.formatPoint(state.bMs, formatter)}",
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = if (state.bMs != null) appColors.accent else appColors.textSecondary,
            )
        }
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = "当前位置 ${formatPlaybackTime(currentPositionMs)}",
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
            verticalArrangement = Arrangement.spacedBy(Spacing.s4),
        ) {
            SheetTextAction(
                text = "设为 A 点",
                enabled = true,
                onClick = onSetA,
            )
            SheetTextAction(
                text = "设为 B 点",
                enabled = state.aMs != null,
                onClick = {
                    attemptedB = true
                    onSetB()
                },
            )
            SheetTextAction(
                text = "清除循环",
                enabled = state.aMs != null || state.bMs != null,
                onClick = onClearAb,
            )
        }
        if (pendingError != null) {
            Text(
                text = abRepeatErrorLabel(pendingError),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.error,
            )
        }
    }
}

private fun abRepeatErrorLabel(error: AbRepeatError): String = when (error) {
    AbRepeatError.NO_A_POINT -> "请先设置 A 点"
    AbRepeatError.INVALID_POSITION -> "当前位置无效"
    AbRepeatError.EXCEEDS_DURATION -> "B 点超出媒体时长"
    AbRepeatError.TOO_CLOSE_TO_A -> "B 点需距 A 点至少 1 秒"
}

@Composable
private fun QueueItemRow(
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
                onClickLabel = "播放此条",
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
                    text = "正在播放",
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
