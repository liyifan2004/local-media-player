/*
[INPUT]: 依赖 Compose Material3 Slider/SliderDefaults/Switch/SwitchDefaults/HorizontalDivider/MaterialTheme、foundation FlowRow/verticalScroll、ui.components.ChoiceChip、ui.theme（AppSpacing、Spacing、appColors、tabular）、domain（VolumeGainPolicy、AudioEqualizerPolicy、EqualizerPreset）与同包 PlayerSheetCommon.SheetTextAction
[OUTPUT]: 导出 VolumeSheetContent（音量弹层内容）与文件内私有 EqualizerSection、equalizerFrequencyLabel
[POS]: ui/player 弹层集合的音量调节层。音量滑杆经 VolumeGainPolicy.snapToKeyLevel 磁吸并显示软件增益倍数；底部「音频均衡器」区块含开关、设备不支持提示、5 个预设 ChoiceChip 与 5 段频率增益等宽读数，均衡器参数带默认值保持旧调用兼容。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.domain.AudioEqualizerPolicy
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import kotlin.math.abs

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
