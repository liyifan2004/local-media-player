/*
[INPUT]: 依赖 Compose Material3（ButtonDefaults、MaterialTheme、Text、TextButton）、foundation（background、border、Box、FlowRow、LazyColumn、itemsIndexed、rememberScrollState、verticalScroll、selectableGroup、toggleable）、图标 AppIcons.Undo、ui.components.ChoiceChip、ui.res.stringResource、ui.semantics（Role、contentDescription、heading、semantics、stateDescription）、R.string.player_queue_* 与 player_repeat_* 资源、data.MediaItemEntity、domain.RepeatMode 与同包 QueueItemRow、PlayerSheetCommon.SheetTextAction
[OUTPUT]: 导出 QueueSheetContent（只负责播放顺序与队列列表：循环模式 selectableGroup 单选 ChoiceChip、随机播放 Role.Switch 开关芯片、当前模式说明、撤销移除入口、队列列表与移除；保留旧媒体/A-B 参数仅为源码兼容，不再渲染）
[POS]: ui/player 弹层的播放队列层。A-B 循环与媒体信息/工具已迁移到 PlayerSettingsSheetContent；本弹层聚焦「播放顺序 + 队列内容」两段，按钮逻辑单一清晰；标题与分区标题带 heading 语义，循环模式三选一经 selectableGroup 分组，随机播放使用 toggleable(Role.Switch) 芯片并仅以 stateDescription 表达开关状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.domain.RepeatMode
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder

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
    @Suppress("UNUSED_PARAMETER") abRepeatState: AbRepeatState = AbRepeatPolicy.start(),
    @Suppress("UNUSED_PARAMETER") currentPositionMs: Long = 0L,
    @Suppress("UNUSED_PARAMETER") durationMs: Long = 0L,
    @Suppress("UNUSED_PARAMETER") onSetA: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onSetB: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onClearAb: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") techInfo: PlayerTechInfoState = PlayerTechInfoState(),
    @Suppress("UNUSED_PARAMETER") isRecording: Boolean = false,
    @Suppress("UNUSED_PARAMETER") onToggleScreenRecording: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") isCapturing: Boolean = false,
    @Suppress("UNUSED_PARAMETER") onCaptureFrame: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onStepFrame: ((Int) -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onSharePlaybackPosition: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onShareMediaFile: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onOpenMediaExternally: (() -> Unit)? = null,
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
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = queueSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )

        Spacer(Modifier.height(AppSpacing.sectionGap))
        Text(
            text = stringResource(R.string.player_queue_section_mode),
            style = MaterialTheme.typography.labelLarge,
            color = appColors.textSecondary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(Spacing.s8))
        FlowRow(
            modifier = Modifier.selectableGroup(),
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
        }
        Spacer(Modifier.height(AppSpacing.controlGap))
        ShuffleToggleChip(
            label = shuffleLabel,
            checked = shuffleEnabled,
            checkedStateDescription = shuffleStateDescription,
            onToggle = onShuffleToggle,
        )
        Spacer(Modifier.height(Spacing.s8))
        val modeHint = stringResource(
            when (repeatMode) {
                RepeatMode.OFF -> R.string.player_queue_mode_off_hint
                RepeatMode.ALL -> R.string.player_queue_mode_all_hint
                RepeatMode.ONE -> R.string.player_queue_mode_one_hint
            },
        )
        val shuffleSummary = stringResource(
            if (shuffleEnabled) {
                R.string.player_queue_shuffle_summary_on
            } else {
                R.string.player_queue_shuffle_summary_off
            },
        )
        Text(
            text = "$modeHint · $shuffleSummary",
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
            Spacer(Modifier.height(Spacing.s8))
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
                    imageVector = AppIcons.Undo,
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

        Spacer(Modifier.height(AppSpacing.sectionGap))
        Text(
            text = stringResource(R.string.player_queue_section_list),
            style = MaterialTheme.typography.labelLarge,
            color = appColors.textSecondary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(Spacing.s8))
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
                    .heightIn(max = 300.dp),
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

@Composable
private fun ShuffleToggleChip(
    label: String,
    checked: Boolean,
    checkedStateDescription: String,
    onToggle: () -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (checked) appColors.accent else appColors.surfaceElevated)
            .then(if (checked) Modifier else Modifier.border(1.dp, appColors.controlBorder, shape))
            .toggleable(value = checked, role = Role.Switch, onValueChange = { onToggle() })
            .semantics { stateDescription = checkedStateDescription }
            .heightIn(min = AppComponentTokens.ChipMinHeight)
            .padding(horizontal = Spacing.s16, vertical = Spacing.s8),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
            color = if (checked) appColors.onAccent else appColors.textSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun repeatModeLabelRes(mode: RepeatMode): Int = when (mode) {
    RepeatMode.OFF -> R.string.player_repeat_off
    RepeatMode.ALL -> R.string.player_repeat_all
    RepeatMode.ONE -> R.string.player_repeat_one
}
