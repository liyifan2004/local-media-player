/*
[INPUT]: 依赖 android.content.Context、android.view.accessibility.AccessibilityManager、Compose animation（AnimatedVisibility/fadeIn/fadeOut/tween）、foundation（background/focusable/layout）、Material3（SnackbarHostState/SnackbarDuration/SnackbarResult）、runtime（Composable/DisposableEffect/LaunchedEffect/SideEffect/State/key/mutableFloatStateOf/mutableStateOf/remember/rememberSaveable/rememberUpdatedState）、ui（Alignment/Modifier/Color/LocalContext/LocalResources/LocalDensity/LocalLayoutDirection/LocalFocusManager/HapticFeedback）、ui.focus（FocusRequester/focusRequester/onFocusChanged）、ui.input（key/pointer）、ui.semantics（clearAndSetSemantics/invisibleToUser/paneTitle/semantics）、lifecycle（Lifecycle/LifecycleEventObserver/LocalLifecycleOwner）、Media3 Player、R.string.player_*、data（AppSettingsRepository/MediaItemEntity）、domain（InteractionTiming/LrcLine/ResolvedSubtitleStyle/ScreenLayoutPolicy/SleepTimerState/VolumeGainPolicy）、ui.components（AppSnackbarHost/appTopSafeInsets/rememberAppWindowSize/rememberTelevisionDevice/rememberTelevisionOrKeyboardInput/rememberTelevisionOverscanVertical）、ui.theme（AppPlayerLayout/MediaOverlayTokens/MotionDuration/MotionEasing/Spacing/appColors）、kotlinx.coroutines（Dispatchers/delay/withContext）与同包组件（PlayerPlaybackPolicies、PlayerKeyboardShortcuts、PlayerFoldLayout、PlayerGestureHost、PlayerOverlays、PlayerVideoSurfaceLayer、PlayerPersistentChrome、PlayerOverlayLayers、PlayerScreenControlLayers、PlayerScreenAudioLayer、PlayerScreenKeyboardActions）
[OUTPUT]: 导出 internal PlayerScreenLayout 可组合函数（入参保持不变）与 internal GestureHintItem/gestureHintItems 纯规则
[POS]: ui/player 的播放页编排层。读取窗口尺寸与折叠姿态，维护焦点目标、弹层触发焦点归还、手势提示、截图与队列撤销 Snackbar 分流和硬件键盘快捷键路由，并组装视频表面、手势层、音频层、控制层、常驻标题与浮层宿主；视觉实现下沉到同包各层文件。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.InteractionTiming
import com.liyifan.oneframe.domain.LrcLine
import com.liyifan.oneframe.domain.ResolvedSubtitleStyle
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.appTopSafeInsets
import com.liyifan.oneframe.ui.components.rememberAppWindowSize
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
import com.liyifan.oneframe.ui.theme.AppPlayerLayout
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal enum class GestureHintItem {
    DOUBLE_TAP,
    HORIZONTAL_SEEK,
    VERTICAL_VIDEO,
    VERTICAL_AUDIO,
    LONG_PRESS_SPEED,
}

/** 按已开启的播放手势开关与媒体类型拼接首次手势提示项顺序；纵向亮度/音量始终可用。 */
internal fun gestureHintItems(
    isVideo: Boolean,
    gestureHorizontalSeekEnabled: Boolean,
    gestureDoubleTapSeekEnabled: Boolean,
    gestureLongPressSpeedEnabled: Boolean,
): List<GestureHintItem> = buildList {
    if (gestureDoubleTapSeekEnabled) add(GestureHintItem.DOUBLE_TAP)
    if (gestureHorizontalSeekEnabled) add(GestureHintItem.HORIZONTAL_SEEK)
    add(if (isVideo) GestureHintItem.VERTICAL_VIDEO else GestureHintItem.VERTICAL_AUDIO)
    if (gestureLongPressSpeedEnabled) add(GestureHintItem.LONG_PRESS_SPEED)
}

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun PlayerScreenLayout(
    item: MediaItemEntity,
    state: PlayerUiState,
    ui: PlayerScreenState,
    itemUi: PlayerItemState,
    sleepTimerState: SleepTimerState,
    sleepTimerRemainingTextState: State<String?>,
    snackbarHostState: SnackbarHostState,
    actions: PlayerScreenActions,
    player: Player,
    subtitleStyle: ResolvedSubtitleStyle,
    isVideo: Boolean,
    backHideControlsProgress: () -> Float = { 0f },
    isInPip: Boolean,
    shouldKeepScreenOn: Boolean,
    incognitoActive: Boolean,
    haptic: HapticFeedback,
    seekStepMs: Long,
    settingsRepository: AppSettingsRepository,
    gestureHorizontalSeekEnabled: Boolean = true,
    gestureDoubleTapSeekEnabled: Boolean = true,
    gestureLongPressSpeedEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    longPressSpeed: Float = com.liyifan.oneframe.domain.PlaybackSpeedPolicy.LONG_PRESS_SPEED,
    onPlayerViewAvailable: (PlayerView?) -> Unit = {},
    onShowControlsByKey: () -> Unit = {},
    lyricsLines: List<LrcLine> = emptyList(),
    persistentChrome: Boolean = false,
    queueUndo: QueueUndo? = null,
    onUndoQueueRemove: (() -> Unit)? = null,
    isRecording: Boolean = false,
    onStopRecording: (() -> Unit)? = null,
    videoAspectRatio: Float? = null,
    abRepeatEnabled: Boolean = false,
    liveAnnouncement: String = "",
    liveAnnouncementRevision: Int = 0,
    captureResult: CaptureResult.Success? = null,
    onShareCapture: (() -> Unit)? = null,
    onDismissCaptureResult: () -> Unit = {},
    onReenterExternalUrl: (() -> Unit)? = null,
    onRemoveCurrentMedia: (() -> Unit)? = null,
    mediaRemovalState: PlayerMediaRemovalState = PlayerMediaRemovalState(),
    onClearMediaRemovalFailure: () -> Unit = {},
    tagDialogVisible: Boolean = false,
    tagDialogReturnFocusRequester: FocusRequester? = null,
    recordingDialogReturnFocusRequester: FocusRequester? = null,
) {
    val subtitleSafeArea = remember { SubtitleSafeAreaController() }
    val focusManager = LocalFocusManager.current
    val rootFocusRequester = remember { FocusRequester() }
    var rootHasFocus by remember { mutableStateOf(false) }
    val bottomControlsHeight = remember { BottomControlsHeightHolder() }
    var tabletopCenterControlsFit by remember { mutableStateOf(true) }
    var tabletopCenterControlsCompact by remember { mutableStateOf(false) }
    val screenDensity = LocalDensity.current
    var initialPlayFocusRequested by rememberSaveable { mutableStateOf(false) }
    val videoPlayPauseFocusTarget = remember(recordingDialogReturnFocusRequester) {
        FocusRequestTarget(recordingDialogReturnFocusRequester ?: FocusRequester())
    }
    val audioPlayPauseFocusTarget = remember(recordingDialogReturnFocusRequester) {
        FocusRequestTarget(recordingDialogReturnFocusRequester ?: FocusRequester())
    }
    val settingsTriggerFocusTarget = remember { FocusRequestTarget() }
    val speedTriggerFocusTarget = remember { FocusRequestTarget() }
    val volumeTriggerFocusTarget = remember { FocusRequestTarget() }
    val timerTriggerFocusTarget = remember { FocusRequestTarget() }
    val abTriggerFocusTarget = remember { FocusRequestTarget() }
    val removeMediaDialogReturnFocus = remember { FocusRequester() }
    val reenterExternalUrlFocusRequester = LocalReenterExternalUrlTriggerFocusRequester.current
    val keyboardOrTelevisionInput = rememberTelevisionOrKeyboardInput()
    val televisionUi = rememberTelevisionDevice()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    val layoutDirection = LocalLayoutDirection.current
    val appContext = LocalContext.current
    val touchExplorationActive = remember(ui.touchExplorationEnabled, appContext) {
        val manager = appContext.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        ui.touchExplorationEnabled || manager?.isTouchExplorationEnabled == true
    }
    val gestureHintAllowed = isPlayerGestureHintAllowed(
        keyboardOrTelevisionInput = keyboardOrTelevisionInput,
        touchExplorationEnabled = touchExplorationActive,
        gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
        gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
        gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
    )
    var gestureHintVisible by remember { mutableStateOf(false) }
    var showRemoveCurrentMediaDialog by rememberSaveable(item.id, item.uri) {
        mutableStateOf(false)
    }
    // 在途移除与失败结果由 ViewModel 持有：旋转重建后继续显示进行中且不会重复发起请求。
    val removingCurrentMedia = mediaRemovalState.removingMediaId == item.id
    val removeCurrentMediaFailed = mediaRemovalState.failedMediaId == item.id && !removingCurrentMedia
    val isInternalMedia = item.id > 0L && !isExternalMediaId(item.id)
    LaunchedEffect(ui.playbackErrorCategory) {
        if (ui.playbackErrorCategory == null) {
            showRemoveCurrentMediaDialog = false
        }
    }
    val canRevealControlsByKey = !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null &&
        !isInPip
    val canHandlePlayerKeyboardShortcuts = keyboardOrTelevisionInput && canRevealControlsByKey
    val lastNonZeroVolume = remember { mutableFloatStateOf(VolumeGainPolicy.DEFAULT_LEVEL) }
    val canHandleRemoteMediaKeys = !ui.isControlsLocked &&
        ui.playbackErrorCategory == null &&
        !isInPip
    val anySheetVisible = ui.speedSheetVisible ||
        ui.volumeSheetVisible ||
        ui.timerSheetVisible ||
        ui.tracksSheetVisible ||
        ui.brightnessSheetVisible ||
        ui.queueSheetVisible ||
        ui.settingsSheetVisible
    // 底部弹层与标签弹层共享同一模态可见状态：统一驱动自动隐藏、系统栏、Snackbar、字幕安全区、HUD 与表面重建。
    val modalVisible = anySheetVisible || tagDialogVisible
    val surfaceHost = remember { PlayerSurfaceHost() }
    val centerPlayFocusTarget = if (isVideo) videoPlayPauseFocusTarget else audioPlayPauseFocusTarget
    val currentOnShowControlsByKey by rememberUpdatedState(onShowControlsByKey)
    val revealControlsWithFocus: () -> Unit = {
        currentOnShowControlsByKey()
    }
    LaunchedEffect(canRevealControlsByKey, ui.controlsVisible) {
        if (canRevealControlsByKey && !ui.controlsVisible) {
            requestFocusWithRetry(
                focusRequester = rootFocusRequester,
                isFocused = { rootHasFocus },
                tag = "PlayerScreenLayoutRoot",
                focusManager = focusManager,
            )
        }
    }
    val windowSize = rememberAppWindowSize()
    val isLandscape = windowSize.isLandscape
    val foldPosture = rememberPlayerFoldPosture()
    val tabletopControlsPlacement: (Float) -> TabletopCenterControlsPlacement = { measuredBottomBarHeightDp ->
        resolveTabletopCenterControlsPlacement(
            bottomPaneHeightDp = foldPosture.bottomPaneHeight.value,
            measuredBottomBarHeightDp = measuredBottomBarHeightDp,
            fallbackBottomBarHeightDp = AppPlayerLayout.bottomReserved.value,
            controlsHeightDp = AppPlayerLayout.primaryButtonSize.value,
            minGapDp = Spacing.s8.value,
            compactControlsHeightDp = AppPlayerLayout.compactCenterPrimaryButtonSize.value,
        )
    }
    SideEffect {
        val placement = if (!foldPosture.isTabletop || bottomControlsHeight.heightPx <= 0) {
            null
        } else {
            val density = screenDensity.density
            val measuredHeightDp = if (density > 0f) bottomControlsHeight.heightPx / density else 0f
            tabletopControlsPlacement(measuredHeightDp)
        }
        val fit = placement?.visible ?: true
        val compact = placement?.compact ?: false
        if (tabletopCenterControlsFit != fit) {
            tabletopCenterControlsFit = fit
        }
        if (tabletopCenterControlsCompact != compact) {
            tabletopCenterControlsCompact = compact
        }
    }
    val artworkSizeDp = ScreenLayoutPolicy.audioArtworkSizeDp(
        windowSize.widthDp,
        windowSize.heightDp,
    )
    val chromeAvailable = !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null &&
        !isInPip
    val controlsShown = chromeAvailable && (!isVideo || ui.controlsVisible)
    val videoControlsVisible = controlsShown
    // 返回手势进度只在绘制阶段读取，不触发整页重组。
    val controlsGestureModifier = Modifier.graphicsLayer {
        alpha = 1f - backHideControlsProgress().coerceIn(0f, 1f)
    }
    val terminalOverlayActive = !ui.isControlsLocked &&
        (ui.playbackErrorCategory != null || ui.isEnded)
    val controlsFocusModifier = Modifier.onFocusChanged { focusState ->
        ui.applyControlsHaveFocus(focusState.hasFocus)
    }
    LaunchedEffect(controlsShown) {
        if (!controlsShown) {
            ui.applyControlsHaveFocus(false)
        }
    }
    // 页面恢复（从设置等页面返回、重新组合）时递增代际，触发主播放键焦点重新落到可见控制。
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeFocusGeneration by remember { mutableStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        var initialResumeConsumed = initialPlayFocusRequested
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (initialResumeConsumed) {
                    resumeFocusGeneration++
                } else {
                    initialResumeConsumed = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val primaryFocusTracker = remember { PlayerPrimaryFocusTracker() }
    val requestPrimaryPlayFocus: suspend (String) -> Boolean = { tag ->
        val focused = requestFocusWithRetry(centerPlayFocusTarget, tag, focusManager)
        if (focused) ui.applyControlsHaveFocus(true)
        focused
    }
    // TV/键盘主播放键焦点：首次进入一次；遮罩关闭、控制层唤出、切集与页面恢复时重新聚焦可见控制。
    LaunchedEffect(
        keyboardOrTelevisionInput,
        controlsShown,
        modalVisible,
        terminalOverlayActive,
        item.id,
        resumeFocusGeneration,
        isVideo,
    ) {
        val reason = primaryFocusTracker.decide(
            keyboardOrTelevisionInput = keyboardOrTelevisionInput,
            controlsShown = controlsShown,
            anySheetVisible = modalVisible,
            overlayActive = terminalOverlayActive,
            itemId = item.id,
            resumeGeneration = resumeFocusGeneration,
            initialPreviouslyRequested = initialPlayFocusRequested,
        ) ?: return@LaunchedEffect
        if (!initialPlayFocusRequested) initialPlayFocusRequested = true
        requestPrimaryPlayFocus(
            if (isVideo) {
                "PlayerScreenLayoutVideoPrimary-${reason.name}"
            } else {
                "PlayerScreenLayoutAudioPrimary-${reason.name}"
            },
        )
    }
    // 触摸探索（TalkBack）开启时自动显示控制层，保证隐藏态也有可见操作入口。
    LaunchedEffect(ui.touchExplorationEnabled, canRevealControlsByKey, ui.controlsVisible) {
        if (ui.touchExplorationEnabled && canRevealControlsByKey && !ui.controlsVisible) {
            currentOnShowControlsByKey()
        }
    }
    // 仅当弹层实际从可见关闭时归还对应弹层触发焦点；触屏关闭同样消费，避免残留。
    var hadOpenSheet by remember { mutableStateOf(false) }
    var lastOpenSheet by remember { mutableStateOf<PlayerSheet?>(null) }
    var lastFocusItemId by remember { mutableStateOf(item.id) }
    val currentIsVideo by rememberUpdatedState(isVideo)
    LaunchedEffect(item.id, modalVisible, ui.activeSheet, keyboardOrTelevisionInput) {
        if (item.id != lastFocusItemId) {
            lastFocusItemId = item.id
            hadOpenSheet = false
            lastOpenSheet = null
            ui.clearSheetTriggerFocus()
            return@LaunchedEffect
        }
        // 标签弹层与设置弹层共享同一次焦点归还流程：标签弹层打开期间不得提前把焦点抢回主窗口。
        if (modalVisible) {
            hadOpenSheet = true
            ui.activeSheet?.let { lastOpenSheet = it }
            return@LaunchedEffect
        }
        if (!hadOpenSheet) {
            lastOpenSheet = null
            return@LaunchedEffect
        }
        hadOpenSheet = false
        val closedSheet = lastOpenSheet
        lastOpenSheet = null
        val triggerTarget = ui.consumeSheetTriggerFocus(closedSheet)
        if (!keyboardOrTelevisionInput) return@LaunchedEffect
        delay(InteractionTiming.SheetFocusReturnDelayMs)
        val focusedTrigger = triggerTarget != null &&
            requestFocusWithRetry(triggerTarget, "PlayerScreenLayoutTriggerFocus", focusManager)
        if (!focusedTrigger) {
            val videoMode = currentIsVideo
            requestFocusWithRetry(
                if (videoMode) videoPlayPauseFocusTarget else audioPlayPauseFocusTarget,
                if (videoMode) "PlayerScreenLayoutVideoPlay" else "PlayerScreenLayoutAudioPlay",
                focusManager,
            )
        }
    }
    // 所有弹层关闭后重建视频表面：ModalBottomSheet 独立 Dialog 销毁后 SurfaceView 偶发不上屏，
    // 表现为黑屏但音频继续；解绑并立即重绑同一 Player 不改变播放位置与播放状态。
    LaunchedEffect(isVideo, modalVisible, player) {
        if (surfaceHost.hadVisibleSheet && !modalVisible) {
            val playerView = surfaceHost.playerView
            if (playerView != null && playerView.player === player) {
                playerView.player = null
                playerView.player = player
            }
        }
        surfaceHost.hadVisibleSheet = modalVisible
    }
    val centerControlsVisible = videoControlsVisible &&
        !ui.isDraggingSeek &&
        !modalVisible &&
        ui.verticalMode == VerticalMode.NONE &&
        !ui.longPressHolding
    val context = LocalContext.current
    val resources = LocalResources.current
    val seekPreview = rememberSeekFramePreview(
        context = context,
        uri = item.uri,
        positionMs = { ui.displayedPositionMs() },
        active = ui.isDraggingSeek && isVideo,
        durationMs = ui.durationMs.takeIf { it > 0L } ?: item.durationMs,
        enabled = isVideo,
    )
    val timerEndOfCurrentLabel = stringResource(R.string.player_timer_end_of_current_short)
    val mutedHudLabel = stringResource(R.string.player_hud_muted)
    val showControlsLabel = stringResource(R.string.player_show_controls)
    val gestureHintSeparator = stringResource(R.string.player_gesture_hint_separator)
    val gestureHintDoubleTap = stringResource(R.string.player_gesture_hint_double_tap)
    val gestureHintHorizontalSeek = stringResource(R.string.player_gesture_hint_horizontal_seek)
    val gestureHintVerticalVideo = stringResource(R.string.player_gesture_hint_vertical_video)
    val gestureHintVerticalAudio = stringResource(R.string.player_gesture_hint_vertical_audio)
    val gestureHintLongPress = stringResource(R.string.player_gesture_hint_long_press)
    val gestureHintItemTexts = gestureHintItems(
        isVideo = isVideo,
        gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
        gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
        gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
    ).map { item ->
        when (item) {
            GestureHintItem.DOUBLE_TAP -> gestureHintDoubleTap
            GestureHintItem.HORIZONTAL_SEEK -> gestureHintHorizontalSeek
            GestureHintItem.VERTICAL_VIDEO -> gestureHintVerticalVideo
            GestureHintItem.VERTICAL_AUDIO -> gestureHintVerticalAudio
            GestureHintItem.LONG_PRESS_SPEED -> gestureHintLongPress
        }
    }
    val gestureHintText = gestureHintItemTexts.joinToString(gestureHintSeparator)
    val showGestureHint = gestureHintVisible &&
        gestureHintAllowed &&
        !isInPip &&
        !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null
    val gestureHintSlot: (@Composable () -> Unit)? = if (showGestureHint) {
        {
            GestureHintBanner(
                text = gestureHintText,
                items = gestureHintItemTexts,
                onDismiss = { gestureHintVisible = false },
            )
        }
    } else {
        null
    }
    val untitledMediaLabel = stringResource(R.string.player_untitled_media)
    val paneTitleText = stringResource(
        R.string.player_now_playing_format,
        resolvePlayerMediaTitle(item.title, item.fileName, untitledMediaLabel),
    )
    val videoControlBackground = Color.Transparent
    val baseContentIsolated = terminalOverlayActive || ui.isControlsLocked
    val incognitoBadgeVisible = incognitoActive &&
        !isInPip &&
        !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null
    val persistentTitleVisible = isVideo &&
        persistentChrome &&
        !isInPip &&
        !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null &&
        !ui.controlsVisible
    val badgePlacement = incognitoBadgePlacement(
        controlsShown = controlsShown,
        persistentTitleVisible = persistentTitleVisible,
    )
    LaunchedEffect(
        isVideo,
        item.id,
        gestureHintAllowed,
        ui.playbackErrorCategory,
    ) {
        if (ui.playbackErrorCategory == null) {
            val alreadyShown = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.getSharedPreferences(GESTURE_HINT_PREFERENCES_NAME, 0)
                        .getBoolean(GESTURE_HINT_PREF_KEY, false)
                }.getOrDefault(false)
            }
            if (shouldShowGestureHint(
                    alreadyShown = alreadyShown,
                    keyboardOrTelevisionInput = keyboardOrTelevisionInput,
                    touchExplorationEnabled = touchExplorationActive,
                    gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
                    gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
                    gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
                )
            ) {
                gestureHintVisible = true
                withContext(Dispatchers.IO) {
                    runCatching {
                        appContext.getSharedPreferences(GESTURE_HINT_PREFERENCES_NAME, 0)
                            .edit()
                            .putBoolean(GESTURE_HINT_PREF_KEY, true)
                            .apply()
                    }
                }
            }
        }
    }
    LaunchedEffect(gestureHintVisible) {
        if (gestureHintVisible) {
            delay(InteractionTiming.GestureHintDurationMs)
            gestureHintVisible = false
        }
    }
    val queueRemovedMessage = if (queueUndo != null) {
        stringResource(R.string.player_queue_removed_format, queueUndo.item.title)
    } else {
        null
    }
    val undoActionLabel = stringResource(R.string.player_queue_undo_action)
    val captureShareActionLabel = stringResource(R.string.player_capture_share_action)
    val currentOnUndoQueueRemove by rememberUpdatedState(onUndoQueueRemove)
    val currentOnShareCapture by rememberUpdatedState(onShareCapture)
    val currentOnDismissCaptureResult by rememberUpdatedState(onDismissCaptureResult)
    var handledQueueUndo by remember { mutableStateOf<QueueUndo?>(null) }
    LaunchedEffect(captureResult) {
        val capture = captureResult ?: return@LaunchedEffect
        // 截图结果优先：抢占正在展示的队列撤销 Snackbar 并保证分享动作可被消费。
        snackbarHostState.currentSnackbarData?.dismiss()
        val shareable = capture.shareUri != null && currentOnShareCapture != null
        val result = snackbarHostState.showSnackbar(
            message = capture.message,
            actionLabel = if (shareable) captureShareActionLabel else null,
            duration = if (shareable) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        if (shareable && result == SnackbarResult.ActionPerformed) {
            currentOnShareCapture?.invoke()
        }
        currentOnDismissCaptureResult()
    }
    LaunchedEffect(queueUndo, captureResult) {
        val undo = queueUndo ?: return@LaunchedEffect
        val decision = decidePlayerSnackbar(
            hasPendingCapture = captureResult != null,
            pendingQueueUndoKey = undo,
            handledQueueUndoKey = handledQueueUndo,
        )
        if (decision != PlayerSnackbarDecision.SHOW_QUEUE_UNDO) return@LaunchedEffect
        val message = queueRemovedMessage ?: return@LaunchedEffect
        handledQueueUndo = undo
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = undoActionLabel,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) {
            currentOnUndoQueueRemove?.invoke()
        }
    }

    val centerControlsContent: @Composable (Color, Color, Boolean) -> Unit = playerCenterControlsContent(
        ui = ui,
        state = state,
        actions = actions,
        player = player,
        seekStepMs = seekStepMs,
        focusModifier = controlsFocusModifier,
        primaryButtonModifier = audioPlayPauseFocusTarget.modifier(),
    )
    val bottomControlsContent: @Composable (Modifier, Boolean) -> Unit = playerBottomControlsContent(
        ui = ui,
        actions = actions,
        player = player,
        itemUi = itemUi,
        sleepTimerState = sleepTimerState,
        sleepTimerRemainingTextState = sleepTimerRemainingTextState,
        timerEndOfCurrentLabel = timerEndOfCurrentLabel,
        seekPreview = seekPreview,
        hapticsEnabled = hapticsEnabled,
        abRepeatEnabled = abRepeatEnabled,
        seekStepMs = seekStepMs,
        centerPlayFocusTarget = centerPlayFocusTarget,
        speedTriggerFocusTarget = speedTriggerFocusTarget,
        volumeTriggerFocusTarget = volumeTriggerFocusTarget,
        timerTriggerFocusTarget = timerTriggerFocusTarget,
        abTriggerFocusTarget = abTriggerFocusTarget,
    )

    val handlePlayerKeyboardShortcut: (PlayerKeyboardShortcut) -> Unit = { shortcut ->
        performPlayerKeyboardShortcut(
            shortcut = shortcut,
            ui = ui,
            actions = actions,
            player = player,
            resources = resources,
            seekStepMs = seekStepMs,
            isLandscape = isLandscape,
            mutedHudLabel = mutedHudLabel,
            lastNonZeroVolume = lastNonZeroVolume,
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isVideo) Color.Black else appColors.background)
            .semantics { paneTitle = paneTitleText }
            .onPreviewKeyEvent { event ->
                val keyboardShortcut = if (
                    event.type == KeyEventType.KeyDown &&
                    canHandlePlayerKeyboardShortcuts &&
                    !modalVisible
                ) {
                    resolvePlayerKeyboardShortcut(
                        key = event.key,
                        isShiftPressed = event.isShiftPressed,
                        isCtrlPressed = event.isCtrlPressed,
                        isAltPressed = event.isAltPressed,
                        isMetaPressed = event.isMetaPressed,
                    )
                } else {
                    null
                }
                when {
                    canHandleRemoteMediaKeys &&
                        event.type == KeyEventType.KeyDown &&
                        event.key.isRemoteMediaKey() -> {
                        when (event.key) {
                            Key.MediaPlayPause -> {
                                actions.togglePlayPause()
                                onShowControlsByKey()
                            }
                            Key.MediaPlay -> {
                                if (ui.isEnded ||
                                    player.playbackState == Player.STATE_ENDED ||
                                    !player.playWhenReady
                                ) {
                                    actions.togglePlayPause()
                                }
                                onShowControlsByKey()
                            }
                            Key.MediaPause -> {
                                if (player.playWhenReady) actions.togglePlayPause()
                                onShowControlsByKey()
                            }
                            Key.MediaNext -> {
                                if (state.hasNext) actions.goNext()
                                onShowControlsByKey()
                            }
                            Key.MediaPrevious -> {
                                if (state.hasPrevious) actions.goPrevious()
                                onShowControlsByKey()
                            }
                            Key.MediaFastForward -> {
                                actions.seekTo(player.currentPosition + seekStepMs, seekStepMs)
                                onShowControlsByKey()
                            }
                            Key.MediaRewind -> {
                                actions.seekTo(player.currentPosition - seekStepMs, -seekStepMs)
                                onShowControlsByKey()
                            }
                            Key.Info, Key.Menu -> {
                                if (ui.controlsVisible) {
                                    actions.openSettingsSheet()
                                } else {
                                    onShowControlsByKey()
                                }
                            }
                            else -> Unit
                        }
                        true
                    }
                    canHandleRemoteMediaKeys &&
                        event.type == KeyEventType.KeyUp &&
                        event.key.isRemoteMediaKey() -> true
                    event.type == KeyEventType.KeyDown &&
                        canRevealControlsByKey &&
                        !ui.controlsVisible &&
                        (event.key == Key.DirectionLeft || event.key == Key.DirectionRight) -> {
                        val delta = hiddenControlsSeekDeltaMs(
                            isDirectionLeft = event.key == Key.DirectionLeft,
                            isRtl = layoutDirection == LayoutDirection.Rtl,
                            seekStepMs = seekStepMs,
                        ) ?: 0L
                        actions.seekTo(player.currentPosition + delta, delta)
                        revealControlsWithFocus()
                        true
                    }
                    event.type == KeyEventType.KeyDown &&
                        canHandlePlayerKeyboardShortcuts &&
                        !modalVisible &&
                        !televisionUi &&
                        !ui.controlsVisible &&
                        keyboardShortcut != null &&
                        shouldPreemptControlReveal(
                            shortcut = keyboardShortcut,
                            key = event.key,
                            controlsVisible = ui.controlsVisible,
                            isTelevision = televisionUi,
                        ) &&
                        shouldHandlePlayerKeyboardShortcut(
                            shortcut = keyboardShortcut,
                            rootHasFocus = rootHasFocus,
                            controlsVisible = ui.controlsVisible,
                            isVideo = isVideo,
                        ) -> {
                        handlePlayerKeyboardShortcut(keyboardShortcut)
                        true
                    }
                    event.type == KeyEventType.KeyDown &&
                        canRevealControlsByKey &&
                        !ui.controlsVisible &&
                        isControlRevealKey(event.key) -> {
                        revealControlsWithFocus()
                        true
                    }
                    event.type == KeyEventType.KeyDown &&
                        canRevealControlsByKey &&
                        ui.controlsVisible &&
                        rootHasFocus &&
                        event.key.isConfirmKey() -> {
                        actions.togglePlayPause()
                        actions.touchControls()
                        true
                    }
                    event.type == KeyEventType.KeyDown &&
                        canHandlePlayerKeyboardShortcuts &&
                        !modalVisible &&
                        keyboardShortcut != null &&
                        shouldHandlePlayerKeyboardShortcut(
                            shortcut = keyboardShortcut,
                            rootHasFocus = rootHasFocus,
                            controlsVisible = ui.controlsVisible,
                            isVideo = isVideo,
                        ) -> {
                        handlePlayerKeyboardShortcut(keyboardShortcut)
                        true
                    }
                    else -> false
                }
            }
            .focusRequester(rootFocusRequester)
            .onFocusChanged { focusState -> rootHasFocus = focusState.isFocused }
            .focusable(
                interactionSource = remember { MutableInteractionSource() },
                enabled = isPlayerRootFocusable(terminalOverlayActive),
            ),
    ) box@{
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (baseContentIsolated) {
                        Modifier.clearAndSetSemantics { invisibleToUser() }
                    } else {
                        Modifier
                    },
                )
                .then(
                    if (ui.isControlsLocked) {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { change ->
                                        change.consume()
                                    }
                                }
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (isVideo) {
                val videoViewportHeight = if (foldPosture.isTabletop) {
                    foldPosture.topPaneHeight
                } else {
                    this@box.maxHeight
                }
                val rootAspectRatio = if (this@box.maxWidth.value > 0f && videoViewportHeight.value > 0f) {
                    this@box.maxWidth.value / videoViewportHeight.value
                } else {
                    null
                }
                VideoSurfaceLayer(
                    player = player,
                    shouldKeepScreenOn = shouldKeepScreenOn,
                    resizeMode = PlayerResizeModes[ui.resizeIndex].first,
                    subtitleStyle = subtitleStyle,
                    viewAspectRatio = rootAspectRatio,
                    viewHeight = videoViewportHeight,
                    subtitleSafeArea = subtitleSafeArea,
                    controlsVisible = videoControlsVisible,
                    sheetVisible = modalVisible,
                    videoAspectRatio = videoAspectRatio,
                    surfaceHost = surfaceHost,
                    onPlayerViewAvailable = onPlayerViewAvailable,
                    topPaneHeight = if (foldPosture.isTabletop) foldPosture.topPaneHeight else null,
                    controlsAlphaProvider = backHideControlsProgress,
                )
            }

            PlayerGestureHost(
                player = player,
                ui = ui,
                itemUi = itemUi,
                actions = actions,
                settingsRepository = settingsRepository,
                haptic = haptic,
                seekStepMs = seekStepMs,
                isVideo = isVideo,
                enabled = !ui.touchExplorationEnabled &&
                    !isInPip &&
                    !ui.isEnded &&
                    !ui.isControlsLocked &&
                    ui.playbackErrorCategory == null,
                gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
                gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
                gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
                hapticsEnabled = hapticsEnabled,
                longPressSpeed = longPressSpeed,
                modifier = Modifier.matchParentSize(),
            )

            if (!isVideo) {
                PlayerAudioLayer(
                    item = item,
                    ui = ui,
                    actions = actions,
                    artworkSizeDp = artworkSizeDp,
                    isLandscape = isLandscape,
                    controlsShown = controlsShown,
                    tabletopControlsPlacement = tabletopControlsPlacement,
                    terminalOverlayActive = terminalOverlayActive,
                    lyricsLines = lyricsLines,
                    centerControls = { primaryOnly ->
                        centerControlsContent(appColors.surfaceElevated, appColors.textPrimary, primaryOnly)
                    },
                    bottomControls = { bottomControlsContent(controlsFocusModifier, false) },
                )
            }

            VideoControlsRevealLayer(
                isVideo = isVideo,
                canRevealControlsByKey = canRevealControlsByKey,
                ui = ui,
                showControlsLabel = showControlsLabel,
                onShowControlsByKey = onShowControlsByKey,
            )

            BufferingOverlayHost(
                ui = ui,
                isVideo = isVideo,
                isInPip = isInPip,
                tabletopTopPaneHeight = if (foldPosture.isTabletop) foldPosture.topPaneHeight else null,
            )

            AnimatedVisibility(
                visible = !isInPip && !ui.isControlsLocked && ui.longPressHolding,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(appTopSafeInsets())
                    .padding(top = AppPlayerLayout.topControlsClearance + tvOverscanVertical),
                enter = fadeIn(tween(MotionDuration.Micro, easing = MotionEasing.EmphasizedDecelerate)),
                exit = fadeOut(tween(MotionDuration.Standard, easing = MotionEasing.EmphasizedAccelerate)),
            ) {
                LongPressSpeedBanner(longPressSpeed = longPressSpeed)
            }

            PlayerTopBarHost(
                item = item,
                downFocusRequester = if (controlsShown) centerPlayFocusTarget.requester else null,
                isVideo = isVideo,
                controlsVisible = controlsShown,
                hasPlaybackError = ui.playbackErrorCategory != null,
                incognitoActive = incognitoActive,
                isInPip = isInPip,
                isEnded = ui.isEnded,
                actions = actions,
                onSettingsClick = {
                    ui.recordSheetTriggerFocus(PlayerSheet.SETTINGS, settingsTriggerFocusTarget)
                    actions.openSettingsSheet()
                },
                settingsTriggerModifier = settingsTriggerFocusTarget.modifier().then(
                    if (tagDialogReturnFocusRequester != null) {
                        Modifier.focusRequester(tagDialogReturnFocusRequester)
                    } else {
                        Modifier
                    },
                ),
                isLocked = ui.isControlsLocked,
                isLandscape = isLandscape,
                modifier = controlsFocusModifier.then(controlsGestureModifier),
                gestureHint = gestureHintSlot,
                incognitoBadgeVisible = incognitoBadgeVisible,
                badgePlacement = badgePlacement,
            )

            if (isVideo) {
                PlayerVideoCenterControlsLayer(
                    visible = centerControlsVisible && tabletopCenterControlsFit,
                    isLandscape = isLandscape,
                    foldPosture = foldPosture,
                    screenDensity = screenDensity,
                    bottomControlsHeight = bottomControlsHeight,
                    tabletopControlsPlacement = tabletopControlsPlacement,
                    controlsGestureModifier = controlsGestureModifier,
                ) {
                    PlayerCenterControls(
                        isPlaying = ui.playWhenReady,
                        hasPrevious = state.hasPrevious,
                        hasNext = state.hasNext,
                        stepMs = seekStepMs,
                        onPrevious = actions.goPrevious,
                        onRewind = { actions.seekTo(player.currentPosition - seekStepMs, -seekStepMs) },
                        onTogglePlayPause = actions.togglePlayPause,
                        onForward = { actions.seekTo(player.currentPosition + seekStepMs, seekStepMs) },
                        onNext = actions.goNext,
                        controlBackground = Color.Transparent,
                        foreground = MediaOverlayTokens.OverlayTextPrimary,
                        transparentBackground = true,
                        modifier = controlsFocusModifier,
                        primaryButtonModifier = videoPlayPauseFocusTarget.modifier(),
                        primaryOnly = foldPosture.isTabletop && tabletopCenterControlsCompact,
                    )
                }

                PlayerVideoBottomControlsLayer(
                    visible = videoControlsVisible,
                    controlsGestureModifier = controlsGestureModifier,
                    foldPosture = foldPosture,
                    screenDensity = screenDensity,
                    subtitleSafeArea = subtitleSafeArea,
                    bottomControlsHeight = bottomControlsHeight,
                    tabletopControlsPlacement = tabletopControlsPlacement,
                    onTabletopPlacement = { placement ->
                        if (tabletopCenterControlsFit != placement.visible) {
                            tabletopCenterControlsFit = placement.visible
                        }
                        if (tabletopCenterControlsCompact != placement.compact) {
                            tabletopCenterControlsCompact = placement.compact
                        }
                    },
                ) {
                    bottomControlsContent(controlsFocusModifier, true)
                }
            }

            if (isVideo &&
                persistentChrome &&
                !isInPip &&
                !ui.isControlsLocked &&
                !ui.isEnded &&
                ui.playbackErrorCategory == null
            ) {
                PersistentChromeHost(
                    item = item,
                    ui = ui,
                    incognitoBadge = {
                        IncognitoBadgeHost(
                            incognitoActive = incognitoActive,
                            isVideo = true,
                            actions = actions,
                            modifier = Modifier.padding(top = Spacing.s8),
                        )
                    },
                )
            }

            if (isVideo && !isInPip) {
                SubtitleCueSemanticsHost(player = player)
            }

            PlayerHudOverlay(
                ui = ui,
                isInPip = isInPip,
                suppressed = modalVisible,
            )

            PlayerRecordingIndicatorHost(
                isRecording = isRecording,
                onStopRecording = onStopRecording,
                isInPip = isInPip,
                terminalOverlayActive = terminalOverlayActive,
            )

            if (!isInPip && !modalVisible) {
                AppSnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = AppPlayerLayout.snackbarBottomClearance + tvOverscanVertical),
                )
            }

            SheetFeedbackOverlay(
                ui = ui,
                sheetVisible = anySheetVisible,
                isInPip = isInPip,
            )
        }

        PlayerEndedOverlayHost(
            isInPip = isInPip,
            ui = ui,
            item = item,
            state = state,
            actions = actions,
        )

        PlayerErrorOverlayHost(
            ui = ui,
            item = item,
            state = state,
            isInPip = isInPip,
            actions = actions,
            onReenterExternalUrl = onReenterExternalUrl,
            isInternalMedia = isInternalMedia,
            onRemoveCurrentMedia = onRemoveCurrentMedia,
            onClearMediaRemovalFailure = onClearMediaRemovalFailure,
            showRemoveCurrentMediaDialog = showRemoveCurrentMediaDialog,
            onShowRemoveCurrentMediaDialog = { showRemoveCurrentMediaDialog = it },
            removingCurrentMedia = removingCurrentMedia,
            removeCurrentMediaFailed = removeCurrentMediaFailed,
            removeActionFocusRequester = removeMediaDialogReturnFocus,
            reenterUrlActionFocusRequester = reenterExternalUrlFocusRequester,
        )

        PlayerLockOverlayHost(
            ui = ui,
            actions = actions,
        )

        LiveAnnouncementNode(
            message = liveAnnouncement,
            revision = liveAnnouncementRevision,
        )
    }
}

private const val GESTURE_HINT_PREFERENCES_NAME = "player_ui_prefs"
private const val GESTURE_HINT_PREF_KEY = "gesture_hint_shown"

private fun Key.isRemoteMediaKey(): Boolean = when (this) {
    Key.MediaPlayPause,
    Key.MediaPlay,
    Key.MediaPause,
    Key.MediaNext,
    Key.MediaPrevious,
    Key.MediaFastForward,
    Key.MediaRewind,
    Key.Info,
    Key.Menu,
    -> true

    else -> false
}

private fun Key.isConfirmKey(): Boolean = when (this) {
    Key.DirectionCenter,
    Key.Enter,
    Key.NumPadEnter,
    Key.Spacebar,
    -> true

    else -> false
}
