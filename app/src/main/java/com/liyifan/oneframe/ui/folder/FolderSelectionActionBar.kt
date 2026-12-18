/*
[INPUT]: 依赖 Compose foundation/layout/FlowRow、Material3（Icon/Text）、ui.components（AppFocusIconButton、AppPrimaryButton、AppTextButton、AppDropdownMenu、AppDropdownMenuItem）、semantics（contentDescription/liveRegion/stateDescription）、pluralStringResource/stringResource、ui.formatDuration、ui.theme（AppComponentTokens、AppIconSize、AppIcons、AppSpacing、Spacing、appColors、tabular）与 R.string/R.plurals 的 folder_* 资源；依赖 domain.MediaSelectionSummary
[OUTPUT]: 导出 internal 可组合 SelectionActionBar
[POS]: ui/folder 的多选批量操作栏。以独立 contentDescription（已选数量）加 liveRegion 播报，保留全选文字按钮、等宽数字总时长 48dp 居中容器、收藏、编辑标题、标签与更多操作菜单（标记已播完/未播放与隐藏），移除按钮固定行尾始终可见；操作区在权重 FlowRow 内自动换行并保持 8dp 间距，菜单与弹窗关闭后经 returnFocusRequester 归还触发焦点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.MediaSelectionSummary
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.components.AppDropdownMenuItem
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

@OptIn(ExperimentalLayoutApi::class)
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
                color = appColors.accent,
            )
        }
        Spacer(Modifier.width(AppSpacing.controlGap))
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        ) {
            if (summary.totalDurationMs > 0L) {
                Box(
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                    contentAlignment = Alignment.Center,
                ) {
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
