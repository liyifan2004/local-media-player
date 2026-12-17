/*
[INPUT]: 依赖 android.provider.Settings/SystemClock、android.view.View、android.content.Context、WindowCompat/WindowInsetsCompat/WindowInsetsControllerCompat、Compose DisposableEffect/LaunchedEffect/remember/rememberUpdatedState/mutableStateOf、LocalContext/LocalConfiguration、Lifecycle/LifecycleOwner/LifecycleEventObserver、Media3 Player/PlaybackException/C/Tracks/TrackSelectionParameters/TrackSelectionOverride、domain（SleepTimerPolicy/SleepTimerState/PlaybackTrackPolicy/TrackChoice/TrackDescriptor）、R.string 中 player_resize、player_language、player_track、player_channel、player_subtitles_off 与 player_external_subtitle_fallback 资源、java.util.Locale 与 kotlinx.coroutines delay/isActive；依赖同包 PlayerNotificationPermissionEffect
[OUTPUT]: 导出 NotificationPermissionEffect（委托 PlayerNotificationPermissionEffect）、KeepScreenOnAndBrightnessEffect、PlayerSystemBarsEffect、RestoreSystemBarsEffect、AutoHideControlsEffect、HudAutoHideEffect、PlaybackProgressEffect、PlaybackSnapshot、SleepTimerCountdownEffect、PlayerPlaybackLifecycleEffect 可组合副作用，shouldStopPlaybackOnDispose 退出清理判定纯函数，以及 PlayerResizeModes（画面比例模式与标签资源 id 对）、PlayerTrackUiState（含 techInfo 技术信息）、rememberPlayerTrackUiState、selectAudioChoice、selectSubtitleChoice、applyTrackLanguagePreferences、resetTrackSelection、resolveSystemBrightness、applyWindowBrightness 与内部标签本地化函数 localizedLanguageDisplayName、localizedTrackLabel、localizedSubtitleLabel
[POS]: ui/player 的播放页副作用集合。PlayerScreen 调用它们处理通知权限（经 NotificationPermissionEffect 委托 PlayerNotificationPermissionEffect 的说明弹窗与系统请求）、视频亮屏与亮度恢复（含系统亮度解析与窗口亮度 -1f 恢复）、系统栏显隐与图标明暗（视频强制浅色图标、音频跟随主题，PiP 中不触碰系统栏）、控制层自动隐藏（倍速/音量/定时/音轨字幕/亮度/队列弹层打开、hasPlaybackError、防误触锁定或控制层内持有焦点 hasControlFocus 期间暂停，焦点离开后重新开始 3.5 秒计时，解锁后按 interactionTick 重置计时）、HUD 定时隐藏（revision 变化重置计时）、进度轮询与 5 秒节流落盘、定时停止倒计时（定时到点前 3 秒逐级渐弱、暂停并恢复音量，协程取消时在 finally 恢复）、内嵌音轨/字幕轨道监听与选择覆盖（含首选语言参数写入并保留既有 overrides，并经 rememberPlayerTechInfoState 汇入当前媒体技术信息）、画面比例模式与标签资源 id 表，以及播放器监听（onPlayerError 透传 PlaybackException 供上层归类文案）与 ON_STOP/离开清理；rememberPlayerTrackUiState 按 TrackDescriptor 字段与当前语言资源重建音轨/字幕选项标签（排序、去重、重名后缀、关闭字幕与字幕禁用语义与 PlaybackTrackPolicy 一致），localizedTrackLabel 与 localizedSubtitleLabel 复用同一语言资源映射。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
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
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun NotificationPermissionEffect(
    context: Context,
    isInPip: Boolean = false,
) {
    PlayerNotificationPermissionEffect(context = context, isInPip = isInPip)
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
    hasPlaybackError: Boolean,
    speedSheetVisible: Boolean,
    volumeSheetVisible: Boolean,
    timerSheetVisible: Boolean,
    longPressHolding: Boolean,
    tracksSheetVisible: Boolean = false,
    brightnessSheetVisible: Boolean = false,
    queueSheetVisible: Boolean = false,
    settingsSheetVisible: Boolean = false,
    isInPip: Boolean = false,
) {
    val paletteIsLight = appColors.isLight
    DisposableEffect(
        controlsVisible,
        isEnded,
        hasPlaybackError,
        speedSheetVisible,
        volumeSheetVisible,
        timerSheetVisible,
        longPressHolding,
        tracksSheetVisible,
        brightnessSheetVisible,
        queueSheetVisible,
        settingsSheetVisible,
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
                !hasPlaybackError &&
                !speedSheetVisible &&
                !volumeSheetVisible &&
                !timerSheetVisible &&
                !longPressHolding &&
                !tracksSheetVisible &&
                !brightnessSheetVisible &&
                !queueSheetVisible &&
                !settingsSheetVisible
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
    hasPlaybackError: Boolean,
    isDraggingSeek: Boolean,
    isVerticalAdjusting: Boolean,
    isVideo: Boolean,
    onAutoHide: () -> Unit,
    tracksSheetVisible: Boolean = false,
    brightnessSheetVisible: Boolean = false,
    queueSheetVisible: Boolean = false,
    settingsSheetVisible: Boolean = false,
    isLocked: Boolean = false,
    hasControlFocus: Boolean = false,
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
        settingsSheetVisible,
        isEnded,
        hasPlaybackError,
        isDraggingSeek,
        isVerticalAdjusting,
        isLocked,
        isVideo,
        hasControlFocus,
    ) {
        if (controlsVisible &&
            !isLocked &&
            !hasControlFocus &&
            isPlaying &&
            !isEnded &&
            !speedSheetVisible &&
            !volumeSheetVisible &&
            !timerSheetVisible &&
            !longPressHolding &&
            !tracksSheetVisible &&
            !brightnessSheetVisible &&
            !queueSheetVisible &&
            !settingsSheetVisible &&
            !isDraggingSeek &&
            !isVerticalAdjusting &&
            !hasPlaybackError &&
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

private const val TRACK_LABEL_SEPARATOR = " · "

private val LANGUAGE_NAME_RESOURCE_IDS: Map<String, Int> = mapOf(
    "zh" to R.string.player_language_zh,
    "chi" to R.string.player_language_zh,
    "zho" to R.string.player_language_zh,
    "cmn" to R.string.player_language_zh,
    "yue" to R.string.player_language_yue,
    "en" to R.string.player_language_en,
    "eng" to R.string.player_language_en,
    "ja" to R.string.player_language_ja,
    "jpn" to R.string.player_language_ja,
    "ko" to R.string.player_language_ko,
    "kor" to R.string.player_language_ko,
    "fr" to R.string.player_language_fr,
    "fra" to R.string.player_language_fr,
    "fre" to R.string.player_language_fr,
    "de" to R.string.player_language_de,
    "deu" to R.string.player_language_de,
    "ger" to R.string.player_language_de,
    "es" to R.string.player_language_es,
    "spa" to R.string.player_language_es,
    "pt" to R.string.player_language_pt,
    "por" to R.string.player_language_pt,
    "ru" to R.string.player_language_ru,
    "rus" to R.string.player_language_ru,
    "it" to R.string.player_language_it,
    "ita" to R.string.player_language_it,
    "ar" to R.string.player_language_ar,
    "ara" to R.string.player_language_ar,
    "th" to R.string.player_language_th,
    "tha" to R.string.player_language_th,
    "vi" to R.string.player_language_vi,
    "vie" to R.string.player_language_vi,
    "id" to R.string.player_language_id,
    "ind" to R.string.player_language_id,
    "ms" to R.string.player_language_ms,
    "msa" to R.string.player_language_ms,
    "may" to R.string.player_language_ms,
    "hi" to R.string.player_language_hi,
    "hin" to R.string.player_language_hi,
    "tr" to R.string.player_language_tr,
    "tur" to R.string.player_language_tr,
    "nl" to R.string.player_language_nl,
    "nld" to R.string.player_language_nl,
    "dut" to R.string.player_language_nl,
    "pl" to R.string.player_language_pl,
    "pol" to R.string.player_language_pl,
    "sv" to R.string.player_language_sv,
    "swe" to R.string.player_language_sv,
    "uk" to R.string.player_language_uk,
    "ukr" to R.string.player_language_uk,
)

/** 语言代码映射为当前语言名称；未知代码回退小写规范化原码；空、und 与 unknown 返回 null。 */
internal fun localizedLanguageDisplayName(context: Context, languageCode: String?): String? {
    val normalized = languageCode?.trim()?.lowercase(Locale.ROOT).orEmpty()
    if (normalized.isEmpty() || normalized == "und" || normalized == "unknown") return null
    val primary = normalized.substringBefore('-').substringBefore('_')
    if (primary.isEmpty()) return null
    val resourceId = LANGUAGE_NAME_RESOURCE_IDS[primary]
    return if (resourceId != null) context.getString(resourceId) else normalized
}

private fun localizedTrackChannelLabel(context: Context, channelCount: Int): String? = when {
    channelCount <= 0 -> null
    channelCount == 1 -> context.getString(R.string.player_channel_mono)
    channelCount == 2 -> context.getString(R.string.player_channel_stereo)
    channelCount == 6 -> context.getString(R.string.player_channel_surround_5_1)
    channelCount == 8 -> context.getString(R.string.player_channel_surround_7_1)
    else -> context.getString(R.string.player_channel_count, channelCount)
}

/** 按 TrackDescriptor 字段与当前语言资源生成音轨/字幕标签，中文输出与 PlaybackTrackPolicy 一致。 */
internal fun localizedTrackLabel(
    context: Context,
    descriptor: TrackDescriptor,
    isSubtitle: Boolean,
): String {
    val languageLabel = localizedLanguageDisplayName(context, descriptor.language)
    val displayName = descriptor.displayName?.trim().orEmpty()
    val parts = mutableListOf<String>()
    if (displayName.isNotEmpty()) {
        parts += displayName
        if (languageLabel != null && languageLabel != displayName) {
            parts += languageLabel
        }
    } else if (languageLabel != null) {
        parts += languageLabel
    } else {
        val formatResource = if (isSubtitle) {
            R.string.player_track_subtitle_format
        } else {
            R.string.player_track_audio_format
        }
        parts += context.getString(formatResource, descriptor.trackIndex + 1)
    }
    localizedTrackChannelLabel(context, descriptor.channelCount)?.let { parts += it }
    if (descriptor.isForced) {
        parts += context.getString(R.string.player_track_forced_flag)
    }
    if (descriptor.isDefault) {
        parts += context.getString(R.string.player_track_default_flag)
    }
    return parts.joinToString(TRACK_LABEL_SEPARATOR)
}

private fun buildLocalizedTrackChoices(
    context: Context,
    descriptors: List<TrackDescriptor>,
    isSubtitle: Boolean,
): List<TrackChoice> {
    val ordered = descriptors
        .sortedWith(compareBy({ it.groupIndex }, { it.trackIndex }))
        .distinctBy { it.id }
    val usedLabels = mutableSetOf<String>()
    return ordered.map { descriptor ->
        val baseLabel = localizedTrackLabel(context, descriptor, isSubtitle)
        val uniqueLabel = uniqueLocalizedTrackLabel(context, baseLabel, usedLabels)
        TrackChoice(
            id = descriptor.id,
            label = uniqueLabel,
            isSelected = descriptor.isSelected,
        )
    }
}

private fun uniqueLocalizedTrackLabel(
    context: Context,
    baseLabel: String,
    usedLabels: MutableSet<String>,
): String {
    if (usedLabels.add(baseLabel)) return baseLabel
    var suffix = 2
    while (true) {
        val candidate = context.getString(R.string.player_track_duplicate_format, baseLabel, suffix)
        if (usedLabels.add(candidate)) return candidate
        suffix++
    }
}

private fun buildLocalizedAudioChoices(
    context: Context,
    descriptors: List<TrackDescriptor>,
): List<TrackChoice> = buildLocalizedTrackChoices(context, descriptors, isSubtitle = false)

private fun buildLocalizedSubtitleChoices(
    context: Context,
    descriptors: List<TrackDescriptor>,
    subtitlesDisabled: Boolean,
): List<TrackChoice> {
    val trackChoices = buildLocalizedTrackChoices(context, descriptors, isSubtitle = true).map { choice ->
        if (subtitlesDisabled) choice.copy(isSelected = false) else choice
    }
    val closedSelected = subtitlesDisabled || trackChoices.none { it.isSelected }
    return listOf(
        TrackChoice(
            id = null,
            label = context.getString(R.string.player_subtitles_off),
            isSelected = closedSelected,
        ),
    ) + trackChoices
}

/** 生成外挂字幕显示标签：当前语言名加文件名前缀，如「中文 · movie.srt」或「English · movie.srt」。 */
internal fun localizedSubtitleLabel(context: Context, fileName: String, language: String?): String {
    val baseName = fileName.trim()
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .ifEmpty { context.getString(R.string.player_external_subtitle_fallback) }
    val languageName = localizedLanguageDisplayName(context, language) ?: return baseName
    return languageName + TRACK_LABEL_SEPARATOR + baseName
}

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
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(currentSnapshot, techInfo, context, configuration) {
        PlayerTrackUiState(
            audioChoices = buildLocalizedAudioChoices(
                context,
                currentSnapshot.tracks.audioTrackDescriptors(),
            ),
            subtitleChoices = buildLocalizedSubtitleChoices(
                context,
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

/**
 * 判断播放页销毁时是否应停止并清空播放会话：仅在用户退出（onBack/系统返回）或 Activity 真正结束时停止；
 * 配置重建（isChangingConfigurations）与前往设置/目录等页面内导航保持播放会话。
 */
internal fun shouldStopPlaybackOnDispose(
    exitRequested: Boolean,
    isChangingConfigurations: Boolean,
    isFinishing: Boolean,
    isDestroyed: Boolean,
): Boolean {
    if (exitRequested) return true
    if (isChangingConfigurations) return false
    return isFinishing || isDestroyed
}

/** 读取系统亮度设置并换算到 [0.01, 1]，读取失败回退 0.5。 */
fun resolveSystemBrightness(context: Context): Float =
    runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
    }.getOrDefault(0.5f).coerceIn(0.01f, 1f)
