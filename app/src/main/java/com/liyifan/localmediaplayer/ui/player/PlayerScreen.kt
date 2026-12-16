/*
[INPUT]: 依赖 Media3 ExoPlayer、PlayerView；依赖 Compose Material3、图标、手势、lifecycle-runtime-compose；依赖同包 PlayerViewModel、PlayerUiState；依赖 domain.MediaType、ui.MediaFormat
[OUTPUT]: 导出 PlayerRoute 与 PlayerScreen 可组合函数
[POS]: ui/player 的播放页面。ExoPlayer 驱动视频/音频，自绘控制层提供播放暂停、快进/快退 10 秒、进度拖动、倍速、上一个/下一个、重播与进入所在目录；单击切换控制层，双击左右两侧快退/快进；每秒与离开页面时落盘进度。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.player

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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
import com.liyifan.localmediaplayer.ui.formatPlaybackSpeed
import com.liyifan.localmediaplayer.ui.formatPlaybackTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val SPEED_OPTIONS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 3f)
private const val SEEK_STEP_MS = 10_000L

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
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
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
    val item = state.item ?: return

    val player = remember { ExoPlayer.Builder(context).build() }

    var isPlaying by remember { mutableStateOf(false) }
    var playWhenReady by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(item.durationMs) }
    var isEnded by remember { mutableStateOf(false) }
    var playbackErrorMessage by remember { mutableStateOf<String?>(null) }
    var controlsVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableStateOf(0) }
    var speed by remember { mutableStateOf(1f) }
    var speedMenuExpanded by remember { mutableStateOf(false) }
    var hudMessage by remember { mutableStateOf<String?>(null) }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekPositionMs by remember { mutableStateOf(0L) }

    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    isEnded = true
                    controlsVisible = true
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

    LaunchedEffect(item.id, state.playRequestId) {
        isEnded = false
        playbackErrorMessage = null
        isDraggingSeek = false
        currentPositionMs = state.startPositionMs
        durationMs = item.durationMs
        player.setMediaItem(MediaItem.fromUri(item.uri), state.startPositionMs)
        player.setPlaybackSpeed(speed)
        player.prepare()
        player.playWhenReady = true
        controlsVisible = true
        interactionTick++
    }

    LaunchedEffect(player, item.id, state.playRequestId) {
        var lastSavedAt = 0L
        while (isActive) {
            isPlaying = player.isPlaying
            playWhenReady = player.playWhenReady
            isBuffering = player.playbackState == Player.STATE_BUFFERING
            val playerDuration = player.duration
            if (playerDuration > 0L) durationMs = playerDuration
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

    LaunchedEffect(controlsVisible, isPlaying, interactionTick) {
        if (controlsVisible && isPlaying && !isEnded && playbackErrorMessage == null) {
            delay(3_500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(hudMessage) {
        if (hudMessage != null) {
            delay(900L)
            hudMessage = null
        }
    }

    fun touchControls() {
        interactionTick++
    }

    val seekBy: (Long, String) -> Unit = { deltaMs, label ->
        if (durationMs > 0L) {
            val target = (player.currentPosition + deltaMs).coerceIn(0L, durationMs)
            player.seekTo(target)
            currentPositionMs = target
        }
        hudMessage = label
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (item.mediaType == MediaType.AUDIO) {
                    Brush.verticalGradient(listOf(Color(0xFF152232), Color(0xFF0A0E13)))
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
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AudioArtwork(
                item = item,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp),
            )
        }

        if (isBuffering && !isEnded && !controlsVisible && playbackErrorMessage == null) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp),
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(item.id) {
                    detectTapGestures(
                        onTap = {
                            controlsVisible = !controlsVisible
                            interactionTick++
                        },
                        onDoubleTap = { offset ->
                            val width = size.width.toFloat()
                            when {
                                offset.x < width * 0.38f -> seekBy(-SEEK_STEP_MS, "快退 10 秒")
                                offset.x > width * 0.62f -> seekBy(SEEK_STEP_MS, "快进 10 秒")
                                else -> togglePlayPause()
                            }
                        },
                    )
                },
        )

        if (controlsVisible && playbackErrorMessage == null) {
            TopBarOverlay(
                item = item,
                onBack = onBack,
                onOpenDirectory = {
                    onOpenDirectory(item.folderId, item.parentPath)
                },
            )
        }

        if (controlsVisible && !isEnded && playbackErrorMessage == null) {
            CenterControls(
                isPlaying = playWhenReady,
                hasPrevious = state.hasPrevious,
                hasNext = state.hasNext,
                onPrevious = goPrevious,
                onRewind = { seekBy(-SEEK_STEP_MS, "快退 10 秒") },
                onTogglePlayPause = togglePlayPause,
                onForward = { seekBy(SEEK_STEP_MS, "快进 10 秒") },
                onNext = goNext,
                modifier = Modifier.align(Alignment.Center),
            )
            BottomControls(
                displayedPositionMs = displayedPositionMs,
                durationMs = durationMs,
                speed = speed,
                speedMenuExpanded = speedMenuExpanded,
                onSeekDrag = { value ->
                    isDraggingSeek = true
                    dragSeekPositionMs = value
                    interactionTick++
                },
                onSeekFinished = {
                    if (durationMs > 0L) {
                        val target = dragSeekPositionMs.coerceIn(0L, durationMs)
                        player.seekTo(target)
                        currentPositionMs = target
                    }
                    isDraggingSeek = false
                    touchControls()
                },
                onSpeedMenuClick = {
                    speedMenuExpanded = true
                    touchControls()
                },
                onSpeedMenuDismiss = { speedMenuExpanded = false },
                onSpeedSelected = { option ->
                    speed = option
                    player.setPlaybackSpeed(option)
                    speedMenuExpanded = false
                    hudMessage = "倍速 ${formatPlaybackSpeed(option)}"
                    touchControls()
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        hudMessage?.let { message ->
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-110).dp),
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        if (isEnded && playbackErrorMessage == null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "播放完毕",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { viewModel.replayCurrent() }) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("重新播放")
                            }
                            if (state.hasNext) {
                                Button(onClick = goNext) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("播放下一个")
                                }
                            } else {
                                Button(onClick = onBack) {
                                    Text("返回媒体库")
                                }
                            }
                        }
                    }
                }
            }
        }

        playbackErrorMessage?.let { message ->
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.82f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(onClick = onBack) {
                            Text("返回媒体库")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioArtwork(
    item: MediaItemEntity,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(128.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(60.dp),
            )
        }
        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.relativePath,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.65f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TopBarOverlay(
    item: MediaItemEntity,
    onBack: () -> Unit,
    onOpenDirectory: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.78f),
                        Color.Transparent,
                    ),
                ),
            )
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "返回",
                tint = Color.White,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.relativePath,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(onClick = onOpenDirectory) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "目录",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
            )
        }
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
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onPrevious, enabled = hasPrevious) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "上一个",
                tint = Color.White.copy(alpha = if (hasPrevious) 1f else 0.3f),
                modifier = Modifier.size(32.dp),
            )
        }
        IconButton(onClick = onRewind) {
            Icon(
                imageVector = Icons.Rounded.Replay10,
                contentDescription = "快退 10 秒",
                tint = Color.White,
                modifier = Modifier.size(36.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.94f))
                .clickable(onClick = onTogglePlayPause),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "暂停" else "播放",
                tint = Color(0xFF0E1116),
                modifier = Modifier.size(42.dp),
            )
        }
        IconButton(onClick = onForward) {
            Icon(
                imageVector = Icons.Rounded.Forward10,
                contentDescription = "快进 10 秒",
                tint = Color.White,
                modifier = Modifier.size(36.dp),
            )
        }
        IconButton(onClick = onNext, enabled = hasNext) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "下一个",
                tint = Color.White.copy(alpha = if (hasNext) 1f else 0.3f),
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
private fun BottomControls(
    displayedPositionMs: Long,
    durationMs: Long,
    speed: Float,
    speedMenuExpanded: Boolean,
    onSeekDrag: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    onSpeedMenuClick: () -> Unit,
    onSpeedMenuDismiss: () -> Unit,
    onSpeedSelected: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.85f),
                    ),
                ),
            )
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        val safeDuration = durationMs.coerceAtLeast(1L)
        Slider(
            value = displayedPositionMs.coerceIn(0L, safeDuration).toFloat(),
            onValueChange = { value -> onSeekDrag(value.toLong()) },
            onValueChangeFinished = onSeekFinished,
            valueRange = 0f..safeDuration.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatPlaybackTime(displayedPositionMs),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "/",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.5f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = formatPlaybackTime(durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f),
            )
            Spacer(modifier = Modifier.weight(1f))
            Box {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onSpeedMenuClick),
                ) {
                    Text(
                        text = formatPlaybackSpeed(speed),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                DropdownMenu(
                    expanded = speedMenuExpanded,
                    onDismissRequest = onSpeedMenuDismiss,
                ) {
                    SPEED_OPTIONS.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(formatPlaybackSpeed(option)) },
                            onClick = { onSpeedSelected(option) },
                            trailingIcon = if (option == speed) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "当前倍速",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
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
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onBack) {
                Text("返回媒体库")
            }
        }
    }
}
