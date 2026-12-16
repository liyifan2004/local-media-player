/*
[INPUT]: 依赖 Media3 ExoPlayer/PlayerView；依赖 Compose Material3、图标、动画、手势、lifecycle-runtime-compose、WindowInsetsControllerCompat、activity-result；依赖同包 PlayerViewModel、PlayerUiState；依赖 domain（MediaType、DoubleTapAction、PlayerControlMath、PlaybackSpeedPolicy、VolumeGainPolicy、SleepTimerPolicy、SpeedScopePolicy、ScreenLayoutPolicy）、playback（LocalPlaybackEngine、PlaybackService）、ui.settings.LocalAppSettingsRepository、ui.findActivity、ui.MediaFormat、ui.components、ui.theme.appColors
[OUTPUT]: 导出 PlayerRoute 与 PlayerScreen 可组合函数
[POS]: ui/player 的播放页面。复用全局 PlaybackEngine 的 ExoPlayer 并同步前台播放服务；沉浸式系统栏与中性黑色遮罩控制层；自定义进度条、自由倍速底部弹层（预设/滑杆/±0.05x/恢复 1x/作用域标签）、长按 2x 倍速、双击快进快退（步长可配）、亮度/应用内音量 0–200%/横向进度手势与 HUD、音量弹层与软件增益提示（音量结束操作时写入设置持久化）、定时停止弹层与倒计时、画面比例切换、横竖屏自适应（横屏音频左侧封面）、音频封面页、播完与错误弹层、长按/双击触觉反馈；每秒/ON_STOP/切换/离开时落盘进度。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.player

import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.liyifan.localmediaplayer.ui.theme.AppSpacing
import com.liyifan.localmediaplayer.ui.theme.Spacing
import com.liyifan.localmediaplayer.ui.settings.LocalAppSettingsRepository
import com.liyifan.localmediaplayer.playback.PlaybackService
import com.liyifan.localmediaplayer.playback.LocalPlaybackEngine
import com.liyifan.localmediaplayer.domain.VolumeGainPolicy
import com.liyifan.localmediaplayer.domain.SpeedScopePolicy
import com.liyifan.localmediaplayer.domain.SleepTimerState
import com.liyifan.localmediaplayer.domain.SleepTimerPolicy
import com.liyifan.localmediaplayer.domain.SleepTimerOption
import com.liyifan.localmediaplayer.domain.ScreenLayoutPolicy
import com.liyifan.localmediaplayer.domain.PlaybackSpeedPolicy
import com.liyifan.localmediaplayer.domain.DoubleTapAction
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Slider
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Add
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.os.Build
import android.content.pm.PackageManager
import android.Manifest
import com.liyifan.localmediaplayer.ui.theme.appColors

import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.liyifan.localmediaplayer.data.MediaItemEntity
import com.liyifan.localmediaplayer.domain.MediaType
import com.liyifan.localmediaplayer.domain.PlayerControlMath
import com.liyifan.localmediaplayer.ui.components.MediaThumbnail
import com.liyifan.localmediaplayer.ui.components.PlayerGestureHandlers
import com.liyifan.localmediaplayer.ui.components.PlayerGestureLayer
import com.liyifan.localmediaplayer.ui.components.PlayerSeekBar
import com.liyifan.localmediaplayer.ui.findActivity
import com.liyifan.localmediaplayer.ui.formatPlaybackTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt


private data class PlayerHud(
    val icon: ImageVector,
    val text: String,
    val levelFraction: Float? = null,
)

@Composable
fun PlayerRoute(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onOpenDirectory: (folderId: Long, path: String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = uiState
    when {
        state.isLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(appColors.background),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = appColors.accent)
            }
        }

        state.errorMessage != null || state.item == null -> {
            PlayerErrorContent(
                message = state.errorMessage ?: "无法加载媒体",
                onBack = onBack,
            )
        }

        else -> {
            PlayerScreen(
                state = state,
                viewModel = viewModel,
                onBack = onBack,
                onOpenDirectory = onOpenDirectory,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun PlayerScreen(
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
    val currentSettings by rememberUpdatedState(settings)
    val engine = LocalPlaybackEngine.current
    val player = engine.player
    val item = state.item ?: return
    val configuration = LocalConfiguration.current
    val isLandscape = ScreenLayoutPolicy.isLandscape(
        configuration.screenWidthDp.toFloat(),
        configuration.screenHeightDp.toFloat(),
    )
    val seekStepMs = settings.doubleTapSeekStepMs
    val seekStepSeconds = seekStepMs / 1000L

    var isPlaying by remember { mutableStateOf(false) }
    var playWhenReady by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableStateOf(0L) }
    var bufferedPositionMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(item.durationMs) }
    var isEnded by remember { mutableStateOf(false) }
    var endedBySleepTimer by remember { mutableStateOf(false) }
    var playbackErrorMessage by remember { mutableStateOf<String?>(null) }
    var controlsVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var speed by remember(item.id) {
        mutableFloatStateOf(
            SpeedScopePolicy.speedForNewMedia(
                settings.speedScope,
                settings.rememberedSpeed,
            ),
        )
    }
    var longPressHolding by remember { mutableStateOf(false) }
    var speedSheetVisible by remember { mutableStateOf(false) }
    var volumeSheetVisible by remember { mutableStateOf(false) }
    var timerSheetVisible by remember { mutableStateOf(false) }
    var volumeLevel by remember { mutableFloatStateOf(settings.appVolumeLevel) }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekPositionMs by remember { mutableStateOf(0L) }
    var resizeIndex by remember { mutableIntStateOf(0) }
    var hud by remember { mutableStateOf<PlayerHud?>(null) }
    var hudVisible by remember { mutableStateOf(false) }
    var brightnessValue by remember { mutableFloatStateOf(0.5f) }
    var horizontalDragStartPositionMs by remember { mutableStateOf(0L) }
    var verticalMode by remember { mutableStateOf(VerticalMode.NONE) }
    var verticalStartBrightness by remember { mutableFloatStateOf(0.5f) }
    var verticalStartVolumeLevel by remember { mutableFloatStateOf(VolumeGainPolicy.DEFAULT_LEVEL) }
    var sleepTimerOptionKey by rememberSaveable { mutableStateOf<String?>(null) }
    var sleepDeadlineMs by rememberSaveable { mutableStateOf<Long?>(null) }
    var sleepRemainingText by remember { mutableStateOf<String?>(null) }
    val sleepTimerState = SleepTimerState(
        option = sleepTimerOptionKey?.let { key ->
            SleepTimerOption.entries.firstOrNull { it.name == key }
        },
        deadlineElapsedRealtimeMs = sleepDeadlineMs,
    )
    val currentSleepTimerState by rememberUpdatedState(sleepTimerState)

    val speedSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val volumeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val resizeModes = remember {
        listOf(
            AspectRatioFrameLayout.RESIZE_MODE_FIT to "适应屏幕",
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "铺满裁剪",
            AspectRatioFrameLayout.RESIZE_MODE_FILL to "拉伸填充",
        )
    }

    val applyBrightness: (Float) -> Unit = { value ->
        val window = activity?.window
        if (window != null) {
            val attributes = window.attributes
            attributes.screenBrightness = value
            window.attributes = attributes
        }
    }

    val showHud: (PlayerHud) -> Unit = { newHud ->
        hud = newHud
        hudVisible = true
    }

    val applyVolumeLevel: (Float) -> Unit = { level ->
        val clamped = VolumeGainPolicy.clampLevel(level)
        volumeLevel = clamped
        engine.applyVolumeLevel(clamped)
    }

    val applySpeed: (Float, Boolean) -> Unit = { newSpeed, persist ->
        val clamped = PlaybackSpeedPolicy.clamp(newSpeed)
        speed = clamped
        if (!longPressHolding) {
            player.setPlaybackSpeed(clamped)
        }
        if (persist && SpeedScopePolicy.shouldPersistSelectedSpeed(settings.speedScope)) {
            settingsRepository.setRememberedSpeed(clamped)
        }
    }

    val clearSleepTimer = {
        sleepTimerOptionKey = null
        sleepDeadlineMs = null
        sleepRemainingText = null
    }

    val selectSleepTimer: (SleepTimerOption?) -> Unit = { option ->
        if (option == null) {
            clearSleepTimer()
            showHud(PlayerHud(Icons.Rounded.Timer, "已关闭定时停止"))
        } else {
            val now = SystemClock.elapsedRealtime()
            val newState = SleepTimerPolicy.start(option, now)
            sleepTimerOptionKey = option.name
            sleepDeadlineMs = newState.deadlineElapsedRealtimeMs
            sleepRemainingText = newState.deadlineElapsedRealtimeMs?.let { deadline ->
                SleepTimerPolicy.formatRemaining(deadline - now)
            }
            val label = when (option) {
                SleepTimerOption.END_OF_CURRENT -> "播完当前媒体后停止"
                else -> "定时停止 · ${option.durationMinutes} 分钟"
            }
            showHud(PlayerHud(Icons.Rounded.Timer, label))
        }
        timerSheetVisible = false
        interactionTick++
    }

    val shouldKeepScreenOn = item.mediaType == MediaType.VIDEO && settings.keepScreenOnVideo
    DisposableEffect(view, activity, shouldKeepScreenOn) {
        view.keepScreenOn = shouldKeepScreenOn
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness ?: -1f
        if (window != null) {
            val currentWindowBrightness = window.attributes.screenBrightness
            brightnessValue = if (currentWindowBrightness >= 0f) {
                currentWindowBrightness
            } else {
                runCatching {
                    Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
                }.getOrDefault(0.5f).coerceIn(0.01f, 1f)
            }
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

    LaunchedEffect(engine) {
        engine.applyVolumeLevel(volumeLevel)
    }

    LaunchedEffect(item.id) {
        PlaybackService.sync(context, item.title)
    }

    LaunchedEffect(item.id, state.playRequestId) {
        isEnded = false
        endedBySleepTimer = false
        longPressHolding = false
        playbackErrorMessage = null
        isDraggingSeek = false
        currentPositionMs = state.startPositionMs
        bufferedPositionMs = state.startPositionMs
        durationMs = item.durationMs
        engine.applyVolumeLevel(volumeLevel)
        engine.prepareAndPlay(
            uri = item.uri,
            startPositionMs = state.startPositionMs,
            speed = PlaybackSpeedPolicy.effectiveSpeed(speed, false),
        )
        controlsVisible = true
        interactionTick++
    }

    LaunchedEffect(sleepDeadlineMs) {
        val deadline = sleepDeadlineMs
        if (deadline == null) {
            sleepRemainingText = null
            return@LaunchedEffect
        }
        while (isActive) {
            val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            if (remaining <= 0L) {
                player.pause()
                clearSleepTimer()
                showHud(PlayerHud(Icons.Rounded.Timer, "定时结束，已暂停播放"))
                break
            }
            sleepRemainingText = SleepTimerPolicy.formatRemaining(remaining)
            delay(500L)
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    if (SleepTimerPolicy.isEndOfCurrent(currentSleepTimerState)) {
                        clearSleepTimer()
                        endedBySleepTimer = true
                        showHud(PlayerHud(Icons.Rounded.Timer, "当前媒体已播完，定时停止"))
                    }
                    isEnded = true
                    controlsVisible = true
                    hudVisible = false
                    interactionTick++
                    viewModel.recordPosition(player.duration, player.duration)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackErrorMessage = "无法播放此媒体：文件可能已被移动或删除，或格式不受支持。"
                controlsVisible = true
            }
        }
        player.addListener(listener)
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.recordPosition(player.currentPosition, player.duration)
                if (!currentSettings.backgroundPlayback) {
                    player.pause()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            viewModel.recordPosition(player.currentPosition, player.duration)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            player.removeListener(listener)
            engine.stopAndClear()
            PlaybackService.stop(context)
        }
    }

    LaunchedEffect(player, item.id, state.playRequestId) {
        var lastSavedAt = 0L
        while (isActive) {
            isPlaying = player.isPlaying
            playWhenReady = player.playWhenReady
            isBuffering = player.playbackState == Player.STATE_BUFFERING
            val playerDuration = player.duration
            if (playerDuration > 0L) durationMs = playerDuration
            bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L)
            if (!isDraggingSeek) {
                currentPositionMs = player.currentPosition.coerceAtLeast(0L)
            }
            val now = SystemClock.elapsedRealtime()
            if (player.isPlaying && now - lastSavedAt >= 1_000L) {
                viewModel.recordPosition(player.currentPosition, player.duration)
                lastSavedAt = now
            }
            delay(200L)
        }
    }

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
    ) {
        if (controlsVisible &&
            isPlaying &&
            !isEnded &&
            !speedSheetVisible &&
            !volumeSheetVisible &&
            !timerSheetVisible &&
            !longPressHolding &&
            playbackErrorMessage == null &&
            item.mediaType == MediaType.VIDEO
        ) {
            delay(3_500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(hud, hudVisible) {
        if (hudVisible) {
            delay(1_100L)
            hudVisible = false
        }
    }

    DisposableEffect(
        controlsVisible,
        isEnded,
        playbackErrorMessage,
        speedSheetVisible,
        volumeSheetVisible,
        timerSheetVisible,
        longPressHolding,
        item.mediaType,
        activity,
        view,
    ) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            val shouldHideSystemBars = item.mediaType == MediaType.VIDEO &&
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

    DisposableEffect(activity, view) {
        val window = activity?.window
        onDispose {
            if (window != null) {
                WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    fun touchControls() {
        interactionTick++
    }

    val seekTo: (Long, Long) -> Unit = { targetMs, deltaForHud ->
        val safeDuration = durationMs.coerceAtLeast(0L)
        if (safeDuration > 0L) {
            val target = targetMs.coerceIn(0L, safeDuration)
            player.seekTo(target)
            currentPositionMs = target
            val label = when {
                deltaForHud > 0L -> "快进 ${deltaForHud / 1000} 秒"
                deltaForHud < 0L -> "快退 ${-deltaForHud / 1000} 秒"
                else -> formatPlaybackTime(target)
            }
            showHud(
                PlayerHud(
                    icon = if (deltaForHud < 0L) Icons.Rounded.FastRewind else Icons.Rounded.FastForward,
                    text = label,
                ),
            )
        }
        touchControls()
    }

    val togglePlayPause: () -> Unit = {
        if (isEnded) {
            viewModel.replayCurrent()
        } else {
            if (player.playWhenReady) player.pause() else player.play()
            touchControls()
        }
    }

    val goPrevious: () -> Unit = {
        viewModel.recordPosition(player.currentPosition, player.duration)
        viewModel.playPrevious()
    }

    val goNext: () -> Unit = {
        viewModel.recordPosition(player.currentPosition, player.duration)
        viewModel.playNext()
    }

    val displayedPositionMs = if (isDraggingSeek) dragSeekPositionMs else currentPositionMs
    val controlsShown = controlsVisible && !isEnded && playbackErrorMessage == null
    val artworkSizeDp = ScreenLayoutPolicy.audioArtworkSizeDp(
        configuration.screenWidthDp.toFloat(),
        configuration.screenHeightDp.toFloat(),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (item.mediaType == MediaType.AUDIO) appColors.background else Color.Black),
    ) {
        if (item.mediaType == MediaType.VIDEO) {
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = false
                        this.keepScreenOn = shouldKeepScreenOn
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                update = { playerView ->
                    playerView.player = player
                    playerView.keepScreenOn = shouldKeepScreenOn
                    playerView.resizeMode = resizeModes[resizeIndex].first
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AudioArtwork(
                item = item,
                artworkSizeDp = artworkSizeDp,
                isLandscape = isLandscape,
                modifier = if (isLandscape) {
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = Spacing.s36)
                } else {
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = Spacing.s104)
                },
            )
        }

        PlayerGestureLayer(
            handlers = PlayerGestureHandlers(
                onTap = {
                    controlsVisible = !controlsVisible
                    interactionTick++
                },
                onDoubleTap = { position, width ->
                    when (PlayerControlMath.resolveDoubleTapAction(position.x, width)) {
                        DoubleTapAction.REWIND -> {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            seekTo(player.currentPosition - seekStepMs, -seekStepMs)
                        }

                        DoubleTapAction.FORWARD -> {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            seekTo(player.currentPosition + seekStepMs, seekStepMs)
                        }

                        DoubleTapAction.TOGGLE_PLAY -> togglePlayPause()
                    }
                },
                onLongPressStart = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    longPressHolding = true
                    player.setPlaybackSpeed(PlaybackSpeedPolicy.effectiveSpeed(speed, true))
                    interactionTick++
                },
                onLongPressEnd = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    longPressHolding = false
                    player.setPlaybackSpeed(speed)
                    showHud(PlayerHud(Icons.Rounded.Speed, "恢复 ${PlaybackSpeedPolicy.format(speed)} 倍速"))
                    interactionTick++
                },
                onHorizontalDragStart = {
                    horizontalDragStartPositionMs = player.currentPosition.coerceAtLeast(0L)
                    isDraggingSeek = true
                    dragSeekPositionMs = horizontalDragStartPositionMs
                    touchControls()
                },
                onHorizontalDrag = { dxFraction ->
                    val target = PlayerControlMath.seekTargetMs(
                        startPositionMs = horizontalDragStartPositionMs,
                        durationMs = durationMs,
                        dxFraction = dxFraction,
                    )
                    dragSeekPositionMs = target
                    showHud(
                        PlayerHud(
                            icon = Icons.Rounded.FastForward,
                            text = "${formatPlaybackTime(target)} / ${formatPlaybackTime(durationMs)}",
                        ),
                    )
                },
                onHorizontalDragEnd = {
                    if (durationMs > 0L) {
                        val target = dragSeekPositionMs.coerceIn(0L, durationMs)
                        player.seekTo(target)
                        currentPositionMs = target
                    }
                    isDraggingSeek = false
                    touchControls()
                },
                onVerticalDragStart = { isLeftHalf ->
                    if (isLeftHalf) {
                        verticalMode = VerticalMode.BRIGHTNESS
                        verticalStartBrightness = brightnessValue
                        showHud(
                            PlayerHud(
                                icon = Icons.Rounded.WbSunny,
                                text = "${(brightnessValue * 100f).roundToInt()}%",
                                levelFraction = brightnessValue,
                            ),
                        )
                    } else {
                        verticalMode = VerticalMode.VOLUME
                        verticalStartVolumeLevel = volumeLevel
                        showHud(
                            PlayerHud(
                                icon = Icons.Rounded.VolumeUp,
                                text = "音量 ${VolumeGainPolicy.percentLabel(volumeLevel)}",
                                levelFraction = volumeLevel / VolumeGainPolicy.MAX_LEVEL,
                            ),
                        )
                    }
                    touchControls()
                },
                onVerticalDrag = { dyFraction ->
                    when (verticalMode) {
                        VerticalMode.BRIGHTNESS -> {
                            val newValue = PlayerControlMath.adjustBrightness(verticalStartBrightness, dyFraction)
                            brightnessValue = newValue
                            applyBrightness(newValue)
                            showHud(
                                PlayerHud(
                                    icon = Icons.Rounded.WbSunny,
                                    text = "${(newValue * 100f).roundToInt()}%",
                                    levelFraction = newValue,
                                ),
                            )
                        }

                        VerticalMode.VOLUME -> {
                            val newLevel = VolumeGainPolicy.adjustByDrag(verticalStartVolumeLevel, dyFraction)
                            applyVolumeLevel(newLevel)
                            showHud(
                                PlayerHud(
                                    icon = Icons.Rounded.VolumeUp,
                                    text = "音量 ${VolumeGainPolicy.percentLabel(newLevel)}",
                                    levelFraction = newLevel / VolumeGainPolicy.MAX_LEVEL,
                                ),
                            )
                        }

                        VerticalMode.NONE -> Unit
                    }
                },
                onVerticalDragEnd = {
                    if (verticalMode == VerticalMode.VOLUME) {
                        settingsRepository.setAppVolumeLevel(volumeLevel)
                    }
                    verticalMode = VerticalMode.NONE
                    touchControls()
                },
            ),
            modifier = Modifier.matchParentSize(),
        )

        if (isBuffering && !isEnded && !controlsVisible && playbackErrorMessage == null) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp),
            )
        }

        AnimatedVisibility(
            visible = longPressHolding,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = Spacing.s64),
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(160)),
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.68f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, appColors.glassBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = appColors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(Spacing.s8))
                    Text(
                        text = "${PlaybackSpeedPolicy.format(PlaybackSpeedPolicy.LONG_PRESS_SPEED)} 倍速播放中 · 松手恢复",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        val topBarVisible = (controlsVisible || item.mediaType == MediaType.AUDIO) && playbackErrorMessage == null
        AnimatedVisibility(
            visible = topBarVisible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
        ) {
            TopBarOverlay(
                item = item,
                isLandscape = isLandscape,
                hasActiveTimer = sleepTimerState.isActive,
                onBack = onBack,
                onTimerClick = {
                    timerSheetVisible = true
                    touchControls()
                },
                onCycleResize = {
                    resizeIndex = (resizeIndex + 1) % resizeModes.size
                    showHud(PlayerHud(icon = Icons.Rounded.AspectRatio, text = "画面 · ${resizeModes[resizeIndex].second}"))
                    touchControls()
                },
                onOpenDirectory = { onOpenDirectory(item.folderId, item.parentPath) },
            )
        }

        AnimatedVisibility(
            visible = controlsShown && controlsVisible,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(tween(160)) + scaleIn(tween(180), initialScale = 0.92f),
            exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.94f),
        ) {
            CenterControls(
                isPlaying = playWhenReady,
                hasPrevious = state.hasPrevious,
                hasNext = state.hasNext,
                stepMs = seekStepMs,
                onPrevious = goPrevious,
                onRewind = { seekTo(player.currentPosition - seekStepMs, -seekStepMs) },
                onTogglePlayPause = togglePlayPause,
                onForward = { seekTo(player.currentPosition + seekStepMs, seekStepMs) },
                onNext = goNext,
            )
        }

        AnimatedVisibility(
            visible = controlsShown && controlsVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
        ) {
            BottomControls(
                displayedPositionMs = displayedPositionMs,
                bufferedPositionMs = bufferedPositionMs,
                durationMs = durationMs,
                speed = speed,
                volumeLevel = volumeLevel,
                timerLabel = sleepRemainingText ?: if (sleepTimerState.isActive) "播完停止" else null,
                isDraggingSeek = isDraggingSeek,
                onScrubStart = { fraction ->
                    isDraggingSeek = true
                    dragSeekPositionMs = (fraction * durationMs.coerceAtLeast(0L)).toLong()
                    touchControls()
                },
                onScrub = { fraction ->
                    dragSeekPositionMs = (fraction * durationMs.coerceAtLeast(0L)).toLong()
                },
                onScrubEnd = {
                    if (durationMs > 0L) {
                        val target = dragSeekPositionMs.coerceIn(0L, durationMs)
                        player.seekTo(target)
                        currentPositionMs = target
                    }
                    isDraggingSeek = false
                    touchControls()
                },
                onSpeedClick = {
                    speedSheetVisible = true
                    touchControls()
                },
                onVolumeClick = {
                    volumeSheetVisible = true
                    touchControls()
                },
                onTimerClick = {
                    timerSheetVisible = true
                    touchControls()
                },
            )
        }

        AnimatedVisibility(
            visible = hudVisible && hud != null,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-Spacing.s112)),
            enter = fadeIn(tween(130)) + scaleIn(tween(150), initialScale = 0.9f),
            exit = fadeOut(tween(180)),
        ) {
            hud?.let { currentHud ->
                HudPill(hud = currentHud)
            }
        }

        AnimatedVisibility(
            visible = isEnded && playbackErrorMessage == null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(160)),
        ) {
            EndedOverlay(
                item = item,
                hasNext = state.hasNext && !endedBySleepTimer,
                onReplay = { viewModel.replayCurrent() },
                onNext = goNext,
                onBack = onBack,
            )
        }

        playbackErrorMessage?.let { message ->
            ErrorOverlay(
                message = message,
                onBack = onBack,
            )
        }

        if (speedSheetVisible) {
            ModalBottomSheet(
                onDismissRequest = {
                    speedSheetVisible = false
                    touchControls()
                },
                sheetState = speedSheetState,
                containerColor = appColors.surfaceElevated,
                dragHandle = { BottomSheetDefaults.DragHandle(color = appColors.glassStrong) },
            ) {
                SpeedSheetContent(
                    currentSpeed = speed,
                    speedScopeLabel = if (SpeedScopePolicy.shouldPersistSelectedSpeed(settings.speedScope)) {
                        "全局记住倍速"
                    } else {
                        "仅当前音视频"
                    },
                    onPreview = { option -> applySpeed(option, false) },
                    onCommit = { option ->
                        applySpeed(option, true)
                        showHud(PlayerHud(icon = Icons.Rounded.Speed, text = "倍速 ${PlaybackSpeedPolicy.format(option)}"))
                        touchControls()
                    },
                    onClose = {
                        speedSheetVisible = false
                        touchControls()
                    },
                )
            }
        }

        if (volumeSheetVisible) {
            ModalBottomSheet(
                onDismissRequest = {
                    volumeSheetVisible = false
                    touchControls()
                },
                sheetState = volumeSheetState,
                containerColor = appColors.surfaceElevated,
                dragHandle = { BottomSheetDefaults.DragHandle(color = appColors.glassStrong) },
            ) {
                VolumeSheetContent(
                    level = volumeLevel,
                    onLevelChange = { level ->
                        applyVolumeLevel(level)
                        showHud(
                            PlayerHud(
                                icon = Icons.Rounded.VolumeUp,
                                text = "音量 ${VolumeGainPolicy.percentLabel(level)}",
                                levelFraction = level / VolumeGainPolicy.MAX_LEVEL,
                            ),
                        )
                    },
                    onCommit = { level -> settingsRepository.setAppVolumeLevel(level) },
                    onDismiss = {
                        settingsRepository.setAppVolumeLevel(volumeLevel)
                        volumeSheetVisible = false
                        touchControls()
                    },
                )
            }
        }

        if (timerSheetVisible) {
            ModalBottomSheet(
                onDismissRequest = {
                    timerSheetVisible = false
                    touchControls()
                },
                sheetState = timerSheetState,
                containerColor = appColors.surfaceElevated,
                dragHandle = { BottomSheetDefaults.DragHandle(color = appColors.glassStrong) },
            ) {
                SleepTimerSheetContent(
                    activeOption = sleepTimerState.option,
                    onSelect = selectSleepTimer,
                )
            }
        }
    }
}

private enum class VerticalMode { NONE, BRIGHTNESS, VOLUME }

@Composable
private fun AudioArtwork(
    item: MediaItemEntity,
    artworkSizeDp: Int,
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
) {
    val columnModifier = if (isLandscape) {
        modifier.width(240.dp)
    } else {
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s40)
    }
    Column(
        modifier = columnModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size((artworkSizeDp + 52).dp),
            contentAlignment = Alignment.Center,
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.size(artworkSizeDp.dp),
                shape = RoundedCornerShape(if (isLandscape) 28.dp else 36.dp),
                iconSize = if (isLandscape) 52.dp else 72.dp,
            )
        }
        Spacer(modifier = Modifier.height(if (isLandscape) 4.dp else 8.dp))
        Text(
            text = item.title,
            style = if (isLandscape) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.headlineSmall
            },
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.s4))
        Text(
            text = item.relativePath,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.62f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TopBarOverlay(
    item: MediaItemEntity,
    isLandscape: Boolean,
    hasActiveTimer: Boolean,
    onBack: () -> Unit,
    onTimerClick: () -> Unit,
    onCycleResize: () -> Unit,
    onOpenDirectory: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.72f),
                        Color.Black.copy(alpha = 0.3f),
                        Color.Transparent,
                    ),
                ),
            )
            .statusBarsPadding()
            .padding(horizontal = if (isLandscape) 16.dp else 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassCircleButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "返回",
            onClick = onBack,
            size = 40.dp,
            iconSize = 20.dp,
        )
        Spacer(Modifier.width(Spacing.s12))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = item.relativePath,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.66f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(Spacing.s8))
        GlassCircleButton(
            icon = Icons.Rounded.Timer,
            contentDescription = if (hasActiveTimer) "定时停止（进行中）" else "定时停止",
            onClick = onTimerClick,
            size = 40.dp,
            iconSize = 20.dp,
            tint = if (hasActiveTimer) appColors.accent else Color.White,
        )
        if (item.mediaType == MediaType.VIDEO) {
            Spacer(Modifier.width(Spacing.s8))
            GlassCircleButton(
                icon = Icons.Rounded.AspectRatio,
                contentDescription = "切换画面比例",
                onClick = onCycleResize,
                size = 40.dp,
                iconSize = 20.dp,
            )
        }
        Spacer(Modifier.width(Spacing.s8))
        Surface(
            shape = CircleShape,
            color = Color(0xCC0B1118),
            border = BorderStroke(1.dp, appColors.glassBorder),
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpenDirectory),
        ) {
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .padding(horizontal = Spacing.s12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(Spacing.s4))
                Text(
                    text = "目录",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
    tint: Color = Color.White,
    background: Color = Color(0xCC0B1118),
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (enabled) background else background.copy(alpha = 0.16f))
            .border(1.dp, if (enabled) appColors.glassBorder else Color.Transparent, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint.copy(alpha = if (enabled) 1f else 0.32f),
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun CenterControls(
    isPlaying: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    stepMs: Long,
    onPrevious: () -> Unit,
    onRewind: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onForward: () -> Unit,
    onNext: () -> Unit,
) {
    val stepSeconds = stepMs / 1000L
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
    ) {
        GlassCircleButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = "上一个",
            onClick = onPrevious,
            enabled = hasPrevious,
            size = 48.dp,
            iconSize = 24.dp,
        )
        GlassCircleButton(
            icon = Icons.Rounded.FastRewind,
            contentDescription = "快退 $stepSeconds 秒",
            onClick = onRewind,
            size = 52.dp,
            iconSize = 28.dp,
        )
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.95f))
                .border(1.dp, Color.White, CircleShape)
                .clickable(onClick = onTogglePlayPause),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "暂停" else "播放",
                tint = Color(0xFF071018),
                modifier = Modifier.size(44.dp),
            )
        }
        GlassCircleButton(
            icon = Icons.Rounded.FastForward,
            contentDescription = "快进 $stepSeconds 秒",
            onClick = onForward,
            size = 52.dp,
            iconSize = 28.dp,
        )
        GlassCircleButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = "下一个",
            onClick = onNext,
            enabled = hasNext,
            size = 48.dp,
            iconSize = 24.dp,
        )
    }
}

@Composable
private fun BottomControls(
    displayedPositionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    speed: Float,
    volumeLevel: Float,
    timerLabel: String?,
    isDraggingSeek: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onSpeedClick: () -> Unit,
    onVolumeClick: () -> Unit,
    onTimerClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.55f),
                        Color.Black.copy(alpha = 0.9f),
                    ),
                ),
            )
            .navigationBarsPadding()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .padding(top = Spacing.s12, bottom = Spacing.s8),
    ) {
        PlayerSeekBar(
            positionMs = displayedPositionMs,
            bufferedPositionMs = bufferedPositionMs,
            durationMs = durationMs,
            isScrubbing = isDraggingSeek,
            onScrubStart = onScrubStart,
            onScrub = onScrub,
            onScrubEnd = onScrubEnd,
        )
        Spacer(Modifier.height(Spacing.s4))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatPlaybackTime(displayedPositionMs),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
            Text(
                text = "  /  ${formatPlaybackTime(durationMs)}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.55f),
            )
            Spacer(modifier = Modifier.weight(1f))
            timerLabel?.let { label ->
                Surface(
                    shape = CircleShape,
                    color = Color(0xCC0B1118),
                    border = BorderStroke(1.dp, appColors.glassBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onTimerClick),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.s8, vertical = Spacing.s8),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "定时停止",
                            tint = appColors.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(Spacing.s4))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
                Spacer(Modifier.width(Spacing.s8))
            }
            Surface(
                shape = CircleShape,
                color = Color(0xCC0B1118),
                border = BorderStroke(1.dp, appColors.glassBorder),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onVolumeClick),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "播放音量",
                        tint = if (volumeLevel > 1f) appColors.accentWarm else appColors.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(Spacing.s4))
                    Text(
                        text = VolumeGainPolicy.percentLabel(volumeLevel),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
            Spacer(Modifier.width(Spacing.s8))
            Surface(
                shape = CircleShape,
                color = Color(0xCC0B1118),
                border = BorderStroke(1.dp, appColors.glassBorder),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onSpeedClick),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = "播放速度",
                        tint = appColors.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(Spacing.s4))
                    Text(
                        text = PlaybackSpeedPolicy.format(speed),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun HudPill(hud: PlayerHud) {
    Surface(
        color = Color.Black.copy(alpha = 0.7f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, appColors.glassBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = hud.icon,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(Spacing.s12))
            hud.levelFraction?.let { fraction ->
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(appColors.accent),
                    )
                }
                Spacer(Modifier.width(Spacing.s12))
            }
            Text(
                text = hud.text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeedSheetContent(
    currentSpeed: Float,
    speedScopeLabel: String,
    onPreview: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    onClose: () -> Unit,
) {
    var draftSpeed by remember(currentSpeed) { mutableFloatStateOf(currentSpeed) }
    fun preview(value: Float) {
        val clamped = PlaybackSpeedPolicy.clamp(value)
        draftSpeed = clamped
        onPreview(clamped)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = AppSpacing.sheetHorizontal, end = AppSpacing.sheetHorizontal, bottom = AppSpacing.sheetBottom),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "播放速度",
                style = MaterialTheme.typography.titleLarge,
                color = appColors.textPrimary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(Spacing.s12))
            Surface(
                shape = CircleShape,
                color = appColors.accentContainer,
            ) {
                Text(
                    text = speedScopeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.onAccentContainer,
                    modifier = Modifier.padding(horizontal = Spacing.s8, vertical = Spacing.s4),
                )
            }
        }
        Spacer(Modifier.height(Spacing.s4))
        Text(
            text = "0.25x – 4x 自由微调，步进 0.05x；长按画面临时 2x 倍速，松手恢复",
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(Spacing.s16))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RoundStepButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "降低 0.05x 倍速",
                onClick = {
                    val next = PlaybackSpeedPolicy.stepDown(draftSpeed)
                    preview(next)
                    onCommit(next)
                },
            )
            Text(
                text = PlaybackSpeedPolicy.format(draftSpeed),
                style = MaterialTheme.typography.displaySmall,
                color = appColors.textPrimary,
                fontWeight = FontWeight.Bold,
            )
            RoundStepButton(
                icon = Icons.Rounded.Add,
                contentDescription = "提高 0.05x 倍速",
                onClick = {
                    val next = PlaybackSpeedPolicy.stepUp(draftSpeed)
                    preview(next)
                    onCommit(next)
                },
            )
        }
        Slider(
            value = draftSpeed,
            onValueChange = { preview(it) },
            onValueChangeFinished = { onCommit(draftSpeed) },
            valueRange = PlaybackSpeedPolicy.MIN_SPEED..PlaybackSpeedPolicy.MAX_SPEED,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = appColors.accent,
                inactiveTrackColor = appColors.surfaceHigh,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Spacing.s4))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            verticalArrangement = Arrangement.spacedBy(Spacing.s8),
        ) {
            PlaybackSpeedPolicy.PRESET_SPEEDS.forEach { option ->
                val selected = kotlin.math.abs(option - draftSpeed) < 0.005f
                Surface(
                    shape = CircleShape,
                    color = if (selected) appColors.accent else appColors.surfaceHigh,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) appColors.accent else appColors.glassBorder,
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            preview(option)
                            onCommit(option)
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s8),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = appColors.onAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(Spacing.s4))
                        }
                        Text(
                            text = PlaybackSpeedPolicy.format(option),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) appColors.onAccent else appColors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(Spacing.s16))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = appColors.surfaceHigh,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        preview(1f)
                        onCommit(1f)
                    },
            ) {
                Text(
                    text = "恢复 1x",
                    style = MaterialTheme.typography.labelMedium,
                    color = appColors.textSecondary,
                    modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s8),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "完成",
                style = MaterialTheme.typography.labelLarge,
                color = appColors.accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClose)
                    .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
            )
        }
    }
}

@Composable
private fun RoundStepButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(appColors.surfaceHigh)
            .border(1.dp, appColors.glassBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = appColors.textPrimary,
            modifier = Modifier.size(24.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VolumeSheetContent(
    level: Float,
    onLevelChange: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = AppSpacing.sheetHorizontal, end = AppSpacing.sheetHorizontal, bottom = AppSpacing.sheetBottom),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "播放音量",
                style = MaterialTheme.typography.titleLarge,
                color = appColors.textPrimary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(Spacing.s12))
            if (level > 1f) {
                Surface(shape = CircleShape, color = appColors.accentContainer) {
                    Text(
                        text = "软件增益生效中",
                        style = MaterialTheme.typography.labelSmall,
                        color = appColors.onAccentContainer,
                        modifier = Modifier.padding(horizontal = Spacing.s8, vertical = Spacing.s4),
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.s4))
        Text(
            text = "应用内独立音量 0–200%：可低于系统最小音量，也可超过系统最大音量进行增益",
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(Spacing.s16))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = VolumeGainPolicy.percentLabel(level),
                style = MaterialTheme.typography.displaySmall,
                color = if (level > 1f) appColors.accentWarm else appColors.textPrimary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = if (level > 1f) {
                    "增益 ×${String.format(java.util.Locale.US, "%.2f", level)}"
                } else {
                    "标准范围"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (level > 1f) appColors.accentWarm else appColors.textSecondary,
            )
        }
        Slider(
            value = level,
            onValueChange = onLevelChange,
            onValueChangeFinished = { onCommit(level) },
            valueRange = VolumeGainPolicy.MIN_LEVEL..VolumeGainPolicy.MAX_LEVEL,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = if (level > 1f) appColors.accentWarm else appColors.accent,
                inactiveTrackColor = appColors.surfaceHigh,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Spacing.s4))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            verticalArrangement = Arrangement.spacedBy(Spacing.s8),
        ) {
            listOf(0f, 0.5f, 1f, 1.5f, 2f).forEach { option ->
                val selected = kotlin.math.abs(option - level) < 0.005f
                Surface(
                    shape = CircleShape,
                    color = if (selected) appColors.accent else appColors.surfaceHigh,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) appColors.accent else appColors.glassBorder,
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            onLevelChange(option)
                            onCommit(option)
                        },
                ) {
                    Text(
                        text = VolumeGainPolicy.percentLabel(option),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) appColors.onAccent else appColors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s8),
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.s16))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "系统音量仍由手机音量键控制，应用内音量在其基础上叠加",
                style = MaterialTheme.typography.labelSmall,
                color = appColors.textTertiary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "完成",
                style = MaterialTheme.typography.labelLarge,
                color = appColors.accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
            )
        }
    }
}

@Composable
private fun SleepTimerSheetContent(
    activeOption: SleepTimerOption?,
    onSelect: (SleepTimerOption?) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = AppSpacing.sheetHorizontal, end = AppSpacing.sheetHorizontal, bottom = AppSpacing.sheetBottom),
    ) {
        Text(
            text = "定时停止播放",
            style = MaterialTheme.typography.titleLarge,
            color = appColors.textPrimary,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(Spacing.s4))
        Text(
            text = "到点自动暂停，适合睡前或长时间收听；息屏后依然生效",
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(Spacing.s16))
        val choices = listOf(
            Triple(SleepTimerOption.FIFTEEN, "15 分钟后停止", "短暂休息"),
            Triple(SleepTimerOption.THIRTY, "30 分钟后停止", "小憩片刻"),
            Triple(SleepTimerOption.FORTY_FIVE, "45 分钟后停止", "一集剧的长度"),
            Triple(SleepTimerOption.SIXTY, "60 分钟后停止", "一小时安心听"),
            Triple(SleepTimerOption.END_OF_CURRENT, "播完当前媒体后停止", "不打断正在观看的内容"),
        )
        choices.forEach { (option, title, subtitle) ->
            TimerOptionRow(
                title = title,
                subtitle = subtitle,
                selected = activeOption == option,
                onClick = { onSelect(option) },
            )
            Spacer(Modifier.height(Spacing.s8))
        }
        if (activeOption != null) {
            Spacer(Modifier.height(Spacing.s4))
            TimerOptionRow(
                title = "关闭定时",
                subtitle = "取消当前的定时停止设置",
                selected = false,
                isDismiss = true,
                onClick = { onSelect(null) },
            )
        }
    }
}

@Composable
private fun TimerOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    isDismiss: Boolean = false,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = if (selected) appColors.accentContainer else appColors.surfaceHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) appColors.accent else appColors.glassBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s16, vertical = Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDismiss) appColors.error else appColors.textPrimary,
                )
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "已选中",
                    tint = appColors.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun EndedOverlay(
    item: MediaItemEntity,
    hasNext: Boolean,
    onReplay: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .padding(horizontal = Spacing.s32),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = appColors.surfaceElevated,
            border = BorderStroke(1.dp, appColors.glassBorder),
            modifier = Modifier.widthIn(max = 460.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.s24),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "播放完毕",
                    style = MaterialTheme.typography.headlineSmall,
                    color = appColors.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(Spacing.s8))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = appColors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s24))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s12)) {
                    OutlinedButton(
                        onClick = onReplay,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, appColors.glassStrong),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(Spacing.s4))
                        Text("重新播放", color = appColors.textPrimary)
                    }
                    if (hasNext) {
                        Button(onClick = onNext, shape = RoundedCornerShape(16.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(Spacing.s4))
                            Text("播放下一个", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(onClick = onBack, shape = RoundedCornerShape(16.dp)) {
                            Text("返回媒体库", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorOverlay(
    message: String,
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.84f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .padding(horizontal = Spacing.s32),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = appColors.surfaceElevated,
            border = BorderStroke(1.dp, appColors.glassBorder),
            modifier = Modifier.widthIn(max = 460.dp),
        ) {
            Column(
                modifier = Modifier.padding(Spacing.s24),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "播放遇到问题",
                    style = MaterialTheme.typography.titleLarge,
                    color = appColors.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(Spacing.s12))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = appColors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Spacing.s24))
                Button(onClick = onBack, shape = RoundedCornerShape(16.dp)) {
                    Text("返回媒体库", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PlayerErrorContent(
    message: String,
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appColors.background)
            .padding(horizontal = Spacing.s32),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = appColors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Spacing.s24))
            Button(onClick = onBack, shape = RoundedCornerShape(16.dp)) {
                Text("返回媒体库")
            }
        }
    }
}
