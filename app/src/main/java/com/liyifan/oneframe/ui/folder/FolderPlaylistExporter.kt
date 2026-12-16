/*
[INPUT]: 依赖 Compose runtime.Composable、ui.platform.LocalContext、R.string 的 folder_playlist_export_* 字符串资源；依赖 domain.M3uEntry；依赖 ui.components（rememberM3uPlaylistExport、M3uPlaylistExportResult、M3U_PLAYLIST_EXPORT_MIME_TYPE）
[OUTPUT]: 导出 FolderPlaylistExport、rememberFolderPlaylistExport、PLAYLIST_EXPORT_MIME_TYPE、PLAYLIST_EXPORT_FAILED_MESSAGE、playlistExportSuccessMessage 与 playlistSourceName
[POS]: ui/folder 的 M3U8 播放列表导出适配层。rememberFolderPlaylistExport 把来源文件夹名与当前可见条目交给共享 ui.components 导出控制器，并把成功/失败结果按当前语言资源化为目录页文案经 onMessage 回传；不持有文件选择器、待写入快照或 IO 逻辑，取消选择不提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.ui.components.M3U_PLAYLIST_EXPORT_MIME_TYPE
import com.liyifan.oneframe.ui.components.M3uPlaylistExportResult
import com.liyifan.oneframe.ui.components.rememberM3uPlaylistExport

internal const val PLAYLIST_EXPORT_MIME_TYPE = M3U_PLAYLIST_EXPORT_MIME_TYPE
internal const val PLAYLIST_EXPORT_FAILED_MESSAGE = "导出播放列表失败，请重试"

internal fun playlistExportSuccessMessage(count: Int): String = "已导出 $count 个条目到播放列表"

internal fun playlistSourceName(folderName: String?, currentPath: String): String =
    folderName?.trim().orEmpty().ifEmpty { currentPath.substringAfterLast('/') }

internal class FolderPlaylistExport(
    val isExporting: Boolean,
    val onExportRequested: (folderName: String, entries: List<M3uEntry>) -> Unit,
)

@Composable
internal fun rememberFolderPlaylistExport(
    onMessage: (String) -> Unit,
): FolderPlaylistExport {
    val context = LocalContext.current
    val controller = rememberM3uPlaylistExport { result ->
        onMessage(
            when (result) {
                is M3uPlaylistExportResult.Success -> context.getString(
                    R.string.folder_playlist_export_success_format,
                    result.entryCount,
                )
                M3uPlaylistExportResult.Failure ->
                    context.getString(R.string.folder_playlist_export_failed)
            },
        )
    }
    return FolderPlaylistExport(
        isExporting = controller.isExporting,
        onExportRequested = { folderName, entries ->
            controller.launch(entries = entries, sourceName = folderName)
        },
    )
}
