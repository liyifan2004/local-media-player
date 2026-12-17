/*
[INPUT]: 依赖 android.app.Activity/PictureInPictureParams、android.content.Context、android.content.pm.PackageManager、android.util.Rational；依赖 Compose HapticFeedback/HapticFeedbackType 与图标（AspectRatio、FastForward、FastRewind、PictureInPictureAlt、Speed、AutoMirrored ArrowBack/ArrowForward、VolumeUp、Lock）；依赖 Media3 Player；依赖 data.AppSettingsRepository、domain.AppSettings、playback.PlaybackEngine、ui.formatPlaybackTime、ui.components.isTelevisionUi、R.string.player_* 资源、domain（AbRepeatError、FrameStepPolicy、IncognitoPolicy、PipAspectPolicy、PlaybackEndAction、PlaybackQueuePolicy、PlaybackSpeedPolicy、RepeatMode、SpeedScopePolicy、VolumeGainPolicy）；依赖同包 PlayerViewModel、PlayerScreenState、PlayerItemState、PlayerSleepTimerState、PlayerExternalSubtitleController、PlayerLyricsController、PlayerHud、PlayerResizeModes、performPlayerHaptic、applyWindowBrightness、resolveSystemBrightness、selectAudioChoice、selectSubtitleChoice、applyTrackLanguagePreferences、resetTrackSelection、resolveVideoFrameRate、PlayerAbLoopActions、PlayerSleepTimerActions、PlayerEqualizerActions
[OUTPUT]: 导出 PlayerScreenActions（播放页回调集合，含视频逐帧步进 stepFrame(direction)）、AB_LOOP_SEEK_THROTTLE_MS 与 abRepeatErrorMessage(context, error)（经字符串资源返回错误文案）
[POS]: ui/player 的播放页动作集合（播放结束自动连播委托 PlayerAutoAdvanceController 读取实时状态并同步准备引擎，不依赖界面重组）。PlayerScreen 以稳定键 remember 构造它并传给手势宿主、布局与弹层绑定；onBack 由 PlayerScreen 包装为退出清理入口；关闭全部弹层统一经 finishSheetDismiss 恢复控制层可见并重置自动隐藏计时；构造后不持有 settings/state 快照，倍速作用域、无痕与触觉开关按 settingsRepository.settings.value 实时读取，队列当前下标按 viewModel.uiState.value 实时读取；后台自动连播准备下一条前调用 engine.clearExternalSubtitleForNextItem()、resetTrackSelection(player) 与 applyTrackLanguagePreferences 同步清除轨道覆盖与字幕禁用并恢复语言偏好；集中承载播放/暂停与受 hapticsEnabled 控制的触觉反馈、错误原位重试（retryCurrent 委托 PlayerViewModel.retryCurrent 且不写进度）、seek、上下集、画中画进入、倍速与音量应用、亮度调整、弹层开关与各弹层回调、播放结束按 PlaybackQueuePolicy.resolveEndAction 与 settings.autoPlayNext 决定自动前进、重播当前项或显示结束态、外挂字幕移除、外挂歌词移除、防误触锁定/解锁（锁定收起全部弹层、恢复长按倍速与纵向拖动初值、隐藏纵向模式并显示「已锁定触控」HUD 提示，解锁清除该 HUD 并恢复控制层与自动隐藏计时，另提供解锁浮层显示/隐藏与锁定态 HUD 拦截）、视频逐帧步进；A-B 循环回调、定时停止选择回调与均衡器回调分别委托同包 PlayerAbLoopActions、PlayerSleepTimerActions、PlayerEqualizerActions。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.app.PictureInPictureParams
import android.content.Context
import android.util.Rational
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.media3.common.Player
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.domain.AbRepeatError
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.domain.FrameStepPolicy
import com.liyifan.oneframe.domain.IncognitoPolicy
import com.liyifan.oneframe.domain.PipAspectPolicy
import com.liyifan.oneframe.domain.PlaybackEndAction
import com.liyifan.oneframe.domain.PlaybackQueuePolicy
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.RepeatMode
import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.SpeedScopePolicy
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.playback.PlaybackEngine
import com.liyifan.oneframe.ui.components.isTelevisionUi
import com.liyifan.oneframe.ui.formatPlaybackTime
import kotlin.math.roundToInt

internal const val AB_LOOP_SEEK_THROTTLE_MS: Long = 500L

internal fun abRepeatErrorMessage(context: Context, error: AbRepeatError?): String = when (error) {
    AbRepeatError.NO_A_POINT -> context.getString(R.string.player_ab_error_no_a)
    AbRepeatError.INVALID_POSITION -> context.getString(R.string.player_ab_error_invalid_position)
    AbRepeatError.EXCEEDS_DURATION ->
        context.getString(R.string.player_ab_error_position_exceeds_duration)
    AbRepeatError.TOO_CLOSE_TO_A -> context.getString(R.string.player_ab_error_too_close_to_a)
    null -> context.getString(R.string.player_ab_error_unknown)
}

internal class PlayerScreenActions(
    private val context: Context,
    private val activity: Activity?,
    private val engine: PlaybackEngine,
    private val player: Player,
    private val viewModel: PlayerViewModel,
    private val settingsRepository: AppSettingsRepository,
    private val haptic: HapticFeedback,
    private val itemUri: String,
    private val ui: PlayerScreenState,
    private val itemUi: PlayerItemState,
    private val sleepTimer: PlayerSleepTimerState,
    private val subtitleState: PlayerExternalSubtitleController,
    private val lyricsState: PlayerLyricsController,
    private val persistProgress: (Long, Long) -> Unit,
    private val isVideo: Boolean,
    private val isInPip: Boolean,
    val onBack: () -> Unit,
    val onOpenDirectory: (folderId: Long, path: String) -> Unit,
) {
    val touchControls: () -> Unit = { ui.interactionTick++ }

    private fun closeAllSheets() {
        ui.speedSheetVisible = false
        ui.volumeSheetVisible = false
        ui.timerSheetVisible = false
        ui.tracksSheetVisible = false
        ui.brightnessSheetVisible = false
        ui.queueSheetVisible = false
        ui.settingsSheetVisible = false
    }

    /**
     * 关闭弹层后恢复控制层可见并重置自动隐藏计时：防止子面板关闭瞬间控制层已隐藏，
     * 返回后只剩视频画面（甚至 SurfaceView 失帧时呈全黑）而无任何可操作入口。
     */
    private fun finishSheetDismiss() {
        if (!ui.isControlsLocked) ui.controlsVisible = true
        touchControls()
    }

    private fun restoreLongPressSpeedIfNeeded() {
        if (ui.longPressHolding) {
            ui.longPressHolding = false
            player.setPlaybackSpeed(itemUi.speed)
        }
    }

    /** 横竖屏放大切换：竖屏时锁定横屏，横屏时切回竖屏，不受系统自动旋转设置影响，离开播放页恢复原方向；TV 无操作。 */
    fun toggleFullscreenOrientation(isLandscape: Boolean) {
        if (isTelevisionUi(context)) return
        activity?.requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        showHud(
            PlayerHud(
                icon = if (isLandscape) AppIcons.ExitFullscreen else AppIcons.Fullscreen,
                text = context.getString(
                    if (isLandscape) R.string.player_hud_portrait else R.string.player_hud_landscape,
                ),
            ),
        )
        touchControls()
        closeSettingsSheet()
    }

    fun lockControls() {
        if (ui.isControlsLocked) return
        ui.isControlsLocked = true
        ui.lockOverlayVisible = false
        restoreLongPressSpeedIfNeeded()
        closeAllSheets()
        if (ui.verticalMode == VerticalMode.BRIGHTNESS) {
            ui.brightnessValue = ui.verticalStartBrightness
            applyBrightness(ui.verticalStartBrightness)
        } else if (ui.verticalMode == VerticalMode.VOLUME) {
            applyVolumeLevel(ui.verticalStartVolumeLevel)
        }
        ui.verticalMode = VerticalMode.NONE
        ui.isDraggingSeek = false
        ui.controlsVisible = false
        ui.hud = PlayerHud(AppIcons.Lock, context.getString(R.string.player_hud_locked))
        ui.hudVisible = true
        ui.hudRevision++
    }

    fun unlockControls() {
        if (!ui.isControlsLocked) return
        ui.isControlsLocked = false
        ui.lockOverlayVisible = false
        ui.hud = null
        ui.hudVisible = false
        ui.controlsVisible = true
        ui.interactionTick++
    }

    val toggleControlsLock: () -> Unit = {
        if (ui.isControlsLocked) unlockControls() else lockControls()
    }

    val showLockUnlockOverlay: () -> Unit = {
        if (ui.isControlsLocked) {
            ui.lockOverlayVisible = true
            ui.lockOverlayRevision++
        }
    }

    val hideLockUnlockOverlay: () -> Unit = {
        ui.lockOverlayVisible = false
    }

    val showHud: (PlayerHud) -> Unit = showHud@{ newHud ->
        if (ui.isControlsLocked) return@showHud
        ui.hud = newHud
        ui.hudVisible = true
        ui.hudRevision++
    }

    val applyBrightness: (Float) -> Unit = { value ->
        applyWindowBrightness(activity, value)
    }

    val applyVolumeLevel: (Float) -> Unit = { level ->
        val clamped = VolumeGainPolicy.clampLevel(level)
        ui.volumeLevel = clamped
        engine.applyVolumeLevel(clamped)
    }

    val applySpeed: (Float, Boolean) -> Unit = { newSpeed, persist ->
        val clamped = PlaybackSpeedPolicy.clamp(newSpeed)
        itemUi.speed = clamped
        if (!ui.longPressHolding) {
            player.setPlaybackSpeed(clamped)
        }
        if (persist && SpeedScopePolicy.shouldPersistSelectedSpeed(settingsRepository.settings.value.speedScope)) {
            settingsRepository.setRememberedSpeed(clamped)
        }
    }

    private fun supportsPictureInPicture(): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    val enterPip: () -> Unit = enterPip@{
        if (isVideo && !isInPip) {
            if (isTelevisionUi(context) || !supportsPictureInPicture()) return@enterPip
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
                showHud(
                    PlayerHud(
                        AppIcons.PictureInPictureAlt,
                        context.getString(R.string.player_hud_pip_failed),
                    ),
                )
            }
        }
    }

    val seekTo: (Long, Long) -> Unit = { targetMs, deltaForHud ->
        val safeDuration = ui.durationMs.coerceAtLeast(0L)
        if (safeDuration > 0L) {
            val target = targetMs.coerceIn(0L, safeDuration)
            player.seekTo(target)
            ui.currentPositionMs = target
            val label = when {
                deltaForHud > 0L ->
                    context.getString(R.string.player_forward_seconds, (deltaForHud / 1000).toInt())
                deltaForHud < 0L ->
                    context.getString(R.string.player_rewind_seconds, (-deltaForHud / 1000).toInt())
                else -> formatPlaybackTime(target)
            }
            showHud(
                PlayerHud(
                    icon = if (deltaForHud < 0L) AppIcons.FastRewind else AppIcons.FastForward,
                    text = label,
                ),
            )
        }
        touchControls()
    }

    val stepFrame: (Int) -> Unit = stepFrame@{ direction ->
        if (!isVideo || direction == 0) return@stepFrame
        if (player.playWhenReady || player.isPlaying) {
            player.pause()
            ui.playWhenReady = false
            ui.isPlaying = false
        }
        val durationMs = player.duration.takeIf { it > 0L } ?: ui.durationMs
        if (durationMs > 0L) ui.durationMs = durationMs
        val target = FrameStepPolicy.stepTargetMs(
            currentPositionMs = player.currentPosition,
            durationMs = durationMs,
            direction = direction,
            frameRate = resolveVideoFrameRate(player),
        )
        player.seekTo(target)
        ui.currentPositionMs = target
        val isForward = direction > 0
        showHud(
            PlayerHud(
                icon = if (isForward) {
                    AppIcons.ArrowForward
                } else {
                    AppIcons.ArrowBack
                },
                text = context.getString(
                    if (isForward) {
                        R.string.player_hud_frame_next_format
                    } else {
                        R.string.player_hud_frame_previous_format
                    },
                    formatPlaybackTime(target),
                ),
            ),
        )
        touchControls()
    }

    val replayCurrent: () -> Unit = {
        viewModel.replayCurrent(
            IncognitoPolicy.shouldPersistProgress(settingsRepository.settings.value.incognitoPlayback),
        )
    }

    val retryCurrent: () -> Unit = { viewModel.retryCurrent() }

    val togglePlayPause: () -> Unit = {
        if (ui.isEnded) {
            performPlayerHaptic(
                haptic,
                settingsRepository.settings.value.hapticsEnabled,
                HapticFeedbackType.TextHandleMove,
            )
            replayCurrent()
            ui.isEnded = false
            ui.playWhenReady = true
            ui.isPlaying = true
        } else {
            performPlayerHaptic(
                haptic,
                settingsRepository.settings.value.hapticsEnabled,
                HapticFeedbackType.TextHandleMove,
            )
            if (player.playWhenReady) player.pause() else player.play()
            // 乐观更新：ExoPlayer 的 playWhenReady 同步生效，立即反映播放键图标，不等 200ms 轮询。
            ui.playWhenReady = player.playWhenReady
        }
        touchControls()
    }

    private fun unlockForUserMediaChange() {
        if (ui.isControlsLocked) unlockControls()
    }

    val goPrevious: () -> Unit = {
        unlockForUserMediaChange()
        persistProgress(player.currentPosition, player.duration)
        viewModel.playPrevious()
    }

    val goNext: () -> Unit = {
        unlockForUserMediaChange()
        persistProgress(player.currentPosition, player.duration)
        viewModel.playNext()
    }

    private val sleepTimerActions = PlayerSleepTimerActions(
        context = context,
        sleepTimer = sleepTimer,
        ui = ui,
        showHud = showHud,
        touchControls = touchControls,
    )

    val selectSleepTimer: (SleepTimerOption?) -> Unit = sleepTimerActions.selectSleepTimer

    val selectCustomSleepTimer: (Int) -> Unit = sleepTimerActions.selectCustomSleepTimer

    private val abLoopActions = PlayerAbLoopActions(
        context = context,
        ui = ui,
        itemUi = itemUi,
        showHud = showHud,
        touchControls = touchControls,
    )

    val setAbPointA: () -> Unit = abLoopActions.setAbPointA

    val setAbPointB: () -> Unit = abLoopActions.setAbPointB

    val clearAbRepeat: () -> Unit = abLoopActions.clearAbRepeat

    private fun showEndedState() {
        ui.isEnded = true
        if (ui.backgroundPreparedItemId != null) {
            ui.backgroundPreparedEnded = true
        }
        ui.controlsVisible = true
        ui.hudVisible = false
        ui.interactionTick++
    }

    private val autoAdvanceController = PlayerAutoAdvanceController(
        currentState = { viewModel.uiState.value },
        currentSettings = { settingsRepository.settings.value },
        persistEndedProgress = { persistProgress(player.duration, player.duration) },
        playIndex = viewModel::playIndex,
        replayCurrent = { persist -> viewModel.replayCurrent(persist) },
        prepareItem = ::prepareItemForBackgroundAutoAdvance,
        showEnded = ::showEndedState,
    )

    /**
     * 立即把下一条媒体交给引擎准备播放，不依赖界面重组：
     * 息屏或退到后台时界面收集与 LaunchedEffect 暂停，仍可无缝自动连播。
     */
    private fun prepareItemForBackgroundAutoAdvance(
        item: MediaItemEntity,
        startPositionMs: Long,
        playRequestId: Int,
        liveSettings: AppSettings,
    ) {
        val nextSpeed = SpeedScopePolicy.speedForNewMedia(
            liveSettings.speedScope,
            liveSettings.rememberedSpeed,
        )
        engine.clearExternalSubtitleForNextItem()
        resetTrackSelection(player)
        applyTrackLanguagePreferences(
            player = player,
            preferredAudioLanguage = liveSettings.preferredAudioLanguage,
            preferredSubtitleLanguage = liveSettings.preferredSubtitleLanguage,
        )
        engine.prepareAndPlay(
            uri = item.uri,
            startPositionMs = startPositionMs.coerceAtLeast(0L),
            speed = PlaybackSpeedPolicy.effectiveSpeed(nextSpeed, false),
            title = item.title,
            displayTitle = item.title,
            mediaId = item.id,
        )
        ui.backgroundPreparedItemId = item.id
        ui.backgroundPreparedPlayRequestId = playRequestId
        ui.backgroundPreparedEnded = false
    }

    fun handlePlaybackEnded() {
        autoAdvanceController.onPlaybackEnded(ui.endedBySleepTimer)
    }

    val openSpeedSheet: () -> Unit = openSpeed@{
        if (ui.isControlsLocked) return@openSpeed
        ui.speedSheetVisible = true
        touchControls()
    }

    val openVolumeSheet: () -> Unit = openVolume@{
        if (ui.isControlsLocked) return@openVolume
        ui.equalizerSupported = runCatching { engine.ensureEqualizer() }.getOrDefault(false)
        ui.equalizerEnabled = engine.isEqualizerEnabled()
        ui.equalizerPreset = engine.currentEqualizerPreset()
        ui.equalizerValues = engine.currentEqualizerBandValues()
        ui.volumeSheetVisible = true
        touchControls()
    }

    val openTimerSheet: () -> Unit = openTimer@{
        if (ui.isControlsLocked) return@openTimer
        ui.timerSheetVisible = true
        touchControls()
    }

    val openTracksSheet: () -> Unit = openTracks@{
        if (ui.isControlsLocked) return@openTracks
        ui.tracksSheetVisible = true
        touchControls()
    }

    val openBrightnessSheet: () -> Unit = openBrightness@{
        if (ui.isControlsLocked) return@openBrightness
        ui.brightnessSheetVisible = true
        touchControls()
    }

    val openQueueSheet: () -> Unit = openQueue@{
        if (ui.isControlsLocked) return@openQueue
        ui.queueSheetVisible = true
        touchControls()
    }

    val cycleResize: () -> Unit = {
        ui.resizeIndex = (ui.resizeIndex + 1) % PlayerResizeModes.size
        showHud(
            PlayerHud(
                icon = AppIcons.AspectRatio,
                text = context.getString(
                    R.string.player_hud_resize,
                    context.getString(PlayerResizeModes[ui.resizeIndex].second),
                ),
            ),
        )
        touchControls()
    }

    val closeSpeedSheet: () -> Unit = {
        applySpeed(itemUi.speed, true)
        ui.speedSheetVisible = false
        finishSheetDismiss()
    }

    val closeVolumeSheet: () -> Unit = {
        settingsRepository.setAppVolumeLevel(ui.volumeLevel)
        ui.volumeSheetVisible = false
        finishSheetDismiss()
    }

    val closeTracksSheet: () -> Unit = {
        ui.tracksSheetVisible = false
        finishSheetDismiss()
    }

    val closeBrightnessSheet: () -> Unit = {
        ui.brightnessSheetVisible = false
        finishSheetDismiss()
    }

    val closeTimerSheet: () -> Unit = {
        ui.timerSheetVisible = false
        finishSheetDismiss()
    }

    val closeQueueSheet: () -> Unit = {
        ui.queueSheetVisible = false
        finishSheetDismiss()
    }

    val openSettingsSheet: () -> Unit = openSettings@{
        if (ui.isControlsLocked) return@openSettings
        ui.settingsSheetVisible = true
        touchControls()
    }

    val closeSettingsSheet: () -> Unit = {
        ui.settingsSheetVisible = false
        finishSheetDismiss()
    }

    val openBrightnessSheetFromSettings: () -> Unit = {
        ui.settingsSheetVisible = false
        openBrightnessSheet()
    }

    val openTimerSheetFromSettings: () -> Unit = {
        ui.settingsSheetVisible = false
        openTimerSheet()
    }

    val openTracksSheetFromSettings: () -> Unit = {
        ui.settingsSheetVisible = false
        openTracksSheet()
    }

    val openQueueSheetFromSettings: () -> Unit = {
        ui.settingsSheetVisible = false
        openQueueSheet()
    }

    val onSpeedPreview: (Float) -> Unit = { option -> applySpeed(option, false) }

    val onSpeedCommit: (Float) -> Unit = { option ->
        applySpeed(option, true)
        showHud(
            PlayerHud(
                icon = AppIcons.Speed,
                text = context.getString(
                    R.string.player_hud_speed,
                    PlaybackSpeedPolicy.format(option),
                ),
            ),
        )
        touchControls()
    }

    val onVolumeLevelChange: (Float) -> Unit = { level ->
        applyVolumeLevel(level)
        showHud(
            PlayerHud(
                icon = AppIcons.VolumeUp,
                text = context.getString(
                    R.string.player_hud_volume,
                    VolumeGainPolicy.percentLabel(level),
                ),
                levelFraction = level / VolumeGainPolicy.MAX_LEVEL,
            ),
        )
    }

    val onVolumeCommit: (Float) -> Unit = { level ->
        settingsRepository.setAppVolumeLevel(level)
    }

    private val equalizerActions = PlayerEqualizerActions(
        context = context,
        engine = engine,
        settingsRepository = settingsRepository,
        ui = ui,
        showHud = showHud,
        touchControls = touchControls,
    )

    val onEqualizerEnabledChange: (Boolean) -> Unit = equalizerActions.onEqualizerEnabledChange

    val onEqualizerPresetSelect: (EqualizerPreset) -> Unit = equalizerActions.onEqualizerPresetSelect

    val onEqualizerBandChange: (Int, Int) -> Unit = equalizerActions.onEqualizerBandChange

    val onAudioSelect: (String) -> Unit = { id ->
        itemUi.manualTrackOverride = true
        selectAudioChoice(player, id)
    }

    val onSubtitleSelect: (String?) -> Unit = { id ->
        itemUi.manualTrackOverride = true
        selectSubtitleChoice(player, id)
    }

    val onRemoveExternalSubtitle: () -> Unit = {
        subtitleState.remove(itemUri)
        touchControls()
    }

    val onRemoveLyrics: () -> Unit = {
        lyricsState.remove(itemUri)
        touchControls()
    }

    val onBrightnessChange: (Float) -> Unit = { value ->
        val stepped = ((value.coerceIn(0.01f, 1f) * 100f).roundToInt() / 100f)
            .coerceIn(0.01f, 1f)
        ui.brightnessValue = stepped
        applyBrightness(stepped)
    }

    val onFollowSystemBrightness: () -> Unit = {
        applyWindowBrightness(activity, -1f)
        ui.brightnessValue = resolveSystemBrightness(context)
    }

    val onSelectQueueIndex: (Int) -> Unit = { index ->
        if (index != viewModel.uiState.value.currentIndex) {
            unlockForUserMediaChange()
            persistProgress(player.currentPosition, player.duration)
            viewModel.playIndex(index)
        }
    }

    val onRepeatModeChange: (RepeatMode) -> Unit = { mode ->
        viewModel.setRepeatMode(mode)
        touchControls()
    }
}
