/*
[INPUT]: 依赖 android.content.Context、android.content.Intent、android.content.pm.ActivityInfo、android.net.Uri、android.os.SystemClock、android.view.accessibility.AccessibilityManager；依赖 Compose（Composable、DisposableEffect、LaunchedEffect、getValue、setValue、mutableStateOf、remember、rememberCoroutineScope）、LocalContext/LocalHapticFeedback/LocalView、lifecycle-runtime-compose、activity.compose.BackHandler、Media3（Player、VideoSize、UnstableApi、PlayerView）与图标（OpenInNew、PhotoCamera、Repeat、Share、Timer、VisibilityOff）；依赖 domain（AbRepeatPolicy、IncognitoPolicy、LockBackAction、MediaFileSharePolicy、MediaType、PipAspectPolicy、PlaybackSharePolicy、PlaybackSpeedPolicy、PlayerLockPolicy、PlayerOrientationOption、SpeedScopePolicy、SubtitleStylePolicy）、data.SubtitleAssociationStore、playback（LocalPlaybackEngine、PlaybackService）、ui.findActivity、ui.settings.LocalAppSettingsRepository、ui.update.LocalUpdateManager；依赖同包 PlayerViewModel、PlayerUiState、PlayerScreenState/rememberPlayerScreenState、PlayerItemState/rememberPlayerItemState、PlayerSheetStates/rememberPlayerSheetStates、PlayerSleepTimerState/rememberPlayerSleepTimerState、PlayerExternalSubtitleController/rememberPlayerExternalSubtitle、PlayerScreenActions、PlayerScreenEffects、PlayerScreenLayout、PlayerSheetsBinding、PlayerCapture/CaptureResult、PlayerMediaFileActions（MediaFileActionOutcome、launchShareMediaFile、launchOpenMediaExternally）、PipModeState、VerticalMode、AB_LOOP_SEEK_THROTTLE_MS、showPlaybackError、clearPlaybackError
[OUTPUT]: 导出 internal PlayerScreen 可组合函数（PlayerRoute 位于同包 PlayerRoute.kt）
[POS]: ui/player 的播放页编排入口。PlayerScreen 持有播放会话状态容器、动作集合与仅存在于组合内的 PlayerView 引用，按 settings.subtitleSize/subtitleBackground/subtitleTextColor 经 SubtitleStylePolicy.resolve 计算字幕样式并随设置变化重组、驱动通知权限、亮屏与系统栏、播放页屏幕方向（按 settings.playerOrientation 经 findActivity 设置 requestedOrientation：AUTO→UNSPECIFIED、LANDSCAPE→SENSOR_LANDSCAPE、PORTRAIT→SENSOR_PORTRAIT，PiP 中跳过，离开组合恢复进入前方向）、PiP 视频状态上报、进入播放页一次性从持久化设置恢复均衡器开关/预设/5 段增益到播放引擎（不随设置后续变化重置，静默降级不弹 HUD）、手势与进度副作用（读取 settings 中三个播放手势开关透传给 PlayerScreenLayout 与 PlayerGestureHost）、定时停止倒计时、轨道偏好应用、播放结束自动前进与 A-B 循环节流跳转、切集清理与播放准备（含外挂字幕一次性恢复；准备前经 clearPlaybackError 清除错误遮罩）、经 showPlaybackError 把 PlaybackException 经 PlaybackErrorPolicy 归类为友好文案与截断详情显示错误遮罩、防误触锁定的系统返回拦截（锁定返回只解锁）、切集与进入 PiP 自动解锁、「保存当前画面」截图回调（经 PlayerCapture 抓帧、防重复点击并复用 HUD 提示）、「分享播放时间点」回调（按 PlaybackSharePolicy 生成纯文本并经 ACTION_SEND 选择器分享，失败弹 HUD「无法打开分享」）、「分享文件」回调（按 MediaFileSharePolicy 解析 MIME，ACTION_SEND + EXTRA_STREAM + ClipData 授权并经选择器分享，失败 HUD「无法分享此媒体」）以及「用其他应用打开」回调（ACTION_VIEW + setDataAndType + ClipData 授权并经选择器打开，无可用应用 HUD「没有可用的应用打开此媒体」，启动失败 HUD「无法打开此媒体」），并把状态与回调交给 PlayerScreenLayout 与 PlayerSheetsBinding 渲染（队列弹层透传 state.shuffleEnabled 与 viewModel::toggleShuffle）；视觉、手势、动作、外挂字幕、状态容器与弹层绑定拆在同包独立文件。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.liyifan.oneframe.data.SubtitleAssociationStore
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.IncognitoPolicy
import com.liyifan.oneframe.domain.LockBackAction
import com.liyifan.oneframe.domain.MediaFileSharePolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.PipAspectPolicy
import com.liyifan.oneframe.domain.PlaybackSharePolicy
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.PlayerLockPolicy
import com.liyifan.oneframe.domain.PlayerOrientationOption
import com.liyifan.oneframe.domain.SpeedScopePolicy
import com.liyifan.oneframe.domain.SubtitleStylePolicy
import com.liyifan.oneframe.playback.LocalPlaybackEngine
import com.liyifan.oneframe.playback.PlaybackService
import com.liyifan.oneframe.ui.findActivity
import com.liyifan.oneframe.ui.settings.LocalAppSettingsRepository
import com.liyifan.oneframe.ui.update.LocalUpdateManager

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun PlayerScreen(
    state: PlayerUiState,
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onOpenDirectory: (folderId: Long, path: String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val haptic = LocalHapticFeedback.current
    val settingsRepository = LocalAppSettingsRepository.current
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val subtitleStyle = remember(
        settings.subtitleSize,
        settings.subtitleBackground,
        settings.subtitleTextColor,
    ) {
        SubtitleStylePolicy.resolve(
            settings.subtitleSize,
            settings.subtitleBackground,
            settings.subtitleTextColor,
        )
    }
    val subtitleStore = remember(context) { SubtitleAssociationStore(context) }
    val updateManager = LocalUpdateManager.current
    DisposableEffect(updateManager) {
        updateManager?.setPlaybackScreenActive(true)
        onDispose { updateManager?.setPlaybackScreenActive(false) }
    }
    val engine = LocalPlaybackEngine.current
    val player = engine.player
    val item = state.item ?: return
    val persistProgress: (Long, Long) -> Unit = { position, duration ->
        if (IncognitoPolicy.shouldPersistProgress(settings.incognitoPlayback)) {
            viewModel.recordPosition(position, duration)
        }
    }
    val incognitoActive = IncognitoPolicy.shouldShowIndicator(settings.incognitoPlayback)
    val trackUiState = rememberPlayerTrackUiState(player, item.id)
    val isVideo = item.mediaType == MediaType.VIDEO
    val isInPip by PipModeState.isInPip.collectAsStateWithLifecycle()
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
    LaunchedEffect(activity, settings.playerOrientation, isInPip) {
        val targetActivity = activity ?: return@LaunchedEffect
        if (isInPip) return@LaunchedEffect
        targetActivity.requestedOrientation =
            settings.playerOrientation.toRequestedOrientation()
    }
    DisposableEffect(player, item.id, isVideo) {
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

    val ui = rememberPlayerScreenState(item, settings, engine)
    val captureScope = rememberCoroutineScope()
    var playerView by remember { mutableStateOf<PlayerView?>(null) }
    DisposableEffect(Unit) {
        onDispose { playerView = null }
    }
    val itemUi = rememberPlayerItemState(
        itemId = item.id,
        initialSpeed = SpeedScopePolicy.speedForNewMedia(settings.speedScope, settings.rememberedSpeed),
    )
    val sheetStates = rememberPlayerSheetStates()
    val sleepTimer = rememberPlayerSleepTimerState()
    val sleepTimerState = sleepTimer.state
    val seekStepMs = settings.doubleTapSeekStepMs
    val showHud: (PlayerHud) -> Unit = showHud@{ newHud ->
        if (ui.isControlsLocked) return@showHud
        ui.hud = newHud
        ui.hudVisible = true
        ui.hudRevision++
    }
    val subtitleState = rememberPlayerExternalSubtitle(
        engine = engine,
        player = player,
        subtitleStore = subtitleStore,
        mediaUri = item.uri,
        showHud = showHud,
    )
    var lastPlayedItemId by remember { mutableStateOf(item.id) }
    val actions = PlayerScreenActions(
        context = context,
        activity = activity,
        engine = engine,
        player = player,
        viewModel = viewModel,
        settings = settings,
        settingsRepository = settingsRepository,
        haptic = haptic,
        state = state,
        itemUri = item.uri,
        ui = ui,
        itemUi = itemUi,
        sleepTimer = sleepTimer,
        subtitleState = subtitleState,
        persistProgress = persistProgress,
        isVideo = isVideo,
        isInPip = isInPip,
        onBack = onBack,
        onOpenDirectory = onOpenDirectory,
    )

    BackHandler(enabled = ui.isControlsLocked) {
        val action = PlayerLockPolicy.consumeBackWhenLocked(ui.isControlsLocked)
        if (action == LockBackAction.UNLOCK) actions.unlockControls()
    }

    val onCaptureFrame: () -> Unit = {
        if (!ui.isCapturing) {
            val targetView = playerView
            if (targetView == null) {
                showHud(PlayerHud(Icons.Rounded.PhotoCamera, PlayerCapture.UNAVAILABLE_MESSAGE))
            } else {
                ui.isCapturing = true
                PlayerCapture.captureFrame(
                    context = context,
                    playerView = targetView,
                    title = item.title,
                    scope = captureScope,
                    onResult = { result ->
                        ui.isCapturing = false
                        val message = when (result) {
                            is CaptureResult.Success -> result.message
                            is CaptureResult.Failure -> result.message
                        }
                        showHud(PlayerHud(Icons.Rounded.PhotoCamera, message))
                    },
                )
            }
        }
    }

    val onSharePlaybackPosition: () -> Unit = {
        val shareTitle = item.title
        val shareFileName = item.fileName
        val shareDurationMs = ui.durationMs.takeIf { it > 0L } ?: item.durationMs
        val shareText = PlaybackSharePolicy.buildShareText(
            title = shareTitle,
            fileName = shareFileName,
            relativePath = item.relativePath,
            positionMs = ui.currentPositionMs,
            durationMs = shareDurationMs,
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            putExtra(
                Intent.EXTRA_SUBJECT,
                PlaybackSharePolicy.shareSubject(shareTitle, shareFileName),
            )
        }
        val chooser = Intent.createChooser(sendIntent, PlaybackSharePolicy.CHOOSER_TITLE)
        val shareContext: Context = activity ?: context
        if (activity == null) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val result = runCatching { shareContext.startActivity(chooser) }
        if (result.isFailure) {
            showHud(PlayerHud(Icons.Rounded.Share, "无法打开分享"))
        }
    }

    val resolveMediaMimeType: (Uri) -> String = { uri ->
        val detectedMime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        MediaFileSharePolicy.resolveMimeType(detectedMime, item.mediaType)
    }
    val onShareMediaFile: () -> Unit = {
        val uri = Uri.parse(item.uri)
        val mimeType = resolveMediaMimeType(uri)
        val subject = MediaFileSharePolicy.shareSubject(item.title, item.fileName)
        val outcome = launchShareMediaFile(context, activity, uri, mimeType, subject)
        if (outcome == MediaFileActionOutcome.FAILED) {
            showHud(PlayerHud(Icons.Rounded.Share, "无法分享此媒体"))
        }
    }
    val onOpenMediaExternally: () -> Unit = {
        val uri = Uri.parse(item.uri)
        val mimeType = resolveMediaMimeType(uri)
        when (val outcome = launchOpenMediaExternally(context, activity, uri, mimeType)) {
            MediaFileActionOutcome.STARTED -> Unit
            MediaFileActionOutcome.NO_HANDLER -> showHud(
                PlayerHud(Icons.AutoMirrored.Rounded.OpenInNew, "没有可用的应用打开此媒体"),
            )
            MediaFileActionOutcome.FAILED -> showHud(
                PlayerHud(Icons.AutoMirrored.Rounded.OpenInNew, "无法打开此媒体"),
            )
        }
    }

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
            ui.verticalMode = VerticalMode.NONE
            ui.isDraggingSeek = false
        } else if (ui.pipWasActive) {
            ui.pipWasActive = false
            ui.controlsVisible = true
            ui.interactionTick++
        }
    }

    NotificationPermissionEffect(context)

    LaunchedEffect(incognitoActive) {
        if (incognitoActive) {
            showHud(PlayerHud(Icons.Rounded.VisibilityOff, "无痕播放中 · 不记录进度"))
        }
    }

    val shouldKeepScreenOn = isVideo && settings.keepScreenOnVideo
    KeepScreenOnAndBrightnessEffect(
        view = view,
        activity = activity,
        shouldKeepScreenOn = shouldKeepScreenOn,
        context = context,
        onBrightnessResolved = { resolved -> ui.brightnessValue = resolved },
    )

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

    LaunchedEffect(item.id) {
        subtitleState.resetForItem()
        PlaybackService.sync(context, item.title)
    }

    LaunchedEffect(item.id, state.playRequestId) {
        val mediaChanged = lastPlayedItemId != item.id
        lastPlayedItemId = item.id
        if (mediaChanged) {
            ui.isControlsLocked = PlayerLockPolicy.resolveLockStateAfterMediaChange(
                locked = ui.isControlsLocked,
                mediaChanged = true,
            )
            ui.lockOverlayVisible = false
        }
        ui.isEnded = false
        ui.endedBySleepTimer = false
        ui.longPressHolding = false
        ui.clearPlaybackError()
        ui.hud = null
        ui.hudVisible = false
        ui.hudRevision++
        ui.isDraggingSeek = false
        ui.currentPositionMs = state.startPositionMs
        ui.bufferedPositionMs = state.startPositionMs
        ui.durationMs = item.durationMs
        ui.tracksSheetVisible = false
        ui.queueSheetVisible = false
        itemUi.manualTrackOverride = false
        itemUi.lastAbLoopSeekAtMs = 0L
        itemUi.abLoopHintShown = false
        resetTrackSelection(player)
        applyTrackLanguagePreferences(
            player = player,
            preferredAudioLanguage = settings.preferredAudioLanguage,
            preferredSubtitleLanguage = settings.preferredSubtitleLanguage,
        )
        engine.applyVolumeLevel(ui.volumeLevel)
        engine.prepareAndPlay(
            uri = item.uri,
            startPositionMs = state.startPositionMs,
            speed = PlaybackSpeedPolicy.effectiveSpeed(itemUi.speed, false),
            title = item.title,
            displayTitle = item.title,
        )
        subtitleState.restoreForItem(item.id, item.uri)
        ui.controlsVisible = true
        ui.interactionTick++
    }

    LaunchedEffect(
        item.id,
        settings.preferredAudioLanguage,
        settings.preferredSubtitleLanguage,
    ) {
        if (!itemUi.manualTrackOverride) {
            applyTrackLanguagePreferences(
                player = player,
                preferredAudioLanguage = settings.preferredAudioLanguage,
                preferredSubtitleLanguage = settings.preferredSubtitleLanguage,
            )
        }
    }

    SleepTimerCountdownEffect(
        sleepDeadlineMs = sleepTimer.deadlineMs,
        player = player,
        baseVolumeLevel = ui.volumeLevel,
        applyVolumeLevel = { level -> engine.applyVolumeLevel(level) },
        restoreVolumeLevel = { engine.applyVolumeLevel(ui.volumeLevel) },
        onRemainingText = { sleepTimer.remainingText = it },
        onTimerFinished = {
            sleepTimer.clear()
            showHud(PlayerHud(Icons.Rounded.Timer, "定时结束，已暂停播放"))
        },
    )

    PlayerPlaybackLifecycleEffect(
        player = player,
        lifecycleOwner = lifecycleOwner,
        backgroundPlayback = settings.backgroundPlayback,
        sleepTimerState = sleepTimerState,
        onSleepTimerEndOfCurrent = {
            sleepTimer.clear()
            ui.endedBySleepTimer = true
            showHud(PlayerHud(Icons.Rounded.Timer, "当前媒体已播完，定时停止"))
        },
        onRecordPosition = { position, duration -> persistProgress(position, duration) },
        onPlaybackEnded = { actions.handlePlaybackEnded() },
        onPlayerError = { error -> ui.showPlaybackError(error) },
        onDisposeCleanup = {
            persistProgress(player.currentPosition, player.duration)
            engine.stopAndClear()
            PlaybackService.stop(context)
        },
        isInPictureInPicture = {
            isInPip || activity?.isInPictureInPictureMode == true
        },
    )

    PlaybackProgressEffect(
        player = player,
        itemId = item.id,
        playRequestId = state.playRequestId,
        onSnapshot = { snapshot ->
            ui.isPlaying = snapshot.isPlaying
            ui.playWhenReady = snapshot.playWhenReady
            ui.isBuffering = snapshot.isBuffering
            if (snapshot.durationMs > 0L) ui.durationMs = snapshot.durationMs
            ui.bufferedPositionMs = snapshot.bufferedPositionMs
            if (!ui.isDraggingSeek) {
                ui.currentPositionMs = snapshot.currentPositionMs
            }
            if (!ui.isDraggingSeek &&
                !ui.isEnded &&
                snapshot.playWhenReady &&
                AbRepeatPolicy.shouldLoop(snapshot.currentPositionMs, itemUi.abRepeatState)
            ) {
                val loopTarget = itemUi.abRepeatState.aMs
                val now = SystemClock.elapsedRealtime()
                if (loopTarget != null && now - itemUi.lastAbLoopSeekAtMs >= AB_LOOP_SEEK_THROTTLE_MS) {
                    itemUi.lastAbLoopSeekAtMs = now
                    player.seekTo(loopTarget)
                    ui.currentPositionMs = loopTarget
                    if (!itemUi.abLoopHintShown) {
                        itemUi.abLoopHintShown = true
                        showHud(PlayerHud(Icons.Rounded.Repeat, "A-B 循环"))
                    }
                }
            }
        },
        onPersistProgress = { position, duration -> persistProgress(position, duration) },
    )

    AutoHideControlsEffect(
        controlsVisible = ui.controlsVisible,
        isPlaying = ui.isPlaying,
        interactionTick = ui.interactionTick,
        speedSheetVisible = ui.speedSheetVisible,
        volumeSheetVisible = ui.volumeSheetVisible,
        timerSheetVisible = ui.timerSheetVisible,
        longPressHolding = ui.longPressHolding,
        isEnded = ui.isEnded,
        playbackErrorMessage = ui.playbackErrorMessage,
        isDraggingSeek = ui.isDraggingSeek,
        isVerticalAdjusting = ui.verticalMode != VerticalMode.NONE,
        isVideo = isVideo,
        onAutoHide = { ui.controlsVisible = false },
        tracksSheetVisible = ui.tracksSheetVisible,
        brightnessSheetVisible = ui.brightnessSheetVisible,
        queueSheetVisible = ui.queueSheetVisible,
        isLocked = ui.isControlsLocked,
    )

    HudAutoHideEffect(hudVisible = ui.hudVisible, revision = ui.hudRevision) {
        ui.hudVisible = false
    }

    PlayerSystemBarsEffect(
        activity = activity,
        view = view,
        isVideo = isVideo,
        controlsVisible = ui.controlsVisible || ui.isControlsLocked,
        isEnded = ui.isEnded,
        playbackErrorMessage = ui.playbackErrorMessage,
        speedSheetVisible = ui.speedSheetVisible,
        volumeSheetVisible = ui.volumeSheetVisible,
        timerSheetVisible = ui.timerSheetVisible,
        longPressHolding = ui.longPressHolding,
        tracksSheetVisible = ui.tracksSheetVisible,
        brightnessSheetVisible = ui.brightnessSheetVisible,
        queueSheetVisible = ui.queueSheetVisible,
        isInPip = isInPip,
    )

    RestoreSystemBarsEffect(activity = activity, view = view)

    PlayerScreenLayout(
        item = item,
        state = state,
        ui = ui,
        itemUi = itemUi,
        sleepTimerState = sleepTimerState,
        sleepRemainingText = sleepTimer.remainingText,
        actions = actions,
        player = player,
        subtitleStyle = subtitleStyle,
        isVideo = isVideo,
        isInPip = isInPip,
        shouldKeepScreenOn = shouldKeepScreenOn,
        incognitoActive = incognitoActive,
        haptic = haptic,
        seekStepMs = seekStepMs,
        settingsRepository = settingsRepository,
        gestureHorizontalSeekEnabled = settings.gestureHorizontalSeekEnabled,
        gestureDoubleTapSeekEnabled = settings.gestureDoubleTapSeekEnabled,
        gestureLongPressSpeedEnabled = settings.gestureLongPressSpeedEnabled,
        onPlayerViewAvailable = { view -> playerView = view },
    )

    PlayerSheetsBinding(
        item = item,
        state = state,
        ui = ui,
        itemUi = itemUi,
        sheetStates = sheetStates,
        sleepTimerState = sleepTimerState,
        trackUiState = trackUiState,
        subtitleState = subtitleState,
        settings = settings, actions = actions,
        shuffleEnabled = state.shuffleEnabled, onShuffleToggle = viewModel::toggleShuffle,
        isCapturing = ui.isCapturing,
        onCaptureFrame = if (isVideo) onCaptureFrame else null,
        onSharePlaybackPosition = onSharePlaybackPosition,
        onShareMediaFile = onShareMediaFile,
        onOpenMediaExternally = onOpenMediaExternally,
    )
}

private fun PlayerOrientationOption.toRequestedOrientation(): Int = when (this) {
    PlayerOrientationOption.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    PlayerOrientationOption.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    PlayerOrientationOption.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
}
