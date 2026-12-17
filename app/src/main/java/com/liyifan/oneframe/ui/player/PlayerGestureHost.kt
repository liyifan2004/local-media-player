/*
[INPUT]: 依赖 Compose runtime.Composable、LaunchedEffect 与 Modifier、ui.hapticfeedback（HapticFeedback、HapticFeedbackType）、ui.platform（LocalContext、LocalLayoutDirection）、ui.unit.LayoutDirection、Material3 图标（FastForward、FastRewind、Speed、WbSunny、AutoMirrored VolumeUp）、Media3 Player；依赖 data.AppSettingsRepository、domain（DoubleTapAction、PlaybackSpeedPolicy、PlayerControlMath、PlayerGesturePolicy、PlayerLockPolicy、VolumeGainPolicy）、ui.components（PlayerGestureLayer、PlayerGestureHandlers）、ui.formatPlaybackTime、R.string.player_hud_* 资源、同包 PlayerControls.formatBrightnessPercent、PlayerScreenState（含 VerticalMode）、PlayerItemState、PlayerScreenActions、PlayerHud
[OUTPUT]: 导出 PlayerGestureHost 可组合函数（接受 gestureHorizontalSeekEnabled/gestureDoubleTapSeekEnabled/gestureLongPressSpeedEnabled 三个开关与 hapticsEnabled 触觉开关，默认 true）
[POS]: ui/player 的手势层宿主。PlayerScreenLayout 在视频与音频页装配它并传入设置中的三个播放手势开关与触觉开关；把 PlayerGestureLayer 的单击（视频切换控件、音频切换播放暂停并显示 HUD）、双击步进/播放暂停、长按倍速、横向拖动进度（取消回滚）、左右半屏纵向亮度/音量与长按取消全部经 PlayerScreenState 意图方法写入（beginHorizontalSeek/updateDragSeekPosition/endHorizontalSeek、beginBrightnessAdjust/beginVolumeAdjust/finishVerticalAdjust、setLongPressHolding、noteInteraction）；HUD 亮度百分比复用 formatBrightnessPercent；HUD 文案在事件回调内按需读取当前倍速/音量并取自字符串资源；RTL 布局下镜像双击横坐标、拖动比例与纵向左右半屏；触觉经 performPlayerHaptic 按 hapticsEnabled 过滤；关闭对应开关时经 PlayerGesturePolicy 禁止动作并恢复临时倍速；锁定期间经 PlayerLockPolicy 禁用手势层。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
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
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    LaunchedEffect(gestureLongPressSpeedEnabled) {
        if (!gestureLongPressSpeedEnabled && ui.longPressHolding) {
            ui.applyLongPressHolding(false)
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
                    ui.toggleControlsVisibility()
                    actions.touchControls()
                } else {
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
            },
            onDoubleTap = { position, width ->
                val logicalX = if (isRtl) width - position.x else position.x
                val action = PlayerGesturePolicy.effectiveDoubleTapAction(
                    enabled = gestureDoubleTapSeekEnabled,
                    action = PlayerControlMath.resolveDoubleTapAction(logicalX, width),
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
                    ui.applyLongPressHolding(true)
                    player.setPlaybackSpeed(
                        PlaybackSpeedPolicy.effectiveSpeed(itemUi.speed, true, longPressSpeed),
                    )
                    ui.noteInteraction()
                }
            },
            onLongPressEnd = {
                if (ui.longPressHolding) {
                    if (gestureLongPressSpeedEnabled) {
                        performPlayerHaptic(haptic, hapticsEnabled, HapticFeedbackType.LongPress)
                        actions.showHud(
                            PlayerHud(
                                AppIcons.Speed,
                                context.getString(
                                    R.string.player_hud_restore_speed,
                                    PlaybackSpeedPolicy.format(itemUi.speed),
                                ),
                            ),
                        )
                    }
                    ui.applyLongPressHolding(false)
                    player.setPlaybackSpeed(itemUi.speed)
                    ui.noteInteraction()
                }
            },
            onHorizontalDragStart = {
                if (gestureHorizontalSeekEnabled) {
                    ui.beginHorizontalSeek(player.currentPosition.coerceAtLeast(0L))
                    actions.touchControls()
                }
            },
            onHorizontalDrag = { dxFraction ->
                val logicalDxFraction = if (isRtl) -dxFraction else dxFraction
                if (PlayerGesturePolicy.shouldSeekHorizontally(gestureHorizontalSeekEnabled, logicalDxFraction)) {
                    val target = PlayerControlMath.seekTargetMs(
                        startPositionMs = ui.horizontalDragStartPositionMs,
                        durationMs = ui.durationMs,
                        dxFraction = logicalDxFraction,
                    )
                    ui.updateDragSeekPosition(target)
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
                    val target = if (ui.durationMs > 0L) {
                        ui.dragSeekPositionMs.coerceIn(0L, ui.durationMs).also(player::seekTo)
                    } else {
                        null
                    }
                    ui.endHorizontalSeek(target)
                    actions.touchControls()
                } else {
                    ui.cancelSeekDrag()
                }
            },
            onHorizontalDragCancel = {
                ui.cancelSeekDrag()
                actions.touchControls()
            },
            onVerticalDragStart = { isLeftHalf ->
                val logicalLeftHalf = if (isRtl) !isLeftHalf else isLeftHalf
                if (logicalLeftHalf) {
                    ui.beginBrightnessAdjust()
                    actions.showHud(
                        PlayerHud(
                            icon = AppIcons.WbSunny,
                            text = formatBrightnessPercent(ui.brightnessValue),
                            levelFraction = ui.brightnessValue,
                        ),
                    )
                } else {
                    ui.beginVolumeAdjust()
                    actions.showHud(
                        PlayerHud(
                            icon = AppIcons.VolumeUp,
                            text = context.getString(
                                R.string.player_hud_volume,
                                VolumeGainPolicy.percentLabel(ui.volumeLevel),
                            ),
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
                        ui.applyBrightnessValue(newValue)
                        actions.applyBrightness(newValue)
                        actions.showHud(
                            PlayerHud(
                                icon = AppIcons.WbSunny,
                                text = formatBrightnessPercent(newValue),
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
                ui.finishVerticalAdjust()
                actions.touchControls()
            },
            onVerticalDragCancel = {
                when (ui.finishVerticalAdjust()) {
                    VerticalMode.BRIGHTNESS -> {
                        val startBrightness = ui.verticalStartBrightness
                        ui.applyBrightnessValue(startBrightness)
                        actions.applyBrightness(startBrightness)
                    }

                    VerticalMode.VOLUME -> {
                        actions.applyVolumeLevel(ui.verticalStartVolumeLevel)
                    }

                    VerticalMode.NONE -> Unit
                }
                actions.touchControls()
            },
            onLongPressCancel = {
                if (ui.longPressHolding) {
                    ui.applyLongPressHolding(false)
                    player.setPlaybackSpeed(itemUi.speed)
                    actions.touchControls()
                }
            },
        ),
        modifier = modifier,
    )
}
