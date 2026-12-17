/*
[INPUT]: 依赖 Compose Material3（AlertDialog、AlertDialogDefaults、BasicAlertDialog、ExperimentalMaterial3Api）、foundation.layout.Box、runtime（Composable、DisposableEffect、LaunchedEffect、getValue、mutableStateOf、remember、rememberUpdatedState、setValue、withFrameNanos）、ui（Modifier、focus.FocusRequester、focus.focusProperties、focus.focusTarget、focus.onFocusChanged、platform.LocalFocusManager、graphics.Color、graphics.Shape、unit.Dp、window.DialogProperties）；依赖同包 rememberTelevisionOrKeyboardInput、initialFocusGroup、FocusObservationRegistry、requestFocusBestEffort、moveFocusOrClear、restoreFocusOrFallback
[OUTPUT]: 导出 AppAlertDialog（标准 AlertDialog 同构包装与自定义 content 重载）、AlertDialogInitialFocus（CONFIRM/DISMISS/NONE）与 rememberFocusReturnOnDismiss(visible, restoreRequester, enabled)
[POS]: ui/components 的统一对话框包装。TV/键盘输入下在打开后确定性聚焦确认或取消按钮（危险操作默认取消、输入弹窗设为 NONE 保留输入框焦点），以按钮容器 onFocusChanged 的真实 FocusState.hasFocus 判定成败，失败重试一次并回退到另一个按钮，仍失败经 moveFocusOrClear 兜底；关闭时经 returnFocusRequester 归还打开前节点，未提供 returnFocusRequester 或请求抛出失败时均按 moveFocusOrClear 兜底，避免焦点悬空；保留 Material3 对话框形状、配色、圆角与全部原参数，ui/ 下所有 AlertDialog 唯一入口；rememberFocusReturnOnDismiss 仅在显式请求失败时兜底，已观测目标以实际 hasFocus 判定，未观测外部目标以 focusRequester 请求是否抛出判定并重试一次，不覆盖调用方自身聚焦逻辑。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.DialogProperties

/** 对话框打开后的初始焦点目标；[NONE] 保留自定义内容（如输入框）自己的焦点处理。 */
enum class AlertDialogInitialFocus {
    CONFIRM,
    DISMISS,
    NONE,
}

/**
 * 统一确认对话框包装：保留 Material3 AlertDialog 全部参数与默认外观，
 * 在 TV/键盘输入下把焦点确定性落到 [initialFocus] 指定按钮的焦点组，
 * 关闭时优先把焦点归还给 [returnFocusRequester]（打开弹窗的触发控件），失败则清焦点回退安全。
 */
@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties(),
    initialFocus: AlertDialogInitialFocus = AlertDialogInitialFocus.CONFIRM,
    returnFocusRequester: FocusRequester? = null,
) {
    val confirmFocusRequester = remember { FocusRequester() }
    val dismissFocusRequester = remember { FocusRequester() }
    val focusRequestEnabled = rememberTelevisionOrKeyboardInput()
    val focusManager = LocalFocusManager.current
    val currentReturnFocusRequester by rememberUpdatedState(returnFocusRequester)
    val currentFocusRequestEnabled by rememberUpdatedState(focusRequestEnabled)
    var confirmButtonHasFocus by remember { mutableStateOf(false) }
    var dismissButtonHasFocus by remember { mutableStateOf(false) }

    LaunchedEffect(initialFocus, focusRequestEnabled, dismissButton != null) {
        if (!focusRequestEnabled || initialFocus == AlertDialogInitialFocus.NONE) {
            return@LaunchedEffect
        }
        val preferred = if (initialFocus == AlertDialogInitialFocus.DISMISS && dismissButton != null) {
            dismissFocusRequester
        } else {
            confirmFocusRequester
        }
        val fallback = if (preferred === confirmFocusRequester && dismissButton != null) {
            dismissFocusRequester
        } else {
            confirmFocusRequester
        }
        val preferredHasFocus: () -> Boolean = if (preferred === confirmFocusRequester) {
            { confirmButtonHasFocus }
        } else {
            { dismissButtonHasFocus }
        }
        val fallbackHasFocus: () -> Boolean = if (fallback === confirmFocusRequester) {
            { confirmButtonHasFocus }
        } else {
            { dismissButtonHasFocus }
        }
        confirmButtonHasFocus = false
        dismissButtonHasFocus = false
        withFrameNanos { }
        runCatching { preferred.requestFocus() }
        withFrameNanos { }
        var focused = preferredHasFocus()
        if (!focused) {
            withFrameNanos { }
            runCatching { preferred.requestFocus() }
            withFrameNanos { }
            focused = preferredHasFocus()
        }
        if (!focused) {
            runCatching { fallback.requestFocus() }
            withFrameNanos { }
            if (!fallbackHasFocus()) {
                focusManager.moveFocusOrClear()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!currentFocusRequestEnabled) return@onDispose
            focusManager.restoreFocusOrFallback(currentReturnFocusRequester)
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            Box(
                modifier = Modifier
                    .onFocusChanged { confirmButtonHasFocus = it.hasFocus }
                    .initialFocusGroup(confirmFocusRequester),
            ) {
                confirmButton()
            }
        },
        modifier = modifier,
        dismissButton = dismissButton?.let { content ->
            {
                Box(
                    modifier = Modifier
                        .onFocusChanged { dismissButtonHasFocus = it.hasFocus }
                        .initialFocusGroup(dismissFocusRequester),
                ) {
                    content()
                }
            }
        },
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        containerColor = containerColor,
        iconContentColor = iconContentColor,
        titleContentColor = titleContentColor,
        textContentColor = textContentColor,
        tonalElevation = tonalElevation,
        properties = properties,
    )
}

/**
 * 自定义内容对话框重载：使用同一套表面样式与 [AppAlertDialog] 焦点策略，
 * 内容由调用方完全掌控，可经 [initialFocusRequester] 指定首个聚焦控件。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(),
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    contentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    initialFocusRequester: FocusRequester? = null,
    returnFocusRequester: FocusRequester? = null,
    content: @Composable () -> Unit,
) {
    val focusRequestEnabled = rememberTelevisionOrKeyboardInput()
    val focusManager = LocalFocusManager.current
    val currentReturnFocusRequester by rememberUpdatedState(returnFocusRequester)
    val currentFocusRequestEnabled by rememberUpdatedState(focusRequestEnabled)
    var contentHasFocus by remember { mutableStateOf(false) }

    LaunchedEffect(initialFocusRequester, focusRequestEnabled) {
        if (!focusRequestEnabled) return@LaunchedEffect
        val requester = initialFocusRequester ?: return@LaunchedEffect
        contentHasFocus = false
        withFrameNanos { }
        runCatching { requester.requestFocus() }
        withFrameNanos { }
        var focused = contentHasFocus
        if (!focused) {
            withFrameNanos { }
            runCatching { requester.requestFocus() }
            withFrameNanos { }
            focused = contentHasFocus
        }
        if (!focused) {
            focusManager.moveFocusOrClear()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!currentFocusRequestEnabled) return@onDispose
            focusManager.restoreFocusOrFallback(currentReturnFocusRequester)
        }
    }

    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            tonalElevation = tonalElevation,
        ) {
            Box(
                modifier = Modifier
                    .onFocusChanged { contentHasFocus = it.hasFocus }
                    .focusProperties { canFocus = false }
                    .focusTarget(),
                propagateMinConstraints = true,
            ) {
                content()
            }
        }
    }
}

/**
 * 弹层/对话框可见性关闭后的焦点归还：在 TV/键盘输入下等待下一帧，
 * 仅在显式提供 [restoreRequester] 且请求失败时才移到父窗口下一个可聚焦控件，
 * 仍失败则清焦点；未提供 [restoreRequester] 时不干预，保留调用方自身的聚焦逻辑。
 * 经 initialFocusGroup 观测的目标以 FocusObservationRegistry 的真实 hasFocus 判定并重试一次；
 * 未观测的外部触发节点以请求是否抛出判定并重试一次。触屏手机不干预。
 */
@Composable
fun rememberFocusReturnOnDismiss(
    visible: Boolean,
    restoreRequester: FocusRequester? = null,
    enabled: Boolean = rememberTelevisionOrKeyboardInput(),
) {
    val focusManager = LocalFocusManager.current
    val currentRestoreRequester by rememberUpdatedState(restoreRequester)
    var wasVisible by remember { mutableStateOf(visible) }
    LaunchedEffect(visible, enabled) {
        val shouldRestore = wasVisible && !visible && enabled
        wasVisible = visible
        if (!shouldRestore) return@LaunchedEffect
        withFrameNanos { }
        val requester = currentRestoreRequester ?: return@LaunchedEffect
        var restored: Boolean
        if (FocusObservationRegistry.isObserved(requester)) {
            FocusObservationRegistry.reset(requester)
            runCatching { requester.requestFocus() }
            withFrameNanos { }
            restored = FocusObservationRegistry.hasFocus(requester)
            if (!restored) {
                withFrameNanos { }
                runCatching { requester.requestFocus() }
                withFrameNanos { }
                restored = FocusObservationRegistry.hasFocus(requester)
            }
        } else {
            restored = requester.requestFocusBestEffort()
        }
        if (!restored) {
            focusManager.moveFocusOrClear()
        }
    }
}
