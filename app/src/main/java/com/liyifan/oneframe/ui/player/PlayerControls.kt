/*
[INPUT]: 依赖 Compose foundation 手势/布局/背景/interaction.MutableInteractionSource、Material3 图标与文本、runtime（CompositionLocalProvider、remember、rememberUpdatedState）、androidx.compose.ui.res.stringResource、androidx.compose.ui.platform.LocalHapticFeedback、androidx.compose.ui.graphics.Brush/Color；依赖同包 PlayerPressRepeat.seekPressRepeat 步长键按下/长按连续跳转交互、PlayerHaptics.gatedPlayerHapticFeedback、ui.components（PlayerSeekBar、DurationBadge、appFocusRing、AppFocusIconButton、rememberTelevisionOverscanHorizontal/Vertical）、ui.formatPlaybackTime/formatPlaybackSpeed、domain（VolumeGainPolicy、PlaybackSpeedPolicy、MediaType）、data.MediaItemEntity、ui.theme 与 R.string.player_* 资源文案
[OUTPUT]: 导出 TopBarOverlay、PlayerCenterControls（新增可选 modifier 作用于整行、primaryButtonModifier 作用于主播放/暂停键，用于焦点观察与 FocusRequester）、PlayerBottomControls（兼容值参数）与 internal PlayerBottomControlsLive（位置/缓冲/时长/定时文案经 lambda 在叶子组件读取）、overlayScrimBrush、PlayerHudPill、LongPressSpeedBanner 可组合函数与 formatBrightnessPercent
[POS]: ui/player 的播放控制层组件集合。顶栏遮罩引用 MediaOverlayTokens.TopBarScrimStops，标题优先显示编辑后的 item.title 并在文件名不同时显示文件名副行，下接完整相对路径（纯白）并可点击打开所在目录；只保留返回（TV 隐藏，遥控器与系统返回键承担）、视频横竖屏切换（Fullscreen/ExitFullscreen，仅非 TV）、画中画（仅非 TV 且设备声明 FEATURE_PICTURE_IN_PICTURE）与设置图标，TV 下顶栏与底部控制栏额外叠加 32dp 横向 / 24dp 纵向过扫描安全边距（手机为 0）；中心控制组支持透明背景（视频使用），modifier 挂载焦点观察，primaryButtonModifier 供播放器把 FocusRequester 绑定到主播放/暂停键，所有按钮带长按名称与简要说明；底部工具行只保留音量、倍速、锁定三个核心入口（TV 设备隐藏触屏防误触锁定入口）并收缩时间区避免 320dp 溢出，进度条与时间文本在独立叶子组件内读取位置/缓冲/时长，定时文案在独立叶子内读取 remainingText；进度条使用 PlayerSeekBar 透传缩略图预览，HUD 与长按倍速条启用 polite liveRegion。顶栏与主播放按钮的 Material3 IconButton 经 AppFocusIconButton 共享 InteractionSource 叠加 AppFocusIndication 焦点环并保留 M3 ripple，主播放按钮圆角 36dp、其余图标 24dp；PlayerIconButton 圆形热区与 seekPressRepeat 步长键共享 InteractionSource 绘制圆形焦点环与按压覆盖层。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.pm.PackageManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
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
import com.liyifan.oneframe.ui.components.appFocusRing
import com.liyifan.oneframe.ui.formatPlaybackSpeed
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.mediaPrimaryButtonColors
import com.liyifan.oneframe.ui.theme.overlayAccent
import com.liyifan.oneframe.ui.theme.overlayWarning
import com.liyifan.oneframe.ui.theme.tabular
import kotlin.math.abs
import kotlin.math.roundToInt

private val ControlBackground = Color.Black.copy(alpha = 0.56f)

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
    hasActiveTimer: Boolean = false,
    withScrim: Boolean = false,
    showTitle: Boolean = true,
    onBack: () -> Unit,
    onTimerClick: () -> Unit = {},
    onCycleResize: () -> Unit = {},
    onOpenDirectory: () -> Unit = {},
    onTracksClick: () -> Unit = {},
    showPipButton: Boolean = false,
    onPipClick: () -> Unit = {},
    showQueue: Boolean = true,
    onQueueClick: () -> Unit = {},
    showDirectory: Boolean = true,
    showFullscreenButton: Boolean = false,
    onFullscreenClick: () -> Unit = {},
    isLandscape: Boolean = false,
    showSettingsButton: Boolean = false,
    onSettingsClick: () -> Unit = {},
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
    val fullscreenRotation by animateFloatAsState(
        targetValue = if (isLandscape) 90f else 0f,
        animationSpec = tween(MotionDuration.Comfortable, easing = MotionEasing.Emphasized),
        label = "fullscreen-icon-rotation",
    )

    fun actionButtons(): @Composable () -> Unit = {
        if (item.mediaType == MediaType.VIDEO) {
            if (showFullscreenButton && !televisionUi) {
                val fullscreenLabel = stringResource(
                    if (isLandscape) R.string.player_exit_fullscreen else R.string.player_force_landscape,
                )
                val fullscreenHint = stringResource(R.string.player_force_landscape_hint)
                AppFocusIconButton(
                    onClick = onFullscreenClick,
                    modifier = Modifier.size(48.dp),
                    tooltip = fullscreenLabel,
                    tooltipDescription = fullscreenHint,
                ) {
                    Icon(
                        imageVector = if (isLandscape) AppIcons.ExitFullscreen else AppIcons.Fullscreen,
                        contentDescription = fullscreenLabel,
                        tint = actionTint,
                        modifier = Modifier.graphicsLayer { rotationZ = fullscreenRotation },
                    )
                }
            }
            if (showPipButton && !televisionUi && supportsPictureInPicture) {
                val pipLabel = stringResource(R.string.player_picture_in_picture)
                val pipHint = stringResource(R.string.player_pip_hint)
                AppFocusIconButton(
                    onClick = onPipClick,
                    modifier = Modifier.size(48.dp),
                    tooltip = pipLabel,
                    tooltipDescription = pipHint,
                ) {
                    Icon(
                        imageVector = AppIcons.PictureInPictureAlt,
                        contentDescription = pipLabel,
                        tint = actionTint,
                    )
                }
            }
        }
        if (showSettingsButton) {
            val settingsLabel = stringResource(R.string.player_player_settings)
            AppFocusIconButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(48.dp),
                tooltip = settingsLabel,
            ) {
                Icon(
                    imageVector = AppIcons.Settings,
                    contentDescription = settingsLabel,
                    tint = actionTint,
                )
            }
        }
    }

    @Composable
    fun titleBlock(modifier: Modifier) {
        val titleModifier = if (showDirectory) {
            modifier
                .clip(MaterialTheme.shapes.extraSmall)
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
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (relativePath.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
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

    if (stackTitleBelow) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(scrimModifier)
                .windowInsetsPadding(appTopSafeInsets())
                .padding(
                    horizontal = Spacing.s4 + tvOverscanHorizontal,
                    vertical = Spacing.s4 + tvOverscanVertical,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!televisionUi) {
                    val backLabel = stringResource(R.string.player_back)
                    AppFocusIconButton(
                        onClick = onBack,
                        tooltip = backLabel,
                    ) {
                        Icon(
                            imageVector = AppIcons.ArrowBack,
                            contentDescription = backLabel,
                            tint = foreground,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                actionButtons()()
            }
            titleBlock(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(scrimModifier)
                .windowInsetsPadding(appTopSafeInsets())
                .padding(
                    horizontal = Spacing.s4 + tvOverscanHorizontal,
                    vertical = Spacing.s4 + tvOverscanVertical,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!televisionUi) {
                val backLabel = stringResource(R.string.player_back)
                AppFocusIconButton(
                    onClick = onBack,
                    tooltip = backLabel,
                ) {
                    Icon(
                        imageVector = AppIcons.ArrowBack,
                        contentDescription = backLabel,
                        tint = foreground,
                    )
                }
            }
            if (showTitle) {
                titleBlock(Modifier.weight(1f))
            } else {
                Spacer(Modifier.weight(1f))
            }
            actionButtons()()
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
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    tint: Color = Color.White,
    background: Color = ControlBackground,
    tooltipDescription: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    AppTooltip(label = contentDescription, description = tooltipDescription) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(background)
                .appFocusRing(
                    interactionSource = interactionSource,
                    cornerRadius = size / 2,
                    drawPressOverlay = true,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint.copy(alpha = if (enabled) 1f else 0.36f),
                modifier = Modifier.size(iconSize),
            )
        }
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
                .size(52.dp)
                .clip(CircleShape)
                .background(background)
                .seekPressRepeat(enabled = true, focusCornerRadius = 26.dp, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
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
    val buttonBackground = if (transparentBackground) Color.Transparent else controlBackground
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
                .size(72.dp)
                .clip(CircleShape)
                .background(primaryBackground)
                .border(1.dp, primaryColors.border, CircleShape)
                .then(primaryButtonModifier),
            focusCornerRadius = 36.dp,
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
    brightnessValue: Float = 0.5f,
    onBrightnessClick: () -> Unit = {},
    onLockClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    darkOverlay: Boolean = true,
    onAccessibilitySeek: ((fraction: Float) -> Unit)? = null,
    hapticsEnabled: Boolean = true,
    scrubPreview: ImageBitmap? = null,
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
) {
    val primaryText = if (darkOverlay) Color.White else appColors.textPrimary
    val secondaryText = if (darkOverlay) Color.White.copy(alpha = 0.64f) else appColors.textTertiary
    val overlayAccent = appColors.overlayAccent(darkOverlay)
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    val televisionUi = rememberTelevisionDevice()
    val platformHaptic = LocalHapticFeedback.current
    val currentHapticsEnabled = rememberUpdatedState(hapticsEnabled)
    val seekBarHaptic = remember(platformHaptic) {
        gatedPlayerHapticFeedback(platformHaptic) { currentHapticsEnabled.value }
    }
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
        )
        CompositionLocalProvider(LocalHapticFeedback provides seekBarHaptic) {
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
                onClick = onSpeedClick,
            )
            if (!televisionUi) {
                Spacer(Modifier.width(Spacing.s4))
                PlayerLockEntryButton(
                    tint = if (darkOverlay) Color.White.copy(alpha = 0.88f) else appColors.textSecondary,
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
) {
    val label = timerLabel() ?: return
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.player_adjust_timer),
                onClick = onTimerClick,
            )
            .heightIn(min = 48.dp),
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
) {
    PlayerSeekBar(
        positionMs = positionMs(),
        bufferedPositionMs = bufferedPositionMs(),
        durationMs = durationMs(),
        isScrubbing = isScrubbing,
        onScrubStart = onScrubStart,
        onScrub = onScrub,
        onScrubEnd = onScrubEnd,
        darkBackground = darkOverlay,
        onScrubCancel = onScrubCancel,
        onAccessibilitySeek = onAccessibilitySeek,
        scrubPreview = scrubPreview,
    )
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = " / ${formatPlaybackTime(totalDurationMs)}",
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
    onClick: () -> Unit,
) {
    val tint = if (active) activeTint else normalTint
    AppTooltip(label = contentDescription, description = tooltipDescription) {
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            )
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .heightIn(min = 48.dp)
            .padding(horizontal = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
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
                        .width(96.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.24f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .height(4.dp)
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
