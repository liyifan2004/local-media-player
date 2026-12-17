/*
[INPUT]: 依赖 android.app.Activity/PictureInPictureParams、android.content.Context、android.content.pm.PackageManager、android.util.Rational；依赖 Compose HapticFeedback/HapticFeedbackType 与图标；依赖 Media3 Player；依赖 data.AppSettingsRepository、domain（AbRepeatError、FrameStepPolicy、IncognitoPolicy、PipAspectPolicy、PlaybackEndAction、PlaybackQueuePolicy、PlaybackSpeedPolicy、RepeatMode、ScreenLayoutPolicy、ScreenWidthClass、SleepTimerOption、SpeedScopePolicy、VolumeGainPolicy）、playback.PlaybackEngine、ui.formatPlaybackTime、ui.components.isTelevisionUi、R.string.player_* 资源、同包 PlayerViewModel、PlayerScreenState、PlayerItemState、PlayerSleepTimerState、PlayerExternalSubtitleController、PlayerLyricsController、PlayerHud、PlayerResizeModes、PlayerEqualizerActions、PlayerAbLoopActions、PlayerSleepTimerActions、PlayerAutoAdvanceController
[OUTPUT]: 导出 PlayerScreenActions（含 onEqualizerBandPreview 与 onEqualizerBandChange/提交区分）、AB_LOOP_SEEK_THROTTLE_MS 与 abRepeatErrorMessage(context, error)
[POS]: ui/player 的播放页动作集合（播放结束自动连播委托 PlayerAutoAdvanceController 读取实时状态并同步准备引擎）。PlayerScreen 以稳定键 remember 构造它；构造后不持有 settings/state 快照，倍速作用域/无痕/触觉按 settingsRepository.settings.value 实时读取；全部状态写入经 PlayerScreenState/PlayerItemState 意图方法；弹层统一通过 openSheet/closeSheet 单源 activeSheet（从设置弹层打开子弹层直接切换 activeSheet，由弹层宿主播放收起动画）；toggleFullscreenOrientation 仅紧凑宽度且非多窗口执行；togglePlayPause 触觉只触发一次；音量/亮度/均衡器/seek/A-B 循环动作保持原行为。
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
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.ScreenWidthClass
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
    val touchControls: () -> Unit = { ui.noteInteraction() }

    private fun closeAllSheets() {
        ui.closeAllSheets()
    }

    /**
     * 关闭弹层后恢复控制层可见并重置自动隐藏计时：防止子面板关闭瞬间控制层已隐藏，
     * 返回后只剩视频画面（甚至 SurfaceView 失帧时呈全黑）而无任何可操作入口。
     */
    private fun finishSheetDismiss() {
        if (!ui.isControlsLocked) ui.showControls()
        touchControls()
    }

    private fun restoreLongPressSpeedIfNeeded() {
        if (ui.longPressHolding) {
            ui.applyLongPressHolding(false)
            player.setPlaybackSpeed(itemUi.speed)
        }
    }

    /** 横竖屏放大切换：竖屏时锁定横屏，横屏时切回竖屏，不受系统自动旋转设置影响，离开播放页恢复原方向；TV 无操作。 */
    fun toggleFullscreenOrientation(isLandscape: Boolean) {
        if (isTelevisionUi(context)) return
        val configuration = activity?.resources?.configuration ?: context.resources.configuration
        val compactWidth = ScreenLayoutPolicy.widthClass(configuration.screenWidthDp.toFloat()) ==
            ScreenWidthClass.COMPACT
        if (!compactWidth || activity?.isInMultiWindowMode == true) return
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
        ui.lockControls()
        restoreLongPressSpeedIfNeeded()
        closeAllSheets()
        when (ui.finishVerticalAdjust()) {
            VerticalMode.BRIGHTNESS -> {
                val startBrightness = ui.verticalStartBrightness
                ui.applyBrightnessValue(startBrightness)
                applyBrightness(startBrightness)
            }

            VerticalMode.VOLUME -> applyVolumeLevel(ui.verticalStartVolumeLevel)
            VerticalMode.NONE -> Unit
        }
        ui.stopSeekDrag()
        ui.hideControls()
        ui.showHud(PlayerHud(AppIcons.Lock, context.getString(R.string.player_hud_locked)))
    }

    fun unlockControls() {
        if (!ui.isControlsLocked) return
        ui.unlockControls()
        ui.clearHud()
        ui.showControls()
        ui.noteInteraction()
    }

    val toggleControlsLock: () -> Unit = {
        if (ui.isControlsLocked) unlockControls() else lockControls()
    }

    val showLockUnlockOverlay: () -> Unit = {
        if (ui.isControlsLocked) {
            ui.showLockOverlay()
        }
    }

    val hideLockUnlockOverlay: () -> Unit = {
        ui.hideLockOverlay()
    }

    val showHud: (PlayerHud) -> Unit = showHud@{ newHud ->
        if (ui.isControlsLocked) return@showHud
        ui.showHud(newHud)
    }

    val applyBrightness: (Float) -> Unit = { value ->
        applyWindowBrightness(activity, value)
    }

    val applyVolumeLevel: (Float) -> Unit = { level ->
        val clamped = VolumeGainPolicy.clampLevel(level)
        ui.applyVolumeLevel(clamped)
        engine.applyVolumeLevel(clamped)
    }

    val applySpeed: (Float, Boolean) -> Unit = { newSpeed, persist ->
        val clamped = PlaybackSpeedPolicy.clamp(newSpeed)
        itemUi.applySpeed(clamped)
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
            ui.setCurrentPosition(target)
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
            ui.pauseOptimistic()
        }
        val durationMs = player.duration.takeIf { it > 0L } ?: ui.durationMs
        ui.setDurationIfKnown(durationMs)
        val target = FrameStepPolicy.stepTargetMs(
            currentPositionMs = player.currentPosition,
            durationMs = durationMs,
            direction = direction,
            frameRate = resolveVideoFrameRate(player),
        )
        player.seekTo(target)
        ui.setCurrentPosition(target)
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
        performPlayerHaptic(
            haptic,
            settingsRepository.settings.value.hapticsEnabled,
            HapticFeedbackType.TextHandleMove,
        )
        if (ui.isEnded) {
            replayCurrent()
            ui.applyEnded(false)
            ui.playOptimistic()
        } else {
            if (player.playWhenReady) player.pause() else player.play()
            // 乐观更新：ExoPlayer 的 playWhenReady 同步生效，立即反映播放键图标，不等 200ms 轮询。
            ui.applyPlayWhenReady(player.playWhenReady)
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
        ui.applyEnded(true)
        ui.markBackgroundPreparedEnded()
        ui.showControls()
        ui.hideHud()
        ui.noteInteraction()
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
        ui.markBackgroundPrepared(item.id, playRequestId)
    }

    fun handlePlaybackEnded() {
        autoAdvanceController.onPlaybackEnded(ui.endedBySleepTimer)
    }

    val openSpeedSheet: () -> Unit = openSpeed@{
        if (ui.isControlsLocked) return@openSpeed
        ui.openSheet(PlayerSheet.SPEED)
        touchControls()
    }

    val openVolumeSheet: () -> Unit = openVolume@{
        if (ui.isControlsLocked) return@openVolume
        ui.applyEqualizerSupported(runCatching { engine.ensureEqualizer() }.getOrDefault(false))
        ui.applyEqualizerEnabled(engine.isEqualizerEnabled())
        ui.applyEqualizerPreset(engine.currentEqualizerPreset())
        ui.applyEqualizerValues(engine.currentEqualizerBandValues())
        ui.openSheet(PlayerSheet.VOLUME)
        touchControls()
    }

    val openTimerSheet: () -> Unit = openTimer@{
        if (ui.isControlsLocked) return@openTimer
        ui.openSheet(PlayerSheet.TIMER)
        touchControls()
    }

    val openTracksSheet: () -> Unit = openTracks@{
        if (ui.isControlsLocked) return@openTracks
        ui.openSheet(PlayerSheet.TRACKS)
        touchControls()
    }

    val openBrightnessSheet: () -> Unit = openBrightness@{
        if (ui.isControlsLocked) return@openBrightness
        ui.openSheet(PlayerSheet.BRIGHTNESS)
        touchControls()
    }

    val openQueueSheet: () -> Unit = openQueue@{
        if (ui.isControlsLocked) return@openQueue
        ui.openSheet(PlayerSheet.QUEUE)
        touchControls()
    }

    val cycleResize: () -> Unit = {
        val newIndex = ui.advanceResizeIndex(PlayerResizeModes.size)
        showHud(
            PlayerHud(
                icon = AppIcons.AspectRatio,
                text = context.getString(
                    R.string.player_hud_resize,
                    context.getString(PlayerResizeModes[newIndex].second),
                ),
            ),
        )
        touchControls()
    }

    val closeSpeedSheet: () -> Unit = {
        applySpeed(itemUi.speed, true)
        ui.closeSheet(PlayerSheet.SPEED)
        finishSheetDismiss()
    }

    val closeVolumeSheet: () -> Unit = {
        settingsRepository.setAppVolumeLevel(ui.volumeLevel)
        ui.closeSheet(PlayerSheet.VOLUME)
        finishSheetDismiss()
    }

    val closeTracksSheet: () -> Unit = {
        ui.closeSheet(PlayerSheet.TRACKS)
        finishSheetDismiss()
    }

    val closeBrightnessSheet: () -> Unit = {
        ui.closeSheet(PlayerSheet.BRIGHTNESS)
        finishSheetDismiss()
    }

    val closeTimerSheet: () -> Unit = {
        ui.closeSheet(PlayerSheet.TIMER)
        finishSheetDismiss()
    }

    val closeQueueSheet: () -> Unit = {
        ui.closeSheet(PlayerSheet.QUEUE)
        finishSheetDismiss()
    }

    val openSettingsSheet: () -> Unit = openSettings@{
        if (ui.isControlsLocked) return@openSettings
        ui.openSheet(PlayerSheet.SETTINGS)
        touchControls()
    }

    val closeSettingsSheet: () -> Unit = {
        ui.closeSheet(PlayerSheet.SETTINGS)
        finishSheetDismiss()
    }

    val openBrightnessSheetFromSettings: () -> Unit = {
        openBrightnessSheet()
    }

    val openTimerSheetFromSettings: () -> Unit = {
        openTimerSheet()
    }

    val openTracksSheetFromSettings: () -> Unit = {
        openTracksSheet()
    }

    val openQueueSheetFromSettings: () -> Unit = {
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

    val onEqualizerBandPreview: (Int, Int) -> Unit = equalizerActions.onEqualizerBandPreview

    val onEqualizerBandChange: (Int, Int) -> Unit = equalizerActions.onEqualizerBandChange

    val onAudioSelect: (String) -> Unit = { id ->
        itemUi.applyManualTrackOverride(true)
        selectAudioChoice(player, id)
    }

    val onSubtitleSelect: (String?) -> Unit = { id ->
        itemUi.applyManualTrackOverride(true)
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
        ui.applyBrightnessValue(stepped)
        applyBrightness(stepped)
    }

    val onFollowSystemBrightness: () -> Unit = {
        applyWindowBrightness(activity, -1f)
        ui.applyBrightnessValue(resolveSystemBrightness(context))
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
