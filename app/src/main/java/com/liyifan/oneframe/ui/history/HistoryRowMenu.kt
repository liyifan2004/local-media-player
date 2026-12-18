/*
[INPUT]: 依赖 Compose Material3（Icon、MaterialTheme、Text）、foundation（Box、size、heightIn）、图标 AppIcons.MoreVert/Star/StarBorder/Check/Replay/DeleteOutline/VisibilityOff、semantics（contentDescription、stateDescription）、ui.focus（FocusRequester/focusRequester）、runtime（LaunchedEffect）、ui.res.stringResource 与 R.string 的 history_* 字符串资源；依赖 ui.theme（appColors、tabular）；依赖同包 canMarkWatched、canResetProgress、rowProgressKind、HistoryRowProgressKind；焦点控件复用 ui.components 的 AppFocusIconButton
[OUTPUT]: 导出 internal 可组合函数 HistoryRowMenu（48dp 更多操作按钮 + 展开的 48dp AppDropdownMenuItem 菜单）
[POS]: ui/history 的行尾操作菜单层。HistoryRow 挂载它承载收藏/取消收藏、 「标记为已播完」（已播完禁用，由 HistoryRow 弹确认框确认后再执行）、「重置进度并移出历史」（无进度且未播完禁用，由 HistoryRow 弹确认框确认后再执行）、「隐藏此媒体」（VisibilityOff）与错误色「从历史中移除」；按钮可访问名称带媒体标题与行进度 stateDescription（全部取自字符串资源 history_*），菜单关闭后经 returnFocusRequester 归还触发按钮并回调对应动作，触发按钮 FocusRequester 可外部传入供确认弹窗归还焦点，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import com.liyifan.oneframe.ui.components.AppDropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.AppComponentTokens

@Composable
internal fun HistoryRowMenu(
    title: String,
    positionMs: Long,
    durationMs: Long,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onMarkWatched: () -> Unit,
    onResetProgress: () -> Unit,
    onHide: () -> Unit,
    onRemove: () -> Unit,
    triggerFocusRequester: FocusRequester? = null,
) {
    val markWatchedEnabled = canMarkWatched(positionMs, durationMs)
    val resetEnabled = canResetProgress(positionMs, durationMs)
    val moreActionsLabel = stringResource(R.string.history_more_actions_format, title)
    val progressStateLabel = stringResource(
        when (rowProgressKind(positionMs, durationMs)) {
            HistoryRowProgressKind.FINISHED -> R.string.history_state_finished
            HistoryRowProgressKind.IN_PROGRESS -> R.string.history_state_in_progress
            HistoryRowProgressKind.PLAYED -> R.string.history_state_played
        },
    )
    val localTriggerFocusRequester = remember { FocusRequester() }
    val resolvedTriggerFocusRequester = triggerFocusRequester ?: localTriggerFocusRequester
    Box {
        AppFocusIconButton(
            onClick = { onExpandedChange(true) },
            modifier = Modifier
                .size(AppComponentTokens.IconButtonSize)
                .focusRequester(resolvedTriggerFocusRequester)
                .semantics {
                    contentDescription = moreActionsLabel
                    stateDescription = progressStateLabel
                },
        ) {
            Icon(
                imageVector = AppIcons.MoreVert,
                contentDescription = null,
                tint = appColors.textTertiary,
                modifier = Modifier.size(AppIconSize.s24),
            )
        }
        AppDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            returnFocusRequester = resolvedTriggerFocusRequester,
        ) {
            AppDropdownMenuItem(
                modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                text = {
                    Text(
                        text = stringResource(
                            if (isFavorite) {
                                R.string.history_favorite_remove
                            } else {
                                R.string.history_favorite_add
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = appColors.textPrimary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isFavorite) AppIcons.Star else AppIcons.StarBorder,
                        contentDescription = null,
                        tint = if (isFavorite) appColors.accent else appColors.textSecondary,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                },
                onClick = {
                    onExpandedChange(false)
                    onToggleFavorite()
                },
            )
            AppDropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.history_mark_watched),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (markWatchedEnabled) {
                            appColors.textPrimary
                        } else {
                            appColors.textTertiary
                        },
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        tint = if (markWatchedEnabled) {
                            appColors.textSecondary
                        } else {
                            appColors.textTertiary
                        },
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                },
                enabled = markWatchedEnabled,
                modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                onClick = {
                    onExpandedChange(false)
                    onMarkWatched()
                },
            )
            AppDropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.history_reset_progress),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (resetEnabled) {
                            appColors.textPrimary
                        } else {
                            appColors.textTertiary
                        },
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.Replay,
                        contentDescription = null,
                        tint = if (resetEnabled) {
                            appColors.textSecondary
                        } else {
                            appColors.textTertiary
                        },
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                },
                enabled = resetEnabled,
                modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                onClick = {
                    onExpandedChange(false)
                    onResetProgress()
                },
            )
            AppDropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.history_hide_media),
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
                modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                onClick = {
                    onExpandedChange(false)
                    onHide()
                },
            )
            AppDropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.history_remove_from_history),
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
                modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                onClick = {
                    onExpandedChange(false)
                    onRemove()
                },
            )
        }
    }
}
