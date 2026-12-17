/*
[INPUT]: 依赖 Compose foundation.layout（WindowInsets、statusBarsIgnoringVisibility、navigationBarsIgnoringVisibility、displayCutout、safeDrawing、only、union、WindowInsetsSides）与 runtime Composable
[OUTPUT]: 导出 appTopSafeInsets() 顶部与横向安全区组合函数，以及 appSheetWindowInsets() 仅底部安全区函数（供 ModalBottomSheet contentWindowInsets 使用，避免顶部状态栏空白带与横屏横向偏移）
[POS]: ui/components 的安全区唯一来源。AppTopBar 与播放器顶栏/常驻标题/提示条使用 appTopSafeInsets 避让状态栏、横向系统栏与挖孔；首页网络媒体弹层、目录标签弹层与播放器弹层使用 appSheetWindowInsets 仅避让底部系统栏，顶部与横向由弹层自身布局承担。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun appTopSafeInsets(): WindowInsets =
    WindowInsets.statusBarsIgnoringVisibility
        .union(WindowInsets.navigationBarsIgnoringVisibility)
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun appSheetWindowInsets(): WindowInsets =
    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
