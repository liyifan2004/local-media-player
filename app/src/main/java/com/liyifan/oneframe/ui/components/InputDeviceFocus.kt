/*
[INPUT]: 依赖 android.content.Context、android.content.pm.PackageManager、android.content.res.Configuration、Compose foundation 布局无关焦点修饰（focusProperties、focusRequester、focusTarget）、runtime（Composable、LaunchedEffect、remember、withFrameNanos）、ui（Dp、focus.FocusManager、focus.FocusRequester、input.InputMode、input.key（Key、KeyEventType、key、onPreviewKeyEvent、type）、platform（LocalConfiguration、LocalContext、LocalInputModeManager、SoftwareKeyboardController））
[OUTPUT]: 导出 isTelevisionUi(context, configuration)、rememberTelevisionDevice()、rememberTelevisionOrKeyboardInput()、TelevisionOverscanHorizontal/Vertical、rememberTelevisionOverscanHorizontal()/rememberTelevisionOverscanVertical()、rememberInitialScreenFocusRequester(isReady, key, enabled)、Modifier.initialFocusGroup(requester) 与 Modifier.releaseFocusOnBack(enabled, focusManager, keyboardController, onFocusReleased)
[POS]: ui/components 的输入设备判定、TV 过扫描边距与焦点交互辅助。TV/非触控/键盘输入返回 true，触屏手机返回 false 不主动请求焦点；TV 过扫描引用 Spacing.s32 横向 / Spacing.s24 纵向，手机返回 Spacing.none；releaseFocusOnBack 在 TV/键盘输入下先消费 Back/Escape 释放输入焦点与软键盘，避免直接退出页面；initialFocusGroup 把不可聚焦容器作为焦点组。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.Spacing

/** 统一 TV 设备判定：TV UI 模式、Leanback 特性、无触控屏或缺少触控特性任一命中。 */
fun isTelevisionUi(
    context: Context,
    configuration: Configuration = context.resources.configuration,
): Boolean {
    val uiMode = configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
    if (uiMode == Configuration.UI_MODE_TYPE_TELEVISION) return true
    val packageManager = context.packageManager
    if (packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) return true
    return configuration.touchscreen == Configuration.TOUCHSCREEN_NOTOUCH ||
        !packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
}

/** TV 过扫描安全横向内边距（32dp）。 */
val TelevisionOverscanHorizontal: Dp = Spacing.s32

/** TV 过扫描安全纵向内边距（24dp）。 */
val TelevisionOverscanVertical: Dp = Spacing.s24

/** 仅 TV 设备（含非触控与 Leanback）返回 true；带外接键盘的手机不命中。 */
@Composable
fun rememberTelevisionDevice(): Boolean {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration) {
        isTelevisionUi(context, configuration)
    }
}

/** 组合内统一的 TV/非触控/键盘输入判定；触屏手机返回 false。 */
@Composable
fun rememberTelevisionOrKeyboardInput(): Boolean {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val inputMode = LocalInputModeManager.current.inputMode
    return remember(context, configuration, inputMode) {
        isTelevisionUi(context, configuration) || inputMode == InputMode.Keyboard
    }
}

/** TV 过扫描横向边距；手机返回 0dp。 */
@Composable
fun rememberTelevisionOverscanHorizontal(): Dp =
    if (rememberTelevisionDevice()) TelevisionOverscanHorizontal else Spacing.none

/** TV 过扫描纵向边距；手机返回 0dp。 */
@Composable
fun rememberTelevisionOverscanVertical(): Dp =
    if (rememberTelevisionDevice()) TelevisionOverscanVertical else Spacing.none

/**
 * 在 TV/键盘输入下拦截 Back/Escape：KeyDown 先消费，KeyUp 释放输入焦点与软键盘并消费，
 * 让外层返回键处理只在下一次按键时触发。触屏手机 [enabled] 为 false 时完全透传。
 */
fun Modifier.releaseFocusOnBack(
    enabled: Boolean,
    focusManager: FocusManager,
    keyboardController: SoftwareKeyboardController?,
    onFocusReleased: (() -> Unit)? = null,
): Modifier {
    if (!enabled) return this
    return onPreviewKeyEvent { event ->
        if (event.key == Key.Back || event.key == Key.Escape) {
            if (event.type == KeyEventType.KeyUp) {
                focusManager.clearFocus()
                keyboardController?.hide()
                onFocusReleased?.invoke()
            }
            true
        } else {
            false
        }
    }
}

/**
 * 在 TV/键盘输入下等待页面就绪并在下一帧请求一次焦点；触屏手机不请求。
 * [key] 变化（如空态/内容态或页面切换）时重新触发，同一状态不重复抢焦点。
 */
@Composable
fun rememberInitialScreenFocusRequester(
    isReady: Boolean,
    key: Any? = Unit,
    enabled: Boolean = rememberTelevisionOrKeyboardInput(),
): FocusRequester {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(enabled, isReady, key) {
        if (!enabled || !isReady) return@LaunchedEffect
        withFrameNanos { }
        if (runCatching { focusRequester.requestFocus() }.isFailure) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
    }
    return focusRequester
}

/**
 * 将不可聚焦容器声明为焦点组：requestFocus 会落到组内首个可聚焦子项，
 * 容器本身不参与方向键遍历，也不显示额外焦点节点。
 */
fun Modifier.initialFocusGroup(requester: FocusRequester): Modifier =
    this
        .focusRequester(requester)
        .focusProperties { canFocus = false }
        .focusTarget()
