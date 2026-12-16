/*
[INPUT]: 依赖 Media3 ExoPlayer/PlayerView、CaptionStyleCompat、SubtitleView；依赖 Compose Material3、图标、动画、手势、lifecycle-runtime-compose、WindowInsetsControllerCompat、activity-result（OpenDocument）、android.content.Intent/Uri/OpenableColumns、kotlinx.coroutines（Dispatchers、launch、withContext、isActive）；依赖同包 PlayerViewModel、PlayerUiState、PlayerControls、PlayerSheets、PlayerStateViews、PlayerScreenEffects、PlayerAudioLayout、PipModeState（视频播放页写入视频活跃状态与最近视频宽高比）；依赖 domain（MediaType、IncognitoPolicy、AbRepeatPolicy、AbRepeatError、DoubleTapAction、PlayerControlMath、PlaybackSpeedPolicy、VolumeGainPolicy、SleepTimerPolicy、SpeedScopePolicy、ScreenLayoutPolicy、PipAspectPolicy、PlaybackQueuePolicy、EqualizerPreset、SubtitleFilePolicy、SubtitleAssociation、SubtitleStylePolicy、SubtitleEdgeType、ResolvedSubtitleStyle）、data（SubtitleAssociationStore）、playback（LocalPlaybackEngine、PlaybackService）、ui.settings.LocalAppSettingsRepository、ui.update.LocalUpdateManager、ui.findActivity、ui.MediaFormat、ui.components、ui.theme
[OUTPUT]: 导出 internal PlayerScreen 可组合函数（PlayerRoute 位于同包 PlayerRoute.kt）
[POS]: ui/player 的播放页面编排。复用全局 PlaybackEngine 的 ExoPlayer 与前台服务；持有播放与界面状态、构建手势回调（含指针取消回滚、TalkBack 触摸探索时禁用手势层、HUD 计时重置与方向图标）、控制视频 30% 遮罩与音频布局插槽，监听当前媒体内嵌音轨/字幕并开放弹层选择，切集时重置轨道覆盖、清除外挂字幕并关闭队列弹层；按设置 subtitleSize/subtitleBackground 经 SubtitleStylePolicy.resolve 计算字号倍率与前景/背景/边线参数，并在 AndroidView update 中写入 PlayerView.subtitleView 的 setStyle(CaptionStyleCompat) 与 setFractionalTextSize(scale, false)；无痕播放开启时经 IncognitoPolicy 跳过全部进度落盘与重播归零写入，在顶栏下方显示「无痕播放中」标识并在进入时弹 HUD；准备播放与偏好变化时按设置中的应用首选音轨/字幕语言写入轨道选择参数，轨道弹层手动选择后本条目会话内不再被偏好覆盖（切集重置）；经 OpenDocument 系统文件选择器附加外挂字幕（按 SubtitleFilePolicy 推断 MIME 与语言、takePersistableUriPermission、读取校验与错误 HUD）并经 SubtitleAssociationStore 按媒体 URI 持久化关联，切换条目或进入播放页时清除旧外挂字幕再读取关联、IO 校验可读后自动恢复（失败或不可读静默删除关联且不影响播放），移除外挂字幕时同步删除关联，在轨道弹层展示外挂字幕标签并可移除；播放暂停采用乐观更新并给轻触觉反馈；播放结束经 handlePlaybackEnded 调用 PlaybackQueuePolicy 按循环模式自动切下一集或重播当前项，定时停止播完或队列无下一项时显示 EndedOverlay；顶栏播放队列入口始终显示，QueueSheetContent 支持查看同目录队列、切换条目、切换循环模式与 A-B 循环片段控制（按当前播放位置设置 A/B 点、最小间隔 1 秒校验、清除循环，失败弹 HUD 并在弹层内提示 B 点非法，切换媒体经 remember(item.id) 重置）；进度快照越过 B 点且未拖动、未播完、playWhenReady 时按 500ms 节流跳回 A 点并更新当前位置，首次循环弹「A-B 循环」HUD；顶栏画中画入口按 ExoPlayer 视频尺寸经 PipAspectPolicy 计算宽高比，订阅 PipModeState 在 PiP 中隐藏全部控制层与手势层、退出后恢复，视频播放页经 DisposableEffect 与 Player.Listener.onVideoSizeChanged 写入 PipModeState 视频活跃状态与最近视频宽高比、离开或切音频时清空；底部亮度入口打开亮度弹层实时调整窗口亮度并可恢复跟随系统；副作用、音频布局、控件、弹层与终态视图拆在同包独立文件。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Rational
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.liyifan.oneframe.domain.AbRepeatError
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.DoubleTapAction
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.domain.IncognitoPolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.PipAspectPolicy
import com.liyifan.oneframe.domain.PlaybackQueuePolicy
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.PlayerControlMath
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.domain.SpeedScopePolicy
import com.liyifan.oneframe.domain.SubtitleAssociation
import com.liyifan.oneframe.domain.SubtitleEdgeType
import com.liyifan.oneframe.domain.SubtitleFilePolicy
import com.liyifan.oneframe.domain.SubtitleStylePolicy
import com.liyifan.oneframe.data.SubtitleAssociationStore
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.playback.LocalPlaybackEngine
import com.liyifan.oneframe.playback.PlaybackService
import com.liyifan.oneframe.ui.components.PlayerGestureHandlers
import com.liyifan.oneframe.ui.components.PlayerGestureLayer
import com.liyifan.oneframe.ui.findActivity
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.settings.LocalAppSettingsRepository
import com.liyifan.oneframe.ui.update.LocalUpdateManager
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun PlayerScreen(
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
    val subtitleStyle = remember(settings.subtitleSize, settings.subtitleBackground) {
        SubtitleStylePolicy.resolve(settings.subtitleSize, settings.subtitleBackground)
    }
    val subtitleStore = remember(context) { SubtitleAssociationStore(context) }
    val updateManager = LocalUpdateManager.current
    DisposableEffect(updateManager) {
        updateManager?.setPlaybackScreenActive(true)
        onDispose { updateManager?.setPlaybackScreenActive(false) }
    }
    val engine = LocalPlaybackEngine.current
    val player = engine.player
    val item = state.item ?: return
    val persistProgress: (Long, Long) -> Unit = { position, duration ->
        if (IncognitoPolicy.shouldPersistProgress(settings.incognitoPlayback)) {
            viewModel.recordPosition(position, duration)
        }
    }
    val incognitoActive = IncognitoPolicy.shouldShowIndicator(settings.incognitoPlayback)
    val trackUiState = rememberPlayerTrackUiState(player, item.id)
    val configuration = LocalConfiguration.current
    val isLandscape = ScreenLayoutPolicy.isLandscape(
        configuration.screenWidthDp.toFloat(),
        configuration.screenHeightDp.toFloat(),
    )
    val isVideo = item.mediaType == MediaType.VIDEO
    val isInPip by PipModeState.isInPip.collectAsStateWithLifecycle()
    DisposableEffect(player, item.id, isVideo) {
        if (isVideo) {
            val initialSize = player.videoSize
            PipModeState.setVideoPlayback(
                active = true,
                videoWidth = initialSize.width,
                videoHeight = initialSize.height,
            )
            val listener = object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    PipModeState.setVideoAspectRatio(
                        PipAspectPolicy.computeAspectRatio(videoSize.width, videoSize.height),
                    )
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                PipModeState.clearVideoPlayback()
            }
        } else {
            PipModeState.clearVideoPlayback()
            onDispose { }
        }
    }
    val seekStepMs = settings.doubleTapSeekStepMs
    var touchExplorationEnabled by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val accessibilityManager =
            context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        if (accessibilityManager == null) {
            onDispose { }
        } else {
            touchExplorationEnabled = accessibilityManager.isTouchExplorationEnabled
            val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled ->
                touchExplorationEnabled = enabled
            }
            accessibilityManager.addTouchExplorationStateChangeListener(listener)
            onDispose {
                accessibilityManager.removeTouchExplorationStateChangeListener(listener)
            }
        }
    }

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
    var tracksSheetVisible by remember { mutableStateOf(false) }
    var manualTrackOverride by remember(item.id) { mutableStateOf(false) }
    var externalSubtitleLabel by remember { mutableStateOf<String?>(null) }
    var subtitleRestoreHandledItemId by remember { mutableStateOf<Long?>(null) }
    var brightnessSheetVisible by remember { mutableStateOf(false) }
    var queueSheetVisible by remember { mutableStateOf(false) }
    var abRepeatState by remember(item.id) { mutableStateOf(AbRepeatPolicy.start()) }
    var lastAbLoopSeekAtMs by remember(item.id) { mutableLongStateOf(0L) }
    var abLoopHintShown by remember(item.id) { mutableStateOf(false) }
    var volumeLevel by remember { mutableFloatStateOf(settings.appVolumeLevel) }
    var equalizerSupported by remember { mutableStateOf(engine.isEqualizerAvailable()) }
    var equalizerEnabled by remember { mutableStateOf(engine.isEqualizerEnabled()) }
    var equalizerPreset by remember { mutableStateOf(engine.currentEqualizerPreset()) }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekPositionMs by remember { mutableStateOf(0L) }
    var resizeIndex by remember { mutableIntStateOf(0) }
    var hud by remember { mutableStateOf<PlayerHud?>(null) }
    var hudVisible by remember { mutableStateOf(false) }
    var hudRevision by remember { mutableIntStateOf(0) }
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

    val speedSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val volumeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tracksSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val brightnessSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val queueSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var pipWasActive by remember { mutableStateOf(false) }
    LaunchedEffect(isInPip) {
        if (isInPip) {
            pipWasActive = true
            if (longPressHolding) {
                longPressHolding = false
                player.setPlaybackSpeed(speed)
            }
            controlsVisible = false
            hudVisible = false
            speedSheetVisible = false
            volumeSheetVisible = false
            timerSheetVisible = false
            tracksSheetVisible = false
            brightnessSheetVisible = false
            queueSheetVisible = false
            verticalMode = VerticalMode.NONE
            isDraggingSeek = false
        } else if (pipWasActive) {
            pipWasActive = false
            controlsVisible = true
            interactionTick++
        }
    }

    NotificationPermissionEffect(context)


    val applyBrightness: (Float) -> Unit = { value ->
        applyWindowBrightness(activity, value)
    }

    val showHud: (PlayerHud) -> Unit = { newHud ->
        hud = newHud
        hudVisible = true
        hudRevision++
    }

    LaunchedEffect(incognitoActive) {
        if (incognitoActive) {
            showHud(PlayerHud(Icons.Rounded.VisibilityOff, "无痕播放中 · 不记录进度"))
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val pickedName = resolveDocumentName(context, uri)
        val mimeType = SubtitleFilePolicy.inferMimeType(pickedName)
        if (mimeType == null) {
            showHud(PlayerHud(Icons.Rounded.Subtitles, "不支持的字幕格式"))
        } else {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val language = SubtitleFilePolicy.inferLanguage(pickedName)
            val label = SubtitleFilePolicy.displayLabel(pickedName, language)
            coroutineScope.launch {
                val readable = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { true } ?: false
                    }.getOrDefault(false)
                }
                if (!readable) {
                    showHud(PlayerHud(Icons.Rounded.Subtitles, "无法读取所选字幕文件"))
                    return@launch
                }
                val attached = runCatching {
                    check(player.currentMediaItem != null) { "没有正在播放的媒体" }
                    engine.attachExternalSubtitle(
                        uri = uri.toString(),
                        mimeType = mimeType,
                        language = language,
                        label = label,
                    )
                }
                attached.fold(
                    onSuccess = {
                        externalSubtitleLabel = label
                        val mediaUri = item.uri
                        withContext(Dispatchers.IO) {
                            runCatching {
                                subtitleStore.put(
                                    mediaUri = mediaUri,
                                    association = SubtitleAssociation(
                                        uri = uri.toString(),
                                        mimeType = mimeType,
                                        language = language,
                                        label = label,
                                    ),
                                )
                            }
                        }
                        showHud(PlayerHud(Icons.Rounded.Subtitles, "已添加字幕：$label"))
                    },
                    onFailure = {
                        showHud(PlayerHud(Icons.Rounded.Subtitles, "添加字幕失败"))
                    },
                )
            }
        }
    }

    val enterPip: () -> Unit = {
        if (isVideo && !isInPip) {
            val entered = runCatching {
                val videoWidth = player.videoSize.width
                val videoHeight = player.videoSize.height
                val ratio = PipAspectPolicy.computeAspectRatio(videoWidth, videoHeight)
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(ratio.width, ratio.height))
                    .build()
                activity?.enterPictureInPictureMode(params) ?: false
            }.getOrDefault(false)
            if (!entered) {
                showHud(PlayerHud(Icons.Rounded.PictureInPictureAlt, "无法进入画中画"))
            }
        }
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

    val shouldKeepScreenOn = isVideo && settings.keepScreenOnVideo
    KeepScreenOnAndBrightnessEffect(
        view = view,
        activity = activity,
        shouldKeepScreenOn = shouldKeepScreenOn,
        context = context,
        onBrightnessResolved = { resolved -> brightnessValue = resolved },
    )

    LaunchedEffect(engine) {
        engine.applyVolumeLevel(volumeLevel)
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            val supported = runCatching { engine.ensureEqualizer() }.getOrDefault(false)
            if (supported) equalizerSupported = true
            if (engine.isEqualizerEnabled()) equalizerEnabled = true
        }
    }

    LaunchedEffect(item.id) {
        runCatching { engine.clearExternalSubtitle() }
        externalSubtitleLabel = null
        subtitleRestoreHandledItemId = null
        PlaybackService.sync(context, item.title)
    }

    LaunchedEffect(item.id, state.playRequestId) {
        isEnded = false
        endedBySleepTimer = false
        longPressHolding = false
        playbackErrorMessage = null
        hud = null
        hudVisible = false
        hudRevision++
        isDraggingSeek = false
        currentPositionMs = state.startPositionMs
        bufferedPositionMs = state.startPositionMs
        durationMs = item.durationMs
        tracksSheetVisible = false
        queueSheetVisible = false
        manualTrackOverride = false
        lastAbLoopSeekAtMs = 0L
        abLoopHintShown = false
        resetTrackSelection(player)
        applyTrackLanguagePreferences(
            player = player,
            preferredAudioLanguage = settings.preferredAudioLanguage,
            preferredSubtitleLanguage = settings.preferredSubtitleLanguage,
        )
        engine.applyVolumeLevel(volumeLevel)
        engine.prepareAndPlay(
            uri = item.uri,
            startPositionMs = state.startPositionMs,
            speed = PlaybackSpeedPolicy.effectiveSpeed(speed, false),
            title = item.title,
            displayTitle = item.title,
        )
        if (subtitleRestoreHandledItemId != item.id) {
            subtitleRestoreHandledItemId = item.id
            val mediaUri = item.uri
            val restored = withContext(Dispatchers.IO) {
                val association = runCatching { subtitleStore.get(mediaUri) }.getOrNull()
                    ?: return@withContext null
                val readable = runCatching {
                    context.contentResolver.openInputStream(Uri.parse(association.uri))
                        ?.use { true } ?: false
                }.getOrDefault(false)
                if (!readable) {
                    runCatching { subtitleStore.remove(mediaUri) }
                    null
                } else {
                    association
                }
            }
            if (restored != null && isActive) {
                val attached = runCatching {
                    engine.attachExternalSubtitle(
                        uri = restored.uri,
                        mimeType = restored.mimeType,
                        language = restored.language,
                        label = restored.label,
                    )
                }
                if (attached.isSuccess) {
                    externalSubtitleLabel = restored.label
                } else {
                    withContext(Dispatchers.IO) {
                        runCatching { subtitleStore.remove(mediaUri) }
                    }
                }
            }
        }
        controlsVisible = true
        interactionTick++
    }

    LaunchedEffect(
        item.id,
        settings.preferredAudioLanguage,
        settings.preferredSubtitleLanguage,
    ) {
        if (!manualTrackOverride) {
            applyTrackLanguagePreferences(
                player = player,
                preferredAudioLanguage = settings.preferredAudioLanguage,
                preferredSubtitleLanguage = settings.preferredSubtitleLanguage,
            )
        }
    }

    SleepTimerCountdownEffect(
        sleepDeadlineMs = sleepDeadlineMs,
        player = player,
        baseVolumeLevel = volumeLevel,
        applyVolumeLevel = { level -> engine.applyVolumeLevel(level) },
        restoreVolumeLevel = { engine.applyVolumeLevel(volumeLevel) },
        onRemainingText = { sleepRemainingText = it },
        onTimerFinished = {
            clearSleepTimer()
            showHud(PlayerHud(Icons.Rounded.Timer, "定时结束，已暂停播放"))
        },
    )

    fun handlePlaybackEnded() {
        persistProgress(player.duration, player.duration)
        if (endedBySleepTimer) {
            isEnded = true
            controlsVisible = true
            hudVisible = false
            interactionTick++
            return
        }
        val nextIndex = PlaybackQueuePolicy.resolveNextIndex(
            currentIndex = state.currentIndex,
            size = state.siblings.size,
            repeatMode = state.repeatMode,
            userInitiated = false,
        )
        when {
            nextIndex == null -> {
                isEnded = true
                controlsVisible = true
                hudVisible = false
                interactionTick++
            }

            nextIndex == state.currentIndex ->
                viewModel.replayCurrent(IncognitoPolicy.shouldPersistProgress(settings.incognitoPlayback))
            else -> viewModel.playIndex(nextIndex)
        }
    }

    PlayerPlaybackLifecycleEffect(
        player = player,
        lifecycleOwner = lifecycleOwner,
        backgroundPlayback = settings.backgroundPlayback,
        sleepTimerState = sleepTimerState,
        onSleepTimerEndOfCurrent = {
            clearSleepTimer()
            endedBySleepTimer = true
            showHud(PlayerHud(Icons.Rounded.Timer, "当前媒体已播完，定时停止"))
        },
        onRecordPosition = { position, duration -> persistProgress(position, duration) },
        onPlaybackEnded = { handlePlaybackEnded() },
        onPlayerError = { message ->
            playbackErrorMessage = message
            controlsVisible = true
        },
        onDisposeCleanup = {
            persistProgress(player.currentPosition, player.duration)
            engine.stopAndClear()
            PlaybackService.stop(context)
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
            isPlaying = snapshot.isPlaying
            playWhenReady = snapshot.playWhenReady
            isBuffering = snapshot.isBuffering
            if (snapshot.durationMs > 0L) durationMs = snapshot.durationMs
            bufferedPositionMs = snapshot.bufferedPositionMs
            if (!isDraggingSeek) {
                currentPositionMs = snapshot.currentPositionMs
            }
            if (!isDraggingSeek &&
                !isEnded &&
                snapshot.playWhenReady &&
                AbRepeatPolicy.shouldLoop(snapshot.currentPositionMs, abRepeatState)
            ) {
                val loopTarget = abRepeatState.aMs
                val now = SystemClock.elapsedRealtime()
                if (loopTarget != null && now - lastAbLoopSeekAtMs >= AB_LOOP_SEEK_THROTTLE_MS) {
                    lastAbLoopSeekAtMs = now
                    player.seekTo(loopTarget)
                    currentPositionMs = loopTarget
                    if (!abLoopHintShown) {
                        abLoopHintShown = true
                        showHud(PlayerHud(Icons.Rounded.Repeat, "A-B 循环"))
                    }
                }
            }
        },
        onPersistProgress = { position, duration -> persistProgress(position, duration) },
    )

    AutoHideControlsEffect(
        controlsVisible = controlsVisible,
        isPlaying = isPlaying,
        interactionTick = interactionTick,
        speedSheetVisible = speedSheetVisible,
        volumeSheetVisible = volumeSheetVisible,
        timerSheetVisible = timerSheetVisible,
        longPressHolding = longPressHolding,
        isEnded = isEnded,
        playbackErrorMessage = playbackErrorMessage,
        isDraggingSeek = isDraggingSeek,
        isVerticalAdjusting = verticalMode != VerticalMode.NONE,
        isVideo = isVideo,
        onAutoHide = { controlsVisible = false },
        tracksSheetVisible = tracksSheetVisible,
        brightnessSheetVisible = brightnessSheetVisible,
        queueSheetVisible = queueSheetVisible,
    )

    HudAutoHideEffect(hudVisible = hudVisible, revision = hudRevision) {
        hudVisible = false
    }

    PlayerSystemBarsEffect(
        activity = activity,
        view = view,
        isVideo = isVideo,
        controlsVisible = controlsVisible,
        isEnded = isEnded,
        playbackErrorMessage = playbackErrorMessage,
        speedSheetVisible = speedSheetVisible,
        volumeSheetVisible = volumeSheetVisible,
        timerSheetVisible = timerSheetVisible,
        longPressHolding = longPressHolding,
        tracksSheetVisible = tracksSheetVisible,
        brightnessSheetVisible = brightnessSheetVisible,
        queueSheetVisible = queueSheetVisible,
        isInPip = isInPip,
    )

    RestoreSystemBarsEffect(activity = activity, view = view)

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
            viewModel.replayCurrent(IncognitoPolicy.shouldPersistProgress(settings.incognitoPlayback))
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (player.playWhenReady) player.pause() else player.play()
            // 乐观更新：ExoPlayer 的 playWhenReady 同步生效，立即反映播放键图标，不等 200ms 轮询。
            playWhenReady = player.playWhenReady
            touchControls()
        }
    }

    val goPrevious: () -> Unit = {
        persistProgress(player.currentPosition, player.duration)
        viewModel.playPrevious()
    }

    val goNext: () -> Unit = {
        persistProgress(player.currentPosition, player.duration)
        viewModel.playNext()
    }

    val displayedPositionMs = if (isDraggingSeek) dragSeekPositionMs else currentPositionMs
    val knownDurationForAb = durationMs.takeIf { it > 0L }
    val setAbPointA: () -> Unit = {
        val target = displayedPositionMs.coerceAtLeast(0L)
        val error = AbRepeatPolicy.validateA(target, knownDurationForAb)
        val updated = AbRepeatPolicy.setA(abRepeatState, target, knownDurationForAb)
        if (error == null && updated != null) {
            abRepeatState = updated
            lastAbLoopSeekAtMs = 0L
            abLoopHintShown = false
            showHud(PlayerHud(Icons.Rounded.Repeat, "已设置 A 点 ${formatPlaybackTime(target)}"))
        } else {
            showHud(PlayerHud(Icons.Rounded.Repeat, abRepeatErrorMessage(error)))
        }
        touchControls()
    }
    val setAbPointB: () -> Unit = {
        val target = displayedPositionMs.coerceAtLeast(0L)
        val error = AbRepeatPolicy.validateB(abRepeatState, target, knownDurationForAb)
        val updated = AbRepeatPolicy.setB(abRepeatState, target, knownDurationForAb)
        if (error == null && updated != null) {
            abRepeatState = updated
            lastAbLoopSeekAtMs = 0L
            abLoopHintShown = false
            showHud(PlayerHud(Icons.Rounded.Repeat, "已设置 B 点 ${formatPlaybackTime(target)} · A-B 循环"))
        } else {
            showHud(PlayerHud(Icons.Rounded.Repeat, abRepeatErrorMessage(error)))
        }
        touchControls()
    }
    val clearAbRepeat: () -> Unit = {
        abRepeatState = AbRepeatPolicy.clear()
        lastAbLoopSeekAtMs = 0L
        abLoopHintShown = false
        showHud(PlayerHud(Icons.Rounded.Repeat, "已清除 A-B 循环"))
        touchControls()
    }
    val controlsShown = !isEnded && playbackErrorMessage == null && !isInPip
    val videoControlsVisible = controlsShown && controlsVisible
    val artworkSizeDp = ScreenLayoutPolicy.audioArtworkSizeDp(
        configuration.screenWidthDp.toFloat(),
        configuration.screenHeightDp.toFloat(),
    )

    val closeSpeedSheet = {
        applySpeed(speed, true)
        speedSheetVisible = false
        touchControls()
    }
    val closeVolumeSheet = {
        settingsRepository.setAppVolumeLevel(volumeLevel)
        volumeSheetVisible = false
        touchControls()
    }
    val closeTracksSheet = {
        tracksSheetVisible = false
        touchControls()
    }
    val closeBrightnessSheet = {
        brightnessSheetVisible = false
        touchControls()
    }

    val videoControlBackground = Color.Black.copy(alpha = 0.56f)
    val centerControlsContent: @Composable (Color, Color) -> Unit = { controlBackground, foreground ->
        PlayerCenterControls(
            isPlaying = playWhenReady,
            hasPrevious = state.hasPrevious,
            hasNext = state.hasNext,
            stepMs = seekStepMs,
            onPrevious = goPrevious,
            onRewind = { seekTo(player.currentPosition - seekStepMs, -seekStepMs) },
            onTogglePlayPause = togglePlayPause,
            onForward = { seekTo(player.currentPosition + seekStepMs, seekStepMs) },
            onNext = goNext,
            controlBackground = controlBackground,
            foreground = foreground,
        )
    }
    val bottomControlsContent: @Composable (Modifier, Boolean) -> Unit = { controlModifier, darkOverlay ->
        PlayerBottomControls(
            displayedPositionMs = displayedPositionMs,
            bufferedPositionMs = bufferedPositionMs,
            durationMs = durationMs,
            speed = speed,
            volumeLevel = volumeLevel,
            timerLabel = sleepRemainingText ?: if (sleepTimerState.isActive) "播完停止" else null,
            isScrubbing = isDraggingSeek,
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
            onScrubCancel = {
                isDraggingSeek = false
                dragSeekPositionMs = currentPositionMs
                touchControls()
            },
            onSpeedClick = {
                speedSheetVisible = true
                touchControls()
            },
            onVolumeClick = {
                equalizerSupported = runCatching { engine.ensureEqualizer() }.getOrDefault(false)
                equalizerEnabled = engine.isEqualizerEnabled()
                equalizerPreset = engine.currentEqualizerPreset()
                volumeSheetVisible = true
                touchControls()
            },
            onTimerClick = {
                timerSheetVisible = true
                touchControls()
            },
            brightnessValue = brightnessValue,
            onBrightnessClick = {
                brightnessSheetVisible = true
                touchControls()
            },
            modifier = controlModifier,
            darkOverlay = darkOverlay,
            onAccessibilitySeek = { fraction ->
                if (durationMs > 0L) {
                    val target = (fraction * durationMs).toLong().coerceIn(0L, durationMs)
                    player.seekTo(target)
                    currentPositionMs = target
                    touchControls()
                }
            },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isVideo) Color.Black else appColors.background),
    ) {
        if (isVideo) {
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
                    playerView.resizeMode = PlayerResizeModes[resizeIndex].first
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
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            AnimatedVisibility(
                visible = videoControlsVisible,
                modifier = Modifier.matchParentSize(),
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.3f)),
                )
            }
        }

        PlayerGestureLayer(
            enabled = !touchExplorationEnabled && !isInPip,
            handlers = PlayerGestureHandlers(
                onTap = {
                    if (isVideo) {
                        controlsVisible = !controlsVisible
                        interactionTick++
                    }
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
                            icon = if (target >= horizontalDragStartPositionMs) {
                                Icons.Rounded.FastForward
                            } else {
                                Icons.Rounded.FastRewind
                            },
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
                onHorizontalDragCancel = {
                    isDraggingSeek = false
                    dragSeekPositionMs = currentPositionMs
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
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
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
                                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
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
                onVerticalDragCancel = {
                    when (verticalMode) {
                        VerticalMode.BRIGHTNESS -> {
                            brightnessValue = verticalStartBrightness
                            applyBrightness(verticalStartBrightness)
                        }

                        VerticalMode.VOLUME -> {
                            applyVolumeLevel(verticalStartVolumeLevel)
                        }

                        VerticalMode.NONE -> Unit
                    }
                    verticalMode = VerticalMode.NONE
                    touchControls()
                },
                onLongPressCancel = {
                    if (longPressHolding) {
                        longPressHolding = false
                        player.setPlaybackSpeed(speed)
                        touchControls()
                    }
                },
            ),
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
            )
        }

        if (isBuffering && !isEnded && !controlsVisible && playbackErrorMessage == null) {
            CircularProgressIndicator(
                color = if (isVideo) Color.White else appColors.textPrimary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp),
            )
        }

        AnimatedVisibility(
            visible = !isInPip && longPressHolding,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = Spacing.s64),
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(160)),
        ) {
            LongPressSpeedBanner()
        }

        val topBarVisible = !isInPip && (controlsVisible || !isVideo) && playbackErrorMessage == null
        AnimatedVisibility(
            visible = topBarVisible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                TopBarOverlay(
                    item = item,
                    hasActiveTimer = sleepTimerState.isActive,
                    withScrim = isVideo,
                    showTitle = isVideo,
                    onBack = onBack,
                    onTimerClick = {
                        timerSheetVisible = true
                        touchControls()
                    },
                    onCycleResize = {
                        resizeIndex = (resizeIndex + 1) % PlayerResizeModes.size
                        showHud(PlayerHud(icon = Icons.Rounded.AspectRatio, text = "画面 · ${PlayerResizeModes[resizeIndex].second}"))
                        touchControls()
                    },
                    onOpenDirectory = { onOpenDirectory(item.folderId, item.parentPath) },
                    onTracksClick = {
                        tracksSheetVisible = true
                        touchControls()
                    },
                    showPipButton = isVideo,
                    onPipClick = enterPip,
                    showQueue = true,
                    onQueueClick = {
                        queueSheetVisible = true
                        touchControls()
                    },
                )
                if (incognitoActive) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .statusBarsPadding()
                            .padding(start = Spacing.s12, top = Spacing.s56),
                        color = if (isVideo) {
                            Color.Black.copy(alpha = 0.68f)
                        } else {
                            appColors.surfaceElevated
                        },
                        shape = MaterialTheme.shapes.extraSmall,
                    ) {
                        Text(
                            text = "无痕播放中",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isVideo) Color.White else appColors.textSecondary,
                            modifier = Modifier.padding(
                                horizontal = Spacing.s8,
                                vertical = Spacing.s4,
                            ),
                        )
                    }
                }
            }
        }

        if (isVideo) {
            AnimatedVisibility(
                visible = videoControlsVisible,
                modifier = Modifier.align(Alignment.Center),
                enter = fadeIn(tween(160)) + scaleIn(tween(180), initialScale = 0.92f),
                exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.94f),
            ) {
                centerControlsContent(videoControlBackground, Color.White)
            }

            AnimatedVisibility(
                visible = videoControlsVisible,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
            ) {
                Box(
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
                        .navigationBarsPadding(),
                ) {
                    bottomControlsContent(Modifier, true)
                }
            }
        }

        AnimatedVisibility(
            visible = !isInPip && hudVisible && hud != null,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-Spacing.s112)),
            enter = fadeIn(tween(130)) + scaleIn(tween(150), initialScale = 0.9f),
            exit = fadeOut(tween(180)),
        ) {
            hud?.let { currentHud ->
                PlayerHudPill(hud = currentHud)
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
                onReplay = {
                    viewModel.replayCurrent(
                        IncognitoPolicy.shouldPersistProgress(settings.incognitoPlayback),
                    )
                },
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

        PlayerSheetsHost(
            speedSheetVisible = speedSheetVisible,
            speedSheetState = speedSheetState,
            speedScopeLabel = if (SpeedScopePolicy.shouldPersistSelectedSpeed(settings.speedScope)) {
                "全局记住倍速"
            } else {
                "仅当前音视频"
            },
            currentSpeed = speed,
            onSpeedPreview = { option -> applySpeed(option, false) },
            onSpeedCommit = { option ->
                applySpeed(option, true)
                showHud(PlayerHud(icon = Icons.Rounded.Speed, text = "倍速 ${PlaybackSpeedPolicy.format(option)}"))
                touchControls()
            },
            onSpeedClose = closeSpeedSheet,
            volumeSheetVisible = volumeSheetVisible,
            volumeSheetState = volumeSheetState,
            volumeLevel = volumeLevel,
            onVolumeLevelChange = { level ->
                applyVolumeLevel(level)
                showHud(
                    PlayerHud(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        text = "音量 ${VolumeGainPolicy.percentLabel(level)}",
                        levelFraction = level / VolumeGainPolicy.MAX_LEVEL,
                    ),
                )
            },
            onVolumeCommit = { level -> settingsRepository.setAppVolumeLevel(level) },
            onVolumeClose = closeVolumeSheet,
            equalizerSupported = equalizerSupported,
            equalizerEnabled = equalizerEnabled,
            onEqualizerEnabledChange = { enabledValue ->
                if (!enabledValue) {
                    runCatching { engine.setEqualizerEnabled(false) }
                    equalizerEnabled = false
                } else {
                    val supported = runCatching { engine.ensureEqualizer() }.getOrDefault(false)
                    equalizerSupported = supported
                    if (supported) {
                        val applied = runCatching {
                            engine.applyEqualizerPreset(equalizerPreset)
                        }.getOrDefault(false)
                        equalizerEnabled = applied
                        if (!applied) {
                            showHud(PlayerHud(Icons.AutoMirrored.Rounded.VolumeUp, "均衡器启用失败"))
                        }
                    } else {
                        equalizerEnabled = false
                        showHud(PlayerHud(Icons.AutoMirrored.Rounded.VolumeUp, "当前设备不支持均衡器"))
                    }
                }
                touchControls()
            },
            equalizerPreset = equalizerPreset,
            onEqualizerPresetSelect = { preset ->
                val applied = runCatching { engine.applyEqualizerPreset(preset) }.getOrDefault(false)
                equalizerSupported = applied || engine.isEqualizerAvailable()
                if (applied) {
                    equalizerPreset = preset
                    equalizerEnabled = true
                } else {
                    showHud(PlayerHud(Icons.AutoMirrored.Rounded.VolumeUp, "均衡器预设应用失败"))
                }
                touchControls()
            },
            timerSheetVisible = timerSheetVisible,
            timerSheetState = timerSheetState,
            onTimerDismiss = {
                timerSheetVisible = false
                touchControls()
            },
            activeTimerOption = sleepTimerState.option,
            onTimerSelect = selectSleepTimer,
            tracksSheetVisible = tracksSheetVisible,
            tracksSheetState = tracksSheetState,
            audioChoices = trackUiState.audioChoices,
            subtitleChoices = trackUiState.subtitleChoices,
            onAudioSelect = { id ->
                manualTrackOverride = true
                selectAudioChoice(player, id)
            },
            onSubtitleSelect = { id ->
                manualTrackOverride = true
                selectSubtitleChoice(player, id)
            },
            onTracksDismiss = closeTracksSheet,
            externalSubtitleLabel = externalSubtitleLabel,
            onPickSubtitleFile = { subtitlePickerLauncher.launch(arrayOf("*/*")) },
            onRemoveExternalSubtitle = {
                val removed = runCatching { engine.clearExternalSubtitle() }
                if (removed.isSuccess) {
                    externalSubtitleLabel = null
                    val mediaUri = item.uri
                    coroutineScope.launch {
                        withContext(Dispatchers.IO) {
                            runCatching { subtitleStore.remove(mediaUri) }
                        }
                    }
                    showHud(PlayerHud(Icons.Rounded.Subtitles, "已移除外挂字幕"))
                } else {
                    showHud(PlayerHud(Icons.Rounded.Subtitles, "移除外挂字幕失败"))
                }
                touchControls()
            },
            brightnessSheetVisible = brightnessSheetVisible,
            brightnessSheetState = brightnessSheetState,
            brightnessValue = brightnessValue,
            onBrightnessChange = { value ->
                val stepped = ((value.coerceIn(0.01f, 1f) * 100f).roundToInt() / 100f)
                    .coerceIn(0.01f, 1f)
                brightnessValue = stepped
                applyBrightness(stepped)
            },
            onFollowSystemBrightness = {
                applyWindowBrightness(activity, -1f)
                brightnessValue = resolveSystemBrightness(context)
            },
            onBrightnessClose = closeBrightnessSheet,
            queueSheetVisible = queueSheetVisible,
            queueSheetState = queueSheetState,
            onQueueDismiss = {
                queueSheetVisible = false
                touchControls()
            },
            queueItems = state.siblings,
            currentMediaId = item.id,
            onSelectQueueIndex = { index ->
                if (index != state.currentIndex) {
                    persistProgress(player.currentPosition, player.duration)
                    viewModel.playIndex(index)
                }
            },
            repeatMode = state.repeatMode,
            onRepeatModeChange = { mode ->
                viewModel.setRepeatMode(mode)
                touchControls()
            },
            abRepeatState = abRepeatState,
            queuePositionMs = currentPositionMs,
            queueDurationMs = durationMs,
            onSetAbA = setAbPointA,
            onSetAbB = setAbPointB,
            onClearAb = clearAbRepeat,
        )
    }
}

private fun resolveDocumentName(context: Context, uri: Uri): String {
    val queriedName = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0) cursor.getString(nameIndex) else null
        }
    }.getOrNull()
    return queriedName?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: ""
}

private const val AB_LOOP_SEEK_THROTTLE_MS: Long = 500L

private fun abRepeatErrorMessage(error: AbRepeatError?): String = when (error) {
    AbRepeatError.NO_A_POINT -> "请先设置 A 点"
    AbRepeatError.INVALID_POSITION -> "当前位置无效"
    AbRepeatError.EXCEEDS_DURATION -> "位置超出媒体时长"
    AbRepeatError.TOO_CLOSE_TO_A -> "B 点需距 A 点至少 1 秒"
    null -> "无法设置 A-B 循环"
}

private enum class VerticalMode { NONE, BRIGHTNESS, VOLUME }
