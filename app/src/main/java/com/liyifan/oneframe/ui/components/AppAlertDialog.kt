/*
[INPUT]: 依赖 Android View.requestFocusFromTouch、Compose Material3（AlertDialog、AlertDialogDefaults、BasicAlertDialog、ExperimentalMaterial3Api、MaterialTheme、Surface、Text）、foundation.layout.Box、runtime（Composable、DisposableEffect、LaunchedEffect、getValue、mutableStateOf、remember、rememberUpdatedState、setValue、withFrameNanos）、ui（Modifier、focus.FocusRequester、focus.focusProperties、focus.focusTarget、focus.onFocusChanged、graphics.Color、graphics.Shape、platform.LocalFocusManager、platform.LocalView、platform.LocalWindowInfo、semantics.heading、semantics.semantics、text.TextStyle、unit.Dp、window.DialogProperties）；依赖 ui.theme.appColors；依赖同包 rememberTelevisionOrKeyboardInput、initialFocusGroup、FocusObservationRegistry、requestFocusBestEffort、moveFocusOrClear、restoreFocusOrFallback
[OUTPUT]: 导出 AppAlertDialog（标准 AlertDialog 同构包装与自定义 content 重载，默认 shapes.extraLarge 24dp 圆角与 surfaceElevated/textPrimary/textSecondary 语义色，标准 title 统一包裹为合并 heading 语义节点）、AppDialogTitle（自定义内容对话框标题统一入口，带 heading 语义）、AlertDialogInitialFocus（CONFIRM/DISMISS/NONE）与 rememberFocusReturnOnDismiss(visible, restoreRequester, enabled)
[POS]: ui/components 的统一对话框包装。默认形状取 MaterialTheme.shapes.extraLarge（24dp）并默认使用 appColors.surfaceElevated 容器、textPrimary 标题、textSecondary 图标/正文语义色，调用方传参可显式覆盖；TV/键盘输入下在弹窗内容自身的 FocusManager 内于弹窗窗口获得焦点后确定性聚焦确认或取消按钮（危险操作默认取消、输入弹窗设为 NONE 保留输入框焦点），以按钮容器 onFocusChanged 的真实 FocusState.hasFocus 判定成败，首次请求失败时先对弹窗视图调用 requestFocusFromTouch 退出触摸模式再重试一次并回退到另一个按钮，仍失败经弹窗内 moveFocusOrClear 兜底，避免跳出弹窗落到遮罩后的父窗口；关闭时仅在显式提供 returnFocusRequester 时经它归还打开前节点（请求失败由 restoreFocusOrFallback 兜底），未提供时不调用父窗 moveFocus，保留父窗打开前焦点避免跳回顶部；标准 title 槽统一经 mergeDescendants + heading 语义包裹，调用方自有标题可复用 AppDialogTitle 或传入 title 槽，合并节点只声明一次 heading 不重复播报；保留全部原参数并以显式传参覆盖默认值，ui/ 下所有 AlertDialog 唯一入口；rememberFocusReturnOnDismiss 仅在显式请求失败时兜底，已观测目标以实际 hasFocus 判定，未观测外部目标以 focusRequester 请求是否抛出判定并重试一次，不覆盖调用方自身聚焦逻辑。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.DialogProperties
import com.liyifan.oneframe.ui.theme.appColors

/** 对话框打开后的初始焦点目标；[NONE] 保留自定义内容（如输入框）自己的焦点处理。 */
enum class AlertDialogInitialFocus {
    CONFIRM,
    DISMISS,
    NONE,
}

/**
 * 自定义内容对话框的标题统一入口：设置 titleLarge 样式并声明 heading 语义。
 * 与 [AppAlertDialog] 标准标题槽的合并 heading 语义同源，避免调用方重复声明。
 */
@Composable
fun AppDialogTitle(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    color: Color? = null,
) {
    Text(
        text = text,
        modifier = modifier.semantics { heading() },
        style = style,
        color = color ?: LocalContentColor.current,
    )
}

/**
 * 统一确认对话框包装：保留 Material3 AlertDialog 全部参数与默认外观，
 * 在 TV/键盘输入下把焦点确定性落到 [initialFocus] 指定按钮的焦点组，
 * 关闭时仅在提供 [returnFocusRequester] 时归还焦点，未提供时保留父窗口原有焦点。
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
    shape: Shape = MaterialTheme.shapes.extraLarge,
    containerColor: Color = appColors.surfaceElevated,
    iconContentColor: Color = appColors.textSecondary,
    titleContentColor: Color = appColors.textPrimary,
    textContentColor: Color = appColors.textSecondary,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties(),
    initialFocus: AlertDialogInitialFocus = AlertDialogInitialFocus.CONFIRM,
    returnFocusRequester: FocusRequester? = null,
) {
    val confirmFocusRequester = remember { FocusRequester() }
    val dismissFocusRequester = remember { FocusRequester() }
    val focusRequestEnabled = rememberTelevisionOrKeyboardInput()
    val parentFocusManager = LocalFocusManager.current
    val currentReturnFocusRequester by rememberUpdatedState(returnFocusRequester)
    val currentFocusRequestEnabled by rememberUpdatedState(focusRequestEnabled)
    var confirmButtonHasFocus by remember { mutableStateOf(false) }
    var dismissButtonHasFocus by remember { mutableStateOf(false) }
    val titleContent = title
    val renderedTitle: (@Composable () -> Unit)? = if (titleContent != null) {
        {
            Box(
                modifier = Modifier.semantics(mergeDescendants = true) { heading() },
            ) {
                titleContent()
            }
        }
    } else {
        null
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!currentFocusRequestEnabled) return@onDispose
            val focusManager = parentFocusManager
            if (currentReturnFocusRequester != null) {
                focusManager.restoreFocusOrFallback(currentReturnFocusRequester)
            }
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
                val focusManager = LocalFocusManager.current
                val dialogView = LocalView.current
                val dialogWindowFocused = LocalWindowInfo.current.isWindowFocused
                var initialFocusApplied by remember(initialFocus) { mutableStateOf(false) }
                LaunchedEffect(
                    initialFocus,
                    focusRequestEnabled,
                    dismissButton != null,
                    dialogWindowFocused,
                ) {
                    if (!focusRequestEnabled ||
                        initialFocus == AlertDialogInitialFocus.NONE ||
                        !dialogWindowFocused ||
                        initialFocusApplied
                    ) {
                        return@LaunchedEffect
                    }
                    initialFocusApplied = true
                    val preferred = if (
                        initialFocus == AlertDialogInitialFocus.DISMISS && dismissButton != null
                    ) {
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
                        runCatching { dialogView.requestFocusFromTouch() }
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
        title = renderedTitle,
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
    shape: Shape = MaterialTheme.shapes.extraLarge,
    containerColor: Color = appColors.surfaceElevated,
    contentColor: Color = appColors.textSecondary,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    initialFocusRequester: FocusRequester? = null,
    returnFocusRequester: FocusRequester? = null,
    content: @Composable () -> Unit,
) {
    val focusRequestEnabled = rememberTelevisionOrKeyboardInput()
    val parentFocusManager = LocalFocusManager.current
    val currentReturnFocusRequester by rememberUpdatedState(returnFocusRequester)
    val currentFocusRequestEnabled by rememberUpdatedState(focusRequestEnabled)
    var contentHasFocus by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (!currentFocusRequestEnabled) return@onDispose
            val focusManager = parentFocusManager
            if (currentReturnFocusRequester != null) {
                focusManager.restoreFocusOrFallback(currentReturnFocusRequester)
            }
        }
    }

    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        val dialogFocusManager = LocalFocusManager.current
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
                val dialogView = LocalView.current
                val dialogWindowFocused = LocalWindowInfo.current.isWindowFocused
                var initialFocusApplied by remember(initialFocusRequester) { mutableStateOf(false) }
                LaunchedEffect(initialFocusRequester, focusRequestEnabled, dialogWindowFocused) {
                    if (!focusRequestEnabled || !dialogWindowFocused || initialFocusApplied) {
                        return@LaunchedEffect
                    }
                    val requester = initialFocusRequester ?: return@LaunchedEffect
                    initialFocusApplied = true
                    contentHasFocus = false
                    val focused = requester.requestDialogInitialFocus(
                        dialogView = dialogView,
                        hasFocus = { contentHasFocus },
                    )
                    if (!focused) {
                        dialogFocusManager.moveFocusOrClear()
                    }
                }
                content()
            }
        }
    }
}

/**
 * 对话框初始焦点请求：等待一帧后请求目标焦点，失败时先对弹窗视图调用
 * requestFocusFromTouch 退出触摸模式（键盘/TV 输入下窗口仍可能处于触摸模式）再重试一次。
 */
private suspend fun FocusRequester.requestDialogInitialFocus(
    dialogView: View,
    hasFocus: () -> Boolean,
): Boolean {
    withFrameNanos { }
    runCatching { requestFocus() }
    withFrameNanos { }
    if (hasFocus()) return true
    runCatching { dialogView.requestFocusFromTouch() }
    withFrameNanos { }
    runCatching { requestFocus() }
    withFrameNanos { }
    return hasFocus()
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
