/*
[INPUT]: 依赖 Compose Material3（DropdownMenu、DropdownMenuItem、Icon、IconButton、MaterialTheme、Text）、foundation（Box、size、heightIn）、图标 Icons.Rounded.MoreVert/Check/Replay/DeleteOutline/VisibilityOff、semantics（contentDescription、stateDescription）、ui.res.stringResource 与 R.string 的 history_* 字符串资源；依赖 ui.theme（appColors、tabular）；依赖同包 canMarkWatched、canResetProgress、rowProgressKind、HistoryRowProgressKind
[OUTPUT]: 导出 internal 可组合函数 HistoryRowMenu（48dp 更多操作按钮 + 展开的 48dp 项菜单）
[POS]: ui/history 的行尾操作菜单层。HistoryRow 挂载它承载「标记为已看完」（已看完禁用）、「重置观看进度」（无进度且未看完禁用）、「隐藏此媒体」（VisibilityOff）与错误色「从历史中移除」；按钮带「更多操作」描述与行进度 stateDescription（全部取自字符串资源 history_*），菜单关闭后回调对应动作，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.appColors

@Composable
internal fun HistoryRowMenu(
    positionMs: Long,
    durationMs: Long,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onMarkWatched: () -> Unit,
    onResetProgress: () -> Unit,
    onHide: () -> Unit,
    onRemove: () -> Unit,
) {
    val markWatchedEnabled = canMarkWatched(positionMs, durationMs)
    val resetEnabled = canResetProgress(positionMs, durationMs)
    val moreActionsLabel = stringResource(R.string.history_more_actions)
    val progressStateLabel = stringResource(
        when (rowProgressKind(positionMs, durationMs)) {
            HistoryRowProgressKind.FINISHED -> R.string.history_state_finished
            HistoryRowProgressKind.IN_PROGRESS -> R.string.history_state_in_progress
            HistoryRowProgressKind.PLAYED -> R.string.history_state_played
        },
    )
    Box {
        IconButton(
            onClick = { onExpandedChange(true) },
            modifier = Modifier
                .size(48.dp)
                .semantics {
                    contentDescription = moreActionsLabel
                    stateDescription = progressStateLabel
                },
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = null,
                tint = appColors.textTertiary,
                modifier = Modifier.size(AppIconSize.s24),
            )
        }
        AppDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
        ) {
            DropdownMenuItem(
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
                        imageVector = Icons.Rounded.Check,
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
                modifier = Modifier.heightIn(min = 48.dp),
                onClick = {
                    onExpandedChange(false)
                    onMarkWatched()
                },
            )
            DropdownMenuItem(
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
                        imageVector = Icons.Rounded.Replay,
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
                modifier = Modifier.heightIn(min = 48.dp),
                onClick = {
                    onExpandedChange(false)
                    onResetProgress()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.history_hide_media),
                        style = MaterialTheme.typography.bodyMedium,
                        color = appColors.textPrimary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = appColors.textSecondary,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp),
                onClick = {
                    onExpandedChange(false)
                    onHide()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.history_remove_from_history),
                        style = MaterialTheme.typography.bodyMedium,
                        color = appColors.error,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = appColors.error,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp),
                onClick = {
                    onExpandedChange(false)
                    onRemove()
                },
            )
        }
    }
}
