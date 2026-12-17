/*
[INPUT]: 依赖 Compose foundation（clickable、horizontalScroll、LazyColumn、布局）、ui.focus.focusRestorer、Material3（Icon、MaterialTheme、Text）、图标 AppIcons.Star 与 VisibilityOff、ui.res.stringResource 与 R.string 的 favorites_* 字符串资源；依赖 ui.components（ChoiceChip、DurationBadge、MediaThumbnail、PlaybackProgressBar、SectionHeader、AppFocusIconButton）、ui.formatDuration、ui.theme、domain（FavoritesFilter、FavoritesStats、HistoryPolicy、QueuePlaybackPolicy、TagSummary）、kotlin.random.Random、domain.QueuePlaybackPolicy；依赖同包 FavoritesTagFilterChip
[OUTPUT]: 导出 internal 可组合 FavoritesFilterRow、FavoritesGroupList、资源化筛选标签 favoritesFilterLabel，以及纯函数 flattenVisibleFavoriteIds、buildFavoritePlayOrder（保留非 Composable FavoritesFilter.label 供纯逻辑沿用）；文件内私有可组合 favoriteLocationText
[POS]: ui/favorites 的筛选芯片行、分组列表层与播放顺序纯规则。FavoritesScreen 装配列表并展示全部/视频/音频计数筛选、标签下拉筛选入口（无标签时隐藏）与按位置分组的收藏条目行，Compose 文案取自字符串资源 favorites_*，位置标签按结构化 isLibraryRoot 把「媒体库」映射为资源并保留目录路径；筛选行把标签下拉入口固定在行首、类型计数芯片内层 selectableGroup；FavoritesGroupList 的 LazyColumn 挂 focusRestorer 记忆行焦点，contentPadding 底部叠加 bottomInset 使列表可滚到系统栏后，进度条底轨取 MediaOverlayTokens.ProgressTrack；FavoritesRoute 用 buildFavoritePlayOrder 把当前分组展平的可见收藏 id 交给 QueuePlaybackPolicy 生成顺序或洗牌播放队列。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites
import androidx.compose.ui.unit.Dp

import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FavoritesFilter
import com.liyifan.oneframe.domain.FavoritesStats
import com.liyifan.oneframe.domain.HistoryPolicy
import com.liyifan.oneframe.domain.QueuePlaybackPolicy
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.MediaTagChips
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.components.WatchStatusBadge
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import kotlin.random.Random
import com.liyifan.oneframe.ui.theme.AppList
import com.liyifan.oneframe.ui.theme.AppComponentTokens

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
            FavoritesTagFilterChip(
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
    LazyColumn(
        modifier = modifier.focusRestorer(),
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
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FavoriteRow(
    entry: FavoriteEntry,
    onClick: () -> Unit,
    onRemoveFavorite: () -> Unit,
    onHide: () -> Unit,
) {
    val item = entry.item
    val durationMs = item.durationMs
    val progress = HistoryPolicy.progressFraction(item.positionMs, durationMs)
    val progressLabel = when {
        item.positionMs <= 0L -> null
        durationMs > 0L -> stringResource(
            R.string.favorites_progress_watched_with_duration,
            formatDuration(item.positionMs),
            formatDuration(durationMs),
        )
        else -> stringResource(
            R.string.favorites_progress_watched,
            formatDuration(item.positionMs),
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.small)
                .clickable(
                    onClickLabel = stringResource(R.string.favorites_play_action),
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics(mergeDescendants = true) {}
                .padding(
                    horizontal = AppList.rowPaddingHorizontal,
                    vertical = AppList.rowPaddingVertical,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(AppList.mediaThumbWidth)
                    .height(AppList.mediaThumbHeight)
                    .clip(MaterialTheme.shapes.small),
            ) {
                MediaThumbnail(
                    uri = item.uri,
                    mediaType = item.mediaType,
                    modifier = Modifier.matchParentSize(),
                    shape = MaterialTheme.shapes.small,
                    iconSize = AppIconSize.s24,
                )
                if (durationMs > 0L) {
                    DurationBadge(
                        durationMs = durationMs,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(Spacing.s4),
                    )
                }
                if (progress > 0f) {
                    PlaybackProgressBar(
                        progress = progress,
                        trackColor = MediaOverlayTokens.ProgressTrack,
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = favoriteLocationText(entry.locationLabel, entry.isLibraryRoot),
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (progressLabel != null) {
                    Spacer(Modifier.height(Spacing.s4))
                    Text(
                        text = progressLabel,
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = appColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(Spacing.s4))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s4),
                ) {
                    WatchStatusBadge(
                        positionMs = item.positionMs,
                        durationMs = durationMs,
                        lastPlayedAt = item.lastPlayedAt,
                    )
                    MediaTagChips(tags = entry.tags, onEditTags = null)
                }
            }
        }
        AppFocusIconButton(
            onClick = onHide,
            modifier = Modifier.size(AppComponentTokens.IconButtonSize),
        ) {
            Icon(
                imageVector = AppIcons.VisibilityOff,
                contentDescription = stringResource(R.string.favorites_hide_media_format, item.title),
                tint = appColors.textTertiary,
                modifier = Modifier.size(AppIconSize.s24),
            )
        }
        AppFocusIconButton(
            onClick = onRemoveFavorite,
            modifier = Modifier.size(AppComponentTokens.IconButtonSize),
        ) {
            Icon(
                imageVector = AppIcons.Star,
                contentDescription = stringResource(R.string.favorites_remove_favorite_format, item.title),
                tint = appColors.accent,
                modifier = Modifier.size(AppIconSize.s24),
            )
        }
    }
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

internal val FavoritesFilter.label: String
    get() = when (this) {
        FavoritesFilter.ALL -> "全部"
        FavoritesFilter.VIDEO -> "视频"
        FavoritesFilter.AUDIO -> "音频"
    }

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
