/*
[INPUT]: 依赖 Compose Material3 Slider、Switch、SwitchDefaults、HorizontalDivider、MaterialTheme、图标；依赖 foundation FlowRow/布局/selectable/verticalScroll、LazyColumn/itemsIndexed；依赖 ui.components.ChoiceChip、ui.formatDuration、ui.formatPlaybackTime；依赖 domain（AbRepeatPolicy、AbRepeatState、AbRepeatError、AudioEqualizerPolicy、EqualizerPreset、PlaybackSpeedPolicy、VolumeGainPolicy、SleepTimerOption、TrackChoice、RepeatMode）与 ui.theme
[OUTPUT]: 导出 SpeedSheetContent、VolumeSheetContent、BrightnessSheetContent、SleepTimerSheetContent、TrackSelectionSheetContent、QueueSheetContent 与装配六个 ModalBottomSheet 的 PlayerSheetsHost
[POS]: ui/player 的底部弹层集合。PlayerSheetsHost 统一弹层外观（surface 底、24dp 圆角、outline 拖拽条）并装配倍速/音量/亮度/定时/音轨与字幕/播放队列内容；倍速滑杆经 PlaybackSpeedPolicy.snapToPreset、音量滑杆经 VolumeGainPolicy.snapToKeyLevel 做关键档位磁吸；音量弹层底部扩展「音频均衡器」区块（开关、设备不支持提示、5 个预设 ChoiceChip 与 5 段频率增益等宽读数，参数带默认值保持旧调用兼容）；亮度弹层提供 0.01–1 步进 0.01 滑杆、25/50/75/100% 预设、跟随系统恢复与百分比无障碍 stateDescription；音轨与字幕弹层按选项列表渲染单选行并本地乐观更新选中态，另有外挂字幕节显示当前外挂字幕标签、「已为当前媒体记住」提示、移除外挂字幕与选择字幕文件操作；播放队列弹层显示同目录同类型条目、循环模式 ChoiceChip、A-B 循环控制区（A/B 点时间、当前位置、设为 A 点/设为 B 点/清除循环按钮、说明文字与 B 点非法内联提示）与当前项高亮并调用队列选择回调；PlayerScreen 传入可见性、SheetState、A-B 状态与提交回调。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AbRepeatError
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.domain.AudioEqualizerPolicy
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.RepeatMode
import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.TrackChoice
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import kotlin.math.abs
import kotlin.math.roundToInt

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
            onValueChange = { preview(PlaybackSpeedPolicy.snapToPreset(it)) },
            onValueChangeFinished = { onCommit(draftSpeed) },
            valueRange = PlaybackSpeedPolicy.MIN_SPEED..PlaybackSpeedPolicy.MAX_SPEED,
            colors = SliderDefaults.colors(
                thumbColor = appColors.textPrimary,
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
            SheetTextAction(
                text = "恢复 1x",
                enabled = canReset,
                onClick = {
                    preview(1f)
                    onCommit(1f)
                },
            )
            Spacer(Modifier.weight(1f))
            SheetTextAction(
                text = "完成",
                enabled = true,
                onClick = onClose,
            )
        }
    }
}

@Composable
private fun SheetTextAction(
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
    equalizerSupported: Boolean = false,
    equalizerEnabled: Boolean = false,
    onEqualizerEnabledChange: (Boolean) -> Unit = {},
    selectedPreset: EqualizerPreset = EqualizerPreset.FLAT,
    onPresetSelect: (EqualizerPreset) -> Unit = {},
) {
    val boosted = level > 1f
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
            onValueChange = { onLevelChange(VolumeGainPolicy.snapToKeyLevel(it)) },
            onValueChangeFinished = { onCommit(level) },
            valueRange = VolumeGainPolicy.MIN_LEVEL..VolumeGainPolicy.MAX_LEVEL,
            colors = SliderDefaults.colors(
                thumbColor = appColors.textPrimary,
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
        HorizontalDivider(color = appColors.borderSubtle)
        Spacer(Modifier.height(AppSpacing.blockGap))
        EqualizerSection(
            supported = equalizerSupported,
            enabled = equalizerEnabled,
            onEnabledChange = onEqualizerEnabledChange,
            selectedPreset = selectedPreset,
            onPresetSelect = onPresetSelect,
        )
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
            Spacer(Modifier.width(Spacing.s8))
            SheetTextAction(
                text = "完成",
                enabled = true,
                onClick = onDismiss,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EqualizerSection(
    supported: Boolean,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    selectedPreset: EqualizerPreset,
    onPresetSelect: (EqualizerPreset) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "音频均衡器",
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                )
                Spacer(Modifier.height(AppSpacing.tightGap))
                Text(
                    text = "仅影响本机播放，不修改系统音效",
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
            Spacer(Modifier.width(Spacing.s8))
            Switch(
                checked = enabled && supported,
                onCheckedChange = onEnabledChange,
                enabled = supported,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = appColors.onAccent,
                    checkedTrackColor = appColors.accent,
                    checkedBorderColor = appColors.accent,
                    uncheckedThumbColor = appColors.textTertiary,
                    uncheckedTrackColor = appColors.surfaceHigh,
                    uncheckedBorderColor = appColors.outline,
                ),
                modifier = Modifier.semantics { contentDescription = "音频均衡器开关" },
            )
        }
        if (!supported) {
            Spacer(Modifier.height(Spacing.s8))
            Text(
                text = "当前设备不支持均衡器",
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        } else if (enabled) {
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            ) {
                AudioEqualizerPolicy.SELECTABLE_PRESETS.forEach { preset ->
                    ChoiceChip(
                        text = AudioEqualizerPolicy.presetLabelZh(preset),
                        selected = preset == selectedPreset,
                        onClick = { onPresetSelect(preset) },
                    )
                }
            }
            Spacer(Modifier.height(Spacing.s12))
            val gains = AudioEqualizerPolicy.valuesFor(selectedPreset)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AudioEqualizerPolicy.BAND_CENTER_FREQUENCIES_HZ.forEachIndexed { index, frequencyHz ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = equalizerFrequencyLabel(frequencyHz),
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = appColors.textTertiary,
                        )
                        Spacer(Modifier.height(Spacing.s4))
                        Text(
                            text = AudioEqualizerPolicy.formatGain(
                                gains.getOrElse(index) { 0 },
                            ),
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = appColors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

private fun equalizerFrequencyLabel(frequencyHz: Int): String {
    if (frequencyHz < 1000) return "$frequencyHz"
    val kilohertz = frequencyHz / 1000
    val tenths = (frequencyHz % 1000) / 100
    return if (tenths == 0) "${kilohertz}k" else "$kilohertz.${tenths}k"
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrightnessSheetContent(
    brightness: Float,
    onBrightnessChange: (Float) -> Unit,
    onFollowSystem: () -> Unit,
    onClose: () -> Unit,
) {
    val clampedBrightness = brightness.coerceIn(BRIGHTNESS_MIN, BRIGHTNESS_MAX)
    val percentLabel = formatBrightnessPercent(clampedBrightness)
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
            text = "画面亮度",
            style = MaterialTheme.typography.titleLarge,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = "仅调整播放页窗口亮度，离开播放页后恢复原亮度",
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = percentLabel,
                style = MaterialTheme.typography.displaySmall.tabular(),
                color = appColors.textPrimary,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "1%–100%",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = appColors.textSecondary,
                modifier = Modifier.padding(bottom = Spacing.s4),
            )
        }
        Slider(
            value = clampedBrightness,
            onValueChange = { raw ->
                onBrightnessChange(stepBrightness(raw))
            },
            valueRange = BRIGHTNESS_MIN..BRIGHTNESS_MAX,
            colors = SliderDefaults.colors(
                thumbColor = appColors.textPrimary,
                activeTrackColor = appColors.accent,
                inactiveTrackColor = appColors.surfaceHigh,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "画面亮度调节"
                    stateDescription = percentLabel
                },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.s4),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatBrightnessPercent(BRIGHTNESS_MIN),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = appColors.textTertiary,
            )
            Text(
                text = formatBrightnessPercent(BRIGHTNESS_MAX),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.height(AppSpacing.blockGap))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        ) {
            BRIGHTNESS_PRESETS.forEach { option ->
                ChoiceChip(
                    text = formatBrightnessPercent(option),
                    selected = abs(option - clampedBrightness) < 0.005f,
                    onClick = { onBrightnessChange(option) },
                )
            }
        }
        Spacer(Modifier.height(AppSpacing.blockGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SheetTextAction(
                text = "跟随系统",
                enabled = true,
                onClick = onFollowSystem,
            )
            Spacer(Modifier.weight(1f))
            SheetTextAction(
                text = "完成",
                enabled = true,
                onClick = onClose,
            )
        }
    }
}

private const val BRIGHTNESS_MIN = 0.01f
private const val BRIGHTNESS_MAX = 1f
private val BRIGHTNESS_PRESETS: List<Float> = listOf(0.25f, 0.5f, 0.75f, 1f)

private fun stepBrightness(raw: Float): Float {
    val clamped = raw.coerceIn(BRIGHTNESS_MIN, BRIGHTNESS_MAX)
    return ((clamped * 100f).roundToInt() / 100f).coerceIn(BRIGHTNESS_MIN, BRIGHTNESS_MAX)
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
    val interactionModifier = if (isDismiss) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .then(interactionModifier)
            .heightIn(min = 52.dp)
            .padding(vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = when {
                isDismiss -> appColors.error
                selected -> appColors.accent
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

@Composable
fun TrackSelectionSheetContent(
    audioChoices: List<TrackChoice>,
    subtitleChoices: List<TrackChoice>,
    onAudioSelect: (String) -> Unit,
    onSubtitleSelect: (String?) -> Unit,
    onClose: () -> Unit,
    externalSubtitleLabel: String? = null,
    onPickSubtitleFile: () -> Unit = {},
    onRemoveExternalSubtitle: () -> Unit = {},
) {
    var optimisticAudioId by remember(audioChoices) { mutableStateOf<String?>(null) }
    var optimisticSubtitleApplied by remember(subtitleChoices) { mutableStateOf(false) }
    var optimisticSubtitleId by remember(subtitleChoices) { mutableStateOf<String?>(null) }
    val hasSubtitleTracks = subtitleChoices.any { it.id != null }
    val selectedAudioId = optimisticAudioId ?: audioChoices.firstOrNull { it.isSelected }?.id
    val selectedSubtitleId = if (optimisticSubtitleApplied) {
        optimisticSubtitleId
    } else {
        subtitleChoices.firstOrNull { it.isSelected }?.id
    }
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
        Text(
            text = "音轨与字幕",
            style = MaterialTheme.typography.titleLarge,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = "来自当前媒体文件的内嵌轨道",
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.sectionGap))
        Text(
            text = "音轨",
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(Spacing.s8))
        if (audioChoices.isEmpty()) {
            Text(
                text = "当前媒体没有可切换的音轨",
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
                audioChoices.forEach { choice ->
                    TrackOptionRow(
                        label = choice.label,
                        selected = choice.id == selectedAudioId,
                        onClick = {
                            choice.id?.let { id ->
                                optimisticAudioId = id
                                onAudioSelect(id)
                            }
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(AppSpacing.sectionGap))
        Text(
            text = "字幕",
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(Spacing.s8))
        if (!hasSubtitleTracks) {
            Text(
                text = "当前媒体没有内嵌字幕",
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
                subtitleChoices.forEach { choice ->
                    TrackOptionRow(
                        label = choice.label,
                        selected = choice.id == selectedSubtitleId,
                        onClick = {
                            optimisticSubtitleApplied = true
                            optimisticSubtitleId = choice.id
                            onSubtitleSelect(choice.id)
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(AppSpacing.sectionGap))
        Text(
            text = "外挂字幕",
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(Spacing.s8))
        if (externalSubtitleLabel != null) {
            Text(
                text = "已为当前媒体记住，下次打开自动恢复",
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
            Spacer(Modifier.height(Spacing.s4))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = externalSubtitleLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(Spacing.s8))
                SheetTextAction(
                    text = "移除外挂字幕",
                    enabled = true,
                    onClick = onRemoveExternalSubtitle,
                )
            }
        } else {
            Text(
                text = "未添加外挂字幕，可从系统文件选择器选择本地字幕文件",
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.height(Spacing.s8))
        SheetTextAction(
            text = "选择字幕文件",
            enabled = true,
            onClick = onPickSubtitleFile,
        )
        Spacer(Modifier.height(AppSpacing.blockGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            SheetTextAction(
                text = "完成",
                enabled = true,
                onClick = onClose,
            )
        }
    }
}

@Composable
private fun TrackOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) appColors.accent else appColors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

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
    tracksSheetVisible: Boolean = false,
    tracksSheetState: SheetState? = null,
    audioChoices: List<TrackChoice> = emptyList(),
    subtitleChoices: List<TrackChoice> = emptyList(),
    onAudioSelect: (String) -> Unit = {},
    onSubtitleSelect: (String?) -> Unit = {},
    onTracksDismiss: () -> Unit = {},
    externalSubtitleLabel: String? = null,
    onPickSubtitleFile: () -> Unit = {},
    onRemoveExternalSubtitle: () -> Unit = {},
    brightnessSheetVisible: Boolean = false,
    brightnessSheetState: SheetState? = null,
    brightnessValue: Float = 0.5f,
    onBrightnessChange: (Float) -> Unit = {},
    onFollowSystemBrightness: () -> Unit = {},
    onBrightnessClose: () -> Unit = {},
    queueSheetVisible: Boolean = false,
    queueSheetState: SheetState? = null,
    onQueueDismiss: () -> Unit = {},
    queueItems: List<MediaItemEntity> = emptyList(),
    currentMediaId: Long = -1L,
    onSelectQueueIndex: (Int) -> Unit = {},
    repeatMode: RepeatMode = RepeatMode.OFF,
    onRepeatModeChange: (RepeatMode) -> Unit = {},
    abRepeatState: AbRepeatState = AbRepeatPolicy.start(),
    queuePositionMs: Long = 0L,
    queueDurationMs: Long = 0L,
    onSetAbA: () -> Unit = {},
    onSetAbB: () -> Unit = {},
    onClearAb: () -> Unit = {},
    equalizerSupported: Boolean = false,
    equalizerEnabled: Boolean = false,
    onEqualizerEnabledChange: (Boolean) -> Unit = {},
    equalizerPreset: EqualizerPreset = EqualizerPreset.FLAT,
    onEqualizerPresetSelect: (EqualizerPreset) -> Unit = {},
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
                equalizerSupported = equalizerSupported,
                equalizerEnabled = equalizerEnabled,
                onEqualizerEnabledChange = onEqualizerEnabledChange,
                selectedPreset = equalizerPreset,
                onPresetSelect = onEqualizerPresetSelect,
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
    if (brightnessSheetVisible) {
        val resolvedBrightnessSheetState = brightnessSheetState
            ?: rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onBrightnessClose,
            sheetState = resolvedBrightnessSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
        ) {
            BrightnessSheetContent(
                brightness = brightnessValue,
                onBrightnessChange = onBrightnessChange,
                onFollowSystem = onFollowSystemBrightness,
                onClose = onBrightnessClose,
            )
        }
    }
    if (tracksSheetVisible) {
        val resolvedTracksSheetState = tracksSheetState
            ?: rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onTracksDismiss,
            sheetState = resolvedTracksSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
        ) {
            TrackSelectionSheetContent(
                audioChoices = audioChoices,
                subtitleChoices = subtitleChoices,
                onAudioSelect = onAudioSelect,
                onSubtitleSelect = onSubtitleSelect,
                onClose = onTracksDismiss,
                externalSubtitleLabel = externalSubtitleLabel,
                onPickSubtitleFile = onPickSubtitleFile,
                onRemoveExternalSubtitle = onRemoveExternalSubtitle,
            )
        }
    }
    if (queueSheetVisible) {
        val resolvedQueueSheetState = queueSheetState
            ?: rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onQueueDismiss,
            sheetState = resolvedQueueSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
        ) {
            QueueSheetContent(
                items = queueItems,
                currentMediaId = currentMediaId,
                repeatMode = repeatMode,
                onRepeatModeChange = onRepeatModeChange,
                onSelectIndex = { index ->
                    onQueueDismiss()
                    onSelectQueueIndex(index)
                },
                abRepeatState = abRepeatState,
                currentPositionMs = queuePositionMs,
                durationMs = queueDurationMs,
                onSetA = onSetAbA,
                onSetB = onSetAbB,
                onClearAb = onClearAb,
            )
        }
    }
}
