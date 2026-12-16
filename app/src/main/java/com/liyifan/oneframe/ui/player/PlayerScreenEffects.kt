/*
[INPUT]: 依赖 android.Manifest/Build/PackageManager/Settings/SystemClock、android.view.View、android.content.Context、ContextCompat、WindowCompat/WindowInsetsCompat/WindowInsetsControllerCompat、Compose DisposableEffect/LaunchedEffect/rememberLauncherForActivityResult/rememberUpdatedState、Lifecycle/LifecycleOwner/LifecycleEventObserver、Media3 Player/PlaybackException、domain（SleepTimerPolicy/SleepTimerState）与 kotlinx.coroutines delay/isActive
[OUTPUT]: 导出 NotificationPermissionEffect、KeepScreenOnAndBrightnessEffect、PlayerSystemBarsEffect、RestoreSystemBarsEffect、AutoHideControlsEffect、HudAutoHideEffect、PlaybackProgressEffect、PlaybackSnapshot、SleepTimerCountdownEffect、PlayerPlaybackLifecycleEffect 可组合副作用
[POS]: ui/player 的播放页副作用集合。PlayerScreen 调用它们处理通知权限、视频亮屏与亮度恢复、系统栏显隐与图标明暗（视频强制浅色图标、音频跟随主题）、控制层自动隐藏、HUD 定时隐藏（revision 变化重置计时）、进度轮询与 5 秒节流落盘、定时停止倒计时，以及播放器监听与 ON_STOP/离开清理。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import com.liyifan.oneframe.domain.PlaybackResumePolicy
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun NotificationPermissionEffect(context: Context) {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
fun KeepScreenOnAndBrightnessEffect(
    view: View,
    activity: Activity?,
    shouldKeepScreenOn: Boolean,
    context: Context,
    onBrightnessResolved: (Float) -> Unit,
) {
    val currentOnBrightnessResolved by rememberUpdatedState(onBrightnessResolved)
    DisposableEffect(view, activity, shouldKeepScreenOn) {
        view.keepScreenOn = shouldKeepScreenOn
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness ?: -1f
        if (window != null) {
            val currentWindowBrightness = window.attributes.screenBrightness
            val resolved = if (currentWindowBrightness >= 0f) {
                currentWindowBrightness
            } else {
                runCatching {
                    Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
                }.getOrDefault(0.5f).coerceIn(0.01f, 1f)
            }
            currentOnBrightnessResolved(resolved)
        }
        onDispose {
            view.keepScreenOn = false
            if (window != null) {
                val attributes = window.attributes
                attributes.screenBrightness = originalBrightness
                window.attributes = attributes
            }
        }
    }
}

@Composable
fun PlayerSystemBarsEffect(
    activity: Activity?,
    view: View,
    isVideo: Boolean,
    controlsVisible: Boolean,
    isEnded: Boolean,
    playbackErrorMessage: String?,
    speedSheetVisible: Boolean,
    volumeSheetVisible: Boolean,
    timerSheetVisible: Boolean,
    longPressHolding: Boolean,
) {
    val paletteIsLight = appColors.isLight
    DisposableEffect(
        controlsVisible,
        isEnded,
        playbackErrorMessage,
        speedSheetVisible,
        volumeSheetVisible,
        timerSheetVisible,
        longPressHolding,
        isVideo,
        activity,
        view,
    ) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            val lightIcons = if (isVideo) false else paletteIsLight
            controller.isAppearanceLightStatusBars = lightIcons
            controller.isAppearanceLightNavigationBars = lightIcons
            val shouldHideSystemBars = isVideo &&
                !controlsVisible &&
                !isEnded &&
                playbackErrorMessage == null &&
                !speedSheetVisible &&
                !volumeSheetVisible &&
                !timerSheetVisible &&
                !longPressHolding
            if (shouldHideSystemBars) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }
}

@Composable
fun RestoreSystemBarsEffect(
    activity: Activity?,
    view: View,
) {
    val paletteIsLight = appColors.isLight
    DisposableEffect(activity, view) {
        val window = activity?.window
        onDispose {
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
                controller.isAppearanceLightStatusBars = paletteIsLight
                controller.isAppearanceLightNavigationBars = paletteIsLight
            }
        }
    }
}

@Composable
fun AutoHideControlsEffect(
    controlsVisible: Boolean,
    isPlaying: Boolean,
    interactionTick: Int,
    speedSheetVisible: Boolean,
    volumeSheetVisible: Boolean,
    timerSheetVisible: Boolean,
    longPressHolding: Boolean,
    isEnded: Boolean,
    playbackErrorMessage: String?,
    isDraggingSeek: Boolean,
    isVerticalAdjusting: Boolean,
    isVideo: Boolean,
    onAutoHide: () -> Unit,
) {
    val currentOnAutoHide by rememberUpdatedState(onAutoHide)
    LaunchedEffect(
        controlsVisible,
        isPlaying,
        interactionTick,
        speedSheetVisible,
        volumeSheetVisible,
        timerSheetVisible,
        longPressHolding,
        isEnded,
        playbackErrorMessage,
        isDraggingSeek,
        isVerticalAdjusting,
    ) {
        if (controlsVisible &&
            isPlaying &&
            !isEnded &&
            !speedSheetVisible &&
            !volumeSheetVisible &&
            !timerSheetVisible &&
            !longPressHolding &&
            !isDraggingSeek &&
            !isVerticalAdjusting &&
            playbackErrorMessage == null &&
            isVideo
        ) {
            delay(3_500L)
            currentOnAutoHide()
        }
    }
}

@Composable
fun HudAutoHideEffect(
    hudVisible: Boolean,
    revision: Int = 0,
    onHide: () -> Unit,
) {
    val currentOnHide by rememberUpdatedState(onHide)
    LaunchedEffect(hudVisible, revision) {
        if (hudVisible) {
            delay(1_100L)
            currentOnHide()
        }
    }
}

data class PlaybackSnapshot(
    val isPlaying: Boolean,
    val playWhenReady: Boolean,
    val isBuffering: Boolean,
    val durationMs: Long,
    val bufferedPositionMs: Long,
    val currentPositionMs: Long,
)

@Composable
fun PlaybackProgressEffect(
    player: Player,
    itemId: Long,
    playRequestId: Int,
    onSnapshot: (PlaybackSnapshot) -> Unit,
    onPersistProgress: (Long, Long) -> Unit,
) {
    val currentOnSnapshot by rememberUpdatedState(onSnapshot)
    val currentOnPersistProgress by rememberUpdatedState(onPersistProgress)
    LaunchedEffect(player, itemId, playRequestId) {
        var lastSavedAt = 0L
        while (isActive) {
            val playerDuration = player.duration
            currentOnSnapshot(
                PlaybackSnapshot(
                    isPlaying = player.isPlaying,
                    playWhenReady = player.playWhenReady,
                    isBuffering = player.playbackState == Player.STATE_BUFFERING,
                    durationMs = playerDuration,
                    bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L),
                    currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                ),
            )
            val now = SystemClock.elapsedRealtime()
            if (PlaybackResumePolicy.shouldPersist(now, lastSavedAt, player.isPlaying)) {
                currentOnPersistProgress(player.currentPosition, playerDuration)
                lastSavedAt = now
            }
            delay(200L)
        }
    }
}

@Composable
fun SleepTimerCountdownEffect(
    sleepDeadlineMs: Long?,
    player: Player,
    onRemainingText: (String?) -> Unit,
    onTimerFinished: () -> Unit,
) {
    val currentOnRemainingText by rememberUpdatedState(onRemainingText)
    val currentOnTimerFinished by rememberUpdatedState(onTimerFinished)
    LaunchedEffect(sleepDeadlineMs) {
        val deadline = sleepDeadlineMs
        if (deadline == null) {
            currentOnRemainingText(null)
            return@LaunchedEffect
        }
        while (isActive) {
            val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            if (remaining <= 0L) {
                player.pause()
                currentOnTimerFinished()
                break
            }
            currentOnRemainingText(SleepTimerPolicy.formatRemaining(remaining))
            delay(500L)
        }
    }
}

@Composable
fun PlayerPlaybackLifecycleEffect(
    player: Player,
    lifecycleOwner: LifecycleOwner,
    backgroundPlayback: Boolean,
    sleepTimerState: SleepTimerState,
    onSleepTimerEndOfCurrent: () -> Unit,
    onRecordPosition: (Long, Long) -> Unit,
    onPlaybackEnded: () -> Unit,
    onPlayerError: (String) -> Unit,
    onDisposeCleanup: () -> Unit,
) {
    val currentBackgroundPlayback by rememberUpdatedState(backgroundPlayback)
    val currentSleepTimerState by rememberUpdatedState(sleepTimerState)
    val currentOnSleepTimerEndOfCurrent by rememberUpdatedState(onSleepTimerEndOfCurrent)
    val currentOnRecordPosition by rememberUpdatedState(onRecordPosition)
    val currentOnPlaybackEnded by rememberUpdatedState(onPlaybackEnded)
    val currentOnPlayerError by rememberUpdatedState(onPlayerError)
    val currentOnDisposeCleanup by rememberUpdatedState(onDisposeCleanup)
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    if (SleepTimerPolicy.isEndOfCurrent(currentSleepTimerState)) {
                        currentOnSleepTimerEndOfCurrent()
                    }
                    currentOnPlaybackEnded()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                currentOnPlayerError("无法播放此媒体：文件可能已被移动或删除，或格式不受支持。")
            }
        }
        player.addListener(listener)
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                currentOnRecordPosition(player.currentPosition, player.duration)
                if (!currentBackgroundPlayback) {
                    player.pause()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            currentOnDisposeCleanup()
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            player.removeListener(listener)
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
internal val PlayerResizeModes: List<Pair<Int, String>> = listOf(
    AspectRatioFrameLayout.RESIZE_MODE_FIT to "适应屏幕",
    AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "铺满裁剪",
    AspectRatioFrameLayout.RESIZE_MODE_FILL to "拉伸填充",
)

fun applyWindowBrightness(activity: Activity?, value: Float) {
    val window = activity?.window ?: return
    val attributes = window.attributes
    attributes.screenBrightness = value
    window.attributes = attributes
}
