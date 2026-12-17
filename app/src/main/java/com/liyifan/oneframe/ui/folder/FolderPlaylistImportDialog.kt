/*
[INPUT]: 依赖 Compose foundation（Column、Spacer、height、heightIn）、Material3（MaterialTheme、Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTextButton）、semantics（liveRegion、paneTitle、stateDescription、semantics）、ui.res.stringResource 与 R.string 的 folder_* 字符串资源；依赖 ui.theme（appColors、Spacing）；依赖同包 PendingPlaylistImport；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 internal 可组合 PlaylistImportConfirmDialog（播放列表导入确认弹窗）
[POS]: ui/folder 的播放列表导入确认弹窗层。FolderRoute 在 pendingImport 非空时挂载，展示匹配/未匹配/重复跳过数量摘要与顺序播放说明；「开始播放」回调确认，「取消」或返回键关闭且不写入播放队列；弹窗经 AppAlertDialog（默认聚焦确认）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
internal fun PlaylistImportConfirmDialog(
    pending: PendingPlaylistImport,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title = if (pending.unmatchedCount > 0) {
        stringResource(R.string.folder_playlist_import_partial_title)
    } else {
        stringResource(R.string.folder_playlist_import_title)
    }
    val paneTitleText = stringResource(R.string.folder_playlist_import_confirm_pane_title)
    val matchedLine = stringResource(
        R.string.folder_playlist_import_matched_count,
        pending.matchedCount,
    )
    val unmatchedLine = if (pending.unmatchedCount > 0) {
        stringResource(
            R.string.folder_playlist_import_unmatched_suffix,
            pending.unmatchedCount,
        )
    } else {
        null
    }
    val duplicateLine = if (pending.duplicateCount > 0) {
        stringResource(
            R.string.folder_playlist_import_duplicate_skipped,
            pending.duplicateCount,
        )
    } else {
        null
    }
    val summaryText = listOfNotNull(matchedLine, unmatchedLine, duplicateLine).joinToString("\n")
    val confirmNote = stringResource(R.string.folder_playlist_import_confirm_note)
    val confirmStateDescription = stringResource(
        R.string.folder_playlist_import_start_state_description,
        pending.matchedCount,
    )
    val confirmText = stringResource(R.string.folder_playlist_import_start)
    val dismissStateDescription = stringResource(R.string.folder_playlist_import_dismiss_state_description)
    val cancelText = stringResource(R.string.folder_cancel)
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.CONFIRM,
        modifier = Modifier.semantics { paneTitle = paneTitleText },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        text = {
            Column {
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Spacer(Modifier.height(Spacing.s8))
                Text(
                    text = confirmNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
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
                Text(confirmText, color = appColors.accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = Spacing.s48)
                    .semantics { stateDescription = dismissStateDescription },
            ) {
                Text(cancelText, color = appColors.textSecondary)
            }
        },
    )
}
