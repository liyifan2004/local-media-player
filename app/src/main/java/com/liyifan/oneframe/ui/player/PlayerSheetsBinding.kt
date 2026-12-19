/*
[INPUT]: 依赖 Compose runtime（Composable、CompositionLocalProvider、Stable）、android.os.Build、Material3.SnackbarHostState 与 ui.res.stringResource；依赖 data.MediaItemEntity、domain（AppSettings、MediaType、SleepTimerPolicy、SleepTimerState、SpeedApplyScope、SubtitleAutoMatchPolicy.isAuthorizedTreeScanSupported）与 R.string.player_timer_end_of_current_short 资源；依赖同包 PlayerUiState、PlayerScreenState、PlayerItemState、PlayerSheetStates、PlayerTrackUiState、PlayerExternalSubtitleController、PlayerLyricsController、PlayerScreenActions、LocalPlayerSheetSnackbarHostState 与七个独立弹层宿主
[OUTPUT]: 导出 PlayerSheetsBinding 可组合函数与 PlayerSheetsCallbacks 回调对象（合并队列、录制/截图/分享、导航与偏好回调参数）
[POS]: ui/player 的弹层绑定层。PlayerScreen 在布局之后调用它并传入共享 SnackbarHostState 与 PlayerSheetsCallbacks；经 LocalPlayerSheetSnackbarHostState 向全部弹层宿主提供 SnackbarHostState 使弹层内 Snackbar 在弹层窗口渲染；只装配七个独立宿主，各弹层数据以 provider lambda 仅在宿主渲染期间读取，隐藏时零状态订阅；映射倍速、音量/均衡器、定时停止、音轨字幕/外挂字幕编码与偏移/外挂歌词、切换失败回调、Android 11+ 目录授权自动匹配回调（SubtitleAutoMatchPolicy.isAuthorizedTreeScanSupported(Build.VERSION.SDK_INT) 门控）、亮度、播放队列与设置弹层（画面比例绑定当前 resizeIndex 与 onSelectResize）。；向音轨弹层传入授权目录状态与移除回调
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.liyifan.oneframe.ui.player

import android.os.Build
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.SleepTimerPolicy
import com.liyifan.oneframe.domain.SleepTimerState
import com.liyifan.oneframe.domain.SpeedApplyScope
import com.liyifan.oneframe.domain.SubtitleAutoMatchPolicy

@Stable
internal class PlayerSheetsCallbacks(
    val shuffleEnabled: Boolean = false,
    val onShuffleToggle: () -> Unit = {},
    val onRemoveQueueIndex: (Int) -> Unit = {},
    val onUndoQueueRemove: () -> Unit = {},
    val isRecording: Boolean = false,
    val onToggleScreenRecording: (() -> Unit)? = null,
    val isCapturing: Boolean = false,
    val onCaptureFrame: (() -> Unit)? = null,
    val onStepFrame: ((Int) -> Unit)? = null,
    val onSharePlaybackPosition: (() -> Unit)? = null,
    val onShareMediaFile: (() -> Unit)? = null,
    val onOpenMediaExternally: (() -> Unit)? = null,
    val onSpeedScopeChange: (SpeedApplyScope) -> Unit = {},
    val onOpenTags: (() -> Unit)? = null,
    val onOpenDirectory: (() -> Unit)? = null,
    val onOpenGlobalSettings: (() -> Unit)? = null,
)

@Composable
internal fun PlayerSheetsBinding(
    item: MediaItemEntity,
    state: PlayerUiState,
    ui: PlayerScreenState,
    itemUi: PlayerItemState,
    sheetStates: PlayerSheetStates,
    sleepTimerState: SleepTimerState,
    sleepTimerRemainingTextState: State<String?>,
    snackbarHostState: SnackbarHostState,
    trackUiState: PlayerTrackUiState,
    subtitleState: PlayerExternalSubtitleController,
    lyricsState: PlayerLyricsController,
    settings: AppSettings,
    actions: PlayerScreenActions,
    callbacks: PlayerSheetsCallbacks = PlayerSheetsCallbacks(),
) {
    val timerEndOfCurrentLabel = stringResource(R.string.player_timer_end_of_current_short)
    CompositionLocalProvider(LocalPlayerSheetSnackbarHostState provides snackbarHostState) {
        PlayerSpeedSheetHost(
            visible = ui.speedSheetVisible,
            sheetState = sheetStates.speed,
            currentSpeed = { itemUi.speed },
            speedScope = { settings.speedScope },
            onSpeedScopeChange = callbacks.onSpeedScopeChange,
            onSpeedPreview = actions.onSpeedPreview,
            onSpeedCommit = actions.onSpeedCommit,
            onSpeedClose = actions.closeSpeedSheet,
        )
        PlayerVolumeSheetHost(
            visible = ui.volumeSheetVisible,
            sheetState = sheetStates.volume,
            volumeLevel = { ui.volumeLevel },
            equalizerSupported = { ui.equalizerSupported },
            equalizerEnabled = { ui.equalizerEnabled },
            equalizerPreset = { ui.equalizerPreset },
            equalizerBandValues = { ui.equalizerValues },
            onVolumeLevelChange = actions.onVolumeLevelChange,
            onVolumeCommit = actions.onVolumeCommit,
            onEqualizerEnabledChange = actions.onEqualizerEnabledChange,
            onEqualizerPresetSelect = actions.onEqualizerPresetSelect,
            onEqualizerBandPreview = actions.onEqualizerBandPreview,
            onEqualizerBandCommit = actions.onEqualizerBandChange,
            onVolumeClose = actions.closeVolumeSheet,
        )
        PlayerTimerSheetHost(
            visible = ui.timerSheetVisible,
            sheetState = sheetStates.timer,
            activeTimerOption = { sleepTimerState.option },
            activeCustomMinutes = { sleepTimerState.customMinutes },
            onTimerSelect = actions.selectSleepTimer,
            onSelectCustom = actions.selectCustomSleepTimer,
            onTimerDismiss = actions.closeTimerSheet,
        )
        val subtitleAutoMatchDirectory by subtitleState.autoMatchDirectoryState.collectAsStateWithLifecycle()
        val lyricsAutoMatchDirectory by lyricsState.autoMatchDirectoryState.collectAsStateWithLifecycle()
        PlayerTracksSheetHost(
            visible = ui.tracksSheetVisible,
            sheetState = sheetStates.tracks,
            audioChoices = { trackUiState.audioChoices },
            subtitleChoices = { trackUiState.subtitleChoices },
            externalSubtitleLabel = { subtitleState.label },
            lyricsLabel = { lyricsState.label },
            onAudioSelect = actions.onAudioSelect,
            onSubtitleSelect = actions.onSubtitleSelect,
            onPickSubtitleFile = { subtitleState.pickFile() },
            onRemoveExternalSubtitle = actions.onRemoveExternalSubtitle,
            onPickLyricsFile = { lyricsState.pickFile() },
            onRemoveLyrics = actions.onRemoveLyrics,
            onTracksDismiss = actions.closeTracksSheet,
            subtitleEncoding = { subtitleState.encodingOption },
            subtitleOffsetMs = { subtitleState.offsetMs },
            onSubtitleEncodingChange = subtitleState::setEncoding,
            onSubtitleOffsetChange = subtitleState::setOffsetMs,
            onTrackSelectionFailed = actions.onTrackSelectionFailed,
            onAuthorizeSubtitleDirectory = if (
                SubtitleAutoMatchPolicy.isAuthorizedTreeScanSupported(Build.VERSION.SDK_INT)
            ) {
                { subtitleState.authorizeDirectoryForAutoMatch() }
            } else {
                null
            },
            onAuthorizeLyricsDirectory = if (
                SubtitleAutoMatchPolicy.isAuthorizedTreeScanSupported(Build.VERSION.SDK_INT)
            ) {
                { lyricsState.authorizeDirectoryForAutoMatch() }
            } else {
                null
            },
            subtitleAutoMatchDirectory = { subtitleAutoMatchDirectory },
            lyricsAutoMatchDirectory = { lyricsAutoMatchDirectory },
            onRemoveAuthorizedTree = subtitleState::removeAuthorizedTree,
        )
        PlayerBrightnessSheetHost(
            visible = ui.brightnessSheetVisible,
            sheetState = sheetStates.brightness,
            brightnessValue = { ui.brightnessValue },
            onBrightnessChange = actions.onBrightnessChange,
            onFollowSystemBrightness = actions.onFollowSystemBrightness,
            onBrightnessClose = actions.closeBrightnessSheet,
        )
        PlayerQueueSheetHost(
            visible = ui.queueSheetVisible,
            sheetState = sheetStates.queue,
            queueItems = { state.siblings },
            currentMediaId = item.id,
            repeatMode = { state.repeatMode },
            shuffleEnabled = { callbacks.shuffleEnabled },
            canUndoRemove = { state.undoQueueRemoval != null },
            undoRemoveTitle = { state.undoQueueRemoval?.item?.title },
            onRepeatModeChange = actions.onRepeatModeChange,
            onShuffleToggle = callbacks.onShuffleToggle,
            onQueueDismiss = actions.closeQueueSheet,
            onSelectQueueIndex = actions.onSelectQueueIndex,
            onRemoveQueueIndex = callbacks.onRemoveQueueIndex,
            onUndoRemove = callbacks.onUndoQueueRemove,
        )
        val isVideo = item.mediaType == MediaType.VIDEO
        PlayerSettingsSheetHost(
            visible = ui.settingsSheetVisible,
            sheetState = sheetStates.settings,
            onSettingsDismiss = actions.closeSettingsSheet,
        ) {
            PlayerSettingsSheetContent(
                item = item,
                isVideo = isVideo,
                positionMs = 0L,
                durationMs = 0L,
                resizeIndex = ui.resizeIndex,
                brightnessValue = ui.brightnessValue,
                timerLabel = null,
                abRepeatEnabled = settings.abRepeatEnabled,
                abRepeatState = itemUi.abRepeatState,
                techInfo = trackUiState.techInfo,
                onSelectResize = actions.selectResize,
                onBrightnessClick = actions.openBrightnessSheetFromSettings,
                onTimerClick = actions.openTimerSheetFromSettings,
                onTracksClick = actions.openTracksSheetFromSettings,
                onQueueClick = actions.openQueueSheetFromSettings,
                onTagsClick = callbacks.onOpenTags,
                onOpenDirectory = if (!isExternalMediaId(item.id)) callbacks.onOpenDirectory else null,
                onOpenGlobalSettings = callbacks.onOpenGlobalSettings,
                onSetAbA = actions.setAbPointA,
                onSetAbB = actions.setAbPointB,
                onClearAb = actions.clearAbRepeat,
                isRecording = callbacks.isRecording,
                onToggleScreenRecording = callbacks.onToggleScreenRecording,
                isCapturing = callbacks.isCapturing,
                onCaptureFrame = callbacks.onCaptureFrame,
                onStepFrame = callbacks.onStepFrame,
                onSharePlaybackPosition = callbacks.onSharePlaybackPosition,
                onShareMediaFile = callbacks.onShareMediaFile,
                onOpenMediaExternally = callbacks.onOpenMediaExternally,
                positionMsProvider = { ui.currentPositionMs },
                durationMsProvider = { ui.durationMs },
                timerLabelProvider = {
                    sleepTimerRemainingTextState.value
                        ?: if (SleepTimerPolicy.isEndOfCurrent(sleepTimerState)) timerEndOfCurrentLabel else null
                },
            )
        }
    }
}
