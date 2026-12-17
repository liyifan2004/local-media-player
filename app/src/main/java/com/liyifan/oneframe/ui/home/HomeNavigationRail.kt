/*
[INPUT]: 依赖 Compose Material3（NavigationRail、NavigationRailItem、Icon、Text）、foundation 布局与滚动（Column、Modifier、verticalScroll、rememberScrollState）、ui.res.stringResource、R.string（home_search_media、history_title、home_favorites、home_settings、home_import_folder）、ui.theme.appColors 与 AppIcons
[OUTPUT]: 导出 HomeNavigationRail 可组合函数
[POS]: ui/home 的展开宽度导航栏。HomeScreen 在 expanded 宽度（≥840dp）于网格左侧展示，提供搜索/播放历史/收藏/设置/导入快捷入口；手机宽度不显示，点击回调由 HomeScreen 透传。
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
    onImportClick: () -> Unit,
) {
    NavigationRail(containerColor = appColors.surface) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
        ) {
        NavigationRailItem(
            selected = false,
            onClick = onSearchClick,
            icon = { Icon(AppIcons.Search, contentDescription = null) },
            label = { Text(stringResource(R.string.home_search_media)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = appColors.accent,
                selectedTextColor = appColors.accent,
                unselectedIconColor = appColors.textSecondary,
                unselectedTextColor = appColors.textSecondary,
                indicatorColor = appColors.accentContainer,
            ),
        )
        NavigationRailItem(
            selected = false,
            onClick = onHistoryClick,
            icon = { Icon(AppIcons.History, contentDescription = null) },
            label = { Text(stringResource(R.string.history_title)) },
            colors = NavigationRailItemDefaults.colors(
                unselectedIconColor = appColors.textSecondary,
                unselectedTextColor = appColors.textSecondary,
            ),
        )
        NavigationRailItem(
            selected = false,
            onClick = onFavoritesClick,
            icon = { Icon(AppIcons.Star, contentDescription = null) },
            label = { Text(stringResource(R.string.home_favorites)) },
            colors = NavigationRailItemDefaults.colors(
                unselectedIconColor = appColors.textSecondary,
                unselectedTextColor = appColors.textSecondary,
            ),
        )
        NavigationRailItem(
            selected = false,
            onClick = onSettingsClick,
            icon = { Icon(AppIcons.Settings, contentDescription = null) },
            label = { Text(stringResource(R.string.home_settings)) },
            colors = NavigationRailItemDefaults.colors(
                unselectedIconColor = appColors.textSecondary,
                unselectedTextColor = appColors.textSecondary,
            ),
        )
        NavigationRailItem(
            selected = false,
            onClick = onImportClick,
            icon = { Icon(AppIcons.Add, contentDescription = null) },
            label = { Text(stringResource(R.string.home_import_folder)) },
            colors = NavigationRailItemDefaults.colors(
                unselectedIconColor = appColors.textSecondary,
                unselectedTextColor = appColors.textSecondary,
            ),
        )
        }
    }
}
