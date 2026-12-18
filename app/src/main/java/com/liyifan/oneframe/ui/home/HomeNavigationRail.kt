/*
[INPUT]: 依赖 Compose Material3（NavigationRail、NavigationRailItem、Icon、MaterialTheme、Text）、foundation 布局与滚动（Column、Modifier、size、verticalScroll、rememberScrollState）、ui.platform.LocalDensity、ui.res.stringResource、domain.FontScaleOption、R.string（home_nav_library、home_nav_search、home_nav_history、home_nav_favorites、home_nav_settings）、ui.theme（appColors、AppIcons、AppIconSize）与 ui.components.appFocusRing
[OUTPUT]: 导出 internal HomeNavigationRail 可组合函数与 internal 纯规则 shouldWrapNavigationLabel、navigationLabelMaxLines、navigationLabelSoftWrap（字体倍率 ≥ FontScaleOption.XLARGE.scale 即 1.3× 时标签允许两行，常规字号单行不换行）
[POS]: ui/home 的展开宽度顶层导航栏。HomeScreen 在中等及以上宽度（≥600dp）于网格左侧展示，支持外部 modifier 控制上下与起始安全区，NavigationRail 内部 windowInsets 归零避免与外部安全区重复叠加，以 home_nav_* 短标签（labelSmall，常规单行不换行、≥1.3× 字体倍率允许两行省略）与 AppIconSize.s22 图标镜像底部导航提供媒体库（当前页选中）/搜索/历史/收藏/设置目的地；选中项与底部导航一致使用 accent 指示器、onAccent 图标、textPrimary 文字，未选图标与文字取 textSecondary；标签换行阈值纯规则由 HomeScreen 底部导航共用；手机宽度不显示，点击回调由 HomeScreen 透传；各导航项共享 MutableInteractionSource 经 appFocusRing 绘制焦点环。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.domain.FontScaleOption
import com.liyifan.oneframe.ui.components.appFocusRing
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.appColors

/** 字体倍率 ≥ FontScaleOption.XLARGE.scale（1.3×）时导航标签允许两行，避免 200% 字号裁切。 */
internal fun shouldWrapNavigationLabel(fontScale: Float): Boolean =
    fontScale >= FontScaleOption.XLARGE.scale

/** 导航标签最大行数：常规字号单行，大字号两行。 */
internal fun navigationLabelMaxLines(fontScale: Float): Int =
    if (shouldWrapNavigationLabel(fontScale)) 2 else 1

/** 导航标签是否允许软换行：仅大字号允许。 */
internal fun navigationLabelSoftWrap(fontScale: Float): Boolean =
    shouldWrapNavigationLabel(fontScale)

@Composable
internal fun HomeNavigationRail(
    onSearchClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = appColors.onAccent,
        selectedTextColor = appColors.textPrimary,
        unselectedIconColor = appColors.textSecondary,
        unselectedTextColor = appColors.textSecondary,
        indicatorColor = appColors.accent,
    )
    NavigationRail(
        modifier = modifier,
        containerColor = appColors.surface,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        val libraryInteractionSource = remember { MutableInteractionSource() }
        val searchInteractionSource = remember { MutableInteractionSource() }
        val historyInteractionSource = remember { MutableInteractionSource() }
        val favoritesInteractionSource = remember { MutableInteractionSource() }
        val settingsInteractionSource = remember { MutableInteractionSource() }
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
        ) {
            NavigationRailItem(
                selected = true,
                onClick = {},
                icon = {
                    Icon(
                        imageVector = AppIcons.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(AppIconSize.s22),
                    )
                },
                label = { RailLabel(stringResource(R.string.home_nav_library)) },
                colors = itemColors,
                modifier = Modifier.appFocusRing(interactionSource = libraryInteractionSource),
                interactionSource = libraryInteractionSource,
            )
            NavigationRailItem(
                selected = false,
                onClick = onSearchClick,
                icon = {
                    Icon(
                        imageVector = AppIcons.Search,
                        contentDescription = null,
                        modifier = Modifier.size(AppIconSize.s22),
                    )
                },
                label = { RailLabel(stringResource(R.string.home_nav_search)) },
                colors = itemColors,
                modifier = Modifier.appFocusRing(interactionSource = searchInteractionSource),
                interactionSource = searchInteractionSource,
            )
            NavigationRailItem(
                selected = false,
                onClick = onHistoryClick,
                icon = {
                    Icon(
                        imageVector = AppIcons.History,
                        contentDescription = null,
                        modifier = Modifier.size(AppIconSize.s22),
                    )
                },
                label = { RailLabel(stringResource(R.string.home_nav_history)) },
                colors = itemColors,
                modifier = Modifier.appFocusRing(interactionSource = historyInteractionSource),
                interactionSource = historyInteractionSource,
            )
            NavigationRailItem(
                selected = false,
                onClick = onFavoritesClick,
                icon = {
                    Icon(
                        imageVector = AppIcons.Star,
                        contentDescription = null,
                        modifier = Modifier.size(AppIconSize.s22),
                    )
                },
                label = { RailLabel(stringResource(R.string.home_nav_favorites)) },
                colors = itemColors,
                modifier = Modifier.appFocusRing(interactionSource = favoritesInteractionSource),
                interactionSource = favoritesInteractionSource,
            )
            NavigationRailItem(
                selected = false,
                onClick = onSettingsClick,
                icon = {
                    Icon(
                        imageVector = AppIcons.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(AppIconSize.s22),
                    )
                },
                label = { RailLabel(stringResource(R.string.home_nav_settings)) },
                colors = itemColors,
                modifier = Modifier.appFocusRing(interactionSource = settingsInteractionSource),
                interactionSource = settingsInteractionSource,
            )
        }
    }
}

@Composable
private fun RailLabel(text: String) {
    val fontScale = LocalDensity.current.fontScale
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        maxLines = navigationLabelMaxLines(fontScale),
        softWrap = navigationLabelSoftWrap(fontScale),
        overflow = TextOverflow.Ellipsis,
    )
}
