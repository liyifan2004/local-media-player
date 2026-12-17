/*
[INPUT]: 依赖 Compose foundation（horizontalScroll/rememberScrollState/background/布局）、Material3（DropdownMenu/DropdownMenuItem/Icon/Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppFocusIconButton、AppTextButton、ChoiceChip、AppPrimaryButton）、图标（Check/DeleteOutline/Edit/FileDownload/FileUpload/PlayArrow/PlaylistPlay/Sell/Shuffle/Star/StarBorder）、semantics（paneTitle/liveRegion/stateDescription）、TextOverflow、pluralStringResource/stringResource 与 R.string/R.plurals 的 folder_* 字符串资源；依赖 ui.theme、domain（MediaSortField、SortDirection、PlaybackFilter、MediaTypeFilter、MediaSelectionSummary、TagSummary）；焦点控件复用 ui.components 的 AppFocusIconButton、AppTextButton；危险确认弹窗经 AppAlertDialog 默认聚焦取消
[OUTPUT]: 导出可组合 sortFieldLabelText、sortDirectionLabelText、SortMenuOption、PlayQueueMenu、FilterChipsRow、ActiveFiltersSummaryRow、SelectionActionBar、RemoveSelectedMediaDialog、MarkUnwatchedConfirmDialog；文件内私有可组合 playbackFilterLabel、mediaTypeFilterLabel、TagFilterChip、TagFilterMenuOption
[POS]: ui/folder 的页头与批量操作控件层。PlayQueueMenu 始终渲染入口，使用 PlaylistPlay 图标，可见媒体为空时禁用播放全部/随机播放/导出并保留「导入 M3U 播放列表」，导出项与队列状态文案按可见条数使用复数资源；筛选芯片行以 playable/type 分组添加 selectableGroup，独立收藏开关芯片复用 FolderToggleChip 经 toggleable 提供 Switch 角色且不重复 stateDescription，标签筛选触发芯片使用 Button 角色并排在筛选行首位且 stateDescription 仅保留操作提示，另提供 ActiveFiltersSummaryRow 在标题栏下方常驻展示当前筛选摘要与一键清除；多选操作栏保留收藏、编辑标题、标签与错误色移除按钮（支持外部焦点 requester），移除按钮固定在横向滚动区外始终可见，将标记已播完/未播放与隐藏收进「更多操作」下拉菜单，操作栏以 liveRegion 播报而非 paneTitle；确认弹窗经 AppAlertDialog 并显式设置 containerColor，仅正文保留单一 liveRegion，数量与状态描述使用复数资源，移除/未播放确认按钮保留 stateDescription；PlayQueueMenu、标签筛选芯片与多选更多菜单关闭后经 returnFocusRequester 归还触发控件焦点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.components.AppDropdownMenu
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
    DropdownMenuItem(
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

@Composable
private fun TagFilterMenuOption(
    text: String,
    trailingText: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) appColors.accent else appColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (trailingText != null) {
                    Spacer(Modifier.width(Spacing.s8))
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textTertiary,
                    )
                }
            }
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

@Composable
private fun TagFilterChip(
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onTagFilterChange: (Long?) -> Unit,
) {
    if (tags.isEmpty() && selectedTagId == null) return
    val selectedTag = tags.firstOrNull { tag -> tag.id == selectedTagId }
    var menuExpanded by remember { mutableStateOf(false) }
    val menuTriggerRequester = remember { FocusRequester() }
    val chipText = if (selectedTag != null) {
        stringResource(R.string.folder_tag_chip_with_name, selectedTag.name)
    } else {
        stringResource(R.string.folder_tag_chip_empty)
    }
    val chipStateDescription = stringResource(R.string.folder_tag_state_hint)
    Box {
        ChoiceChip(
            text = chipText,
            selected = selectedTag != null,
            onClick = { menuExpanded = true },
            role = Role.Button,
            modifier = Modifier
                .heightIn(min = AppComponentTokens.TouchTarget)
                .focusRequester(menuTriggerRequester)
                .semantics {
                    stateDescription = chipStateDescription
                },
        )
        AppDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            returnFocusRequester = menuTriggerRequester,
        ) {
            TagFilterMenuOption(
                text = stringResource(R.string.folder_all_tags),
                trailingText = null,
                selected = selectedTagId == null,
                onClick = {
                    menuExpanded = false
                    onTagFilterChange(null)
                },
            )
            tags.forEach { tag ->
                TagFilterMenuOption(
                    text = tag.name,
                    trailingText = pluralStringResource(
                        R.plurals.folder_count_format,
                        tag.mediaCount,
                        tag.mediaCount,
                    ),
                    selected = tag.id == selectedTagId,
                    onClick = {
                        menuExpanded = false
                        onTagFilterChange(tag.id)
                    },
                )
            }
        }
    }
}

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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                bottom = Spacing.s8,
            ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tags.isNotEmpty() || selectedTagId != null) {
            TagFilterChip(
                tags = tags,
                selectedTagId = selectedTagId,
                onTagFilterChange = onTagFilterChange,
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = Spacing.s4)
                    .width(AppComponentTokens.CardBorderWidth)
                    .height(Spacing.s20)
                    .background(appColors.borderSubtle),
            )
        }
        Text(
            text = stringResource(R.string.folder_filter_group_playback),
            style = MaterialTheme.typography.labelMedium,
            color = appColors.textTertiary,
        )
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlaybackFilter.entries.forEach { filter ->
                ChoiceChip(
                    text = playbackFilterLabel(filter),
                    selected = playbackFilter == filter,
                    onClick = { onPlaybackFilterChange(filter) },
                )
            }
        }
        Box(
            modifier = Modifier
                .padding(horizontal = Spacing.s4)
                .width(AppComponentTokens.CardBorderWidth)
                .height(Spacing.s20)
                .background(appColors.borderSubtle),
        )
        Text(
            text = stringResource(R.string.folder_filter_group_type),
            style = MaterialTheme.typography.labelMedium,
            color = appColors.textTertiary,
        )
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaTypeFilter.entries.forEach { filter ->
                ChoiceChip(
                    text = mediaTypeFilterLabel(filter),
                    selected = mediaTypeFilter == filter,
                    onClick = { onMediaTypeFilterChange(filter) },
                )
            }
        }
        Box(
            modifier = Modifier
                .padding(horizontal = Spacing.s4)
                .width(AppComponentTokens.CardBorderWidth)
                .height(Spacing.s20)
                .background(appColors.borderSubtle),
        )
        FolderToggleChip(
            label = stringResource(R.string.folder_filter_favorites),
            checked = onlyFavorites,
            onCheckedChange = onOnlyFavoritesChange,
        )
    }
}

@Composable
internal fun FolderToggleChip(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (checked) appColors.accent else appColors.surfaceElevated)
            .then(
                if (checked) {
                    Modifier
                } else {
                    Modifier.border(AppComponentTokens.CardBorderWidth, appColors.controlBorder, shape)
                },
            )
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .widthIn(min = AppComponentTokens.ChipMinWidth)
            .heightIn(min = AppComponentTokens.ChipMinHeight)
            .padding(horizontal = Spacing.s16, vertical = Spacing.s8),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
            color = if (checked) appColors.onAccent else appColors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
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
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                bottom = Spacing.s4,
            ),
        verticalAlignment = Alignment.CenterVertically,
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
) {
    val hasMedia = mediaCount > 0
    var menuExpanded by remember { mutableStateOf(false) }
    val menuTriggerRequester = remember { FocusRequester() }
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
            DropdownMenuItem(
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
            DropdownMenuItem(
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
            DropdownMenuItem(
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
            DropdownMenuItem(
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
    var moreExpanded by remember { mutableStateOf(false) }
    val moreMenuTriggerRequester = remember { FocusRequester() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                bottom = Spacing.s8,
            )
            .semantics { liveRegion = LiveRegionMode.Polite },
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
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
                    DropdownMenuItem(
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
                    DropdownMenuItem(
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
                    DropdownMenuItem(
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
            modifier = Modifier.semantics {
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
) {
    val dialogTitle = stringResource(R.string.folder_remove_dialog_title)
    val dialogMessage = pluralStringResource(
        R.plurals.folder_remove_dialog_message,
        selectedCount,
        selectedCount,
    )
    val confirmStateDescription = pluralStringResource(
        R.plurals.folder_remove_dialog_confirm_state_description,
        selectedCount,
        selectedCount,
    )
    val confirmText = stringResource(R.string.folder_remove_confirm)
    val cancelText = stringResource(R.string.folder_cancel)
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.DISMISS,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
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
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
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
