/*
[INPUT]: 依赖 Compose runtime（Composable/DisposableEffect/LaunchedEffect/MutableState/Stable/getValue/mutableStateOf/remember/rememberSaveable/rememberUpdatedState/setValue）、ui.focus.FocusRequester、ui.platform.LocalFocusManager、lifecycle（Lifecycle/LifecycleEventObserver/LocalLifecycleOwner）、Media3 Player、data.MediaItemEntity、domain.InteractionTiming、kotlinx.coroutines.delay 与同包 FocusRequestTarget、PlayerSurfaceHost、PlayerPrimaryFocusTracker、requestFocusWithRetry、PlayerUiState、PlayerScreenState
[OUTPUT]: 导出 internal PlayerScreenFocusTargets 状态持有者、rememberPlayerScreenFocusTargets 与 PlayerScreenFocusEffects 组合函数
[POS]: ui/player 的播放页焦点与弹层回归副作用层：持有根焦点、主播放键与弹层触发焦点目标，承接控制层唤出与返回页恢复的主窗口焦点请求、TV/键盘主播放键回焦、触摸探索自动唤出、弹层关闭后触发焦点归还与关闭弹层后的视频表面重建兜底，由 PlayerScreenLayout 组合并读取焦点目标。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.Player
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.InteractionTiming
import kotlinx.coroutines.delay

@Stable
internal class PlayerScreenFocusTargets(
    val rootFocusRequester: FocusRequester,
    val videoPlayPauseFocusTarget: FocusRequestTarget,
    val audioPlayPauseFocusTarget: FocusRequestTarget,
    val settingsTriggerFocusTarget: FocusRequestTarget,
    val speedTriggerFocusTarget: FocusRequestTarget,
    val volumeTriggerFocusTarget: FocusRequestTarget,
    val timerTriggerFocusTarget: FocusRequestTarget,
    val abTriggerFocusTarget: FocusRequestTarget,
    val removeMediaDialogReturnFocus: FocusRequester,
) {
    val rootHasFocusState: MutableState<Boolean> = mutableStateOf(false)

    var rootHasFocus: Boolean
        get() = rootHasFocusState.value
        set(value) {
            rootHasFocusState.value = value
        }

    fun centerPlayFocusTarget(isVideo: Boolean): FocusRequestTarget = if (isVideo) videoPlayPauseFocusTarget else audioPlayPauseFocusTarget
}

@Composable
internal fun rememberPlayerScreenFocusTargets(
    recordingDialogReturnFocusRequester: FocusRequester?,
): PlayerScreenFocusTargets {
    val rootFocusRequester = remember { FocusRequester() }
    val videoPlayPauseFocusTarget = remember(recordingDialogReturnFocusRequester) {
        FocusRequestTarget(recordingDialogReturnFocusRequester ?: FocusRequester())
    }
    val audioPlayPauseFocusTarget = remember(recordingDialogReturnFocusRequester) {
        FocusRequestTarget(recordingDialogReturnFocusRequester ?: FocusRequester())
    }
    val settingsTriggerFocusTarget = remember { FocusRequestTarget() }
    val speedTriggerFocusTarget = remember { FocusRequestTarget() }
    val volumeTriggerFocusTarget = remember { FocusRequestTarget() }
    val timerTriggerFocusTarget = remember { FocusRequestTarget() }
    val abTriggerFocusTarget = remember { FocusRequestTarget() }
    val removeMediaDialogReturnFocus = remember { FocusRequester() }
    return remember(
        rootFocusRequester,
        videoPlayPauseFocusTarget,
        audioPlayPauseFocusTarget,
        settingsTriggerFocusTarget,
        speedTriggerFocusTarget,
        volumeTriggerFocusTarget,
        timerTriggerFocusTarget,
        abTriggerFocusTarget,
        removeMediaDialogReturnFocus,
    ) {
        PlayerScreenFocusTargets(
            rootFocusRequester = rootFocusRequester,
            videoPlayPauseFocusTarget = videoPlayPauseFocusTarget,
            audioPlayPauseFocusTarget = audioPlayPauseFocusTarget,
            settingsTriggerFocusTarget = settingsTriggerFocusTarget,
            speedTriggerFocusTarget = speedTriggerFocusTarget,
            volumeTriggerFocusTarget = volumeTriggerFocusTarget,
            timerTriggerFocusTarget = timerTriggerFocusTarget,
            abTriggerFocusTarget = abTriggerFocusTarget,
            removeMediaDialogReturnFocus = removeMediaDialogReturnFocus,
        )
    }
}

@Composable
internal fun PlayerScreenFocusEffects(
    item: MediaItemEntity,
    isVideo: Boolean,
    ui: PlayerScreenState,
    targets: PlayerScreenFocusTargets,
    canRevealControlsByKey: Boolean,
    controlsShown: Boolean,
    keyboardOrTelevisionInput: Boolean,
    modalVisible: Boolean,
    terminalOverlayActive: Boolean,
    surfaceHost: PlayerSurfaceHost,
    player: Player,
    onShowControlsByKey: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var rootHasFocus by targets.rootHasFocusState
    val videoPlayPauseFocusTarget = targets.videoPlayPauseFocusTarget
    val audioPlayPauseFocusTarget = targets.audioPlayPauseFocusTarget
    val centerPlayFocusTarget = if (isVideo) videoPlayPauseFocusTarget else audioPlayPauseFocusTarget
    val currentOnShowControlsByKey by rememberUpdatedState(onShowControlsByKey)
    LaunchedEffect(canRevealControlsByKey, ui.controlsVisible) {
        if (canRevealControlsByKey && !ui.controlsVisible) {
            requestFocusWithRetry(
                focusRequester = targets.rootFocusRequester,
                isFocused = { rootHasFocus },
                tag = "PlayerScreenLayoutRoot",
                focusManager = focusManager,
            )
        }
    }
    LaunchedEffect(controlsShown) {
        if (!controlsShown) {
            ui.applyControlsHaveFocus(false)
        }
    }
    var initialPlayFocusRequested by rememberSaveable { mutableStateOf(false) }
    var resumeFocusGeneration by remember { mutableStateOf(0) }
    // 页面恢复（从设置等页面返回、重新组合）时递增代际，触发主播放键焦点重新落到可见控制。
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        var initialResumeConsumed = initialPlayFocusRequested
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (initialResumeConsumed) {
                    resumeFocusGeneration++
                } else {
                    initialResumeConsumed = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val primaryFocusTracker = remember { PlayerPrimaryFocusTracker() }
    val requestPrimaryPlayFocus: suspend (String) -> Boolean = { tag ->
        val focused = requestFocusWithRetry(centerPlayFocusTarget, tag, focusManager)
        if (focused) ui.applyControlsHaveFocus(true)
        focused
    }
    // TV/键盘主播放键焦点：首次进入一次；遮罩关闭、控制层唤出、切集与页面恢复时重新聚焦可见控制。
    LaunchedEffect(
        keyboardOrTelevisionInput,
        controlsShown,
        modalVisible,
        terminalOverlayActive,
        item.id,
        resumeFocusGeneration,
        isVideo,
    ) {
        val reason = primaryFocusTracker.decide(
            keyboardOrTelevisionInput = keyboardOrTelevisionInput,
            controlsShown = controlsShown,
            anySheetVisible = modalVisible,
            overlayActive = terminalOverlayActive,
            itemId = item.id,
            resumeGeneration = resumeFocusGeneration,
            initialPreviouslyRequested = initialPlayFocusRequested,
        ) ?: return@LaunchedEffect
        if (!initialPlayFocusRequested) initialPlayFocusRequested = true
        requestPrimaryPlayFocus(
            if (isVideo) {
                "PlayerScreenLayoutVideoPrimary-${reason.name}"
            } else {
                "PlayerScreenLayoutAudioPrimary-${reason.name}"
            },
        )
    }
    // 触摸探索（TalkBack）开启时自动显示控制层，保证隐藏态也有可见操作入口。
    LaunchedEffect(ui.touchExplorationEnabled, canRevealControlsByKey, ui.controlsVisible) {
        if (ui.touchExplorationEnabled && canRevealControlsByKey && !ui.controlsVisible) {
            currentOnShowControlsByKey()
        }
    }
    // 仅当弹层实际从可见关闭时归还对应弹层触发焦点；触屏关闭同样消费，避免残留。
    var hadOpenSheet by remember { mutableStateOf(false) }
    var lastOpenSheet by remember { mutableStateOf<PlayerSheet?>(null) }
    var lastFocusItemId by remember { mutableStateOf(item.id) }
    val currentIsVideo by rememberUpdatedState(isVideo)
    LaunchedEffect(item.id, modalVisible, ui.activeSheet, keyboardOrTelevisionInput) {
        if (item.id != lastFocusItemId) {
            lastFocusItemId = item.id
            hadOpenSheet = false
            lastOpenSheet = null
            ui.clearSheetTriggerFocus()
            return@LaunchedEffect
        }
        // 标签弹层与设置弹层共享同一次焦点归还流程：标签弹层打开期间不得提前把焦点抢回主窗口。
        if (modalVisible) {
            hadOpenSheet = true
            ui.activeSheet?.let { lastOpenSheet = it }
            return@LaunchedEffect
        }
        if (!hadOpenSheet) {
            lastOpenSheet = null
            return@LaunchedEffect
        }
        hadOpenSheet = false
        val closedSheet = lastOpenSheet
        lastOpenSheet = null
        val triggerTarget = ui.consumeSheetTriggerFocus(closedSheet)
        if (!keyboardOrTelevisionInput) return@LaunchedEffect
        delay(InteractionTiming.SheetFocusReturnDelayMs)
        val focusedTrigger = triggerTarget != null &&
            requestFocusWithRetry(triggerTarget, "PlayerScreenLayoutTriggerFocus", focusManager)
        if (!focusedTrigger) {
            val videoMode = currentIsVideo
            requestFocusWithRetry(
                if (videoMode) videoPlayPauseFocusTarget else audioPlayPauseFocusTarget,
                if (videoMode) "PlayerScreenLayoutVideoPlay" else "PlayerScreenLayoutAudioPlay",
                focusManager,
            )
        }
    }
    // 所有弹层关闭后重建视频表面：ModalBottomSheet 独立 Dialog 销毁后 SurfaceView 偶发不上屏，
    // 表现为黑屏但音频继续；解绑并立即重绑同一 Player 不改变播放位置与播放状态。
    LaunchedEffect(isVideo, modalVisible, player) {
        if (surfaceHost.hadVisibleSheet && !modalVisible) {
            val playerView = surfaceHost.playerView
            if (playerView != null && playerView.player === player) {
                playerView.player = null
                playerView.player = player
            }
        }
        surfaceHost.hadVisibleSheet = modalVisible
    }
}
