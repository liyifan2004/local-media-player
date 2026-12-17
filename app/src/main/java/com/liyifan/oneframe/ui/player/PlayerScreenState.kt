/*
[INPUT]: 依赖 Compose runtime（Composable、remember、rememberSaveable、mutableStateOf、mutableFloatStateOf、mutableIntStateOf、mutableLongStateOf）；依赖 Material3（ExperimentalMaterial3Api、SheetState、rememberModalBottomSheetState）；依赖 data.MediaItemEntity、domain（AbRepeatPolicy、AppSettings、AudioEqualizerPolicy、EqualizerPreset、SleepTimerOption、SleepTimerState、VolumeGainPolicy）与 playback.PlaybackEngine；依赖同包 PlayerHud
[OUTPUT]: 导出 VerticalMode 枚举、PlayerScreenState、PlayerItemState、PlayerSheetStates、PlayerSleepTimerState 状态类、PlayerScreenState.displayedPositionMs 扩展与 rememberPlayerScreenState、rememberPlayerItemState、rememberPlayerSheetStates、rememberPlayerSleepTimerState 可组合工厂
[POS]: ui/player 的播放页状态容器。PlayerScreen 创建并传给动作集合、布局、手势宿主与弹层绑定；进度、缓冲、时长、拖动位置与横向拖动起点等 Long 状态以 mutableLongStateOf 持有，整型与浮点状态分别以 mutableIntStateOf 与 mutableFloatStateOf 持有；非条目级状态 remember 一次（含播放错误类别 playbackErrorCategory 与原始详情 playbackErrorDetail、控制层焦点汇总 controlsHaveFocus、截图保存中标记 isCapturing、均衡器当前 5 段自定义增益 equalizerValues 与防误触锁定态 isControlsLocked/lockOverlayVisible/lockOverlayRevision），初始均衡器启用状态、预设与 5 段增益优先取自持久化 AppSettings（非 CUSTOM 预设取预设表值，CUSTOM 取归一化后的保存值），条目级状态（倍速、手动轨道覆盖、A-B 循环）按 itemId 重建，定时停止（选项、截止时间与自定义分钟数）以 rememberSaveable 持久化并派生携带 customMinutes 的 SleepTimerState，七个弹层 SheetState 集中持有。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.AudioEqualizerPolicy
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.domain.PlaybackErrorCategory
import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.domain.VolumeGainPolicy
import com.liyifan.oneframe.playback.PlaybackEngine

internal enum class VerticalMode { NONE, BRIGHTNESS, VOLUME }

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
    var playWhenReady by mutableStateOf(false)
    var isBuffering by mutableStateOf(false)
    var currentPositionMs by mutableLongStateOf(0L)
    var bufferedPositionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(initialDurationMs)
    var isEnded by mutableStateOf(false)
    var endedBySleepTimer by mutableStateOf(false)
    var playbackErrorCategory by mutableStateOf<PlaybackErrorCategory?>(null)
    var playbackErrorDetail by mutableStateOf<String?>(null)
    var controlsVisible by mutableStateOf(true)
    var controlsHaveFocus by mutableStateOf(false)
    var interactionTick by mutableIntStateOf(0)
    var longPressHolding by mutableStateOf(false)
    var speedSheetVisible by mutableStateOf(false)
    var volumeSheetVisible by mutableStateOf(false)
    var timerSheetVisible by mutableStateOf(false)
    var tracksSheetVisible by mutableStateOf(false)
    var brightnessSheetVisible by mutableStateOf(false)
    var queueSheetVisible by mutableStateOf(false)
    var settingsSheetVisible by mutableStateOf(false)
    var volumeLevel by mutableFloatStateOf(initialVolumeLevel)
    var equalizerSupported by mutableStateOf(equalizerSupportedInitially)
    var equalizerEnabled by mutableStateOf(equalizerEnabledInitially)
    var equalizerPreset by mutableStateOf(equalizerPresetInitially)
    var equalizerValues by mutableStateOf(equalizerValuesInitially)
    var isDraggingSeek by mutableStateOf(false)
    var backgroundPreparedItemId by mutableStateOf<Long?>(null)
    var backgroundPreparedPlayRequestId by mutableIntStateOf(-1)
    var backgroundPreparedEnded by mutableStateOf(false)
    var dragSeekPositionMs by mutableLongStateOf(0L)
    var resizeIndex by mutableIntStateOf(0)
    var hud by mutableStateOf<PlayerHud?>(null)
    var hudVisible by mutableStateOf(false)
    var hudRevision by mutableIntStateOf(0)
    var brightnessValue by mutableFloatStateOf(0.5f)
    var horizontalDragStartPositionMs by mutableLongStateOf(0L)
    var verticalMode by mutableStateOf(VerticalMode.NONE)
    var verticalStartBrightness by mutableFloatStateOf(0.5f)
    var verticalStartVolumeLevel by mutableFloatStateOf(VolumeGainPolicy.DEFAULT_LEVEL)
    var pipWasActive by mutableStateOf(false)
    var touchExplorationEnabled by mutableStateOf(false)
    var isCapturing by mutableStateOf(false)
    var isControlsLocked by mutableStateOf(false)
    var lockOverlayVisible by mutableStateOf(false)
    var lockOverlayRevision by mutableIntStateOf(0)
}

/** 当前展示位置：拖动进度时取拖动位置，否则取播放快照位置。由进度叶子组件在自身重组域内读取。 */
internal fun PlayerScreenState.displayedPositionMs(): Long =
    if (isDraggingSeek) dragSeekPositionMs else currentPositionMs

@Stable
internal class PlayerItemState(initialSpeed: Float) {
    var speed by mutableFloatStateOf(initialSpeed)
    var manualTrackOverride by mutableStateOf(false)
    var abRepeatState by mutableStateOf(AbRepeatPolicy.start())
    var lastAbLoopSeekAtMs by mutableLongStateOf(0L)
    var abLoopHintShown by mutableStateOf(false)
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
) {
    var optionKey by optionKeyState
    var deadlineMs by deadlineState
    var customMinutes by customMinutesState
    var remainingText by mutableStateOf<String?>(null)

    val state: SleepTimerState
        get() = SleepTimerState(
            option = optionKey?.let { key ->
                SleepTimerOption.entries.firstOrNull { it.name == key }
            },
            deadlineElapsedRealtimeMs = deadlineMs,
            customMinutes = customMinutes,
        )

    fun clear() {
        optionKey = null
        deadlineMs = null
        customMinutes = null
        remainingText = null
    }
}

@Composable
internal fun rememberPlayerScreenState(
    item: MediaItemEntity,
    settings: AppSettings,
    engine: PlaybackEngine,
): PlayerScreenState = remember {
    val equalizerPreset = settings.equalizerPreset
    val equalizerValues = if (equalizerPreset == EqualizerPreset.CUSTOM) {
        AudioEqualizerPolicy.normalizeBandValues(settings.equalizerBandValues)
    } else {
        AudioEqualizerPolicy.valuesFor(equalizerPreset).map { it.toInt() }
    }
    PlayerScreenState(
        initialDurationMs = item.durationMs,
        initialVolumeLevel = settings.appVolumeLevel,
        equalizerSupportedInitially = engine.isEqualizerAvailable(),
        equalizerEnabledInitially = settings.equalizerEnabled,
        equalizerPresetInitially = equalizerPreset,
        equalizerValuesInitially = equalizerValues,
    )
}

@Composable
internal fun rememberPlayerItemState(
    itemId: Long,
    initialSpeed: Float,
): PlayerItemState = remember(itemId) { PlayerItemState(initialSpeed) }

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
internal fun rememberPlayerSleepTimerState(): PlayerSleepTimerState {
    val optionKey = rememberSaveable { mutableStateOf<String?>(null) }
    val deadline = rememberSaveable { mutableStateOf<Long?>(null) }
    val customMinutes = rememberSaveable { mutableStateOf<Int?>(null) }
    return remember { PlayerSleepTimerState(optionKey, deadline, customMinutes) }
}
