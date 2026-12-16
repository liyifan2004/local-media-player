/*
[INPUT]: 依赖 Compose foundation（Column、Spacer、height、heightIn）、Material3（AlertDialog、MaterialTheme、Text、TextButton）、semantics（liveRegion、paneTitle、stateDescription、semantics）；依赖 ui.theme（appColors、Spacing）；依赖同包 PendingPlaylistImport、playlistImportSummaryMessage、PLAYLIST_IMPORT_CONFIRM_NOTE
[OUTPUT]: 导出 internal 可组合 PlaylistImportConfirmDialog（播放列表导入确认弹窗）
[POS]: ui/folder 的播放列表导入确认弹窗层。FolderRoute 在 pendingImport 非空时挂载，展示匹配/未匹配/重复跳过数量摘要与顺序播放说明；「开始播放」回调确认，「取消」或返回键关闭且不写入播放队列。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
internal fun PlaylistImportConfirmDialog(
    pending: PendingPlaylistImport,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title = if (pending.unmatchedCount > 0) "播放列表部分匹配" else "导入播放列表"
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { paneTitle = "播放列表导入确认" },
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
                    text = playlistImportSummaryMessage(
                        matchedCount = pending.matchedCount,
                        unmatchedCount = pending.unmatchedCount,
                        duplicateCount = pending.duplicateCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Spacer(Modifier.height(Spacing.s8))
                Text(
                    text = PLAYLIST_IMPORT_CONFIRM_NOTE,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = Spacing.s48)
                    .semantics {
                        stateDescription = "按播放列表顺序播放已匹配的 ${pending.matchedCount} 个条目"
                    },
            ) {
                Text("开始播放", color = appColors.accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = Spacing.s48)
                    .semantics { stateDescription = "关闭弹窗，不播放播放列表" },
            ) {
                Text("取消", color = appColors.textSecondary)
            }
        },
    )
}
