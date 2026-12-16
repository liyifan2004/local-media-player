/*
[INPUT]: 依赖 Compose foundation 手势/布局/背景、Material3 图标与文本、androidx.compose.ui.graphics.Brush/Color；依赖 ui.components.PlayerSeekBar、ui.components.DurationBadge、ui.formatPlaybackTime/formatPlaybackSpeed、domain（VolumeGainPolicy、PlaybackSpeedPolicy、MediaType）、data.MediaItemEntity 与 ui.theme
[OUTPUT]: 导出 TopBarOverlay、PlayerCenterControls、PlayerBottomControls、PlayerHudPill、LongPressSpeedBanner 可组合函数
[POS]: ui/player 的播放控制层组件集合。PlayerScreen 在视频控制层与音频页中装配它们；顶栏/中心/底部控件统一无描边深色半透明底，主播放按钮保持唯一实色白圆，进度条使用 PlayerSeekBar。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liyifan.localmediaplayer.data.MediaItemEntity
import com.liyifan.localmediaplayer.domain.MediaType
import com.liyifan.localmediaplayer.domain.PlaybackSpeedPolicy
import com.liyifan.localmediaplayer.domain.VolumeGainPolicy
import com.liyifan.localmediaplayer.ui.components.PlayerSeekBar
import com.liyifan.localmediaplayer.ui.formatPlaybackSpeed
import com.liyifan.localmediaplayer.ui.formatPlaybackTime
import com.liyifan.localmediaplayer.ui.theme.AppSpacing
import com.liyifan.localmediaplayer.ui.theme.Spacing
import com.liyifan.localmediaplayer.ui.theme.appColors
import com.liyifan.localmediaplayer.ui.theme.tabular
import kotlin.math.abs

private val ControlBackground = Color.Black.copy(alpha = 0.56f)

data class PlayerHud(
    val icon: ImageVector,
    val text: String,
    val levelFraction: Float? = null,
)

/** 媒体相对路径的所在目录部分；根目录文件返回空字符串。 */
fun MediaItemEntity.displayDirectory(): String =
    relativePath.substringBeforeLast('/', missingDelimiterValue = "")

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
) {
    val directory = item.displayDirectory()
    val scrimModifier = if (withScrim) {
        Modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.68f),
                    Color.Black.copy(alpha = 0.28f),
                    Color.Transparent,
                ),
            ),
        )
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(scrimModifier)
            .statusBarsPadding()
            .padding(horizontal = Spacing.s4, vertical = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "返回",
                tint = Color.White,
            )
        }
        if (showTitle) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Spacing.s4),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (directory.isNotEmpty()) {
                    Spacer(Modifier.height(Spacing.s4))
                    Text(
                        text = directory,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
        IconButton(onClick = onTimerClick) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = if (hasActiveTimer) "定时停止（进行中）" else "定时停止",
                tint = if (hasActiveTimer) appColors.accent else Color.White,
            )
        }
        if (item.mediaType == MediaType.VIDEO) {
            IconButton(onClick = onCycleResize) {
                Icon(
                    imageVector = Icons.Rounded.AspectRatio,
                    contentDescription = "切换画面比例",
                    tint = Color.White,
                )
            }
        }
        IconButton(onClick = onOpenDirectory) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = "打开所在目录",
                tint = Color.White,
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
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    tint: Color = Color.White,
    background: Color = ControlBackground,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (enabled) background else background.copy(alpha = background.alpha * 0.45f),
            )
            .clickable(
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
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "${seconds}秒",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = Color.White.copy(alpha = 0.86f),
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
    controlBackground: Color = ControlBackground,
) {
    val stepSeconds = stepMs / 1000L
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        PlayerIconButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = "上一个",
            onClick = onPrevious,
            enabled = hasPrevious,
            background = controlBackground,
        )
        SeekStepButton(
            icon = Icons.Rounded.FastRewind,
            seconds = stepSeconds,
            contentDescription = "快退 $stepSeconds 秒",
            background = controlBackground,
            onClick = onRewind,
        )
        IconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color.White),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "暂停" else "播放",
                tint = appColors.background,
                modifier = Modifier.size(36.dp),
            )
        }
        SeekStepButton(
            icon = Icons.Rounded.FastForward,
            seconds = stepSeconds,
            contentDescription = "快进 $stepSeconds 秒",
            background = controlBackground,
            onClick = onForward,
        )
        PlayerIconButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = "下一个",
            onClick = onNext,
            enabled = hasNext,
            background = controlBackground,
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
    onSpeedClick: () -> Unit,
    onVolumeClick: () -> Unit,
    onTimerClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                        onClickLabel = "调整定时停止",
                        onClick = onTimerClick,
                    )
                    .heightIn(min = 48.dp)
                    .padding(horizontal = Spacing.s4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = appColors.accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(Spacing.s8))
                Text(
                    text = "定时停止 · $timerLabel",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = Color.White,
                )
            }
        }
        PlayerSeekBar(
            positionMs = displayedPositionMs,
            bufferedPositionMs = bufferedPositionMs,
            durationMs = durationMs,
            isScrubbing = isScrubbing,
            onScrubStart = onScrubStart,
            onScrub = onScrub,
            onScrubEnd = onScrubEnd,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatPlaybackTime(displayedPositionMs),
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = Color.White,
            )
            Text(
                text = " / ${formatPlaybackTime(durationMs)}",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = Color.White.copy(alpha = 0.64f),
            )
            Spacer(Modifier.weight(1f))
            PlayerUtilityButton(
                icon = Icons.Rounded.VolumeUp,
                label = VolumeGainPolicy.percentLabel(volumeLevel),
                contentDescription = "播放音量",
                active = volumeLevel > 1f,
                activeTint = appColors.warning,
                onClick = onVolumeClick,
            )
            Spacer(Modifier.width(Spacing.s4))
            PlayerUtilityButton(
                icon = Icons.Rounded.Speed,
                label = formatPlaybackSpeed(speed),
                contentDescription = "播放速度",
                active = abs(speed - 1f) > 0.005f,
                activeTint = appColors.accent,
                onClick = onSpeedClick,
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
    onClick: () -> Unit,
) {
    val tint = if (active) activeTint else Color.White.copy(alpha = 0.88f)
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(Spacing.s4))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = if (active) activeTint else Color.White,
        )
    }
}

@Composable
fun PlayerHudPill(hud: PlayerHud) {
    Surface(
        color = Color.Black.copy(alpha = 0.78f),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = hud.icon,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier.size(20.dp),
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
                            .background(appColors.accent),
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
        modifier = modifier,
        color = Color.Black.copy(alpha = 0.76f),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.FastForward,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(Spacing.s8))
            Text(
                text = "${PlaybackSpeedPolicy.format(PlaybackSpeedPolicy.LONG_PRESS_SPEED)} 倍速播放中 · 松手恢复",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = Color.White,
            )
        }
    }
}
