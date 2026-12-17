/*
[INPUT]: 依赖 android.content.pm.PackageManager、android.content.res.Configuration、Compose animation、foundation（focusable、layout、BoxWithConstraints）、Material3、runtime（Composable、DisposableEffect、LaunchedEffect、State、derivedStateOf、getValue、mutableIntStateOf、mutableStateOf、remember、rememberUpdatedState、setValue）、ui.res.stringResource、ui（Alignment、Modifier、Color、LocalConfiguration、LocalContext、LocalDensity、LocalInputModeManager、LocalLayoutDirection、HapticFeedback、Dp）、ui.focus（FocusRequester、focusRequester、onFocusChanged）、ui.input InputMode/Key、ui.semantics（LiveRegionMode、Role、clearAndSetSemantics、contentDescription、invisibleToUser、liveRegion、onClick、role、semantics、stateDescription）、AndroidView；依赖 Media3（Player、CueGroup、UnstableApi、AspectRatioFrameLayout、CaptionStyleCompat、PlayerView）、data、domain、ui.components、ui.theme（AppComponentTokens、AppIconSize、AppIcons、AppPlayerLayout、AppSpacing、MediaOverlayTokens、MotionDuration、Spacing、appColors）、R.string.player_*、kotlinx.coroutines.delay 与同包播放器组件
[OUTPUT]: 导出 internal PlayerScreenLayout 可组合函数（含视频比例、A-B 启用、liveAnnouncement、截图 Snackbar 回调、手势开关与 persistentChrome 参数）与私有 PlayerVideoSurface/VideoSurfaceLayer/VideoControlsScrim/SubtitleCueSemanticsHost/SubtitleSemanticsNode/LiveAnnouncementNode/PersistentChromeHost/BufferingOverlay/BufferingOverlayHost
[POS]: ui/player 的播放页视觉主体。根布局使用 BoxWithConstraints 获取约束替代 onSizeChanged 回写宽高状态；音视频统一由 controlsShown（controlsVisible + 可交互条件）驱动控制层与音频布局显隐；VideoSurfaceLayer 仅在子组合内读取底部控制层高度状态并调用 SubtitleSafeAreaPolicy 按可见视频矩形（适应屏幕留边/铺满裁剪）、实测控制层高度比例与弹层可见性计算字幕底部安全区；SubtitleCueSemanticsHost 独立监听 Player.onCues 并镜像字幕到 polite liveRegion，避免字幕高频状态驱动整页重组；HUD 经 PlayerHudOverlay 在子组合读取 ui.hud 状态，缓冲遮罩经 BufferingOverlayHost 局部读取；顶栏设置、底部速度/音量/定时/A-B 触发节点配置 FocusRequester，仅弹层实际从可见关闭时经 consumeSheetTriggerFocus 归还触发焦点，失败回退主播放键，普通控制层显隐与切集不抢焦点；终态/错误遮罩激活时底层内容经 clearAndSetSemantics(invisibleToUser) 模态隔离，顶栏按 controlsShown 隐藏；视频控制层隐藏时为画面提供「显示播放控制」语义点击；REC 指示条使用 BadgeScrim 底与 OverlayTextPrimary 图标且语义仅补充停止动作；隐藏控制层方向键经 hiddenControlsSeekDeltaMs 快进快退；截图结果 Snackbar（分享/关闭）、liveAnnouncement 节点、锁定浮层与表面重建逻辑保持一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.LrcLine
import com.liyifan.oneframe.domain.ResolvedSubtitleStyle
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.domain.SubtitleEdgeType
import com.liyifan.oneframe.ui.components.AppClickableSurface
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppSpinner
import com.liyifan.oneframe.ui.components.appTopSafeInsets
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanHorizontal
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.AppPlayerLayout
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.delay
import com.liyifan.oneframe.ui.theme.AppComponentTokens

private const val SHEET_FOCUS_RETURN_DELAY_MS: Long = 240L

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
    actions: PlayerScreenActions,
    player: Player,
    subtitleStyle: ResolvedSubtitleStyle,
    isVideo: Boolean,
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
) {
    val bottomControlsHeightPx = remember { mutableIntStateOf(0) }
    val rootFocusRequester = remember { FocusRequester() }
    val videoPlayPauseFocusRequester = remember { FocusRequester() }
    val audioPlayPauseFocusRequester = remember { FocusRequester() }
    val settingsTriggerFocusRequester = remember { FocusRequester() }
    val speedTriggerFocusRequester = remember { FocusRequester() }
    val volumeTriggerFocusRequester = remember { FocusRequester() }
    val timerTriggerFocusRequester = remember { FocusRequester() }
    val abTriggerFocusRequester = remember { FocusRequester() }
    val keyboardOrTelevisionInput = rememberKeyboardOrTelevisionInput()
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    val layoutDirection = LocalLayoutDirection.current
    val appContext = LocalContext.current
    val gestureHintPrefs = remember(appContext) {
        appContext.getSharedPreferences(GESTURE_HINT_PREFERENCES_NAME, 0)
    }
    var gestureHintVisible by remember { mutableStateOf(false) }
    val canRevealControlsByKey = !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null &&
        !isInPip
    val canHandleRemoteMediaKeys = !ui.isControlsLocked &&
        ui.playbackErrorCategory == null &&
        !isInPip
    val anySheetVisible = ui.speedSheetVisible || ui.volumeSheetVisible || ui.timerSheetVisible ||
        ui.tracksSheetVisible || ui.brightnessSheetVisible || ui.queueSheetVisible ||
        ui.settingsSheetVisible
    val surfaceHost = remember { PlayerSurfaceHost() }
    val centerPlayFocusRequester = if (isVideo) videoPlayPauseFocusRequester else audioPlayPauseFocusRequester
    LaunchedEffect(canRevealControlsByKey, ui.controlsVisible) {
        if (canRevealControlsByKey && !ui.controlsVisible) {
            requestFocusWithRetry(rootFocusRequester, "PlayerScreenLayoutRoot")
        }
    }
    val configuration = LocalConfiguration.current
    val isLandscape = ScreenLayoutPolicy.isLandscape(
        configuration.screenWidthDp.toFloat(),
        configuration.screenHeightDp.toFloat(),
    )
    val artworkSizeDp = ScreenLayoutPolicy.audioArtworkSizeDp(
        configuration.screenWidthDp.toFloat(),
        configuration.screenHeightDp.toFloat(),
    )
    val chromeAvailable = !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null &&
        !isInPip
    val controlsShown = chromeAvailable && ui.controlsVisible
    val videoControlsVisible = controlsShown
    val controlsFocusModifier = Modifier.onFocusChanged { focusState ->
        ui.applyControlsHaveFocus(focusState.hasFocus)
    }
    LaunchedEffect(controlsShown) {
        if (!controlsShown) {
            ui.applyControlsHaveFocus(false)
        }
    }
    // 仅当弹层实际从可见关闭时归还触发焦点；普通控制层显隐与切集不抢焦点（TV/键盘）。
    var hadOpenSheet by remember { mutableStateOf(false) }
    var lastFocusItemId by remember { mutableStateOf(item.id) }
    val currentIsVideo by rememberUpdatedState(isVideo)
    LaunchedEffect(item.id, anySheetVisible, keyboardOrTelevisionInput) {
        if (item.id != lastFocusItemId) {
            lastFocusItemId = item.id
            hadOpenSheet = false
            return@LaunchedEffect
        }
        if (anySheetVisible) {
            hadOpenSheet = true
            return@LaunchedEffect
        }
        if (!hadOpenSheet) return@LaunchedEffect
        hadOpenSheet = false
        if (!keyboardOrTelevisionInput) return@LaunchedEffect
        delay(SHEET_FOCUS_RETURN_DELAY_MS)
        val triggerRequester = ui.consumeSheetTriggerFocus()
        val focusedTrigger = triggerRequester != null &&
            requestFocusWithRetry(triggerRequester, "PlayerScreenLayoutTriggerFocus")
        if (!focusedTrigger) {
            val videoMode = currentIsVideo
            requestFocusWithRetry(
                if (videoMode) videoPlayPauseFocusRequester else audioPlayPauseFocusRequester,
                if (videoMode) "PlayerScreenLayoutVideoPlay" else "PlayerScreenLayoutAudioPlay",
            )
        }
    }
    // 所有弹层关闭后重建视频表面：ModalBottomSheet 独立 Dialog 销毁后 SurfaceView 偶发不上屏，
    // 表现为黑屏但音频继续；解绑并立即重绑同一 Player 不改变播放位置与播放状态。
    LaunchedEffect(isVideo, anySheetVisible, player) {
        if (surfaceHost.hadVisibleSheet && !anySheetVisible) {
            val playerView = surfaceHost.playerView
            if (playerView != null && playerView.player === player) {
                playerView.player = null
                playerView.player = player
            }
        }
        surfaceHost.hadVisibleSheet = anySheetVisible
    }
    val centerControlsVisible = videoControlsVisible &&
        !ui.isDraggingSeek &&
        !anySheetVisible &&
        ui.verticalMode == VerticalMode.NONE &&
        !ui.longPressHolding
    val context = LocalContext.current
    val seekPreview = rememberSeekFramePreview(
        context = context,
        uri = item.uri,
        positionMs = { ui.displayedPositionMs() },
        active = ui.isDraggingSeek && isVideo,
        durationMs = ui.durationMs.takeIf { it > 0L } ?: item.durationMs,
    )
    val timerEndOfCurrentLabel = stringResource(R.string.player_timer_end_of_current_short)
    val showControlsLabel = stringResource(R.string.player_show_controls)
    val videoControlBackground = Color.Transparent
    val terminalOverlayActive = !ui.isControlsLocked &&
        (ui.playbackErrorCategory != null || ui.isEnded)
    LaunchedEffect(isVideo, item.id) {
        if (ui.playbackErrorCategory == null &&
            !gestureHintPrefs.getBoolean(GESTURE_HINT_PREF_KEY, false)
        ) {
            gestureHintVisible = true
            gestureHintPrefs.edit().putBoolean(GESTURE_HINT_PREF_KEY, true).apply()
        }
    }
    LaunchedEffect(gestureHintVisible) {
        if (gestureHintVisible) {
            delay(GESTURE_HINT_DURATION_MS)
            gestureHintVisible = false
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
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
    LaunchedEffect(queueUndo, captureResult) {
        val undo = queueUndo
        val capture = captureResult
        val onUndo = currentOnUndoQueueRemove
        when {
            undo != null && onUndo != null -> {
                val result = snackbarHostState.showSnackbar(
                    message = queueRemovedMessage ?: return@LaunchedEffect,
                    actionLabel = undoActionLabel,
                    duration = SnackbarDuration.Short,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    onUndo()
                }
            }

            capture != null -> {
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
        }
    }

    val centerControlsContent: @Composable (Color, Color) -> Unit = { controlBackground, foreground ->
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
            controlBackground = controlBackground,
            foreground = foreground,
            modifier = controlsFocusModifier,
            primaryButtonModifier = Modifier.focusRequester(audioPlayPauseFocusRequester),
        )
    }
    val bottomControlsContent: @Composable (Modifier, Boolean) -> Unit = { controlModifier, darkOverlay ->
        PlayerBottomControlsLive(
            positionMs = { ui.displayedPositionMs() },
            bufferedPositionMs = { ui.bufferedPositionMs },
            durationMs = { ui.durationMs },
            timerLabel = {
                sleepTimerRemainingTextState.value ?: if (SleepTimerPolicy.isEndOfCurrent(sleepTimerState)) {
                    timerEndOfCurrentLabel
                } else {
                    null
                }
            },
            speed = itemUi.speed,
            volumeLevel = ui.volumeLevel,
            isScrubbing = ui.isDraggingSeek,
            onScrubStart = { fraction ->
                ui.beginScrubSeek((fraction * ui.durationMs.coerceAtLeast(0L)).toLong())
                actions.touchControls()
            },
            onScrub = { fraction ->
                ui.updateDragSeekPosition((fraction * ui.durationMs.coerceAtLeast(0L)).toLong())
            },
            onScrubEnd = {
                if (ui.durationMs > 0L) {
                    val target = ui.dragSeekPositionMs.coerceIn(0L, ui.durationMs)
                    player.seekTo(target)
                    ui.setCurrentPosition(target)
                }
                ui.stopSeekDrag()
                actions.touchControls()
            },
            onScrubCancel = {
                ui.cancelSeekDrag()
                actions.touchControls()
            },
            onSpeedClick = {
                ui.recordSheetTriggerFocus(speedTriggerFocusRequester)
                actions.openSpeedSheet()
            },
            onVolumeClick = {
                ui.recordSheetTriggerFocus(volumeTriggerFocusRequester)
                actions.openVolumeSheet()
            },
            onTimerClick = {
                ui.recordSheetTriggerFocus(timerTriggerFocusRequester)
                actions.openTimerSheet()
            },
            onLockClick = actions.toggleControlsLock,
            modifier = controlModifier,
            darkOverlay = darkOverlay,
            hapticsEnabled = hapticsEnabled,
            onAccessibilitySeek = { fraction ->
                if (ui.durationMs > 0L) {
                    val target = (fraction * ui.durationMs).toLong().coerceIn(0L, ui.durationMs)
                    player.seekTo(target)
                    ui.setCurrentPosition(target)
                    actions.touchControls()
                }
            },
            scrubPreview = seekPreview,
            upFocusRequester = centerPlayFocusRequester,
            keyboardSeekStepMs = seekStepMs,
            abRepeatState = itemUi.abRepeatState,
            abRepeatEnabled = abRepeatEnabled,
            onAbClick = {
                ui.recordSheetTriggerFocus(abTriggerFocusRequester)
                actions.openSettingsSheet()
            },
            speedTriggerModifier = Modifier.focusRequester(speedTriggerFocusRequester),
            volumeTriggerModifier = Modifier.focusRequester(volumeTriggerFocusRequester),
            timerTriggerModifier = Modifier.focusRequester(timerTriggerFocusRequester),
            abTriggerModifier = Modifier.focusRequester(abTriggerFocusRequester),
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isVideo) Color.Black else appColors.background)
            .onPreviewKeyEvent { event ->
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
                        onShowControlsByKey()
                        true
                    }
                    event.type == KeyEventType.KeyDown &&
                        canRevealControlsByKey &&
                        !ui.controlsVisible &&
                        event.key.isControlRevealKey() -> {
                        onShowControlsByKey()
                        true
                    }
                    else -> false
                }
            }
            .focusRequester(rootFocusRequester)
            .focusable(interactionSource = remember { MutableInteractionSource() }),
    ) box@{
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (terminalOverlayActive) {
                        Modifier.clearAndSetSemantics { invisibleToUser() }
                    } else {
                        Modifier
                    },
                ),
        ) {
        if (isVideo) {
            val rootAspectRatio = if (this@box.maxWidth.value > 0f && this@box.maxHeight.value > 0f) {
                this@box.maxWidth.value / this@box.maxHeight.value
            } else {
                null
            }
            VideoSurfaceLayer(
                player = player,
                shouldKeepScreenOn = shouldKeepScreenOn,
                resizeMode = PlayerResizeModes[ui.resizeIndex].first,
                subtitleStyle = subtitleStyle,
                viewAspectRatio = rootAspectRatio,
                viewHeight = this@box.maxHeight,
                controlsHeightPx = bottomControlsHeightPx,
                controlsVisible = videoControlsVisible,
                sheetVisible = anySheetVisible,
                videoAspectRatio = videoAspectRatio,
                surfaceHost = surfaceHost,
                onPlayerViewAvailable = onPlayerViewAvailable,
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
                ui.playbackErrorCategory == null,
            gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
            gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
            gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
            hapticsEnabled = hapticsEnabled,
            longPressSpeed = longPressSpeed,
            modifier = Modifier.matchParentSize(),
        )

        if (isVideo && canRevealControlsByKey && !ui.controlsVisible) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .semantics {
                        role = Role.Button
                        onClick(label = showControlsLabel) {
                            onShowControlsByKey()
                            true
                        }
                    },
            )
        }

        if (!isVideo) {
            AudioPlayerLayout(
                item = item,
                artworkSizeDp = artworkSizeDp,
                isLandscape = isLandscape,
                controlsShown = controlsShown,
                centerControls = { centerControlsContent(appColors.surfaceElevated, appColors.textPrimary) },
                bottomControls = { bottomControlsContent(controlsFocusModifier, false) },
                lyricsLines = lyricsLines,
                lyricsPositionProvider = { ui.displayedPositionMs() },
                onOpenDirectory = if (isExternalMediaId(item.id)) {
                    null
                } else {
                    { actions.onOpenDirectory(item.folderId, item.parentPath) }
                },
            )
        }

        BufferingOverlayHost(
            ui = ui,
            isVideo = isVideo,
            isInPip = isInPip,
        )

        AnimatedVisibility(
            visible = !isInPip && !ui.isControlsLocked && ui.longPressHolding,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(appTopSafeInsets())
                .padding(top = AppPlayerLayout.topControlsClearance + tvOverscanVertical),
            enter = fadeIn(tween(MotionDuration.Micro)),
            exit = fadeOut(tween(MotionDuration.Standard)),
        ) {
            LongPressSpeedBanner(longPressSpeed = longPressSpeed)
        }

        PlayerTopBarOverlay(
            item = item,
            downFocusRequester = if (controlsShown) centerPlayFocusRequester else null,
            isVideo = isVideo,
            controlsVisible = controlsShown,
            hasPlaybackError = ui.playbackErrorCategory != null,
            incognitoActive = incognitoActive,
            isInPip = isInPip,
            isEnded = ui.isEnded,
            actions = actions,
            onSettingsClick = {
                ui.recordSheetTriggerFocus(settingsTriggerFocusRequester)
                actions.openSettingsSheet()
            },
            settingsTriggerModifier = Modifier.focusRequester(settingsTriggerFocusRequester),
            isLocked = ui.isControlsLocked,
            isLandscape = isLandscape,
            modifier = controlsFocusModifier,
        )

        if (isVideo) {
            AnimatedVisibility(
                visible = centerControlsVisible,
                modifier = if (isLandscape) {
                    Modifier.align(Alignment.Center)
                } else {
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = AppPlayerLayout.bottomReserved)
                },
                enter = fadeIn(tween(MotionDuration.Standard)) + scaleIn(tween(MotionDuration.Comfortable), initialScale = 0.92f),
                exit = fadeOut(tween(MotionDuration.Fast)) + scaleOut(tween(MotionDuration.Fast), targetScale = 0.94f),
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
                    foreground = Color.White,
                    transparentBackground = true,
                    modifier = controlsFocusModifier,
                    primaryButtonModifier = Modifier.focusRequester(videoPlayPauseFocusRequester),
                )
            }

            AnimatedVisibility(
                visible = videoControlsVisible,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(tween(MotionDuration.Comfortable)),
                exit = fadeOut(tween(MotionDuration.Standard)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(overlayScrimBrush(MediaOverlayTokens.BottomBarScrimStops))
                        .navigationBarsPadding()
                        .onSizeChanged { size -> bottomControlsHeightPx.intValue = size.height },
                ) {
                    bottomControlsContent(controlsFocusModifier, true)
                }
            }
        }

        if (isVideo && persistentChrome && !isInPip && !ui.isControlsLocked &&
            !ui.isEnded && ui.playbackErrorCategory == null
        ) {
            PersistentChromeHost(item = item, ui = ui)
        }

        if (isVideo && !isInPip) {
            SubtitleCueSemanticsHost(player = player)
        }

        PlayerHudOverlay(
            ui = ui,
            isInPip = isInPip,
        )

        if (gestureHintVisible && !isInPip && !ui.isControlsLocked &&
            !ui.isEnded && ui.playbackErrorCategory == null
        ) {
            GestureHintBanner(
                text = stringResource(
                    if (isVideo) R.string.player_gesture_hint_video else R.string.player_gesture_hint_audio,
                ),
                onDismiss = { gestureHintVisible = false },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        start = AppSpacing.screenHorizontal + tvOverscanHorizontal,
                        end = AppSpacing.screenHorizontal + tvOverscanHorizontal,
                        bottom = AppPlayerLayout.bottomReserved + tvOverscanVertical,
                    ),
            )
        }

        if (isRecording && !isInPip) {
            RecordingIndicator(
                onStopRecording = onStopRecording,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(appTopSafeInsets())
                    .padding(
                        top = AppPlayerLayout.recordingIndicatorTop + tvOverscanVertical,
                        end = AppSpacing.screenHorizontal + tvOverscanHorizontal,
                    ),
            )
        }

        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = AppPlayerLayout.snackbarBottomClearance + tvOverscanVertical),
        )

        }

        AnimatedVisibility(
            visible = !ui.isControlsLocked && ui.isEnded && ui.playbackErrorCategory == null,
            enter = fadeIn(tween(MotionDuration.Entrance)),
            exit = fadeOut(tween(MotionDuration.Standard)),
        ) {
            EndedOverlay(
                item = item,
                hasNext = state.hasNext && !ui.endedBySleepTimer,
                onReplay = actions.replayCurrent,
                onNext = actions.goNext,
                onBack = actions.onBack,
            )
        }

        if (!ui.isControlsLocked) {
            ui.playbackErrorCategory?.let { category ->
                ErrorOverlay(
                    message = stringResource(playbackErrorMessageRes(category)),
                    onBack = actions.onBack,
                    onRetry = actions.retryCurrent,
                    onNext = if (state.hasNext) actions.goNext else null,
                    detail = ui.playbackErrorDetail,
                    category = category,
                )
            }
        }

        PlayerLockOverlay(
            locked = ui.isControlsLocked,
            unlockOverlayVisible = ui.lockOverlayVisible,
            touchExplorationEnabled = ui.touchExplorationEnabled,
            lockOverlayRevision = ui.lockOverlayRevision,
            onTapLockedScreen = actions.showLockUnlockOverlay,
            onHideUnlockOverlay = actions.hideLockUnlockOverlay,
            onUnlock = { actions.unlockControls() },
        )

        LiveAnnouncementNode(
            message = liveAnnouncement,
            revision = liveAnnouncementRevision,
        )
    }
}

@Composable
private fun BoxScope.VideoControlsScrim(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.matchParentSize(),
        enter = fadeIn(tween(MotionDuration.Comfortable)),
        exit = fadeOut(tween(MotionDuration.Standard)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.3f)),
        )
    }
}

@Composable
private fun BoxScope.VideoSurfaceLayer(
    player: Player,
    shouldKeepScreenOn: Boolean,
    resizeMode: Int,
    subtitleStyle: ResolvedSubtitleStyle,
    viewAspectRatio: Float?,
    viewHeight: Dp,
    controlsHeightPx: State<Int>,
    controlsVisible: Boolean,
    sheetVisible: Boolean,
    videoAspectRatio: Float?,
    surfaceHost: PlayerSurfaceHost,
    onPlayerViewAvailable: (PlayerView?) -> Unit,
) {
    val density = LocalDensity.current
    // 底部控制层高度在布局后写入；用 derivedStateOf 缓存派生比例并下沉到 PlayerVideoSurface 读取，
    // 避免控制层尺寸变化驱动 VideoSurfaceLayer 整层重组与字幕首帧跳动。
    val subtitleBottomPaddingFractionState = remember(
        subtitleStyle.position.bottomPaddingFraction,
        controlsVisible,
        sheetVisible,
        resizeMode,
        videoAspectRatio,
        viewAspectRatio,
        viewHeight,
        density,
    ) {
        derivedStateOf {
            val controlsHeightFraction = if (viewHeight.value > 0f) {
                controlsHeightPx.value / with(density) { viewHeight.toPx() }
            } else {
                0f
            }
            SubtitleSafeAreaPolicy.bottomPaddingFraction(
                positionFraction = subtitleStyle.position.bottomPaddingFraction,
                controlsVisible = controlsVisible,
                sheetVisible = sheetVisible,
                controlsHeightFraction = controlsHeightFraction,
                resizeMode = resizeMode,
                videoAspectRatio = videoAspectRatio,
                viewAspectRatio = viewAspectRatio,
            )
        }
    }
    PlayerVideoSurface(
        player = player,
        shouldKeepScreenOn = shouldKeepScreenOn,
        resizeMode = resizeMode,
        subtitleStyle = subtitleStyle,
        subtitleBottomPaddingFractionState = subtitleBottomPaddingFractionState,
        surfaceHost = surfaceHost,
        onPlayerViewAvailable = onPlayerViewAvailable,
    )
    VideoControlsScrim(visible = controlsVisible)
}

@Composable
private fun BoxScope.SubtitleCueSemanticsHost(player: Player) {
    var subtitleText by remember { mutableStateOf("") }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onCues(cueGroup: CueGroup) {
                subtitleText = cueGroup.cues
                    .mapNotNull { cue -> cue.text?.toString()?.trim()?.takeIf { it.isNotEmpty() } }
                    .joinToString("\n")
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    if (subtitleText.isNotEmpty()) {
        SubtitleSemanticsNode(subtitleText = subtitleText)
    }
}

@Composable
private fun BoxScope.BufferingOverlayHost(
    ui: PlayerScreenState,
    isVideo: Boolean,
    isInPip: Boolean,
) {
    if (isInPip || ui.isEnded || ui.playbackErrorCategory != null || !ui.isBuffering) return
    BufferingOverlay(isVideo = isVideo)
}

@Composable
private fun BoxScope.SubtitleSemanticsNode(subtitleText: String) {
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .size(AppComponentTokens.SemanticsAnchorSize)
            .semantics {
                contentDescription = subtitleText
                liveRegion = LiveRegionMode.Polite
            },
    )
}

@Composable
private fun BoxScope.LiveAnnouncementNode(message: String, revision: Int) {
    if (message.isEmpty()) return
    key(revision) {
        Box(
            modifier = Modifier
                .size(AppComponentTokens.SemanticsAnchorSize)
                .semantics {
                    contentDescription = message
                    liveRegion = LiveRegionMode.Polite
                },
        )
    }
}

@Composable
private fun BoxScope.PersistentChromeHost(item: MediaItemEntity, ui: PlayerScreenState) {
    PersistentTitleOverlay(item = item, ui = ui)
    PersistentProgressBar(ui = ui)
}

@Composable
private fun BoxScope.BufferingOverlay(isVideo: Boolean) {
    val bufferingLabel = stringResource(R.string.player_buffering)
    AppSpinner(
        modifier = Modifier
            .align(Alignment.Center)
            .semantics {
                contentDescription = bufferingLabel
                liveRegion = LiveRegionMode.Polite
            },
        size = AppPlayerLayout.bufferingIndicatorSize,
        strokeWidth = AppComponentTokens.SpinnerLargeStroke,
        color = if (isVideo) MediaOverlayTokens.OverlayTextPrimary else appColors.textPrimary,
    )
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun PlayerVideoSurface(
    player: Player,
    shouldKeepScreenOn: Boolean,
    resizeMode: Int,
    subtitleStyle: ResolvedSubtitleStyle,
    subtitleBottomPaddingFractionState: State<Float>,
    surfaceHost: PlayerSurfaceHost,
    onPlayerViewAvailable: (PlayerView?) -> Unit,
) {
    val currentOnPlayerViewAvailable by rememberUpdatedState(onPlayerViewAvailable)
    val subtitleBottomPaddingFraction = subtitleBottomPaddingFractionState.value
    AndroidView(
        factory = { viewContext ->
            PlayerView(viewContext).apply {
                this.player = player
                useController = false
                this.keepScreenOn = shouldKeepScreenOn
                setKeepContentOnPlayerReset(true)
                this.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            }.also { createdView ->
                surfaceHost.playerView = createdView
                currentOnPlayerViewAvailable(createdView)
            }
        },
        update = { playerView ->
            playerView.player = player
            playerView.keepScreenOn = shouldKeepScreenOn
            playerView.setKeepContentOnPlayerReset(true)
            playerView.resizeMode = resizeMode
            playerView.subtitleView?.let { subtitleView ->
                val captionStyle = subtitleStyle.captionStyle
                val edgeType = when (captionStyle.edgeType) {
                    SubtitleEdgeType.NONE -> CaptionStyleCompat.EDGE_TYPE_NONE
                    SubtitleEdgeType.OUTLINE -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
                }
                subtitleView.setStyle(
                    CaptionStyleCompat(
                        captionStyle.foregroundColor,
                        captionStyle.backgroundColor,
                        captionStyle.windowColor,
                        edgeType,
                        captionStyle.edgeColor,
                        null,
                    ),
                )
                subtitleView.setApplyEmbeddedStyles(false)
                subtitleView.setApplyEmbeddedFontSizes(false)
                subtitleView.setFractionalTextSize(
                    subtitleStyle.fractionalTextSize * DEFAULT_SUBTITLE_TEXT_SIZE_FRACTION,
                    false,
                )
                subtitleView.setBottomPaddingFraction(subtitleBottomPaddingFraction)
            }
        },
        onRelease = { released ->
            if (surfaceHost.playerView === released) {
                surfaceHost.playerView = null
            }
            currentOnPlayerViewAvailable(null)
        },
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun BoxScope.PersistentTitleOverlay(
    item: MediaItemEntity,
    ui: PlayerScreenState,
) {
    if (ui.controlsVisible) return
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .background(overlayScrimBrush(MediaOverlayTokens.PersistentTitleScrimStops))
            .windowInsetsPadding(appTopSafeInsets())
            .padding(
                horizontal = AppSpacing.screenHorizontal + tvOverscanHorizontal,
                vertical = Spacing.s8 + tvOverscanVertical,
            ),
    ) {
        Column {
            val title = item.title.ifBlank { item.fileName }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.fileName.isNotBlank() && item.fileName != title) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val path = item.relativePath.ifBlank { item.displayDirectory() }
            if (path.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = path,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BoxScope.PersistentProgressBar(ui: PlayerScreenState) {
    val durationMs = ui.durationMs
    val fraction = if (durationMs > 0L) {
        (ui.displayedPositionMs().toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val tvOverscanHorizontal = rememberTelevisionOverscanHorizontal()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = tvOverscanHorizontal)
            .padding(bottom = tvOverscanVertical)
            .height(AppComponentTokens.ProgressThinHeight)
            .background(MediaOverlayTokens.ProgressTrack),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(AppComponentTokens.ProgressThinHeight)
                .background(MediaOverlayTokens.ProgressFill),
        )
    }
}

@Composable
private fun GestureHintBanner(
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppClickableSurface(
        onClick = onDismiss,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = Color.Black.copy(alpha = 0.78f),
        contentColor = Color.White,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s12),
        )
    }
}

@Composable
private fun RecordingIndicator(
    onStopRecording: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.player_recording_indicator)
    val stopLabel = stringResource(R.string.player_recording_indicator_stop)
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.StopCircle,
                contentDescription = null,
                tint = MediaOverlayTokens.OverlayTextPrimary,
                modifier = Modifier.size(AppIconSize.s16),
            )
            Spacer(Modifier.width(Spacing.s4))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
            )
        }
    }
    if (onStopRecording != null) {
        AppClickableSurface(
            onClick = onStopRecording,
            modifier = modifier.semantics {
                stateDescription = stopLabel
            },
            shape = MaterialTheme.shapes.extraSmall,
            color = MediaOverlayTokens.BadgeScrim,
            contentColor = MediaOverlayTokens.OverlayTextPrimary,
            content = content,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.extraSmall,
            color = MediaOverlayTokens.BadgeScrim,
            contentColor = MediaOverlayTokens.OverlayTextPrimary,
            content = content,
        )
    }
}

@Composable
private fun rememberKeyboardOrTelevisionInput(): Boolean {
    val inputMode = LocalInputModeManager.current.inputMode
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val hasTelevisionFeature = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
    }
    return hasTelevisionFeature ||
        configuration.touchscreen == Configuration.TOUCHSCREEN_NOTOUCH ||
        inputMode == InputMode.Keyboard
}

private const val GESTURE_HINT_PREFERENCES_NAME = "player_ui_prefs"
private const val GESTURE_HINT_PREF_KEY = "gesture_hint_shown"
private const val GESTURE_HINT_DURATION_MS = 4_000L

private fun Key.isRemoteMediaKey(): Boolean = when (this) {
    Key.MediaPlayPause,
    Key.MediaPlay,
    Key.MediaPause,
    Key.MediaNext,
    Key.MediaPrevious,
    Key.MediaFastForward,
    Key.MediaRewind,
    Key.Info,
    Key.Menu -> true

    else -> false
}

/** 持有当前 PlayerView 引用与上次弹层可见性，供弹层关闭后重建视频表面。 */
private class PlayerSurfaceHost {
    var playerView: PlayerView? = null
    var hadVisibleSheet: Boolean = false
}

private fun Key.isControlRevealKey(): Boolean = when (this) {
    Key.DirectionUp,
    Key.DirectionDown,
    Key.DirectionLeft,
    Key.DirectionRight,
    Key.DirectionCenter,
    Key.Enter,
    Key.NumPadEnter,
    Key.Spacebar -> true

    else -> false
}

/** Media3 SubtitleView 默认文字高度比例（0.0533），字幕倍率相对它换算为实际 fraction。 */
private const val DEFAULT_SUBTITLE_TEXT_SIZE_FRACTION = 0.0533f
