/*
[INPUT]: 依赖 android.content.pm.PackageManager、android.content.res.Configuration、Compose animation（AnimatedVisibility、tween、fadeIn、fadeOut、scaleIn、scaleOut）、foundation（focusable、layout）、Material3 CircularProgressIndicator、runtime（Composable、LaunchedEffect、remember、rememberUpdatedState、withFrameNanos）、ui.res.stringResource、ui（Alignment、Modifier、Color、LocalConfiguration、LocalInputModeManager、HapticFeedback、dp）、ui.focus（FocusRequester、focusRequester、onFocusChanged）、ui.input.InputMode、ui.input.key（Key、KeyEventType、key、onPreviewKeyEvent、type）、AndroidView；依赖 Media3（Player、UnstableApi、AspectRatioFrameLayout、CaptionStyleCompat、PlayerView）；依赖 data（MediaItemEntity、AppSettingsRepository）、domain（LrcLine、ResolvedSubtitleStyle、ScreenLayoutPolicy、SleepTimerPolicy、SleepTimerState、SubtitleEdgeType）、ui.components（appTopSafeInsets、rememberTelevisionOverscanHorizontal/Vertical）、ui.theme（Spacing、appColors、MediaOverlayTokens）、R.string.player_timer_end_of_current_short 与 R.string.player_error_* 资源；依赖同包 PlayerUiState、PlayerScreenState（含 displayedPositionMs）、PlayerItemState、PlayerSleepTimerState、PlayerScreenActions、PlayerGestureHost、AudioPlayerLayout、PlayerControls（含 PlayerBottomControlsLive、overlayScrimBrush）、PlayerTopBarOverlay、PlayerHudOverlay、PlayerLockOverlay、PlayerStateViews、PlayerResizeModes、playbackErrorMessageRes
[OUTPUT]: 导出 PlayerScreenLayout 可组合函数（带默认空实现的 onShowControlsByKey 回调；进度/缓冲/时长与定时剩余文案经 lambda 下沉到叶子组件读取）
[POS]: ui/player 的播放页视觉主体。PlayerScreen 传入状态、动作、定时状态容器、三个播放手势开关与 hapticsEnabled 触觉开关；组合期不读取 currentPositionMs/dragSeekPositionMs/bufferedPositionMs 或 remainingText，底部控制栏经 PlayerBottomControlsLive、进度预览经位置 lambda、音频歌词经位置 lambda、常驻标题与 2dp 进度条拆为独立叶子组件；根 Box 可聚焦并经 onPreviewKeyEvent 在控制层隐藏时捕获方向键/确认键（KeyDown）调用 onShowControlsByKey 并消费事件，控制层可见时放行事件给焦点按钮；同时消费遥控器媒体键（播放/暂停/上下集/快进快退映射到 PlayerScreenActions 并唤出控制层）及 Info/Menu（隐藏时唤出控制层、可见时打开设置弹层），KeyUp 同步消费避免系统重复触发；TV 下长按倍速提示、常驻标题与底部进度条叠加 32dp 横向 / 24dp 纵向过扫描安全边距；视频时顶栏/中心/底部控制层容器汇总 onFocusChanged 写入 ui.controlsHaveFocus（控制层隐藏或音频时清零），电视/非触控/键盘输入下控制层显示、音频页进入/恢复或弹层关闭时经 FocusRequester 在下一帧把焦点落到主播放/暂停键（runCatching 保护），触屏手机不主动请求焦点避免焦点环；全部弹层从可见转为全部关闭时经 PlayerSurfaceHost 解绑并重绑同一 Player 重建视频表面，防止 ModalBottomSheet 窗口销毁后 SurfaceView 失帧黑屏；在视频时挂载 PlayerView（开启 keepContentOnPlayerReset 防黑屏）并经 onPlayerViewAvailable 暴露与释放引用、按设置（字号、位置、背景与字幕文字颜色经 SubtitleStylePolicy.resolve 得到的前景/背景/边线参数与底部安全比例）向 subtitleView 写入 CaptionStyleCompat 样式、字号与 setBottomPaddingFraction（为空跳过）、渲染 30% 遮罩，叠放手势宿主（透传手势开关与触觉开关）、音频布局（透传外挂歌词行与延迟读取位置 lambda）、缓冲指示器、长按倍速提示条、顶栏与无痕标识、视频中心/底部控制层（含锁定触控入口并透传触觉开关给进度条）、HUD、播完弹层与错误遮罩（错误遮罩按错误类别映射字符串资源主文案，并传入重试、存在下一项时的播放下一个、返回媒体库与原始错误详情），防误触锁定期间隐藏顶栏/控制层/播完与错误弹层并仅在最上层渲染解锁浮层，视频控制层按可见条件淡入缩放，底部控制层含拖动 seek 与无障碍 seek 回调；定时「播完停止」标签取自字符串资源。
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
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
import com.liyifan.oneframe.ui.components.appTopSafeInsets
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanHorizontal
import com.liyifan.oneframe.ui.components.rememberTelevisionOverscanVertical
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.AppPlayerLayout
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun PlayerScreenLayout(
    item: MediaItemEntity,
    state: PlayerUiState,
    ui: PlayerScreenState,
    itemUi: PlayerItemState,
    sleepTimerState: SleepTimerState,
    sleepTimer: PlayerSleepTimerState,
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
) {
    val currentOnPlayerViewAvailable by rememberUpdatedState(onPlayerViewAvailable)
    val rootFocusRequester = remember { FocusRequester() }
    val videoPlayPauseFocusRequester = remember { FocusRequester() }
    val audioPlayPauseFocusRequester = remember { FocusRequester() }
    val keyboardOrTelevisionInput = rememberKeyboardOrTelevisionInput()
    val tvOverscanVertical = rememberTelevisionOverscanVertical()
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
    LaunchedEffect(canRevealControlsByKey, ui.controlsVisible) {
        if (canRevealControlsByKey && !ui.controlsVisible) {
            runCatching { rootFocusRequester.requestFocus() }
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
    val controlsShown = !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null &&
        !isInPip
    val videoControlsVisible = controlsShown && ui.controlsVisible
    val controlsFocusModifier = if (isVideo) {
        Modifier.onFocusChanged { focusState -> ui.controlsHaveFocus = focusState.hasFocus }
    } else {
        Modifier
    }
    LaunchedEffect(isVideo, videoControlsVisible) {
        if (!isVideo || !videoControlsVisible) {
            ui.controlsHaveFocus = false
        }
    }
    // 弹层关闭后把焦点确定性归还主播放/暂停键（TV/键盘），避免弹层窗口销毁后焦点悬空。
    LaunchedEffect(isVideo, videoControlsVisible, keyboardOrTelevisionInput, anySheetVisible) {
        if (isVideo && videoControlsVisible && keyboardOrTelevisionInput && !anySheetVisible) {
            withFrameNanos { }
            runCatching { videoPlayPauseFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(isVideo, item.id, controlsShown, keyboardOrTelevisionInput, anySheetVisible) {
        if (!isVideo && controlsShown && keyboardOrTelevisionInput && !anySheetVisible) {
            withFrameNanos { }
            runCatching { audioPlayPauseFocusRequester.requestFocus() }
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
    val videoControlBackground = Color.Transparent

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
                sleepTimer.remainingText ?: if (SleepTimerPolicy.isEndOfCurrent(sleepTimerState)) {
                    timerEndOfCurrentLabel
                } else {
                    null
                }
            },
            speed = itemUi.speed,
            volumeLevel = ui.volumeLevel,
            isScrubbing = ui.isDraggingSeek,
            onScrubStart = { fraction ->
                ui.isDraggingSeek = true
                ui.dragSeekPositionMs = (fraction * ui.durationMs.coerceAtLeast(0L)).toLong()
                actions.touchControls()
            },
            onScrub = { fraction ->
                ui.dragSeekPositionMs = (fraction * ui.durationMs.coerceAtLeast(0L)).toLong()
            },
            onScrubEnd = {
                if (ui.durationMs > 0L) {
                    val target = ui.dragSeekPositionMs.coerceIn(0L, ui.durationMs)
                    player.seekTo(target)
                    ui.currentPositionMs = target
                }
                ui.isDraggingSeek = false
                actions.touchControls()
            },
            onScrubCancel = {
                ui.isDraggingSeek = false
                ui.dragSeekPositionMs = ui.currentPositionMs
                actions.touchControls()
            },
            onSpeedClick = actions.openSpeedSheet,
            onVolumeClick = actions.openVolumeSheet,
            onTimerClick = actions.openTimerSheet,
            onLockClick = actions.toggleControlsLock,
            modifier = controlModifier,
            darkOverlay = darkOverlay,
            hapticsEnabled = hapticsEnabled,
            onAccessibilitySeek = { fraction ->
                if (ui.durationMs > 0L) {
                    val target = (fraction * ui.durationMs).toLong().coerceIn(0L, ui.durationMs)
                    player.seekTo(target)
                    ui.currentPositionMs = target
                    actions.touchControls()
                }
            },
            scrubPreview = seekPreview,
        )
    }

    Box(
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
                                if (!player.playWhenReady) actions.togglePlayPause()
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
                        event.key.isControlRevealKey() -> {
                        onShowControlsByKey()
                        true
                    }
                    else -> false
                }
            }
            .focusRequester(rootFocusRequester)
            .focusable(interactionSource = remember { MutableInteractionSource() }),
    ) {
        if (isVideo) {
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = false
                        this.keepScreenOn = shouldKeepScreenOn
                        setKeepContentOnPlayerReset(true)
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }.also { createdView ->
                        surfaceHost.playerView = createdView
                        currentOnPlayerViewAvailable(createdView)
                    }
                },
                update = { playerView ->
                    playerView.player = player
                    playerView.keepScreenOn = shouldKeepScreenOn
                    playerView.setKeepContentOnPlayerReset(true)
                    playerView.resizeMode = PlayerResizeModes[ui.resizeIndex].first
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
                        subtitleView.setFractionalTextSize(
                            subtitleStyle.fractionalTextSize,
                            false,
                        )
                        subtitleView.setBottomPaddingFraction(
                            subtitleStyle.position.bottomPaddingFraction,
                        )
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
            AnimatedVisibility(
                visible = videoControlsVisible,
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

        if (!isVideo) {
            AudioPlayerLayout(
                item = item,
                artworkSizeDp = artworkSizeDp,
                isLandscape = isLandscape,
                controlsShown = controlsShown,
                centerControls = { centerControlsContent(appColors.surfaceElevated, appColors.textPrimary) },
                bottomControls = { bottomControlsContent(Modifier, false) },
                lyricsLines = lyricsLines,
                lyricsPositionProvider = { ui.displayedPositionMs() },
            )
        }

        if (ui.isBuffering &&
            !ui.isEnded &&
            ui.playbackErrorCategory == null
        ) {
            CircularProgressIndicator(
                color = if (isVideo) Color.White else appColors.textPrimary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp),
            )
        }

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
            hasActiveTimer = sleepTimerState.isActive,
            isVideo = isVideo,
            controlsVisible = ui.controlsVisible,
            hasPlaybackError = ui.playbackErrorCategory != null,
            incognitoActive = incognitoActive,
            isInPip = isInPip,
            actions = actions,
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
                        .navigationBarsPadding(),
                ) {
                    bottomControlsContent(controlsFocusModifier, true)
                }
            }
        }

        if (isVideo && persistentChrome && !isInPip && !ui.isControlsLocked &&
            !ui.isEnded && ui.playbackErrorCategory == null
        ) {
            PersistentTitleOverlay(item = item, ui = ui)
            PersistentProgressBar(ui = ui)
        }

        PlayerHudOverlay(
            hud = ui.hud,
            visible = !isInPip && !ui.isControlsLocked && ui.hudVisible && ui.hud != null,
        )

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
    }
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
            Text(
                text = item.fileName.ifBlank { item.title },
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
            .height(2.dp)
            .background(MediaOverlayTokens.ProgressTrack),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(2.dp)
                .background(MediaOverlayTokens.ProgressFill),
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
