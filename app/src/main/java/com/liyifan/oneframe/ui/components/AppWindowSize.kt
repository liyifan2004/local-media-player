/*
[INPUT]: 依赖 android.content.Context、android.content.res.Configuration、Compose runtime（Composable、remember）、ui.platform.LocalConfiguration 与 domain（ScreenLayoutPolicy、ScreenWidthClass）
[OUTPUT]: 导出 AppWindowSize（widthDp/heightDp/widthClass/isLandscape/isPortrait/shorterSideDp）、纯规则 appWindowSize(widthDp, heightDp)、configurationWindowSize(configuration)、Context.appWindowSize()、rememberAppWindowSize() 与 rememberScreenWidthClass()
[POS]: ui/components 的窗口尺寸唯一读取入口。把 Configuration 的 screenWidthDp/screenHeightDp 收敛到本文件并按 ScreenLayoutPolicy 给出宽度分级、横竖屏与最短边，供设置页与播放器统一读取当前窗口（含分屏、自由窗口与折叠屏）；组合外读取走 Context.appWindowSize()，组合内读取走 rememberAppWindowSize()。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.ScreenWidthClass

data class AppWindowSize(
    val widthDp: Float,
    val heightDp: Float,
) {
    val widthClass: ScreenWidthClass
        get() = ScreenLayoutPolicy.widthClass(widthDp)

    val isLandscape: Boolean
        get() = ScreenLayoutPolicy.isLandscape(widthDp, heightDp)

    val isPortrait: Boolean
        get() = !isLandscape

    val shorterSideDp: Float
        get() = minOf(widthDp, heightDp)
}

internal fun appWindowSize(widthDp: Int, heightDp: Int): AppWindowSize =
    AppWindowSize(widthDp = widthDp.toFloat(), heightDp = heightDp.toFloat())

internal fun configurationWindowSize(configuration: Configuration): AppWindowSize =
    appWindowSize(
        widthDp = configuration.screenWidthDp,
        heightDp = configuration.screenHeightDp,
    )

internal fun Context.appWindowSize(): AppWindowSize =
    configurationWindowSize(resources.configuration)

@Composable
internal fun rememberAppWindowSize(): AppWindowSize {
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp
    val heightDp = configuration.screenHeightDp
    return remember(widthDp, heightDp) {
        appWindowSize(widthDp, heightDp)
    }
}

@Composable
internal fun rememberScreenWidthClass(): ScreenWidthClass =
    rememberAppWindowSize().widthClass
