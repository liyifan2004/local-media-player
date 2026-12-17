/*
[INPUT]: 依赖 android.content.Context/Uri、ActivityResultContracts.OpenDocument、Compose LaunchedEffect/rememberLauncherForActivityResult/rememberCoroutineScope/rememberUpdatedState/LocalContext；依赖 R.string 的 folder_* 字符串资源；依赖 data.MediaItemEntity；依赖 domain（M3uEntry、M3uPlaylistPolicy）；依赖 java.io.ByteArrayOutputStream；依赖 kotlinx.coroutines（CancellationException、Dispatchers、launch、withContext）
[OUTPUT]: 导出 FolderPlaylistImport、rememberFolderPlaylistImport、PlaylistImportQueue、PendingPlaylistImport、matchPlaylistToLibrary、shouldConfirmPlaylistImport、pendingPlaylistImportFor、playlistImportSummaryMessage、PLAYLIST_IMPORT_MIME_TYPES、PLAYLIST_IMPORT_MAX_BYTES、PLAYLIST_IMPORT_FAILED_MESSAGE、PLAYLIST_IMPORT_INVALID_MESSAGE、PLAYLIST_IMPORT_TOO_LARGE_MESSAGE、PLAYLIST_IMPORT_NO_MATCH_MESSAGE、PLAYLIST_IMPORT_CONFIRM_NOTE、isValidM3uDocument
[POS]: ui/folder 的 M3U 播放列表文件导入层。rememberFolderPlaylistImport 持有 OpenDocument 文件选择器、导入中标记、待确认导入状态与最新库/播放回调；回调 Uri 后快照当前导入文件夹全部媒体，在 IO 线程按 1MB 上限读取 UTF-8 文本、解析 M3U 并与媒体 URI 精确匹配；全部匹配直接按播放列表顺序回传媒体 id 播放，存在未匹配或重复条目时置入待确认状态由 FolderPlaylistImportDialog 确认后才回传；无匹配、文件过大、内容不以 #EXTM3U 开头判为无效播放列表，读取或解析失败经 onMessage 回传按当前语言资源化的提示；离开目录或重新触发导入时清空待确认状态；取消选择不提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.liyifan.oneframe.R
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
internal const val PLAYLIST_IMPORT_INVALID_MESSAGE = "不是有效的 M3U/M3U8 播放列表"
internal const val PLAYLIST_IMPORT_TOO_LARGE_MESSAGE = "播放列表文件过大"
internal const val PLAYLIST_IMPORT_NO_MATCH_MESSAGE = "播放列表中没有找到当前文件夹内的媒体"
internal const val PLAYLIST_IMPORT_CONFIRM_NOTE = "确认后将按播放列表顺序播放已匹配条目"

internal data class PlaylistImportQueue(
    val mediaIds: List<Long>,
    val unmatchedCount: Int,
    val duplicateCount: Int,
)

/** 等待用户确认的播放列表导入结果；匹配媒体 id 已按播放列表顺序排好。 */
internal data class PendingPlaylistImport(
    val mediaIds: List<Long>,
    val firstMediaId: Long,
    val matchedCount: Int,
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

/** 校验文件内容是否以 #EXTM3U 头开头；用于区分非播放列表文件与无效 URI 的播放列表。 */
internal fun isValidM3uDocument(text: String): Boolean {
    val firstLine = text.removePrefix("\uFEFF")
        .lineSequence()
        .map { it.removeSuffix("\r").trim() }
        .firstOrNull { it.isNotEmpty() }
        ?: return false
    return firstLine.equals(M3uPlaylistPolicy.HEADER, ignoreCase = true)
}

/** 无匹配条目时不弹窗；存在未匹配或重复跳过条目时需用户确认后才播放。 */
internal fun shouldConfirmPlaylistImport(result: PlaylistImportQueue): Boolean =
    result.mediaIds.isNotEmpty() && (result.unmatchedCount > 0 || result.duplicateCount > 0)

internal fun pendingPlaylistImportFor(result: PlaylistImportQueue): PendingPlaylistImport? {
    val firstMediaId = result.mediaIds.firstOrNull() ?: return null
    return PendingPlaylistImport(
        mediaIds = result.mediaIds,
        firstMediaId = firstMediaId,
        matchedCount = result.mediaIds.size,
        unmatchedCount = result.unmatchedCount,
        duplicateCount = result.duplicateCount,
    )
}

internal fun playlistImportSummaryMessage(
    matchedCount: Int,
    unmatchedCount: Int,
    duplicateCount: Int,
): String = buildList {
    add("已匹配 $matchedCount 个条目")
    if (unmatchedCount > 0) add("另有 $unmatchedCount 个未在当前文件夹找到")
    if (duplicateCount > 0) add("已跳过 $duplicateCount 个重复条目")
}.joinToString("\n")

internal class FolderPlaylistImport(
    val isImporting: Boolean,
    val pendingImport: PendingPlaylistImport?,
    val onImportRequested: () -> Unit,
    val onConfirmPendingImport: () -> Unit,
    val onDismissPendingImport: () -> Unit,
)

@Composable
internal fun rememberFolderPlaylistImport(
    libraryItems: () -> List<MediaItemEntity>,
    onPlayQueue: (List<Long>) -> Unit,
    onMessage: (String) -> Unit,
    resetKey: Any? = null,
): FolderPlaylistImport {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestLibraryItems by rememberUpdatedState(libraryItems)
    val latestOnPlayQueue by rememberUpdatedState(onPlayQueue)
    val latestOnMessage by rememberUpdatedState(onMessage)
    var isImporting by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<PendingPlaylistImport?>(null) }

    LaunchedEffect(resetKey) {
        pendingImport = null
    }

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
                    if (!isValidM3uDocument(text)) throw PlaylistInvalidException()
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
                        latestOnMessage(
                            context.getString(R.string.folder_playlist_import_no_match),
                        )
                    } else if (shouldConfirmPlaylistImport(queue)) {
                        pendingImport = pendingPlaylistImportFor(queue)
                    } else {
                        latestOnPlayQueue(queue.mediaIds)
                    }
                },
                onFailure = { error ->
                    latestOnMessage(
                        context.getString(
                            when (error) {
                                is PlaylistTooLargeException -> R.string.folder_playlist_import_too_large
                                is PlaylistInvalidException -> R.string.folder_playlist_import_invalid
                                else -> R.string.folder_playlist_import_failed
                            },
                        ),
                    )
                },
            )
        }
    }

    return FolderPlaylistImport(
        isImporting = isImporting,
        pendingImport = pendingImport,
        onImportRequested = {
            if (!isImporting && pendingImport == null) {
                pendingImport = null
                isImporting = true
                val launched = runCatching { launcher.launch(PLAYLIST_IMPORT_MIME_TYPES) }
                if (launched.isFailure) {
                    isImporting = false
                    latestOnMessage(context.getString(R.string.folder_playlist_import_failed))
                }
            }
        },
        onConfirmPendingImport = {
            val pending = pendingImport
            pendingImport = null
            if (pending != null) latestOnPlayQueue(pending.mediaIds)
        },
        onDismissPendingImport = {
            pendingImport = null
        },
    )
}

private class PlaylistTooLargeException : Exception()

private class PlaylistInvalidException : Exception()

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
