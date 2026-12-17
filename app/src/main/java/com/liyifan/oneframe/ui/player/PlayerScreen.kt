/*
[INPUT]: 依赖 android.os.SystemClock、android.view.View；依赖 Compose（Composable、DisposableEffect、LaunchedEffect、getValue、setValue、mutableStateOf、remember、rememberCoroutineScope、rememberUpdatedState、LocalContext/LocalDensity/LocalHapticFeedback/LocalView）、ui.res.stringResource、lifecycle-runtime-compose、activity.compose.BackHandler、Media3（Player、PlayerView、UnstableApi）与图标；依赖 domain（AbRepeatPolicy、IncognitoPolicy、LockBackAction、MediaType、PlaybackSpeedPolicy、PlayerLockPolicy、SpeedScopePolicy、SubtitleStylePolicy）、data.SubtitleAssociationStore、data.LyricsAssociationStore、playback（LocalPlaybackEngine、PlaybackService）、ui.findActivity、ui.settings.LocalAppSettingsRepository、ui.update.LocalUpdateManager 与同包播放器组件
[OUTPUT]: 导出 PlayerRoute 使用的 PlayerScreen 可组合入口（无额外公开状态）
[POS]: ui/player 的播放页编排入口。使用 rememberPlayerScreenState（listSaver 保留 UI 状态）、rememberPlayerItemState（保存倍速/轨道覆盖/A-B）、rememberPlayerSleepTimerState(context)（wall-clock 持久化）与单源 activeSheet；字幕 fractionalTextSize 乘以 LocalDensity.fontScale 组合倍率（含系统与应用字体设置）并夹取 0.5–2.2；通知权限说明仅在实际产生播放意图后展示；单一 BackHandler 按锁定→收起控制层→退出优先级分发；切集通过意图方法重置播放/弹层/错误/HUD；退出清理与配置重建保留会话逻辑不变；所有弹层绑定与布局回调保持原契约。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.LyricsAssociationStore
import com.liyifan.oneframe.data.SubtitleAssociationStore
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.IncognitoPolicy
import com.liyifan.oneframe.domain.LockBackAction
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.PlaybackResumePolicy
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.PlayerLockPolicy
import com.liyifan.oneframe.domain.SpeedScopePolicy
import com.liyifan.oneframe.domain.SubtitleStylePolicy
import com.liyifan.oneframe.playback.LocalPlaybackEngine
import com.liyifan.oneframe.playback.PlaybackService
import com.liyifan.oneframe.ui.findActivity
import com.liyifan.oneframe.ui.settings.LocalAppSettingsRepository
import com.liyifan.oneframe.ui.settings.LocalMediaRepository
import com.liyifan.oneframe.ui.folder.FolderTagController
import com.liyifan.oneframe.ui.folder.FolderTagDialog
import com.liyifan.oneframe.ui.folder.FolderTagUiState
import kotlinx.coroutines.flow.MutableStateFlow
import com.liyifan.oneframe.ui.update.LocalUpdateManager

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun PlayerScreen(
    state: PlayerUiState,
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onOpenDirectory: (folderId: Long, path: String) -> Unit,
    onOpenSettings: () -> Unit = {},
) {
    val context = LocalContext.current
    val incognitoHudText = stringResource(R.string.player_hud_incognito_playback)
    val timerFinishedHudText = stringResource(R.string.player_hud_timer_finished)
    val timerEndOfCurrentHudText = stringResource(R.string.player_hud_timer_end_of_current)
    val abLoopHudText = stringResource(R.string.player_hud_ab_loop)
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val haptic = LocalHapticFeedback.current
    val settingsRepository = LocalAppSettingsRepository.current
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    // LocalDensity.fontScale 已叠加系统字体缩放、应用字体倍率与 TV 倍率；
    // 字幕分数尺寸直接跟随该组合倍率，保证低视力用户同时受益于系统与应用字体设置。
    val captionFontScale = LocalDensity.current.fontScale
    val subtitleStyle = remember(
        settings.subtitleSize,
        settings.subtitlePosition,
        settings.subtitleBackground,
        settings.subtitleTextColor,
        captionFontScale,
    ) {
        val resolved = SubtitleStylePolicy.resolve(
            settings.subtitleSize,
            settings.subtitleBackground,
            settings.subtitleTextColor,
            settings.subtitlePosition,
        )
        resolved.copy(
            fractionalTextSize = (resolved.fractionalTextSize * captionFontScale)
                .coerceIn(0.5f, 2.2f),
        )
    }
    val subtitleStore = remember(context) { SubtitleAssociationStore(context) }
    val lyricsStore = remember(context) { LyricsAssociationStore(context) }
    val updateManager = LocalUpdateManager.current
    DisposableEffect(updateManager) {
        updateManager?.setPlaybackScreenActive(true)
        onDispose { updateManager?.setPlaybackScreenActive(false) }
    }
    val engine = LocalPlaybackEngine.current
    val player = engine.player
    val item = state.item ?: return
    val itemId = item.id
    DisposableEffect(engine) {
        engine.acquireScreenProgressObserver()
        onDispose { engine.releaseScreenProgressObserver() }
    }
    val persistProgress: (Long, Long) -> Unit = remember(viewModel, player, settingsRepository, itemId) {
        { position: Long, duration: Long ->
            if (IncognitoPolicy.shouldPersistProgress(settingsRepository.settings.value.incognitoPlayback)) {
                val sourceItemId = player.currentMediaItem?.mediaId?.toLongOrNull() ?: itemId
                viewModel.recordPositionForItem(sourceItemId, position, duration)
            }
        }
    }
    val incognitoActive = IncognitoPolicy.shouldShowIndicator(settings.incognitoPlayback)
    val trackUiState = rememberPlayerTrackUiState(player, item.id)
    val isVideo = item.mediaType == MediaType.VIDEO
    val isInPip by PipModeState.isInPip.collectAsStateWithLifecycle()
    PlayerOrientationEffects(
        activity = activity,
        orientation = settings.playerOrientation,
        isInPip = isInPip,
    )
    PlayerVideoPipEffects(
        player = player,
        itemId = item.id,
        isVideo = isVideo,
        activity = activity,
        isInPip = isInPip,
    )

    val ui = rememberPlayerScreenState(item, settings, engine)
    val captureScope = rememberCoroutineScope()
    val mediaRepository = LocalMediaRepository.current
    val tagController = remember(mediaRepository, captureScope) {
        mediaRepository?.let { repository ->
            FolderTagController(repository = repository, scope = captureScope, messageSink = {})
        }
    }
    val tagStateFlow = remember(tagController) {
        tagController?.state ?: MutableStateFlow(FolderTagUiState())
    }
    val tagState by tagStateFlow.collectAsStateWithLifecycle()
    LaunchedEffect(item.id) { tagController?.dismiss() }
    val playerViewHolder = remember { PlayerViewHolder() }
    DisposableEffect(playerViewHolder) {
        onDispose { playerViewHolder.playerView = null }
    }
    val itemUi = rememberPlayerItemState(
        itemId = item.id,
        initialSpeed = SpeedScopePolicy.speedForNewMedia(settings.speedScope, settings.rememberedSpeed),
    )
    val sheetStates = rememberPlayerSheetStates()
    val sleepTimer = rememberPlayerSleepTimerState(context)
    val sleepTimerState = sleepTimer.state
    val seekStepMs = settings.doubleTapSeekStepMs
    val showHud: (PlayerHud) -> Unit = remember(ui) {
        showHud@{ newHud: PlayerHud ->
            if (ui.isControlsLocked) return@showHud
            ui.showHud(newHud)
        }
    }
    val screenRecordingAudioDeniedText = stringResource(R.string.player_record_screen_audio_denied)
    val screenRecording = rememberScreenRecordingController(
        context = context,
        onAudioPermissionDenied = {
            showHud(PlayerHud(AppIcons.MicOff, screenRecordingAudioDeniedText))
        },
    )
    val subtitleState = rememberPlayerExternalSubtitle(
        engine = engine,
        player = player,
        subtitleStore = subtitleStore,
        mediaUri = item.uri,
        showHud = showHud,
    )
    val lyricsState = rememberPlayerLyrics(
        store = lyricsStore,
        mediaUri = item.uri,
        showHud = showHud,
    )
    var lastPlayedItemId by remember { mutableStateOf(item.id) }
    var hasPreparedOnce by remember { mutableStateOf(false) }
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnOpenDirectory by rememberUpdatedState(onOpenDirectory)
    val currentPersistProgress by rememberUpdatedState(persistProgress)
    // 退出清理只发生一次：onBack/系统返回兜底/Activity 真正结束时置位并立即停止；
    // 配置重建与前往设置/目录仅落盘，不停止引擎与服务。
    val sessionExitState = remember { PlayerSessionExitState() }
    val requestExitPlayback: () -> Unit = remember(engine, context) {
        {
            sessionExitState.exitRequested = true
            if (!sessionExitState.cleaned) {
                sessionExitState.cleaned = true
                currentPersistProgress(player.currentPosition, player.duration)
                engine.stopAndClear()
                PlaybackService.stop(context)
            }
            currentOnBack()
        }
    }
    val actions = remember(
        context,
        activity,
        engine,
        player,
        viewModel,
        settingsRepository,
        haptic,
        ui,
        itemUi,
        sleepTimer,
        subtitleState,
        lyricsState,
        persistProgress,
        itemId,
        item.uri,
        isVideo,
        isInPip,
    ) {
        PlayerScreenActions(
            context = context,
            activity = activity,
            engine = engine,
            player = player,
            viewModel = viewModel,
            settingsRepository = settingsRepository,
            haptic = haptic,
            itemUri = item.uri,
            ui = ui,
            itemUi = itemUi,
            sleepTimer = sleepTimer,
            subtitleState = subtitleState,
            lyricsState = lyricsState,
            persistProgress = persistProgress,
            isVideo = isVideo,
            isInPip = isInPip,
            onBack = { requestExitPlayback() },
            onOpenDirectory = { folderId, path -> currentOnOpenDirectory(folderId, path) },
        )
    }

    val hideControlsOnBack = !ui.isControlsLocked &&
        isVideo &&
        ui.controlsVisible &&
        !isInPip &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null
    // 返回键单一优先级分发：锁定先解锁 → 视频控制层可见先收起 → 其余经退出入口停止清理并出栈。
    BackHandler(enabled = true) {
        when {
            ui.isControlsLocked -> {
                val action = PlayerLockPolicy.consumeBackWhenLocked(ui.isControlsLocked)
                if (action == LockBackAction.UNLOCK) actions.unlockControls()
            }

            hideControlsOnBack -> ui.hideControls()
            else -> actions.onBack()
        }
    }

    val onCaptureFrame: () -> Unit = {
        capturePlayerFrame(
            context = context,
            playerView = playerViewHolder.playerView,
            title = item.title,
            ui = ui,
            scope = captureScope,
            showHud = showHud,
        )
    }

    val onSharePlaybackPosition: () -> Unit = {
        sharePlaybackPosition(
            context = context,
            activity = activity,
            item = item,
            positionMs = ui.currentPositionMs,
            durationMs = ui.durationMs,
            showHud = showHud,
        )
    }

    val onShareMediaFile: () -> Unit = {
        shareMediaFile(
            context = context,
            activity = activity,
            item = item,
            showHud = showHud,
        )
    }
    val onOpenMediaExternally: () -> Unit = {
        openMediaExternally(
            context = context,
            activity = activity,
            item = item,
            showHud = showHud,
        )
    }

    rememberScreenRecordingResultEffect(showHud = showHud)
    val onToggleScreenRecording: () -> Unit = {
        if (!screenRecording.isRecording.value) actions.closeSettingsSheet()
        screenRecording.onToggleRecording()
    }

    AccessibilityTouchExplorationEffect(context = context, ui = ui)

    PlayerPipTransitionEffect(
        isInPip = isInPip,
        player = player,
        itemUi = itemUi,
        ui = ui,
    )

    NotificationPermissionEffect(
        context = context,
        isInPip = isInPip,
        playbackStarted = ui.playWhenReady || ui.isPlaying,
    )

    LaunchedEffect(incognitoActive) {
        if (incognitoActive) {
            showHud(PlayerHud(AppIcons.VisibilityOff, incognitoHudText))
        }
    }

    val shouldKeepScreenOn = isVideo && settings.keepScreenOnVideo
    KeepScreenOnAndBrightnessEffect(
        view = view,
        activity = activity,
        shouldKeepScreenOn = shouldKeepScreenOn,
        context = context,
        onBrightnessResolved = { resolved -> ui.applyBrightnessValue(resolved) },
    )

    PlayerEngineEffects(engine = engine, settings = settings, ui = ui)

    LaunchedEffect(item.id) {
        subtitleState.resetForItem(item.id)
        lyricsState.resetForItem()
        PlaybackService.sync(context, item.title)
    }

    LaunchedEffect(item.id, state.playRequestId) {
        val preparedExternally = ui.backgroundPreparedItemId == item.id &&
            ui.backgroundPreparedPlayRequestId == state.playRequestId
        val preparedAndEnded = preparedExternally && ui.backgroundPreparedEnded
        if (preparedExternally) {
            ui.clearBackgroundPrepared()
        }
        if (preparedAndEnded) {
            lastPlayedItemId = item.id
            ui.enterPreparedEndedState(item.durationMs)
            return@LaunchedEffect
        }
        val mediaChanged = lastPlayedItemId != item.id
        lastPlayedItemId = item.id
        val sessionPositionMs = if (!hasPreparedOnce) {
            viewModel.sessionResumePositionMs(item.id)
        } else {
            null
        }
        hasPreparedOnce = true
        val effectiveStartPositionMs = sessionPositionMs?.let { latest ->
            PlaybackResumePolicy.startPositionMs(
                latest,
                item.durationMs,
                settings.resumeRewindSeconds * 1000L,
            )
        } ?: state.startPositionMs
        if (mediaChanged) {
            ui.hideLockOverlay()
        }
        ui.resetPlaybackForItemChange()
        val engineAlreadyPrepared = !preparedExternally && item.id > 0L &&
            player.currentMediaItem?.mediaId == item.id.toString() &&
            player.mediaItemCount > 0 &&
            player.playbackState != androidx.media3.common.Player.STATE_IDLE
        val treatAsPrepared = preparedExternally || engineAlreadyPrepared
        if (treatAsPrepared) {
            val resolvedDurationMs = player.duration.takeIf { it > 0L } ?: item.durationMs
            val engineEnded = engineAlreadyPrepared &&
                player.playbackState == androidx.media3.common.Player.STATE_ENDED
            ui.applyPreparedPlayerState(
                currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L),
                durationMs = resolvedDurationMs,
                ended = engineEnded,
            )
        } else {
            ui.applyStartingPosition(effectiveStartPositionMs, item.durationMs)
        }
        ui.closeAllSheets()
        itemUi.applyManualTrackOverride(false)
        itemUi.resetAbLoopTracking()
        if (preparedExternally) {
            applyTrackLanguagePreferences(
                player = player,
                preferredAudioLanguage = settings.preferredAudioLanguage,
                preferredSubtitleLanguage = settings.preferredSubtitleLanguage,
            )
        } else if (!engineAlreadyPrepared) {
            resetTrackSelection(player)
            applyTrackLanguagePreferences(
                player = player,
                preferredAudioLanguage = settings.preferredAudioLanguage,
                preferredSubtitleLanguage = settings.preferredSubtitleLanguage,
            )
            engine.applyVolumeLevel(ui.volumeLevel)
            engine.prepareAndPlay(
                uri = item.uri,
                startPositionMs = effectiveStartPositionMs,
                speed = PlaybackSpeedPolicy.effectiveSpeed(itemUi.speed, false),
                title = item.title,
                displayTitle = item.title,
                mediaId = item.id,
            )
        }
        subtitleState.restoreForItem(item.id, item.uri)
        lyricsState.restoreForItem(item.id, item.uri)
        ui.applyControlsVisible(!ui.isControlsLocked)
        ui.noteInteraction()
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
        pausePlayback = { player.pause() },
        baseVolumeLevel = ui.volumeLevel,
        applyVolumeLevel = { level -> engine.applyVolumeLevel(level) },
        restoreVolumeLevel = { engine.applyVolumeLevel(ui.volumeLevel) },
        onRemainingText = { sleepTimer.updateRemainingText(it) },
        onTimerFinished = {
            sleepTimer.clear()
            showHud(PlayerHud(AppIcons.Timer, timerFinishedHudText))
        },
    )

    PlayerPlaybackLifecycleEffect(
        player = player,
        lifecycleOwner = lifecycleOwner,
        backgroundPlayback = settings.backgroundPlayback,
        sleepTimerState = sleepTimerState,
        onSleepTimerEndOfCurrent = {
            sleepTimer.clear()
            ui.applyEndedBySleepTimer(true)
            showHud(PlayerHud(AppIcons.Timer, timerEndOfCurrentHudText))
        },
        onRecordPosition = { position, duration -> persistProgress(position, duration) },
        onPlaybackEnded = { actions.handlePlaybackEnded() },
        onPlayerError = { error ->
            persistProgress(player.currentPosition, player.duration)
            ui.showPlaybackError(error)
        },
        onDisposeCleanup = {
            currentPersistProgress(player.currentPosition, player.duration)
            val shouldStop = shouldStopPlaybackOnDispose(
                exitRequested = sessionExitState.exitRequested,
                isChangingConfigurations = activity?.isChangingConfigurations == true,
                isFinishing = activity?.isFinishing == true,
                isDestroyed = activity?.isDestroyed == true,
            )
            if (shouldStop && !sessionExitState.cleaned) {
                sessionExitState.cleaned = true
                engine.stopAndClear()
                PlaybackService.stop(context)
            }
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
            ui.applyPlaybackSnapshot(
                isPlaying = snapshot.isPlaying,
                playWhenReady = snapshot.playWhenReady,
                isBuffering = snapshot.isBuffering,
                durationMs = snapshot.durationMs,
                bufferedPositionMs = snapshot.bufferedPositionMs,
                currentPositionMs = snapshot.currentPositionMs,
            )
            if (settings.abRepeatEnabled &&
                !ui.isDraggingSeek &&
                !ui.isEnded &&
                snapshot.playWhenReady &&
                AbRepeatPolicy.shouldLoop(snapshot.currentPositionMs, itemUi.abRepeatState)
            ) {
                val loopTarget = itemUi.abRepeatState.aMs
                val now = SystemClock.elapsedRealtime()
                if (loopTarget != null && now - itemUi.lastAbLoopSeekAtMs >= AB_LOOP_SEEK_THROTTLE_MS) {
                    itemUi.recordAbLoopSeek(now)
                    player.seekTo(loopTarget)
                    ui.setCurrentPosition(loopTarget)
                    if (!itemUi.abLoopHintShown) {
                        itemUi.markAbLoopHintShown()
                        showHud(PlayerHud(AppIcons.Repeat, abLoopHudText))
                    }
                }
            }
        },
        onPersistProgress = { position, duration -> persistProgress(position, duration) },
    )

    val chromeState = PlayerChromeState(
        isVideo = isVideo,
        isPlaying = ui.isPlaying,
        controlsVisible = ui.controlsVisible,
        isEnded = ui.isEnded,
        hasPlaybackError = ui.playbackErrorCategory != null,
        speedSheetVisible = ui.speedSheetVisible,
        volumeSheetVisible = ui.volumeSheetVisible,
        timerSheetVisible = ui.timerSheetVisible,
        longPressHolding = ui.longPressHolding,
        tracksSheetVisible = ui.tracksSheetVisible,
        brightnessSheetVisible = ui.brightnessSheetVisible,
        queueSheetVisible = ui.queueSheetVisible,
        settingsSheetVisible = ui.settingsSheetVisible,
        isDraggingSeek = ui.isDraggingSeek,
        isVerticalAdjusting = ui.verticalMode != VerticalMode.NONE,
        isLocked = ui.isControlsLocked,
        hasControlFocus = ui.controlsHaveFocus,
    )

    AutoHideControlsEffect(
        chrome = chromeState,
        interactionTick = ui.interactionTick,
        onAutoHide = { ui.hideControls() },
    )

    HudAutoHideEffect(hudVisible = ui.hudVisible, revision = ui.hudRevision) {
        ui.hideHud()
    }

    PlayerSystemBarsEffect(
        activity = activity,
        view = view,
        chrome = chromeState,
        isInPip = isInPip,
    )

    RestoreSystemBarsEffect(activity = activity, view = view)

    PlayerScreenLayout(
        item = item,
        state = state,
        ui = ui,
        itemUi = itemUi,
        sleepTimerState = sleepTimerState,
        sleepTimer = sleepTimer,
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
        hapticsEnabled = settings.hapticsEnabled,
        longPressSpeed = settings.longPressSpeed,
        onPlayerViewAvailable = { view -> playerViewHolder.playerView = view },
        lyricsLines = lyricsState.lines,
        onShowControlsByKey = {
            ui.showControls()
            actions.touchControls()
        },
        persistentChrome = settings.persistentPlayerChrome,
        queueUndo = state.undoQueueRemoval,
        onUndoQueueRemove = { viewModel.undoQueueRemoval() },
        isRecording = screenRecording.isRecording.value,
        onStopRecording = screenRecording.onToggleRecording,
    )

    PlayerSheetsBinding(
        item = item,
        state = state,
        ui = ui,
        itemUi = itemUi,
        sheetStates = sheetStates,
        sleepTimerState = sleepTimerState,
        sleepTimer = sleepTimer,
        trackUiState = trackUiState,
        subtitleState = subtitleState,
        lyricsState = lyricsState,
        settings = settings, actions = actions,
        shuffleEnabled = state.shuffleEnabled, onShuffleToggle = viewModel::toggleShuffle,
        onRemoveQueueIndex = viewModel::removeQueueIndex,
        onUndoQueueRemove = viewModel::undoQueueRemoval,
        isRecording = screenRecording.isRecording.value,
        onToggleScreenRecording = onToggleScreenRecording,
        isCapturing = ui.isCapturing,
        onCaptureFrame = if (isVideo) onCaptureFrame else null,
        onStepFrame = if (isVideo) actions.stepFrame else null,
        onSharePlaybackPosition = onSharePlaybackPosition,
        onShareMediaFile = onShareMediaFile,
        onOpenMediaExternally = onOpenMediaExternally,
        onSpeedScopeChange = settingsRepository::setSpeedScope,
        onOpenTags = if (tagController != null && item.id > 0L) {
            {
                actions.closeSettingsSheet()
                tagController.open(listOf(item.id))
            }
        } else {
            null
        },
        onOpenDirectory = {
            actions.onOpenDirectory(item.folderId, item.parentPath)
        },
        onOpenGlobalSettings = {
            actions.closeSettingsSheet()
            onOpenSettings()
        },
    )
    if (tagState.visible) {
        FolderTagDialog(
            state = tagState,
            onDismiss = { tagController?.dismiss() },
            onToggleTag = { tagId -> tagController?.toggleTag(tagId) },
            onCreateTag = { name, onResult -> tagController?.createTag(name, onResult) },
        )
    }
}

/** 组合内持有的当前 PlayerView 非快照引用，供截图与离开清理使用而不触发重组。 */
private class PlayerViewHolder {
    var playerView: PlayerView? = null
}

/** 播放页退出清理状态：标记用户已请求退出与清理是否已执行，保证停止清理幂等。 */
private class PlayerSessionExitState {
    var exitRequested: Boolean = false
    var cleaned: Boolean = false
}
