/*
[INPUT]: 依赖 Compose Material3（Scaffold、SnackbarHost、SnackbarHostState）、foundation 布局、图标 Icons.Rounded.StarBorder、lifecycle-runtime-compose；依赖同包 FavoritesViewModel、FavoritesUiState、FavoritesFilterRow、FavoritesGroupList、FavoritesFilter.label；依赖 ui.components（AppTopBar、AppPrimaryButton、DelayedLoadingIndicator、EmptyState）、ui.theme、domain.FavoritesFilter
[OUTPUT]: 导出 FavoritesRoute 可组合函数（内部含 FavoritesScreen）
[POS]: ui/favorites 的收藏聚合页入口与骨架。FavoritesRoute 收集状态并把操作消息交给 Snackbar；FavoritesScreen 组装统一顶栏、筛选芯片行、加载态、无收藏空态、筛选无结果空态与按位置分组的收藏列表。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FavoritesFilter
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun FavoritesRoute(
    viewModel: FavoritesViewModel,
    onBack: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onBrowseLibrary: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val message = (uiState as? FavoritesUiState.Ready)?.message
    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.consumeMessage()
    }

    FavoritesScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onPlayItem = onPlayItem,
        onBrowseLibrary = onBrowseLibrary,
        onFilterSelect = viewModel::setFilter,
        onRemoveFavorite = viewModel::removeFavorite,
    )
}

@Composable
private fun FavoritesScreen(
    uiState: FavoritesUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onBrowseLibrary: () -> Unit,
    onFilterSelect: (FavoritesFilter) -> Unit,
    onRemoveFavorite: (MediaItemEntity) -> Unit,
) {
    Scaffold(
        modifier = Modifier.semantics { paneTitle = "我的收藏" },
        containerColor = appColors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = "我的收藏",
                onBack = onBack,
            )
        },
    ) { padding ->
        when (val state = uiState) {
            FavoritesUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                DelayedLoadingIndicator()
            }

            is FavoritesUiState.Ready -> if (state.stats.totalCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.StarBorder,
                        title = "还没有收藏",
                        description = "在目录或播放历史里点亮星标的视频和音频会集中显示在这里。",
                        action = {
                            AppPrimaryButton(
                                text = "返回媒体库",
                                onClick = onBrowseLibrary,
                            )
                        },
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    FavoritesFilterRow(
                        selected = state.filter,
                        stats = state.stats,
                        onSelect = onFilterSelect,
                        modifier = Modifier.padding(
                            start = AppSpacing.screenHorizontal,
                            end = AppSpacing.screenHorizontal,
                            top = AppSpacing.screenTop,
                            bottom = Spacing.s8,
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        if (state.groups.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                EmptyState(
                                    icon = Icons.Rounded.StarBorder,
                                    title = "当前筛选下没有收藏",
                                    description = "没有符合「${state.filter.label}」的收藏。",
                                    action = {
                                        AppPrimaryButton(
                                            text = "查看全部",
                                            onClick = { onFilterSelect(FavoritesFilter.ALL) },
                                        )
                                    },
                                )
                            }
                        } else {
                            FavoritesGroupList(
                                groups = state.groups,
                                onPlayItem = onPlayItem,
                                onRemoveFavorite = onRemoveFavorite,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}
