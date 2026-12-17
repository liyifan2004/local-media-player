/*
[INPUT]: 依赖 Compose foundation.layout（WindowInsets、statusBarsIgnoringVisibility、navigationBarsIgnoringVisibility、displayCutout、safeDrawing、only、union、WindowInsetsSides）、Material3（MaterialTheme、TopAppBarDefaults）、ui.platform.LocalDensity、ui.unit.Dp 与同包 AppTopBarMetrics.computeAppTopBarExpandedHeight
[OUTPUT]: 导出 appTopSafeInsets() 顶部与横向安全区组合函数、appSheetWindowInsets() 仅底部安全区函数（供 ModalBottomSheet contentWindowInsets 使用，避免顶部状态栏空白带与横屏横向偏移）与 appTopBarHeight(hasSubtitle: Boolean = false) 顶栏内容高度偏移（与 AppTopBar 的 expandedHeight 经 computeAppTopBarExpandedHeight 同源计算，普通字号始终 TopAppBarExpandedHeight；大字号无副标题只预留两行标题，hasSubtitle=true 时才预留两行副标题）
[POS]: ui/components 的安全区唯一来源。AppTopBar 与播放器顶栏/常驻标题/提示条使用 appTopSafeInsets 避让状态栏、横向系统栏与挖孔；全局更新横幅用 appTopBarHeight(hasSubtitle = false) 计算顶栏下方偏移避免遮挡返回/搜索/导入（默认匹配大多数无副标题路由，带副标题页面可传 true）；首页网络媒体弹层、目录标签弹层与播放器弹层使用 appSheetWindowInsets 仅避让底部系统栏，顶部与横向由弹层自身布局承担。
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
 * 与 AppTopBar 的 expandedHeight 共用 computeAppTopBarExpandedHeight：普通字号取 TopAppBarExpandedHeight；
 * 大字号按标题两行加垂直内边距计算，仅在 [hasSubtitle] 为 true 时再预留两行副标题行高。
 * 多数路由顶栏无副标题，默认 [hasSubtitle] = false 避免横幅与顶栏之间出现大块空白。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun appTopBarHeight(hasSubtitle: Boolean = false): Dp {
    val density = LocalDensity.current
    val titleLineHeight = with(density) {
        MaterialTheme.typography.titleLarge.lineHeight.toDp()
    }
    val subtitleLineHeight = with(density) {
        MaterialTheme.typography.bodySmall.lineHeight.toDp()
    }
    return computeAppTopBarExpandedHeight(
        fontScale = density.fontScale,
        hasSubtitle = hasSubtitle,
        titleLineHeight = titleLineHeight,
        subtitleLineHeight = subtitleLineHeight,
        minHeight = TopAppBarDefaults.TopAppBarExpandedHeight,
    )
}
