/*
[INPUT]: 依赖 Compose foundation（clickable、horizontalScroll、LazyColumn、布局）、ui.focus.focusRestorer、Material3（Icon、MaterialTheme、Text）、图标 AppIcons.Star 与 VisibilityOff、ui.res.stringResource 与 R.string 的 favorites_* 字符串资源；依赖 ui.components（ChoiceChip、DurationBadge、MediaThumbnail、PlaybackProgressBar、SectionHeader、AppFocusIconButton）、ui.theme、domain（FavoritesFilter、FavoritesStats、HistoryPolicy、QueuePlaybackPolicy、TagSummary）、kotlin.random.Random、domain.QueuePlaybackPolicy；标签筛选复用 ui.components 共享 TagFilterChip
[OUTPUT]: 导出 internal 可组合 FavoritesFilterRow、FavoritesGroupList、资源化筛选标签 favoritesFilterLabel，以及纯函数 shouldStackFavoriteRowActions（行内操作收进更多菜单并在窄宽度或大字号时换行放置）与 flattenVisibleFavoriteIds、buildFavoritePlayOrder（保留非 Composable FavoritesFilter.label 供纯逻辑沿用）；文件内私有可组合 favoriteLocationText
[POS]: ui/favorites 的筛选芯片行、分组列表层与播放顺序纯规则。FavoritesScreen 装配列表并展示全部/视频/音频计数筛选、标签下拉筛选入口（无标签时隐藏）与按位置分组的收藏条目行，Compose 文案取自字符串资源 favorites_*，位置标签按结构化 isLibraryRoot 把「媒体库」映射为资源并保留目录路径；筛选行把标签下拉入口固定在行首、类型计数芯片内层 selectableGroup；FavoritesGroupList 的 LazyColumn 挂 focusRestorer 记忆行焦点，contentPadding 底部叠加 bottomInset 使列表可滚到系统栏后，进度条底轨取 MediaOverlayTokens.ProgressTrack；FavoritesRoute 用 buildFavoritePlayOrder 把当前分组展平的可见收藏 id 交给 QueuePlaybackPolicy 生成顺序或洗牌播放队列；收藏行以主体 Role.Button 行加 48dp 更多操作菜单（取消收藏/隐藏）组成，窄行或字体倍率 ≥1.3 时动作按钮移至正文下方，紧凑标志由 FavoritesGroupList 容器经 shouldStackFavoriteRowActions 计算传入，行内不再 BoxWithConstraints，保证 320/360dp 与 2.0× 字体下文字列宽度。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites
import androidx.compose.ui.unit.Dp

import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.components.TagFilterChip
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import com.liyifan.oneframe.ui.components.AppDropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalDensity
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

/** 行宽不足或大字号时把行尾菜单移至正文下方；由列表容器计算一次，避免每行子组合。 */
internal fun shouldStackFavoriteRowActions(availableWidthDp: Float, fontScale: Float): Boolean =
    availableWidthDp < CompactRowWidthThreshold.value || fontScale >= LargeFontScaleThreshold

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
        val stackActions = shouldStackFavoriteRowActions(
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
                            text = stringResource(R.string.favorites_remove_favorite),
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
                            text = stringResource(R.string.favorites_hide_media),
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
    Box(modifier = Modifier.fillMaxWidth()) {
        if (stackActions) {
            Column(modifier = Modifier.fillMaxWidth()) {
                FavoriteRowMain(
                    entry = entry,
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    actionsMenu()
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FavoriteRowMain(
                    entry = entry,
                    onClick = onClick,
                    modifier = Modifier.weight(1f),
                )
                actionsMenu()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FavoriteRowMain(
    entry: FavoriteEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = entry.item
    val durationMs = item.durationMs
    val progress = HistoryPolicy.progressFraction(item.positionMs, durationMs)
    Row(
        modifier = modifier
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
}

/** 行宽低于约 308dp 或大字号时，尾部菜单移至正文下方，保证 360dp 普通字号单行展示。 */
private val CompactRowWidthThreshold: Dp = Spacing.s176 + Spacing.s128 + Spacing.s4
private const val LargeFontScaleThreshold = 1.3f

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
