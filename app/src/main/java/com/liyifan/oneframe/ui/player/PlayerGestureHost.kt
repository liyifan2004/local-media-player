/*
[INPUT]: 依赖 Compose runtime.Composable、LaunchedEffect 与 Modifier、ui.hapticfeedback（HapticFeedback、HapticFeedbackType）、ui.platform（LocalContext/LocalResources、LocalLayoutDirection）、ui.unit.LayoutDirection、ui.theme.AppIcons（FastForward、FastRewind、PlayArrow、Pause、WbSunny、VolumeUp、VolumeX）、Media3 Player；依赖 data.AppSettingsRepository、domain（DoubleTapAction、PlaybackSpeedPolicy、PlayerControlMath、PlayerGesturePolicy、PlayerLockPolicy、VolumeGainPolicy）、ui.components（PlayerGestureLayer、PlayerGestureHandlers）、ui.formatPlaybackTime、R.string.player_hud_* 资源、同包 PlayerControls.formatBrightnessPercent、PlayerScreenState（含 VerticalMode）、PlayerItemState、PlayerScreenActions、PlayerHud
[OUTPUT]: 导出 PlayerGestureHost 可组合函数（接受 gestureHorizontalSeekEnabled/gestureDoubleTapSeekEnabled/gestureLongPressSpeedEnabled 三个开关与 hapticsEnabled 触觉开关，默认 true）
[POS]: ui/player 的手势层宿主。PlayerScreenLayout 在视频与音频页装配它并传入设置中的三个播放手势开关与触觉开关；把 PlayerGestureLayer 的单击（视频切换控制层显隐，音频控件常显只刷新交互计时）、双击步进/播放暂停（doubleTapEnabled 恒启用，关闭两侧 seek 时经 PlayerGesturePolicy 仅保留中央播放/暂停）、长按倍速、横向拖动进度（取消回滚）、左右半屏纵向亮度/音量与长按取消全部经 PlayerScreenState 意图方法写入；亮度手势结束经 actions.onBrightnessCommit 持久化，音量手势结束写设置；HUD 文案取自字符串资源，音量手势音量归零时与键盘/弹层一致使用 AppIcons.VolumeX 与 player_hud_muted 静音文案，非零使用 player_hud_volume 百分比，横滑进度使用 player_hud_seek_time_format 模板；RTL 布局下镜像，横滑进度 HUD 标记 mirrorInRtl 使快进/快退图标在 RTL 水平翻转；触觉经 performPlayerHaptic 过滤；锁定期间经 PlayerLockPolicy 禁用手势层。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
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
    val resources = LocalResources.current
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
                }
                actions.touchControls()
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
                                text = resources.getString(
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
                                resources.getString(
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
                            text = resources.getString(
                                R.string.player_hud_seek_time_format,
                                formatPlaybackTime(target),
                                formatPlaybackTime(ui.durationMs),
                            ),
                            mirrorInRtl = true,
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
                    val muted = ui.volumeLevel <= 0f
                    actions.showHud(
                        PlayerHud(
                            icon = if (muted) AppIcons.VolumeX else AppIcons.VolumeUp,
                            text = if (muted) {
                                resources.getString(R.string.player_hud_muted)
                            } else {
                                resources.getString(
                                    R.string.player_hud_volume,
                                    VolumeGainPolicy.percentLabel(ui.volumeLevel),
                                )
                            },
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
                        val muted = newLevel <= 0f
                        actions.showHud(
                            PlayerHud(
                                icon = if (muted) AppIcons.VolumeX else AppIcons.VolumeUp,
                                text = if (muted) {
                                    resources.getString(R.string.player_hud_muted)
                                } else {
                                    resources.getString(
                                        R.string.player_hud_volume,
                                        VolumeGainPolicy.percentLabel(newLevel),
                                    )
                                },
                                levelFraction = newLevel / VolumeGainPolicy.MAX_LEVEL,
                            ),
                        )
                    }

                    VerticalMode.NONE -> Unit
                }
            },
            onVerticalDragEnd = {
                val mode = ui.finishVerticalAdjust()
                if (mode == VerticalMode.VOLUME) {
                    settingsRepository.setAppVolumeLevel(ui.volumeLevel)
                }
                if (mode == VerticalMode.BRIGHTNESS) {
                    actions.onBrightnessCommit(ui.brightnessValue)
                }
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
