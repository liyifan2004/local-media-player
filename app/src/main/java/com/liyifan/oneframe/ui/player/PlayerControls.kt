/*
[INPUT]: 依赖 Compose BoxWithConstraints/布局/语义/焦点/图形、Media3 无关的 PlayerHud 之外控制状态、domain.AbRepeatPolicy/AbRepeatState/VolumeGainPolicy、ui.components（AppFocusIconButton、PlayerSeekBar）、ui.theme（AppComponentTokens、AppIconSize、AppIcons、AppPlayerLayout、AppSpacing、Spacing、MediaOverlayTokens、appColors、playerAudioSeekBarColors、overlayAccent、rememberAppFocusIndicationForShape、tabular）、同包 PlayerLockEntryButton、PlayerHaptics、formatPlaybackTime、formatPlaybackSpeed、bottomBarUsableWidthDp、shouldStackBottomControls、formatPlaybackDurationLabel、playerUtilityButtonDescription、seekIconScaleX 与 R.string.player_* 资源
[OUTPUT]: 导出 PlayerBottomControls、internal PlayerBottomControlsLive；文件内私有可组合 PlayerIconUtilityButton、PlayerVolumeUtilityButton、PlayerSpeedUtilityButton、BottomTimerLabelRow、LivePlayerSeekBar、AbRepeatMarkerOverlay、LivePlaybackTimeTexts 与 PlayerUtilityButton
[POS]: ui/player 的底栏控制层组件。PlayerBottomControlsLive 以 provider lambda 延迟读取位置/缓冲/时长/定时/音量/倍速并在叶子组件重组，经 BoxWithConstraints 实测宽度并由 shouldStackBottomControls 在大字号或窄宽时拆行；底栏叠加进度条、A-B 标记与区间高亮、定时与 A-B 状态行，工具区包含音轨与字幕、播放队列、定时三个 AppFocusIconButton 图标入口（PlayerIconUtilityButton）及音量/倍速/锁定工具按钮，锁定按钮仅在视频深色遮罩（darkOverlay）且非电视时显示、音频页不显示；视频深色遮罩进度条使用固定白填充，音频页使用 playerAudioSeekBarColors；时间文本时长未知时经资源分隔符显示「当前时间 · 时长未知」。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppTooltip
import com.liyifan.oneframe.ui.components.PlayerSeekBar
import com.liyifan.oneframe.ui.components.rememberAppWindowSize
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanHorizontal
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
import com.liyifan.oneframe.ui.formatPlaybackSpeed
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppPlayerLayout
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.LocalAppColors
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.overlayAccent
import com.liyifan.oneframe.ui.theme.playerAudioSeekBarColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tabular
import kotlin.math.abs

@Composable
fun PlayerBottomControls(
    displayedPositionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    speed: Float,
    volumeLevel: Float,
    timerLabel: String?,
    isScrubbing: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onSpeedClick: () -> Unit,
    onVolumeClick: () -> Unit,
    onTimerClick: () -> Unit,
    modifier: Modifier = Modifier,
    onScrubCancel: () -> Unit = {},
    onLockClick: () -> Unit = {},
    darkOverlay: Boolean = true,
    onAccessibilitySeek: ((fraction: Float) -> Unit)? = null,
    hapticsEnabled: Boolean = true,
    scrubPreview: ImageBitmap? = null,
    upFocusRequester: FocusRequester? = null,
) {
    PlayerBottomControlsLive(
        positionMs = { displayedPositionMs },
        bufferedPositionMs = { bufferedPositionMs },
        durationMs = { durationMs },
        timerLabel = { timerLabel },
        speed = { speed },
        volumeLevel = { volumeLevel },
        isScrubbing = isScrubbing,
        onScrubStart = onScrubStart,
        onScrub = onScrub,
        onScrubEnd = onScrubEnd,
        onScrubCancel = onScrubCancel,
        onSpeedClick = onSpeedClick,
        onVolumeClick = onVolumeClick,
        onTimerClick = onTimerClick,
        onLockClick = onLockClick,
        modifier = modifier,
        darkOverlay = darkOverlay,
        onAccessibilitySeek = onAccessibilitySeek,
        hapticsEnabled = hapticsEnabled,
        scrubPreview = scrubPreview,
        upFocusRequester = upFocusRequester,
    )
}

/**
 * 播放器底部控制栏的延迟读取版本：位置/缓冲/时长/定时文案在各自叶子组件重组域内读取，
 * 播放进度 200ms 更新只驱动进度条与时间文本，不重组整页与静态工具行。
 */
@Composable
internal fun PlayerBottomControlsLive(
    positionMs: () -> Long,
    bufferedPositionMs: () -> Long,
    durationMs: () -> Long,
    timerLabel: () -> String?,
    speed: () -> Float,
    volumeLevel: () -> Float,
    isScrubbing: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onSpeedClick: () -> Unit,
    onVolumeClick: () -> Unit,
    onTimerClick: () -> Unit,
    onTracksClick: () -> Unit = {},
    onQueueClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    onScrubCancel: () -> Unit = {},
    onLockClick: () -> Unit = {},
    darkOverlay: Boolean = true,
    onAccessibilitySeek: ((fraction: Float) -> Unit)? = null,
    hapticsEnabled: Boolean = true,
    scrubPreview: ImageBitmap? = null,
    upFocusRequester: FocusRequester? = null,
    keyboardSeekStepMs: Long = 10_000L,
    abRepeatState: AbRepeatState = AbRepeatPolicy.start(),
    abRepeatEnabled: Boolean = false,
    onAbClick: (() -> Unit)? = null,
    speedTriggerModifier: Modifier = Modifier,
    volumeTriggerModifier: Modifier = Modifier,
    timerTriggerModifier: Modifier = Modifier,
    abTriggerModifier: Modifier = Modifier,
) {
    val primaryText = if (darkOverlay) MediaOverlayTokens.OverlayTextPrimary else appColors.textPrimary
    val secondaryText = if (darkOverlay) MediaOverlayTokens.overlayTextSoft else appColors.textTertiary
    val overlayAccent = appColors.overlayAccent(darkOverlay)
    val baseColors = appColors
    val seekBarColors = if (darkOverlay) {
        // 视频深色遮罩进度条：填充与滑块固定白，对最坏白帧+底栏遮罩上的 ScrubTrack 与缓冲轨 ≥3:1。
        baseColors.copy(accent = MediaOverlayTokens.OverlayTextPrimary)
    } else {
        // 音频页非暗遮罩进度条：底轨/缓冲/已播由 playerAudioSeekBarColors 推导并满足 ≥3:1 层级对比。
        baseColors.playerAudioSeekBarColors
    }
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    val televisionUi = rememberTelevisionDevice()
    val platformHaptic = LocalHapticFeedback.current
    val currentHapticsEnabled = rememberUpdatedState(hapticsEnabled)
    val seekBarHaptic = remember(platformHaptic) {
        gatedPlayerHapticFeedback(platformHaptic) { currentHapticsEnabled.value }
    }
    val abLoopActive = abRepeatEnabled && AbRepeatPolicy.isActive(abRepeatState)
    val fontScale = LocalDensity.current.fontScale
    val horizontalPadding = AppSpacing.screenHorizontal + tvOverscanHorizontal
    val utilityButtons: @Composable RowScope.() -> Unit = {
        val iconTint = if (darkOverlay) MediaOverlayTokens.overlayText else appColors.textSecondary
        PlayerIconUtilityButton(
            icon = AppIcons.Subtitles,
            contentDescription = stringResource(R.string.player_tracks_and_subtitles),
            tint = iconTint,
            upFocusRequester = upFocusRequester,
            onClick = onTracksClick,
        )
        Spacer(Modifier.width(AppSpacing.controlGap))
        PlayerIconUtilityButton(
            icon = AppIcons.QueueMusic,
            contentDescription = stringResource(R.string.player_playback_queue),
            tint = iconTint,
            upFocusRequester = upFocusRequester,
            onClick = onQueueClick,
        )
        Spacer(Modifier.width(AppSpacing.controlGap))
        PlayerIconUtilityButton(
            icon = AppIcons.Timer,
            contentDescription = stringResource(R.string.player_sleep_timer_title),
            tint = iconTint,
            upFocusRequester = upFocusRequester,
            onClick = onTimerClick,
        )
        Spacer(Modifier.width(AppSpacing.controlGap))
        PlayerVolumeUtilityButton(
            volumeLevel = volumeLevel,
            darkOverlay = darkOverlay,
            primaryText = primaryText,
            upFocusRequester = upFocusRequester,
            triggerModifier = volumeTriggerModifier,
            onClick = onVolumeClick,
        )
        Spacer(Modifier.width(AppSpacing.controlGap))
        PlayerSpeedUtilityButton(
            speed = speed,
            darkOverlay = darkOverlay,
            primaryText = primaryText,
            upFocusRequester = upFocusRequester,
            triggerModifier = speedTriggerModifier,
            onClick = onSpeedClick,
        )
        if (!televisionUi && darkOverlay) {
            Spacer(Modifier.width(AppSpacing.controlGap))
            PlayerLockEntryButton(
                tint = if (darkOverlay) MediaOverlayTokens.overlayText else appColors.textSecondary,
                focusUpRequester = upFocusRequester,
                onClick = onLockClick,
            )
        }
    }
    val fallbackWindowWidthDp = rememberAppWindowSize().widthDp
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val layoutWidthDp = maxWidth.value.takeIf { it.isFinite() }
            ?: fallbackWindowWidthDp
        val usableWidthDp = bottomBarUsableWidthDp(layoutWidthDp, horizontalPadding.value)
        val stackControls = shouldStackBottomControls(
            fontScale = fontScale,
            availableWidthDp = usableWidthDp,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .padding(top = Spacing.s4, bottom = AppSpacing.inlineGap + tvOverscanVertical),
        ) {
            BottomTimerLabelRow(
                timerLabel = timerLabel,
                onTimerClick = onTimerClick,
                overlayAccent = overlayAccent,
                primaryText = primaryText,
                abLoopActive = abLoopActive,
                onAbClick = onAbClick,
                timerTriggerModifier = timerTriggerModifier,
                abTriggerModifier = abTriggerModifier,
                stackControls = stackControls,
            )
            CompositionLocalProvider(
                LocalHapticFeedback provides seekBarHaptic,
                LocalAppColors provides seekBarColors,
            ) {
                LivePlayerSeekBar(
                    positionMs = positionMs,
                    bufferedPositionMs = bufferedPositionMs,
                    durationMs = durationMs,
                    isScrubbing = isScrubbing,
                    onScrubStart = onScrubStart,
                    onScrub = onScrub,
                    onScrubEnd = onScrubEnd,
                    darkOverlay = darkOverlay,
                    onScrubCancel = onScrubCancel,
                    onAccessibilitySeek = onAccessibilitySeek,
                    scrubPreview = scrubPreview,
                    keyboardSeekStepMs = keyboardSeekStepMs,
                    abRepeatState = abRepeatState,
                    abRepeatEnabled = abRepeatEnabled,
                    markerColor = overlayAccent,
                )
            }
            if (stackControls) {
                LivePlaybackTimeTexts(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(Spacing.s4))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    content = utilityButtons,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LivePlaybackTimeTexts(
                        positionMs = positionMs,
                        durationMs = durationMs,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        modifier = Modifier.weight(1f),
                    )
                    utilityButtons()
                }
            }
        }
    }
}

/** 底栏纯图标工具按钮：音轨与字幕、播放队列、定时。 */
@Composable
private fun PlayerIconUtilityButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    upFocusRequester: FocusRequester?,
    onClick: () -> Unit,
) {
    val upRequester = upFocusRequester
    AppFocusIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(AppComponentTokens.IconButtonSize)
            .then(
                if (upRequester != null) {
                    Modifier.focusProperties { up = upRequester }
                } else {
                    Modifier
                },
            ),
        focusCornerRadius = AppComponentTokens.IconButtonCornerRadius,
        tooltip = contentDescription,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(AppIconSize.s18),
        )
    }
}

@Composable
private fun PlayerVolumeUtilityButton(
    volumeLevel: () -> Float,
    darkOverlay: Boolean,
    primaryText: Color,
    upFocusRequester: FocusRequester?,
    triggerModifier: Modifier,
    onClick: () -> Unit,
) {
    val level = volumeLevel()
    PlayerUtilityButton(
        icon = if (level <= 0f) AppIcons.VolumeX else AppIcons.VolumeUp,
        label = VolumeGainPolicy.percentLabel(level),
        contentDescription = stringResource(R.string.player_playback_volume),
        active = level > 1f,
        activeTint = primaryText,
        normalTint = if (darkOverlay) MediaOverlayTokens.overlayText else appColors.textSecondary,
        normalText = primaryText,
        tooltipDescription = stringResource(R.string.player_volume_hint),
        upFocusRequester = upFocusRequester,
        triggerModifier = triggerModifier,
        onClick = onClick,
    )
}

@Composable
private fun PlayerSpeedUtilityButton(
    speed: () -> Float,
    darkOverlay: Boolean,
    primaryText: Color,
    upFocusRequester: FocusRequester?,
    triggerModifier: Modifier,
    onClick: () -> Unit,
) {
    val currentSpeed = speed()
    PlayerUtilityButton(
        icon = AppIcons.Speed,
        label = formatPlaybackSpeed(currentSpeed),
        contentDescription = stringResource(R.string.player_playback_speed),
        active = abs(currentSpeed - 1f) > 0.005f,
        activeTint = appColors.overlayAccent(darkOverlay),
        normalTint = if (darkOverlay) MediaOverlayTokens.overlayText else appColors.textSecondary,
        normalText = primaryText,
        tooltipDescription = stringResource(R.string.player_speed_hint),
        upFocusRequester = upFocusRequester,
        triggerModifier = triggerModifier,
        onClick = onClick,
    )
}

@Composable
private fun BottomTimerLabelRow(
    timerLabel: () -> String?,
    onTimerClick: () -> Unit,
    overlayAccent: Color,
    primaryText: Color,
    abLoopActive: Boolean,
    onAbClick: (() -> Unit)?,
    timerTriggerModifier: Modifier = Modifier,
    abTriggerModifier: Modifier = Modifier,
    stackControls: Boolean = false,
) {
    val label = timerLabel()
    if (label == null && !abLoopActive) return
    val shape = MaterialTheme.shapes.extraSmall
    val timerInteractionSource = remember { MutableInteractionSource() }
    val timerFocusIndication = rememberAppFocusIndicationForShape(shape)
    val abInteractionSource = remember { MutableInteractionSource() }
    val abFocusIndication = rememberAppFocusIndicationForShape(shape)
    val timerLabelText = stringResource(R.string.player_timer_label_format, label.orEmpty())
    val timerBadge: @Composable (Modifier) -> Unit = { modifier ->
        if (label != null) {
            Row(
                modifier = modifier
                    .then(timerTriggerModifier)
                    .clip(shape)
                    .clickable(
                        interactionSource = timerInteractionSource,
                        indication = timerFocusIndication,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.player_adjust_timer),
                        onClick = onTimerClick,
                    )
                    .heightIn(min = AppComponentTokens.TouchTarget),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.Timer,
                    contentDescription = null,
                    tint = overlayAccent,
                    modifier = Modifier.size(AppIconSize.s16),
                )
                Spacer(Modifier.width(Spacing.s8))
                Text(
                    text = timerLabelText,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    val abBadge: @Composable (Modifier) -> Unit = { modifier ->
        if (abLoopActive && onAbClick != null) {
            Row(
                modifier = modifier
                    .then(abTriggerModifier)
                    .clip(shape)
                    .clickable(
                        interactionSource = abInteractionSource,
                        indication = abFocusIndication,
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.player_ab_repeat_title),
                        onClick = onAbClick,
                    )
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .padding(horizontal = Spacing.s4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.Repeat,
                    contentDescription = null,
                    tint = overlayAccent,
                    modifier = Modifier.size(AppIconSize.s16),
                )
                Spacer(Modifier.width(Spacing.s4))
                Text(
                    text = stringResource(R.string.player_ab_badge),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = primaryText,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
    if (stackControls) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppComponentTokens.TouchTarget),
            verticalArrangement = Arrangement.Center,
        ) {
            timerBadge(Modifier.fillMaxWidth())
            if (label != null && abLoopActive && onAbClick != null) {
                Spacer(Modifier.height(Spacing.s4))
            }
            abBadge(Modifier)
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppComponentTokens.TouchTarget),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            timerBadge(Modifier.weight(1f, fill = false))
            if (label != null && abLoopActive && onAbClick != null) {
                Spacer(Modifier.width(Spacing.s8))
            }
            abBadge(Modifier)
        }
    }
}

@Composable
private fun LivePlayerSeekBar(
    positionMs: () -> Long,
    bufferedPositionMs: () -> Long,
    durationMs: () -> Long,
    isScrubbing: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onScrubCancel: () -> Unit,
    darkOverlay: Boolean,
    onAccessibilitySeek: ((fraction: Float) -> Unit)?,
    scrubPreview: ImageBitmap?,
    keyboardSeekStepMs: Long,
    abRepeatState: AbRepeatState,
    abRepeatEnabled: Boolean,
    markerColor: Color,
) {
    val totalDurationMs = durationMs()
    Box(modifier = Modifier.fillMaxWidth()) {
        PlayerSeekBar(
            positionMs = positionMs(),
            bufferedPositionMs = bufferedPositionMs(),
            durationMs = totalDurationMs,
            isScrubbing = isScrubbing,
            onScrubStart = onScrubStart,
            onScrub = onScrub,
            onScrubEnd = onScrubEnd,
            darkBackground = darkOverlay,
            onScrubCancel = onScrubCancel,
            onAccessibilitySeek = onAccessibilitySeek,
            scrubPreview = scrubPreview,
            keyboardSeekStepMs = keyboardSeekStepMs,
        )
        if (abRepeatEnabled && totalDurationMs > 0L && AbRepeatPolicy.isActive(abRepeatState)) {
            AbRepeatMarkerOverlay(
                state = abRepeatState,
                durationMs = totalDurationMs,
                markerColor = markerColor,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun AbRepeatMarkerOverlay(
    state: AbRepeatState,
    durationMs: Long,
    markerColor: Color,
    modifier: Modifier = Modifier,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    Canvas(modifier = modifier) {
        val width = size.width
        if (width <= 0f || durationMs <= 0L) return@Canvas
        val aMs = state.aMs ?: return@Canvas
        val bMs = state.bMs ?: return@Canvas
        val aFraction = (aMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        val bFraction = (bMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        fun xFor(fraction: Float): Float = if (isRtl) width * (1f - fraction) else width * fraction
        val xA = xFor(aFraction)
        val xB = xFor(bFraction)
        val left = minOf(xA, xB)
        val right = maxOf(xA, xB)
        val centerY = with(density) { AppPlayerLayout.seekBarCenterY.toPx() }
        val trackHalf = with(density) { AppPlayerLayout.abTrackHalfHeight.toPx() }
        val markerHalf = with(density) { AppPlayerLayout.abMarkerHalfSize.toPx() }
        val markerHalfWidth = with(density) { AppPlayerLayout.abMarkerHalfWidth.toPx() }
        drawRect(
            color = MediaOverlayTokens.abLoopHighlight(markerColor),
            topLeft = Offset(left, centerY - trackHalf),
            size = Size((right - left).coerceAtLeast(0f), trackHalf * 2f),
        )
        drawRect(
            color = markerColor,
            topLeft = Offset(xA - markerHalfWidth, centerY - markerHalf),
            size = Size(markerHalfWidth * 2f, markerHalf * 2f),
        )
        drawRect(
            color = markerColor,
            topLeft = Offset(xB - markerHalfWidth, centerY - markerHalf),
            size = Size(markerHalfWidth * 2f, markerHalf * 2f),
        )
    }
}

@Composable
private fun LivePlaybackTimeTexts(
    positionMs: () -> Long,
    durationMs: () -> Long,
    primaryText: Color,
    secondaryText: Color,
    modifier: Modifier = Modifier,
) {
    val currentPositionMs = positionMs()
    val totalDurationMs = durationMs()
    val unknownDurationLabel = stringResource(R.string.player_time_unknown)
    val unknownDurationSeparator = stringResource(R.string.player_time_unknown_separator)
    val durationLabel = formatPlaybackDurationLabel(
        durationMs = totalDurationMs,
        unknownDurationLabel = unknownDurationLabel,
        unknownSeparator = unknownDurationSeparator,
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatPlaybackTime(currentPositionMs),
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = primaryText,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.width(Spacing.s4))
        Text(
            text = durationLabel,
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = secondaryText,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun PlayerUtilityButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    active: Boolean,
    activeTint: Color,
    normalTint: Color,
    normalText: Color,
    tooltipDescription: String? = null,
    upFocusRequester: FocusRequester? = null,
    triggerModifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint = if (active) activeTint else normalTint
    val upRequester = upFocusRequester
    val upFocusModifier = if (upRequester != null) {
        Modifier.focusProperties { up = upRequester }
    } else {
        Modifier
    }
    val shape = MaterialTheme.shapes.extraSmall
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(shape)
    val accessibleName = playerUtilityButtonDescription(contentDescription, label)
    AppTooltip(label = contentDescription, description = tooltipDescription) {
        Row(
            modifier = Modifier
                .then(triggerModifier)
                .clip(shape)
                .then(upFocusModifier)
                .semantics { this.contentDescription = accessibleName }
                .clickable(
                    interactionSource = interactionSource,
                    indication = focusIndication,
                    role = Role.Button,
                    onClickLabel = contentDescription,
                    onClick = onClick,
                )
                .defaultMinSize(minWidth = AppComponentTokens.TouchTarget, minHeight = AppComponentTokens.TouchTarget)
                .heightIn(min = AppComponentTokens.TouchTarget)
                .padding(horizontal = Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(AppIconSize.s18),
            )
            Spacer(Modifier.width(Spacing.s4))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = if (active) activeTint else normalText,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
