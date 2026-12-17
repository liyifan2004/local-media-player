/*
[INPUT]: 依赖 android.content.Context 与 android.os.SystemClock；依赖 Compose runtime（Composable、LaunchedEffect、remember、rememberSaveable、mutableStateOf、mutableFloatStateOf、mutableIntStateOf、mutableLongStateOf、getValue/setValue、saveable.listSaver）、ui.focus.FocusRequester；依赖 Material3（ExperimentalMaterial3Api、SheetState、rememberModalBottomSheetState）；依赖 data.MediaItemEntity、domain（AbRepeatPolicy、AbRepeatState、AppSettings、AudioEqualizerPolicy、EqualizerPreset、PlaybackErrorCategory、SleepTimerOption、SleepTimerState、VolumeGainPolicy）与 playback.PlaybackEngine；依赖同包 PlayerHud、SleepTimerStorage/SharedPreferencesSleepTimerStorage/NoOpSleepTimerStorage 与 SleepTimerPersistence
[OUTPUT]: 导出 VerticalMode 枚举、PlayerSheet 枚举、PlayerScreenState、PlayerItemState、PlayerSheetStates、PlayerSleepTimerState 状态类、PlayerScreenState.displayedPositionMs 扩展与一次初始化工厂 rememberInitialPlayerScreenState、rememberPlayerItemState、rememberPlayerSheetStates、rememberPlayerSleepTimerState
[POS]: ui/player 的播放页状态容器。全部状态字段私有 setter，仅经意图方法变更：播放快照、条目准备、控制层显隐、弹层单源 activeSheet、弹层触发焦点记录与消费、HUD、手势、锁定与错误意图方法；错误态（类别、截断详情与关联 playRequestId）随 listSaver 保存并在旋转/返回时恢复以识别同一次失败；rememberInitialPlayerScreenState 明确只在首次创建读取 item/settings/engine 初值，配置重建经 listSaver 保留比例模式、锁定、控制层、音量、亮度、均衡器与错误 UI 状态；条目级 PlayerItemState 按 itemId 重建并经方法更新倍速、轨道覆盖与 A-B 循环；PlayerSleepTimerState 以 rememberSaveable 与 SleepTimerStorage 持久化 wall-clock 截止时间。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.os.SystemClock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.AudioEqualizerPolicy
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.domain.PlaybackErrorCategory
import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.playback.PlaybackEngine

internal enum class VerticalMode { NONE, BRIGHTNESS, VOLUME }

internal enum class PlayerSheet { SPEED, VOLUME, TIMER, TRACKS, BRIGHTNESS, QUEUE, SETTINGS }

@Stable
internal class PlayerScreenState(
    initialDurationMs: Long,
    initialVolumeLevel: Float,
    equalizerSupportedInitially: Boolean,
    equalizerEnabledInitially: Boolean,
    equalizerPresetInitially: EqualizerPreset,
    equalizerValuesInitially: List<Int> = AudioEqualizerPolicy.resetCustom(),
) {
    var isPlaying by mutableStateOf(false)
        private set
    var playWhenReady by mutableStateOf(false)
        private set
    var isBuffering by mutableStateOf(false)
        private set
    var currentPositionMs by mutableLongStateOf(0L)
        private set
    var bufferedPositionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(initialDurationMs)
        private set
    var isEnded by mutableStateOf(false)
        private set
    var endedBySleepTimer by mutableStateOf(false)
        private set
    var playbackErrorCategory by mutableStateOf<PlaybackErrorCategory?>(null)
        private set
    var playbackErrorDetail by mutableStateOf<String?>(null)
        private set
    var errorPlayRequestId by mutableIntStateOf(-1)
        private set
    var controlsVisible by mutableStateOf(true)
        private set
    var controlsHaveFocus by mutableStateOf(false)
        private set
    var interactionTick by mutableIntStateOf(0)
        private set
    var longPressHolding by mutableStateOf(false)
        private set
    var activeSheet by mutableStateOf<PlayerSheet?>(null)
        private set
    val speedSheetVisible: Boolean get() = activeSheet == PlayerSheet.SPEED
    val volumeSheetVisible: Boolean get() = activeSheet == PlayerSheet.VOLUME
    val timerSheetVisible: Boolean get() = activeSheet == PlayerSheet.TIMER
    val tracksSheetVisible: Boolean get() = activeSheet == PlayerSheet.TRACKS
    val brightnessSheetVisible: Boolean get() = activeSheet == PlayerSheet.BRIGHTNESS
    val queueSheetVisible: Boolean get() = activeSheet == PlayerSheet.QUEUE
    val settingsSheetVisible: Boolean get() = activeSheet == PlayerSheet.SETTINGS
    var volumeLevel by mutableFloatStateOf(initialVolumeLevel)
        private set
    var equalizerSupported by mutableStateOf(equalizerSupportedInitially)
        private set
    var equalizerEnabled by mutableStateOf(equalizerEnabledInitially)
        private set
    var equalizerPreset by mutableStateOf(equalizerPresetInitially)
        private set
    var equalizerValues by mutableStateOf(equalizerValuesInitially)
        private set
    var isDraggingSeek by mutableStateOf(false)
        private set
    var backgroundPreparedItemId by mutableStateOf<Long?>(null)
        private set
    var backgroundPreparedPlayRequestId by mutableIntStateOf(-1)
        private set
    var backgroundPreparedEnded by mutableStateOf(false)
        private set
    var dragSeekPositionMs by mutableLongStateOf(0L)
        private set
    var resizeIndex by mutableIntStateOf(0)
        private set
    var hud by mutableStateOf<PlayerHud?>(null)
        private set
    var hudVisible by mutableStateOf(false)
        private set
    var hudRevision by mutableIntStateOf(0)
        private set
    var brightnessValue by mutableFloatStateOf(0.5f)
        private set
    var horizontalDragStartPositionMs by mutableLongStateOf(0L)
        private set
    var verticalMode by mutableStateOf(VerticalMode.NONE)
        private set
    var verticalStartBrightness by mutableFloatStateOf(0.5f)
        private set
    var verticalStartVolumeLevel by mutableFloatStateOf(VolumeGainPolicy.DEFAULT_LEVEL)
        private set
    var pipWasActive by mutableStateOf(false)
        private set
    var touchExplorationEnabled by mutableStateOf(false)
        private set
    var isCapturing by mutableStateOf(false)
        private set
    var isControlsLocked by mutableStateOf(false)
        private set
    var lockOverlayVisible by mutableStateOf(false)
        private set
    var lockOverlayRevision by mutableIntStateOf(0)
        private set

    fun applyPlaybackSnapshot(
        isPlaying: Boolean,
        playWhenReady: Boolean,
        isBuffering: Boolean,
        durationMs: Long,
        bufferedPositionMs: Long,
        currentPositionMs: Long,
    ) {
        this.isPlaying = isPlaying
        this.playWhenReady = playWhenReady
        this.isBuffering = isBuffering
        if (durationMs > 0L) this.durationMs = durationMs
        this.bufferedPositionMs = bufferedPositionMs
        if (!isDraggingSeek) this.currentPositionMs = currentPositionMs
    }

    fun resetPlaybackForItemChange() {
        isEnded = false
        endedBySleepTimer = false
        longPressHolding = false
        setPlaybackError(null, null, showControls = false)
        clearHud()
        isDraggingSeek = false
        verticalMode = VerticalMode.NONE
    }

    fun applyPreparedPlayerState(
        currentPositionMs: Long,
        bufferedPositionMs: Long,
        durationMs: Long,
        ended: Boolean,
    ) {
        this.durationMs = durationMs
        this.bufferedPositionMs = bufferedPositionMs
        this.currentPositionMs = if (ended) durationMs else currentPositionMs
        if (ended) {
            this.isEnded = true
            this.bufferedPositionMs = durationMs
        } else {
            this.currentPositionMs = currentPositionMs
        }
    }

    fun applyStartingPosition(positionMs: Long, durationMs: Long) {
        currentPositionMs = positionMs
        bufferedPositionMs = positionMs
        this.durationMs = durationMs
    }

    fun enterPreparedEndedState(durationMs: Long) {
        isEnded = true
        isDraggingSeek = false
        verticalMode = VerticalMode.NONE
        clearHud()
        applyPreparedPlayerState(
            currentPositionMs = durationMs,
            bufferedPositionMs = durationMs,
            durationMs = durationMs,
            ended = true,
        )
        controlsVisible = !isControlsLocked
        noteInteraction()
    }

    fun applyEnded(ended: Boolean) {
        isEnded = ended
    }

    fun applyEndedBySleepTimer(value: Boolean) {
        endedBySleepTimer = value
    }

    fun setCurrentPosition(positionMs: Long) {
        currentPositionMs = positionMs
    }

    fun setDurationIfKnown(durationMs: Long) {
        if (durationMs > 0L) this.durationMs = durationMs
    }

    fun pauseOptimistic() {
        isPlaying = false
        playWhenReady = false
    }

    fun playOptimistic() {
        playWhenReady = true
        isPlaying = true
    }

    fun applyPlayWhenReady(value: Boolean) {
        playWhenReady = value
    }

    fun setPlaybackError(
        category: PlaybackErrorCategory?,
        detail: String?,
        showControls: Boolean = true,
        playRequestId: Int = -1,
    ) {
        playbackErrorCategory = category
        playbackErrorDetail = detail
        errorPlayRequestId = if (category != null) playRequestId else -1
        if (category != null && showControls) controlsVisible = true
    }

    fun clearPlaybackErrorState() {
        playbackErrorCategory = null
        playbackErrorDetail = null
        errorPlayRequestId = -1
    }

    fun openSheet(sheet: PlayerSheet) {
        activeSheet = sheet
    }

    fun closeSheet(sheet: PlayerSheet) {
        if (activeSheet == sheet) activeSheet = null
    }

    fun closeAllSheets() {
        activeSheet = null
    }

    fun showControls() {
        controlsVisible = true
    }

    fun hideControls() {
        controlsVisible = false
    }

    fun applyControlsVisible(visible: Boolean) {
        controlsVisible = visible
    }

    fun toggleControlsVisibility() {
        controlsVisible = !controlsVisible
    }

    fun applyControlsHaveFocus(hasFocus: Boolean) {
        controlsHaveFocus = hasFocus
    }

    private var sheetTriggerFocusRequester: FocusRequester? = null

    /** 记录触发当前弹层的最近焦点节点，弹层关闭后据此归还焦点（TV/键盘）。 */
    fun recordSheetTriggerFocus(requester: FocusRequester?) {
        sheetTriggerFocusRequester = requester
    }

    /** 取出并清除待归还的弹层触发焦点节点。 */
    fun consumeSheetTriggerFocus(): FocusRequester? {
        val requester = sheetTriggerFocusRequester
        sheetTriggerFocusRequester = null
        return requester
    }

    fun noteInteraction() {
        interactionTick++
    }

    fun applyLongPressHolding(holding: Boolean) {
        longPressHolding = holding
    }

    fun showHud(newHud: PlayerHud) {
        hud = newHud
        hudVisible = true
        hudRevision++
    }

    fun hideHud() {
        hudVisible = false
    }

    fun clearHud() {
        hud = null
        hudVisible = false
        hudRevision++
    }

    fun applyVolumeLevel(level: Float) {
        volumeLevel = level
    }

    fun applyEqualizerSupported(supported: Boolean) {
        equalizerSupported = supported
    }

    fun applyEqualizerEnabled(enabled: Boolean) {
        equalizerEnabled = enabled
    }

    fun applyEqualizerPreset(preset: EqualizerPreset) {
        equalizerPreset = preset
    }

    fun applyEqualizerValues(values: List<Int>) {
        equalizerValues = values
    }

    fun beginScrubSeek(positionMs: Long) {
        isDraggingSeek = true
        dragSeekPositionMs = positionMs
    }

    fun beginHorizontalSeek(startPositionMs: Long) {
        horizontalDragStartPositionMs = startPositionMs
        isDraggingSeek = true
        dragSeekPositionMs = startPositionMs
    }

    fun updateDragSeekPosition(positionMs: Long) {
        dragSeekPositionMs = positionMs
    }

    fun endHorizontalSeek(targetPositionMs: Long?) {
        if (targetPositionMs != null) currentPositionMs = targetPositionMs
        isDraggingSeek = false
    }

    fun stopSeekDrag() {
        isDraggingSeek = false
    }

    fun cancelSeekDrag() {
        isDraggingSeek = false
        dragSeekPositionMs = currentPositionMs
    }

    fun beginBrightnessAdjust() {
        verticalMode = VerticalMode.BRIGHTNESS
        verticalStartBrightness = brightnessValue
    }

    fun beginVolumeAdjust() {
        verticalMode = VerticalMode.VOLUME
        verticalStartVolumeLevel = volumeLevel
    }

    fun applyBrightnessValue(value: Float) {
        brightnessValue = value
    }

    fun finishVerticalAdjust(): VerticalMode {
        val mode = verticalMode
        verticalMode = VerticalMode.NONE
        return mode
    }

    fun applyPipWasActive(active: Boolean) {
        pipWasActive = active
    }

    fun applyTouchExplorationEnabled(enabled: Boolean) {
        touchExplorationEnabled = enabled
    }

    fun applyCapturing(capturing: Boolean) {
        isCapturing = capturing
    }

    fun lockControls() {
        isControlsLocked = true
        lockOverlayVisible = false
    }

    fun unlockControls() {
        isControlsLocked = false
        lockOverlayVisible = false
    }

    fun showLockOverlay() {
        lockOverlayVisible = true
        lockOverlayRevision++
    }

    fun hideLockOverlay() {
        lockOverlayVisible = false
    }

    fun markBackgroundPrepared(itemId: Long, playRequestId: Int) {
        backgroundPreparedItemId = itemId
        backgroundPreparedPlayRequestId = playRequestId
        backgroundPreparedEnded = false
    }

    fun markBackgroundPreparedEnded() {
        if (backgroundPreparedItemId != null) {
            backgroundPreparedEnded = true
        }
    }

    fun clearBackgroundPrepared() {
        backgroundPreparedItemId = null
        backgroundPreparedPlayRequestId = -1
        backgroundPreparedEnded = false
    }

    fun advanceResizeIndex(modeCount: Int): Int {
        if (modeCount <= 0) return resizeIndex
        resizeIndex = (resizeIndex + 1) % modeCount
        return resizeIndex
    }

    internal fun restoreTransientUiState(
        resizeIndex: Int,
        controlsLocked: Boolean,
        controlsVisible: Boolean,
        volumeLevel: Float,
        brightnessValue: Float,
        equalizerSupported: Boolean,
        equalizerEnabled: Boolean,
        equalizerPreset: EqualizerPreset,
        equalizerValues: List<Int>,
    ) {
        this.resizeIndex = resizeIndex.coerceAtLeast(0)
        this.isControlsLocked = controlsLocked
        this.controlsVisible = controlsVisible && !controlsLocked
        this.volumeLevel = VolumeGainPolicy.clampLevel(volumeLevel)
        this.brightnessValue = brightnessValue.coerceIn(0f, 1f)
        this.equalizerSupported = equalizerSupported
        this.equalizerEnabled = equalizerEnabled
        this.equalizerPreset = equalizerPreset
        this.equalizerValues = equalizerValues
    }

    internal fun restorePlaybackError(
        categoryName: String?,
        detail: String?,
        playRequestId: Int,
    ) {
        val category = PlaybackErrorCategory.entries.firstOrNull { it.name == categoryName }
        playbackErrorCategory = category
        playbackErrorDetail = if (category != null) detail else null
        errorPlayRequestId = if (category != null) playRequestId else -1
    }
}

/** 当前展示位置：拖动进度时取拖动位置，否则取播放快照位置。由进度叶子组件在自身重组域内读取。 */
internal fun PlayerScreenState.displayedPositionMs(): Long =
    if (isDraggingSeek) dragSeekPositionMs else currentPositionMs

@Stable
internal class PlayerItemState(initialSpeed: Float) {
    var speed by mutableFloatStateOf(initialSpeed)
        private set
    var manualTrackOverride by mutableStateOf(false)
        private set
    var abRepeatState by mutableStateOf(AbRepeatPolicy.start())
        private set
    var lastAbLoopSeekAtMs by mutableLongStateOf(0L)
        private set
    var abLoopHintShown by mutableStateOf(false)
        private set

    fun applySpeed(value: Float) {
        speed = value
    }

    fun applyManualTrackOverride(value: Boolean) {
        manualTrackOverride = value
    }

    fun updateAbRepeatState(state: AbRepeatState) {
        abRepeatState = state
        resetAbLoopTracking()
    }

    fun resetAbLoopTracking() {
        lastAbLoopSeekAtMs = 0L
        abLoopHintShown = false
    }

    fun recordAbLoopSeek(nowMs: Long) {
        lastAbLoopSeekAtMs = nowMs
    }

    fun markAbLoopHintShown() {
        abLoopHintShown = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Stable
internal class PlayerSheetStates(
    val speed: SheetState,
    val volume: SheetState,
    val timer: SheetState,
    val tracks: SheetState,
    val brightness: SheetState,
    val queue: SheetState,
    val settings: SheetState,
)

@Stable
internal class PlayerSleepTimerState(
    optionKeyState: MutableState<String?>,
    deadlineState: MutableState<Long?>,
    customMinutesState: MutableState<Int?>,
    private val storage: SleepTimerStorage = NoOpSleepTimerStorage,
) {
    var optionKey by optionKeyState
        private set
    var deadlineMs by deadlineState
        private set
    var customMinutes by customMinutesState
        private set
    var remainingText by mutableStateOf<String?>(null)
        private set

    val state: SleepTimerState
        get() = SleepTimerState(
            option = optionKey?.let { key ->
                SleepTimerOption.entries.firstOrNull { it.name == key }
            },
            deadlineElapsedRealtimeMs = deadlineMs,
            customMinutes = customMinutes,
        )

    fun updateRemainingText(text: String?) {
        remainingText = text
    }

    fun applyTimerState(
        newState: SleepTimerState,
        remainingLabel: String?,
        nowElapsedRealtimeMs: Long = SystemClock.elapsedRealtime(),
        nowWallMs: Long = System.currentTimeMillis(),
    ) {
        optionKey = newState.option?.name
        deadlineMs = newState.deadlineElapsedRealtimeMs
        customMinutes = newState.customMinutes
        remainingText = remainingLabel
        val wallDeadlineMs = newState.deadlineElapsedRealtimeMs?.let { deadline ->
            SleepTimerPersistence.wallDeadlineFromElapsed(
                deadlineElapsedRealtimeMs = deadline,
                nowElapsedRealtimeMs = nowElapsedRealtimeMs,
                nowWallMs = nowWallMs,
            )
        }
        storage.save(
            optionKey = optionKey,
            wallDeadlineMs = wallDeadlineMs,
            customMinutes = customMinutes,
        )
    }

    /** 进程重建或重启后从持久化 wall-clock 截止时间恢复定时；已过期的定时直接清理。 */
    fun restoreFromStorageIfNeeded(
        nowElapsedRealtimeMs: Long = SystemClock.elapsedRealtime(),
        nowWallMs: Long = System.currentTimeMillis(),
    ) {
        if (optionKey != null || deadlineMs != null || customMinutes != null) return
        val stored = storage.load() ?: return
        val restoredOption = stored.optionKey?.let { key ->
            SleepTimerOption.entries.firstOrNull { it.name == key }
        }
        if (restoredOption == null && stored.wallDeadlineMs == null) {
            storage.clear()
            return
        }
        if (stored.wallDeadlineMs != null) {
            val restoredDeadline = SleepTimerPersistence.elapsedDeadlineFromWall(
                wallDeadlineMs = stored.wallDeadlineMs,
                nowElapsedRealtimeMs = nowElapsedRealtimeMs,
                nowWallMs = nowWallMs,
            )
            if (restoredDeadline == null || restoredOption == null) {
                storage.clear()
                return
            }
            optionKey = restoredOption.name
            deadlineMs = restoredDeadline
            customMinutes = stored.customMinutes
            remainingText = SleepTimerPolicy.formatRemaining(restoredDeadline - nowElapsedRealtimeMs)
        } else if (restoredOption == SleepTimerOption.END_OF_CURRENT) {
            optionKey = restoredOption.name
            deadlineMs = null
            customMinutes = stored.customMinutes
        } else {
            // 只有「播完当前停止」允许无截止时间；其余缺失截止时间的残留记录直接清理。
            storage.clear()
        }
    }

    fun clear() {
        optionKey = null
        deadlineMs = null
        customMinutes = null
        remainingText = null
        storage.clear()
    }
}

/**
 * 创建播放页状态容器的可组合工厂。参数只在首次创建时读取，之后不随 item/settings/engine 重建；
 * 配置重建经 saver 恢复；切集与设置变化由 PlayerScreen 的意图方法显式同步。
 */
@Composable
internal fun rememberInitialPlayerScreenState(
    item: MediaItemEntity,
    settings: AppSettings,
    engine: PlaybackEngine,
): PlayerScreenState {
    val equalizerPreset = settings.equalizerPreset
    val equalizerValues = if (equalizerPreset == EqualizerPreset.CUSTOM) {
        AudioEqualizerPolicy.normalizeBandValues(settings.equalizerBandValues)
    } else {
        AudioEqualizerPolicy.valuesFor(equalizerPreset).map { it.toInt() }
    }
    val createInitial: () -> PlayerScreenState = {
        PlayerScreenState(
            initialDurationMs = item.durationMs,
            initialVolumeLevel = settings.appVolumeLevel,
            equalizerSupportedInitially = engine.isEqualizerAvailable(),
            equalizerEnabledInitially = settings.equalizerEnabled,
            equalizerPresetInitially = equalizerPreset,
            equalizerValuesInitially = equalizerValues,
        )
    }
    val saver = remember {
        listSaver<PlayerScreenState, Any>(
            save = { state ->
                listOf(
                    state.resizeIndex,
                    state.isControlsLocked,
                    state.controlsVisible,
                    state.volumeLevel,
                    state.brightnessValue,
                    state.equalizerSupported,
                    state.equalizerEnabled,
                    state.equalizerPreset.name,
                    state.equalizerValues.joinToString(","),
                    state.playbackErrorCategory?.name ?: "",
                    state.playbackErrorDetail ?: "",
                    state.errorPlayRequestId,
                )
            },
            restore = { values ->
                createInitial().apply {
                    val presetName = values[7] as? String
                    restoreTransientUiState(
                        resizeIndex = values[0] as? Int ?: 0,
                        controlsLocked = values[1] as? Boolean ?: false,
                        controlsVisible = values[2] as? Boolean ?: true,
                        volumeLevel = values[3] as? Float ?: settings.appVolumeLevel,
                        brightnessValue = values[4] as? Float ?: 0.5f,
                        equalizerSupported = values[5] as? Boolean ?: false,
                        equalizerEnabled = values[6] as? Boolean ?: false,
                        equalizerPreset = EqualizerPreset.entries.firstOrNull { it.name == presetName }
                            ?: EqualizerPreset.FLAT,
                        equalizerValues = (values[8] as? String)
                            ?.split(',')
                            ?.mapNotNull { it.toIntOrNull() }
                            ?.takeIf { it.size == AudioEqualizerPolicy.BAND_COUNT }
                            ?: AudioEqualizerPolicy.resetCustom(),
                    ).also { restored ->
                        restored.restorePlaybackError(
                            categoryName = values.getOrNull(9) as? String,
                            detail = values.getOrNull(10) as? String,
                            playRequestId = values.getOrNull(11) as? Int ?: -1,
                        )
                    }
                }
            },
        )
    }
    return rememberSaveable(saver = saver) { createInitial() }
}

@Composable
internal fun rememberPlayerItemState(
    itemId: Long,
    initialSpeed: Float,
): PlayerItemState {
    val saver = remember {
        listSaver<PlayerItemState, Any>(
            save = { state ->
                listOf(
                    state.speed,
                    state.manualTrackOverride,
                    state.abRepeatState.aMs ?: -1L,
                    state.abRepeatState.bMs ?: -1L,
                    state.lastAbLoopSeekAtMs,
                    state.abLoopHintShown,
                )
            },
            restore = { values ->
                PlayerItemState(initialSpeed = (values[0] as? Float) ?: initialSpeed).apply {
                    applySpeed((values[0] as? Float) ?: initialSpeed)
                    applyManualTrackOverride(values[1] as? Boolean ?: false)
                    val aMs = (values[2] as? Long)?.takeIf { it >= 0L }
                    val bMs = (values[3] as? Long)?.takeIf { it >= 0L }
                    updateAbRepeatState(AbRepeatState(aMs = aMs, bMs = bMs))
                    (values[4] as? Long)?.let { recordAbLoopSeek(it) }
                    if (values[5] as? Boolean == true) markAbLoopHintShown()
                }
            },
        )
    }
    return rememberSaveable(itemId, saver = saver) { PlayerItemState(initialSpeed) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberPlayerSheetStates(): PlayerSheetStates {
    val speed = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val volume = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timer = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tracks = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val brightness = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val queue = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val settings = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    return remember(speed, volume, timer, tracks, brightness, queue, settings) {
        PlayerSheetStates(
            speed = speed,
            volume = volume,
            timer = timer,
            tracks = tracks,
            brightness = brightness,
            queue = queue,
            settings = settings,
        )
    }
}

@Composable
internal fun rememberPlayerSleepTimerState(context: Context): PlayerSleepTimerState {
    val optionKey = rememberSaveable { mutableStateOf<String?>(null) }
    val deadline = rememberSaveable { mutableStateOf<Long?>(null) }
    val customMinutes = rememberSaveable { mutableStateOf<Int?>(null) }
    val storage = remember(context.applicationContext) {
        SharedPreferencesSleepTimerStorage(context.applicationContext)
    }
    val state = remember(storage) {
        PlayerSleepTimerState(optionKey, deadline, customMinutes, storage)
    }
    LaunchedEffect(state) {
        state.restoreFromStorageIfNeeded()
    }
    return state
}
