/*
[INPUT]: 依赖 Compose Material3（含 AlertDialog、SnackbarHost）、foundation、图标（含 Close/Search/Refresh/SearchOff）、lifecycle-runtime-compose；依赖同包 SearchViewModel、SearchUiState、SearchPhase、SearchResultItem、SearchResultList、FilterChips、SearchSortMenu、MediaSearchFilter.label；依赖 ui.components（AppTopBar、AppPrimaryButton、AppSecondaryButton、DelayedLoadingIndicator、EmptyState）、ui.theme、data.MediaItemEntity、domain（MediaSearchFilter、MediaSearchPolicy、MediaSortField、SortDirection）
[OUTPUT]: 导出 SearchRoute 可组合函数（内部含 SearchScreen、SearchInput、RecentSearches、清空历史确认 AlertDialog、EmptySearchResults 与 StateMessage）
[POS]: ui/search 的搜索页。AppTopBar（标题「搜索」、返回与查询非空时的排序菜单 SearchSortMenu）下方为自动聚焦搜索输入框（清除按钮与 IME 搜索动作），200ms 防抖后展示结果；空查询且历史非空时显示「最近搜索」列表（点击立即搜索、单条删除、底部清空确认）；结果上方 FilterChips 横向筛选行（全部/视频/音频/未看完/仅收藏与标签下拉），结果列表交由 SearchResultList 按当前查询词高亮命中片段；空查询、加载、无结果、筛选无结果（展示当前生效筛选并一键清除筛选）与错误均给出明确状态与救援动作；收藏写库失败通过 Snackbar 提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.MediaSearchFilter
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun SearchRoute(
    viewModel: SearchViewModel,
    onBack: () -> Unit,
    onPlayItem: (Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SearchScreen(
        uiState = uiState,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onSearchAction = viewModel::submitQuery,
        onClearQuery = viewModel::clearQuery,
        onFilterSelect = viewModel::onFilterSelect,
        onToggleFavoritesOnly = viewModel::toggleFavoritesOnly,
        onTagFilterChange = viewModel::setTagFilter,
        onSortFieldChange = viewModel::setSortField,
        onSortDirectionChange = viewModel::setSortDirection,
        onClearFilters = viewModel::clearFilters,
        onRetry = viewModel::retry,
        onPlayItem = onPlayItem,
        onHistorySelect = viewModel::onHistorySelect,
        onRemoveHistoryItem = viewModel::removeHistoryItem,
        onClearHistory = viewModel::clearHistory,
        onToggleFavorite = viewModel::toggleFavorite,
        onMessageShown = viewModel::consumeMessage,
    )
}

@Composable
private fun SearchScreen(
    uiState: SearchUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSearchAction: () -> Unit,
    onClearQuery: () -> Unit,
    onFilterSelect: (MediaSearchFilter) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onTagFilterChange: (Long?) -> Unit,
    onSortFieldChange: (MediaSortField) -> Unit,
    onSortDirectionChange: (SortDirection) -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onPlayItem: (Long) -> Unit,
    onHistorySelect: (String) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onMessageShown: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }
    LaunchedEffect(uiState.message) {
        val message = uiState.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onMessageShown()
    }
    val normalizedQuery = MediaSearchPolicy.normalizeQuery(uiState.query)

    Scaffold(
        containerColor = appColors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                AppTopBar(
                    title = "搜索",
                    onBack = onBack,
                    actions = {
                        if (normalizedQuery.isNotEmpty()) {
                            SearchSortMenu(
                                sortField = uiState.sortField,
                                sortDirection = uiState.sortDirection,
                                onSortFieldChange = onSortFieldChange,
                                onSortDirectionChange = onSortDirectionChange,
                            )
                        }
                    },
                )
                SearchInput(
                    query = uiState.query,
                    focusRequester = focusRequester,
                    onQueryChange = onQueryChange,
                    onSearchAction = onSearchAction,
                    onClearQuery = onClearQuery,
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (normalizedQuery.isNotEmpty()) {
                FilterChips(
                    selected = uiState.filter,
                    favoritesOnly = uiState.favoritesOnly,
                    tags = uiState.tags,
                    selectedTagId = uiState.selectedTagId,
                    onSelect = onFilterSelect,
                    onToggleFavoritesOnly = onToggleFavoritesOnly,
                    onTagFilterChange = onTagFilterChange,
                    modifier = Modifier.padding(
                        start = AppSpacing.screenHorizontal,
                        end = AppSpacing.screenHorizontal,
                        top = Spacing.s8,
                        bottom = Spacing.s4,
                    ),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when (val phase = uiState.phase) {
                    SearchPhase.Idle -> if (normalizedQuery.isEmpty() && uiState.history.isNotEmpty()) {
                        RecentSearches(
                            history = uiState.history,
                            onSelect = { query ->
                                onHistorySelect(query)
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            },
                            onRemove = onRemoveHistoryItem,
                            onClear = { showClearHistoryDialog = true },
                        )
                    } else {
                        StateMessage(
                            icon = Icons.Rounded.Search,
                            title = "搜索媒体库",
                            description = "输入标题或文件名关键词，在已导入的媒体库中查找视频与音频。",
                        )
                    }

                    SearchPhase.Loading -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        DelayedLoadingIndicator()
                    }

                    is SearchPhase.Error -> StateMessage(
                        icon = Icons.Rounded.SearchOff,
                        title = "搜索出错",
                        description = phase.message,
                        action = {
                            AppPrimaryButton(
                                text = "重试",
                                onClick = onRetry,
                                leadingIcon = Icons.Rounded.Refresh,
                            )
                        },
                    )

                    is SearchPhase.Results -> if (phase.items.isEmpty()) {
                        EmptySearchResults(
                            query = normalizedQuery,
                            filter = uiState.filter,
                            favoritesOnly = uiState.favoritesOnly,
                            tags = uiState.tags,
                            selectedTagId = uiState.selectedTagId,
                            unfilteredCount = phase.unfilteredCount,
                            onClearFilters = onClearFilters,
                            onClearQuery = {
                                onClearQuery()
                                focusRequester.requestFocus()
                                keyboardController?.show()
                            },
                        )
                    } else {
                        SearchResultList(
                            items = phase.items,
                            query = normalizedQuery,
                            onPlayItem = onPlayItem,
                            onToggleFavorite = onToggleFavorite,
                        )
                    }
                }
            }
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = "清空搜索历史？",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = "最近搜索列表将被清空，不影响媒体库。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearHistoryDialog = false
                    },
                ) {
                    Text("清空", color = appColors.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("取消", color = appColors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun RecentSearches(
    history: List<String>,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AppSpacing.screenHorizontal,
            end = AppSpacing.screenHorizontal,
            top = Spacing.s8,
            bottom = AppSpacing.screenBottom,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        item {
            Text(
                text = "最近搜索",
                style = MaterialTheme.typography.titleMedium,
                color = appColors.textPrimary,
                modifier = Modifier.padding(
                    start = Spacing.s8,
                    bottom = Spacing.s4,
                ),
            )
        }
        items(
            items = history,
            key = { it.lowercase() },
        ) { query ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClickLabel = "搜索历史") { onSelect(query) }
                    .padding(start = Spacing.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = appColors.textTertiary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(AppSpacing.controlGap))
                Text(
                    text = query,
                    style = MaterialTheme.typography.bodyMedium,
                    color = appColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { onRemove(query) },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "删除搜索历史「$query」",
                        tint = appColors.textTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.s4),
                contentAlignment = Alignment.Center,
            ) {
                TextButton(onClick = onClear) {
                    Text(
                        text = "清空历史",
                        style = MaterialTheme.typography.bodyMedium,
                        color = appColors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchInput(
    query: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onSearchAction: () -> Unit,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                top = Spacing.s8,
                bottom = Spacing.s8,
            )
            .focusRequester(focusRequester),
        placeholder = {
            Text(
                text = "搜索标题或文件名",
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.textTertiary,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = appColors.textTertiary,
                modifier = Modifier.size(20.dp),
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        onClearQuery()
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "清除搜索",
                        tint = appColors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                onSearchAction()
                focusManager.clearFocus()
                keyboardController?.hide()
            },
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = appColors.textPrimary,
            unfocusedTextColor = appColors.textPrimary,
            focusedContainerColor = appColors.surfaceElevated,
            unfocusedContainerColor = appColors.surfaceElevated,
            focusedBorderColor = appColors.accent,
            unfocusedBorderColor = appColors.borderSubtle,
            cursorColor = appColors.accent,
            focusedPlaceholderColor = appColors.textTertiary,
            unfocusedPlaceholderColor = appColors.textTertiary,
            focusedLeadingIconColor = appColors.textTertiary,
            unfocusedLeadingIconColor = appColors.textTertiary,
            focusedTrailingIconColor = appColors.textSecondary,
            unfocusedTrailingIconColor = appColors.textSecondary,
        ),
    )
}

@Composable
private fun EmptySearchResults(
    query: String,
    filter: MediaSearchFilter,
    favoritesOnly: Boolean,
    tags: List<TagSummary>,
    selectedTagId: Long?,
    unfilteredCount: Int,
    onClearFilters: () -> Unit,
    onClearQuery: () -> Unit,
) {
    val clearAndFocus: () -> Unit = onClearQuery
    val activeFilterLabels = buildList {
        if (filter != MediaSearchFilter.ALL && filter != MediaSearchFilter.FAVORITES) {
            add("「${filter.label}」")
        }
        if (favoritesOnly || filter == MediaSearchFilter.FAVORITES) {
            add("「仅收藏」")
        }
        val tagName = selectedTagId?.let { id -> tags.firstOrNull { it.id == id }?.name }
        if (tagName != null) add("标签「$tagName」")
    }
    if (unfilteredCount > 0 && activeFilterLabels.isNotEmpty()) {
        StateMessage(
            icon = Icons.Rounded.SearchOff,
            title = "当前筛选下没有结果",
            description = "「$query」共 $unfilteredCount 个匹配项，但没有符合${activeFilterLabels.joinToString("、")}的媒体。",
            action = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AppPrimaryButton(text = "清除筛选", onClick = onClearFilters)
                    Spacer(Modifier.height(AppSpacing.controlGap))
                    AppSecondaryButton(text = "清除搜索", onClick = clearAndFocus)
                }
            },
        )
    } else {
        StateMessage(
            icon = Icons.Rounded.SearchOff,
            title = "没有找到匹配的媒体",
            description = "没有标题或文件名包含「$query」的结果。请检查关键词，或确认相关文件夹已导入媒体库。",
            action = {
                AppPrimaryButton(
                    text = "清除搜索",
                    onClick = clearAndFocus,
                    leadingIcon = Icons.Rounded.Close,
                )
            },
        )
    }
}

@Composable
private fun StateMessage(
    icon: ImageVector,
    title: String,
    description: String,
    action: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.s8),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            icon = icon,
            title = title,
            description = description,
            action = action,
        )
    }
}
