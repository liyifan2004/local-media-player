/*
[INPUT]: 依赖 android.app.Activity/PictureInPictureParams、android.content.Context、android.os.SystemClock、android.util.Rational；依赖 Compose HapticFeedback/HapticFeedbackType 与图标（AspectRatio、FastForward、FastRewind、PictureInPictureAlt、Repeat、Speed、Timer、AutoMirrored VolumeUp）；依赖 Media3 Player；依赖 data.AppSettingsRepository、domain.AppSettings、playback.PlaybackEngine、ui.formatPlaybackTime、domain（AbRepeatError、AbRepeatPolicy、AudioEqualizerPolicy、EqualizerPreset、IncognitoPolicy、PipAspectPolicy、PlaybackEndAction、PlaybackQueuePolicy、PlaybackSpeedPolicy、RepeatMode、SleepTimerOption、SleepTimerPolicy、SleepTimerState、SpeedScopePolicy、VolumeGainPolicy）；依赖同包 PlayerViewModel、PlayerUiState、PlayerScreenState、PlayerItemState、PlayerSleepTimerState、PlayerExternalSubtitleController、PlayerHud、PlayerResizeModes、performPlayerHaptic、applyWindowBrightness、resolveSystemBrightness、selectAudioChoice、selectSubtitleChoice
[OUTPUT]: 导出 PlayerScreenActions（播放页回调集合）、AB_LOOP_SEEK_THROTTLE_MS 与 abRepeatErrorMessage
[POS]: ui/player 的播放页动作集合。PlayerScreen 构造它并传给手势宿主、布局与弹层绑定；集中承载播放/暂停与受 settings.hapticsEnabled 控制的轻触觉反馈（经 performPlayerHaptic）、错误原位重试（retryCurrent 委托 PlayerViewModel.retryCurrent 且不写进度）、seek、上下集、A-B 循环设置与清除、画中画进入、倍速与音量应用、均衡器开关/预设/自定义 5 段增益实时调节与归属预设判定（引擎应用成功后经 AppSettingsRepository.saveEqualizerState/setEqualizerEnabled 持久化，失败不写入）、亮度调整、定时停止预设与自定义分钟选择及清除、弹层开关与各弹层回调、播放结束按 PlaybackQueuePolicy.resolveEndAction 与 settings.autoPlayNext 决定自动前进、重播当前项或显示结束态（定时停止结束优先显示结束态）、外挂字幕移除、防误触锁定/解锁（锁定时收起全部弹层、恢复长按倍速与纵向拖动初值、隐藏 HUD 与纵向模式，解锁时恢复控制层并重置自动隐藏计时，另提供解锁浮层显示/隐藏与锁定态 HUD 拦截），保持原回调时机与文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.os.SystemClock
import android.util.Rational
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.media3.common.Player
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.domain.AbRepeatError
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AudioEqualizerPolicy
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.domain.IncognitoPolicy
import com.liyifan.oneframe.domain.PipAspectPolicy
import com.liyifan.oneframe.domain.PlaybackEndAction
import com.liyifan.oneframe.domain.PlaybackQueuePolicy
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.RepeatMode
import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.domain.SpeedScopePolicy
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.playback.PlaybackEngine
import com.liyifan.oneframe.ui.formatPlaybackTime
import kotlin.math.roundToInt

internal const val AB_LOOP_SEEK_THROTTLE_MS: Long = 500L

internal fun abRepeatErrorMessage(error: AbRepeatError?): String = when (error) {
    AbRepeatError.NO_A_POINT -> "请先设置 A 点"
    AbRepeatError.INVALID_POSITION -> "当前位置无效"
    AbRepeatError.EXCEEDS_DURATION -> "位置超出媒体时长"
    AbRepeatError.TOO_CLOSE_TO_A -> "B 点需距 A 点至少 1 秒"
    null -> "无法设置 A-B 循环"
}

internal class PlayerScreenActions(
    private val context: Context,
    private val activity: Activity?,
    private val engine: PlaybackEngine,
    private val player: Player,
    private val viewModel: PlayerViewModel,
    private val settings: AppSettings,
    private val settingsRepository: AppSettingsRepository,
    private val haptic: HapticFeedback,
    private val state: PlayerUiState,
    private val itemUri: String,
    private val ui: PlayerScreenState,
    private val itemUi: PlayerItemState,
    private val sleepTimer: PlayerSleepTimerState,
    private val subtitleState: PlayerExternalSubtitleController,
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
    }

    private fun restoreLongPressSpeedIfNeeded() {
        if (ui.longPressHolding) {
            ui.longPressHolding = false
            player.setPlaybackSpeed(itemUi.speed)
        }
    }

    fun lockControls() {
        if (ui.isControlsLocked) return
        ui.isControlsLocked = true
        ui.lockOverlayVisible = false
        restoreLongPressSpeedIfNeeded()
        closeAllSheets()
        ui.hud = null
        ui.hudVisible = false
        if (ui.verticalMode == VerticalMode.BRIGHTNESS) {
            ui.brightnessValue = ui.verticalStartBrightness
            applyBrightness(ui.verticalStartBrightness)
        } else if (ui.verticalMode == VerticalMode.VOLUME) {
            applyVolumeLevel(ui.verticalStartVolumeLevel)
        }
        ui.verticalMode = VerticalMode.NONE
        ui.isDraggingSeek = false
        ui.controlsVisible = false
    }

    fun unlockControls() {
        if (!ui.isControlsLocked) return
        ui.isControlsLocked = false
        ui.lockOverlayVisible = false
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
        if (persist && SpeedScopePolicy.shouldPersistSelectedSpeed(settings.speedScope)) {
            settingsRepository.setRememberedSpeed(clamped)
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

    val seekTo: (Long, Long) -> Unit = { targetMs, deltaForHud ->
        val safeDuration = ui.durationMs.coerceAtLeast(0L)
        if (safeDuration > 0L) {
            val target = targetMs.coerceIn(0L, safeDuration)
            player.seekTo(target)
            ui.currentPositionMs = target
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

    val replayCurrent: () -> Unit = {
        viewModel.replayCurrent(IncognitoPolicy.shouldPersistProgress(settings.incognitoPlayback))
    }

    val retryCurrent: () -> Unit = { viewModel.retryCurrent() }

    val togglePlayPause: () -> Unit = {
        if (ui.isEnded) {
            replayCurrent()
        } else {
            performPlayerHaptic(haptic, settings.hapticsEnabled, HapticFeedbackType.TextHandleMove)
            if (player.playWhenReady) player.pause() else player.play()
            // 乐观更新：ExoPlayer 的 playWhenReady 同步生效，立即反映播放键图标，不等 200ms 轮询。
            ui.playWhenReady = player.playWhenReady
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

    private fun applySleepTimerState(newState: SleepTimerState, nowElapsedRealtimeMs: Long, label: String) {
        sleepTimer.optionKey = newState.option?.name
        sleepTimer.deadlineMs = newState.deadlineElapsedRealtimeMs
        sleepTimer.customMinutes = newState.customMinutes
        sleepTimer.remainingText = newState.deadlineElapsedRealtimeMs?.let { deadline ->
            SleepTimerPolicy.formatRemaining(deadline - nowElapsedRealtimeMs)
        }
        showHud(PlayerHud(Icons.Rounded.Timer, label))
    }

    val selectSleepTimer: (SleepTimerOption?) -> Unit = { option ->
        if (option == null) {
            sleepTimer.clear()
            showHud(PlayerHud(Icons.Rounded.Timer, "已关闭定时停止"))
        } else {
            val now = SystemClock.elapsedRealtime()
            if (option == SleepTimerOption.CUSTOM) {
                val newState = SleepTimerPolicy.startCustom(SleepTimerPolicy.CUSTOM_DEFAULT_MINUTES, now)
                applySleepTimerState(
                    newState = newState,
                    nowElapsedRealtimeMs = now,
                    label = "定时停止 · ${newState.customMinutes} 分钟",
                )
            } else {
                val newState = SleepTimerPolicy.start(option, now)
                val label = when (option) {
                    SleepTimerOption.END_OF_CURRENT -> "播完当前媒体后停止"
                    else -> "定时停止 · ${option.durationMinutes} 分钟"
                }
                applySleepTimerState(newState, now, label)
            }
        }
        ui.timerSheetVisible = false
        ui.interactionTick++
    }

    val selectCustomSleepTimer: (Int) -> Unit = { minutes ->
        val now = SystemClock.elapsedRealtime()
        val clamped = SleepTimerPolicy.clampCustomMinutes(minutes)
        val newState = SleepTimerPolicy.startCustom(clamped, now)
        applySleepTimerState(newState, now, "定时停止 · $clamped 分钟")
        ui.timerSheetVisible = false
        ui.interactionTick++
    }

    private fun displayedPositionMs(): Long =
        if (ui.isDraggingSeek) ui.dragSeekPositionMs else ui.currentPositionMs

    private fun knownDurationForAb(): Long? = ui.durationMs.takeIf { it > 0L }

    val setAbPointA: () -> Unit = {
        val target = displayedPositionMs().coerceAtLeast(0L)
        val knownDuration = knownDurationForAb()
        val error = AbRepeatPolicy.validateA(target, knownDuration)
        val updated = AbRepeatPolicy.setA(itemUi.abRepeatState, target, knownDuration)
        if (error == null && updated != null) {
            itemUi.abRepeatState = updated
            itemUi.lastAbLoopSeekAtMs = 0L
            itemUi.abLoopHintShown = false
            showHud(PlayerHud(Icons.Rounded.Repeat, "已设置 A 点 ${formatPlaybackTime(target)}"))
        } else {
            showHud(PlayerHud(Icons.Rounded.Repeat, abRepeatErrorMessage(error)))
        }
        touchControls()
    }

    val setAbPointB: () -> Unit = {
        val target = displayedPositionMs().coerceAtLeast(0L)
        val knownDuration = knownDurationForAb()
        val error = AbRepeatPolicy.validateB(itemUi.abRepeatState, target, knownDuration)
        val updated = AbRepeatPolicy.setB(itemUi.abRepeatState, target, knownDuration)
        if (error == null && updated != null) {
            itemUi.abRepeatState = updated
            itemUi.lastAbLoopSeekAtMs = 0L
            itemUi.abLoopHintShown = false
            showHud(PlayerHud(Icons.Rounded.Repeat, "已设置 B 点 ${formatPlaybackTime(target)} · A-B 循环"))
        } else {
            showHud(PlayerHud(Icons.Rounded.Repeat, abRepeatErrorMessage(error)))
        }
        touchControls()
    }

    val clearAbRepeat: () -> Unit = {
        itemUi.abRepeatState = AbRepeatPolicy.clear()
        itemUi.lastAbLoopSeekAtMs = 0L
        itemUi.abLoopHintShown = false
        showHud(PlayerHud(Icons.Rounded.Repeat, "已清除 A-B 循环"))
        touchControls()
    }

    private fun showEndedState() {
        ui.isEnded = true
        ui.controlsVisible = true
        ui.hudVisible = false
        ui.interactionTick++
    }

    fun handlePlaybackEnded() {
        persistProgress(player.duration, player.duration)
        if (ui.endedBySleepTimer) {
            showEndedState()
            return
        }
        val action = PlaybackQueuePolicy.resolveEndAction(
            currentIndex = state.currentIndex,
            size = state.siblings.size,
            repeatMode = state.repeatMode,
            autoPlayNext = settings.autoPlayNext,
        )
        when (action) {
            PlaybackEndAction.SHOW_ENDED -> showEndedState()
            PlaybackEndAction.REPLAY_CURRENT -> replayCurrent()
            PlaybackEndAction.ADVANCE -> {
                val nextIndex = PlaybackQueuePolicy.resolveNextIndex(
                    currentIndex = state.currentIndex,
                    size = state.siblings.size,
                    repeatMode = state.repeatMode,
                    userInitiated = false,
                )
                when {
                    nextIndex == null -> showEndedState()
                    nextIndex == state.currentIndex -> replayCurrent()
                    else -> viewModel.playIndex(nextIndex)
                }
            }
        }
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
                icon = Icons.Rounded.AspectRatio,
                text = "画面 · ${PlayerResizeModes[ui.resizeIndex].second}",
            ),
        )
        touchControls()
    }

    val closeSpeedSheet: () -> Unit = {
        applySpeed(itemUi.speed, true)
        ui.speedSheetVisible = false
        touchControls()
    }

    val closeVolumeSheet: () -> Unit = {
        settingsRepository.setAppVolumeLevel(ui.volumeLevel)
        ui.volumeSheetVisible = false
        touchControls()
    }

    val closeTracksSheet: () -> Unit = {
        ui.tracksSheetVisible = false
        touchControls()
    }

    val closeBrightnessSheet: () -> Unit = {
        ui.brightnessSheetVisible = false
        touchControls()
    }

    val closeTimerSheet: () -> Unit = {
        ui.timerSheetVisible = false
        touchControls()
    }

    val closeQueueSheet: () -> Unit = {
        ui.queueSheetVisible = false
        touchControls()
    }

    val onSpeedPreview: (Float) -> Unit = { option -> applySpeed(option, false) }

    val onSpeedCommit: (Float) -> Unit = { option ->
        applySpeed(option, true)
        showHud(PlayerHud(icon = Icons.Rounded.Speed, text = "倍速 ${PlaybackSpeedPolicy.format(option)}"))
        touchControls()
    }

    val onVolumeLevelChange: (Float) -> Unit = { level ->
        applyVolumeLevel(level)
        showHud(
            PlayerHud(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                text = "音量 ${VolumeGainPolicy.percentLabel(level)}",
                levelFraction = level / VolumeGainPolicy.MAX_LEVEL,
            ),
        )
    }

    val onVolumeCommit: (Float) -> Unit = { level ->
        settingsRepository.setAppVolumeLevel(level)
    }

    val onEqualizerEnabledChange: (Boolean) -> Unit = { enabledValue ->
        if (!enabledValue) {
            val disabled = runCatching { engine.setEqualizerEnabled(false) }.getOrDefault(false)
            if (disabled) {
                ui.equalizerEnabled = false
                settingsRepository.setEqualizerEnabled(false)
            }
        } else {
            val supported = runCatching { engine.ensureEqualizer() }.getOrDefault(false)
            ui.equalizerSupported = supported
            if (supported) {
                val customBands = if (ui.equalizerPreset == EqualizerPreset.CUSTOM) {
                    clampedBandShorts(ui.equalizerValues)
                } else {
                    null
                }
                val applied = runCatching {
                    engine.applyEqualizerPreset(ui.equalizerPreset, customBands)
                }.getOrDefault(false)
                ui.equalizerEnabled = applied
                if (applied) {
                    ui.equalizerValues = engine.currentEqualizerBandValues()
                    settingsRepository.saveEqualizerState(
                        enabled = true,
                        preset = ui.equalizerPreset,
                        values = ui.equalizerValues,
                    )
                } else {
                    showHud(PlayerHud(Icons.AutoMirrored.Rounded.VolumeUp, "均衡器启用失败"))
                }
            } else {
                ui.equalizerEnabled = false
                showHud(PlayerHud(Icons.AutoMirrored.Rounded.VolumeUp, "当前设备不支持均衡器"))
            }
        }
        touchControls()
    }

    val onEqualizerPresetSelect: (EqualizerPreset) -> Unit = { preset ->
        val customBands = if (preset == EqualizerPreset.CUSTOM) {
            clampedBandShorts(ui.equalizerValues)
        } else {
            null
        }
        val applied = runCatching {
            engine.applyEqualizerPreset(preset, customBands)
        }.getOrDefault(false)
        ui.equalizerSupported = applied || engine.isEqualizerAvailable()
        if (applied) {
            ui.equalizerPreset = preset
            ui.equalizerEnabled = true
            ui.equalizerValues = if (preset == EqualizerPreset.CUSTOM) {
                engine.currentEqualizerBandValues()
            } else {
                AudioEqualizerPolicy.valuesFor(preset).map { it.toInt() }
            }
            settingsRepository.saveEqualizerState(
                enabled = true,
                preset = preset,
                values = ui.equalizerValues,
            )
        } else {
            showHud(PlayerHud(Icons.AutoMirrored.Rounded.VolumeUp, "均衡器预设应用失败"))
        }
        touchControls()
    }

    val onEqualizerBandChange: (Int, Int) -> Unit = { index, level ->
        val updated = AudioEqualizerPolicy.updateBand(ui.equalizerValues, index, level)
        if (updated != ui.equalizerValues) {
            val assigned = AudioEqualizerPolicy.assignedPresetAfterManualEdit(updated)
            val applied = runCatching {
                if (assigned == EqualizerPreset.CUSTOM) {
                    engine.applyEqualizerBandValues(updated)
                } else {
                    engine.applyEqualizerPreset(assigned)
                }
            }.getOrDefault(false)
            ui.equalizerSupported = applied || engine.isEqualizerAvailable()
            if (applied) {
                ui.equalizerPreset = assigned
                ui.equalizerValues = updated
                ui.equalizerEnabled = true
                settingsRepository.saveEqualizerState(
                    enabled = true,
                    preset = assigned,
                    values = updated,
                )
            } else {
                showHud(PlayerHud(Icons.AutoMirrored.Rounded.VolumeUp, "均衡器调节失败"))
            }
        }
        touchControls()
    }

    private fun clampedBandShorts(values: List<Int>): List<Short> =
        values.map { level ->
            level.coerceIn(
                AudioEqualizerPolicy.MIN_GAIN_DB.toInt(),
                AudioEqualizerPolicy.MAX_GAIN_DB.toInt(),
            ).toShort()
        }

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
        if (index != state.currentIndex) {
            persistProgress(player.currentPosition, player.duration)
            viewModel.playIndex(index)
        }
    }

    val onRepeatModeChange: (RepeatMode) -> Unit = { mode ->
        viewModel.setRepeatMode(mode)
        touchControls()
    }
}
