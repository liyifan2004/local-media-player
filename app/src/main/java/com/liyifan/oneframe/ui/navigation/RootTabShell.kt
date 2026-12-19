/*
[INPUT]: 依赖 ui.theme 的 appColors、AppIcons、AppIconSize、AppSize、AppComponentTokens、Spacing、rememberAppFocusIndicationForShape、tvFocusScale；依赖 ui.components 的 interactivePointerIcon、rememberAppWindowSize；依赖 domain 的 ScreenWidthClass 与 FontScaleOption；依赖 R.string 的 home_nav_* 文案
[OUTPUT]: 导出 RootTab 枚举（route、labelRes、icon）与 RootTabShell 组件（页签根页面共用的常驻底栏或侧栏骨架）
[POS]: ui/navigation 的一级页签骨架。四个页签根页面（媒体库、历史、收藏、设置）共用同一套导航条，下钻页面不使用，保证导航条在页签之间常驻、形态一致
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
*/

package com.liyifan.oneframe.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.FontScaleOption
import com.liyifan.oneframe.domain.ScreenWidthClass
import com.liyifan.oneframe.ui.components.interactivePointerIcon
import com.liyifan.oneframe.ui.components.rememberAppWindowSize
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppSize
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tvFocusScale

/** 一级页签。四个页签根页面共用导航条，页签之间切换不产生返回键。 */
enum class RootTab(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    LIBRARY(Routes.HOME, R.string.home_nav_library, AppIcons.FolderOpen),
    HISTORY(Routes.HISTORY, R.string.home_nav_history, AppIcons.History),
    FAVORITES(Routes.FAVORITES, R.string.home_nav_favorites, AppIcons.Star),
    SETTINGS(Routes.SETTINGS, R.string.home_nav_settings, AppIcons.Settings),
}

/**
 * 页签根页面骨架：紧凑宽度在底部常驻页签栏，中等及以上宽度在起始侧常驻页签侧栏。
 * 骨架消费底部与起始侧安全区，页面自身的 Scaffold 不再重复叠加这两侧内边距。
 */
@Composable
fun RootTabShell(
    currentTab: RootTab,
    onTabSelected: (RootTab) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val expanded = rememberAppWindowSize().widthClass != ScreenWidthClass.COMPACT
    if (expanded) {
        Row(modifier = modifier.fillMaxSize()) {
            RootTabRail(
                currentTab = currentTab,
                onTabSelected = onTabSelected,
                modifier = Modifier.windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical),
                ),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)),
            ) {
                content()
            }
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .consumeWindowInsets(WindowInsets.navigationBars),
            ) {
                content()
            }
            RootTabBar(currentTab = currentTab, onTabSelected = onTabSelected)
        }
    }
}

@Composable
private fun RootTabBar(
    currentTab: RootTab,
    onTabSelected: (RootTab) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(appColors.surface)
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
    ) {
        HorizontalDivider(
            thickness = AppComponentTokens.CardBorderWidth,
            color = appColors.borderSubtle,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppSize.NavigationBarMinHeight)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RootTab.entries.forEach { tab ->
                RootTabItem(
                    selected = tab == currentTab,
                    onClick = { onTabSelected(tab) },
                    icon = tab.icon,
                    label = stringResource(tab.labelRes),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun RootTabRail(
    currentTab: RootTab,
    onTabSelected: (RootTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(AppSize.NavigationRailWidth)
            .fillMaxHeight()
            .background(appColors.surface)
            .verticalScroll(rememberScrollState())
            .selectableGroup(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RootTab.entries.forEach { tab ->
            RootTabItem(
                selected = tab == currentTab,
                onClick = { onTabSelected(tab) },
                icon = tab.icon,
                label = stringResource(tab.labelRes),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** 页签项：选中态只靠颜色层级表达（一级文字对三级文字），不画胶囊底色。 */
@Composable
private fun RootTabItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = MaterialTheme.shapes.small,
        drawPressOverlay = true,
    )
    val focusScale = Modifier.tvFocusScale(interactionSource)
    val fontScale = LocalDensity.current.fontScale
    val wrapLabel = fontScale >= FontScaleOption.XLARGE.scale
    Column(
        modifier = modifier
            .heightIn(min = AppSize.NavigationRailItemMinHeight)
            .widthIn(min = AppComponentTokens.TouchTarget)
            .then(focusScale)
            .interactivePointerIcon()
            .clip(MaterialTheme.shapes.small)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = focusIndication,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = Spacing.s8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) appColors.textPrimary else appColors.textTertiary,
            modifier = Modifier.size(AppIconSize.s24),
        )
        Spacer(Modifier.height(Spacing.s4))
        Text(
            text = label,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.s4),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) appColors.textPrimary else appColors.textTertiary,
            maxLines = if (wrapLabel) 2 else 1,
            softWrap = wrapLabel,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
