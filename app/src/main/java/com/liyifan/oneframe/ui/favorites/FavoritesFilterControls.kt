/*
[INPUT]: 依赖 Compose foundation（layout）、Material3（Box/DropdownMenu/DropdownMenuItem/HorizontalDivider/Icon/IconButton/MaterialTheme/Text）、图标（Check/Sort/PlayArrow/PlaylistPlay/Shuffle/FileDownload）、semantics（stateDescription）、ui.focus（FocusRequester/focusRequester）、runtime（LaunchedEffect）、ui.res.stringResource 与 R.string 的 favorites_* 字符串资源；依赖 ui.components.ChoiceChip、ui.theme（Spacing、appColors）、domain（MediaSortField、SortDirection、TagSummary）；焦点控件复用 ui.components 的 AppFocusIconButton
[OUTPUT]: 导出 internal FavoritesTagFilterChip、FavoritesSortMenu、FavoritesPlayQueueMenu（Compose 文案取自 favorites_* 字符串资源），保留非 Composable 排序文案函数 sortFieldLabel、sortDirectionLabel、sortStateDescription
[POS]: ui/favorites 的标签筛选、排序与播放菜单控件层。FavoritesTagFilterChip 是 48dp Role.Button 标签下拉芯片（选中显示「标签：名称」，stateDescription 仅保留「点按打开标签菜单」操作提示，菜单含全部标签与各标签复数媒体数、Check 高亮、无标签时隐藏，经 returnFocusRequester 归还焦点）；FavoritesSortMenu 是 48dp 排序图标按钮与五字段加升降序 DropdownMenu（Check 高亮、48dp 项高、stateDescription 描述当前排序），可见文案与无障碍描述取自 favorites_* 字符串资源；FavoritesPlayQueueMenu 是顶栏 48dp 强调色 PlayArrow 入口与「播放全部」「随机播放」「导出 M3U 播放列表」「清除全部收藏」DropdownMenu（导出中禁用并更新 stateDescription，带当前可见数量语义；按 libraryCount 判断渲染，可见收藏为空时隐藏播放/随机/导出但保留清除全部收藏）；各下拉菜单关闭后把焦点归还触发芯片或图标按钮；只接受状态与回调，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.AppComponentTokens

internal fun sortFieldLabel(field: MediaSortField): String = when (field) {
    MediaSortField.NAME -> "名称"
    MediaSortField.ADDED_AT -> "添加时间"
    MediaSortField.DURATION -> "时长"
    MediaSortField.SIZE -> "文件大小"
    MediaSortField.PROGRESS -> "观看进度"
}

internal fun sortDirectionLabel(direction: SortDirection): String = when (direction) {
    SortDirection.ASC -> "升序"
    SortDirection.DESC -> "降序"
}

internal fun sortStateDescription(field: MediaSortField, direction: SortDirection): String =
    "按${sortFieldLabel(field)}${sortDirectionLabel(direction)}"

@Composable
private fun sortFieldLabelText(field: MediaSortField): String = stringResource(
    when (field) {
        MediaSortField.NAME -> R.string.favorites_sort_field_name
        MediaSortField.ADDED_AT -> R.string.favorites_sort_field_added_at
        MediaSortField.DURATION -> R.string.favorites_sort_field_duration
        MediaSortField.SIZE -> R.string.favorites_sort_field_size
        MediaSortField.PROGRESS -> R.string.favorites_sort_field_progress
    },
)

@Composable
private fun sortDirectionLabelText(direction: SortDirection): String = stringResource(
    when (direction) {
        SortDirection.ASC -> R.string.favorites_sort_direction_asc
        SortDirection.DESC -> R.string.favorites_sort_direction_desc
    },
)



@Composable
internal fun FavoritesTagFilterChip(
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onTagFilterChange: (Long?) -> Unit,
) {
    if (tags.isEmpty() && selectedTagId == null) return
    val selectedTag = tags.firstOrNull { tag -> tag.id == selectedTagId }
    var menuExpanded by remember { mutableStateOf(false) }
    val triggerFocusRequester = remember { FocusRequester() }
    val chipText = if (selectedTag != null) {
        stringResource(R.string.favorites_tag_chip_label_with_name, selectedTag.name)
    } else {
        stringResource(R.string.favorites_tag_chip_label)
    }
    val chipStateDescription = stringResource(R.string.favorites_tag_state_hint)
    Box {
        ChoiceChip(
            text = chipText,
            selected = selectedTag != null,
            onClick = { menuExpanded = true },
            role = Role.Button,
            modifier = Modifier
                .heightIn(min = AppComponentTokens.TouchTarget)
                .focusRequester(triggerFocusRequester)
                .semantics {
                    stateDescription = chipStateDescription
                },
            shape = MaterialTheme.shapes.small,
        )
        AppDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            returnFocusRequester = triggerFocusRequester,
        ) {
            FavoritesTagMenuOption(
                text = stringResource(R.string.favorites_all_tags),
                trailingText = null,
                selected = selectedTagId == null,
                onClick = {
                    menuExpanded = false
                    onTagFilterChange(null)
                },
            )
            tags.forEach { tag ->
                FavoritesTagMenuOption(
                    text = tag.name,
                    trailingText = pluralStringResource(
                        R.plurals.favorites_tag_item_count,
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
private fun FavoritesTagMenuOption(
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
                        contentDescription = stringResource(R.string.favorites_selected),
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
internal fun FavoritesSortMenu(
    sortField: MediaSortField,
    sortDirection: SortDirection,
    onSortFieldChange: (MediaSortField) -> Unit,
    onSortDirectionChange: (SortDirection) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val triggerFocusRequester = remember { FocusRequester() }
    val description = stringResource(
        R.string.favorites_sort_state_description,
        sortFieldLabelText(sortField),
        sortDirectionLabelText(sortDirection),
    )
    Box {
        AppFocusIconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier
                .size(AppComponentTokens.IconButtonSize)
                .focusRequester(triggerFocusRequester)
                .semantics { stateDescription = description },
        ) {
            Icon(
                imageVector = AppIcons.Sort,
                contentDescription = stringResource(R.string.favorites_sort_content_description),
                tint = appColors.textSecondary,
            )
        }
        AppDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            returnFocusRequester = triggerFocusRequester,
        ) {
            MediaSortField.entries.forEach { field ->
                FavoritesSortMenuOption(
                    text = sortFieldLabelText(field),
                    selected = sortField == field,
                    onClick = {
                        menuExpanded = false
                        onSortFieldChange(field)
                    },
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = Spacing.s4),
                color = appColors.borderSubtle,
            )
            SortDirection.entries.forEach { direction ->
                FavoritesSortMenuOption(
                    text = sortDirectionLabelText(direction),
                    selected = sortDirection == direction,
                    onClick = {
                        menuExpanded = false
                        onSortDirectionChange(direction)
                    },
                )
            }
        }
    }
}

@Composable
private fun FavoritesSortMenuOption(
    text: String,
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
                )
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
                        contentDescription = stringResource(R.string.favorites_selected),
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
internal fun FavoritesPlayQueueMenu(
    mediaCount: Int,
    libraryCount: Int = mediaCount,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onExportPlaylist: () -> Unit,
    exportInProgress: Boolean = false,
    onClearAll: (() -> Unit)? = null,
) {
    if (libraryCount <= 0) return
    val hasVisibleFavorites = mediaCount > 0
    var menuExpanded by remember { mutableStateOf(false) }
    val triggerFocusRequester = remember { FocusRequester() }
    val queueStateDescription = pluralStringResource(
        R.plurals.favorites_play_queue_state_description,
        mediaCount,
        mediaCount,
    )
    val playAllStateDescription = pluralStringResource(
        R.plurals.favorites_play_all_state_description,
        mediaCount,
        mediaCount,
    )
    val shuffleAllStateDescription = pluralStringResource(
        R.plurals.favorites_shuffle_all_state_description,
        mediaCount,
        mediaCount,
    )
    val exportStateDescription = if (exportInProgress) {
        stringResource(R.string.favorites_export_playlist_state_exporting)
    } else {
        pluralStringResource(
            R.plurals.favorites_export_playlist_state_description,
            mediaCount,
            mediaCount,
        )
    }
    Box {
        AppFocusIconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier
                .size(AppComponentTokens.IconButtonSize)
                .focusRequester(triggerFocusRequester)
                .semantics {
                    stateDescription = queueStateDescription
                },
        ) {
            Icon(
                imageVector = AppIcons.PlayArrow,
                contentDescription = stringResource(
                    R.string.favorites_play_queue_content_description,
                ),
                tint = appColors.accent,
            )
        }
        AppDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            returnFocusRequester = triggerFocusRequester,
        ) {
            if (hasVisibleFavorites) {
                DropdownMenuItem(
                    modifier = Modifier
                        .heightIn(min = AppComponentTokens.TouchTarget)
                        .semantics { stateDescription = playAllStateDescription },
                    text = {
                        Text(
                            text = stringResource(R.string.favorites_play_all),
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textPrimary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.PlaylistPlay,
                            contentDescription = null,
                            tint = appColors.textSecondary,
                            modifier = Modifier.size(AppIconSize.s20),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onPlayAll()
                    },
                )
                DropdownMenuItem(
                    modifier = Modifier
                        .heightIn(min = AppComponentTokens.TouchTarget)
                        .semantics { stateDescription = shuffleAllStateDescription },
                    text = {
                        Text(
                            text = stringResource(R.string.favorites_shuffle_all),
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textPrimary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.Shuffle,
                            contentDescription = null,
                            tint = appColors.textSecondary,
                            modifier = Modifier.size(AppIconSize.s20),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onShuffleAll()
                    },
                )
                DropdownMenuItem(
                    enabled = !exportInProgress,
                    modifier = Modifier
                        .heightIn(min = AppComponentTokens.TouchTarget)
                        .semantics { stateDescription = exportStateDescription },
                    text = {
                        Text(
                            text = stringResource(R.string.favorites_export_playlist),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (exportInProgress) {
                                appColors.textTertiary
                            } else {
                                appColors.textPrimary
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.FileDownload,
                            contentDescription = null,
                            tint = if (exportInProgress) {
                                appColors.textTertiary
                            } else {
                                appColors.textSecondary
                            },
                            modifier = Modifier.size(AppIconSize.s20),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onExportPlaylist()
                    },
                )
            }
            if (onClearAll != null) {
                if (hasVisibleFavorites) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = Spacing.s4),
                        color = appColors.borderSubtle,
                    )
                }
                DropdownMenuItem(
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                    text = {
                        Text(
                            text = stringResource(R.string.favorites_clear_all_action),
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.error,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.DeleteOutline,
                            contentDescription = null,
                            tint = appColors.error,
                            modifier = Modifier.size(AppIconSize.s20),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onClearAll()
                    },
                )
            }
        }
    }
}
