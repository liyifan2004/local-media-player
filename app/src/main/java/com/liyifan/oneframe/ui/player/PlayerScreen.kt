/*
[INPUT]: 依赖 android.os.SystemClock、android.view.View；依赖 Compose（Composable、DisposableEffect、LaunchedEffect、getValue、setValue、mutableStateOf、remember、rememberCoroutineScope）、ui.res.stringResource、LocalContext/LocalHapticFeedback/LocalView、lifecycle-runtime-compose、activity.compose.BackHandler、Media3（Player、PlayerView、UnstableApi）与图标（MicOff、Repeat、Timer、VisibilityOff）；依赖 domain（AbRepeatPolicy、IncognitoPolicy、LockBackAction、MediaType、PlaybackSpeedPolicy、PlayerLockPolicy、SpeedScopePolicy、SubtitleStylePolicy）、data.SubtitleAssociationStore、data.LyricsAssociationStore、playback（LocalPlaybackEngine、PlaybackService）、ui.findActivity、ui.settings.LocalAppSettingsRepository、ui.update.LocalUpdateManager；依赖同包 PlayerViewModel、PlayerUiState、PlayerScreenState/rememberPlayerScreenState、PlayerItemState/rememberPlayerItemState、PlayerSheetStates/rememberPlayerSheetStates、PlayerSleepTimerState/rememberPlayerSleepTimerState、PlayerExternalSubtitleController/rememberPlayerExternalSubtitle、PlayerLyricsController/rememberPlayerLyrics、PlayerScreenActions、PlayerScreenEffects（含 shouldStopPlaybackOnDispose）、PlayerScreenLayout、PlayerSheetsBinding、PlayerCapture、PlayerMediaFileActions、PlayerScreenSessionEffects（PlayerOrientationEffects、PlayerVideoPipEffects、AccessibilityTouchExplorationEffect、PlayerPipTransitionEffect、PlayerEngineEffects）、PlayerScreenMediaCallbacks（capturePlayerFrame、sharePlaybackPosition、shareMediaFile、openMediaExternally）、PlayerScreenRecording（rememberScreenRecordingController、rememberScreenRecordingResultEffect）、PipModeState、VerticalMode、AB_LOOP_SEEK_THROTTLE_MS、showPlaybackError、clearPlaybackError
[OUTPUT]: 导出 internal PlayerScreen 可组合函数（PlayerRoute 位于同包 PlayerRoute.kt）
[POS]: ui/player 的播放页编排入口（识别后台已准备/已结束标记避免恢复时重复准备，重新进入时若引擎已结束则直接恢复结束态；仅真正退出播放时才停止清理：onBack 入口与未锁定的系统返回兜底先落盘并 stopAndClear + PlaybackService.stop，配置重建（isChangingConfigurations）与前往设置/目录等页面内导航仅落盘并保留引擎与会话；返回键锁定只解锁、视频控制层可见时先收起、其余情况退出播放页）。PlayerScreen 持有播放会话状态容器、以稳定键 remember 且不读 settings/state 快照的稳定动作集合、屏幕录制控制器（rememberScreenRecordingController）与仅存在于组合内的 PlayerView 引用，并通过 engine.acquireScreenProgressObserver/releaseScreenProgressObserver 声明前台进度观察者以让 PlaybackService 兜底落盘让位；按 settings.subtitleSize/subtitlePosition/subtitleBackground/subtitleTextColor 经 SubtitleStylePolicy.resolve 计算字幕样式（含底部安全距离）并随设置变化重组、驱动通知权限（向 NotificationPermissionEffect 传入 isInPip，PiP 中不显示应用内说明弹窗）、亮屏与系统栏、播放页屏幕方向与 PiP 视频状态（见 PlayerScreenSessionEffects）、PiP 进出、手势与进度副作用（读取 settings 中三个播放手势开关与 hapticsEnabled 触觉开关透传给 PlayerScreenLayout 与 PlayerGestureHost，PlayerScreenActions 读取 settingsRepository.settings.value 使触觉/倍速作用域/无痕开关即时生效）、定时停止倒计时（remainingText 不在 PlayerScreen 组合期读取，交由底部控制栏与设置弹层叶子组件读取）、轨道偏好应用、播放结束自动前进与 A-B 循环节流跳转、切集清理与播放准备（含外挂字幕与外挂歌词一次性恢复；准备前经 clearPlaybackError 清除错误遮罩）、经 showPlaybackError 把 PlaybackException 经 PlaybackErrorPolicy 归类为错误类别与截断详情，组合层按资源映射友好文案显示错误遮罩、防误触锁定的系统返回拦截（锁定返回只解锁）、切集与进入 PiP 自动解锁、「保存当前画面」截图回调、「录制屏幕/停止录制」回调（屏幕录制控制器在麦克风权限被拒时经 showHud 提示仅录制画面，录制结果经 rememberScreenRecordingResultEffect 以 HUD 提示）、「分享播放时间点」回调、「分享文件」回调以及「用其他应用打开」回调（文件动作实现见 PlayerScreenMediaCallbacks），并把状态与回调交给 PlayerScreenLayout 与 PlayerSheetsBinding 渲染（向 PlayerScreenLayout 传入 onShowControlsByKey 回调在 D-pad 按键时显示控制层并刷新交互计时，队列弹层透传 state.shuffleEnabled 与 viewModel::toggleShuffle、从队列移除条目回调 viewModel::removeQueueIndex、撤销移除回调 viewModel::undoQueueRemoval（由 PlayerSheetsBinding 读取 state.undoQueueRemoval）、录屏状态 isRecording 与 onToggleScreenRecording、视频逐帧步进 onStepFrame = actions.stepFrame）；并向 AutoHideControlsEffect 透传 controlsHaveFocus，控制层内持有焦点时不自动隐藏；视觉、手势、动作、外挂字幕、状态容器、会话副作用、媒体回调与弹层绑定拆在同包独立文件。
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
    val subtitleStyle = remember(
        settings.subtitleSize,
        settings.subtitlePosition,
        settings.subtitleBackground,
        settings.subtitleTextColor,
    ) {
        SubtitleStylePolicy.resolve(
            settings.subtitleSize,
            settings.subtitleBackground,
            settings.subtitleTextColor,
            settings.subtitlePosition,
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
    PlayerVideoPipEffects(player = player, itemId = item.id, isVideo = isVideo)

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
    val showHud: (PlayerHud) -> Unit = remember(ui) {
        showHud@{ newHud: PlayerHud ->
            if (ui.isControlsLocked) return@showHud
            ui.hud = newHud
            ui.hudVisible = true
            ui.hudRevision++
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
    BackHandler(enabled = ui.isControlsLocked) {
        val action = PlayerLockPolicy.consumeBackWhenLocked(ui.isControlsLocked)
        if (action == LockBackAction.UNLOCK) actions.unlockControls()
    }
    BackHandler(enabled = hideControlsOnBack) {
        ui.controlsVisible = false
        actions.touchControls()
    }
    // 兜底返回：控制层已隐藏、结束态、错误态或音频页时系统返回始终经退出入口停止清理并出栈，
    // 不再依赖 NavHost 默认出栈，避免子面板关闭后状态竞争留下后台播放的黑屏死状态。
    BackHandler(enabled = !ui.isControlsLocked && !hideControlsOnBack) {
        actions.onBack()
    }

    val onCaptureFrame: () -> Unit = {
        capturePlayerFrame(
            context = context,
            playerView = playerView,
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

    AccessibilityTouchExplorationEffect(context = context, ui = ui)

    PlayerPipTransitionEffect(
        isInPip = isInPip,
        player = player,
        itemUi = itemUi,
        ui = ui,
    )

    NotificationPermissionEffect(context = context, isInPip = isInPip)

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
        onBrightnessResolved = { resolved -> ui.brightnessValue = resolved },
    )

    PlayerEngineEffects(engine = engine, settings = settings, ui = ui)

    LaunchedEffect(item.id) {
        subtitleState.resetForItem()
        lyricsState.resetForItem()
        PlaybackService.sync(context, item.title)
    }

    LaunchedEffect(item.id, state.playRequestId) {
        val preparedExternally = ui.backgroundPreparedItemId == item.id &&
            ui.backgroundPreparedPlayRequestId == state.playRequestId
        val preparedAndEnded = preparedExternally && ui.backgroundPreparedEnded
        if (preparedExternally) {
            ui.backgroundPreparedItemId = null
            ui.backgroundPreparedPlayRequestId = -1
            ui.backgroundPreparedEnded = false
        }
        if (preparedAndEnded) {
            lastPlayedItemId = item.id
            ui.isEnded = true
            ui.isDraggingSeek = false
            ui.verticalMode = VerticalMode.NONE
            ui.hud = null
            ui.hudVisible = false
            ui.currentPositionMs = item.durationMs
            ui.bufferedPositionMs = item.durationMs
            ui.durationMs = item.durationMs
            ui.controlsVisible = !ui.isControlsLocked
            ui.interactionTick++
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
        ui.verticalMode = VerticalMode.NONE
        val engineAlreadyPrepared = !preparedExternally && item.id > 0L &&
            player.currentMediaItem?.mediaId == item.id.toString() &&
            player.mediaItemCount > 0 &&
            player.playbackState != androidx.media3.common.Player.STATE_IDLE
        val treatAsPrepared = preparedExternally || engineAlreadyPrepared
        if (treatAsPrepared) {
            ui.currentPositionMs = player.currentPosition.coerceAtLeast(0L)
            ui.bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L)
            ui.durationMs = player.duration.takeIf { it > 0L } ?: item.durationMs
            if (engineAlreadyPrepared && player.playbackState == androidx.media3.common.Player.STATE_ENDED) {
                ui.isEnded = true
                ui.currentPositionMs = ui.durationMs
                ui.bufferedPositionMs = ui.durationMs
            }
        } else {
            ui.currentPositionMs = effectiveStartPositionMs
            ui.bufferedPositionMs = effectiveStartPositionMs
            ui.durationMs = item.durationMs
        }
        ui.speedSheetVisible = false
        ui.volumeSheetVisible = false
        ui.timerSheetVisible = false
        ui.tracksSheetVisible = false
        ui.brightnessSheetVisible = false
        ui.queueSheetVisible = false
        ui.settingsSheetVisible = false
        itemUi.manualTrackOverride = false
        itemUi.lastAbLoopSeekAtMs = 0L
        itemUi.abLoopHintShown = false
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
        ui.controlsVisible = !ui.isControlsLocked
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
            ui.endedBySleepTimer = true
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
            ui.isPlaying = snapshot.isPlaying
            ui.playWhenReady = snapshot.playWhenReady
            ui.isBuffering = snapshot.isBuffering
            if (snapshot.durationMs > 0L) ui.durationMs = snapshot.durationMs
            ui.bufferedPositionMs = snapshot.bufferedPositionMs
            if (!ui.isDraggingSeek) {
                ui.currentPositionMs = snapshot.currentPositionMs
            }
            if (settings.abRepeatEnabled &&
                !ui.isDraggingSeek &&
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
                        showHud(PlayerHud(AppIcons.Repeat, abLoopHudText))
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
        hasPlaybackError = ui.playbackErrorCategory != null,
        isDraggingSeek = ui.isDraggingSeek,
        isVerticalAdjusting = ui.verticalMode != VerticalMode.NONE,
        isVideo = isVideo,
        onAutoHide = { ui.controlsVisible = false },
        tracksSheetVisible = ui.tracksSheetVisible,
        brightnessSheetVisible = ui.brightnessSheetVisible,
        queueSheetVisible = ui.queueSheetVisible,
        settingsSheetVisible = ui.settingsSheetVisible,
        isLocked = ui.isControlsLocked,
        hasControlFocus = ui.controlsHaveFocus,
    )

    HudAutoHideEffect(hudVisible = ui.hudVisible, revision = ui.hudRevision) {
        ui.hudVisible = false
    }

    PlayerSystemBarsEffect(
        activity = activity,
        view = view,
        isVideo = isVideo,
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
        onPlayerViewAvailable = { view -> playerView = view },
        lyricsLines = lyricsState.lines,
        onShowControlsByKey = {
            ui.controlsVisible = true
            actions.touchControls()
        },
        persistentChrome = settings.persistentPlayerChrome,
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
        onToggleScreenRecording = screenRecording.onToggleRecording,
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

/** 播放页退出清理状态：标记用户已请求退出与清理是否已执行，保证停止清理幂等。 */
private class PlayerSessionExitState {
    var exitRequested: Boolean = false
    var cleaned: Boolean = false
}
