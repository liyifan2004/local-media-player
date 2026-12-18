/*
[INPUT]: 依赖 Compose Material3（MaterialTheme、Text、Icon）、foundation 布局（Spacer/width/size）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTextButton、MediaListRow）、图标 AppIcons.Star、ui.res.stringResource 与 R.string.history_* 资源、runtime（Composable/remember/mutableStateOf）、focus.FocusRequester、ui.semantics.heading、domain（HistoryPolicy、MediaSearchPolicy）、ui.formatDuration；依赖同包 HistoryEntry、HistoryRowMenu、HistoryRowProgressKind、rowProgressKind
[OUTPUT]: 导出 internal HistoryRow（经共享 MediaListRow 渲染历史媒体行，尾部挂 HistoryRowMenu，标记为已播完与重置进度均先经 AppAlertDialog 确认并归还行菜单触发按钮焦点）
[POS]: ui/history 的历史媒体行层。HistoryScreen 的 HistoryList 逐条调用它；标题、位置、进度文案与收藏星标经共享 MediaListRow 统一渲染，长按菜单收纳收藏/标记（经确认弹窗）/重置（经确认弹窗）/隐藏/移除，紧凑堆叠由 HistoryList 计算的 stackActions 传入，首项焦点经 mainRowModifier 挂在可点击主体行上；HistoryScreen.kt 保留页面装配、首焦与清空弹窗逻辑。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.HistoryPolicy
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.MediaListRow
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

@Composable
internal fun HistoryRow(
    entry: HistoryEntry,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMarkWatched: () -> Unit,
    onResetProgress: () -> Unit,
    onHide: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    firstEntryFocusModifier: Modifier = Modifier,
    stackActions: Boolean = false,
) {
    val item = entry.item
    var menuExpanded by remember { mutableStateOf(false) }
    var showMarkWatchedConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val rowMenuTriggerRequester = remember { FocusRequester() }
    val durationMs = item.durationMs
    val progressKind = rowProgressKind(item.positionMs, durationMs)
    val progress = HistoryPolicy.progressFraction(item.positionMs, durationMs)
    val locationLabel = if (entry.isRootLocation) {
        stringResource(R.string.history_location_root)
    } else {
        MediaSearchPolicy.buildLocationLabel(entry.folderName, item.parentPath)
    }
    val progressText = when (progressKind) {
        HistoryRowProgressKind.IN_PROGRESS -> stringResource(
            R.string.history_progress_watched,
            formatDuration(item.positionMs),
        )

        HistoryRowProgressKind.FINISHED -> stringResource(R.string.history_progress_finished)

        HistoryRowProgressKind.PLAYED -> stringResource(R.string.history_progress_played)
    }
    MediaListRow(
        title = item.title,
        uri = item.uri,
        mediaType = item.mediaType,
        onClick = onClick,
        modifier = modifier,
        durationMs = durationMs,
        progressFraction = progress,
        stackActions = stackActions,
        onClickLabel = stringResource(R.string.history_play_action),
        titleAdornment = if (item.isFavorite) {
            {
                Spacer(Modifier.width(Spacing.s4))
                Icon(
                    imageVector = AppIcons.Star,
                    contentDescription = stringResource(R.string.history_favorite_indicator),
                    tint = appColors.accent,
                    modifier = Modifier.size(AppIconSize.s16),
                )
            }
        } else {
            null
        },
        subtitle = {
            Text(
                text = locationLabel,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        progressLabel = {
            Text(
                text = progressText,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = if (progressKind == HistoryRowProgressKind.IN_PROGRESS) {
                    appColors.textSecondary
                } else {
                    appColors.textTertiary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailing = {
            HistoryRowMenu(
                title = item.title,
                positionMs = item.positionMs,
                durationMs = durationMs,
                expanded = menuExpanded,
                onExpandedChange = { menuExpanded = it },
                isFavorite = item.isFavorite,
                onToggleFavorite = onToggleFavorite,
                onMarkWatched = { showMarkWatchedConfirm = true },
                onResetProgress = { showResetConfirm = true },
                onHide = onHide,
                onRemove = onRemove,
                triggerFocusRequester = rowMenuTriggerRequester,
            )
        },
        mainRowModifier = firstEntryFocusModifier,
    )
    if (showMarkWatchedConfirm) {
        AppAlertDialog(
            onDismissRequest = { showMarkWatchedConfirm = false },
            initialFocus = AlertDialogInitialFocus.DISMISS,
            returnFocusRequester = rowMenuTriggerRequester,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.history_mark_watched_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.history_mark_watched_dialog_message,
                        item.title,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                AppTextButton(
                    onClick = {
                        showMarkWatchedConfirm = false
                        onMarkWatched()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.history_mark_watched_confirm),
                        color = appColors.error,
                    )
                }
            },
            dismissButton = {
                AppTextButton(onClick = { showMarkWatchedConfirm = false }) {
                    Text(
                        text = stringResource(R.string.history_cancel),
                        color = appColors.textSecondary,
                    )
                }
            },
        )
    }
    if (showResetConfirm) {
        AppAlertDialog(
            onDismissRequest = { showResetConfirm = false },
            initialFocus = AlertDialogInitialFocus.DISMISS,
            returnFocusRequester = rowMenuTriggerRequester,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.history_reset_progress_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.history_reset_progress_dialog_message,
                        item.title,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                AppTextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetProgress()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.history_reset_progress_confirm),
                        color = appColors.error,
                    )
                }
            },
            dismissButton = {
                AppTextButton(onClick = { showResetConfirm = false }) {
                    Text(
                        text = stringResource(R.string.history_cancel),
                        color = appColors.textSecondary,
                    )
                }
            },
        )
    }
}
