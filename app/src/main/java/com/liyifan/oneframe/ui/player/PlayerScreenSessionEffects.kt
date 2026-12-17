/*
[INPUT]: 依赖 android.app.Activity、android.content.Context、android.content.pm.ActivityInfo、android.view.accessibility.AccessibilityManager；依赖 Compose（Composable、DisposableEffect、LaunchedEffect、remember）、Media3（Player、VideoSize）、domain（AppSettings、PlayerLockPolicy、PlayerOrientationOption、PipAspectPolicy）、playback.PlaybackEngine；依赖同包 PipModeState、PlayerScreenState、PlayerItemState、VerticalMode
[OUTPUT]: 导出 internal 可组合 PlayerOrientationEffects、PlayerVideoPipEffects、AccessibilityTouchExplorationEffect、PlayerPipTransitionEffect 与 PlayerEngineEffects
[POS]: ui/player 的播放页会话副作用集合。PlayerScreen 在条目就绪后调用它们：按 settings.playerOrientation 应用屏幕方向（离开组合恢复进入前方向，PiP 中跳过）、视频播放时向 PipModeState 上报活跃状态与宽高比并在离开时清理、监听 TalkBack 触摸探索状态写入 PlayerScreenState、PiP 进出时清理/恢复控制层与解锁状态、单次恢复持久化均衡器状态并应用音量。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.PipAspectPolicy
import com.liyifan.oneframe.domain.PlayerLockPolicy
import com.liyifan.oneframe.domain.PlayerOrientationOption
import com.liyifan.oneframe.playback.PlaybackEngine

@Composable
internal fun PlayerOrientationEffects(
    activity: Activity?,
    orientation: PlayerOrientationOption,
    isInPip: Boolean,
) {
    DisposableEffect(activity) {
        val targetActivity = activity
        val initialOrientation = targetActivity?.requestedOrientation
        onDispose {
            if (targetActivity != null &&
                initialOrientation != null &&
                !targetActivity.isFinishing &&
                !targetActivity.isDestroyed
            ) {
                targetActivity.requestedOrientation = initialOrientation
            }
        }
    }
    LaunchedEffect(activity, orientation, isInPip) {
        val targetActivity = activity ?: return@LaunchedEffect
        if (isInPip) return@LaunchedEffect
        targetActivity.requestedOrientation = orientation.toRequestedOrientation()
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun PlayerVideoPipEffects(
    player: Player,
    itemId: Long,
    isVideo: Boolean,
) {
    DisposableEffect(player, itemId, isVideo) {
        if (isVideo) {
            val initialSize = player.videoSize
            PipModeState.setVideoPlayback(
                active = true,
                videoWidth = initialSize.width,
                videoHeight = initialSize.height,
            )
            val listener = object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    PipModeState.setVideoAspectRatio(
                        PipAspectPolicy.computeAspectRatio(videoSize.width, videoSize.height),
                    )
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                PipModeState.clearVideoPlayback()
            }
        } else {
            PipModeState.clearVideoPlayback()
            onDispose { }
        }
    }
}

@Composable
internal fun AccessibilityTouchExplorationEffect(
    context: Context,
    ui: PlayerScreenState,
) {
    DisposableEffect(context) {
        val accessibilityManager =
            context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        if (accessibilityManager == null) {
            onDispose { }
        } else {
            ui.touchExplorationEnabled = accessibilityManager.isTouchExplorationEnabled
            val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled ->
                ui.touchExplorationEnabled = enabled
            }
            accessibilityManager.addTouchExplorationStateChangeListener(listener)
            onDispose {
                accessibilityManager.removeTouchExplorationStateChangeListener(listener)
            }
        }
    }
}

@Composable
internal fun PlayerPipTransitionEffect(
    isInPip: Boolean,
    player: Player,
    itemUi: PlayerItemState,
    ui: PlayerScreenState,
) {
    LaunchedEffect(isInPip) {
        if (isInPip) {
            ui.pipWasActive = true
            if (PlayerLockPolicy.shouldUnlockOnPipEnter(isInPip)) {
                ui.isControlsLocked = false
                ui.lockOverlayVisible = false
            }
            if (ui.longPressHolding) {
                ui.longPressHolding = false
                player.setPlaybackSpeed(itemUi.speed)
            }
            ui.controlsVisible = false
            ui.hudVisible = false
            ui.speedSheetVisible = false
            ui.volumeSheetVisible = false
            ui.timerSheetVisible = false
            ui.tracksSheetVisible = false
            ui.brightnessSheetVisible = false
            ui.queueSheetVisible = false
            ui.settingsSheetVisible = false
            ui.verticalMode = VerticalMode.NONE
            ui.isDraggingSeek = false
        } else if (ui.pipWasActive) {
            ui.pipWasActive = false
            ui.controlsVisible = true
            ui.interactionTick++
        }
    }
}

@Composable
internal fun PlayerEngineEffects(
    engine: PlaybackEngine,
    settings: AppSettings,
    ui: PlayerScreenState,
) {
    LaunchedEffect(engine) {
        engine.applyVolumeLevel(ui.volumeLevel)
    }

    val initialEqualizerEnabled = remember { settings.equalizerEnabled }
    val initialEqualizerPreset = remember { settings.equalizerPreset }
    val initialEqualizerValues = remember { settings.equalizerBandValues }
    LaunchedEffect(engine) {
        runCatching {
            engine.restoreEqualizerState(
                enabled = initialEqualizerEnabled,
                preset = initialEqualizerPreset,
                bandValues = initialEqualizerValues,
            )
        }
        ui.equalizerSupported = runCatching { engine.isEqualizerAvailable() }.getOrDefault(false)
        ui.equalizerEnabled = engine.isEqualizerEnabled()
        ui.equalizerPreset = engine.currentEqualizerPreset()
        ui.equalizerValues = engine.currentEqualizerBandValues()
    }

    LaunchedEffect(ui.isPlaying) {
        if (ui.isPlaying) {
            val supported = runCatching { engine.ensureEqualizer() }.getOrDefault(false)
            if (supported) ui.equalizerSupported = true
            if (engine.isEqualizerEnabled()) ui.equalizerEnabled = true
        }
    }
}

private fun PlayerOrientationOption.toRequestedOrientation(): Int = when (this) {
    PlayerOrientationOption.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    PlayerOrientationOption.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    PlayerOrientationOption.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
}
