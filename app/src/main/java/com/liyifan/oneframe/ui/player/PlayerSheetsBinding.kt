/*
[INPUT]: 依赖 Compose runtime.Composable 与 ui.res.stringResource；依赖 data.MediaItemEntity、domain（AppSettings、SleepTimerState、SpeedScopePolicy）与 R.string.player_speed_scope_* 资源；依赖同包 PlayerUiState、PlayerScreenState、PlayerItemState、PlayerSheetStates、PlayerSleepTimerState、PlayerTrackUiState、PlayerExternalSubtitleController、PlayerLyricsController、PlayerScreenActions 与 PlayerSheetsHost
[OUTPUT]: 导出 PlayerSheetsBinding 可组合函数（含 shuffleEnabled/onShuffleToggle、onRemoveQueueIndex 移除队列条目回调、onUndoQueueRemove 撤销移除回调、isRecording/onToggleScreenRecording 参数）
[POS]: ui/player 的弹层绑定层。PlayerScreen 在布局之后调用它；把集中状态与 PlayerScreenActions 回调映射到 PlayerSheetsHost 的倍速、音量/均衡器（含 5 段自定义增益与调整回调）、定时停止（预设选择与自定义分钟）、音轨与字幕（含外挂字幕标签、选择文件与移除，以及外挂歌词标签、选择歌词文件与移除歌词）、亮度、播放队列（含 A-B 循环设置、随机播放状态 shuffleEnabled 与切换回调 onShuffleToggle、从当前队列移除条目回调 onRemoveQueueIndex、由 state.undoQueueRemoval 派生 canUndoRemove 与被移除标题 undoRemoveTitle 并透传 onUndoQueueRemove 撤销移除回调、录屏状态 isRecording 与切换回调 onToggleScreenRecording、技术信息状态 trackUiState.techInfo、截图保存参数 isCapturing/onCaptureFrame、逐帧步进回调 onStepFrame、分享播放时间点回调 onSharePlaybackPosition、分享媒体文件回调 onShareMediaFile 与用其他应用打开回调 onOpenMediaExternally）六个弹层参数，倍速作用域标签取自字符串资源，不改回调时机。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.domain.SpeedApplyScope
import com.liyifan.oneframe.domain.SpeedScopePolicy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerSheetsBinding(
    item: MediaItemEntity,
    state: PlayerUiState,
    ui: PlayerScreenState,
    itemUi: PlayerItemState,
    sheetStates: PlayerSheetStates,
    sleepTimerState: SleepTimerState,
    trackUiState: PlayerTrackUiState,
    subtitleState: PlayerExternalSubtitleController,
    lyricsState: PlayerLyricsController,
    settings: AppSettings,
    actions: PlayerScreenActions,
    shuffleEnabled: Boolean = false,
    onShuffleToggle: () -> Unit = {},
    onRemoveQueueIndex: (Int) -> Unit = {},
    onUndoQueueRemove: () -> Unit = {},
    isRecording: Boolean = false,
    onToggleScreenRecording: (() -> Unit)? = null,
    isCapturing: Boolean = false,
    onCaptureFrame: (() -> Unit)? = null,
    onStepFrame: ((Int) -> Unit)? = null,
    onSharePlaybackPosition: (() -> Unit)? = null,
    onShareMediaFile: (() -> Unit)? = null,
    onOpenMediaExternally: (() -> Unit)? = null,
    onSpeedScopeChange: (SpeedApplyScope) -> Unit = {},
    sleepRemainingText: String? = null,
    onOpenTags: (() -> Unit)? = null,
    onOpenDirectory: (() -> Unit)? = null,
    onOpenGlobalSettings: (() -> Unit)? = null,
) {
    val timerEndOfCurrentLabel = stringResource(R.string.player_timer_end_of_current_short)
    val resizeLabel = stringResource(PlayerResizeModes[ui.resizeIndex].second)
    val isVideo = item.mediaType == com.liyifan.oneframe.domain.MediaType.VIDEO
    val settingsTimerLabel = sleepRemainingText
        ?: if (SleepTimerPolicy.isEndOfCurrent(sleepTimerState)) timerEndOfCurrentLabel else null
    PlayerSheetsHost(
        speedSheetVisible = ui.speedSheetVisible,
        speedSheetState = sheetStates.speed,
        speedScopeLabel = if (SpeedScopePolicy.shouldPersistSelectedSpeed(settings.speedScope)) {
            stringResource(R.string.player_speed_scope_global)
        } else {
            stringResource(R.string.player_speed_scope_current)
        },
        currentSpeed = itemUi.speed,
        speedScope = settings.speedScope,
        onSpeedScopeChange = onSpeedScopeChange,
        onSpeedPreview = actions.onSpeedPreview,
        onSpeedCommit = actions.onSpeedCommit,
        onSpeedClose = actions.closeSpeedSheet,
        volumeSheetVisible = ui.volumeSheetVisible,
        volumeSheetState = sheetStates.volume,
        volumeLevel = ui.volumeLevel,
        onVolumeLevelChange = actions.onVolumeLevelChange,
        onVolumeCommit = actions.onVolumeCommit,
        onVolumeClose = actions.closeVolumeSheet,
        equalizerSupported = ui.equalizerSupported,
        equalizerEnabled = ui.equalizerEnabled,
        onEqualizerEnabledChange = actions.onEqualizerEnabledChange,
        equalizerPreset = ui.equalizerPreset,
        onEqualizerPresetSelect = actions.onEqualizerPresetSelect,
        equalizerBandValues = ui.equalizerValues,
        onEqualizerBandChange = actions.onEqualizerBandChange,
        timerSheetVisible = ui.timerSheetVisible,
        timerSheetState = sheetStates.timer,
        onTimerDismiss = actions.closeTimerSheet,
        activeTimerOption = sleepTimerState.option,
        onTimerSelect = actions.selectSleepTimer,
        activeCustomMinutes = sleepTimerState.customMinutes,
        onSelectCustom = actions.selectCustomSleepTimer,
        tracksSheetVisible = ui.tracksSheetVisible,
        tracksSheetState = sheetStates.tracks,
        audioChoices = trackUiState.audioChoices,
        subtitleChoices = trackUiState.subtitleChoices,
        onAudioSelect = actions.onAudioSelect,
        onSubtitleSelect = actions.onSubtitleSelect,
        onTracksDismiss = actions.closeTracksSheet,
        externalSubtitleLabel = subtitleState.label,
        onPickSubtitleFile = { subtitleState.pickFile() },
        onRemoveExternalSubtitle = actions.onRemoveExternalSubtitle,
        lyricsLabel = lyricsState.label,
        onPickLyricsFile = { lyricsState.pickFile() },
        onRemoveLyrics = actions.onRemoveLyrics,
        brightnessSheetVisible = ui.brightnessSheetVisible,
        brightnessSheetState = sheetStates.brightness,
        brightnessValue = ui.brightnessValue,
        onBrightnessChange = actions.onBrightnessChange,
        onFollowSystemBrightness = actions.onFollowSystemBrightness,
        onBrightnessClose = actions.closeBrightnessSheet,
        queueSheetVisible = ui.queueSheetVisible,
        queueSheetState = sheetStates.queue,
        onQueueDismiss = actions.closeQueueSheet,
        queueItems = state.siblings,
        currentMediaId = item.id,
        onSelectQueueIndex = actions.onSelectQueueIndex,
        onRemoveQueueIndex = onRemoveQueueIndex,
        canUndoRemove = state.undoQueueRemoval != null,
        undoRemoveTitle = state.undoQueueRemoval?.item?.title,
        onUndoRemove = onUndoQueueRemove,
        repeatMode = state.repeatMode,
        onRepeatModeChange = actions.onRepeatModeChange,
        shuffleEnabled = shuffleEnabled,
        onShuffleToggle = onShuffleToggle,
        abRepeatState = itemUi.abRepeatState,
        queuePositionMs = ui.currentPositionMs,
        queueDurationMs = ui.durationMs,
        onSetAbA = actions.setAbPointA,
        onSetAbB = actions.setAbPointB,
        onClearAb = actions.clearAbRepeat,
        queueTechInfo = trackUiState.techInfo,
        isRecording = isRecording,
        onToggleScreenRecording = onToggleScreenRecording,
        isCapturing = isCapturing,
        onCaptureFrame = onCaptureFrame,
        onStepFrame = onStepFrame,
        onSharePlaybackPosition = onSharePlaybackPosition,
        onShareMediaFile = onShareMediaFile,
        onOpenMediaExternally = onOpenMediaExternally,
        settingsSheetVisible = ui.settingsSheetVisible,
        settingsSheetState = sheetStates.settings,
        onSettingsDismiss = actions.closeSettingsSheet,
        settingsSheetContent = {
            PlayerSettingsSheetContent(
                item = item,
                isVideo = isVideo,
                positionMs = ui.currentPositionMs,
                durationMs = ui.durationMs,
                resizeLabel = resizeLabel,
                brightnessValue = ui.brightnessValue,
                timerLabel = settingsTimerLabel,
                abRepeatEnabled = settings.abRepeatEnabled,
                abRepeatState = itemUi.abRepeatState,
                techInfo = trackUiState.techInfo,
                onCycleResize = actions.cycleResize,
                onBrightnessClick = actions.openBrightnessSheetFromSettings,
                onTimerClick = actions.openTimerSheetFromSettings,
                onTracksClick = actions.openTracksSheetFromSettings,
                onQueueClick = actions.openQueueSheetFromSettings,
                onTagsClick = onOpenTags,
                onOpenDirectory = if (!isExternalMediaId(item.id)) onOpenDirectory else null,
                onOpenGlobalSettings = onOpenGlobalSettings,
                onSetAbA = actions.setAbPointA,
                onSetAbB = actions.setAbPointB,
                onClearAb = actions.clearAbRepeat,
                isRecording = isRecording,
                onToggleScreenRecording = onToggleScreenRecording,
                isCapturing = isCapturing,
                onCaptureFrame = onCaptureFrame,
                onStepFrame = onStepFrame,
                onSharePlaybackPosition = onSharePlaybackPosition,
                onShareMediaFile = onShareMediaFile,
                onOpenMediaExternally = onOpenMediaExternally,
            )
        },
    )
}
