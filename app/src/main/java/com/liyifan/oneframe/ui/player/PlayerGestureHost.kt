/*
[INPUT]: 依赖 Compose runtime.Composable、LaunchedEffect 与 Modifier、ui.hapticfeedback（HapticFeedback、HapticFeedbackType）、ui.platform.LocalContext、ui.res.stringResource、Material3 图标（FastForward、FastRewind、Speed、WbSunny、AutoMirrored VolumeUp）、Media3 Player；依赖 data.AppSettingsRepository、domain（DoubleTapAction、PlaybackSpeedPolicy、PlayerControlMath、PlayerGesturePolicy、PlayerLockPolicy、VolumeGainPolicy）、ui.components（PlayerGestureLayer、PlayerGestureHandlers）、ui.formatPlaybackTime、R.string.player_hud_* 资源；依赖同包 PlayerScreenState（含 VerticalMode）、PlayerItemState、PlayerScreenActions、PlayerHud；依赖 kotlin.math.roundToInt
[OUTPUT]: 导出 PlayerGestureHost 可组合函数（接受 gestureHorizontalSeekEnabled/gestureDoubleTapSeekEnabled/gestureLongPressSpeedEnabled 三个开关与 hapticsEnabled 触觉开关，默认 true）
[POS]: ui/player 的手势层宿主。PlayerScreenLayout 在视频与音频页装配它并传入设置中的三个播放手势开关与触觉开关；把 PlayerGestureLayer 的单击、双击步进/播放暂停、长按倍速、横向拖动进度（取消回滚）、左右半屏纵向亮度/音量与长按取消映射到 PlayerScreenState 与 PlayerScreenActions，并保持 HUD 文案（取自字符串资源）与节流；双击与长按的自定义触觉统一经 performPlayerHaptic 按 hapticsEnabled 过滤；关闭对应开关时经 PlayerGesturePolicy 禁止双击动作、横向 seek 与长按倍速（不触发触觉与 HUD，开关关闭时恢复正在进行的临时倍速）；防误触锁定期间经 PlayerLockPolicy 禁用手势层。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.media3.common.Player
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.domain.DoubleTapAction
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.PlayerControlMath
import com.liyifan.oneframe.domain.PlayerGesturePolicy
import com.liyifan.oneframe.domain.PlayerLockPolicy
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.ui.components.PlayerGestureHandlers
import com.liyifan.oneframe.ui.components.PlayerGestureLayer
import com.liyifan.oneframe.ui.formatPlaybackTime
import kotlin.math.roundToInt

@Composable
internal fun PlayerGestureHost(
    player: Player,
    ui: PlayerScreenState,
    itemUi: PlayerItemState,
    actions: PlayerScreenActions,
    settingsRepository: AppSettingsRepository,
    haptic: HapticFeedback,
    seekStepMs: Long,
    isVideo: Boolean,
    enabled: Boolean,
    gestureHorizontalSeekEnabled: Boolean = true,
    gestureDoubleTapSeekEnabled: Boolean = true,
    gestureLongPressSpeedEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    longPressSpeed: Float = PlaybackSpeedPolicy.LONG_PRESS_SPEED,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val restoreSpeedHudText = stringResource(
        R.string.player_hud_restore_speed,
        PlaybackSpeedPolicy.format(itemUi.speed),
    )
    val volumeHudText = stringResource(
        R.string.player_hud_volume,
        VolumeGainPolicy.percentLabel(ui.volumeLevel),
    )
    LaunchedEffect(gestureLongPressSpeedEnabled) {
        if (!gestureLongPressSpeedEnabled && ui.longPressHolding) {
            ui.longPressHolding = false
            player.setPlaybackSpeed(itemUi.speed)
            actions.touchControls()
        }
    }
    PlayerGestureLayer(
        enabled = enabled && PlayerLockPolicy.canHandleGesture(ui.isControlsLocked),
        horizontalSeekEnabled = gestureHorizontalSeekEnabled,
        doubleTapEnabled = true,
        longPressEnabled = gestureLongPressSpeedEnabled,
        handlers = PlayerGestureHandlers(
            onTap = {
                if (isVideo) {
                    ui.controlsVisible = !ui.controlsVisible
                    actions.touchControls()
                }
            },
            onDoubleTap = { position, width ->
                val action = PlayerGesturePolicy.effectiveDoubleTapAction(
                    enabled = gestureDoubleTapSeekEnabled,
                    action = PlayerControlMath.resolveDoubleTapAction(position.x, width),
                )
                when (action) {
                    DoubleTapAction.REWIND -> {
                        performPlayerHaptic(haptic, hapticsEnabled, HapticFeedbackType.LongPress)
                        actions.seekTo(player.currentPosition - seekStepMs, -seekStepMs)
                    }

                    DoubleTapAction.FORWARD -> {
                        performPlayerHaptic(haptic, hapticsEnabled, HapticFeedbackType.LongPress)
                        actions.seekTo(player.currentPosition + seekStepMs, seekStepMs)
                    }

                    DoubleTapAction.TOGGLE_PLAY -> {
                        actions.togglePlayPause()
                        actions.showHud(
                            PlayerHud(
                                icon = if (ui.playWhenReady) AppIcons.PlayArrow else AppIcons.Pause,
                                text = context.getString(
                                    if (ui.playWhenReady) {
                                        R.string.player_hud_playing
                                    } else {
                                        R.string.player_hud_paused
                                    },
                                ),
                            ),
                        )
                    }

                    null -> Unit
                }
            },
            onLongPressStart = {
                if (PlayerGesturePolicy.shouldEnterLongPressSpeed(gestureLongPressSpeedEnabled)) {
                    performPlayerHaptic(haptic, hapticsEnabled, HapticFeedbackType.LongPress)
                    ui.longPressHolding = true
                    player.setPlaybackSpeed(
                        PlaybackSpeedPolicy.effectiveSpeed(itemUi.speed, true, longPressSpeed),
                    )
                    ui.interactionTick++
                }
            },
            onLongPressEnd = {
                if (ui.longPressHolding) {
                    if (gestureLongPressSpeedEnabled) {
                        performPlayerHaptic(haptic, hapticsEnabled, HapticFeedbackType.LongPress)
                        actions.showHud(
                            PlayerHud(
                                AppIcons.Speed,
                                restoreSpeedHudText,
                            ),
                        )
                    }
                    ui.longPressHolding = false
                    player.setPlaybackSpeed(itemUi.speed)
                    ui.interactionTick++
                }
            },
            onHorizontalDragStart = {
                if (gestureHorizontalSeekEnabled) {
                    ui.horizontalDragStartPositionMs = player.currentPosition.coerceAtLeast(0L)
                    ui.isDraggingSeek = true
                    ui.dragSeekPositionMs = ui.horizontalDragStartPositionMs
                    actions.touchControls()
                }
            },
            onHorizontalDrag = { dxFraction ->
                if (PlayerGesturePolicy.shouldSeekHorizontally(gestureHorizontalSeekEnabled, dxFraction)) {
                    val target = PlayerControlMath.seekTargetMs(
                        startPositionMs = ui.horizontalDragStartPositionMs,
                        durationMs = ui.durationMs,
                        dxFraction = dxFraction,
                    )
                    ui.dragSeekPositionMs = target
                    actions.showHud(
                        PlayerHud(
                            icon = if (target >= ui.horizontalDragStartPositionMs) {
                                AppIcons.FastForward
                            } else {
                                AppIcons.FastRewind
                            },
                            text = "${formatPlaybackTime(target)} / ${formatPlaybackTime(ui.durationMs)}",
                        ),
                    )
                }
            },
            onHorizontalDragEnd = {
                if (gestureHorizontalSeekEnabled) {
                    if (ui.durationMs > 0L) {
                        val target = ui.dragSeekPositionMs.coerceIn(0L, ui.durationMs)
                        player.seekTo(target)
                        ui.currentPositionMs = target
                    }
                    ui.isDraggingSeek = false
                    actions.touchControls()
                } else {
                    ui.isDraggingSeek = false
                    ui.dragSeekPositionMs = ui.currentPositionMs
                }
            },
            onHorizontalDragCancel = {
                ui.isDraggingSeek = false
                ui.dragSeekPositionMs = ui.currentPositionMs
                actions.touchControls()
            },
            onVerticalDragStart = { isLeftHalf ->
                if (isLeftHalf) {
                    ui.verticalMode = VerticalMode.BRIGHTNESS
                    ui.verticalStartBrightness = ui.brightnessValue
                    actions.showHud(
                        PlayerHud(
                            icon = AppIcons.WbSunny,
                            text = "${(ui.brightnessValue * 100f).roundToInt()}%",
                            levelFraction = ui.brightnessValue,
                        ),
                    )
                } else {
                    ui.verticalMode = VerticalMode.VOLUME
                    ui.verticalStartVolumeLevel = ui.volumeLevel
                    actions.showHud(
                        PlayerHud(
                            icon = AppIcons.VolumeUp,
                            text = volumeHudText,
                            levelFraction = ui.volumeLevel / VolumeGainPolicy.MAX_LEVEL,
                        ),
                    )
                }
                actions.touchControls()
            },
            onVerticalDrag = { dyFraction ->
                when (ui.verticalMode) {
                    VerticalMode.BRIGHTNESS -> {
                        val newValue = PlayerControlMath.adjustBrightness(ui.verticalStartBrightness, dyFraction)
                        ui.brightnessValue = newValue
                        actions.applyBrightness(newValue)
                        actions.showHud(
                            PlayerHud(
                                icon = AppIcons.WbSunny,
                                text = "${(newValue * 100f).roundToInt()}%",
                                levelFraction = newValue,
                            ),
                        )
                    }

                    VerticalMode.VOLUME -> {
                        val newLevel = VolumeGainPolicy.adjustByDrag(ui.verticalStartVolumeLevel, dyFraction)
                        actions.applyVolumeLevel(newLevel)
                        actions.showHud(
                            PlayerHud(
                                icon = AppIcons.VolumeUp,
                                text = context.getString(
                                    R.string.player_hud_volume,
                                    VolumeGainPolicy.percentLabel(newLevel),
                                ),
                                levelFraction = newLevel / VolumeGainPolicy.MAX_LEVEL,
                            ),
                        )
                    }

                    VerticalMode.NONE -> Unit
                }
            },
            onVerticalDragEnd = {
                if (ui.verticalMode == VerticalMode.VOLUME) {
                    settingsRepository.setAppVolumeLevel(ui.volumeLevel)
                }
                ui.verticalMode = VerticalMode.NONE
                actions.touchControls()
            },
            onVerticalDragCancel = {
                when (ui.verticalMode) {
                    VerticalMode.BRIGHTNESS -> {
                        ui.brightnessValue = ui.verticalStartBrightness
                        actions.applyBrightness(ui.verticalStartBrightness)
                    }

                    VerticalMode.VOLUME -> {
                        actions.applyVolumeLevel(ui.verticalStartVolumeLevel)
                    }

                    VerticalMode.NONE -> Unit
                }
                ui.verticalMode = VerticalMode.NONE
                actions.touchControls()
            },
            onLongPressCancel = {
                if (ui.longPressHolding) {
                    ui.longPressHolding = false
                    player.setPlaybackSpeed(itemUi.speed)
                    actions.touchControls()
                }
            },
        ),
        modifier = modifier,
    )
}
