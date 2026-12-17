/*
[INPUT]: 依赖 Compose foundation（horizontalScroll、LazyColumn、布局）、ui.focus.focusRestorer、Material3（Icon、MaterialTheme、Text）、图标 AppIcons.Star 与 VisibilityOff、ui.res.stringResource/pluralStringResource 与 R.string 的 favorites_* 字符串资源；依赖 ui.components（AppDropdownMenu、AppDropdownMenuItem、AppFocusIconButton、ChoiceChip、MediaListRow、MediaRowStackPolicy、MediaTagChips、SectionHeader、TagFilterChip、WatchStatusBadge）、ui.theme、domain（FavoritesFilter、FavoritesStats、HistoryPolicy、QueuePlaybackPolicy、TagSummary）、kotlin.random.Random；标签筛选复用 ui.components 共享 TagFilterChip
[OUTPUT]: 导出 internal 可组合 FavoritesFilterRow、FavoritesGroupList、资源化筛选标签 favoritesFilterLabel，以及纯函数 flattenVisibleFavoriteIds、buildFavoritePlayOrder；文件内私有可组合 FavoriteRow 与 favoriteLocationText
[POS]: ui/favorites 的筛选芯片行、分组列表层与播放顺序纯规则。FavoritesScreen 装配列表并展示全部/视频/音频计数筛选、标签下拉筛选入口（无标签时隐藏）与按位置分组的收藏条目行；Compose 文案全部取自字符串资源 favorites_*，位置标签按结构化 isLibraryRoot 把「媒体库」映射为资源并保留目录路径；筛选行把标签下拉入口固定在行首、类型计数芯片内层 selectableGroup；FavoritesGroupList 的 LazyColumn 挂 focusRestorer 记忆行焦点，contentPadding 底部叠加 bottomInset 使列表可滚到系统栏后，紧凑标志由 MediaRowStackPolicy 计算传入；FavoriteRow 经共享 MediaListRow 渲染无描边缩略图、时长角标、续播进度条、位置副标题、观看状态与标签芯片，尾部更多菜单（取消收藏/隐藏）经 AppDropdownMenuItem 统一焦点环；FavoritesRoute 用 buildFavoritePlayOrder 把当前分组展平的可见收藏 id 交给 QueuePlaybackPolicy 生成顺序或洗牌播放队列。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.components.AppDropdownMenuItem
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.MediaListRow
import com.liyifan.oneframe.ui.components.MediaRowStackPolicy
import com.liyifan.oneframe.ui.components.MediaTagChips
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.TagFilterChip
import com.liyifan.oneframe.ui.components.WatchStatusBadge
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FavoritesFilter
import com.liyifan.oneframe.domain.FavoritesStats
import com.liyifan.oneframe.domain.HistoryPolicy
import com.liyifan.oneframe.domain.QueuePlaybackPolicy
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlin.random.Random

@Composable
internal fun FavoritesFilterRow(
    selected: FavoritesFilter,
    stats: FavoritesStats,
    onSelect: (FavoritesFilter) -> Unit,
    tags: List<TagSummary> = emptyList(),
    selectedTagId: Long? = null,
    onTagFilterChange: (Long?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tags.isNotEmpty() || selectedTagId != null) {
            TagFilterChip(
                tags = tags,
                selectedTagId = selectedTagId,
                onTagFilterChange = onTagFilterChange,
            )
        }
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FavoritesFilter.entries.forEach { filter ->
                FavoritesCountChip(
                    filter = filter,
                    stats = stats,
                    selected = filter == selected,
                    onClick = { onSelect(filter) },
                )
            }
        }
    }
}

@Composable
private fun FavoritesCountChip(
    filter: FavoritesFilter,
    stats: FavoritesStats,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val count = when (filter) {
        FavoritesFilter.ALL -> stats.totalCount
        FavoritesFilter.VIDEO -> stats.videoCount
        FavoritesFilter.AUDIO -> stats.audioCount
    }
    val label = favoritesFilterLabel(filter)
    ChoiceChip(
        text = stringResource(
            R.string.favorites_filter_chip_label_with_count,
            label,
            count,
        ),
        selected = selected,
        onClick = onClick,
        modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
        shape = MaterialTheme.shapes.small,
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun FavoritesGroupList(
    groups: List<FavoriteGroup>,
    onPlayItem: (Long) -> Unit,
    onRemoveFavorite: (MediaItemEntity) -> Unit,
    onHideItem: (MediaItemEntity) -> Unit,
    bottomInset: Dp = Spacing.none,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val availableWidthDp = (
            maxWidth.value - AppSpacing.screenHorizontal.value * 2f
            ).coerceAtLeast(0f)
        val stackActions = MediaRowStackPolicy.shouldStackActions(
            availableWidthDp = availableWidthDp,
            fontScale = LocalDensity.current.fontScale,
        )
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .focusRestorer(),
            contentPadding = PaddingValues(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                top = Spacing.s4,
                bottom = AppSpacing.screenBottom + bottomInset,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.s4),
        ) {
            groups.forEach { group ->
                item(
                    key = "header-${group.key}",
                    contentType = "favorite-group-header",
                ) {
                    SectionHeader(
                        title = favoriteLocationText(group.locationLabel, group.isLibraryRoot),
                        meta = pluralStringResource(
                            R.plurals.favorites_group_item_count,
                            group.entries.size,
                            group.entries.size,
                        ),
                        modifier = Modifier.padding(top = Spacing.s8),
                    )
                }
                items(
                    items = group.entries,
                    key = { entry -> entry.item.id },
                    contentType = { "favorite-row" },
                ) { entry ->
                    FavoriteRow(
                        entry = entry,
                        onClick = { onPlayItem(entry.item.id) },
                        onRemoveFavorite = { onRemoveFavorite(entry.item) },
                        onHide = { onHideItem(entry.item) },
                        stackActions = stackActions,
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteRow(
    entry: FavoriteEntry,
    onClick: () -> Unit,
    onRemoveFavorite: () -> Unit,
    onHide: () -> Unit,
    stackActions: Boolean,
) {
    val item = entry.item
    var menuExpanded by remember { mutableStateOf(false) }
    val menuTriggerRequester = remember { FocusRequester() }
    val actionsLabel = stringResource(R.string.favorites_row_actions_format, item.title)
    val removeFavoriteLabel = stringResource(R.string.favorites_remove_favorite)
    val hideLabel = stringResource(R.string.favorites_hide_media)
    val actionsMenu: @Composable () -> Unit = {
        Box {
            AppFocusIconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier
                    .size(AppComponentTokens.IconButtonSize)
                    .focusRequester(menuTriggerRequester),
            ) {
                Icon(
                    imageVector = AppIcons.MoreVert,
                    contentDescription = actionsLabel,
                    tint = appColors.textTertiary,
                    modifier = Modifier.size(AppIconSize.s24),
                )
            }
            AppDropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                returnFocusRequester = menuTriggerRequester,
            ) {
                AppDropdownMenuItem(
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                    text = {
                        Text(
                            text = removeFavoriteLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textPrimary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.Star,
                            contentDescription = null,
                            tint = appColors.accent,
                            modifier = Modifier.size(AppIconSize.s20),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onRemoveFavorite()
                    },
                )
                AppDropdownMenuItem(
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                    text = {
                        Text(
                            text = hideLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textPrimary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.VisibilityOff,
                            contentDescription = null,
                            tint = appColors.textSecondary,
                            modifier = Modifier.size(AppIconSize.s20),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onHide()
                    },
                )
            }
        }
    }
    val durationMs = item.durationMs
    val progress = HistoryPolicy.progressFraction(item.positionMs, durationMs)
    MediaListRow(
        title = item.title,
        uri = item.uri,
        mediaType = item.mediaType,
        onClick = onClick,
        durationMs = durationMs,
        progressFraction = progress,
        stackActions = stackActions,
        onClickLabel = stringResource(R.string.favorites_play_action),
        subtitle = {
            Text(
                text = favoriteLocationText(entry.locationLabel, entry.isLibraryRoot),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        status = {
            WatchStatusBadge(
                positionMs = item.positionMs,
                durationMs = durationMs,
                lastPlayedAt = item.lastPlayedAt,
            )
        },
        tags = {
            MediaTagChips(tags = entry.tags, onEditTags = null)
        },
        trailing = actionsMenu,
    )
}

@Composable
private fun favoriteLocationText(rawLabel: String, isLibraryRoot: Boolean): String =
    if (isLibraryRoot) {
        stringResource(R.string.favorites_location_library)
    } else {
        rawLabel
    }

@Composable
internal fun favoritesFilterLabel(filter: FavoritesFilter): String = stringResource(
    when (filter) {
        FavoritesFilter.ALL -> R.string.favorites_filter_all
        FavoritesFilter.VIDEO -> R.string.favorites_filter_video
        FavoritesFilter.AUDIO -> R.string.favorites_filter_audio
    },
)

/** 按屏幕展示顺序展平当前分组的可见收藏媒体 id。 */
internal fun flattenVisibleFavoriteIds(groups: List<FavoriteGroup>): List<Long> =
    groups.flatMap { group -> group.entries.map { entry -> entry.item.id } }

/** 按当前筛选、排序与标签过滤后的可见收藏生成播放顺序；shuffle 为 true 时经 QueuePlaybackPolicy 洗牌。 */
internal fun buildFavoritePlayOrder(
    groups: List<FavoriteGroup>,
    shuffle: Boolean,
    randomIndex: (bound: Int) -> Int = { bound -> Random.nextInt(bound) },
): List<Long> = QueuePlaybackPolicy.buildPlayOrder(
    mediaIds = flattenVisibleFavoriteIds(groups),
    shuffle = shuffle,
    randomIndex = randomIndex,
)
