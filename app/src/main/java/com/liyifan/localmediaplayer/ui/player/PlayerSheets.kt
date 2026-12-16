/*
[INPUT]: 依赖 Compose Material3 Slider、TextButton、MaterialTheme、图标；依赖 foundation FlowRow/布局/selectable；依赖 ui.components.ChoiceChip；依赖 domain（PlaybackSpeedPolicy、VolumeGainPolicy、SleepTimerOption）与 ui.theme
[OUTPUT]: 导出 SpeedSheetContent、VolumeSheetContent、SleepTimerSheetContent 与装配三个 ModalBottomSheet 的 PlayerSheetsHost
[POS]: ui/player 的底部弹层集合。PlayerSheetsHost 统一弹层外观（surface 底、28dp 圆角、outline 拖拽条）并装配倍速/音量/定时内容；PlayerScreen 传入可见性、SheetState 与提交回调。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.liyifan.localmediaplayer.domain.PlaybackSpeedPolicy
import com.liyifan.localmediaplayer.domain.SleepTimerOption
import com.liyifan.localmediaplayer.domain.VolumeGainPolicy
import com.liyifan.localmediaplayer.ui.components.ChoiceChip
import com.liyifan.localmediaplayer.ui.theme.AppSpacing
import com.liyifan.localmediaplayer.ui.theme.Spacing
import com.liyifan.localmediaplayer.ui.theme.appColors
import com.liyifan.localmediaplayer.ui.theme.tabular
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeedSheetContent(
    currentSpeed: Float,
    speedScopeLabel: String,
    onPreview: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    onClose: () -> Unit,
) {
    var draftSpeed by remember(currentSpeed) { mutableFloatStateOf(currentSpeed) }
    fun preview(value: Float) {
        val clamped = PlaybackSpeedPolicy.clamp(value)
        draftSpeed = clamped
        onPreview(clamped)
    }
    val canReset = abs(draftSpeed - 1f) > 0.005f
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "播放速度",
                style = MaterialTheme.typography.titleLarge,
                color = appColors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = CircleShape,
                color = appColors.accentContainer,
            ) {
                Text(
                    text = speedScopeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.onAccentContainer,
                    modifier = Modifier.padding(horizontal = Spacing.s8, vertical = Spacing.s4),
                )
            }
        }
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = "0.25x–4x，步进 0.05x；长按画面临时 2x 加速",
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.sectionGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RoundStepButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "降低 0.05x 倍速",
                onClick = {
                    val next = PlaybackSpeedPolicy.stepDown(draftSpeed)
                    preview(next)
                    onCommit(next)
                },
            )
            Text(
                text = PlaybackSpeedPolicy.format(draftSpeed),
                style = MaterialTheme.typography.displaySmall.tabular(),
                color = appColors.textPrimary,
            )
            RoundStepButton(
                icon = Icons.Rounded.Add,
                contentDescription = "提高 0.05x 倍速",
                onClick = {
                    val next = PlaybackSpeedPolicy.stepUp(draftSpeed)
                    preview(next)
                    onCommit(next)
                },
            )
        }
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        Slider(
            value = draftSpeed,
            onValueChange = { preview(it) },
            onValueChangeFinished = { onCommit(draftSpeed) },
            valueRange = PlaybackSpeedPolicy.MIN_SPEED..PlaybackSpeedPolicy.MAX_SPEED,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = appColors.accent,
                inactiveTrackColor = appColors.surfaceHigh,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.s4),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = PlaybackSpeedPolicy.format(PlaybackSpeedPolicy.MIN_SPEED),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = appColors.textTertiary,
            )
            Text(
                text = PlaybackSpeedPolicy.format(PlaybackSpeedPolicy.MAX_SPEED),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.height(AppSpacing.blockGap))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        ) {
            PlaybackSpeedPolicy.PRESET_SPEEDS.forEach { option ->
                ChoiceChip(
                    text = PlaybackSpeedPolicy.format(option),
                    selected = abs(option - draftSpeed) < 0.005f,
                    onClick = {
                        preview(option)
                        onCommit(option)
                    },
                )
            }
        }
        Spacer(Modifier.height(AppSpacing.blockGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = {
                    preview(1f)
                    onCommit(1f)
                },
                enabled = canReset,
            ) {
                Text(
                    text = "恢复 1x",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (canReset) appColors.accent else appColors.textTertiary,
                )
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onClose) {
                Text(
                    text = "完成",
                    style = MaterialTheme.typography.labelLarge,
                    color = appColors.accent,
                )
            }
        }
    }
}

@Composable
private fun RoundStepButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(appColors.surfaceElevated)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = appColors.textPrimary,
            modifier = Modifier.size(24.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VolumeSheetContent(
    level: Float,
    onLevelChange: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val boosted = level > 1f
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "播放音量",
                style = MaterialTheme.typography.titleLarge,
                color = appColors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (boosted) {
                Surface(
                    shape = CircleShape,
                    color = appColors.accentContainer,
                ) {
                    Text(
                        text = "软件增益",
                        style = MaterialTheme.typography.labelSmall,
                        color = appColors.onAccentContainer,
                        modifier = Modifier.padding(horizontal = Spacing.s8, vertical = Spacing.s4),
                    )
                }
            }
        }
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = "0–200%，超过 100% 时启用软件增益突破系统最大音量",
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = VolumeGainPolicy.percentLabel(level),
                style = MaterialTheme.typography.displaySmall.tabular(),
                color = if (boosted) appColors.warning else appColors.textPrimary,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (boosted) {
                    "增益 ×${String.format(java.util.Locale.US, "%.2f", level)}"
                } else {
                    "标准范围"
                },
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = if (boosted) appColors.warning else appColors.textSecondary,
                modifier = Modifier.padding(bottom = Spacing.s4),
            )
        }
        Slider(
            value = level,
            onValueChange = onLevelChange,
            onValueChangeFinished = { onCommit(level) },
            valueRange = VolumeGainPolicy.MIN_LEVEL..VolumeGainPolicy.MAX_LEVEL,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = if (boosted) appColors.warning else appColors.accent,
                inactiveTrackColor = appColors.surfaceHigh,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.s4),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = VolumeGainPolicy.percentLabel(VolumeGainPolicy.MIN_LEVEL),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = appColors.textTertiary,
            )
            Text(
                text = VolumeGainPolicy.percentLabel(VolumeGainPolicy.MAX_LEVEL),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.height(AppSpacing.blockGap))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        ) {
            listOf(0f, 0.5f, 1f, 1.5f, 2f).forEach { option ->
                ChoiceChip(
                    text = VolumeGainPolicy.percentLabel(option),
                    selected = abs(option - level) < 0.005f,
                    onClick = {
                        onLevelChange(option)
                        onCommit(option)
                    },
                )
            }
        }
        Spacer(Modifier.height(AppSpacing.blockGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "系统音量由音量键单独控制，应用内音量叠加其上",
                style = MaterialTheme.typography.labelSmall,
                color = appColors.textTertiary,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text(
                    text = "完成",
                    style = MaterialTheme.typography.labelLarge,
                    color = appColors.accent,
                )
            }
        }
    }
}

@Composable
fun SleepTimerSheetContent(
    activeOption: SleepTimerOption?,
    onSelect: (SleepTimerOption?) -> Unit,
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
            text = "定时停止播放",
            style = MaterialTheme.typography.titleLarge,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = "到点自动暂停，息屏后依然生效",
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.sectionGap))
        val choices = listOf(
            SleepTimerOption.FIFTEEN to "15 分钟后停止",
            SleepTimerOption.THIRTY to "30 分钟后停止",
            SleepTimerOption.FORTY_FIVE to "45 分钟后停止",
            SleepTimerOption.SIXTY to "60 分钟后停止",
            SleepTimerOption.END_OF_CURRENT to "播完当前媒体后停止",
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            choices.forEach { (option, title) ->
                TimerOptionRow(
                    title = title,
                    selected = activeOption == option,
                    onClick = { onSelect(option) },
                )
            }
            if (activeOption != null) {
                Spacer(Modifier.height(Spacing.s8))
                TimerOptionRow(
                    title = "关闭定时",
                    selected = false,
                    isDismiss = true,
                    onClick = { onSelect(null) },
                )
            }
        }
    }
}

@Composable
private fun TimerOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    isDismiss: Boolean = false,
) {
    val shape = MaterialTheme.shapes.small
    val baseModifier = Modifier
        .fillMaxWidth()
        .clip(shape)
        .background(
            if (selected) appColors.accentContainer else Color.Transparent,
        )
    val interactionModifier = if (isDismiss) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
    }
    Row(
        modifier = baseModifier
            .then(interactionModifier)
            .heightIn(min = 52.dp)
            .padding(horizontal = Spacing.s12, vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isDismiss) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = appColors.error,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = when {
                isDismiss -> appColors.error
                selected -> appColors.onAccentContainer
                else -> appColors.textPrimary
            },
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "已选中",
                tint = appColors.accent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSheetsHost(
    speedSheetVisible: Boolean,
    speedSheetState: SheetState,
    speedScopeLabel: String,
    currentSpeed: Float,
    onSpeedPreview: (Float) -> Unit,
    onSpeedCommit: (Float) -> Unit,
    onSpeedClose: () -> Unit,
    volumeSheetVisible: Boolean,
    volumeSheetState: SheetState,
    volumeLevel: Float,
    onVolumeLevelChange: (Float) -> Unit,
    onVolumeCommit: (Float) -> Unit,
    onVolumeClose: () -> Unit,
    timerSheetVisible: Boolean,
    timerSheetState: SheetState,
    onTimerDismiss: () -> Unit,
    activeTimerOption: SleepTimerOption?,
    onTimerSelect: (SleepTimerOption?) -> Unit,
) {
    val sheetShape = MaterialTheme.shapes.extraLarge
    val dragHandle: @Composable () -> Unit = {
        BottomSheetDefaults.DragHandle(color = appColors.outline)
    }
    if (speedSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = onSpeedClose,
            sheetState = speedSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
        ) {
            SpeedSheetContent(
                currentSpeed = currentSpeed,
                speedScopeLabel = speedScopeLabel,
                onPreview = onSpeedPreview,
                onCommit = onSpeedCommit,
                onClose = onSpeedClose,
            )
        }
    }
    if (volumeSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = onVolumeClose,
            sheetState = volumeSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
        ) {
            VolumeSheetContent(
                level = volumeLevel,
                onLevelChange = onVolumeLevelChange,
                onCommit = onVolumeCommit,
                onDismiss = onVolumeClose,
            )
        }
    }
    if (timerSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = onTimerDismiss,
            sheetState = timerSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
        ) {
            SleepTimerSheetContent(
                activeOption = activeTimerOption,
                onSelect = onTimerSelect,
            )
        }
    }
}
