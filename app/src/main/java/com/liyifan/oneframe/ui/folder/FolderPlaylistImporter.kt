/*
[INPUT]: 依赖 android.content.Context/Uri、ActivityResultContracts.OpenDocument、Compose rememberLauncherForActivityResult/rememberCoroutineScope/rememberUpdatedState/LocalContext；依赖 data.MediaItemEntity；依赖 domain（M3uEntry、M3uPlaylistPolicy）；依赖 java.io.ByteArrayOutputStream；依赖 kotlinx.coroutines（CancellationException、Dispatchers、launch、withContext）
[OUTPUT]: 导出 FolderPlaylistImport、rememberFolderPlaylistImport、PlaylistImportQueue、matchPlaylistToLibrary、PLAYLIST_IMPORT_MIME_TYPES、PLAYLIST_IMPORT_MAX_BYTES、PLAYLIST_IMPORT_FAILED_MESSAGE、PLAYLIST_IMPORT_TOO_LARGE_MESSAGE、PLAYLIST_IMPORT_NO_MATCH_MESSAGE 与 playlistImportSuccessMessage
[POS]: ui/folder 的 M3U 播放列表文件导入层。rememberFolderPlaylistImport 持有 OpenDocument 文件选择器、导入中标记与最新库/播放回调；回调 Uri 后快照当前导入文件夹全部媒体，在 IO 线程按 1MB 上限读取 UTF-8 文本、解析 M3U 并与媒体 URI 精确匹配，成功按播放列表顺序回传匹配媒体 id 供 FolderRoute 写入 PlaybackQueueHandoff 并导航首项；无匹配、文件过大、读取或解析失败经 onMessage 回传提示；取消选择不提示。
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
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val PLAYLIST_IMPORT_MIME_TYPES: Array<String> = arrayOf(
    "audio/x-mpegurl",
    "application/x-mpegurl",
    "application/vnd.apple.mpegurl",
    "text/plain",
    "*/*",
)
internal const val PLAYLIST_IMPORT_MAX_BYTES: Int = 1_048_576
internal const val PLAYLIST_IMPORT_FAILED_MESSAGE = "读取播放列表失败，请重试"
internal const val PLAYLIST_IMPORT_TOO_LARGE_MESSAGE = "播放列表文件过大"
internal const val PLAYLIST_IMPORT_NO_MATCH_MESSAGE = "播放列表中没有找到当前文件夹内的媒体"

internal data class PlaylistImportQueue(
    val mediaIds: List<Long>,
    val unmatchedCount: Int,
    val duplicateCount: Int,
)

internal fun matchPlaylistToLibrary(
    entries: List<M3uEntry>,
    libraryItems: List<MediaItemEntity>,
): PlaylistImportQueue {
    val uriToId = HashMap<String, Long>(libraryItems.size)
    for (item in libraryItems) {
        val uri = M3uPlaylistPolicy.sanitizeUri(item.uri) ?: continue
        uriToId.putIfAbsent(uri, item.id)
    }
    val result = M3uPlaylistPolicy.matchEntries(entries, uriToId.keys)
    val mediaIds = result.matched.mapNotNull { entry -> uriToId[entry.uri] }
    return PlaylistImportQueue(
        mediaIds = mediaIds,
        unmatchedCount = result.unmatchedCount,
        duplicateCount = result.duplicateCount,
    )
}

internal fun playlistImportSuccessMessage(
    matchedCount: Int,
    unmatchedCount: Int,
    duplicateCount: Int,
): String {
    val builder = StringBuilder("已从播放列表匹配 $matchedCount 个条目")
    if (unmatchedCount > 0) builder.append("，另有 $unmatchedCount 个条目未找到")
    if (duplicateCount > 0) builder.append("，已跳过 $duplicateCount 个重复条目")
    return builder.toString()
}

internal class FolderPlaylistImport(
    val isImporting: Boolean,
    val onImportRequested: () -> Unit,
)

@Composable
internal fun rememberFolderPlaylistImport(
    libraryItems: () -> List<MediaItemEntity>,
    onPlayQueue: (List<Long>) -> Unit,
    onMessage: (String) -> Unit,
): FolderPlaylistImport {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestLibraryItems by rememberUpdatedState(libraryItems)
    val latestOnPlayQueue by rememberUpdatedState(onPlayQueue)
    val latestOnMessage by rememberUpdatedState(onMessage)
    var isImporting by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            isImporting = false
            return@rememberLauncherForActivityResult
        }
        val itemsSnapshot = latestLibraryItems()
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                try {
                    val text = readPlaylistText(context, uri, PLAYLIST_IMPORT_MAX_BYTES)
                    val entries = M3uPlaylistPolicy.parseM3u(text)
                    Result.success(matchPlaylistToLibrary(entries, itemsSnapshot))
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    Result.failure(error)
                }
            }
            isImporting = false
            outcome.fold(
                onSuccess = { queue ->
                    if (queue.mediaIds.isEmpty()) {
                        latestOnMessage(PLAYLIST_IMPORT_NO_MATCH_MESSAGE)
                    } else {
                        latestOnMessage(
                            playlistImportSuccessMessage(
                                matchedCount = queue.mediaIds.size,
                                unmatchedCount = queue.unmatchedCount,
                                duplicateCount = queue.duplicateCount,
                            ),
                        )
                        latestOnPlayQueue(queue.mediaIds)
                    }
                },
                onFailure = { error ->
                    latestOnMessage(
                        if (error is PlaylistTooLargeException) {
                            PLAYLIST_IMPORT_TOO_LARGE_MESSAGE
                        } else {
                            PLAYLIST_IMPORT_FAILED_MESSAGE
                        },
                    )
                },
            )
        }
    }

    return FolderPlaylistImport(
        isImporting = isImporting,
        onImportRequested = {
            if (!isImporting) {
                isImporting = true
                val launched = runCatching { launcher.launch(PLAYLIST_IMPORT_MIME_TYPES) }
                if (launched.isFailure) {
                    isImporting = false
                    latestOnMessage(PLAYLIST_IMPORT_FAILED_MESSAGE)
                }
            }
        },
    )
}

private class PlaylistTooLargeException : Exception()

private fun readPlaylistText(context: Context, uri: Uri, maxBytes: Int): String {
    val stream = context.contentResolver.openInputStream(uri)
        ?: throw IllegalStateException("无法打开所选文件")
    val bytes = stream.use { input ->
        val buffer = ByteArray(8 * 1024)
        val output = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) throw PlaylistTooLargeException()
            output.write(buffer, 0, read)
        }
        output.toByteArray()
    }
    return bytes.toString(Charsets.UTF_8)
}
