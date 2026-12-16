/*
[INPUT]: 依赖 Compose Material3、foundation、图标、lifecycle-runtime-compose；依赖同包 SearchViewModel、SearchUiState、SearchPhase、SearchResultItem；依赖 ui.components（AppTopBar、AppPrimaryButton、AppSecondaryButton、ChoiceChip、DelayedLoadingIndicator、DurationBadge、EmptyState、MediaThumbnail、PlaybackProgressBar）、ui.formatDuration、ui.theme、data.MediaItemEntity、domain（MediaSearchFilter、MediaSearchPolicy、MediaType）
[OUTPUT]: 导出 SearchRoute 可组合函数（内部含 SearchScreen、SearchInput、FilterChips、SearchResultList、SearchResultRow 与 StateMessage）
[POS]: ui/search 的搜索页。AppTopBar（标题「搜索」与返回）下方为自动聚焦搜索输入框（清除按钮与 IME 搜索动作），200ms 防抖后展示结果；结果上方 ChoiceChip 分段筛选（全部/视频/音频/未看完），结果行展示缩略图、标题、所在目录、类型/时长/续播进度；空查询、加载、无结果、筛选无结果与错误均给出明确状态与救援动作。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.domain.MediaSearchFilter
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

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
        onRetry = viewModel::retry,
        onPlayItem = onPlayItem,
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
    onRetry: () -> Unit,
    onPlayItem: (Long) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }
    val normalizedQuery = MediaSearchPolicy.normalizeQuery(uiState.query)

    Scaffold(
        containerColor = appColors.background,
        topBar = {
            Column {
                AppTopBar(title = "搜索", onBack = onBack)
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
                    onSelect = onFilterSelect,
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
                    SearchPhase.Idle -> StateMessage(
                        icon = Icons.Rounded.Search,
                        title = "搜索媒体库",
                        description = "输入标题或文件名关键词，在已导入的媒体库中查找视频与音频。",
                    )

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
                            unfilteredCount = phase.unfilteredCount,
                            onSelectAll = { onFilterSelect(MediaSearchFilter.ALL) },
                            onClearQuery = {
                                onClearQuery()
                                focusRequester.requestFocus()
                                keyboardController?.show()
                            },
                        )
                    } else {
                        SearchResultList(
                            items = phase.items,
                            onPlayItem = onPlayItem,
                        )
                    }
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
private fun FilterChips(
    selected: MediaSearchFilter,
    onSelect: (MediaSearchFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MediaSearchFilter.entries.forEach { filter ->
            ChoiceChip(
                text = filter.label,
                selected = filter == selected,
                onClick = { onSelect(filter) },
                shape = MaterialTheme.shapes.small,
            )
        }
    }
}

@Composable
private fun EmptySearchResults(
    query: String,
    filter: MediaSearchFilter,
    unfilteredCount: Int,
    onSelectAll: () -> Unit,
    onClearQuery: () -> Unit,
) {
    val clearAndFocus: () -> Unit = onClearQuery
    if (unfilteredCount > 0 && filter != MediaSearchFilter.ALL) {
        StateMessage(
            icon = Icons.Rounded.SearchOff,
            title = "当前筛选下没有结果",
            description = "「$query」共 $unfilteredCount 个匹配项，但没有符合「${filter.label}」的媒体。",
            action = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AppPrimaryButton(text = "查看全部", onClick = onSelectAll)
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

@Composable
private fun SearchResultList(
    items: List<SearchResultItem>,
    onPlayItem: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AppSpacing.screenHorizontal,
            end = AppSpacing.screenHorizontal,
            top = Spacing.s4,
            bottom = AppSpacing.screenBottom,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        items(
            items = items,
            key = { it.item.id },
        ) { result ->
            SearchResultRow(
                result = result,
                onClick = { onPlayItem(result.item.id) },
            )
        }
    }
}

@Composable
private fun SearchResultRow(
    result: SearchResultItem,
    onClick: () -> Unit,
) {
    val item = result.item
    val durationMs = item.durationMs
    val hasProgress = item.positionMs > 0L && durationMs > 0L
    val progress = if (durationMs > 0L) {
        (item.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = "播放", onClick = onClick)
            .padding(horizontal = Spacing.s8, vertical = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(112.dp)
                .height(63.dp)
                .clip(MaterialTheme.shapes.small),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = MaterialTheme.shapes.small,
                iconSize = 24.dp,
            )
            if (durationMs > 0L) {
                DurationBadge(
                    durationMs = durationMs,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s4),
                )
            }
            if (hasProgress) {
                PlaybackProgressBar(
                    progress = progress,
                    trackColor = Color.Black.copy(alpha = 0.4f),
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = result.locationLabel,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            val typeLabel = if (item.mediaType == MediaType.VIDEO) "视频" else "音频"
            Text(
                text = if (hasProgress) {
                    "$typeLabel · 已看到 ${formatDuration(item.positionMs)} / ${formatDuration(durationMs)}"
                } else {
                    "$typeLabel · ${formatDuration(durationMs)}"
                },
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = if (hasProgress) appColors.textSecondary else appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val MediaSearchFilter.label: String
    get() = when (this) {
        MediaSearchFilter.ALL -> "全部"
        MediaSearchFilter.VIDEO -> "视频"
        MediaSearchFilter.AUDIO -> "音频"
        MediaSearchFilter.UNFINISHED -> "未看完"
    }
