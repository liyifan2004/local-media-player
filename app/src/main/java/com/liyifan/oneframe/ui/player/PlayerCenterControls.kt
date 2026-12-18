/*
[INPUT]: 依赖 Compose 布局/手势/焦点/图形与语义、ui.theme（AppComponentTokens、AppPlayerLayout、AppSpacing、AppIconSize、AppIcons、MediaOverlayTokens、appColors、tabular、rememberAppFocusIndicationForShape、seekIconScaleX）、ui.components.AppTooltip/AppFocusIconButton、PlayerPressRepeat.seekPressRepeat 与同包 resolvePlayerCenterControlsLayout、R.string.player_* 资源
[OUTPUT]: 导出 PlayerCenterControls；文件内私有可组合 PlayerIconButton 与 SeekStepButton
[POS]: ui/player 的中心播放控制组。PlayerCenterControls 经 BoxWithConstraints 与 resolvePlayerCenterControlsLayout 在可用宽度不足 304dp 时切换紧凑按钮与 4dp 间距，支持 primaryOnly 仅渲染紧凑主播放键；主播放键 72dp 配 32dp 图标，步进按钮为 widthIn(min)/heightIn(min) 自适应胶囊并在 RTL 镜像图标；透明背景次级按钮使用 BadgeScrim 圆形深色底。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppTooltip
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppPlayerLayout
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.mediaPrimaryButtonColors
import com.liyifan.oneframe.ui.theme.tabular

@Composable
private fun PlayerIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = AppComponentTokens.TouchTarget,
    iconSize: Dp = AppIconSize.s24,
    tint: Color = MediaOverlayTokens.OverlayTextPrimary,
    background: Color,
    tooltipDescription: String? = null,
) {
    AppFocusIconButton(
        onClick = onClick,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background),
        enabled = enabled,
        focusCornerRadius = size / 2,
        tooltip = contentDescription,
        tooltipDescription = tooltipDescription,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else MediaOverlayTokens.disabledOverlayTint(tint),
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun SeekStepButton(
    icon: ImageVector,
    seconds: Long,
    contentDescription: String,
    background: Color,
    foreground: Color,
    onClick: () -> Unit,
    tooltipDescription: String? = null,
    size: Dp = AppPlayerLayout.stepButtonSize,
    minWidth: Dp = AppPlayerLayout.stepButtonSize,
    focusCornerRadius: Dp = AppPlayerLayout.stepButtonCornerRadius,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    AppTooltip(label = contentDescription, description = tooltipDescription) {
        Box(
            modifier = Modifier
                .widthIn(min = minWidth)
                .heightIn(min = size)
                .clip(CircleShape)
                .background(background)
                .semantics { this.contentDescription = contentDescription }
                .seekPressRepeat(
                    enabled = true,
                    onClickLabel = contentDescription,
                    focusCornerRadius = focusCornerRadius,
                    onClick = onClick,
                )
                .padding(horizontal = Spacing.s4),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier
                        .size(AppIconSize.s20)
                        .graphicsLayer { scaleX = seekIconScaleX(isRtl) },
                )
                Text(
                    text = stringResource(R.string.player_seek_step_seconds, seconds.toInt()),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MediaOverlayTokens.emphasizedOverlayText(foreground),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
fun PlayerCenterControls(
    isPlaying: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    stepMs: Long,
    onPrevious: () -> Unit,
    onRewind: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onForward: () -> Unit,
    onNext: () -> Unit,
    controlBackground: Color,
    foreground: Color = MediaOverlayTokens.OverlayTextPrimary,
    transparentBackground: Boolean = false,
    modifier: Modifier = Modifier,
    primaryButtonModifier: Modifier = Modifier,
    primaryOnly: Boolean = false,
) {
    val stepSeconds = stepMs / 1000L
    // 视频透明控制组为次级控制按钮加圆形深色底，亮画面上白图标与步长文字保持 WCAG AA 对比。
    val buttonBackground = if (transparentBackground) {
        MediaOverlayTokens.BadgeScrim
    } else {
        controlBackground
    }
    val primaryColors = appColors.mediaPrimaryButtonColors(onMediaOverlay = transparentBackground)
    val primaryBackground = primaryColors.background
    BoxWithConstraints(modifier = modifier) {
        val layout = resolvePlayerCenterControlsLayout(
            availableWidthDp = maxWidth.value,
            normalSecondaryButtonDp = AppComponentTokens.IconButtonSize.value,
            normalStepButtonDp = AppPlayerLayout.stepButtonSize.value,
            normalPrimaryButtonDp = AppPlayerLayout.primaryButtonSize.value,
            normalGapDp = AppSpacing.controlGap.value,
            compactSecondaryButtonDp = AppPlayerLayout.compactCenterSecondaryButtonSize.value,
            compactStepButtonDp = AppPlayerLayout.compactCenterStepButtonSize.value,
            compactPrimaryButtonDp = AppPlayerLayout.compactCenterPrimaryButtonSize.value,
            compactGapDp = AppSpacing.compactControlGap.value,
        )
        val secondaryButtonSize = if (layout.compact) {
            AppPlayerLayout.compactCenterSecondaryButtonSize
        } else {
            AppComponentTokens.IconButtonSize
        }
        val stepButtonSize = if (layout.compact) {
            AppPlayerLayout.compactCenterStepButtonSize
        } else {
            AppPlayerLayout.stepButtonSize
        }
        val stepButtonMinWidth = layout.stepButtonMinWidthDp.dp
        val stepFocusCornerRadius = if (layout.compact) {
            stepButtonSize / 2
        } else {
            AppPlayerLayout.stepButtonCornerRadius
        }
        val primaryButtonSize = if (primaryOnly || layout.compact) {
            AppPlayerLayout.compactCenterPrimaryButtonSize
        } else {
            AppPlayerLayout.primaryButtonSize
        }
        val primaryFocusCornerRadius = if (primaryOnly || layout.compact) {
            AppPlayerLayout.compactCenterPrimaryButtonCornerRadius
        } else {
            AppPlayerLayout.primaryButtonCornerRadius
        }
        val controlGap = layout.gapDp.dp
        val playPauseButton: @Composable () -> Unit = {
            AppFocusIconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier
                    .size(primaryButtonSize)
                    .clip(CircleShape)
                    .background(primaryBackground)
                    .then(primaryButtonModifier),
                focusCornerRadius = primaryFocusCornerRadius,
                tooltip = if (isPlaying) stringResource(R.string.player_pause) else stringResource(R.string.player_play),
                tooltipDescription = stringResource(R.string.player_play_pause_hint),
            ) {
                Icon(
                    imageVector = if (isPlaying) AppIcons.Pause else AppIcons.PlayArrow,
                    contentDescription = if (isPlaying) {
                        stringResource(R.string.player_pause)
                    } else {
                        stringResource(R.string.player_play)
                    },
                    tint = primaryColors.foreground,
                    modifier = Modifier.size(AppIconSize.s32),
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(controlGap),
        ) {
            if (!primaryOnly) {
                PlayerIconButton(
                    icon = AppIcons.SkipPrevious,
                    contentDescription = stringResource(R.string.player_previous),
                    onClick = onPrevious,
                    enabled = hasPrevious,
                    size = secondaryButtonSize,
                    background = buttonBackground,
                    tint = foreground,
                    tooltipDescription = stringResource(R.string.player_previous_hint),
                )
                SeekStepButton(
                    icon = AppIcons.FastRewind,
                    seconds = stepSeconds,
                    contentDescription = stringResource(R.string.player_rewind_seconds, stepSeconds.toInt()),
                    background = buttonBackground,
                    foreground = foreground,
                    onClick = onRewind,
                    tooltipDescription = stringResource(R.string.player_rewind_hint),
                    size = stepButtonSize,
                    minWidth = stepButtonMinWidth,
                    focusCornerRadius = stepFocusCornerRadius,
                )
            }
            playPauseButton()
            if (!primaryOnly) {
                SeekStepButton(
                    icon = AppIcons.FastForward,
                    seconds = stepSeconds,
                    contentDescription = stringResource(R.string.player_forward_seconds, stepSeconds.toInt()),
                    background = buttonBackground,
                    foreground = foreground,
                    onClick = onForward,
                    tooltipDescription = stringResource(R.string.player_forward_hint),
                    size = stepButtonSize,
                    minWidth = stepButtonMinWidth,
                    focusCornerRadius = stepFocusCornerRadius,
                )
                PlayerIconButton(
                    icon = AppIcons.SkipNext,
                    contentDescription = stringResource(R.string.player_next),
                    onClick = onNext,
                    enabled = hasNext,
                    size = secondaryButtonSize,
                    background = buttonBackground,
                    tint = foreground,
                    tooltipDescription = stringResource(R.string.player_next_hint),
                )
            }
        }
    }
}
