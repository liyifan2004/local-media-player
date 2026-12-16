/*
[INPUT]: 依赖 android.Manifest/Build/PackageManager/Settings/SystemClock、android.view.View、android.content.Context、ContextCompat、WindowCompat/WindowInsetsCompat/WindowInsetsControllerCompat、Compose DisposableEffect/LaunchedEffect/remember/rememberLauncherForActivityResult/rememberUpdatedState/mutableStateOf、Lifecycle/LifecycleOwner/LifecycleEventObserver、Media3 Player/PlaybackException/C/Tracks/TrackSelectionParameters/TrackSelectionOverride、domain（SleepTimerPolicy/SleepTimerState/PlaybackTrackPolicy/TrackChoice/TrackDescriptor）、R.string.player_resize_* 资源与 kotlinx.coroutines delay/isActive
[OUTPUT]: 导出 NotificationPermissionEffect、KeepScreenOnAndBrightnessEffect、PlayerSystemBarsEffect、RestoreSystemBarsEffect、AutoHideControlsEffect、HudAutoHideEffect、PlaybackProgressEffect、PlaybackSnapshot、SleepTimerCountdownEffect、PlayerPlaybackLifecycleEffect 可组合副作用，以及 PlayerResizeModes（画面比例模式与标签资源 id 对）、PlayerTrackUiState（含 techInfo 技术信息）、rememberPlayerTrackUiState、selectAudioChoice、selectSubtitleChoice、applyTrackLanguagePreferences、resetTrackSelection、resolveSystemBrightness、applyWindowBrightness
[POS]: ui/player 的播放页副作用集合。PlayerScreen 调用它们处理通知权限、视频亮屏与亮度恢复（含系统亮度解析与窗口亮度 -1f 恢复）、系统栏显隐与图标明暗（视频强制浅色图标、音频跟随主题，PiP 中不触碰系统栏）、控制层自动隐藏（倍速/音量/定时/音轨字幕/亮度/队列弹层打开或防误触锁定期间暂停，解锁后按 interactionTick 重置计时）、HUD 定时隐藏（revision 变化重置计时）、进度轮询与 5 秒节流落盘、定时停止倒计时（定时到点前 3 秒逐级渐弱、暂停并恢复音量，协程取消时在 finally 恢复）、内嵌音轨/字幕轨道监听与选择覆盖（含首选语言参数写入并保留既有 overrides，并经 rememberPlayerTechInfoState 汇入当前媒体技术信息）、画面比例模式与标签资源 id 表，以及播放器监听（onPlayerError 透传 PlaybackException 供上层归类文案）与 ON_STOP/离开清理。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.PlaybackResumePolicy
import com.liyifan.oneframe.domain.PlaybackTrackPolicy
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.domain.TrackChoice
import com.liyifan.oneframe.domain.TrackDescriptor
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun NotificationPermissionEffect(context: Context) {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
fun KeepScreenOnAndBrightnessEffect(
    view: View,
    activity: Activity?,
    shouldKeepScreenOn: Boolean,
    context: Context,
    onBrightnessResolved: (Float) -> Unit,
) {
    val currentOnBrightnessResolved by rememberUpdatedState(onBrightnessResolved)
    DisposableEffect(view, activity, shouldKeepScreenOn) {
        view.keepScreenOn = shouldKeepScreenOn
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness ?: -1f
        if (window != null) {
            val currentWindowBrightness = window.attributes.screenBrightness
            val resolved = if (currentWindowBrightness >= 0f) {
                currentWindowBrightness
            } else {
                resolveSystemBrightness(context)
            }
            currentOnBrightnessResolved(resolved)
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
}

@Composable
fun PlayerSystemBarsEffect(
    activity: Activity?,
    view: View,
    isVideo: Boolean,
    controlsVisible: Boolean,
    isEnded: Boolean,
    playbackErrorMessage: String?,
    speedSheetVisible: Boolean,
    volumeSheetVisible: Boolean,
    timerSheetVisible: Boolean,
    longPressHolding: Boolean,
    tracksSheetVisible: Boolean = false,
    brightnessSheetVisible: Boolean = false,
    queueSheetVisible: Boolean = false,
    isInPip: Boolean = false,
) {
    val paletteIsLight = appColors.isLight
    DisposableEffect(
        controlsVisible,
        isEnded,
        playbackErrorMessage,
        speedSheetVisible,
        volumeSheetVisible,
        timerSheetVisible,
        longPressHolding,
        tracksSheetVisible,
        brightnessSheetVisible,
        queueSheetVisible,
        isInPip,
        isVideo,
        activity,
        view,
    ) {
        val window = activity?.window
        if (window != null && !isInPip) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            val lightIcons = if (isVideo) false else paletteIsLight
            controller.isAppearanceLightStatusBars = lightIcons
            controller.isAppearanceLightNavigationBars = lightIcons
            val shouldHideSystemBars = isVideo &&
                !controlsVisible &&
                !isEnded &&
                playbackErrorMessage == null &&
                !speedSheetVisible &&
                !volumeSheetVisible &&
                !timerSheetVisible &&
                !longPressHolding &&
                !tracksSheetVisible &&
                !brightnessSheetVisible &&
                !queueSheetVisible
            if (shouldHideSystemBars) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }
}

@Composable
fun RestoreSystemBarsEffect(
    activity: Activity?,
    view: View,
) {
    val paletteIsLight = appColors.isLight
    DisposableEffect(activity, view) {
        val window = activity?.window
        onDispose {
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.show(WindowInsetsCompat.Type.systemBars())
                controller.isAppearanceLightStatusBars = paletteIsLight
                controller.isAppearanceLightNavigationBars = paletteIsLight
            }
        }
    }
}

@Composable
fun AutoHideControlsEffect(
    controlsVisible: Boolean,
    isPlaying: Boolean,
    interactionTick: Int,
    speedSheetVisible: Boolean,
    volumeSheetVisible: Boolean,
    timerSheetVisible: Boolean,
    longPressHolding: Boolean,
    isEnded: Boolean,
    playbackErrorMessage: String?,
    isDraggingSeek: Boolean,
    isVerticalAdjusting: Boolean,
    isVideo: Boolean,
    onAutoHide: () -> Unit,
    tracksSheetVisible: Boolean = false,
    brightnessSheetVisible: Boolean = false,
    queueSheetVisible: Boolean = false,
    isLocked: Boolean = false,
) {
    val currentOnAutoHide by rememberUpdatedState(onAutoHide)
    LaunchedEffect(
        controlsVisible,
        isPlaying,
        interactionTick,
        speedSheetVisible,
        volumeSheetVisible,
        timerSheetVisible,
        longPressHolding,
        tracksSheetVisible,
        brightnessSheetVisible,
        queueSheetVisible,
        isEnded,
        playbackErrorMessage,
        isDraggingSeek,
        isVerticalAdjusting,
        isLocked,
    ) {
        if (controlsVisible &&
            !isLocked &&
            isPlaying &&
            !isEnded &&
            !speedSheetVisible &&
            !volumeSheetVisible &&
            !timerSheetVisible &&
            !longPressHolding &&
            !tracksSheetVisible &&
            !brightnessSheetVisible &&
            !queueSheetVisible &&
            !isDraggingSeek &&
            !isVerticalAdjusting &&
            playbackErrorMessage == null &&
            isVideo
        ) {
            delay(3_500L)
            currentOnAutoHide()
        }
    }
}

@Composable
fun HudAutoHideEffect(
    hudVisible: Boolean,
    revision: Int = 0,
    onHide: () -> Unit,
) {
    val currentOnHide by rememberUpdatedState(onHide)
    LaunchedEffect(hudVisible, revision) {
        if (hudVisible) {
            delay(1_100L)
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
    LaunchedEffect(player, itemId, playRequestId) {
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
            delay(200L)
        }
    }
}

@Composable
fun SleepTimerCountdownEffect(
    sleepDeadlineMs: Long?,
    player: Player,
    onRemainingText: (String?) -> Unit,
    onTimerFinished: () -> Unit,
    baseVolumeLevel: Float = 1f,
    applyVolumeLevel: (Float) -> Unit = {},
    restoreVolumeLevel: () -> Unit = {},
) {
    val currentOnRemainingText by rememberUpdatedState(onRemainingText)
    val currentOnTimerFinished by rememberUpdatedState(onTimerFinished)
    val currentBaseVolumeLevel by rememberUpdatedState(baseVolumeLevel)
    val currentApplyVolumeLevel by rememberUpdatedState(applyVolumeLevel)
    val currentRestoreVolumeLevel by rememberUpdatedState(restoreVolumeLevel)
    LaunchedEffect(sleepDeadlineMs) {
        val deadline = sleepDeadlineMs
        if (deadline == null) {
            currentOnRemainingText(null)
            return@LaunchedEffect
        }
        while (isActive) {
            val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            if (remaining <= 0L) {
                var fadeStarted = false
                try {
                    fadeStarted = true
                    val fadeStartMs = SystemClock.elapsedRealtime()
                    while (isActive) {
                        val elapsedInFadeMs = SystemClock.elapsedRealtime() - fadeStartMs
                        currentApplyVolumeLevel(
                            currentBaseVolumeLevel * SleepTimerPolicy.fadeVolumeFactor(elapsedInFadeMs),
                        )
                        if (SleepTimerPolicy.shouldPauseAfterFade(elapsedInFadeMs)) break
                        delay(SleepTimerPolicy.FADE_STEP_INTERVAL_MS)
                    }
                    if (isActive) {
                        player.pause()
                        currentRestoreVolumeLevel()
                        currentOnTimerFinished()
                    }
                } finally {
                    if (fadeStarted) currentRestoreVolumeLevel()
                }
                break
            }
            currentOnRemainingText(SleepTimerPolicy.formatRemaining(remaining))
            delay(500L)
        }
    }
}

@Composable
fun PlayerPlaybackLifecycleEffect(
    player: Player,
    lifecycleOwner: LifecycleOwner,
    backgroundPlayback: Boolean,
    sleepTimerState: SleepTimerState,
    onSleepTimerEndOfCurrent: () -> Unit,
    onRecordPosition: (Long, Long) -> Unit,
    onPlaybackEnded: () -> Unit,
    onPlayerError: (PlaybackException) -> Unit,
    onDisposeCleanup: () -> Unit,
    isInPictureInPicture: () -> Boolean = { false },
) {
    val currentBackgroundPlayback by rememberUpdatedState(backgroundPlayback)
    val currentIsInPictureInPicture by rememberUpdatedState(isInPictureInPicture)
    val currentSleepTimerState by rememberUpdatedState(sleepTimerState)
    val currentOnSleepTimerEndOfCurrent by rememberUpdatedState(onSleepTimerEndOfCurrent)
    val currentOnRecordPosition by rememberUpdatedState(onRecordPosition)
    val currentOnPlaybackEnded by rememberUpdatedState(onPlaybackEnded)
    val currentOnPlayerError by rememberUpdatedState(onPlayerError)
    val currentOnDisposeCleanup by rememberUpdatedState(onDisposeCleanup)
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    if (SleepTimerPolicy.isEndOfCurrent(currentSleepTimerState)) {
                        currentOnSleepTimerEndOfCurrent()
                    }
                    currentOnPlaybackEnded()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                currentOnPlayerError(error)
            }
        }
        player.addListener(listener)
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                currentOnRecordPosition(player.currentPosition, player.duration)
                if (!currentBackgroundPlayback && !currentIsInPictureInPicture()) {
                    player.pause()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            currentOnDisposeCleanup()
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            player.removeListener(listener)
        }
    }
}

data class PlayerTrackUiState(
    val audioChoices: List<TrackChoice> = emptyList(),
    val subtitleChoices: List<TrackChoice> = emptyList(),
    val techInfo: PlayerTechInfoState = PlayerTechInfoState(),
) {
    val hasAudioOptions: Boolean get() = PlaybackTrackPolicy.hasAlternativeAudio(audioChoices)
    val hasSubtitleOptions: Boolean get() = PlaybackTrackPolicy.hasSubtitles(subtitleChoices)
    val hasTrackOptions: Boolean get() = hasAudioOptions || hasSubtitleOptions
}

private data class PlayerTrackSnapshot(
    val tracks: Tracks = Tracks.EMPTY,
    val subtitlesDisabled: Boolean = false,
)

/** 监听当前媒体的 Track 列表与字幕禁用状态，转换为可读的音轨/字幕选项。 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun rememberPlayerTrackUiState(player: Player, itemId: Long): PlayerTrackUiState {
    var snapshot by remember(itemId) { mutableStateOf(PlayerTrackSnapshot()) }
    DisposableEffect(player, itemId) {
        fun emit(tracks: Tracks? = null, disabled: Boolean? = null) {
            val resolvedTracks = tracks ?: player.currentTracks
            val resolvedDisabled = disabled
                ?: player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
            snapshot = PlayerTrackSnapshot(resolvedTracks, resolvedDisabled)
        }
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                emit(tracks = tracks)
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
    val techInfo = rememberPlayerTechInfoState(player, itemId)
    return remember(currentSnapshot, techInfo) {
        PlayerTrackUiState(
            audioChoices = PlaybackTrackPolicy.buildAudioChoices(
                currentSnapshot.tracks.audioTrackDescriptors(),
            ),
            subtitleChoices = PlaybackTrackPolicy.buildSubtitleChoices(
                currentSnapshot.tracks.textTrackDescriptors(),
                subtitlesDisabled = currentSnapshot.subtitlesDisabled,
            ),
            techInfo = techInfo,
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

/** 读取系统亮度设置并换算到 [0.01, 1]，读取失败回退 0.5。 */
fun resolveSystemBrightness(context: Context): Float =
    runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
    }.getOrDefault(0.5f).coerceIn(0.01f, 1f)
