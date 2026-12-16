/*
[INPUT]: 依赖 Media3 ExoPlayer、PlayerView；依赖 Compose Material3、图标、动画、手势、lifecycle-runtime-compose、WindowInsetsControllerCompat；依赖同包 PlayerViewModel、PlayerUiState；依赖 domain.MediaType、PlayerControlMath、ui.findActivity、ui.MediaFormat、ui.components（MediaThumbnail、PlayerSeekBar、PlayerGestureLayer）、ui.theme 颜色
[OUTPUT]: 导出 PlayerRoute 与 PlayerScreen 可组合函数
[POS]: ui/player 的播放页面。ExoPlayer 驱动视频/音频，沉浸式全屏 + 玻璃质感自绘控制层：播放暂停、快退/快进 10 秒、自定义渐变进度条、倍速底部弹层、上一个/下一个、重播、画面比例切换与进入所在目录；手势支持单击、双击快进快退、横向拖动预览进度、左右半屏纵向调节亮度/音量；音频显示封面与标题；每秒与离开页面时落盘进度。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.player

import android.media.AudioManager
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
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
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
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
import com.liyifan.localmediaplayer.ui.formatPlaybackSpeed
import com.liyifan.localmediaplayer.ui.formatPlaybackTime
import com.liyifan.localmediaplayer.ui.theme.AppAccent
import com.liyifan.localmediaplayer.ui.theme.AppAccentBlue
import com.liyifan.localmediaplayer.ui.theme.AppAccentGradient
import com.liyifan.localmediaplayer.ui.theme.AppBackground
import com.liyifan.localmediaplayer.ui.theme.AppGlassBorder
import com.liyifan.localmediaplayer.ui.theme.AppGlassStrong
import com.liyifan.localmediaplayer.ui.theme.AppSurfaceElevated
import com.liyifan.localmediaplayer.ui.theme.AppSurfaceHigh
import com.liyifan.localmediaplayer.ui.theme.AppTextPrimary
import com.liyifan.localmediaplayer.ui.theme.AppTextSecondary
import com.liyifan.localmediaplayer.ui.theme.AppTextTertiary
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

private val SPEED_OPTIONS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 3f)
private const val SEEK_STEP_MS = 10_000L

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
                    .background(AppBackground),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = AppAccent)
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
    val audioManager = remember(context) { context.getSystemService(AudioManager::class.java) }
    val item = state.item ?: return

    val player = remember { ExoPlayer.Builder(context).build() }

    var isPlaying by remember { mutableStateOf(false) }
    var playWhenReady by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableStateOf(0L) }
    var bufferedPositionMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(item.durationMs) }
    var isEnded by remember { mutableStateOf(false) }
    var playbackErrorMessage by remember { mutableStateOf<String?>(null) }
    var controlsVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var speed by remember { mutableFloatStateOf(1f) }
    var speedSheetVisible by remember { mutableStateOf(false) }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekPositionMs by remember { mutableStateOf(0L) }
    var resizeIndex by remember { mutableIntStateOf(0) }
    var hud by remember { mutableStateOf<PlayerHud?>(null) }
    var hudVisible by remember { mutableStateOf(false) }
    var brightnessValue by remember { mutableFloatStateOf(0.5f) }
    var horizontalDragStartPositionMs by remember { mutableStateOf(0L) }
    var verticalMode by remember { mutableStateOf(VerticalMode.NONE) }
    var verticalStartBrightness by remember { mutableFloatStateOf(0.5f) }
    var verticalStartVolumeIndex by remember { mutableIntStateOf(0) }
    var verticalMaxVolume by remember { mutableIntStateOf(0) }
    val speedSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    DisposableEffect(view, activity) {
        view.keepScreenOn = true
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

    LaunchedEffect(item.id, state.playRequestId) {
        isEnded = false
        playbackErrorMessage = null
        isDraggingSeek = false
        currentPositionMs = state.startPositionMs
        bufferedPositionMs = state.startPositionMs
        durationMs = item.durationMs
        player.setMediaItem(MediaItem.fromUri(item.uri), state.startPositionMs)
        player.setPlaybackSpeed(speed)
        player.prepare()
        player.playWhenReady = true
        controlsVisible = true
        interactionTick++
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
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
                player.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            viewModel.recordPosition(player.currentPosition, player.duration)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            player.removeListener(listener)
            player.release()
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

    LaunchedEffect(controlsVisible, isPlaying, interactionTick, speedSheetVisible, isEnded, playbackErrorMessage) {
        if (controlsVisible &&
            isPlaying &&
            !isEnded &&
            !speedSheetVisible &&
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

    DisposableEffect(controlsVisible, isEnded, playbackErrorMessage, speedSheetVisible, item.mediaType, activity, view) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            val shouldHideSystemBars = item.mediaType == MediaType.VIDEO &&
                !controlsVisible &&
                !isEnded &&
                playbackErrorMessage == null &&
                !speedSheetVisible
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
                    icon = when {
                        deltaForHud < 0L -> Icons.Rounded.Replay10
                        deltaForHud > 0L -> Icons.Rounded.Forward10
                        else -> Icons.Rounded.FastForward
                    },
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (item.mediaType == MediaType.AUDIO) {
                    Brush.verticalGradient(listOf(Color(0xFF13233B), Color(0xFF0A101B), Color(0xFF05080D)))
                } else {
                    Brush.verticalGradient(listOf(Color.Black, Color.Black))
                },
            ),
    ) {
        if (item.mediaType == MediaType.VIDEO) {
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = false
                        keepScreenOn = true
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                update = { playerView ->
                    playerView.player = player
                    playerView.resizeMode = resizeModes[resizeIndex].first
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AudioArtwork(
                item = item,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 104.dp),
            )
        }

        PlayerGestureLayer(
            handlers = PlayerGestureHandlers(
                onTap = {
                    controlsVisible = !controlsVisible
                    interactionTick++
                },
                onDoubleTap = { position, width ->
                    when {
                        position.x < width * 0.38f -> seekTo(player.currentPosition - SEEK_STEP_MS, -SEEK_STEP_MS)
                        position.x > width * 0.62f -> seekTo(player.currentPosition + SEEK_STEP_MS, SEEK_STEP_MS)
                        else -> togglePlayPause()
                    }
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
                        val maxVolume = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 0
                        val currentVolume = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                        verticalMaxVolume = maxVolume
                        verticalStartVolumeIndex = currentVolume
                        val fraction = if (maxVolume > 0) currentVolume.toFloat() / maxVolume.toFloat() else 0f
                        showHud(
                            PlayerHud(
                                icon = Icons.Rounded.VolumeUp,
                                text = "${(fraction * 100f).roundToInt()}%",
                                levelFraction = fraction,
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
                            val newIndex = PlayerControlMath.adjustVolumeIndex(
                                startIndex = verticalStartVolumeIndex,
                                dyFraction = dyFraction,
                                maxIndex = verticalMaxVolume,
                            )
                            runCatching {
                                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, newIndex, 0)
                            }
                            val fraction = if (verticalMaxVolume > 0) {
                                newIndex.toFloat() / verticalMaxVolume.toFloat()
                            } else {
                                0f
                            }
                            showHud(
                                PlayerHud(
                                    icon = Icons.Rounded.VolumeUp,
                                    text = "${(fraction * 100f).roundToInt()}%",
                                    levelFraction = fraction,
                                ),
                            )
                        }

                        VerticalMode.NONE -> Unit
                    }
                },
                onVerticalDragEnd = {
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
                    .size(42.dp),
            )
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
                onBack = onBack,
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
                onPrevious = goPrevious,
                onRewind = { seekTo(player.currentPosition - SEEK_STEP_MS, -SEEK_STEP_MS) },
                onTogglePlayPause = togglePlayPause,
                onForward = { seekTo(player.currentPosition + SEEK_STEP_MS, SEEK_STEP_MS) },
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
            )
        }

        AnimatedVisibility(
            visible = hudVisible && hud != null,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-112).dp),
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
                hasNext = state.hasNext,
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
                containerColor = AppSurfaceElevated,
                dragHandle = { BottomSheetDefaults.DragHandle(color = AppGlassStrong) },
            ) {
                SpeedSheetContent(
                    currentSpeed = speed,
                    onSelect = { option ->
                        speed = option
                        player.setPlaybackSpeed(option)
                        speedSheetVisible = false
                        showHud(PlayerHud(icon = Icons.Rounded.Speed, text = "倍速 ${formatPlaybackSpeed(option)}"))
                        touchControls()
                    },
                )
            }
        }
    }
}

private enum class VerticalMode { NONE, BRIGHTNESS, VOLUME }

@Composable
private fun AudioArtwork(
    item: MediaItemEntity,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(256.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            listOf(AppAccentBlue.copy(alpha = 0.32f), Color.Transparent),
                        ),
                        CircleShape,
                    ),
            )
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.size(196.dp),
                shape = RoundedCornerShape(36.dp),
                iconSize = 70.dp,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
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
    onBack: () -> Unit,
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
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassCircleButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "返回",
            onClick = onBack,
            size = 38.dp,
            iconSize = 20.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = item.relativePath,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.66f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (item.mediaType == MediaType.VIDEO) {
            GlassCircleButton(
                icon = Icons.Rounded.AspectRatio,
                contentDescription = "切换画面比例",
                onClick = onCycleResize,
                size = 38.dp,
                iconSize = 20.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Surface(
            shape = CircleShape,
            color = Color(0xCC0B1118),
            border = BorderStroke(1.dp, AppGlassBorder),
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpenDirectory),
        ) {
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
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
    size: androidx.compose.ui.unit.Dp = 46.dp,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
    tint: Color = Color.White,
    background: Color = Color(0xCC0B1118),
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (enabled) background else background.copy(alpha = 0.16f))
            .border(1.dp, if (enabled) AppGlassBorder else Color.Transparent, CircleShape)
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
    onPrevious: () -> Unit,
    onRewind: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onForward: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlassCircleButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = "上一个",
            onClick = onPrevious,
            enabled = hasPrevious,
            size = 46.dp,
            iconSize = 24.dp,
        )
        GlassCircleButton(
            icon = Icons.Rounded.Replay10,
            contentDescription = "快退 10 秒",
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
                modifier = Modifier.size(42.dp),
            )
        }
        GlassCircleButton(
            icon = Icons.Rounded.Forward10,
            contentDescription = "快进 10 秒",
            onClick = onForward,
            size = 52.dp,
            iconSize = 28.dp,
        )
        GlassCircleButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = "下一个",
            onClick = onNext,
            enabled = hasNext,
            size = 46.dp,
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
    isDraggingSeek: Boolean,
    onScrubStart: (Float) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onSpeedClick: () -> Unit,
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
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 8.dp),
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
        Spacer(modifier = Modifier.height(2.dp))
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
            Surface(
                shape = CircleShape,
                color = Color(0xCC0B1118),
                border = BorderStroke(1.dp, AppGlassBorder),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onSpeedClick),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = AppAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = formatPlaybackSpeed(speed),
                        style = MaterialTheme.typography.labelMedium,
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
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, AppGlassBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = hud.icon,
                contentDescription = null,
                tint = AppAccent,
                modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            hud.levelFraction?.let { fraction ->
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(AppAccentGradient)),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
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
    onSelect: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
    ) {
        Text(
            text = "播放速度",
            style = MaterialTheme.typography.titleLarge,
            color = AppTextPrimary,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "选择后立即生效，当前倍速 ${formatPlaybackSpeed(currentSpeed)}",
            style = MaterialTheme.typography.bodySmall,
            color = AppTextTertiary,
        )
        Spacer(modifier = Modifier.height(18.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SPEED_OPTIONS.forEach { option ->
                val selected = option == currentSpeed
                Surface(
                    shape = CircleShape,
                    color = if (selected) AppAccent else AppSurfaceHigh,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) AppAccent else AppGlassBorder,
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onSelect(option) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = AppBackground,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = formatPlaybackSpeed(option),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) AppBackground else AppTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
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
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = AppSurfaceElevated,
            border = BorderStroke(1.dp, AppGlassBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "播放完毕",
                    style = MaterialTheme.typography.headlineSmall,
                    color = AppTextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onReplay,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AppGlassStrong),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("重新播放", color = AppTextPrimary)
                    }
                    if (hasNext) {
                        Button(onClick = onNext, shape = RoundedCornerShape(14.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("播放下一个", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(onClick = onBack, shape = RoundedCornerShape(14.dp)) {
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
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AppSurfaceElevated,
            border = BorderStroke(1.dp, AppGlassBorder),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "播放遇到问题",
                    style = MaterialTheme.typography.titleLarge,
                    color = AppTextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTextSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(22.dp))
                Button(onClick = onBack, shape = RoundedCornerShape(14.dp)) {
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
            .background(AppBackground)
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = AppTextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onBack, shape = RoundedCornerShape(14.dp)) {
                Text("返回媒体库")
            }
        }
    }
}
