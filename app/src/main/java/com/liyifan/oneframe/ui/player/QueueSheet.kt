/*
[INPUT]: 依赖 Compose Material3（ButtonDefaults、MaterialTheme、Text、TextButton、Icon）、foundation（background、border、Box、Column、FlowRow、LazyColumn、itemsIndexed、selectableGroup、toggleable）、图标 AppIcons.Undo、ui.components.ChoiceChip、ui.res.stringResource、ui.semantics（Role、contentDescription、heading、semantics、stateDescription）、R.string.player_queue_*、player_repeat_* 与 player_action_done 资源、data.MediaItemEntity、domain.RepeatMode 与同包 QueueItemRow、PlayerSheetCommon.SheetTextAction
[OUTPUT]: 导出 QueueSheetContent（单一 LazyColumn 承载标题、播放顺序、随机播放、撤销移除、队列表头与队列条目，底部固定「完成」关闭动作；旧媒体/A-B 参数已移除，仅保留一个必需旧参数的 @Deprecated 编译兼容重载）
[POS]: ui/player 弹层的播放队列层。整层改为单一 LazyColumn（头部区块与队列 items 同列滚动，不再使用 verticalScroll 嵌套 LazyColumn 或 300dp 限高），弹层高度由内容与 ModalBottomSheet 自适应；标题与分区标题带 heading 语义，循环模式经 selectableGroup 分组，随机播放为 toggleable(Role.Switch) 芯片；A-B 循环与媒体信息/工具位于 PlayerSettingsSheetContent。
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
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
    canUndoRemove: Boolean = false,
    undoRemoveTitle: String? = null,
    onUndoRemove: () -> Unit = {},
    onClose: () -> Unit = {},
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
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            contentPadding = PaddingValues(top = Spacing.s4),
        ) {
            item(key = "queue_header") {
                Column {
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
                }
            }
            item(key = "queue_mode") {
                Column {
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
                    Text(
                        text = "$modeHint · $shuffleSummary",
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textTertiary,
                    )
                }
            }
            if (canUndoRemove) {
                item(key = "queue_undo") {
                    val undoLabel = if (undoRemoveTitle.isNullOrBlank()) {
                        stringResource(R.string.player_queue_undo_remove)
                    } else {
                        stringResource(R.string.player_queue_undo_remove_format, undoRemoveTitle)
                    }
                    val undoStateLabel = stringResource(R.string.player_queue_undo_remove_state)
                    Column {
                        Spacer(Modifier.height(Spacing.s8))
                        TextButton(
                            onClick = onUndoRemove,
                            modifier = Modifier
                                .heightIn(min = AppComponentTokens.TouchTarget)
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
                }
            }
            item(key = "queue_list_header") {
                Column {
                    Spacer(Modifier.height(AppSpacing.sectionGap))
                    Text(
                        text = stringResource(R.string.player_queue_section_list),
                        style = MaterialTheme.typography.labelLarge,
                        color = appColors.textSecondary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(Spacing.s8))
                }
            }
            if (items.isEmpty()) {
                item(key = "queue_empty") {
                    Text(
                        text = stringResource(R.string.player_queue_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textTertiary,
                    )
                }
            } else {
                itemsIndexed(items, key = { _, queueItem -> queueItem.id }) { index, queueItem ->
                    val isCurrent = queueItem.id == currentMediaId
                    Box(modifier = Modifier.padding(bottom = Spacing.s4)) {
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
        Spacer(Modifier.height(Spacing.s8))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            SheetTextAction(
                text = stringResource(R.string.player_action_done),
                enabled = true,
                onClick = onClose,
            )
        }
    }
}

/**
 * 旧版媒体工具/A-B 参数兼容重载：仅当调用方显式传入已移除的 onStepFrame 与 onSetA 时匹配，
 * 避免遗留测试源码直接编译失败；新代码统一使用主重载与 PlayerSettingsSheetContent。
 */
@Deprecated("旧媒体工具参数已移除，请改用 PlayerSettingsSheetContent")
@Composable
fun QueueSheetContent(
    items: List<MediaItemEntity>,
    currentMediaId: Long,
    repeatMode: RepeatMode,
    onRepeatModeChange: (RepeatMode) -> Unit,
    onSelectIndex: (Int) -> Unit,
    onStepFrame: ((Int) -> Unit)?,
    onSetA: (() -> Unit)?,
    onSetB: (() -> Unit)? = null,
    onRemoveIndex: (Int) -> Unit = {},
    canUndoRemove: Boolean = false,
    undoRemoveTitle: String? = null,
    onUndoRemove: () -> Unit = {},
) {
    QueueSheetContent(
        items = items,
        currentMediaId = currentMediaId,
        repeatMode = repeatMode,
        onRepeatModeChange = onRepeatModeChange,
        onSelectIndex = onSelectIndex,
        onRemoveIndex = onRemoveIndex,
        canUndoRemove = canUndoRemove,
        undoRemoveTitle = undoRemoveTitle,
        onUndoRemove = onUndoRemove,
    )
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
            .then(if (checked) Modifier else Modifier.border(AppComponentTokens.CardBorderWidth, appColors.controlBorder, shape))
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
            textAlign = TextAlign.Center,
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
