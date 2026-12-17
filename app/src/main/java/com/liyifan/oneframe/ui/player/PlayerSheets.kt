/*
[INPUT]: 依赖 Compose Material3 BottomSheetDefaults/ModalBottomSheet/SheetState/rememberModalBottomSheetState/MaterialTheme、ui.theme.appColors、domain（AbRepeatPolicy、AbRepeatState、EqualizerPreset、RepeatMode、SleepTimerOption、TrackChoice）、data.MediaItemEntity；同包各弹层内容（SpeedSheetContent、VolumeSheetContent、SleepTimerSheetContent、BrightnessSheetContent、TrackSelectionSheetContent、QueueSheetContent）与 PlayerTechInfoState
[OUTPUT]: 导出 PlayerSheetsHost，统一弹层外观（surface 底、24dp 圆角、controlBorder 拖拽条）并装配倍速/音量/定时/亮度/音轨与字幕/播放队列六个 ModalBottomSheet（音量弹层透传均衡器 5 段自定义增益与单段调节回调；队列弹层透传 shuffleEnabled/onShuffleToggle、onRemoveQueueIndex 移除条目回调与 canUndoRemove/undoRemoveTitle/onUndoRemove 撤销移除参数）
[POS]: ui/player 弹层集合的统一宿主。PlayerScreen 传入各弹层可见性、SheetState 与回调；未传 SheetState 的亮度/轨道/队列弹层在此按需 rememberModalBottomSheetState(skipPartiallyExpanded = true)，队列条目点击先关闭弹层再回调选中下标，条目移除不关闭弹层直接回调 onRemoveQueueIndex，撤销移除按钮透传 canUndoRemove、被移除条目标题 undoRemoveTitle 与 onUndoRemove 回调，音轨与字幕弹层透传外挂字幕与外挂歌词标签/选择/移除回调，队列弹层透传技术信息状态 queueTechInfo、随机播放状态 shuffleEnabled 与切换回调 onShuffleToggle、录屏状态 isRecording 与切换回调 onToggleScreenRecording、截图保存中的禁用态、保存当前画面回调、逐帧步进回调 onStepFrame、分享播放时间点回调、分享媒体文件回调与用其他应用打开回调，定时弹层透传当前自定义分钟与自定义选择回调，音量弹层透传均衡器 5 段自定义增益值与回调。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.domain.RepeatMode
import com.liyifan.oneframe.domain.SpeedApplyScope
import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.domain.TrackChoice
import com.liyifan.oneframe.ui.components.appSheetWindowInsets
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSheetsHost(
    speedSheetVisible: Boolean,
    speedSheetState: SheetState,
    speedScopeLabel: String,
    currentSpeed: Float,
    speedScope: SpeedApplyScope = SpeedApplyScope.REMEMBER_GLOBALLY,
    onSpeedScopeChange: (SpeedApplyScope) -> Unit = {},
    onSpeedPreview: (Float) -> Unit,
    onSpeedCommit: (Float) -> Unit,
    onSpeedClose: () -> Unit,
    volumeSheetVisible: Boolean,
    volumeSheetState: SheetState,
    volumeLevel: Float,
    onVolumeLevelChange: (Float) -> Unit,
    onVolumeCommit: (Float) -> Unit,
    onVolumeClose: () -> Unit,
    timerSheetVisible: Boolean,
    timerSheetState: SheetState,
    onTimerDismiss: () -> Unit,
    activeTimerOption: SleepTimerOption?,
    onTimerSelect: (SleepTimerOption?) -> Unit,
    activeCustomMinutes: Int? = null,
    onSelectCustom: (Int) -> Unit = {},
    tracksSheetVisible: Boolean = false,
    tracksSheetState: SheetState? = null,
    audioChoices: List<TrackChoice> = emptyList(),
    subtitleChoices: List<TrackChoice> = emptyList(),
    onAudioSelect: (String) -> Unit = {},
    onSubtitleSelect: (String?) -> Unit = {},
    onTracksDismiss: () -> Unit = {},
    externalSubtitleLabel: String? = null,
    onPickSubtitleFile: () -> Unit = {},
    onRemoveExternalSubtitle: () -> Unit = {},
    lyricsLabel: String? = null,
    onPickLyricsFile: () -> Unit = {},
    onRemoveLyrics: () -> Unit = {},
    brightnessSheetVisible: Boolean = false,
    brightnessSheetState: SheetState? = null,
    brightnessValue: Float = 0.5f,
    onBrightnessChange: (Float) -> Unit = {},
    onFollowSystemBrightness: () -> Unit = {},
    onBrightnessClose: () -> Unit = {},
    queueSheetVisible: Boolean = false,
    queueSheetState: SheetState? = null,
    onQueueDismiss: () -> Unit = {},
    queueItems: List<MediaItemEntity> = emptyList(),
    currentMediaId: Long = -1L,
    onSelectQueueIndex: (Int) -> Unit = {},
    onRemoveQueueIndex: (Int) -> Unit = {},
    canUndoRemove: Boolean = false,
    undoRemoveTitle: String? = null,
    onUndoRemove: () -> Unit = {},
    repeatMode: RepeatMode = RepeatMode.OFF,
    onRepeatModeChange: (RepeatMode) -> Unit = {},
    shuffleEnabled: Boolean = false,
    onShuffleToggle: () -> Unit = {},
    abRepeatState: AbRepeatState = AbRepeatPolicy.start(),
    queuePositionMs: Long = 0L,
    queueDurationMs: Long = 0L,
    onSetAbA: () -> Unit = {},
    onSetAbB: () -> Unit = {},
    onClearAb: () -> Unit = {},
    queueTechInfo: PlayerTechInfoState = PlayerTechInfoState(),
    isRecording: Boolean = false,
    onToggleScreenRecording: (() -> Unit)? = null,
    isCapturing: Boolean = false,
    onCaptureFrame: (() -> Unit)? = null,
    onStepFrame: ((Int) -> Unit)? = null,
    onSharePlaybackPosition: (() -> Unit)? = null,
    onShareMediaFile: (() -> Unit)? = null,
    onOpenMediaExternally: (() -> Unit)? = null,
    equalizerSupported: Boolean = false,
    equalizerEnabled: Boolean = false,
    onEqualizerEnabledChange: (Boolean) -> Unit = {},
    equalizerPreset: EqualizerPreset = EqualizerPreset.FLAT,
    onEqualizerPresetSelect: (EqualizerPreset) -> Unit = {},
    equalizerBandValues: List<Int>? = null,
    onEqualizerBandChange: (Int, Int) -> Unit = { _, _ -> },
    settingsSheetVisible: Boolean = false,
    settingsSheetState: SheetState? = null,
    onSettingsDismiss: () -> Unit = {},
    settingsSheetContent: (@Composable () -> Unit)? = null,
) {
    val sheetShape = MaterialTheme.shapes.extraLarge
    val dragHandle: @Composable () -> Unit = {
        BottomSheetDefaults.DragHandle(color = appColors.controlBorder)
    }
    if (speedSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = onSpeedClose,
            sheetState = speedSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
            contentWindowInsets = { appSheetWindowInsets() },
        ) {
            SpeedSheetContent(
                currentSpeed = currentSpeed,
                speedScopeLabel = speedScopeLabel,
                speedScope = speedScope,
                onSpeedScopeChange = onSpeedScopeChange,
                onPreview = onSpeedPreview,
                onCommit = onSpeedCommit,
                onClose = onSpeedClose,
            )
        }
    }
    if (volumeSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = onVolumeClose,
            sheetState = volumeSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
            contentWindowInsets = { appSheetWindowInsets() },
        ) {
            VolumeSheetContent(
                level = volumeLevel,
                onLevelChange = onVolumeLevelChange,
                onCommit = onVolumeCommit,
                onDismiss = onVolumeClose,
                equalizerSupported = equalizerSupported,
                equalizerEnabled = equalizerEnabled,
                onEqualizerEnabledChange = onEqualizerEnabledChange,
                selectedPreset = equalizerPreset,
                onPresetSelect = onEqualizerPresetSelect,
                bandValues = equalizerBandValues,
                onBandChange = onEqualizerBandChange,
            )
        }
    }
    if (timerSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = onTimerDismiss,
            sheetState = timerSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
            contentWindowInsets = { appSheetWindowInsets() },
        ) {
            SleepTimerSheetContent(
                activeOption = activeTimerOption,
                onSelect = onTimerSelect,
                activeCustomMinutes = activeCustomMinutes,
                onSelectCustom = onSelectCustom,
            )
        }
    }
    if (brightnessSheetVisible) {
        val resolvedBrightnessSheetState = brightnessSheetState
            ?: rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onBrightnessClose,
            sheetState = resolvedBrightnessSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
            contentWindowInsets = { appSheetWindowInsets() },
        ) {
            BrightnessSheetContent(
                brightness = brightnessValue,
                onBrightnessChange = onBrightnessChange,
                onFollowSystem = onFollowSystemBrightness,
                onClose = onBrightnessClose,
            )
        }
    }
    if (tracksSheetVisible) {
        val resolvedTracksSheetState = tracksSheetState
            ?: rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onTracksDismiss,
            sheetState = resolvedTracksSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
            contentWindowInsets = { appSheetWindowInsets() },
        ) {
            TrackSelectionSheetContent(
                audioChoices = audioChoices,
                subtitleChoices = subtitleChoices,
                onAudioSelect = onAudioSelect,
                onSubtitleSelect = onSubtitleSelect,
                onClose = onTracksDismiss,
                externalSubtitleLabel = externalSubtitleLabel,
                onPickSubtitleFile = onPickSubtitleFile,
                onRemoveExternalSubtitle = onRemoveExternalSubtitle,
                lyricsLabel = lyricsLabel,
                onPickLyricsFile = onPickLyricsFile,
                onRemoveLyrics = onRemoveLyrics,
            )
        }
    }
    if (queueSheetVisible) {
        val resolvedQueueSheetState = queueSheetState
            ?: rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onQueueDismiss,
            sheetState = resolvedQueueSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
            contentWindowInsets = { appSheetWindowInsets() },
        ) {
            QueueSheetContent(
                items = queueItems,
                currentMediaId = currentMediaId,
                repeatMode = repeatMode,
                onRepeatModeChange = onRepeatModeChange,
                shuffleEnabled = shuffleEnabled,
                onShuffleToggle = onShuffleToggle,
                onSelectIndex = { index ->
                    onQueueDismiss()
                    onSelectQueueIndex(index)
                },
                onRemoveIndex = onRemoveQueueIndex,
                canUndoRemove = canUndoRemove,
                undoRemoveTitle = undoRemoveTitle,
                onUndoRemove = onUndoRemove,
                abRepeatState = abRepeatState,
                currentPositionMs = queuePositionMs,
                durationMs = queueDurationMs,
                onSetA = onSetAbA,
                onSetB = onSetAbB,
                onClearAb = onClearAb,
                techInfo = queueTechInfo,
                isRecording = isRecording,
                onToggleScreenRecording = onToggleScreenRecording,
                isCapturing = isCapturing,
                onCaptureFrame = onCaptureFrame,
                onStepFrame = onStepFrame,
                onSharePlaybackPosition = onSharePlaybackPosition,
                onShareMediaFile = onShareMediaFile,
                onOpenMediaExternally = onOpenMediaExternally,
            )
        }
    }
    if (settingsSheetVisible && settingsSheetContent != null) {
        val resolvedSettingsSheetState = settingsSheetState
            ?: rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onSettingsDismiss,
            sheetState = resolvedSettingsSheetState,
            containerColor = appColors.surface,
            shape = sheetShape,
            dragHandle = dragHandle,
            contentWindowInsets = { appSheetWindowInsets() },
        ) {
            settingsSheetContent()
        }
    }

}
