/*
[INPUT]: 依赖 Compose runtime.Composable 与 ui.res.stringResource；依赖 data.MediaItemEntity、domain（AppSettings、EqualizerPreset、RepeatMode、SleepTimerPolicy、SleepTimerState、SpeedApplyScope、SpeedScopePolicy）与 R.string.player_speed_scope_*、player_timer_end_of_current_short 资源；依赖同包 PlayerUiState、PlayerScreenState、PlayerItemState、PlayerSheetStates、PlayerSleepTimerState、PlayerTrackUiState、PlayerExternalSubtitleController、PlayerLyricsController、PlayerScreenActions 与 PlayerSheetsHost
[OUTPUT]: 导出 PlayerSheetsBinding 可组合函数（含 sleepTimer 状态容器、shuffleEnabled/onShuffleToggle、onRemoveQueueIndex 移除队列条目回调、onUndoQueueRemove 撤销移除回调、isRecording/onToggleScreenRecording 参数）
[POS]: ui/player 的弹层绑定层。PlayerScreen 在布局之后调用它；各弹层可见性之外的专属状态不读取，六个弹层与设置弹层仅在可见时读取自身数据（settings 弹层的内容 lambda 仅在可见时创建并对 positionMs/durationMs/remainingText/abRepeat/techInfo 做延迟读取），播放队列不再透传已迁往设置弹层的旧 A-B/媒体工具死参数；映射倍速、音量/均衡器、定时停止（含 activeCustomMinutes 与自定义分钟）、音轨与字幕/外挂字幕/外挂歌词、亮度、播放队列（随机播放状态 shuffleEnabled 与切换回调 onShuffleToggle、移除与撤销移除回调、由 state.undoQueueRemoval 派生 canUndoRemove 与被移除标题 undoRemoveTitle）与设置弹层（画面比例/亮度/定时/音轨字幕/队列/标签/打开目录/全局设置、媒体工具、A-B 循环仅在设置开启时可见、可折叠媒体信息）参数，回调时机不变。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.domain.RepeatMode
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
    sleepTimer: PlayerSleepTimerState,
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
    onOpenTags: (() -> Unit)? = null,
    onOpenDirectory: (() -> Unit)? = null,
    onOpenGlobalSettings: (() -> Unit)? = null,
) {
    val timerEndOfCurrentLabel = stringResource(R.string.player_timer_end_of_current_short)
    val isVideo = item.mediaType == com.liyifan.oneframe.domain.MediaType.VIDEO
    val speedSheetVisible = ui.speedSheetVisible
    val volumeSheetVisible = ui.volumeSheetVisible
    val timerSheetVisible = ui.timerSheetVisible
    val tracksSheetVisible = ui.tracksSheetVisible
    val brightnessSheetVisible = ui.brightnessSheetVisible
    val queueSheetVisible = ui.queueSheetVisible
    val settingsSheetVisible = ui.settingsSheetVisible
    val speedScope = if (speedSheetVisible) settings.speedScope else SpeedApplyScope.REMEMBER_GLOBALLY
    val speedScopeLabel = if (speedSheetVisible) {
        stringResource(
            if (SpeedScopePolicy.shouldPersistSelectedSpeed(speedScope)) {
                R.string.player_speed_scope_global
            } else {
                R.string.player_speed_scope_current
            },
        )
    } else {
        ""
    }
    val settingsSheetContent: (@Composable () -> Unit)? = if (settingsSheetVisible) {
        {
            PlayerSettingsSheetContent(
                item = item,
                isVideo = isVideo,
                positionMs = 0L,
                durationMs = 0L,
                resizeLabel = stringResource(PlayerResizeModes[ui.resizeIndex].second),
                brightnessValue = ui.brightnessValue,
                timerLabel = null,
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
                positionMsProvider = { ui.currentPositionMs },
                durationMsProvider = { ui.durationMs },
                timerLabelProvider = {
                    sleepTimer.remainingText
                        ?: if (SleepTimerPolicy.isEndOfCurrent(sleepTimerState)) timerEndOfCurrentLabel else null
                },
            )
        }
    } else {
        null
    }
    PlayerSheetsHost(
        speedSheetVisible = speedSheetVisible,
        speedSheetState = sheetStates.speed,
        speedScopeLabel = speedScopeLabel,
        currentSpeed = if (speedSheetVisible) itemUi.speed else 0f,
        speedScope = speedScope,
        onSpeedScopeChange = onSpeedScopeChange,
        onSpeedPreview = actions.onSpeedPreview,
        onSpeedCommit = actions.onSpeedCommit,
        onSpeedClose = actions.closeSpeedSheet,
        volumeSheetVisible = volumeSheetVisible,
        volumeSheetState = sheetStates.volume,
        volumeLevel = if (volumeSheetVisible) ui.volumeLevel else 0f,
        onVolumeLevelChange = actions.onVolumeLevelChange,
        onVolumeCommit = actions.onVolumeCommit,
        onVolumeClose = actions.closeVolumeSheet,
        equalizerSupported = if (volumeSheetVisible) ui.equalizerSupported else false,
        equalizerEnabled = if (volumeSheetVisible) ui.equalizerEnabled else false,
        onEqualizerEnabledChange = actions.onEqualizerEnabledChange,
        equalizerPreset = if (volumeSheetVisible) ui.equalizerPreset else EqualizerPreset.FLAT,
        onEqualizerPresetSelect = actions.onEqualizerPresetSelect,
        equalizerBandValues = if (volumeSheetVisible) ui.equalizerValues else null,
        onEqualizerBandChange = actions.onEqualizerBandChange,
        timerSheetVisible = timerSheetVisible,
        timerSheetState = sheetStates.timer,
        onTimerDismiss = actions.closeTimerSheet,
        activeTimerOption = if (timerSheetVisible) sleepTimerState.option else null,
        onTimerSelect = actions.selectSleepTimer,
        activeCustomMinutes = if (timerSheetVisible) sleepTimerState.customMinutes else null,
        onSelectCustom = actions.selectCustomSleepTimer,
        tracksSheetVisible = tracksSheetVisible,
        tracksSheetState = sheetStates.tracks,
        audioChoices = if (tracksSheetVisible) trackUiState.audioChoices else emptyList(),
        subtitleChoices = if (tracksSheetVisible) trackUiState.subtitleChoices else emptyList(),
        onAudioSelect = actions.onAudioSelect,
        onSubtitleSelect = actions.onSubtitleSelect,
        onTracksDismiss = actions.closeTracksSheet,
        externalSubtitleLabel = if (tracksSheetVisible) subtitleState.label else null,
        onPickSubtitleFile = { subtitleState.pickFile() },
        onRemoveExternalSubtitle = actions.onRemoveExternalSubtitle,
        lyricsLabel = if (tracksSheetVisible) lyricsState.label else null,
        onPickLyricsFile = { lyricsState.pickFile() },
        onRemoveLyrics = actions.onRemoveLyrics,
        brightnessSheetVisible = brightnessSheetVisible,
        brightnessSheetState = sheetStates.brightness,
        brightnessValue = if (brightnessSheetVisible) ui.brightnessValue else 0.5f,
        onBrightnessChange = actions.onBrightnessChange,
        onFollowSystemBrightness = actions.onFollowSystemBrightness,
        onBrightnessClose = actions.closeBrightnessSheet,
        queueSheetVisible = queueSheetVisible,
        queueSheetState = sheetStates.queue,
        onQueueDismiss = actions.closeQueueSheet,
        queueItems = if (queueSheetVisible) state.siblings else emptyList(),
        currentMediaId = item.id,
        onSelectQueueIndex = actions.onSelectQueueIndex,
        onRemoveQueueIndex = onRemoveQueueIndex,
        canUndoRemove = queueSheetVisible && state.undoQueueRemoval != null,
        undoRemoveTitle = if (queueSheetVisible) state.undoQueueRemoval?.item?.title else null,
        onUndoRemove = onUndoQueueRemove,
        repeatMode = if (queueSheetVisible) state.repeatMode else RepeatMode.OFF,
        onRepeatModeChange = actions.onRepeatModeChange,
        shuffleEnabled = shuffleEnabled,
        onShuffleToggle = onShuffleToggle,
        settingsSheetVisible = settingsSheetVisible,
        settingsSheetState = sheetStates.settings,
        onSettingsDismiss = actions.closeSettingsSheet,
        settingsSheetContent = settingsSheetContent,
    )
}
