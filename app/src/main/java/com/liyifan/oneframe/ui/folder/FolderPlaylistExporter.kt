/*
[INPUT]: 依赖 android.content.Context/Uri、ActivityResultContracts.CreateDocument、Compose rememberLauncherForActivityResult/rememberCoroutineScope/rememberUpdatedState/LocalContext；依赖 R.string 的 folder_* 字符串资源；依赖 domain（M3uEntry、M3uPlaylistPolicy）；依赖 kotlinx.coroutines（Dispatchers.IO、launch、withContext）
[OUTPUT]: 导出 FolderPlaylistExport、rememberFolderPlaylistExport、PLAYLIST_EXPORT_MIME_TYPE、PLAYLIST_EXPORT_FAILED_MESSAGE、playlistExportSuccessMessage 与 playlistSourceName
[POS]: ui/folder 的 M3U8 播放列表文件导出层。rememberFolderPlaylistExport 持有 CreateDocument 文件选择器、待写入条目快照与进行中标记；FolderRoute 点击导出时传入当前可见媒体映射的 M3uEntry 列表与来源文件夹名，回调 Uri 后在 IO 线程写 UTF-8 M3U 文本并经 onMessage 回传按当前语言资源化的成功或失败文案；不持有业务状态，取消选择不提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val PLAYLIST_EXPORT_MIME_TYPE = "audio/x-mpegurl"
internal const val PLAYLIST_EXPORT_FAILED_MESSAGE = "导出播放列表失败，请重试"

internal fun playlistExportSuccessMessage(count: Int): String = "已导出 $count 个条目到播放列表"

internal fun playlistSourceName(folderName: String?, currentPath: String): String =
    folderName?.trim().orEmpty().ifEmpty { currentPath.substringAfterLast('/') }

internal class FolderPlaylistExport(
    val isExporting: Boolean,
    val onExportRequested: (folderName: String, entries: List<M3uEntry>) -> Unit,
)

private class PendingPlaylistExport(
    val entries: List<M3uEntry>,
    val entryCount: Int,
)

@Composable
internal fun rememberFolderPlaylistExport(
    onMessage: (String) -> Unit,
): FolderPlaylistExport {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOnMessage by rememberUpdatedState(onMessage)
    var isExporting by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<PendingPlaylistExport?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(PLAYLIST_EXPORT_MIME_TYPE),
    ) { uri ->
        val pending = pendingExport
        pendingExport = null
        if (uri == null || pending == null) {
            isExporting = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    writePlaylistText(context, uri, M3uPlaylistPolicy.buildM3u(pending.entries))
                }
            }
            isExporting = false
            result.fold(
                onSuccess = {
                    latestOnMessage(
                        context.getString(
                            R.string.folder_playlist_export_success_format,
                            pending.entryCount,
                        ),
                    )
                },
                onFailure = {
                    latestOnMessage(context.getString(R.string.folder_playlist_export_failed))
                },
            )
        }
    }

    return FolderPlaylistExport(
        isExporting = isExporting,
        onExportRequested = { folderName, entries ->
            if (!isExporting) {
                val validEntries = entries.filter { M3uPlaylistPolicy.sanitizeUri(it.uri) != null }
                if (validEntries.isNotEmpty()) {
                    pendingExport = PendingPlaylistExport(
                        entries = validEntries,
                        entryCount = validEntries.size,
                    )
                    isExporting = true
                    val launched = runCatching {
                        launcher.launch(
                            M3uPlaylistPolicy.suggestedFileName(
                                folderName = folderName,
                                nowMs = System.currentTimeMillis(),
                                timeZone = TimeZone.getDefault(),
                            ),
                        )
                    }
                    if (launched.isFailure) {
                        pendingExport = null
                        isExporting = false
                        latestOnMessage(context.getString(R.string.folder_playlist_export_failed))
                    }
                }
            }
        },
    )
}

private fun writePlaylistText(context: Context, uri: Uri, text: String) {
    val stream = context.contentResolver.openOutputStream(uri, "wt")
        ?: throw IllegalStateException("无法打开所选文件")
    stream.use { output ->
        output.write(text.toByteArray(Charsets.UTF_8))
    }
}
