/*
[INPUT]: 依赖 android.content.Context、android.view.accessibility.AccessibilityManager、Compose runtime（Composable/LaunchedEffect/getValue/mutableStateOf/remember/rememberUpdatedState/setValue）、Material3（SnackbarDuration/SnackbarHostState/SnackbarResult）、ui.platform.LocalContext、ui.res.stringResource、R.string.player_*、domain.InteractionTiming、kotlinx.coroutines（Dispatchers/delay/withContext）与同包 GestureHintItems/gestureHintItems/GestureHintBanner/isPlayerGestureHintAllowed/shouldShowGestureHint/decidePlayerSnackbar/PlayerSnackbarDecision/CaptureResult/QueueUndo/PlayerScreenState
[OUTPUT]: 导出 internal PlayerGestureHintEffects 组合函数（返回手势提示插槽）与 PlayerScreenSnackbarEffects 组合函数
[POS]: ui/player 的播放页反馈副作用层：读取并持久化首次手势提示偏好、驱动提示自动消失并产出提示插槽；分流截图与队列撤销 Snackbar（截图优先抢占、队列撤销去重并消费动作），由 PlayerScreenLayout 组合。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.InteractionTiming
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
internal fun PlayerGestureHintEffects(
    itemId: Long,
    isVideo: Boolean,
    keyboardOrTelevisionInput: Boolean,
    ui: PlayerScreenState,
    isInPip: Boolean,
    gestureHorizontalSeekEnabled: Boolean,
    gestureDoubleTapSeekEnabled: Boolean,
    gestureLongPressSpeedEnabled: Boolean,
): (@Composable () -> Unit)? {
    val appContext = LocalContext.current
    val touchExplorationActive = remember(ui.touchExplorationEnabled, appContext) {
        val manager = appContext.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        ui.touchExplorationEnabled || manager?.isTouchExplorationEnabled == true
    }
    val gestureHintAllowed = isPlayerGestureHintAllowed(
        keyboardOrTelevisionInput = keyboardOrTelevisionInput,
        touchExplorationEnabled = touchExplorationActive,
        gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
        gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
        gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
    )
    var gestureHintVisible by remember { mutableStateOf(false) }
    val gestureHintSeparator = stringResource(R.string.player_gesture_hint_separator)
    val gestureHintDoubleTap = stringResource(R.string.player_gesture_hint_double_tap)
    val gestureHintHorizontalSeek = stringResource(R.string.player_gesture_hint_horizontal_seek)
    val gestureHintVerticalVideo = stringResource(R.string.player_gesture_hint_vertical_video)
    val gestureHintVerticalAudio = stringResource(R.string.player_gesture_hint_vertical_audio)
    val gestureHintLongPress = stringResource(R.string.player_gesture_hint_long_press)
    val gestureHintItemTexts = gestureHintItems(
        isVideo = isVideo,
        gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
        gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
        gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
    ).map { item ->
        when (item) {
            GestureHintItem.DOUBLE_TAP -> gestureHintDoubleTap
            GestureHintItem.HORIZONTAL_SEEK -> gestureHintHorizontalSeek
            GestureHintItem.VERTICAL_VIDEO -> gestureHintVerticalVideo
            GestureHintItem.VERTICAL_AUDIO -> gestureHintVerticalAudio
            GestureHintItem.LONG_PRESS_SPEED -> gestureHintLongPress
        }
    }
    val gestureHintText = gestureHintItemTexts.joinToString(gestureHintSeparator)
    val showGestureHint = gestureHintVisible &&
        gestureHintAllowed &&
        !isInPip &&
        !ui.isControlsLocked &&
        !ui.isEnded &&
        ui.playbackErrorCategory == null
    val gestureHintSlot: (@Composable () -> Unit)? = if (showGestureHint) {
        {
            GestureHintBanner(
                text = gestureHintText,
                items = gestureHintItemTexts,
                onDismiss = { gestureHintVisible = false },
            )
        }
    } else {
        null
    }
    LaunchedEffect(
        isVideo,
        itemId,
        gestureHintAllowed,
        ui.playbackErrorCategory,
    ) {
        if (ui.playbackErrorCategory == null) {
            val alreadyShown = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.getSharedPreferences(GESTURE_HINT_PREFERENCES_NAME, 0)
                        .getBoolean(GESTURE_HINT_PREF_KEY, false)
                }.getOrDefault(false)
            }
            if (shouldShowGestureHint(
                    alreadyShown = alreadyShown,
                    keyboardOrTelevisionInput = keyboardOrTelevisionInput,
                    touchExplorationEnabled = touchExplorationActive,
                    gestureHorizontalSeekEnabled = gestureHorizontalSeekEnabled,
                    gestureDoubleTapSeekEnabled = gestureDoubleTapSeekEnabled,
                    gestureLongPressSpeedEnabled = gestureLongPressSpeedEnabled,
                )
            ) {
                gestureHintVisible = true
                withContext(Dispatchers.IO) {
                    runCatching {
                        appContext.getSharedPreferences(GESTURE_HINT_PREFERENCES_NAME, 0)
                            .edit()
                            .putBoolean(GESTURE_HINT_PREF_KEY, true)
                            .apply()
                    }
                }
            }
        }
    }
    LaunchedEffect(gestureHintVisible) {
        if (gestureHintVisible) {
            delay(InteractionTiming.GestureHintDurationMs)
            gestureHintVisible = false
        }
    }
    return gestureHintSlot
}

@Composable
internal fun PlayerScreenSnackbarEffects(
    snackbarHostState: SnackbarHostState,
    captureResult: CaptureResult.Success?,
    queueUndo: QueueUndo?,
    onShareCapture: (() -> Unit)?,
    onDismissCaptureResult: () -> Unit,
    onUndoQueueRemove: (() -> Unit)?,
) {
    val queueRemovedMessage = if (queueUndo != null) {
        stringResource(R.string.player_queue_removed_format, queueUndo.item.title)
    } else {
        null
    }
    val undoActionLabel = stringResource(R.string.player_queue_undo_action)
    val captureShareActionLabel = stringResource(R.string.player_capture_share_action)
    val currentOnUndoQueueRemove by rememberUpdatedState(onUndoQueueRemove)
    val currentOnShareCapture by rememberUpdatedState(onShareCapture)
    val currentOnDismissCaptureResult by rememberUpdatedState(onDismissCaptureResult)
    var handledQueueUndo by remember { mutableStateOf<QueueUndo?>(null) }
    LaunchedEffect(captureResult) {
        val capture = captureResult ?: return@LaunchedEffect
        // 截图结果优先：抢占正在展示的队列撤销 Snackbar 并保证分享动作可被消费。
        snackbarHostState.currentSnackbarData?.dismiss()
        val shareable = capture.shareUri != null && currentOnShareCapture != null
        val result = snackbarHostState.showSnackbar(
            message = capture.message,
            actionLabel = if (shareable) captureShareActionLabel else null,
            duration = if (shareable) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        if (shareable && result == SnackbarResult.ActionPerformed) {
            currentOnShareCapture?.invoke()
        }
        currentOnDismissCaptureResult()
    }
    LaunchedEffect(queueUndo, captureResult) {
        val undo = queueUndo ?: return@LaunchedEffect
        val decision = decidePlayerSnackbar(
            hasPendingCapture = captureResult != null,
            pendingQueueUndoKey = undo,
            handledQueueUndoKey = handledQueueUndo,
        )
        if (decision != PlayerSnackbarDecision.SHOW_QUEUE_UNDO) return@LaunchedEffect
        val message = queueRemovedMessage ?: return@LaunchedEffect
        handledQueueUndo = undo
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = undoActionLabel,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) {
            currentOnUndoQueueRemove?.invoke()
        }
    }
}

private const val GESTURE_HINT_PREFERENCES_NAME = "player_ui_prefs"
private const val GESTURE_HINT_PREF_KEY = "gesture_hint_shown"
