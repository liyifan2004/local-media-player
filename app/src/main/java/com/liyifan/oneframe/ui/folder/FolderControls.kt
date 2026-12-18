/*
[INPUT]: 依赖 Compose foundation（horizontalScroll/rememberScrollState/background/BorderStroke/布局）、Material3（Icon/Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppClickableSurface、AppFocusIconButton、AppTextButton、ChoiceChip、AppPrimaryButton）、图标（Check/DeleteOutline/Edit/FileDownload/FileUpload/FilterList/PlayArrow/PlaylistPlay/Sell/Shuffle/Star/StarBorder）、semantics（paneTitle/liveRegion/stateDescription）、TextOverflow、pluralStringResource/stringResource 与 R.string/R.plurals 的 folder_* 字符串资源；依赖 ui.theme（含 tabular）、ui.formatDuration、domain（MediaSortField、SortDirection、PlaybackFilter、MediaTypeFilter、MediaSelectionSummary、TagSummary）；焦点控件复用 ui.components 的 AppFocusIconButton、AppTextButton、AppClickableSurface；危险确认弹窗经 AppAlertDialog 默认聚焦取消
[OUTPUT]: 导出可组合 sortFieldLabelText、sortDirectionLabelText、sortStateDescription、SortMenuOption、PlayQueueMenu、FilterChipsRow、ActiveFiltersSummaryRow、SelectionActionBar、RemoveSelectedMediaDialog（支持单条媒体标题文案与复数批量文案）、MarkUnwatchedConfirmDialog、MarkWatchedConfirmDialog、activeFolderFilterCount 纯规则；文件内私有可组合 playbackFilterLabel、mediaTypeFilterLabel
[POS]: ui/folder 的页头与批量操作控件层。MarkWatchedConfirmDialog 与 MarkUnwatchedConfirmDialog 同构（危险确认、说明将覆盖进度、默认聚焦取消、正文单一 polite liveRegion、确认状态描述复数资源）；sortStateDescription 组合当前排序字段与方向文案（folder_sort_state_description）；PlayQueueMenu 始终渲染入口，使用 PlaylistPlay 图标，可见媒体为空时禁用播放全部/随机播放/导出并保留「导入 M3U 播放列表」，导出项与队列状态文案按可见条数使用复数资源；FilterChipsRow 默认折叠为单行紧凑筛选入口（FilterList 图标 + 「筛选」或「筛选 · 激活数」，AppClickableSurface 提供 Button 角色、焦点环、48dp 触达与展开/收起 stateDescription，展开状态 rememberSaveable 保留），展开后以 Column 分组（组间距 8dp）：标签筛选与收藏开关各自独立全宽 FlowRow，播放状态与媒体类型各为「组标题独占一行 + 全宽 FlowRow 芯片」的 Column，FlowRow 横向/纵向间距 8dp 避免 320/360dp 与 200% 字号裁切，并以 playable/type 分组添加 selectableGroup 与分组标题 contentDescription 语义，独立收藏开关芯片复用共享 FilterToggleChip 经 toggleable 提供 Switch 角色且不重复 stateDescription，标签筛选触发芯片复用共享 TagFilterChip 并在独立行首位，另提供 ActiveFiltersSummaryRow 在标题栏下方常驻展示当前筛选摘要与一键清除；多选操作栏以等宽数字展示总时长并保留收藏、编辑标题、标签与错误色移除按钮（支持外部焦点 requester），移除按钮固定在横向滚动区外始终可见，将标记已播完/未播放与隐藏收进「更多操作」下拉菜单，操作栏以独立 contentDescription（已选数量）加 liveRegion 播报而非 paneTitle；确认弹窗经 AppAlertDialog 并显式设置 containerColor，仅正文保留单一 liveRegion，数量与状态描述使用复数资源（单条移除传入 mediaTitle 时使用单条文案），移除/未播放确认按钮保留 stateDescription；PlayQueueMenu、标签筛选芯片与多选更多菜单关闭后经 returnFocusRequester 归还触发控件焦点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppClickableSurface
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import com.liyifan.oneframe.ui.components.AppDropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.components.FilterToggleChip
import com.liyifan.oneframe.ui.components.TagFilterChip
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.MediaSelectionSummary
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaTypeFilter
import com.liyifan.oneframe.domain.PlaybackFilter
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.formatDuration

@Composable
internal fun sortFieldLabelText(field: MediaSortField): String = stringResource(
    when (field) {
        MediaSortField.NAME -> R.string.folder_sort_field_name
        MediaSortField.ADDED_AT -> R.string.folder_sort_field_added_at
        MediaSortField.DURATION -> R.string.folder_sort_field_duration
        MediaSortField.SIZE -> R.string.folder_sort_field_size
        MediaSortField.PROGRESS -> R.string.folder_sort_field_progress
    },
)

@Composable
internal fun sortDirectionLabelText(direction: SortDirection): String = stringResource(
    when (direction) {
        SortDirection.ASC -> R.string.folder_sort_direction_asc
        SortDirection.DESC -> R.string.folder_sort_direction_desc
    },
)

@Composable
internal fun sortStateDescription(field: MediaSortField, direction: SortDirection): String =
    stringResource(
        R.string.folder_sort_state_description,
        sortFieldLabelText(field),
        sortDirectionLabelText(direction),
    )

@Composable
private fun playbackFilterLabel(filter: PlaybackFilter): String = stringResource(
    when (filter) {
        PlaybackFilter.ALL -> R.string.folder_filter_all_playback
        PlaybackFilter.UNWATCHED -> R.string.folder_filter_unwatched
        PlaybackFilter.IN_PROGRESS -> R.string.folder_filter_in_progress
        PlaybackFilter.WATCHED -> R.string.folder_filter_watched
    },
)

@Composable
private fun mediaTypeFilterLabel(filter: MediaTypeFilter): String = stringResource(
    when (filter) {
        MediaTypeFilter.ALL -> R.string.folder_filter_all_type
        MediaTypeFilter.VIDEO -> R.string.folder_filter_video
        MediaTypeFilter.AUDIO -> R.string.folder_filter_audio
    },
)

@Composable
internal fun SortMenuOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    AppDropdownMenuItem(
        text = {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) appColors.accent else appColors.textPrimary,
            )
        },
        leadingIcon = {
            Box(
                modifier = Modifier.size(AppIconSize.s20),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = stringResource(R.string.folder_selected),
                        tint = appColors.accent,
                        modifier = Modifier.size(AppIconSize.s18),
                    )
                }
            }
        },
        onClick = onClick,
    )
}

internal fun activeFolderFilterCount(
    playbackFilter: PlaybackFilter,
    mediaTypeFilter: MediaTypeFilter,
    onlyFavorites: Boolean,
    selectedTagId: Long?,
): Int {
    var count = 0
    if (playbackFilter != PlaybackFilter.ALL) count++
    if (mediaTypeFilter != MediaTypeFilter.ALL) count++
    if (onlyFavorites) count++
    if (selectedTagId != null) count++
    return count
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FilterChipsRow(
    playbackFilter: PlaybackFilter,
    mediaTypeFilter: MediaTypeFilter,
    onlyFavorites: Boolean,
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onPlaybackFilterChange: (PlaybackFilter) -> Unit,
    onMediaTypeFilterChange: (MediaTypeFilter) -> Unit,
    onOnlyFavoritesChange: (Boolean) -> Unit,
    onTagFilterChange: (Long?) -> Unit,
) {
    val playbackGroupLabel = stringResource(R.string.folder_filter_group_playback)
    val mediaTypeGroupLabel = stringResource(R.string.folder_filter_group_type)
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    val activeFilterCount = activeFolderFilterCount(
        playbackFilter = playbackFilter,
        mediaTypeFilter = mediaTypeFilter,
        onlyFavorites = onlyFavorites,
        selectedTagId = selectedTagId,
    )
    val filterToggleLabel = if (activeFilterCount > 0) {
        stringResource(R.string.folder_filter_expand_with_count, activeFilterCount)
    } else {
        stringResource(R.string.folder_filter_expand)
    }
    val filterToggleState = stringResource(
        if (filtersExpanded) R.string.folder_filter_expanded else R.string.folder_filter_collapsed,
    )
    val filterToggleContentColor = if (activeFilterCount > 0) {
        appColors.onAccentContainer
    } else {
        appColors.textSecondary
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.s8),
    ) {
        AppClickableSurface(
            onClick = { filtersExpanded = !filtersExpanded },
            shape = MaterialTheme.shapes.small,
            color = if (activeFilterCount > 0) appColors.accentContainer else appColors.surfaceElevated,
            contentColor = filterToggleContentColor,
            border = BorderStroke(
                AppComponentTokens.CardBorderWidth,
                if (activeFilterCount > 0) appColors.accent else appColors.controlBorder,
            ),
            modifier = Modifier
                .heightIn(min = AppComponentTokens.TouchTarget)
                .semantics { stateDescription = filterToggleState },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.FilterList,
                    contentDescription = null,
                    tint = filterToggleContentColor,
                    modifier = Modifier.size(AppIconSize.s18),
                )
                Spacer(Modifier.width(Spacing.s8))
                Text(
                    text = filterToggleLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = filterToggleContentColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        if (filtersExpanded) {
            Spacer(Modifier.height(Spacing.s8))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.s8),
            ) {
                if (tags.isNotEmpty() || selectedTagId != null) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s8),
                    ) {
                        TagFilterChip(
                            tags = tags,
                            selectedTagId = selectedTagId,
                            onTagFilterChange = onTagFilterChange,
                        )
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s8),
                ) {
                    Text(
                        text = playbackGroupLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = appColors.textTertiary,
                    )
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup()
                            .semantics { contentDescription = playbackGroupLabel },
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s8),
                    ) {
                        PlaybackFilter.entries.forEach { filter ->
                            ChoiceChip(
                                text = playbackFilterLabel(filter),
                                selected = playbackFilter == filter,
                                onClick = { onPlaybackFilterChange(filter) },
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s8),
                ) {
                    Text(
                        text = mediaTypeGroupLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = appColors.textTertiary,
                    )
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup()
                            .semantics { contentDescription = mediaTypeGroupLabel },
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s8),
                    ) {
                        MediaTypeFilter.entries.forEach { filter ->
                            ChoiceChip(
                                text = mediaTypeFilterLabel(filter),
                                selected = mediaTypeFilter == filter,
                                onClick = { onMediaTypeFilterChange(filter) },
                            )
                        }
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s8),
                ) {
                    FilterToggleChip(
                        text = stringResource(R.string.folder_filter_favorites),
                        checked = onlyFavorites,
                        onCheckedChange = onOnlyFavoritesChange,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ActiveFiltersSummaryRow(
    playbackFilter: PlaybackFilter,
    mediaTypeFilter: MediaTypeFilter,
    onlyFavorites: Boolean,
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedTagName = tags.firstOrNull { tag -> tag.id == selectedTagId }?.name
    val parts = mutableListOf<String>()
    if (playbackFilter != PlaybackFilter.ALL) parts += playbackFilterLabel(playbackFilter)
    if (mediaTypeFilter != MediaTypeFilter.ALL) parts += mediaTypeFilterLabel(mediaTypeFilter)
    if (onlyFavorites) parts += stringResource(R.string.folder_filter_favorites)
    if (selectedTagName != null) {
        parts += stringResource(R.string.folder_filter_summary_tag_format, selectedTagName)
    }
    if (parts.isEmpty()) return
    val separator = stringResource(R.string.folder_filter_summary_separator)
    val summary = stringResource(
        R.string.folder_filter_summary_format,
        parts.joinToString(separator),
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.s4),
    ) {
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        AppTextButton(
            onClick = onClearFilters,
            modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
        ) {
            Text(
                text = stringResource(R.string.folder_clear_filters),
                style = MaterialTheme.typography.labelMedium,
                color = appColors.accent,
            )
        }
    }
}

@Composable
internal fun PlayQueueMenu(
    mediaCount: Int,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onExportPlaylist: () -> Unit,
    onImportPlaylist: () -> Unit,
    exportInProgress: Boolean = false,
    importInProgress: Boolean = false,
    triggerFocusRequester: FocusRequester? = null,
) {
    val hasMedia = mediaCount > 0
    var menuExpanded by remember { mutableStateOf(false) }
    val menuTriggerRequester = triggerFocusRequester ?: remember { FocusRequester() }
    val queueStateDescription = pluralStringResource(
        R.plurals.folder_play_queue_state_description,
        mediaCount,
        mediaCount,
    )
    val queueContentDescription = stringResource(R.string.folder_play_queue_content_description)
    val playAllStateDescription = pluralStringResource(
        R.plurals.folder_play_all_state_description,
        mediaCount,
        mediaCount,
    )
    val shuffleAllStateDescription = pluralStringResource(
        R.plurals.folder_shuffle_all_state_description,
        mediaCount,
        mediaCount,
    )
    val exportStateDescription = if (exportInProgress) {
        stringResource(R.string.folder_export_playlist_state_exporting)
    } else {
        pluralStringResource(
            R.plurals.folder_export_playlist_state_description,
            mediaCount,
            mediaCount,
        )
    }
    val importStateDescription = if (importInProgress) {
        stringResource(R.string.folder_import_playlist_state_importing)
    } else {
        stringResource(R.string.folder_import_playlist_state_description)
    }
    Box {
        AppFocusIconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier
                .size(AppComponentTokens.IconButtonSize)
                .focusRequester(menuTriggerRequester)
                .semantics {
                    stateDescription = queueStateDescription
                },
        ) {
            Icon(
                imageVector = AppIcons.PlaylistPlay,
                contentDescription = queueContentDescription,
                tint = appColors.accent,
            )
        }
        AppDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            returnFocusRequester = menuTriggerRequester,
        ) {
            AppDropdownMenuItem(
                enabled = hasMedia,
                modifier = Modifier
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .semantics { stateDescription = playAllStateDescription },
                text = {
                    Text(
                        text = stringResource(R.string.folder_play_all),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasMedia) appColors.textPrimary else appColors.textTertiary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.PlaylistPlay,
                        contentDescription = null,
                        tint = if (hasMedia) appColors.textSecondary else appColors.textTertiary,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onPlayAll()
                },
            )
            AppDropdownMenuItem(
                enabled = hasMedia,
                modifier = Modifier
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .semantics { stateDescription = shuffleAllStateDescription },
                text = {
                    Text(
                        text = stringResource(R.string.folder_shuffle_all),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasMedia) appColors.textPrimary else appColors.textTertiary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.Shuffle,
                        contentDescription = null,
                        tint = if (hasMedia) appColors.textSecondary else appColors.textTertiary,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onShuffleAll()
                },
            )
            AppDropdownMenuItem(
                enabled = hasMedia && !exportInProgress,
                modifier = Modifier
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .semantics { stateDescription = exportStateDescription },
                text = {
                    Text(
                        text = pluralStringResource(
                            R.plurals.folder_export_playlist_format,
                            mediaCount,
                            mediaCount,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasMedia && !exportInProgress) appColors.textPrimary else appColors.textTertiary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.FileDownload,
                        contentDescription = null,
                        tint = if (hasMedia && !exportInProgress) appColors.textSecondary else appColors.textTertiary,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onExportPlaylist()
                },
            )
            AppDropdownMenuItem(
                enabled = !importInProgress,
                modifier = Modifier
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .semantics { stateDescription = importStateDescription },
                text = {
                    Text(
                        text = stringResource(R.string.folder_import_playlist),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (importInProgress) appColors.textTertiary else appColors.textPrimary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.FileUpload,
                        contentDescription = null,
                        tint = if (importInProgress) appColors.textTertiary else appColors.textSecondary,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onImportPlaylist()
                },
            )
        }
    }
}

@Composable
internal fun SelectionActionBar(
    summary: MediaSelectionSummary,
    desiredFavorite: Boolean?,
    onToggleSelectAll: () -> Unit,
    onSetFavorite: (Boolean) -> Unit,
    onRequestRename: () -> Unit,
    onRequestTags: () -> Unit,
    onRequestMarkWatched: () -> Unit,
    onRequestMarkUnwatched: () -> Unit,
    onRequestHide: () -> Unit,
    onRequestRemove: () -> Unit,
    selectAllFocusRequester: FocusRequester? = null,
    tagsFocusRequester: FocusRequester? = null,
    moreActionsFocusRequester: FocusRequester? = null,
    removeFocusRequester: FocusRequester? = null,
    renameFocusRequester: FocusRequester? = null,
) {
    val renameStateDescription = stringResource(R.string.folder_rename_selected_state_description)
    val renameContentDescription = stringResource(R.string.folder_rename_title_content_description)
    val tagsStateDescription = pluralStringResource(
        R.plurals.folder_tags_selected_state_description,
        summary.selectedCount,
        summary.selectedCount,
    )
    val tagsContentDescription = stringResource(R.string.folder_tags_content_description)
    val watchedStateDescription = pluralStringResource(
        R.plurals.folder_mark_watched_selected_state_description,
        summary.selectedCount,
        summary.selectedCount,
    )
    val watchedContentDescription = stringResource(R.string.folder_mark_watched_content_description)
    val unwatchedStateDescription = pluralStringResource(
        R.plurals.folder_mark_unwatched_selected_state_description,
        summary.selectedCount,
        summary.selectedCount,
    )
    val unwatchedContentDescription = stringResource(R.string.folder_mark_unwatched_content_description)
    val hideStateDescription = pluralStringResource(
        R.plurals.folder_hide_selected_state_description,
        summary.selectedCount,
        summary.selectedCount,
    )
    val hideContentDescription = stringResource(R.string.folder_hide_content_description)
    val removeStateDescription = pluralStringResource(
        R.plurals.folder_remove_selected_state_description,
        summary.selectedCount,
        summary.selectedCount,
    )
    val removeContentDescription = stringResource(R.string.folder_remove_content_description)
    val moreActionsContentDescription = stringResource(R.string.folder_more_actions)
    val selectionCountDescription = pluralStringResource(
        R.plurals.folder_selected_count_title,
        summary.selectedCount,
        summary.selectedCount,
    )
    var moreExpanded by remember { mutableStateOf(false) }
    val moreMenuTriggerRequester = moreActionsFocusRequester ?: remember { FocusRequester() }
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
                text = if (summary.allSelected) {
                    stringResource(R.string.folder_deselect_all)
                } else {
                    stringResource(R.string.folder_select_all)
                },
                style = MaterialTheme.typography.labelLarge,
                color = appColors.accent,
            )
        }
        Spacer(Modifier.width(AppSpacing.controlGap))
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            ) {
            if (summary.totalDurationMs > 0L) {
                Text(
                    text = stringResource(
                        R.string.folder_selected_total_duration,
                        formatDuration(summary.totalDurationMs),
                    ),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = appColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (desiredFavorite != null) {
                AppPrimaryButton(
                    text = if (desiredFavorite) {
                        stringResource(R.string.folder_favorite_selected)
                    } else {
                        stringResource(R.string.folder_unfavorite_selected)
                    },
                    leadingIcon = if (desiredFavorite) AppIcons.Star else AppIcons.StarBorder,
                    onClick = { onSetFavorite(desiredFavorite) },
                )
            }
            if (summary.selectedCount == 1) {
                AppFocusIconButton(
                    onClick = onRequestRename,
                    modifier = Modifier
                        .size(AppComponentTokens.IconButtonSize)
                        .then(
                            if (renameFocusRequester != null) {
                                Modifier.focusRequester(renameFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                        .semantics {
                            stateDescription = renameStateDescription
                        },
                ) {
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = renameContentDescription,
                        tint = appColors.textPrimary,
                    )
                }
            }
            AppFocusIconButton(
                onClick = onRequestTags,
                enabled = summary.selectedCount > 0,
                modifier = Modifier
                    .then(
                        if (tagsFocusRequester != null) {
                            Modifier.focusRequester(tagsFocusRequester)
                        } else {
                            Modifier
                        },
                    )
                    .semantics {
                        stateDescription = tagsStateDescription
                    },
            ) {
                Icon(
                    imageVector = AppIcons.Sell,
                    contentDescription = tagsContentDescription,
                    tint = if (summary.selectedCount > 0) appColors.textPrimary else appColors.textTertiary,
                )
            }
            Box {
                val hasSelection = summary.selectedCount > 0
                AppFocusIconButton(
                    onClick = { moreExpanded = true },
                    enabled = hasSelection,
                    modifier = Modifier.focusRequester(moreMenuTriggerRequester),
                ) {
                    Icon(
                        imageVector = AppIcons.MoreVert,
                        contentDescription = moreActionsContentDescription,
                        tint = if (hasSelection) appColors.textPrimary else appColors.textTertiary,
                    )
                }
                AppDropdownMenu(
                    expanded = moreExpanded,
                    onDismissRequest = { moreExpanded = false },
                    returnFocusRequester = moreMenuTriggerRequester,
                ) {
                    AppDropdownMenuItem(
                        enabled = hasSelection,
                        modifier = Modifier
                            .heightIn(min = AppComponentTokens.TouchTarget)
                            .semantics { stateDescription = watchedStateDescription },
                        text = {
                            Text(
                                text = watchedContentDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasSelection) appColors.textPrimary else appColors.textTertiary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = AppIcons.CheckCircle,
                                contentDescription = null,
                                tint = if (hasSelection) appColors.textSecondary else appColors.textTertiary,
                                modifier = Modifier.size(AppIconSize.s20),
                            )
                        },
                        onClick = {
                            moreExpanded = false
                            onRequestMarkWatched()
                        },
                    )
                    AppDropdownMenuItem(
                        enabled = hasSelection,
                        modifier = Modifier
                            .heightIn(min = AppComponentTokens.TouchTarget)
                            .semantics { stateDescription = unwatchedStateDescription },
                        text = {
                            Text(
                                text = unwatchedContentDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasSelection) appColors.textPrimary else appColors.textTertiary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = AppIcons.Replay,
                                contentDescription = null,
                                tint = if (hasSelection) appColors.textSecondary else appColors.textTertiary,
                                modifier = Modifier.size(AppIconSize.s20),
                            )
                        },
                        onClick = {
                            moreExpanded = false
                            onRequestMarkUnwatched()
                        },
                    )
                    AppDropdownMenuItem(
                        enabled = hasSelection,
                        modifier = Modifier
                            .heightIn(min = AppComponentTokens.TouchTarget)
                            .semantics { stateDescription = hideStateDescription },
                        text = {
                            Text(
                                text = hideContentDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasSelection) appColors.textPrimary else appColors.textTertiary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = AppIcons.VisibilityOff,
                                contentDescription = null,
                                tint = if (hasSelection) appColors.textSecondary else appColors.textTertiary,
                                modifier = Modifier.size(AppIconSize.s20),
                            )
                        },
                        onClick = {
                            moreExpanded = false
                            onRequestHide()
                        },
                    )
                }
            }
        }
        AppFocusIconButton(
            onClick = onRequestRemove,
            enabled = summary.selectedCount > 0,
            modifier = Modifier
                .then(
                    if (removeFocusRequester != null) {
                        Modifier.focusRequester(removeFocusRequester)
                    } else {
                        Modifier
                    },
                )
                .semantics {
                    stateDescription = removeStateDescription
                },
        ) {
            Icon(
                imageVector = AppIcons.DeleteOutline,
                contentDescription = removeContentDescription,
                tint = if (summary.selectedCount > 0) appColors.error else appColors.textTertiary,
            )
        }
    }
}

@Composable
internal fun RemoveSelectedMediaDialog(
    selectedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
    mediaTitle: String? = null,
) {
    val dialogTitle = if (mediaTitle != null) {
        stringResource(R.string.folder_remove_single_dialog_title, mediaTitle)
    } else {
        stringResource(R.string.folder_remove_dialog_title)
    }
    val dialogMessage = if (mediaTitle != null) {
        stringResource(R.string.folder_remove_single_dialog_message, mediaTitle)
    } else {
        pluralStringResource(
            R.plurals.folder_remove_dialog_message,
            selectedCount,
            selectedCount,
        )
    }
    val confirmStateDescription = if (mediaTitle != null) {
        stringResource(R.string.folder_remove_single_dialog_confirm_state_description, mediaTitle)
    } else {
        pluralStringResource(
            R.plurals.folder_remove_dialog_confirm_state_description,
            selectedCount,
            selectedCount,
        )
    }
    val confirmText = stringResource(R.string.folder_remove_confirm)
    val cancelText = stringResource(R.string.folder_cancel)
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.DISMISS,
        returnFocusRequester = returnFocusRequester,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = dialogMessage,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                modifier = Modifier.semantics {
                    stateDescription = confirmStateDescription
                },
            ) {
                Text(confirmText, color = appColors.error)
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss) {
                Text(cancelText, color = appColors.textSecondary)
            }
        },
    )
}

@Composable
internal fun MarkUnwatchedConfirmDialog(
    selectedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    val dialogTitle = stringResource(R.string.folder_mark_unwatched_dialog_title)
    val dialogMessage = pluralStringResource(
        R.plurals.folder_mark_unwatched_dialog_message,
        selectedCount,
        selectedCount,
    )
    val confirmStateDescription = pluralStringResource(
        R.plurals.folder_mark_unwatched_dialog_confirm_state_description,
        selectedCount,
        selectedCount,
    )
    val confirmText = stringResource(R.string.folder_mark_unwatched_confirm)
    val cancelText = stringResource(R.string.folder_cancel)
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.DISMISS,
        returnFocusRequester = returnFocusRequester,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = dialogMessage,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = Spacing.s48)
                    .semantics {
                        stateDescription = confirmStateDescription
                    },
            ) {
                Text(confirmText, color = appColors.error)
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Spacing.s48),
            ) {
                Text(cancelText, color = appColors.textSecondary)
            }
        },
    )
}

@Composable
internal fun MarkWatchedConfirmDialog(
    selectedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    val dialogTitle = stringResource(R.string.folder_mark_watched_dialog_title)
    val dialogMessage = pluralStringResource(
        R.plurals.folder_mark_watched_dialog_message,
        selectedCount,
        selectedCount,
    )
    val confirmStateDescription = pluralStringResource(
        R.plurals.folder_mark_watched_dialog_confirm_state_description,
        selectedCount,
        selectedCount,
    )
    val confirmText = stringResource(R.string.folder_mark_watched_confirm)
    val cancelText = stringResource(R.string.folder_cancel)
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.DISMISS,
        returnFocusRequester = returnFocusRequester,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = dialogMessage,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = Spacing.s48)
                    .semantics {
                        stateDescription = confirmStateDescription
                    },
            ) {
                Text(confirmText, color = appColors.error)
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Spacing.s48),
            ) {
                Text(cancelText, color = appColors.textSecondary)
            }
        },
    )
}
