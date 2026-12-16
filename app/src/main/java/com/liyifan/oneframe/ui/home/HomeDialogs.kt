/*
[INPUT]: 依赖 Compose Material3（AlertDialog、MaterialTheme、Text、TextButton）、ui.theme.appColors；依赖同包 FolderSummary（来自 HomeViewModel）
[OUTPUT]: 导出 internal 可组合 ClearRecentDialog 与 DeleteFolderDialog
[POS]: ui/home 的二次确认弹窗层。HomeRoute 在清空最近播放或移除文件夹请求时渲染，并接收确认/取消回调。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import com.liyifan.oneframe.ui.theme.appColors

@Composable
internal fun ClearRecentDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = "清空最近播放记录？",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = "进度仍会保留，只清除最近播放列表。",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("清空", color = appColors.error, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = appColors.textSecondary)
            }
        },
    )
}

@Composable
internal fun DeleteFolderDialog(
    summary: FolderSummary,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val mediaCount = summary.videoCount + summary.audioCount
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = "移除导入的文件夹",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = "将从媒体库移除「${summary.folder.name}」及其中的 $mediaCount 个媒体条目与播放进度。原文件不会被删除。",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("移除", color = appColors.error, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = appColors.textSecondary)
            }
        },
    )
}
