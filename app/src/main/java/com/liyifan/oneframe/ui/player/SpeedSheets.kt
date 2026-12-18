/*
[INPUT]: 依赖 Compose Material3 Slider/MaterialTheme、foundation FlowRow/BoxWithConstraints/Surface/selectableGroup/interaction.MutableInteractionSource 与 CircleShape、ui.platform.LocalDensity、图标 AppIcons.Remove/Add、ui.components（AppFocusIconButton、ChoiceChip、appFocusRing）、ui.theme（AppSpacing、Spacing、appColors、appSliderColors、tabular）、ui.res.stringResource、ui.semantics（contentDescription、heading、semantics、stateDescription）、同包 shouldStackSpeedScopeChips、R.string.player_* 资源、domain.PlaybackSpeedPolicy 与同包 PlayerSheetCommon.SheetTextAction
[OUTPUT]: 导出 SpeedSheetContent（倍速弹层内容）与文件内私有 RoundStepButton
[POS]: ui/player 弹层集合的倍速调节层。展示当前倍速作用域标签、±0.05x 步进按钮（AppFocusIconButton，带当前倍速 stateDescription 使读屏反馈改值）、经 PlaybackSpeedPolicy.snapToPreset 磁吸的滑杆（contentDescription 与格式化 stateDescription 避免读原始浮点）、selectableGroup 预设 ChoiceChip 与恢复 1x/完成；标题与作用域标题带 heading 语义；滑杆共享 InteractionSource 经 appFocusRing 绘制焦点环；作用域 ChoiceChip 经 BoxWithConstraints 与 shouldStackSpeedScopeChips 在大字号或窄宽时改为单列 fillMaxWidth 等宽排布，常规宽度保持并排等宽两列且标签最多三行不截断。底部安全区由宿主 appSheetWindowInsets 提供，内容不叠加 navigationBarsPadding。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.SpeedApplyScope
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.appFocusRing
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.appSliderColors
import com.liyifan.oneframe.ui.theme.tabular
import kotlin.math.abs
import com.liyifan.oneframe.ui.theme.AppComponentTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeedSheetContent(
    currentSpeed: Float,
    speedScopeLabel: String,
    speedScope: SpeedApplyScope = SpeedApplyScope.REMEMBER_GLOBALLY,
    onSpeedScopeChange: (SpeedApplyScope) -> Unit = {},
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
    val sliderInteractionSource = remember { MutableInteractionSource() }
    val speedSliderDescription = stringResource(R.string.player_speed_slider_description)
    val speedStateDescription = stringResource(
        R.string.player_hud_speed,
        PlaybackSpeedPolicy.format(draftSpeed),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(
                start = AppSpacing.sheetHorizontal,
                end = AppSpacing.sheetHorizontal,
                bottom = AppSpacing.sheetBottom,
            ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.player_playback_speed),
                style = MaterialTheme.typography.titleLarge,
                color = appColors.textPrimary,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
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
            text = stringResource(R.string.player_speed_description),
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.sectionGap))
        PlayerSheetSectionTitle(text = stringResource(R.string.settings_speed_scope_title))
        Spacer(Modifier.height(Spacing.s8))
        val fontScale = LocalDensity.current.fontScale
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            val stackScopeChips = shouldStackSpeedScopeChips(
                availableWidthDp = maxWidth.value,
                fontScale = fontScale,
            )
            val currentScopeLabel = stringResource(R.string.settings_speed_scope_current)
            val globalScopeLabel = stringResource(R.string.settings_speed_scope_global)
            if (stackScopeChips) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                    ChoiceChip(
                        text = currentScopeLabel,
                        selected = speedScope == SpeedApplyScope.CURRENT_MEDIA,
                        onClick = { onSpeedScopeChange(SpeedApplyScope.CURRENT_MEDIA) },
                        expand = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ChoiceChip(
                        text = globalScopeLabel,
                        selected = speedScope == SpeedApplyScope.REMEMBER_GLOBALLY,
                        onClick = { onSpeedScopeChange(SpeedApplyScope.REMEMBER_GLOBALLY) },
                        expand = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                ) {
                    ChoiceChip(
                        text = currentScopeLabel,
                        selected = speedScope == SpeedApplyScope.CURRENT_MEDIA,
                        onClick = { onSpeedScopeChange(SpeedApplyScope.CURRENT_MEDIA) },
                        expand = true,
                        modifier = Modifier.weight(1f),
                    )
                    ChoiceChip(
                        text = globalScopeLabel,
                        selected = speedScope == SpeedApplyScope.REMEMBER_GLOBALLY,
                        onClick = { onSpeedScopeChange(SpeedApplyScope.REMEMBER_GLOBALLY) },
                        expand = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Spacer(Modifier.height(AppSpacing.sectionGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RoundStepButton(
                icon = AppIcons.Remove,
                contentDescription = stringResource(R.string.player_speed_decrease),
                stateDescription = speedStateDescription,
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
                icon = AppIcons.Add,
                contentDescription = stringResource(R.string.player_speed_increase),
                stateDescription = speedStateDescription,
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
            colors = appSliderColors(),
            interactionSource = sliderInteractionSource,
            modifier = Modifier
                .fillMaxWidth()
                .appFocusRing(interactionSource = sliderInteractionSource)
                .semantics {
                    contentDescription = speedSliderDescription
                    stateDescription = speedStateDescription
                },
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
            modifier = Modifier.selectableGroup(),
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
                text = stringResource(R.string.player_speed_reset),
                enabled = canReset,
                onClick = {
                    preview(1f)
                    onCommit(1f)
                },
            )
            Spacer(Modifier.weight(1f))
            SheetTextAction(
                text = stringResource(R.string.player_action_done),
                enabled = true,
                onClick = onClose,
            )
        }
    }
}

@Composable
private fun RoundStepButton(
    icon: ImageVector,
    contentDescription: String,
    stateDescription: String,
    onClick: () -> Unit,
) {
    AppFocusIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(AppComponentTokens.IconButtonSize)
            .clip(CircleShape)
            .background(appColors.surfaceElevated)
            .semantics { this.stateDescription = stateDescription },
        focusCornerRadius = AppComponentTokens.IconButtonCornerRadius,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = appColors.textPrimary,
            modifier = Modifier.size(AppIconSize.s24),
        )
    }
}
