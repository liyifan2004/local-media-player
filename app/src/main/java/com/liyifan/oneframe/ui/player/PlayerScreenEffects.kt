/*
[INPUT]: 依赖 android.os.Build、android.provider.Settings/SystemClock、android.view.View、android.content.Context、WindowCompat/WindowInsetsCompat/WindowInsetsControllerCompat、Compose DisposableEffect/SideEffect/LaunchedEffect/remember/rememberUpdatedState/mutableStateOf、LocalContext/LocalConfiguration、Lifecycle/State/LifecycleOwner/LifecycleEventObserver/LocalLifecycleOwner/repeatOnLifecycle、Media3 Player/PlaybackException/C/Tracks/VideoSize/TrackSelectionParameters/TrackSelectionOverride、domain（InteractionTiming、PlaybackResumePolicy、PlaybackTrackPolicy、SettingsCodec、TrackChoice、TrackDescriptor）、playback（PlaybackEngine、PlaybackService）、R.string 中 player_* 资源、java.util.Locale 与 kotlinx.coroutines delay/isActive、com.liyifan.oneframe.shouldUseDarkScrimForLightNavigationBar、同包 PlayerNotificationPermissionEffect、isCompactDeviceConfiguration 与 buildPlayerTechInfoState
[OUTPUT]: 导出 NotificationPermissionEffect（透传 playbackStarted）、ScreenProgressObserverLifecycleEffect、PlaybackServiceSyncGate（decide 只读决策 / commit 仅 sync 成功后提交 / isSynced 判定）与 PlaybackServiceSyncEffect（回前台或 playWhenReady 变真时幂等重建前台服务与通知，失败后 ON_RESUME 或开播重试）、KeepScreenOnAndBrightnessEffect、PlayerChromeState、PlayerScreenState.toChromeState(isVideo)、PlayerSystemBarsEffect(activity, view, ui, isVideo, isInPip)、RestoreSystemBarsEffect、AutoHideControlsEffect(ui, isVideo, onAutoHide)、HudAutoHideEffect(ui, onHide)（在自身组合读取 hudVisible/hudRevision，按 InteractionTiming.HudVisibleMs 后隐藏 HUD）、PlaybackProgressEffect、PlaybackSnapshot、PlayerPlaybackLifecycleEffect、shouldStopPlaybackOnDispose、PlayerResizeModes、PlayerTrackUiState、rememberPlayerTrackUiState（PlayerTrackUiState 含 sourceMediaUri 与 hasTrackDescriptors）、selectAudioChoice、selectSubtitleChoice、applyTrackLanguagePreferences、resetTrackSelection、resolveSystemBrightness、applyWindowBrightness 与本地化标签函数
[POS]: ui/player 的播放页副作用集合。ScreenProgressObserverLifecycleEffect 将前台进度观察者登记绑定到 STARTED 生命周期（不可见释放计数让服务兜底落盘，回前台重新登记）；PlaybackServiceSyncEffect 监听 ON_START 与 playWhenReady 变真，经 PlaybackServiceSyncGate 仅在服务未运行且首次/切集/回前台/开始播放时调用 PlaybackService.sync，仅 sync 返回成功才 commit 已同步状态，失败不提交并在 ON_RESUME 或再次开播时重试，避免服务被系统回收后返回页面再播丢失前台服务与通知或重复启动；KeepScreenOnAndBrightnessEffect 在 IO 协程读取已保存手动亮度或系统亮度并应用于窗口，DisposableEffect 离页恢复原亮度；PlayerSystemBarsEffect 按 min(宽,高) 判定紧凑手机且排除 TV 并在非多窗口隐藏系统栏，经 shouldUseDarkScrimForLightNavigationBar(paletteIsLight, Build.VERSION.SDK_INT) 在 API 26 浅色主题深色导航栏 scrim 下关闭浅色导航图标保持白色图标；RestoreSystemBarsEffect 离页按最新主题恢复并同样复用该深色 scrim 判定；PlaybackProgressEffect 每 InteractionTiming.ProgressSnapshotIntervalMs（200ms）快照并节流落盘；PlayerChromeState.shouldAutoHideControls 仅视频页生效（音频控件常显）且在触摸探索（TalkBack）下禁用自动隐藏；AutoHideControlsEffect 与 PlayerSystemBarsEffect 直接接收 ui 与 isVideo 并在自身效果组合经 toChromeState 构建 chrome 快照，高频播放/控制层状态读取不驱动 PlayerScreen 顶层重组，AutoHideControlsEffect 与 HudAutoHideEffect 的停留时长统一取 InteractionTiming.ControlsAutoHideMs/HudVisibleMs；HudAutoHideEffect 直接接收 PlayerScreenState，在自身重组域读取 ui.hudVisible 与 ui.hudRevision，避免 HUD 高频更新驱动 PlayerScreen 整页重组；PlayerPlaybackLifecycleEffect 仅保留播放错误监听与离页清理，shouldStopPlaybackOnDispose 仅在用户退出或 Activity finishing 时停止（配置重建与系统回收后台 Activity 保留会话），后台暂停由 PlaybackEngine 的 Activity 生命周期回调负责、播完自动连播由 PlayerViewModel 持有的后台控制器负责；rememberPlayerTrackUiState 输出本地化选项、原始轨道描述、sourceMediaId、sourceMediaUri 与 hasTrackDescriptors（供手动轨道选择恢复校验与换链接后重跑恢复），字幕轨道描述过滤 EXTERNAL_SUBTITLE_TRACK_ID 避免与外挂字幕节重复展示。
||||||| parent of 509b2ca (fix(player,playback): 第二十轮验收修复)
[OUTPUT]: 导出 NotificationPermissionEffect（透传 playbackStarted）、ScreenProgressObserverLifecycleEffect、PlaybackServiceSyncGate（decide 只读决策 / commit 仅 sync 成功后提交 / isSynced 判定）与 PlaybackServiceSyncEffect（回前台或 playWhenReady 变真时幂等重建前台服务与通知，失败后 ON_RESUME 或开播重试）、KeepScreenOnAndBrightnessEffect、PlayerChromeState、PlayerScreenState.toChromeState(isVideo)、PlayerSystemBarsEffect(activity, view, ui, isVideo, isInPip)、RestoreSystemBarsEffect、AutoHideControlsEffect(ui, isVideo, onAutoHide)、HudAutoHideEffect(ui, onHide)（在自身组合读取 hudVisible/hudRevision，按 InteractionTiming.HudVisibleMs 后隐藏 HUD）、PlaybackProgressEffect、PlaybackSnapshot、PlayerPlaybackLifecycleEffect、shouldStopPlaybackOnDispose、PlayerResizeModes、PlayerTrackUiState、rememberPlayerTrackUiState（PlayerTrackUiState 含 sourceMediaUri 与 hasTrackDescriptors）、selectAudioChoice、selectSubtitleChoice、applyTrackLanguagePreferences、resetTrackSelection、resolveSystemBrightness、applyWindowBrightness 与本地化标签函数
[POS]: ui/player 的播放页副作用集合。ScreenProgressObserverLifecycleEffect 将前台进度观察者登记绑定到 STARTED 生命周期（不可见释放计数让服务兜底落盘，回前台重新登记）；PlaybackServiceSyncEffect 监听 ON_START 与 playWhenReady 变真，经 PlaybackServiceSyncGate 仅在服务未运行且首次/切集/回前台/开始播放时调用 PlaybackService.sync，仅 sync 返回成功才 commit 已同步状态，失败不提交并在 ON_RESUME 或再次开播时重试，避免服务被系统回收后返回页面再播丢失前台服务与通知或重复启动；KeepScreenOnAndBrightnessEffect 在 IO 协程读取已保存手动亮度或系统亮度并应用于窗口，DisposableEffect 离页恢复原亮度；PlayerSystemBarsEffect 按 min(宽,高) 判定紧凑手机且排除 TV 并在非多窗口隐藏系统栏，经 shouldUseDarkScrimForLightNavigationBar(paletteIsLight, Build.VERSION.SDK_INT) 在 API 26 浅色主题深色导航栏 scrim 下关闭浅色导航图标保持白色图标；RestoreSystemBarsEffect 离页按最新主题恢复并同样复用该深色 scrim 判定；PlaybackProgressEffect 每 200ms 快照并节流落盘；PlayerChromeState.shouldAutoHideControls 仅视频页生效（音频控件常显）且在触摸探索（TalkBack）下禁用自动隐藏；AutoHideControlsEffect 与 PlayerSystemBarsEffect 直接接收 ui 与 isVideo 并在自身效果组合经 toChromeState 构建 chrome 快照，高频播放/控制层状态读取不驱动 PlayerScreen 顶层重组，AutoHideControlsEffect 与 HudAutoHideEffect 的停留时长统一取 InteractionTiming.ControlsAutoHideMs/HudVisibleMs；HudAutoHideEffect 直接接收 PlayerScreenState，在自身重组域读取 ui.hudVisible 与 ui.hudRevision，避免 HUD 高频更新驱动 PlayerScreen 整页重组；PlayerPlaybackLifecycleEffect 仅保留播放错误监听与离页清理，shouldStopPlaybackOnDispose 仅在用户退出或 Activity finishing 时停止（配置重建与系统回收后台 Activity 保留会话），后台暂停由 PlaybackEngine 的 Activity 生命周期回调负责、播完自动连播由 PlayerViewModel 持有的后台控制器负责；rememberPlayerTrackUiState 输出本地化选项、原始轨道描述、sourceMediaId、sourceMediaUri 与 hasTrackDescriptors（供手动轨道选择恢复校验与换链接后重跑恢复），字幕轨道描述过滤 EXTERNAL_SUBTITLE_TRACK_ID 避免与外挂字幕节重复展示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.os.Build
import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.liyifan.oneframe.shouldUseDarkScrimForLightNavigationBar
import com.liyifan.oneframe.ui.components.isTelevisionUi
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.InteractionTiming
import com.liyifan.oneframe.domain.PlaybackResumePolicy
import com.liyifan.oneframe.domain.PlaybackTrackPolicy
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.domain.TrackChoice
import com.liyifan.oneframe.domain.TrackDescriptor
import com.liyifan.oneframe.playback.PlaybackEngine
import com.liyifan.oneframe.playback.PlaybackService
import com.liyifan.oneframe.playback.isExternalSubtitleTrackId
import com.liyifan.oneframe.ui.theme.appColors
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@Composable
fun NotificationPermissionEffect(
    context: Context,
    isInPip: Boolean = false,
    playbackStarted: Boolean = true,
) {
    PlayerNotificationPermissionEffect(
        context = context,
        isInPip = isInPip,
        playbackStarted = playbackStarted,
    )
}

/**
 * 将前台进度观察者登记绑定到 STARTED 生命周期：Activity/页面不可见时释放计数，
 * 让 PlaybackService 兜底恢复 5 秒落盘；回到前台重新登记避免重复写库。
 */
@Composable
fun ScreenProgressObserverLifecycleEffect(
    engine: PlaybackEngine,
    lifecycleOwner: LifecycleOwner,
) {
    DisposableEffect(engine, lifecycleOwner) {
        var acquired = false
        fun acquire() {
            if (!acquired) {
                engine.acquireScreenProgressObserver()
                acquired = true
            }
        }
        fun release() {
            if (acquired) {
                engine.releaseScreenProgressObserver()
                acquired = false
            }
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            acquire()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> acquire()
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY -> release()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            release()
        }
    }
}

/**
 * 前台服务同步准入：仅在生命周期 STARTED 且服务未运行时，对首次进入/切集、
 * 回前台（ON_START）与 playWhenReady 由假变真三类事件放行一次，避免重复启动。
 * decide 为只读决策，仅 sync 成功后再经 commit 提交已同步状态，失败保持待重试。
 */
internal class PlaybackServiceSyncGate {
    private var syncedItemKey: String? = null
    private var syncedForegroundGeneration: Int = -1
    private var syncedPlayWhenReady: Boolean = false

    fun decide(
        itemKey: String,
        foregroundGeneration: Int,
        playWhenReady: Boolean,
        lifecycleStarted: Boolean,
        serviceRunning: Boolean,
    ): Boolean {
        if (!playWhenReady && syncedItemKey == itemKey &&
            syncedForegroundGeneration == foregroundGeneration
        ) {
            syncedPlayWhenReady = false
        }
        if (!lifecycleStarted || serviceRunning) return false
        val firstSync = syncedItemKey == null
        val itemChanged = syncedItemKey != itemKey
        val foregroundRestarted = syncedForegroundGeneration >= 0 &&
            foregroundGeneration != syncedForegroundGeneration
        val startedPlaying = !syncedPlayWhenReady && playWhenReady
        return firstSync || itemChanged || foregroundRestarted || startedPlaying
    }

    fun commit(
        itemKey: String,
        foregroundGeneration: Int,
        playWhenReady: Boolean,
    ) {
        syncedItemKey = itemKey
        syncedForegroundGeneration = foregroundGeneration
        syncedPlayWhenReady = playWhenReady
    }

    fun isSynced(
        itemKey: String,
        foregroundGeneration: Int,
        playWhenReady: Boolean,
    ): Boolean = syncedItemKey == itemKey &&
        syncedForegroundGeneration == foregroundGeneration &&
        syncedPlayWhenReady == playWhenReady
}

/**
 * 在 ON_START 与 playWhenReady 变真时重建被系统后台停止的 PlaybackService：
 * 首次进入/切集仍由 itemKey 驱动；生命周期恢复通过前台代际触发一次；
 * 经 PlaybackServiceSyncGate 与 PlaybackService.isRunning() 去重，服务已运行时不重复启动；
 * 仅 sync 返回成功才提交已同步状态，失败时在 ON_RESUME 或再次开播时重试。
 */
@Composable
internal fun PlaybackServiceSyncEffect(
    context: Context,
    itemKey: String,
    title: String,
    ui: PlayerScreenState,
    lifecycleOwner: LifecycleOwner,
) {
    val currentTitle by rememberUpdatedState(title)
    val currentItemKey by rememberUpdatedState(itemKey)
    val playWhenReady = ui.playWhenReady
    val currentPlayWhenReady by rememberUpdatedState(playWhenReady)
    val gate = remember { PlaybackServiceSyncGate() }
    val foregroundGeneration = remember { mutableStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> foregroundGeneration.value++
                Lifecycle.Event.ON_RESUME -> if (!gate.isSynced(
                        itemKey = currentItemKey,
                        foregroundGeneration = foregroundGeneration.value,
                        playWhenReady = currentPlayWhenReady,
                    )
                ) {
                    foregroundGeneration.value++
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(itemKey, foregroundGeneration.value, playWhenReady, lifecycleOwner) {
        val lifecycleStarted = lifecycleOwner.lifecycle.currentState
            .isAtLeast(Lifecycle.State.STARTED)
        if (gate.decide(
                itemKey = itemKey,
                foregroundGeneration = foregroundGeneration.value,
                playWhenReady = playWhenReady,
                lifecycleStarted = lifecycleStarted,
                serviceRunning = PlaybackService.isRunning(),
            )
        ) {
            val synced = PlaybackService.sync(context, currentTitle)
            if (synced) {
                gate.commit(
                    itemKey = itemKey,
                    foregroundGeneration = foregroundGeneration.value,
                    playWhenReady = playWhenReady,
                )
            }
        }
    }
}

@Composable
internal fun KeepScreenOnAndBrightnessEffect(
    view: View,
    activity: Activity?,
    shouldKeepScreenOn: Boolean,
    context: Context,
    onBrightnessResolved: (Float) -> Unit,
    brightnessStorage: PlayerBrightnessStorage? = null,
) {
    val currentOnBrightnessResolved by rememberUpdatedState(onBrightnessResolved)
    DisposableEffect(view, activity, shouldKeepScreenOn) {
        view.keepScreenOn = shouldKeepScreenOn
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness ?: -1f
        onDispose {
            view.keepScreenOn = false
            if (window != null) {
                val attributes = window.attributes
                attributes.screenBrightness = originalBrightness
                window.attributes = attributes
            }
        }
    }
    LaunchedEffect(activity, brightnessStorage, shouldKeepScreenOn) {
        val stored = withContext(Dispatchers.IO) {
            runCatching { brightnessStorage?.load() }.getOrNull()
        }
        if (stored != null) {
            applyWindowBrightness(activity, stored)
            currentOnBrightnessResolved(stored)
            return@LaunchedEffect
        }
        val resolved = withContext(Dispatchers.IO) { resolveSystemBrightness(context) }
        currentOnBrightnessResolved(resolved)
    }
}

data class PlayerChromeState(
    val isVideo: Boolean,
    val isPlaying: Boolean,
    val controlsVisible: Boolean,
    val isEnded: Boolean,
    val hasPlaybackError: Boolean,
    val speedSheetVisible: Boolean = false,
    val volumeSheetVisible: Boolean = false,
    val timerSheetVisible: Boolean = false,
    val longPressHolding: Boolean = false,
    val tracksSheetVisible: Boolean = false,
    val brightnessSheetVisible: Boolean = false,
    val queueSheetVisible: Boolean = false,
    val settingsSheetVisible: Boolean = false,
    val isDraggingSeek: Boolean = false,
    val isVerticalAdjusting: Boolean = false,
    val isLocked: Boolean = false,
    val hasControlFocus: Boolean = false,
    val touchExplorationEnabled: Boolean = false,
) {
    val anySheetVisible: Boolean
        get() = speedSheetVisible || volumeSheetVisible || timerSheetVisible ||
            tracksSheetVisible || brightnessSheetVisible || queueSheetVisible ||
            settingsSheetVisible

    val shouldHideSystemBars: Boolean
        get() = isVideo && !controlsVisible && !isEnded && !hasPlaybackError &&
            !longPressHolding && !anySheetVisible

    val shouldAutoHideControls: Boolean
        get() = isVideo && controlsVisible && !isLocked && !hasControlFocus && isPlaying &&
            !isEnded && !longPressHolding && !anySheetVisible &&
            !isDraggingSeek && !isVerticalAdjusting && !hasPlaybackError &&
            !touchExplorationEnabled
}

/** 在副作用子组合内把播放页状态投射为界面镀铬快照，避免高频状态在 PlayerScreen 顶层读取。 */
internal fun PlayerScreenState.toChromeState(isVideo: Boolean): PlayerChromeState = PlayerChromeState(
    isVideo = isVideo,
    isPlaying = isPlaying,
    controlsVisible = controlsVisible,
    isEnded = isEnded,
    hasPlaybackError = playbackErrorCategory != null,
    speedSheetVisible = speedSheetVisible,
    volumeSheetVisible = volumeSheetVisible,
    timerSheetVisible = timerSheetVisible,
    longPressHolding = longPressHolding,
    tracksSheetVisible = tracksSheetVisible,
    brightnessSheetVisible = brightnessSheetVisible,
    queueSheetVisible = queueSheetVisible,
    settingsSheetVisible = settingsSheetVisible,
    isDraggingSeek = isDraggingSeek,
    isVerticalAdjusting = verticalMode != VerticalMode.NONE,
    isLocked = isControlsLocked,
    hasControlFocus = controlsHaveFocus,
    touchExplorationEnabled = touchExplorationEnabled,
)

@Composable
internal fun PlayerSystemBarsEffect(
    activity: Activity?,
    view: View,
    ui: PlayerScreenState,
    isVideo: Boolean,
    isInPip: Boolean = false,
    modalVisible: Boolean = false,
) {
    val chrome = ui.toChromeState(isVideo)
    val paletteIsLight = appColors.isLight
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val allowImmersive = !isTelevisionUi(context, configuration) &&
        isCompactDeviceConfiguration(
            widthDp = configuration.screenWidthDp.toFloat(),
            heightDp = configuration.screenHeightDp.toFloat(),
        )
    SideEffect {
        val window = activity?.window
        if (window != null && !isInPip) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            val lightIcons = if (chrome.isVideo) false else paletteIsLight
            val darkNavigationScrim = shouldUseDarkScrimForLightNavigationBar(
                paletteIsLight,
                Build.VERSION.SDK_INT,
            )
            controller.isAppearanceLightStatusBars = lightIcons
            controller.isAppearanceLightNavigationBars = lightIcons && !darkNavigationScrim
            val inMultiWindow = runCatching { activity?.isInMultiWindowMode == true }.getOrDefault(false)
            if (!modalVisible && chrome.shouldHideSystemBars && allowImmersive && !inMultiWindow) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
}

@Composable
fun RestoreSystemBarsEffect(
    activity: Activity?,
    view: View,
) {
    val paletteIsLight = appColors.isLight
    val latestPaletteIsLight by rememberUpdatedState(paletteIsLight)
    DisposableEffect(activity, view) {
        val window = activity?.window
        onDispose {
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                val darkNavigationScrim = shouldUseDarkScrimForLightNavigationBar(
                    latestPaletteIsLight,
                    Build.VERSION.SDK_INT,
                )
                controller.show(WindowInsetsCompat.Type.systemBars())
                controller.isAppearanceLightStatusBars = latestPaletteIsLight
                controller.isAppearanceLightNavigationBars =
                    latestPaletteIsLight && !darkNavigationScrim
            }
        }
    }
}

@Composable
internal fun AutoHideControlsEffect(
    ui: PlayerScreenState,
    isVideo: Boolean,
    onAutoHide: () -> Unit,
    modalVisible: Boolean = false,
) {
    val chrome = ui.toChromeState(isVideo)
    val currentOnAutoHide by rememberUpdatedState(onAutoHide)
    LaunchedEffect(chrome, ui.interactionTick, modalVisible) {
        if (chrome.shouldAutoHideControls && !modalVisible) {
            delay(InteractionTiming.ControlsAutoHideMs)
            currentOnAutoHide()
        }
    }
}

@Composable
internal fun HudAutoHideEffect(
    ui: PlayerScreenState,
    onHide: () -> Unit,
) {
    val currentOnHide by rememberUpdatedState(onHide)
    val hudVisible = ui.hudVisible
    val revision = ui.hudRevision
    LaunchedEffect(hudVisible, revision) {
        if (hudVisible) {
            delay(InteractionTiming.HudVisibleMs)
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
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(player, itemId, playRequestId, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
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
                delay(InteractionTiming.ProgressSnapshotIntervalMs)
            }
        }
    }
}

@Composable
fun PlayerPlaybackLifecycleEffect(
    player: Player,
    onPlayerError: (PlaybackException) -> Unit,
    onDisposeCleanup: () -> Unit,
) {
    val currentOnPlayerError by rememberUpdatedState(onPlayerError)
    val currentOnDisposeCleanup by rememberUpdatedState(onDisposeCleanup)
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                currentOnPlayerError(error)
            }
        }
        player.addListener(listener)
        onDispose {
            currentOnDisposeCleanup()
            player.removeListener(listener)
        }
    }
}

data class PlayerTrackUiState(
    val audioChoices: List<TrackChoice> = emptyList(),
    val subtitleChoices: List<TrackChoice> = emptyList(),
    val techInfo: PlayerTechInfoState = PlayerTechInfoState(),
    val audioDescriptors: List<TrackDescriptor> = emptyList(),
    val subtitleDescriptors: List<TrackDescriptor> = emptyList(),
    val sourceMediaId: Long? = null,
    val sourceMediaUri: String? = null,
) {
    val hasAudioOptions: Boolean get() = PlaybackTrackPolicy.hasAlternativeAudio(audioChoices)
    val hasSubtitleOptions: Boolean get() = PlaybackTrackPolicy.hasSubtitles(subtitleChoices)
    val hasTrackOptions: Boolean get() = hasAudioOptions || hasSubtitleOptions
    val hasTrackDescriptors: Boolean
        get() = audioDescriptors.isNotEmpty() || subtitleDescriptors.isNotEmpty()
}

private data class PlayerTrackSnapshot(
    val tracks: Tracks = Tracks.EMPTY,
    val videoSize: VideoSize? = null,
    val subtitlesDisabled: Boolean = false,
    val sourceMediaId: Long? = null,
    val sourceMediaUri: String? = null,
)

private const val TRACK_LABEL_SEPARATOR = " · "

private val LANGUAGE_NAME_RESOURCE_IDS: Map<String, Int> = mapOf(
    "zh" to R.string.player_language_zh,
    "chi" to R.string.player_language_zh,
    "zho" to R.string.player_language_zh,
    "cmn" to R.string.player_language_zh,
    "yue" to R.string.player_language_yue,
    "en" to R.string.player_language_en,
    "eng" to R.string.player_language_en,
    "ja" to R.string.player_language_ja,
    "jpn" to R.string.player_language_ja,
    "ko" to R.string.player_language_ko,
    "kor" to R.string.player_language_ko,
    "fr" to R.string.player_language_fr,
    "fra" to R.string.player_language_fr,
    "fre" to R.string.player_language_fr,
    "de" to R.string.player_language_de,
    "deu" to R.string.player_language_de,
    "ger" to R.string.player_language_de,
    "es" to R.string.player_language_es,
    "spa" to R.string.player_language_es,
    "pt" to R.string.player_language_pt,
    "por" to R.string.player_language_pt,
    "ru" to R.string.player_language_ru,
    "rus" to R.string.player_language_ru,
    "it" to R.string.player_language_it,
    "ita" to R.string.player_language_it,
    "ar" to R.string.player_language_ar,
    "ara" to R.string.player_language_ar,
    "th" to R.string.player_language_th,
    "tha" to R.string.player_language_th,
    "vi" to R.string.player_language_vi,
    "vie" to R.string.player_language_vi,
    "id" to R.string.player_language_id,
    "ind" to R.string.player_language_id,
    "ms" to R.string.player_language_ms,
    "msa" to R.string.player_language_ms,
    "may" to R.string.player_language_ms,
    "hi" to R.string.player_language_hi,
    "hin" to R.string.player_language_hi,
    "tr" to R.string.player_language_tr,
    "tur" to R.string.player_language_tr,
    "nl" to R.string.player_language_nl,
    "nld" to R.string.player_language_nl,
    "dut" to R.string.player_language_nl,
    "pl" to R.string.player_language_pl,
    "pol" to R.string.player_language_pl,
    "sv" to R.string.player_language_sv,
    "swe" to R.string.player_language_sv,
    "uk" to R.string.player_language_uk,
    "ukr" to R.string.player_language_uk,
)

/** 语言代码映射为当前语言名称；未知代码回退小写规范化原码；空、und 与 unknown 返回 null。 */
internal fun localizedLanguageDisplayName(context: Context, languageCode: String?): String? {
    val normalized = languageCode?.trim()?.lowercase(Locale.ROOT).orEmpty()
    if (normalized.isEmpty() || normalized == "und" || normalized == "unknown") return null
    val primary = normalized.substringBefore('-').substringBefore('_')
    if (primary.isEmpty()) return null
    val resourceId = LANGUAGE_NAME_RESOURCE_IDS[primary]
    return if (resourceId != null) context.getString(resourceId) else normalized
}

private fun localizedTrackChannelLabel(context: Context, channelCount: Int): String? = when {
    channelCount <= 0 -> null
    channelCount == 1 -> context.getString(R.string.player_channel_mono)
    channelCount == 2 -> context.getString(R.string.player_channel_stereo)
    channelCount == 6 -> context.getString(R.string.player_channel_surround_5_1)
    channelCount == 8 -> context.getString(R.string.player_channel_surround_7_1)
    else -> context.resources.getQuantityString(R.plurals.player_channel_count, channelCount, channelCount)
}

/** 按 TrackDescriptor 字段与当前语言资源生成音轨/字幕标签，中文输出与 PlaybackTrackPolicy 一致。 */
internal fun localizedTrackLabel(
    context: Context,
    descriptor: TrackDescriptor,
    isSubtitle: Boolean,
): String {
    val languageLabel = localizedLanguageDisplayName(context, descriptor.language)
    val displayName = descriptor.displayName?.trim().orEmpty()
    val parts = mutableListOf<String>()
    if (displayName.isNotEmpty()) {
        parts += displayName
        if (languageLabel != null && languageLabel != displayName) {
            parts += languageLabel
        }
    } else if (languageLabel != null) {
        parts += languageLabel
    } else {
        val formatResource = if (isSubtitle) {
            R.string.player_track_subtitle_format
        } else {
            R.string.player_track_audio_format
        }
        parts += context.getString(formatResource, descriptor.trackIndex + 1)
    }
    localizedTrackChannelLabel(context, descriptor.channelCount)?.let { parts += it }
    if (descriptor.isForced) {
        parts += context.getString(R.string.player_track_forced_flag)
    }
    if (descriptor.isDefault) {
        parts += context.getString(R.string.player_track_default_flag)
    }
    return parts.joinToString(TRACK_LABEL_SEPARATOR)
}

private fun buildLocalizedTrackChoices(
    context: Context,
    descriptors: List<TrackDescriptor>,
    isSubtitle: Boolean,
): List<TrackChoice> {
    val ordered = descriptors
        .sortedWith(compareBy({ it.groupIndex }, { it.trackIndex }))
        .distinctBy { it.id }
    val usedLabels = mutableSetOf<String>()
    return ordered.map { descriptor ->
        val baseLabel = localizedTrackLabel(context, descriptor, isSubtitle)
        val uniqueLabel = uniqueLocalizedTrackLabel(context, baseLabel, usedLabels)
        TrackChoice(
            id = descriptor.id,
            label = uniqueLabel,
            isSelected = descriptor.isSelected,
        )
    }
}

private fun uniqueLocalizedTrackLabel(
    context: Context,
    baseLabel: String,
    usedLabels: MutableSet<String>,
): String {
    if (usedLabels.add(baseLabel)) return baseLabel
    var suffix = 2
    while (true) {
        val candidate = context.getString(R.string.player_track_duplicate_format, baseLabel, suffix)
        if (usedLabels.add(candidate)) return candidate
        suffix++
    }
}

private fun buildLocalizedAudioChoices(
    context: Context,
    descriptors: List<TrackDescriptor>,
): List<TrackChoice> = buildLocalizedTrackChoices(context, descriptors, isSubtitle = false)

private fun buildLocalizedSubtitleChoices(
    context: Context,
    descriptors: List<TrackDescriptor>,
    subtitlesDisabled: Boolean,
): List<TrackChoice> {
    val trackChoices = buildLocalizedTrackChoices(context, descriptors, isSubtitle = true).map { choice ->
        if (subtitlesDisabled) choice.copy(isSelected = false) else choice
    }
    val closedSelected = subtitlesDisabled || trackChoices.none { it.isSelected }
    return listOf(
        TrackChoice(
            id = null,
            label = context.getString(R.string.player_subtitles_off),
            isSelected = closedSelected,
        ),
    ) + trackChoices
}

/** 生成外挂字幕显示标签：当前语言名加文件名前缀，如「中文 · movie.srt」或「English · movie.srt」。 */
internal fun localizedSubtitleLabel(context: Context, fileName: String, language: String?): String {
    val baseName = fileName.trim()
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .ifEmpty { context.getString(R.string.player_external_subtitle_fallback) }
    val languageName = localizedLanguageDisplayName(context, language) ?: return baseName
    return languageName + TRACK_LABEL_SEPARATOR + baseName
}

/** 监听当前媒体的轨道列表、视频尺寸与字幕禁用状态，转换为可读的音轨/字幕选项与技术信息。 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun rememberPlayerTrackUiState(player: Player, itemId: Long): PlayerTrackUiState {
    var snapshot by remember(itemId) { mutableStateOf(PlayerTrackSnapshot()) }
    DisposableEffect(player, itemId) {
        fun emit(
            tracks: Tracks? = null,
            videoSize: VideoSize? = null,
            disabled: Boolean? = null,
        ) {
            val resolvedTracks = tracks ?: player.currentTracks
            val resolvedVideoSize = videoSize ?: player.videoSize
            val resolvedDisabled = disabled
                ?: player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
            snapshot = PlayerTrackSnapshot(
                tracks = resolvedTracks,
                videoSize = resolvedVideoSize,
                subtitlesDisabled = resolvedDisabled,
                sourceMediaId = player.currentMediaItem?.mediaId?.toLongOrNull(),
                sourceMediaUri = player.currentMediaItem?.localConfiguration?.uri?.toString(),
            )
        }
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                emit(tracks = tracks)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                emit(videoSize = videoSize)
            }

            override fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) {
                emit(disabled = parameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT))
            }
        }
        player.addListener(listener)
        emit()
        onDispose { player.removeListener(listener) }
    }
    val currentSnapshot = snapshot
    val appContext = LocalContext.current.applicationContext
    val locales = LocalConfiguration.current.locales
    return remember(currentSnapshot, appContext, locales) {
        val audioDescriptors = currentSnapshot.tracks.audioTrackDescriptors()
        val subtitleDescriptors = currentSnapshot.tracks.textTrackDescriptors()
        PlayerTrackUiState(
            audioChoices = buildLocalizedAudioChoices(appContext, audioDescriptors),
            subtitleChoices = buildLocalizedSubtitleChoices(
                appContext,
                subtitleDescriptors,
                subtitlesDisabled = currentSnapshot.subtitlesDisabled,
            ),
            techInfo = buildPlayerTechInfoState(currentSnapshot.tracks, currentSnapshot.videoSize),
            audioDescriptors = audioDescriptors,
            subtitleDescriptors = subtitleDescriptors,
            sourceMediaId = currentSnapshot.sourceMediaId,
            sourceMediaUri = currentSnapshot.sourceMediaUri,
        )
    }
}

/** 将 id = null 解析为「关闭字幕」覆盖；否则按 id 选中文本轨道。 */
@androidx.annotation.OptIn(UnstableApi::class)
fun selectSubtitleChoice(player: Player, id: String?) {
    if (id == null) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        return
    }
    applyTrackOverride(player, id, C.TRACK_TYPE_TEXT)
}

@androidx.annotation.OptIn(UnstableApi::class)
fun selectAudioChoice(player: Player, id: String) {
    applyTrackOverride(player, id, C.TRACK_TYPE_AUDIO)
}

/** 写入首选音轨/字幕语言并保留既有 overrides；空偏好清空为 null（跟随默认）。 */
@androidx.annotation.OptIn(UnstableApi::class)
fun applyTrackLanguagePreferences(
    player: Player,
    preferredAudioLanguage: String?,
    preferredSubtitleLanguage: String?,
) {
    val audioLanguage = SettingsCodec.parseLanguagePreference(preferredAudioLanguage)
        .takeIf { it.isNotEmpty() }
    val subtitleLanguage = SettingsCodec.parseLanguagePreference(preferredSubtitleLanguage)
        .takeIf { it.isNotEmpty() }
    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
        .setPreferredAudioLanguage(audioLanguage)
        .setPreferredTextLanguage(subtitleLanguage)
        .build()
}

/** 切集时清除当前会话的音轨/字幕覆盖并恢复字幕默认启用。 */
@androidx.annotation.OptIn(UnstableApi::class)
fun resetTrackSelection(player: Player) {
    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
        .clearOverrides()
        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
        .build()
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun applyTrackOverride(player: Player, id: String, trackType: Int) {
    val index = PlaybackTrackPolicy.parseTrackId(id) ?: return
    val group = player.currentTracks.groups.getOrNull(index.groupIndex) ?: return
    if (group.type != trackType || index.trackIndex !in 0 until group.length) return
    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index.trackIndex))
        .setTrackTypeDisabled(trackType, false)
        .build()
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun Tracks.audioTrackDescriptors(): List<TrackDescriptor> =
    trackDescriptorsOfType(C.TRACK_TYPE_AUDIO)

@androidx.annotation.OptIn(UnstableApi::class)
private fun Tracks.textTrackDescriptors(): List<TrackDescriptor> =
    trackDescriptorsOfType(C.TRACK_TYPE_TEXT)

@androidx.annotation.OptIn(UnstableApi::class)
private fun Tracks.trackDescriptorsOfType(trackType: Int): List<TrackDescriptor> {
    val descriptors = mutableListOf<TrackDescriptor>()
    groups.forEachIndexed { groupIndex, group ->
        if (group.type != trackType) return@forEachIndexed
        for (trackIndex in 0 until group.length) {
            val format = group.getTrackFormat(trackIndex)
            if (trackType == C.TRACK_TYPE_TEXT && isExternalSubtitleTrackId(format.id)) continue
            descriptors += TrackDescriptor(
                groupIndex = groupIndex,
                trackIndex = trackIndex,
                language = format.language,
                displayName = format.label,
                channelCount = format.channelCount,
                isDefault = format.selectionFlags and C.SELECTION_FLAG_DEFAULT != 0,
                isForced = format.selectionFlags and C.SELECTION_FLAG_FORCED != 0,
                isSelected = group.isTrackSelected(trackIndex),
            )
        }
    }
    return descriptors
}

@androidx.annotation.OptIn(UnstableApi::class)
internal val PlayerResizeModes: List<Pair<Int, Int>> = listOf(
    AspectRatioFrameLayout.RESIZE_MODE_FIT to R.string.player_resize_fit,
    AspectRatioFrameLayout.RESIZE_MODE_ZOOM to R.string.player_resize_zoom,
    AspectRatioFrameLayout.RESIZE_MODE_FILL to R.string.player_resize_fill,
)

fun applyWindowBrightness(activity: Activity?, value: Float) {
    val window = activity?.window ?: return
    val attributes = window.attributes
    attributes.screenBrightness = value
    window.attributes = attributes
}

/**
 * 判断播放页销毁时是否应停止并清空播放会话：仅在用户主动退出（onBack/系统返回）或 Activity 真正 finishing 时停止；
 * 配置重建（isChangingConfigurations）与系统回收后台 Activity（isFinishing=false）保持后台播放会话。
 */
internal fun shouldStopPlaybackOnDispose(
    exitRequested: Boolean,
    isChangingConfigurations: Boolean,
    isFinishing: Boolean,
): Boolean {
    if (exitRequested) return true
    if (isChangingConfigurations) return false
    return isFinishing
}

/** 在 IO 线程读取系统亮度设置并换算到 [0.01, 1]，读取失败回退 0.5。 */
fun resolveSystemBrightness(context: Context): Float = runCatching {
    PlayerBrightnessPersistence.fromSystemSetting(
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS),
    )
}.getOrDefault(PlayerBrightnessPersistence.DEFAULT_SYSTEM_BRIGHTNESS)
