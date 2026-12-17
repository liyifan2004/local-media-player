/*
[INPUT]: 依赖 android.content.Context、android.content.pm.PackageManager、android.content.res.Configuration、Compose foundation 布局无关焦点修饰（focusProperties、focusRequester、focusTarget）、runtime（Composable、LaunchedEffect、remember、withFrameNanos）、ui.focus.FocusRequester、ui.input.InputMode、ui.platform（LocalConfiguration、LocalContext、LocalInputModeManager）
[OUTPUT]: 导出 isTelevisionUi(context, configuration)、rememberTelevisionOrKeyboardInput()、rememberInitialScreenFocusRequester(isReady, key, enabled) 与 Modifier.initialFocusGroup(requester)
[POS]: ui/components 的输入设备判定与确定性初始焦点辅助。TV/非触控/键盘输入返回 true，触屏手机返回 false 不主动请求焦点；initialFocusGroup 把不可聚焦容器作为焦点组，请求焦点时落到组内首个可聚焦子项且不占用方向键遍历节点。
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager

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
