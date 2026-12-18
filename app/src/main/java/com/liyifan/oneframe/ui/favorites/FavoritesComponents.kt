/*
[INPUT]: 依赖 Compose foundation（FlowRow、LazyColumn、布局、combinedClickable、border/background/clip、interaction.MutableInteractionSource）、ui.focus.focusRestorer、Material3（Icon、MaterialTheme、Text）、图标 AppIcons（Star/StarBorder/VisibilityOff/Check/CheckBoxOutlineBlank/PlayArrow/MoreVert）、ui.res.stringResource/pluralStringResource 与 R.string/plurals 的 favorites_* 字符串资源、semantics（selected/contentDescription/liveRegion/stateDescription）、ui.components（AppDropdownMenu、AppDropdownMenuItem、AppFocusIconButton、AppPrimaryButton、AppTextButton、ChoiceChip、MediaListRow、MediaRowStackPolicy、MediaTagChips、SectionHeader、TagFilterChip、WatchStatusBadge）、ui.theme（含 AppComponentTokens、AppIconSize、AppIcons、AppSpacing、Spacing、appColors、rememberAppFocusIndicationForShape）、domain（FavoritesFilter、FavoritesStats、HistoryPolicy、QueuePlaybackPolicy、TagSummary）、kotlin.random.Random；标签筛选复用 ui.components 共享 TagFilterChip
[OUTPUT]: 导出 internal 可组合 FavoritesFilterRow、FavoritesGroupList、FavoritesSelectionActionBar、资源化筛选标签 favoritesFilterLabel，以及纯函数 flattenVisibleFavoriteIds、toggleFavoriteSelection、buildSelectedFavoritePlayOrder、buildFavoritePlayOrder；文件内私有可组合 FavoriteRow、SelectionMarker 与 favoriteLocationText
[POS]: ui/favorites 的筛选芯片行、分组列表层、多选操作栏与播放顺序纯规则。FavoritesScreen 装配列表并展示全部/视频/音频计数筛选、标签下拉筛选入口（无标签时隐藏）与按位置分组的收藏条目行；Compose 文案全部取自字符串资源 favorites_*，位置标签按结构化 isLibraryRoot 把「媒体库」映射为资源并保留目录路径；筛选行经 FlowRow 换行（横向/纵向间距 8dp）把标签下拉入口固定行首、类型计数芯片内层 selectableGroup；FavoritesGroupList 的 LazyColumn 挂 focusRestorer 记忆行焦点，contentPadding 底部叠加 bottomInset 使列表可滚到系统栏后，紧凑标志由 MediaRowStackPolicy 计算传入；FavoriteRow 经共享 MediaListRow 渲染无描边缩略图、时长角标、续播进度条、位置副标题、观看状态与标签芯片，主行经 combinedClickable 提供点按播放/选择与长按进入多选，多选态 onClickLabel/onLongClickLabel 按 isSelected 在「选择」与「取消选择」间切换，选中态使用 accentContainer 底与 SelectionBorderWidthCompact accent 描边并叠加 SelectionMarker，尾部更多菜单（取消收藏/隐藏/进入多选）经 AppDropdownMenuItem 统一焦点环，多选态隐藏尾部菜单与菜单触发；FavoritesSelectionActionBar 以 FlowRow 换行（不横向滚动）、48dp 最小触达、独立已选数量 contentDescription + polite liveRegion 播报提供全选/取消全选、取消收藏（accent AppPrimaryButton，读屏状态描述完整）与播放所选（48dp 紧凑 AppFocusIconButton，contentDescription 与 tooltip 完整，带 stateDescription，零选中禁用）；FavoritesRoute 用 buildFavoritePlayOrder 把当前分组展平的可见收藏 id 交给 QueuePlaybackPolicy 生成顺序或洗牌播放队列，用 buildSelectedFavoritePlayOrder 把已选媒体按当前可见顺序组成播放队列。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.components.AppDropdownMenuItem
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.MediaListRow
import com.liyifan.oneframe.ui.components.MediaRowStackPolicy
import com.liyifan.oneframe.ui.components.MediaTagChips
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.TagFilterChip
import com.liyifan.oneframe.ui.components.WatchStatusBadge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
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
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        if (tags.isNotEmpty() || selectedTagId != null) {
            TagFilterChip(
                tags = tags,
                selectedTagId = selectedTagId,
                onTagFilterChange = onTagFilterChange,
            )
        }
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(Spacing.s8),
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
    selectionMode: Boolean = false,
    selectedIds: Set<Long> = emptySet(),
    onToggleSelection: (FavoriteEntry) -> Unit = {},
    onEnterSelection: (FavoriteEntry) -> Unit = {},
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
                    val isSelected = entry.item.id in selectedIds
                    FavoriteRow(
                        entry = entry,
                        isSelectionMode = selectionMode,
                        isSelected = isSelected,
                        onClick = {
                            if (selectionMode) onToggleSelection(entry) else onPlayItem(entry.item.id)
                        },
                        onLongClick = {
                            if (selectionMode) onToggleSelection(entry) else onEnterSelection(entry)
                        },
                        onEnterSelection = { onEnterSelection(entry) },
                        onRemoveFavorite = { onRemoveFavorite(entry.item) },
                        onHide = { onHideItem(entry.item) },
                        stackActions = stackActions,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteRow(
    entry: FavoriteEntry,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEnterSelection: () -> Unit,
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
    val enterSelectionLabel = stringResource(R.string.favorites_action_enter_selection)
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
                AppDropdownMenuItem(
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                    text = {
                        Text(
                            text = enterSelectionLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textPrimary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = appColors.textSecondary,
                            modifier = Modifier.size(AppIconSize.s20),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onEnterSelection()
                    },
                )
            }
        }
    }
    val shape = MaterialTheme.shapes.small
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = shape,
        drawPressOverlay = true,
    )
    val selectionActionLabel = stringResource(
        if (isSelected) R.string.favorites_action_deselect else R.string.favorites_action_select,
    )
    val clickLabel = stringResource(
        if (isSelectionMode) {
            if (isSelected) R.string.favorites_action_deselect else R.string.favorites_action_select
        } else {
            R.string.favorites_play_action
        },
    )
    val longClickLabel = if (isSelectionMode) {
        selectionActionLabel
    } else {
        stringResource(R.string.favorites_more_actions)
    }
    val selectionSurfaceModifier = Modifier
        .fillMaxWidth()
        .clip(shape)
        .background(if (isSelected) appColors.accentContainer else Color.Transparent, shape)
        .then(
            if (isSelected) {
                Modifier.border(AppComponentTokens.SelectionBorderWidthCompact, appColors.accent, shape)
            } else {
                Modifier
            },
        )
    val rowInteractionModifier = selectionSurfaceModifier
        .combinedClickable(
            interactionSource = interactionSource,
            indication = focusIndication,
            onClickLabel = clickLabel,
            onLongClickLabel = longClickLabel,
            role = Role.Button,
            onClick = onClick,
            onLongClick = onLongClick,
        )
        .semantics { if (isSelectionMode) selected = isSelected }
    val durationMs = item.durationMs
    val progress = HistoryPolicy.progressFraction(item.positionMs, durationMs)
    val selectionAdornment: (@Composable () -> Unit)? = if (isSelectionMode) {
        {
            SelectionMarker(
                isSelected = isSelected,
                modifier = Modifier.padding(start = Spacing.s8),
            )
        }
    } else {
        null
    }
    MediaListRow(
        title = item.title,
        uri = item.uri,
        mediaType = item.mediaType,
        onClick = null,
        durationMs = durationMs,
        progressFraction = progress,
        stackActions = stackActions,
        titleAdornment = selectionAdornment,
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
        trailing = if (isSelectionMode) null else actionsMenu,
        mainRowModifier = rowInteractionModifier,
        // 收藏行自行提供点击与焦点环，共享行外层的焦点缩放需监听同一交互源。
        interactionSource = interactionSource,
    )
}

@Composable
private fun SelectionMarker(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(AppComponentTokens.CheckboxSize)
            .clip(CircleShape)
            .background(
                if (isSelected) appColors.accent else appColors.surfaceHigh,
            )
            .border(
                width = AppComponentTokens.CheckboxBorderWidth,
                color = if (isSelected) appColors.accent else appColors.textSecondary,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                tint = appColors.onAccent,
                modifier = Modifier.size(AppIconSize.s16),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FavoritesSelectionActionBar(
    selectedCount: Int,
    allSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    onRemoveSelected: () -> Unit,
    onPlaySelected: () -> Unit,
    selectAllFocusRequester: FocusRequester? = null,
) {
    val selectionCountDescription = pluralStringResource(
        R.plurals.favorites_selected_count_title,
        selectedCount,
        selectedCount,
    )
    val removeStateDescription = pluralStringResource(
        R.plurals.favorites_remove_selected_state_description,
        selectedCount,
        selectedCount,
    )
    val playStateDescription = pluralStringResource(
        R.plurals.favorites_play_selected_state_description,
        selectedCount,
        selectedCount,
    )
    val playSelectedLabel = stringResource(R.string.favorites_play_selected_action)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                bottom = Spacing.s8,
            )
            .semantics {
                contentDescription = selectionCountDescription
                liveRegion = LiveRegionMode.Polite
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppTextButton(
            onClick = onToggleSelectAll,
            modifier = Modifier
                .heightIn(min = AppComponentTokens.TouchTarget)
                .then(
                    if (selectAllFocusRequester != null) {
                        Modifier.focusRequester(selectAllFocusRequester)
                    } else {
                        Modifier
                    },
                ),
        ) {
            Text(
                text = stringResource(
                    if (allSelected) R.string.favorites_deselect_all else R.string.favorites_select_all,
                ),
                color = appColors.accent,
            )
        }
        Spacer(Modifier.width(AppSpacing.controlGap))
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        ) {
            AppPrimaryButton(
                text = stringResource(R.string.favorites_remove_selected_action),
                leadingIcon = AppIcons.StarBorder,
                enabled = selectedCount > 0,
                onClick = onRemoveSelected,
                modifier = Modifier.semantics {
                    stateDescription = removeStateDescription
                },
            )
            AppFocusIconButton(
                onClick = onPlaySelected,
                enabled = selectedCount > 0,
                tooltip = playSelectedLabel,
                modifier = Modifier.semantics {
                    stateDescription = playStateDescription
                },
            ) {
                Icon(
                    imageVector = AppIcons.PlayArrow,
                    contentDescription = playSelectedLabel,
                    tint = if (selectedCount > 0) appColors.accent else appColors.textTertiary,
                    modifier = Modifier.size(AppIconSize.s24),
                )
            }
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

/** 按屏幕展示顺序展平当前分组的可见收藏媒体 id。 */
internal fun flattenVisibleFavoriteIds(groups: List<FavoriteGroup>): List<Long> =
    groups.flatMap { group -> group.entries.map { entry -> entry.item.id } }

/** 切换收藏多选集合中的单个媒体 id，保持其余选中顺序不变。 */
internal fun toggleFavoriteSelection(selectedIds: List<Long>, mediaId: Long): List<Long> =
    if (mediaId in selectedIds) {
        selectedIds.filterNot { id -> id == mediaId }
    } else {
        selectedIds + mediaId
    }

/** 按当前可见收藏展示顺序筛选出已选媒体 id 作为播放队列；忽略不在当前可见列表中的选中项。 */
internal fun buildSelectedFavoritePlayOrder(
    groups: List<FavoriteGroup>,
    selectedIds: Collection<Long>,
): List<Long> {
    if (selectedIds.isEmpty()) return emptyList()
    val selectedSet = selectedIds.toSet()
    return flattenVisibleFavoriteIds(groups)
        .filter { id -> id in selectedSet }
        .distinct()
}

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
