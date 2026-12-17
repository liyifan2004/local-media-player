/*
[INPUT]: 依赖 Compose foundation（layout）、Material3（Box/DropdownMenu/DropdownMenuItem/Icon/IconButton/HorizontalDivider/MaterialTheme/Text）、图标（Sort/Check）、semantics（stateDescription）、ui.focus（FocusRequester/focusRequester）、runtime（LaunchedEffect）、ui.res.stringResource 与 R.string 搜索排序资源、domain（MediaSortField、SortDirection）；焦点控件复用 ui.components 的 AppFocusIconButton
[OUTPUT]: 导出内部 sortFieldLabel、sortDirectionLabel、sortStateDescription 可组合标签映射与 SearchSortMenu 排序菜单入口；文件内私有 SearchSortMenuOption
[POS]: ui/search 的排序控件层。SearchSortMenu 是 48dp 排序图标按钮，DropdownMenu 列出五个排序字段（每项 48dp 触达与 Check 高亮）及分隔后的升序/降序选项，图标承载当前排序状态语义（如「按名称升序」）；菜单关闭后把焦点归还排序按钮；全部用户可见文案取自字符串资源（values 默认中文、values-en 英文）。与目录页 ui/folder/FolderControls 的交互保持一致，但独立实现以隔离包边界；只接受状态与回调，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.search

import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.AppComponentTokens

@Composable
internal fun sortFieldLabel(field: MediaSortField): String = when (field) {
    MediaSortField.NAME -> stringResource(R.string.search_sort_field_name)
    MediaSortField.ADDED_AT -> stringResource(R.string.search_sort_field_added_at)
    MediaSortField.DURATION -> stringResource(R.string.search_sort_field_duration)
    MediaSortField.SIZE -> stringResource(R.string.search_sort_field_size)
    MediaSortField.PROGRESS -> stringResource(R.string.search_sort_field_progress)
}

@Composable
internal fun sortDirectionLabel(direction: SortDirection): String = when (direction) {
    SortDirection.ASC -> stringResource(R.string.search_sort_direction_asc)
    SortDirection.DESC -> stringResource(R.string.search_sort_direction_desc)
}

@Composable
internal fun sortStateDescription(field: MediaSortField, direction: SortDirection): String =
    stringResource(
        R.string.search_sort_state_description,
        sortFieldLabel(field),
        sortDirectionLabel(direction),
    )

@Composable
internal fun SearchSortMenu(
    sortField: MediaSortField,
    sortDirection: SortDirection,
    onSortFieldChange: (MediaSortField) -> Unit,
    onSortDirectionChange: (SortDirection) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var openedOnce by remember { mutableStateOf(false) }
    val triggerFocusRequester = remember { FocusRequester() }
    LaunchedEffect(menuExpanded) {
        if (menuExpanded) {
            openedOnce = true
        } else if (openedOnce) {
            runCatching { triggerFocusRequester.requestFocus() }
        }
    }
    val description = sortStateDescription(sortField, sortDirection)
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
                contentDescription = stringResource(R.string.search_sort_content_description),
                tint = appColors.textSecondary,
            )
        }
        AppDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            MediaSortField.entries.forEach { field ->
                SearchSortMenuOption(
                    text = sortFieldLabel(field),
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
                SearchSortMenuOption(
                    text = sortDirectionLabel(direction),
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
private fun SearchSortMenuOption(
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
                        contentDescription = stringResource(R.string.search_selected),
                        tint = appColors.accent,
                        modifier = Modifier.size(AppIconSize.s18),
                    )
                }
            }
        },
        onClick = onClick,
    )
}
