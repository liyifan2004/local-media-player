/*
[INPUT]: 依赖 Compose runtime（Composable/SideEffect/Stable/getValue/mutableStateOf/remember/setValue）、ui.unit.Density、ui.theme（AppPlayerLayout/Spacing）与同包 PlayerFoldLayout、TabletopCenterControlsPlacement、BottomControlsHeightHolder、resolveTabletopCenterControlsPlacement
[OUTPUT]: 导出 internal PlayerTabletopControlsState 状态持有者与 rememberPlayerTabletopControlsState 组合函数
[POS]: ui/player 的 tabletop 中心控制组放置状态层：按折叠姿态、实测底栏高度与紧凑主播放键高度解析放置结果，维护中心控制组可见与紧凑状态并供视频底栏层回写放置结果，由 PlayerScreenLayout 组合。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Density
import com.liyifan.oneframe.ui.theme.AppPlayerLayout
import com.liyifan.oneframe.ui.theme.Spacing

@Stable
internal class PlayerTabletopControlsState(
    val tabletopControlsPlacement: (Float) -> TabletopCenterControlsPlacement,
    val tabletopCenterControlsFit: Boolean,
    val tabletopCenterControlsCompact: Boolean,
    val onTabletopPlacement: (TabletopCenterControlsPlacement) -> Unit,
)

@Composable
internal fun rememberPlayerTabletopControlsState(
    foldPosture: PlayerFoldPosture,
    screenDensity: Density,
    bottomControlsHeight: BottomControlsHeightHolder,
): PlayerTabletopControlsState {
    var tabletopCenterControlsFit by remember { mutableStateOf(true) }
    var tabletopCenterControlsCompact by remember { mutableStateOf(false) }
    val tabletopControlsPlacement: (Float) -> TabletopCenterControlsPlacement = { measuredBottomBarHeightDp ->
        resolveTabletopCenterControlsPlacement(
            bottomPaneHeightDp = foldPosture.bottomPaneHeight.value,
            measuredBottomBarHeightDp = measuredBottomBarHeightDp,
            fallbackBottomBarHeightDp = AppPlayerLayout.bottomReserved.value,
            controlsHeightDp = AppPlayerLayout.primaryButtonSize.value,
            minGapDp = Spacing.s8.value,
            compactControlsHeightDp = AppPlayerLayout.compactCenterPrimaryButtonSize.value,
        )
    }
    val applyPlacement: (TabletopCenterControlsPlacement) -> Unit = { placement ->
        if (tabletopCenterControlsFit != placement.visible) {
            tabletopCenterControlsFit = placement.visible
        }
        if (tabletopCenterControlsCompact != placement.compact) {
            tabletopCenterControlsCompact = placement.compact
        }
    }
    SideEffect {
        val placement = if (!foldPosture.isTabletop || bottomControlsHeight.heightPx <= 0) {
            null
        } else {
            val density = screenDensity.density
            val measuredHeightDp = if (density > 0f) bottomControlsHeight.heightPx / density else 0f
            tabletopControlsPlacement(measuredHeightDp)
        }
        val fit = placement?.visible ?: true
        val compact = placement?.compact ?: false
        if (tabletopCenterControlsFit != fit) {
            tabletopCenterControlsFit = fit
        }
        if (tabletopCenterControlsCompact != compact) {
            tabletopCenterControlsCompact = compact
        }
    }
    return PlayerTabletopControlsState(
        tabletopControlsPlacement = tabletopControlsPlacement,
        tabletopCenterControlsFit = tabletopCenterControlsFit,
        tabletopCenterControlsCompact = tabletopCenterControlsCompact,
        onTabletopPlacement = applyPlacement,
    )
}
