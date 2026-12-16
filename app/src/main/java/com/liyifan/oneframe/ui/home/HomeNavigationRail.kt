/*
[INPUT]: 依赖 Compose Material3（NavigationRail、NavigationRailItem、Icon、Text）、图标 Icons.Rounded（Search、History、Star、Settings、Add）、ui.res.stringResource、R.string（home_search_media、history_title、home_favorites、home_settings、home_import_folder）、ui.theme.appColors
[OUTPUT]: 导出 HomeNavigationRail 可组合函数
[POS]: ui/home 的展开宽度导航栏。HomeScreen 在 expanded 宽度（≥840dp）于网格左侧展示，提供搜索/播放历史/收藏/设置/导入快捷入口；手机宽度不显示，点击回调由 HomeScreen 透传。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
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
        NavigationRailItem(
            selected = false,
            onClick = onSearchClick,
            icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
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
            icon = { Icon(Icons.Rounded.History, contentDescription = null) },
            label = { Text(stringResource(R.string.history_title)) },
            colors = NavigationRailItemDefaults.colors(
                unselectedIconColor = appColors.textSecondary,
                unselectedTextColor = appColors.textSecondary,
            ),
        )
        NavigationRailItem(
            selected = false,
            onClick = onFavoritesClick,
            icon = { Icon(Icons.Rounded.Star, contentDescription = null) },
            label = { Text(stringResource(R.string.home_favorites)) },
            colors = NavigationRailItemDefaults.colors(
                unselectedIconColor = appColors.textSecondary,
                unselectedTextColor = appColors.textSecondary,
            ),
        )
        NavigationRailItem(
            selected = false,
            onClick = onSettingsClick,
            icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
            label = { Text(stringResource(R.string.home_settings)) },
            colors = NavigationRailItemDefaults.colors(
                unselectedIconColor = appColors.textSecondary,
                unselectedTextColor = appColors.textSecondary,
            ),
        )
        NavigationRailItem(
            selected = false,
            onClick = onImportClick,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            label = { Text(stringResource(R.string.home_import_folder)) },
            colors = NavigationRailItemDefaults.colors(
                unselectedIconColor = appColors.accent,
                unselectedTextColor = appColors.accent,
            ),
        )
    }
}
