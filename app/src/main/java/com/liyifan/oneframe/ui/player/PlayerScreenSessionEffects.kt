/*
[INPUT]: 依赖 android.app.Activity/PictureInPictureParams、android.content.Context、android.content.pm.ActivityInfo、android.util.Rational、android.view.accessibility.AccessibilityManager；依赖 Compose（Composable、DisposableEffect、LaunchedEffect、SideEffect、remember、rememberUpdatedState）、Media3（Player、VideoSize）、domain（AppSettings、PipAspectPolicy、PlayerLockPolicy、PlayerOrientationOption）、playback.PlaybackEngine；依赖同包 isCompactDeviceConfiguration、PipModeState、PlayerScreenState、PlayerItemState
[OUTPUT]: 导出 internal 可组合 PlayerOrientationEffects、PlayerVideoPipEffects、AccessibilityTouchExplorationEffect、PlayerPipTransitionEffect 与 PlayerEngineEffects
[POS]: ui/player 的播放页会话副作用集合。PlayerOrientationEffects 记录初始方向并在 dispose 恢复，经 SideEffect 在组合应用阶段同步写入方向偏好（仅按 min(宽,高) 判定的紧凑手机且非多窗口，横竖屏切换保持生效），避免首帧后再翻转；PlayerVideoPipEffects 监听 VideoSize 更新 PiP 宽高比并在非视频分支清理；AccessibilityTouchExplorationEffect 监听触摸探索；PiP 进出经状态意图方法收起弹层/隐藏控制层/解锁；均衡器恢复经 setter 写入 UI 状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.util.Rational
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
    // 仅当方向偏好或 PiP 状态变化时在组合应用阶段写入，保证首帧前按偏好排布且不覆盖本页手动横竖屏切换。
    DisposableEffect(activity, orientation, isInPip) {
        applyRequestedOrientation(activity, orientation, isInPip)
        onDispose { }
    }
}

private fun applyRequestedOrientation(
    activity: Activity?,
    orientation: PlayerOrientationOption,
    isInPip: Boolean,
) {
    val targetActivity = activity ?: return
    if (isInPip) return
    // 大屏/平板/折叠屏与多窗口交由系统自由排布，仅紧凑手机（按 min(宽,高) 判定）应用横竖屏偏好。
    val configuration = targetActivity.resources.configuration
    val compactDevice = isCompactDeviceConfiguration(
        widthDp = configuration.screenWidthDp.toFloat(),
        heightDp = configuration.screenHeightDp.toFloat(),
    )
    if (!compactDevice || targetActivity.isInMultiWindowMode) return
    val requested = orientation.toRequestedOrientation()
    if (targetActivity.requestedOrientation != requested) {
        targetActivity.requestedOrientation = requested
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun PlayerVideoPipEffects(
    player: Player,
    itemId: Long,
    isVideo: Boolean,
    activity: Activity? = null,
    isInPip: Boolean = false,
) {
    if (!isVideo) {
        SideEffect { PipModeState.clearVideoPlayback() }
        return
    }
    val currentActivity by rememberUpdatedState(activity)
    val currentIsInPip by rememberUpdatedState(isInPip)
    DisposableEffect(player, itemId, isVideo) {
        val initialSize = player.videoSize
        PipModeState.setVideoPlayback(
            active = true,
            videoWidth = initialSize.width,
            videoHeight = initialSize.height,
        )
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                val ratio = PipAspectPolicy.computeAspectRatio(videoSize.width, videoSize.height)
                PipModeState.setVideoAspectRatio(ratio)
                if (currentIsInPip) {
                    runCatching {
                        val params = PictureInPictureParams.Builder()
                            .setAspectRatio(Rational(ratio.width, ratio.height))
                            .build()
                        currentActivity?.setPictureInPictureParams(params)
                    }
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            PipModeState.clearVideoPlayback()
        }
    }
}

@Composable
internal fun AccessibilityTouchExplorationEffect(
    context: Context,
    ui: PlayerScreenState,
) {
    val accessibilityManager = remember(context) {
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    } ?: return
    DisposableEffect(accessibilityManager) {
        ui.applyTouchExplorationEnabled(accessibilityManager.isTouchExplorationEnabled)
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled ->
            ui.applyTouchExplorationEnabled(enabled)
        }
        accessibilityManager.addTouchExplorationStateChangeListener(listener)
        onDispose {
            accessibilityManager.removeTouchExplorationStateChangeListener(listener)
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
            ui.applyPipWasActive(true)
            if (PlayerLockPolicy.shouldUnlockOnPipEnter(isInPip)) {
                ui.unlockControls()
            }
            if (ui.longPressHolding) {
                ui.applyLongPressHolding(false)
                player.setPlaybackSpeed(itemUi.speed)
            }
            ui.hideControls()
            ui.hideHud()
            ui.closeAllSheets()
            ui.finishVerticalAdjust()
            ui.stopSeekDrag()
        } else if (ui.pipWasActive) {
            ui.applyPipWasActive(false)
            ui.showControls()
            ui.noteInteraction()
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
        ui.applyEqualizerSupported(runCatching { engine.isEqualizerAvailable() }.getOrDefault(false))
        ui.applyEqualizerEnabled(engine.isEqualizerEnabled())
        ui.applyEqualizerPreset(engine.currentEqualizerPreset())
        ui.applyEqualizerValues(engine.currentEqualizerBandValues())
    }

    LaunchedEffect(ui.isPlaying) {
        if (ui.isPlaying) {
            val supported = runCatching { engine.ensureEqualizer() }.getOrDefault(false)
            if (supported) ui.applyEqualizerSupported(true)
            if (engine.isEqualizerEnabled()) ui.applyEqualizerEnabled(true)
        }
    }
}

private fun PlayerOrientationOption.toRequestedOrientation(): Int = when (this) {
    PlayerOrientationOption.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    PlayerOrientationOption.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    PlayerOrientationOption.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
}
