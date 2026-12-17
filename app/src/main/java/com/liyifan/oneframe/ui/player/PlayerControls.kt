/*
[INPUT]: 依赖 Compose foundation 手势/布局/背景/interaction.MutableInteractionSource、Material3 图标与文本、runtime（CompositionLocalProvider、remember、rememberUpdatedState）、androidx.compose.ui.res.stringResource、androidx.compose.ui.platform.LocalHapticFeedback、androidx.compose.ui.graphics.Brush/Color；依赖同包 PlayerPressRepeat.seekPressRepeat 步长键按下/长按连续跳转交互、PlayerHaptics.gatedPlayerHapticFeedback、ui.components.PlayerSeekBar、ui.components.DurationBadge、ui.components.appFocusRing、ui.components.AppFocusIconButton、ui.formatPlaybackTime/formatPlaybackSpeed、domain（VolumeGainPolicy、PlaybackSpeedPolicy、MediaType）、data.MediaItemEntity、ui.theme 与 R.string.player_* 资源文案
[OUTPUT]: 导出 TopBarOverlay、PlayerCenterControls、PlayerBottomControls（接受 hapticsEnabled 默认 true）、PlayerHudPill、LongPressSpeedBanner 可组合函数与 formatBrightnessPercent
[POS]: ui/player 的播放控制层组件集合。PlayerScreen 在视频控制层与音频页中装配它们；顶栏/中心/底部控件统一无描边样式，主播放按钮保持唯一实色白圆，中心 52dp 步长键按下立即跳转并支持长按按步长连续跳转（松手停止，TalkBack 双击单次跳转），进度条使用 PlayerSeekBar 并透传 TalkBack 直接 seek 回调，同时用稳定包装的 gatedPlayerHapticFeedback 经 LocalHapticFeedback 包裹 PlayerSeekBar，使拖动起步与端点磁吸触觉按 hapticsEnabled 实时生效；顶栏始终提供「音轨与字幕」48dp 入口（用于选择内嵌轨道与附加外挂字幕）、「播放队列」48dp 入口（始终显示，默认开启并承载队列与 A-B 循环片段入口）与视频时「画中画」按钮，showDirectory 为 true 时视频标题区整块可点击打开所在目录以把顶栏控制在最多 6 个图标、无标题时保留「打开所在目录」按钮；底部工具行提供亮度/音量/倍速/锁定触控四个 48dp 热区入口并收缩时间区避免 320dp 溢出；HUD 与长按倍速条启用 polite liveRegion。顶栏与主播放按钮的 Material3 IconButton 经 AppFocusIconButton 共享 InteractionSource 叠加 AppFocusIndication 焦点环并保留 M3 ripple，主播放按钮圆角 36dp、其余图标 24dp；PlayerIconButton 圆形热区与 seekPressRepeat 步长键共享 InteractionSource 绘制圆形焦点环与按压覆盖层。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.liyifan.oneframe.ui.components.PlayerSeekBar
import com.liyifan.oneframe.ui.components.appFocusRing
import com.liyifan.oneframe.ui.formatPlaybackSpeed
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopBarOverlay(
    item: MediaItemEntity,
    hasActiveTimer: Boolean,
    withScrim: Boolean,
    showTitle: Boolean,
    onBack: () -> Unit,
    onTimerClick: () -> Unit,
    onCycleResize: () -> Unit,
    onOpenDirectory: () -> Unit,
    onTracksClick: () -> Unit = {},
    showPipButton: Boolean = false,
    onPipClick: () -> Unit = {},
    showQueue: Boolean = true,
    onQueueClick: () -> Unit = {},
    showDirectory: Boolean = true,
    showFullscreenButton: Boolean = false,
    onFullscreenClick: () -> Unit = {},
) {
    val directory = item.displayDirectory()
    val foreground = if (withScrim) Color.White else appColors.textPrimary
    val secondaryForeground = if (withScrim) Color.White.copy(alpha = 0.78f) else appColors.textTertiary
    val actionTint = if (withScrim) Color.White else appColors.textSecondary
    val overlayAccent = appColors.overlayAccent(withScrim)
    val scrimModifier = if (withScrim) {
        Modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.46f),
                    Color.Black.copy(alpha = 0.14f),
                    Color.Transparent,
                ),
            ),
        )
    } else {
        Modifier
    }
    val configuration = LocalConfiguration.current
    val isPortrait = configuration.screenHeightDp >= configuration.screenWidthDp
    val stackTitleBelow = showTitle && isPortrait

    fun actionButtons(): @Composable () -> Unit = {
        AppFocusIconButton(onClick = onTimerClick) {
            Icon(
                imageVector = AppIcons.Timer,
                contentDescription = if (hasActiveTimer) {
                    stringResource(R.string.player_timer_active)
                } else {
                    stringResource(R.string.player_timer)
                },
                tint = if (hasActiveTimer) overlayAccent else actionTint,
            )
        }
        AppFocusIconButton(
            onClick = onTracksClick,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = AppIcons.Subtitles,
                contentDescription = stringResource(R.string.player_tracks_and_subtitles),
                tint = actionTint,
            )
        }
        if (showQueue) {
            AppFocusIconButton(
                onClick = onQueueClick,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = AppIcons.QueueMusic,
                    contentDescription = stringResource(R.string.player_playback_queue),
                    tint = actionTint,
                )
            }
        }
        if (item.mediaType == MediaType.VIDEO) {
            if (showFullscreenButton) {
                AppFocusIconButton(
                    onClick = onFullscreenClick,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = AppIcons.Fullscreen,
                        contentDescription = stringResource(R.string.player_force_landscape),
                        tint = actionTint,
                    )
                }
            }
            AppFocusIconButton(onClick = onCycleResize) {
                Icon(
                    imageVector = AppIcons.AspectRatio,
                    contentDescription = stringResource(R.string.player_cycle_aspect_ratio),
                    tint = actionTint,
                )
            }
            if (showPipButton) {
                AppFocusIconButton(
                    onClick = onPipClick,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = AppIcons.PictureInPictureAlt,
                        contentDescription = stringResource(R.string.player_picture_in_picture),
                        tint = actionTint,
                    )
                }
            }
        }
        if (!showTitle && showDirectory) {
            AppFocusIconButton(onClick = onOpenDirectory) {
                Icon(
                    imageVector = AppIcons.FolderOpen,
                    contentDescription = stringResource(R.string.player_open_directory),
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
                .heightIn(min = 40.dp)
                .padding(horizontal = Spacing.s8, vertical = Spacing.s4),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = foreground,
                maxLines = if (stackTitleBelow) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (directory.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = directory,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryForeground,
                    maxLines = 1,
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
                .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                .padding(horizontal = Spacing.s4, vertical = Spacing.s4),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppFocusIconButton(onClick = onBack) {
                    Icon(
                        imageVector = AppIcons.ArrowBack,
                        contentDescription = stringResource(R.string.player_back),
                        tint = foreground,
                    )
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
                .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                .padding(horizontal = Spacing.s4, vertical = Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppFocusIconButton(onClick = onBack) {
                Icon(
                    imageVector = AppIcons.ArrowBack,
                    contentDescription = stringResource(R.string.player_back),
                    tint = foreground,
                )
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
) {
    val interactionSource = remember { MutableInteractionSource() }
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

@Composable
private fun SeekStepButton(
    icon: ImageVector,
    seconds: Long,
    contentDescription: String,
    background: Color,
    foreground: Color,
    onClick: () -> Unit,
) {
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
) {
    val stepSeconds = stepMs / 1000L
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        PlayerIconButton(
            icon = AppIcons.SkipPrevious,
            contentDescription = stringResource(R.string.player_previous),
            onClick = onPrevious,
            enabled = hasPrevious,
            background = controlBackground,
            tint = foreground,
        )
        SeekStepButton(
            icon = AppIcons.FastRewind,
            seconds = stepSeconds,
            contentDescription = stringResource(R.string.player_rewind_seconds, stepSeconds.toInt()),
            background = controlBackground,
            foreground = foreground,
            onClick = onRewind,
        )
        AppFocusIconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.dp, if (appColors.isLight) appColors.outline else Color.Transparent, CircleShape),
            focusCornerRadius = 36.dp,
        ) {
            Icon(
                imageVector = if (isPlaying) AppIcons.Pause else AppIcons.PlayArrow,
                contentDescription = if (isPlaying) {
                    stringResource(R.string.player_pause)
                } else {
                    stringResource(R.string.player_play)
                },
                tint = MediaOverlayTokens.PlayIconInk,
                modifier = Modifier.size(AppIconSize.s36),
            )
        }
        SeekStepButton(
            icon = AppIcons.FastForward,
            seconds = stepSeconds,
            contentDescription = stringResource(R.string.player_forward_seconds, stepSeconds.toInt()),
            background = controlBackground,
            foreground = foreground,
            onClick = onForward,
        )
        PlayerIconButton(
            icon = AppIcons.SkipNext,
            contentDescription = stringResource(R.string.player_next),
            onClick = onNext,
            enabled = hasNext,
            background = controlBackground,
            tint = foreground,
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
    val primaryText = if (darkOverlay) Color.White else appColors.textPrimary
    val secondaryText = if (darkOverlay) Color.White.copy(alpha = 0.64f) else appColors.textTertiary
    val overlayAccent = appColors.overlayAccent(darkOverlay)
    val platformHaptic = LocalHapticFeedback.current
    val currentHapticsEnabled = rememberUpdatedState(hapticsEnabled)
    val seekBarHaptic = remember(platformHaptic) {
        gatedPlayerHapticFeedback(platformHaptic) { currentHapticsEnabled.value }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .padding(top = Spacing.s4, bottom = Spacing.s8),
    ) {
        if (timerLabel != null) {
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
                    text = stringResource(R.string.player_timer_label_format, timerLabel),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = primaryText,
                )
            }
        }
        CompositionLocalProvider(LocalHapticFeedback provides seekBarHaptic) {
            PlayerSeekBar(
                positionMs = displayedPositionMs,
                bufferedPositionMs = bufferedPositionMs,
                durationMs = durationMs,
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatPlaybackTime(displayedPositionMs),
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = " / ${formatPlaybackTime(durationMs)}",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            PlayerUtilityButton(
                icon = AppIcons.WbSunny,
                label = formatBrightnessPercent(brightnessValue),
                contentDescription = stringResource(R.string.player_playback_brightness),
                active = false,
                activeTint = overlayAccent,
                normalTint = if (darkOverlay) Color.White.copy(alpha = 0.88f) else appColors.textSecondary,
                normalText = primaryText,
                onClick = onBrightnessClick,
            )
            Spacer(Modifier.width(Spacing.s4))
            PlayerUtilityButton(
                icon = AppIcons.VolumeUp,
                label = VolumeGainPolicy.percentLabel(volumeLevel),
                contentDescription = stringResource(R.string.player_playback_volume),
                active = volumeLevel > 1f,
                activeTint = appColors.overlayWarning(darkOverlay),
                normalTint = if (darkOverlay) Color.White.copy(alpha = 0.88f) else appColors.textSecondary,
                normalText = primaryText,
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
                onClick = onSpeedClick,
            )
            Spacer(Modifier.width(Spacing.s4))
            PlayerLockEntryButton(
                tint = if (darkOverlay) Color.White.copy(alpha = 0.88f) else appColors.textSecondary,
                onClick = onLockClick,
            )
        }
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
    onClick: () -> Unit,
) {
    val tint = if (active) activeTint else normalTint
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

internal fun formatBrightnessPercent(value: Float): String =
    "${(value.coerceIn(0f, 1f) * 100f).roundToInt()}%"

@Composable
fun PlayerHudPill(hud: PlayerHud) {
    Surface(
        color = Color.Black.copy(alpha = 0.78f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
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
fun LongPressSpeedBanner(modifier: Modifier = Modifier) {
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
                    PlaybackSpeedPolicy.format(PlaybackSpeedPolicy.LONG_PRESS_SPEED),
                ),
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = Color.White,
            )
        }
    }
}
