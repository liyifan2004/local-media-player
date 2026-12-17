/*
[INPUT]: 依赖 Compose foundation（手势/布局/背景/可点击/圆角）、Material3 图标与文本、runtime（CompositionLocalProvider、remember、rememberUpdatedState）、ui.focus（FocusRequester、focusProperties）、androidx.compose.ui.res.stringResource、ui.platform.LocalHapticFeedback/LocalDensity、ui.graphics.Brush/Color、ui.geometry（CornerRadius、Offset、Size）；依赖 domain（VolumeGainPolicy、PlaybackSpeedPolicy、MediaType）、同包 isCompactDeviceConfiguration、PlayerPressRepeat.seekPressRepeat、PlayerHaptics、ui.components（PlayerSeekBar、DurationBadge、AppFocusIconButton、AppTooltip、rememberTelevisionOverscanHorizontal/Vertical）、ui.formatPlaybackTime/formatPlaybackSpeed、data.MediaItemEntity、ui.theme（AppComponentTokens、AppIconSize、AppIcons、AppPlayerLayout、AppSpacing、MotionDuration、MotionEasing、MediaOverlayTokens、Spacing、appColors、tabular）与 R.string.player_* 资源文案
[OUTPUT]: 导出 TopBarOverlay、PlayerCenterControls、PlayerBottomControls（保留兼容值参数签名）、internal PlayerBottomControlsLive（支持 upFocusRequester、keyboardSeekStepMs、A-B 状态/徽标与 onAbClick）、overlayScrimBrush、PlayerHudPill、LongPressSpeedBanner 与 formatBrightnessPercent
[POS]: ui/player 的播放控制层组件集合。视频透明中心控制组次级按钮加 MediaOverlayTokens.BadgeScrim 圆形深色底使白图标 ≥3:1、步长文字 ≥4.5:1；音频页非暗遮罩进度条经 LocalAppColors 覆盖 surfaceHigh 为高对比 controlBorder；视频进度条在深色遮罩下于 PlayerSeekBar 下方叠加同几何 MediaOverlayTokens.ScrubTrack 底层轨道（与组件轨道复合后对亮/暗画面均 ≥3:1 可见），不修改 ui/components 与 ui/theme；工具按钮与设置入口支持传入触发焦点 Modifier 供弹层关闭后归还焦点；顶栏返回按钮与操作区抽为共享 TopBarBackButton/TopBarActionButtons，分支只决定标题摆放；主播放/暂停、画中画、设置按钮统一复用 AppFocusIconButton；中心控制组支持透明背景与焦点观察；底部状态行显示定时与可点 A-B 徽标，进度条叠加 A/B 标记与区间高亮并透传键盘步长；时间文本时长未知时显示「时长未知」；PlayerIconButton 委托 AppFocusIconButton；TopBarOverlay 与 PlayerBottomControls 保留少量 @Suppress UNUSED_PARAMETER 兼容参数供外部截图测试使用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.pm.PackageManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppTooltip
import com.liyifan.oneframe.ui.components.appTopSafeInsets
import com.liyifan.oneframe.ui.components.PlayerSeekBar
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanHorizontal
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
import com.liyifan.oneframe.ui.formatPlaybackSpeed
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.LocalAppColors
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.mediaPrimaryButtonColors
import com.liyifan.oneframe.ui.theme.overlayAccent
import com.liyifan.oneframe.ui.theme.overlayWarning
import com.liyifan.oneframe.ui.theme.tabular
import kotlin.math.abs
import kotlin.math.roundToInt
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppPlayerLayout

data class PlayerHud(
    val icon: ImageVector,
    val text: String,
    val levelFraction: Float? = null,
)

/** 媒体相对路径的所在目录部分；根目录文件返回空字符串。 */
fun MediaItemEntity.displayDirectory(): String =
    relativePath.substringBeforeLast('/', missingDelimiterValue = "")

/** 将 MediaOverlayTokens 的 alpha 色标转换为黑色遮罩 Brush。 */
internal fun overlayScrimBrush(stops: List<Pair<Float, Float>>): Brush =
    Brush.verticalGradient(
        *stops.map { (position, alpha) ->
            position to Color.Black.copy(alpha = alpha)
        }.toTypedArray(),
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopBarOverlay(
    item: MediaItemEntity,
    @Suppress("UNUSED_PARAMETER") hasActiveTimer: Boolean = false,
    withScrim: Boolean = false,
    showTitle: Boolean = true,
    onBack: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onTimerClick: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onCycleResize: () -> Unit = {},
    onOpenDirectory: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onTracksClick: () -> Unit = {},
    showPipButton: Boolean = false,
    onPipClick: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") showQueue: Boolean = true,
    @Suppress("UNUSED_PARAMETER") onQueueClick: () -> Unit = {},
    showDirectory: Boolean = true,
    showFullscreenButton: Boolean = false,
    onFullscreenClick: () -> Unit = {},
    isLandscape: Boolean = false,
    showSettingsButton: Boolean = false,
    onSettingsClick: () -> Unit = {},
    settingsTriggerModifier: Modifier = Modifier,
    downFocusRequester: FocusRequester? = null,
) {
    val titleText = item.title.ifBlank { item.fileName }
    val showFileName = item.fileName.isNotBlank() && item.fileName != titleText
    val relativePath = item.relativePath.ifBlank { item.displayDirectory() }
    val foreground = if (withScrim) Color.White else appColors.textPrimary
    val secondaryForeground = if (withScrim) Color.White else appColors.textTertiary
    val actionTint = if (withScrim) Color.White else appColors.textSecondary
    val scrimModifier = if (withScrim) {
        Modifier.background(overlayScrimBrush(MediaOverlayTokens.TopBarScrimStops))
    } else {
        Modifier
    }
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val televisionUi = rememberTelevisionDevice()
    val supportsPictureInPicture = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    val isPortrait = configuration.screenHeightDp >= configuration.screenWidthDp
    val stackTitleBelow = showTitle && isPortrait
    val compactWidth = isCompactDeviceConfiguration(
        widthDp = configuration.screenWidthDp.toFloat(),
        heightDp = configuration.screenHeightDp.toFloat(),
        isTv = televisionUi,
    )
    val downRequester = downFocusRequester
    val downFocusModifier = if (downRequester != null) {
        Modifier.focusProperties { down = downRequester }
    } else {
        Modifier
    }
    val fullscreenRotation by animateFloatAsState(
        targetValue = if (isLandscape) 90f else 0f,
        animationSpec = tween(MotionDuration.Comfortable, easing = MotionEasing.Emphasized),
        label = "fullscreen-icon-rotation",
    )

    val actionParams = TopBarActionParams(
        item = item,
        showFullscreenButton = showFullscreenButton,
        televisionUi = televisionUi,
        compactWidth = compactWidth,
        isLandscape = isLandscape,
        fullscreenRotation = fullscreenRotation,
        actionTint = actionTint,
        onFullscreenClick = onFullscreenClick,
        showPipButton = showPipButton,
        supportsPictureInPicture = supportsPictureInPicture,
        onPipClick = onPipClick,
        showSettingsButton = showSettingsButton,
        onSettingsClick = onSettingsClick,
        settingsTriggerModifier = settingsTriggerModifier,
        downFocusModifier = downFocusModifier,
    )
    val containerModifier = Modifier
        .fillMaxWidth()
        .then(scrimModifier)
        .windowInsetsPadding(appTopSafeInsets())
        .padding(
            horizontal = Spacing.s4 + tvOverscanHorizontal,
            vertical = Spacing.s4 + tvOverscanVertical,
        )

    if (stackTitleBelow) {
        Column(modifier = containerModifier) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopBarBackButton(
                    televisionUi = televisionUi,
                    foreground = foreground,
                    downFocusModifier = downFocusModifier,
                    onBack = onBack,
                )
                Spacer(Modifier.weight(1f))
                TopBarActionButtons(actionParams)
            }
            TopBarTitleBlock(
                item = item,
                titleText = titleText,
                showFileName = showFileName,
                relativePath = relativePath,
                showDirectory = showDirectory,
                stackTitleBelow = true,
                foreground = foreground,
                secondaryForeground = secondaryForeground,
                downFocusModifier = downFocusModifier,
                onOpenDirectory = onOpenDirectory,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Row(
            modifier = containerModifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TopBarBackButton(
                televisionUi = televisionUi,
                foreground = foreground,
                downFocusModifier = downFocusModifier,
                onBack = onBack,
            )
            if (showTitle) {
                TopBarTitleBlock(
                    item = item,
                    titleText = titleText,
                    showFileName = showFileName,
                    relativePath = relativePath,
                    showDirectory = showDirectory,
                    stackTitleBelow = false,
                    foreground = foreground,
                    secondaryForeground = secondaryForeground,
                    downFocusModifier = downFocusModifier,
                    onOpenDirectory = onOpenDirectory,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            TopBarActionButtons(actionParams)
        }
    }
}

private data class TopBarActionParams(
    val item: MediaItemEntity,
    val showFullscreenButton: Boolean,
    val televisionUi: Boolean,
    val compactWidth: Boolean,
    val isLandscape: Boolean,
    val fullscreenRotation: Float,
    val actionTint: Color,
    val onFullscreenClick: () -> Unit,
    val showPipButton: Boolean,
    val supportsPictureInPicture: Boolean,
    val onPipClick: () -> Unit,
    val showSettingsButton: Boolean,
    val onSettingsClick: () -> Unit,
    val settingsTriggerModifier: Modifier,
    val downFocusModifier: Modifier,
)

@Composable
private fun TopBarActionButtons(params: TopBarActionParams) {
    if (params.item.mediaType == MediaType.VIDEO) {
        if (params.showFullscreenButton && !params.televisionUi && params.compactWidth) {
            val fullscreenLabel = stringResource(
                if (params.isLandscape) {
                    R.string.player_exit_fullscreen
                } else {
                    R.string.player_force_landscape
                },
            )
            val fullscreenHint = stringResource(R.string.player_force_landscape_hint)
            AppFocusIconButton(
                onClick = params.onFullscreenClick,
                modifier = Modifier.size(AppComponentTokens.IconButtonSize).then(params.downFocusModifier),
                tooltip = fullscreenLabel,
                tooltipDescription = fullscreenHint,
            ) {
                Icon(
                    imageVector = if (params.isLandscape) {
                        AppIcons.ExitFullscreen
                    } else {
                        AppIcons.Fullscreen
                    },
                    contentDescription = fullscreenLabel,
                    tint = params.actionTint,
                    modifier = Modifier.graphicsLayer { rotationZ = params.fullscreenRotation },
                )
            }
        }
        if (params.showPipButton && !params.televisionUi && params.supportsPictureInPicture) {
            val pipLabel = stringResource(R.string.player_picture_in_picture)
            val pipHint = stringResource(R.string.player_pip_hint)
            AppFocusIconButton(
                onClick = params.onPipClick,
                modifier = Modifier.size(AppComponentTokens.IconButtonSize).then(params.downFocusModifier),
                tooltip = pipLabel,
                tooltipDescription = pipHint,
            ) {
                Icon(
                    imageVector = AppIcons.PictureInPictureAlt,
                    contentDescription = pipLabel,
                    tint = params.actionTint,
                )
            }
        }
    }
    if (params.showSettingsButton) {
        val settingsLabel = stringResource(R.string.player_player_settings)
        AppFocusIconButton(
            onClick = params.onSettingsClick,
            modifier = Modifier
                .size(AppComponentTokens.IconButtonSize)
                .then(params.downFocusModifier)
                .then(params.settingsTriggerModifier),
            tooltip = settingsLabel,
        ) {
            Icon(
                imageVector = AppIcons.Settings,
                contentDescription = settingsLabel,
                tint = params.actionTint,
            )
        }
    }
}

@Composable
private fun TopBarBackButton(
    televisionUi: Boolean,
    foreground: Color,
    downFocusModifier: Modifier,
    onBack: () -> Unit,
) {
    if (televisionUi) return
    val backLabel = stringResource(R.string.player_back)
    AppFocusIconButton(
        onClick = onBack,
        modifier = downFocusModifier,
        tooltip = backLabel,
    ) {
        Icon(
            imageVector = AppIcons.ArrowBack,
            contentDescription = backLabel,
            tint = foreground,
        )
    }
}

@Composable
private fun TopBarTitleBlock(
    item: MediaItemEntity,
    titleText: String,
    showFileName: Boolean,
    relativePath: String,
    showDirectory: Boolean,
    stackTitleBelow: Boolean,
    foreground: Color,
    secondaryForeground: Color,
    downFocusModifier: Modifier,
    onOpenDirectory: () -> Unit,
    modifier: Modifier,
) {
    val titleModifier = if (showDirectory) {
        modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .then(downFocusModifier)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.player_open_directory),
                onClick = onOpenDirectory,
            )
    } else {
        modifier
    }
    Column(
        modifier = titleModifier
            .heightIn(min = Spacing.s48)
            .padding(horizontal = Spacing.s8, vertical = Spacing.s4),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = titleText,
            style = MaterialTheme.typography.titleSmall,
            color = foreground,
            maxLines = if (stackTitleBelow) 2 else 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (showFileName) {
            Spacer(Modifier.height(AppPlayerLayout.titleLineGap))
            Text(
                text = item.fileName,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (relativePath.isNotEmpty()) {
            Spacer(Modifier.height(AppPlayerLayout.titleLineGap))
            Text(
                text = relativePath,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryForeground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlayerIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = AppComponentTokens.IconButtonSize,
    iconSize: Dp = AppIconSize.s24,
    tint: Color = Color.White,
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
            tint = tint.copy(alpha = if (enabled) 1f else 0.36f),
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
) {
    AppTooltip(label = contentDescription, description = tooltipDescription) {
        Box(
            modifier = Modifier
                .size(AppPlayerLayout.stepButtonSize)
                .clip(CircleShape)
                .background(background)
                .seekPressRepeat(
                    enabled = true,
                    onClickLabel = contentDescription,
                    focusCornerRadius = AppPlayerLayout.stepButtonCornerRadius,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(AppIconSize.s20),
                )
                Text(
                    text = stringResource(R.string.player_seek_step_seconds, seconds.toInt()),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = foreground.copy(alpha = 0.86f),
                    maxLines = 1,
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
    foreground: Color = Color.White,
    transparentBackground: Boolean = false,
    modifier: Modifier = Modifier,
    primaryButtonModifier: Modifier = Modifier,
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
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        PlayerIconButton(
            icon = AppIcons.SkipPrevious,
            contentDescription = stringResource(R.string.player_previous),
            onClick = onPrevious,
            enabled = hasPrevious,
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
        )
        AppFocusIconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier
                .size(AppPlayerLayout.primaryButtonSize)
                .clip(CircleShape)
                .background(primaryBackground)
                .border(AppComponentTokens.CardBorderWidth, primaryColors.border, CircleShape)
                .then(primaryButtonModifier),
            focusCornerRadius = AppPlayerLayout.primaryButtonCornerRadius,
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
                modifier = Modifier.size(AppIconSize.s36),
            )
        }
        SeekStepButton(
            icon = AppIcons.FastForward,
            seconds = stepSeconds,
            contentDescription = stringResource(R.string.player_forward_seconds, stepSeconds.toInt()),
            background = buttonBackground,
            foreground = foreground,
            onClick = onForward,
            tooltipDescription = stringResource(R.string.player_forward_hint),
        )
        PlayerIconButton(
            icon = AppIcons.SkipNext,
            contentDescription = stringResource(R.string.player_next),
            onClick = onNext,
            enabled = hasNext,
            background = buttonBackground,
            tint = foreground,
            tooltipDescription = stringResource(R.string.player_next_hint),
        )
    }
}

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
    onScrubCancel: () -> Unit = {},
    onSpeedClick: () -> Unit,
    onVolumeClick: () -> Unit,
    onTimerClick: () -> Unit,
    @Suppress("UNUSED_PARAMETER") brightnessValue: Float = 0.5f,
    @Suppress("UNUSED_PARAMETER") onBrightnessClick: () -> Unit = {},
    onLockClick: () -> Unit = {},
    modifier: Modifier = Modifier,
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
        speed = speed,
        volumeLevel = volumeLevel,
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
    speed: Float,
    volumeLevel: Float,
    isScrubbing: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onScrubCancel: () -> Unit = {},
    onSpeedClick: () -> Unit,
    onVolumeClick: () -> Unit,
    onTimerClick: () -> Unit,
    onLockClick: () -> Unit = {},
    modifier: Modifier = Modifier,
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
    val primaryText = if (darkOverlay) Color.White else appColors.textPrimary
    val secondaryText = if (darkOverlay) Color.White.copy(alpha = 0.64f) else appColors.textTertiary
    val overlayAccent = appColors.overlayAccent(darkOverlay)
    val baseColors = appColors
    val seekBarColors = if (darkOverlay) {
        baseColors
    } else {
        // 音频页非暗遮罩进度条：将底轨 surfaceHigh 提升为高对比 controlBorder，缓冲轨用 textSecondary 保持层级。
        baseColors.copy(
            surfaceHigh = baseColors.controlBorder,
            textTertiary = baseColors.textSecondary,
        )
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal + tvOverscanHorizontal)
            .padding(top = Spacing.s4, bottom = Spacing.s8 + tvOverscanVertical),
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
            PlayerUtilityButton(
                icon = AppIcons.VolumeUp,
                label = VolumeGainPolicy.percentLabel(volumeLevel),
                contentDescription = stringResource(R.string.player_playback_volume),
                active = volumeLevel > 1f,
                activeTint = appColors.overlayWarning(darkOverlay),
                normalTint = if (darkOverlay) Color.White.copy(alpha = 0.88f) else appColors.textSecondary,
                normalText = primaryText,
                tooltipDescription = stringResource(R.string.player_volume_hint),
                upFocusRequester = upFocusRequester,
                triggerModifier = volumeTriggerModifier,
                onClick = onVolumeClick,
            )
            Spacer(Modifier.width(Spacing.s4))
            PlayerUtilityButton(
                icon = AppIcons.Speed,
                label = formatPlaybackSpeed(speed),
                contentDescription = stringResource(R.string.player_playback_speed),
                active = abs(speed - 1f) > 0.005f,
                activeTint = overlayAccent,
                normalTint = if (darkOverlay) Color.White.copy(alpha = 0.88f) else appColors.textSecondary,
                normalText = primaryText,
                tooltipDescription = stringResource(R.string.player_speed_hint),
                upFocusRequester = upFocusRequester,
                triggerModifier = speedTriggerModifier,
                onClick = onSpeedClick,
            )
            if (!televisionUi) {
                Spacer(Modifier.width(Spacing.s4))
                PlayerLockEntryButton(
                    tint = if (darkOverlay) Color.White.copy(alpha = 0.88f) else appColors.textSecondary,
                    focusUpRequester = upFocusRequester,
                    onClick = onLockClick,
                )
            }
        }
    }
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
) {
    val label = timerLabel()
    if (label == null && !abLoopActive) return
    Row(
        modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (label != null) {
            Row(
                modifier = Modifier
                    .then(timerTriggerModifier)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .clickable(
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
                    text = stringResource(R.string.player_timer_label_format, label),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = primaryText,
                )
            }
        }
        if (abLoopActive && onAbClick != null) {
            if (label != null) Spacer(Modifier.width(Spacing.s8))
            Row(
                modifier = Modifier
                    .then(abTriggerModifier)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .clickable(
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
                )
            }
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
    val density = LocalDensity.current
    val totalDurationMs = durationMs()
    Box(modifier = Modifier.fillMaxWidth()) {
        if (darkOverlay) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val width = size.width
                if (width <= 0f) return@Canvas
                val centerY = with(density) { AppPlayerLayout.seekBarCenterY.toPx() }
                val trackHeight = with(density) {
                    (if (isScrubbing) {
                        AppPlayerLayout.seekBarScrubTrackHeight
                    } else {
                        AppComponentTokens.ProgressHeight
                    }).toPx()
                }
                drawRoundRect(
                    color = MediaOverlayTokens.ScrubTrack,
                    topLeft = Offset(0f, centerY - trackHeight / 2f),
                    size = Size(width, trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
                )
            }
        }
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
            color = markerColor.copy(alpha = 0.35f),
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
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatPlaybackTime(currentPositionMs),
            style = MaterialTheme.typography.labelLarge.tabular(),
            color = primaryText,
        )
        Text(
            text = if (totalDurationMs > 0L) {
                " / ${formatPlaybackTime(totalDurationMs)}"
            } else {
                stringResource(R.string.player_time_unknown)
            },
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = secondaryText,
            modifier = Modifier.weight(1f),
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
    AppTooltip(label = contentDescription, description = tooltipDescription) {
    Row(
        modifier = Modifier
            .then(triggerModifier)
            .clip(MaterialTheme.shapes.extraSmall)
            .then(upFocusModifier)
            .clickable(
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
            modifier = Modifier.size(AppIconSize.s16),
        )
        Spacer(Modifier.width(Spacing.s4))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = if (active) activeTint else normalText,
        )
    }
    }
}

internal fun formatBrightnessPercent(value: Float): String =
    "${(value.coerceIn(0f, 1f) * 100f).roundToInt()}%"

@Composable
fun PlayerHudPill(
    hud: PlayerHud,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.Black.copy(alpha = 0.78f),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = hud.icon,
                contentDescription = null,
                tint = if (appColors.isLight) Color.White else appColors.accent,
                modifier = Modifier.size(AppIconSize.s20),
            )
            Spacer(Modifier.width(Spacing.s12))
            hud.levelFraction?.let { fraction ->
                Box(
                    modifier = Modifier
                        .width(AppPlayerLayout.hudProgressWidth)
                        .height(AppComponentTokens.ProgressHeight)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.24f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .height(AppComponentTokens.ProgressHeight)
                            .clip(CircleShape)
                            .background(if (appColors.isLight) Color.White else appColors.accent),
                    )
                }
                Spacer(Modifier.width(Spacing.s12))
            }
            Text(
                text = hud.text,
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = Color.White,
            )
        }
    }
}

@Composable
fun LongPressSpeedBanner(
    modifier: Modifier = Modifier,
    longPressSpeed: Float = PlaybackSpeedPolicy.LONG_PRESS_SPEED,
) {
    Surface(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = Color.Black.copy(alpha = 0.76f),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.FastForward,
                contentDescription = null,
                tint = if (appColors.isLight) Color.White else appColors.accent,
                modifier = Modifier.size(AppIconSize.s18),
            )
            Spacer(Modifier.width(Spacing.s8))
            Text(
                text = stringResource(
                    R.string.player_long_press_speed_banner,
                    PlaybackSpeedPolicy.format(longPressSpeed),
                ),
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = Color.White,
            )
        }
    }
}
