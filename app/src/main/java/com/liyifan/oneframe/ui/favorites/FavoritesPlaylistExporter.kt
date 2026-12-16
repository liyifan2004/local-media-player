/*
[INPUT]: 依赖 android.content.Context/Uri、ActivityResultContracts.CreateDocument、Compose rememberLauncherForActivityResult/rememberCoroutineScope/rememberUpdatedState/LocalContext；依赖 R.string 的 favorites_export_* 字符串资源；依赖 domain（M3uEntry、M3uPlaylistPolicy）；依赖同包 FavoriteGroup；依赖 kotlinx.coroutines（Dispatchers.IO、launch、withContext）
[OUTPUT]: 导出 FavoritesPlaylistExport、rememberFavoritesPlaylistExport、FAVORITES_PLAYLIST_EXPORT_MIME_TYPE 与纯函数 favoritePlaylistEntries
[POS]: ui/favorites 的 M3U8 播放列表文件导出层。favoritePlaylistEntries 把当前筛选/标签/排序后的分组按展示顺序展平为 M3uEntry 快照并过滤空白 URI；rememberFavoritesPlaylistExport 持有 CreateDocument 文件选择器、待写入条目与导出中标记，回调 Uri 后在 IO 线程写 UTF-8 M3U 文本并经 onMessage 回传按当前语言资源化的成功或失败文案；取消选择不提示，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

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

internal const val FAVORITES_PLAYLIST_EXPORT_MIME_TYPE = "audio/x-mpegurl"

/** 按当前分组展示顺序把可见收藏映射为 M3uEntry 快照，标题为空回退文件名并跳过空白 URI。 */
internal fun favoritePlaylistEntries(groups: List<FavoriteGroup>): List<M3uEntry> =
    groups.flatMap { group ->
        group.entries.mapNotNull { entry ->
            val item = entry.item
            if (M3uPlaylistPolicy.sanitizeUri(item.uri) == null) {
                null
            } else {
                M3uEntry(
                    title = item.title.ifBlank { item.fileName },
                    uri = item.uri,
                    durationMs = item.durationMs,
                )
            }
        }
    }

internal class FavoritesPlaylistExport(
    val isExporting: Boolean,
    val onExportRequested: (sourceName: String, entries: List<M3uEntry>) -> Unit,
)

private class PendingFavoritesPlaylistExport(
    val entries: List<M3uEntry>,
    val entryCount: Int,
)

@Composable
internal fun rememberFavoritesPlaylistExport(
    onMessage: (String) -> Unit,
): FavoritesPlaylistExport {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOnMessage by rememberUpdatedState(onMessage)
    var isExporting by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<PendingFavoritesPlaylistExport?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(FAVORITES_PLAYLIST_EXPORT_MIME_TYPE),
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
                            R.string.favorites_export_playlist_success_format,
                            pending.entryCount,
                        ),
                    )
                },
                onFailure = {
                    latestOnMessage(context.getString(R.string.favorites_export_playlist_failed))
                },
            )
        }
    }

    return FavoritesPlaylistExport(
        isExporting = isExporting,
        onExportRequested = { sourceName, entries ->
            if (!isExporting) {
                val validEntries = entries.filter { M3uPlaylistPolicy.sanitizeUri(it.uri) != null }
                if (validEntries.isNotEmpty()) {
                    pendingExport = PendingFavoritesPlaylistExport(
                        entries = validEntries,
                        entryCount = validEntries.size,
                    )
                    isExporting = true
                    val launched = runCatching {
                        launcher.launch(
                            M3uPlaylistPolicy.suggestedFileName(
                                folderName = sourceName,
                                nowMs = System.currentTimeMillis(),
                                timeZone = TimeZone.getDefault(),
                            ),
                        )
                    }
                    if (launched.isFailure) {
                        pendingExport = null
                        isExporting = false
                        latestOnMessage(
                            context.getString(R.string.favorites_export_playlist_failed),
                        )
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
