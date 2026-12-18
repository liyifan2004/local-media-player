/*
[INPUT]: 依赖 androidx.window.layout（WindowInfoTracker、WindowLayoutInfo、DisplayFeature、FoldingFeature）、Compose runtime（Composable、getValue、remember）、ui.platform（LocalContext、LocalDensity）、ui.components.rememberAppWindowSize、ui.unit（Dp、dp）、lifecycle-runtime-compose.collectAsStateWithLifecycle、domain（FoldDisplayFeature/FoldDisplayOrientation/FoldDisplayState/FoldablePosturePolicy）、ui.findActivity、ui.theme.Spacing 与 kotlinx.coroutines.flow（flowOf、map）
[OUTPUT]: 导出 internal PlayerFoldPosture（isTabletop、hingeTop、hingeBottom、topPaneHeight、bottomPaneHeight）与 rememberPlayerFoldPosture() 组合函数
[POS]: ui/player 的窗口折叠姿态读取层。窗口高度经 rememberAppWindowSize 读取（AppWindowSize.kt）。经 WindowInfoTracker 收集当前 Activity 的 WindowLayoutInfo，将 FoldingFeature 映射为 domain 折叠特征并交 FoldablePosturePolicy 判定；仅 HALF_OPENED 且水平铰链（tabletop）时返回上下分区与铰链带尺寸，无 Activity、非折叠屏、平坦态与竖直铰链返回默认 non-tabletop 状态供播放页与音频页保持既有布局。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.DisplayFeature
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.liyifan.oneframe.domain.FoldDisplayFeature
import com.liyifan.oneframe.domain.FoldDisplayOrientation
import com.liyifan.oneframe.domain.FoldDisplayState
import com.liyifan.oneframe.domain.FoldablePosturePolicy
import com.liyifan.oneframe.ui.components.rememberAppWindowSize
import com.liyifan.oneframe.ui.findActivity
import com.liyifan.oneframe.ui.theme.Spacing
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal data class PlayerFoldPosture(
    val isTabletop: Boolean = false,
    val hingeTop: Dp = Spacing.none,
    val hingeBottom: Dp = Spacing.none,
    val topPaneHeight: Dp = Spacing.none,
    val bottomPaneHeight: Dp = Spacing.none,
)

@Composable
internal fun rememberPlayerFoldPosture(): PlayerFoldPosture {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val windowSize = rememberAppWindowSize()
    val density = LocalDensity.current
    val windowHeightPx = with(density) {
        windowSize.heightDp.dp.roundToPx().coerceAtLeast(0)
    }
    val featuresFlow = remember(context, activity) {
        if (activity == null) {
            flowOf<List<FoldDisplayFeature>>(emptyList())
        } else {
            WindowInfoTracker.getOrCreate(context)
                .windowLayoutInfo(activity)
                .map { info -> info.displayFeatures.toFoldDisplayFeatures() }
        }
    }
    val features by featuresFlow.collectAsStateWithLifecycle(
        initialValue = emptyList<FoldDisplayFeature>(),
    )
    val partition = remember(features, windowHeightPx) {
        FoldablePosturePolicy.resolveTabletopPartition(features, windowHeightPx)
    }
    return remember(partition, density) {
        if (!partition.avoidHinge) {
            PlayerFoldPosture()
        } else {
            with(density) {
                PlayerFoldPosture(
                    isTabletop = true,
                    hingeTop = partition.hingeTopPx.toDp(),
                    hingeBottom = partition.hingeBottomPx.toDp(),
                    topPaneHeight = partition.topPaneHeightPx.toDp(),
                    bottomPaneHeight = partition.bottomPaneHeightPx.toDp(),
                )
            }
        }
    }
}

private fun List<DisplayFeature>.toFoldDisplayFeatures(): List<FoldDisplayFeature> =
    filterIsInstance<FoldingFeature>().map { feature ->
        FoldDisplayFeature(
            state = if (feature.state == FoldingFeature.State.HALF_OPENED) {
                FoldDisplayState.HALF_OPENED
            } else {
                FoldDisplayState.FLAT
            },
            orientation = if (feature.orientation == FoldingFeature.Orientation.HORIZONTAL) {
                FoldDisplayOrientation.HORIZONTAL
            } else {
                FoldDisplayOrientation.VERTICAL
            },
            boundsStartPx = feature.bounds.top,
            boundsEndPx = feature.bounds.bottom,
        )
    }
