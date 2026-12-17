/*
[INPUT]: 依赖 Compose Material3（NavigationRail、NavigationRailItem、Icon、Text）、foundation 布局与滚动（Column、Modifier、verticalScroll、rememberScrollState）、ui.res.stringResource、R.string（home_title、home_search_media、history_title、home_favorites、home_settings）、ui.theme.appColors 与 ui.theme.AppIcons
[OUTPUT]: 导出 internal HomeNavigationRail 可组合函数
[POS]: ui/home 的展开宽度顶层导航栏。HomeScreen 在中等及以上宽度（≥600dp）于网格左侧展示，支持外部 modifier 控制上下安全区，镜像底部导航提供媒体库（当前页选中）/搜索/播放历史/收藏/设置目的地；手机宽度不显示，点击回调由 HomeScreen 透传。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.appColors

@Composable
internal fun HomeNavigationRail(
    onSearchClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = appColors.accent,
        selectedTextColor = appColors.accent,
        unselectedIconColor = appColors.textSecondary,
        unselectedTextColor = appColors.textSecondary,
        indicatorColor = appColors.accentContainer,
    )
    NavigationRail(
        modifier = modifier,
        containerColor = appColors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
        ) {
            NavigationRailItem(
                selected = true,
                onClick = {},
                icon = { Icon(AppIcons.FolderOpen, contentDescription = null) },
                label = { Text(stringResource(R.string.home_title)) },
                colors = itemColors,
            )
            NavigationRailItem(
                selected = false,
                onClick = onSearchClick,
                icon = { Icon(AppIcons.Search, contentDescription = null) },
                label = { Text(stringResource(R.string.home_search_media)) },
                colors = itemColors,
            )
            NavigationRailItem(
                selected = false,
                onClick = onHistoryClick,
                icon = { Icon(AppIcons.History, contentDescription = null) },
                label = { Text(stringResource(R.string.history_title)) },
                colors = itemColors,
            )
            NavigationRailItem(
                selected = false,
                onClick = onFavoritesClick,
                icon = { Icon(AppIcons.Star, contentDescription = null) },
                label = { Text(stringResource(R.string.home_favorites)) },
                colors = itemColors,
            )
            NavigationRailItem(
                selected = false,
                onClick = onSettingsClick,
                icon = { Icon(AppIcons.Settings, contentDescription = null) },
                label = { Text(stringResource(R.string.home_settings)) },
                colors = itemColors,
            )
        }
    }
}
