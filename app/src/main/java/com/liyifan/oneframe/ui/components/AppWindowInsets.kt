/*
[INPUT]: 依赖 Compose foundation.layout（WindowInsets、statusBarsIgnoringVisibility、navigationBarsIgnoringVisibility、displayCutout、only、union、WindowInsetsSides）与 runtime Composable
[OUTPUT]: 导出 appTopSafeInsets() 顶部与横向安全区组合函数，以及 appSheetWindowInsets() 底部弹层顶部/横向安全区加底部安全区组合函数
[POS]: ui/components 的顶部安全区唯一来源。AppTopBar 与播放器顶栏/常驻标题/提示条统一使用，保证系统栏隐藏、恢复或转场期间顶部元素始终不顶到状态栏与挖孔。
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
    appTopSafeInsets().union(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
