/*
[INPUT]: 依赖 Compose Material3（ButtonDefaults、Icon、MaterialTheme、Text、TextButton）、foundation FlowRow/LazyColumn/itemsIndexed/verticalScroll/rememberScrollState、图标 Icons.AutoMirrored.Rounded.Undo、ui.components.ChoiceChip、ui.res.stringResource、R.string.player_* 资源、data.MediaItemEntity、domain（AbRepeatPolicy、AbRepeatState、RepeatMode）与同包 QueueAbRepeatSection.AbRepeatSection、QueueMediaInfoSection.MediaInfoSection、QueueItemRow.QueueItemRow、PlayerSheetCommon.SheetTextAction、PlayerTechInfoState
[OUTPUT]: 导出 QueueSheetContent（播放队列弹层内容，含 shuffleEnabled/onShuffleToggle、onRemoveIndex 移除条目回调、canUndoRemove/undoRemoveTitle/onUndoRemove 撤销移除参数、isRecording/onToggleScreenRecording、onStepFrame 逐帧步进回调参数）
[POS]: ui/player 弹层集合的播放队列层。可整体纵向滚动，显示同目录同类型条目数（随机播放开启时追加「随机播放中」）；canUndoRemove 为真时在副标题下方显示 48dp 撤销移除 TextButton（Undo 图标，文案优先带被移除标题的 player_queue_undo_remove_format，无标题回退 player_queue_undo_remove，带文案 contentDescription 与 player_queue_undo_remove_state stateDescription，点击回调 onUndoRemove）；循环模式与随机播放 ChoiceChip、调用 AbRepeatSection 渲染 A-B 循环控制区、调用 MediaInfoSection 渲染当前媒体信息与操作按钮区（透传录屏状态 isRecording 与切换回调 onToggleScreenRecording、截图状态 isCapturing 与截图/逐帧/分享/外部打开回调），并以最高 240dp 的 LazyColumn 经 QueueItemRow 渲染条目列表（非当前项且队列多于一条时 canRemove=true、回调 onRemoveIndex(index)，当前项与单条目队列隐藏移除按钮）；随机播放 ChoiceChip 带「随机播放」contentDescription 与开启/关闭 stateDescription；循环模式与全部文案取自字符串资源（RepeatMode 标签在 UI 层映射资源）。A-B 区、媒体信息区与条目行拆在同包 QueueAbRepeatSection.kt、QueueMediaInfoSection.kt 与 QueueItemRow.kt。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.domain.RepeatMode
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QueueSheetContent(
    items: List<MediaItemEntity>,
    currentMediaId: Long,
    repeatMode: RepeatMode,
    onRepeatModeChange: (RepeatMode) -> Unit,
    shuffleEnabled: Boolean = false,
    onShuffleToggle: () -> Unit = {},
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit = {},
    abRepeatState: AbRepeatState = AbRepeatPolicy.start(),
    currentPositionMs: Long = 0L,
    durationMs: Long = 0L,
    onSetA: () -> Unit = {},
    onSetB: () -> Unit = {},
    onClearAb: () -> Unit = {},
    techInfo: PlayerTechInfoState = PlayerTechInfoState(),
    isRecording: Boolean = false,
    onToggleScreenRecording: (() -> Unit)? = null,
    isCapturing: Boolean = false,
    onCaptureFrame: (() -> Unit)? = null,
    onStepFrame: ((Int) -> Unit)? = null,
    onSharePlaybackPosition: (() -> Unit)? = null,
    onShareMediaFile: (() -> Unit)? = null,
    onOpenMediaExternally: (() -> Unit)? = null,
    canUndoRemove: Boolean = false,
    undoRemoveTitle: String? = null,
    onUndoRemove: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(
                start = AppSpacing.sheetHorizontal,
                end = AppSpacing.sheetHorizontal,
                bottom = AppSpacing.sheetBottom,
            ),
    ) {
        val shuffleLabel = stringResource(R.string.player_shuffle)
        val shuffleStateDescription = stringResource(
            if (shuffleEnabled) {
                R.string.player_shuffle_on_state
            } else {
                R.string.player_shuffle_off_state
            },
        )
        val queueSubtitle = stringResource(
            if (shuffleEnabled) {
                R.string.player_queue_subtitle_shuffle_format
            } else {
                R.string.player_queue_subtitle_format
            },
            items.size,
        )
        Text(
            text = stringResource(R.string.player_playback_queue),
            style = MaterialTheme.typography.titleLarge,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = queueSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        if (canUndoRemove) {
            val undoLabel = if (undoRemoveTitle.isNullOrBlank()) {
                stringResource(R.string.player_queue_undo_remove)
            } else {
                stringResource(R.string.player_queue_undo_remove_format, undoRemoveTitle)
            }
            val undoStateLabel = stringResource(R.string.player_queue_undo_remove_state)
            Spacer(Modifier.height(AppSpacing.tightGap))
            TextButton(
                onClick = onUndoRemove,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics {
                        contentDescription = undoLabel
                        stateDescription = undoStateLabel
                    },
                colors = ButtonDefaults.textButtonColors(contentColor = appColors.accent),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = null,
                    modifier = Modifier.size(AppIconSize.s18),
                )
                Spacer(Modifier.width(AppSpacing.tightGap))
                Text(
                    text = undoLabel,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        ) {
            RepeatMode.entries.forEach { mode ->
                ChoiceChip(
                    text = stringResource(repeatModeLabelRes(mode)),
                    selected = mode == repeatMode,
                    onClick = { onRepeatModeChange(mode) },
                )
            }
            ChoiceChip(
                text = shuffleLabel,
                selected = shuffleEnabled,
                onClick = onShuffleToggle,
                modifier = Modifier.semantics {
                    contentDescription = shuffleLabel
                    stateDescription = shuffleStateDescription
                },
            )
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
        val currentItem = items.firstOrNull { it.id == currentMediaId }
        if (currentItem != null) {
            MediaInfoSection(
                item = currentItem,
                positionMs = currentPositionMs,
                durationMs = durationMs,
                techInfo = techInfo,
                isRecording = isRecording,
                onToggleScreenRecording = onToggleScreenRecording,
                isCapturing = isCapturing,
                onCaptureFrame = onCaptureFrame,
                onStepFrame = onStepFrame,
                onSharePlaybackPosition = onSharePlaybackPosition,
                onShareMediaFile = onShareMediaFile,
                onOpenMediaExternally = onOpenMediaExternally,
            )
            Spacer(Modifier.height(AppSpacing.sectionGap))
        }
        if (items.isEmpty()) {
            Text(
                text = stringResource(R.string.player_queue_empty),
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
                itemsIndexed(items, key = { _, queueItem -> queueItem.id }) { index, queueItem ->
                    val isCurrent = queueItem.id == currentMediaId
                    QueueItemRow(
                        title = queueItem.title,
                        durationMs = queueItem.durationMs,
                        isCurrent = isCurrent,
                        onClick = { onSelectIndex(index) },
                        canRemove = items.size > 1 && !isCurrent,
                        onRemove = { onRemoveIndex(index) },
                    )
                }
            }
        }
    }
}

private fun repeatModeLabelRes(mode: RepeatMode): Int = when (mode) {
    RepeatMode.OFF -> R.string.player_repeat_off
    RepeatMode.ALL -> R.string.player_repeat_all
    RepeatMode.ONE -> R.string.player_repeat_one
}
