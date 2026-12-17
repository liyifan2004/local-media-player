/*
[INPUT]: 依赖 Compose foundation.layout（WindowInsets、statusBarsIgnoringVisibility、navigationBarsIgnoringVisibility、displayCutout、safeDrawing、only、union、WindowInsetsSides）、Material3（MaterialTheme、TopAppBarDefaults）、ui.platform.LocalDensity、ui.unit.Dp 与同包 shouldWrapAppTopBarText、ui.theme.Spacing
[OUTPUT]: 导出 appTopSafeInsets() 顶部与横向安全区组合函数、appSheetWindowInsets() 仅底部安全区函数（供 ModalBottomSheet contentWindowInsets 使用，避免顶部状态栏空白带与横屏横向偏移）与 appTopBarHeight() 顶栏内容高度偏移（与 AppTopBar 一致，普通字号 64dp、大字号按两行标题与副标题行高加内边距预留）
[POS]: ui/components 的安全区唯一来源。AppTopBar 与播放器顶栏/常驻标题/提示条使用 appTopSafeInsets 避让状态栏、横向系统栏与挖孔；全局更新横幅用 appTopBarHeight 计算顶栏下方偏移避免遮挡返回/搜索/导入；首页网络媒体弹层、目录标签弹层与播放器弹层使用 appSheetWindowInsets 仅避让底部系统栏，顶部与横向由弹层自身布局承担。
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.Spacing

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

/**
 * 全局横幅在顶栏下方定位所需的顶栏内容高度（不含状态栏安全区，由 appTopSafeInsets 另行避让）。
 * 普通字号与 AppTopBar 一致取 TopAppBarExpandedHeight；大字号按标题两行与副标题两行行高加间距预留，
 * 与 AppTopBar 的 expandedHeight 计算同源，确保横幅不遮挡顶栏标题与操作按钮。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun appTopBarHeight(): Dp {
    val density = LocalDensity.current
    if (!shouldWrapAppTopBarText(density.fontScale)) {
        return TopAppBarDefaults.TopAppBarExpandedHeight
    }
    val titleLineHeight = MaterialTheme.typography.titleLarge.lineHeight
    val subtitleLineHeight = MaterialTheme.typography.bodySmall.lineHeight
    return with(density) {
        val twoTitleLines = titleLineHeight.toDp() + titleLineHeight.toDp()
        val twoSubtitleLines = subtitleLineHeight.toDp() + subtitleLineHeight.toDp()
        (twoTitleLines + twoSubtitleLines + Spacing.s16).coerceAtLeast(
            TopAppBarDefaults.TopAppBarExpandedHeight,
        )
    }
}
