/*
[INPUT]: 依赖 android.content.Context/Uri、Compose LaunchedEffect/rememberLauncherForActivityResult/rememberCoroutineScope/rememberUpdatedState/LocalContext/LocalResources；依赖 ui.player.AppInitiatedOpenDocumentContract/launchAppInitiatedExternalActivity；依赖 R.string 的 folder_* 字符串资源；依赖 data.MediaItemEntity；依赖 domain（M3uEntry、M3uPlaylistPolicy）；依赖 java.io.ByteArrayOutputStream；依赖 kotlinx.coroutines（CancellationException、Dispatchers、launch、withContext）
[OUTPUT]: 导出 FolderPlaylistImport、rememberFolderPlaylistImport、PlaylistImportQueue、PendingPlaylistImport、encodePendingPlaylistImport/decodePendingPlaylistImport、matchPlaylistToLibrary、shouldConfirmPlaylistImport、pendingPlaylistImportFor、shouldClearPendingPlaylistImport、playlistImportSummaryMessage、PLAYLIST_IMPORT_MIME_TYPES、PLAYLIST_IMPORT_MAX_BYTES、PLAYLIST_IMPORT_FAILED_MESSAGE、PLAYLIST_IMPORT_INVALID_MESSAGE、PLAYLIST_IMPORT_TOO_LARGE_MESSAGE、PLAYLIST_IMPORT_NO_MATCH_MESSAGE、PLAYLIST_IMPORT_CONFIRM_NOTE、isValidM3uDocument
[POS]: ui/folder 的 M3U 播放列表文件导入层。rememberFolderPlaylistImport 持有经 AppInitiatedOpenDocumentContract 叠加 FLAG_ACTIVITY_NO_USER_ACTION 的 OpenDocument 文件选择器，启动经 launchAppInitiatedExternalActivity 标记应用内主动启动以抑制自动画中画误暂停；导入中标记、待确认导入状态（经 rememberSaveable 编码保存恢复，损坏视为缺失）与最新库/播放回调；lastResetKey 经 rememberSaveable 保存并在 resetKey 实际变化时才清空待确认状态，配置重建首帧不误清弹窗；回调 Uri 后快照当前导入文件夹全部媒体，在 IO 线程按 1MB 上限读取 UTF-8 文本、解析 M3U，先按媒体 URI 精确匹配，未命中时按文件名/相对路径末段与标题进行二级兜底匹配并统计文件名命中数；全部匹配直接按播放列表顺序回传媒体 id 播放，存在未匹配或重复条目时置入待确认状态（含未匹配条目标题摘要）由 FolderPlaylistImportDialog 确认后才回传；无匹配、文件过大、内容不以 #EXTM3U 开头判为无效播放列表，读取或解析失败经 onMessage 回传按当前语言资源化的提示；离开目录（resetKey 变化）或重新触发导入时清空待确认状态；取消选择不提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import com.liyifan.oneframe.ui.player.AppInitiatedOpenDocumentContract
import com.liyifan.oneframe.ui.player.launchAppInitiatedExternalActivity
import java.io.ByteArrayOutputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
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
    val fileNameMatchedCount: Int = 0,
    val unmatchedTitles: List<String> = emptyList(),
)

internal const val MAX_UNMATCHED_TITLE_PREVIEW: Int = 5

/** 等待用户确认的播放列表导入结果；匹配媒体 id 已按播放列表顺序排好。 */
internal data class PendingPlaylistImport(
    val mediaIds: List<Long>,
    val firstMediaId: Long,
    val matchedCount: Int,
    val unmatchedCount: Int,
    val duplicateCount: Int,
    val fileNameMatchedCount: Int = 0,
    val unmatchedTitles: List<String> = emptyList(),
)

private const val PENDING_PLAYLIST_FIELD_COUNT = 7

/** 将待确认播放列表导入编码为单行可保存文本；标题经 URL 编码避免分隔符冲突。 */
internal fun encodePendingPlaylistImport(pending: PendingPlaylistImport?): String? {
    if (pending == null) return null
    val titles = pending.unmatchedTitles.joinToString(",") { title ->
        URLEncoder.encode(title, "UTF-8")
    }
    return listOf(
        pending.firstMediaId.toString(),
        pending.matchedCount.toString(),
        pending.unmatchedCount.toString(),
        pending.duplicateCount.toString(),
        pending.fileNameMatchedCount.toString(),
        pending.mediaIds.joinToString(","),
        titles,
    ).joinToString("|")
}

/** 从保存文本恢复待确认播放列表导入；损坏时返回 null 视为恢复缺失。 */
internal fun decodePendingPlaylistImport(raw: String?): PendingPlaylistImport? {
    if (raw == null) return null
    val parts = raw.split("|", limit = PENDING_PLAYLIST_FIELD_COUNT)
    if (parts.size < PENDING_PLAYLIST_FIELD_COUNT) return null
    val firstMediaId = parts[0].toLongOrNull() ?: return null
    val matchedCount = parts[1].toIntOrNull() ?: return null
    val unmatchedCount = parts[2].toIntOrNull() ?: return null
    val duplicateCount = parts[3].toIntOrNull() ?: return null
    val fileNameMatchedCount = parts[4].toIntOrNull() ?: return null
    val mediaIds = if (parts[5].isEmpty()) {
        emptyList()
    } else {
        parts[5].split(",").map { token -> token.toLongOrNull() ?: return null }
    }
    val unmatchedTitles = if (parts[6].isEmpty()) {
        emptyList()
    } else {
        runCatching {
            parts[6].split(",").map { token -> URLDecoder.decode(token, "UTF-8") }
        }.getOrNull() ?: return null
    }
    return PendingPlaylistImport(
        mediaIds = mediaIds,
        firstMediaId = firstMediaId,
        matchedCount = matchedCount,
        unmatchedCount = unmatchedCount,
        duplicateCount = duplicateCount,
        fileNameMatchedCount = fileNameMatchedCount,
        unmatchedTitles = unmatchedTitles,
    )
}

internal fun matchPlaylistToLibrary(
    entries: List<M3uEntry>,
    libraryItems: List<MediaItemEntity>,
    allowFileNameFallback: Boolean = true,
): PlaylistImportQueue {
    val uriToId = HashMap<String, Long>(libraryItems.size)
    val fileNameToId = HashMap<String, Long>(libraryItems.size)
    val stemToId = HashMap<String, Long>(libraryItems.size)
    for (item in libraryItems) {
        val uri = M3uPlaylistPolicy.sanitizeUri(item.uri)
        if (uri != null) uriToId.putIfAbsent(uri, item.id)
        val fileName = item.fileName.trim()
        indexFallbackKey(fileName, fileNameToId, item.id)
        indexFallbackKey(stemOf(fileName), stemToId, item.id)
        val relativeName = item.relativePath.substringAfterLast('/').trim()
        if (relativeName.isNotEmpty()) {
            indexFallbackKey(relativeName, fileNameToId, item.id)
            indexFallbackKey(stemOf(relativeName), stemToId, item.id)
        }
    }
    val mediaIds = ArrayList<Long>(entries.size)
    val seenIds = HashSet<Long>()
    val unmatchedTitles = ArrayList<String>()
    var unmatchedCount = 0
    var duplicateCount = 0
    var fileNameMatchedCount = 0
    for (entry in entries) {
        val sanitizedUri = M3uPlaylistPolicy.sanitizeUri(entry.uri)
        var matchedId: Long? = sanitizedUri?.let { uriToId[it] }
        var viaFileName = false
        if (matchedId == null && allowFileNameFallback) {
            val candidates = buildList {
                fileNameFromUri(sanitizedUri ?: entry.uri)?.let(::add)
                entry.title.trim().takeIf { it.isNotEmpty() }?.let(::add)
            }
            for (candidate in candidates) {
                val normalized = candidate.trim().lowercase(Locale.ROOT)
                if (normalized.isEmpty()) continue
                val byName = fileNameToId[normalized]
                val byStem = stemToId[normalized] ?: stemToId[stemOf(normalized)]
                val fallbackId = byName ?: byStem
                if (fallbackId != null) {
                    matchedId = fallbackId
                    viaFileName = true
                    break
                }
            }
        }
        if (matchedId == null) {
            unmatchedCount++
            if (unmatchedTitles.size < MAX_UNMATCHED_TITLE_PREVIEW) {
                unmatchedTitles += unmatchedEntryTitle(entry)
            }
            continue
        }
        if (!seenIds.add(matchedId)) {
            duplicateCount++
            continue
        }
        mediaIds += matchedId
        if (viaFileName) fileNameMatchedCount++
    }
    return PlaylistImportQueue(
        mediaIds = mediaIds,
        unmatchedCount = unmatchedCount,
        duplicateCount = duplicateCount,
        fileNameMatchedCount = fileNameMatchedCount,
        unmatchedTitles = unmatchedTitles,
    )
}

private fun indexFallbackKey(raw: String, index: MutableMap<String, Long>, mediaId: Long) {
    val key = raw.trim().lowercase(Locale.ROOT)
    if (key.isNotEmpty()) index.putIfAbsent(key, mediaId)
}

private fun fileNameFromUri(uri: String): String? = uri
    .substringBefore('?')
    .substringBefore('#')
    .trim()
    .trimEnd('/')
    .substringAfterLast('/')
    .takeIf { it.isNotBlank() }

private fun stemOf(fileName: String): String =
    if ('.' in fileName) fileName.substringBeforeLast('.') else fileName

private fun unmatchedEntryTitle(entry: M3uEntry): String {
    val title = entry.title.trim()
    if (title.isNotEmpty()) return title.take(80)
    val uri = M3uPlaylistPolicy.sanitizeUri(entry.uri) ?: entry.uri
    return (fileNameFromUri(uri) ?: uri).trim().take(80)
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

/** 仅当 resetKey 相对上次记住的 key 实际变化时清空待确认导入；首帧与配置重建不误清。 */
internal fun shouldClearPendingPlaylistImport(lastResetKey: String?, currentResetKey: String?): Boolean =
    lastResetKey != currentResetKey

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
        fileNameMatchedCount = result.fileNameMatchedCount,
        unmatchedTitles = result.unmatchedTitles,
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
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val latestLibraryItems by rememberUpdatedState(libraryItems)
    val latestOnPlayQueue by rememberUpdatedState(onPlayQueue)
    val latestOnMessage by rememberUpdatedState(onMessage)
    var isImporting by remember { mutableStateOf(false) }
    var pendingImportPayload by rememberSaveable { mutableStateOf<String?>(null) }
    val pendingImport = remember(pendingImportPayload) {
        decodePendingPlaylistImport(pendingImportPayload)
    }
    val setPendingImport: (PendingPlaylistImport?) -> Unit = { pending ->
        pendingImportPayload = encodePendingPlaylistImport(pending)
    }

    val normalizedResetKey = resetKey?.toString()
    var lastResetKey by rememberSaveable { mutableStateOf(normalizedResetKey) }
    LaunchedEffect(normalizedResetKey) {
        if (shouldClearPendingPlaylistImport(lastResetKey, normalizedResetKey)) {
            setPendingImport(null)
        }
        lastResetKey = normalizedResetKey
    }

    val launcher = rememberLauncherForActivityResult(
        AppInitiatedOpenDocumentContract,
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
                            resources.getString(R.string.folder_playlist_import_no_match),
                        )
                    } else if (shouldConfirmPlaylistImport(queue)) {
                        setPendingImport(pendingPlaylistImportFor(queue))
                    } else {
                        latestOnPlayQueue(queue.mediaIds)
                    }
                },
                onFailure = { error ->
                    latestOnMessage(
                        resources.getString(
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
                setPendingImport(null)
                isImporting = true
                val launched = launchAppInitiatedExternalActivity {
                    launcher.launch(PLAYLIST_IMPORT_MIME_TYPES)
                }
                if (!launched) {
                    isImporting = false
                    latestOnMessage(resources.getString(R.string.folder_playlist_import_failed))
                }
            }
        },
        onConfirmPendingImport = {
            val pending = pendingImport
            setPendingImport(null)
            if (pending != null) latestOnPlayQueue(pending.mediaIds)
        },
        onDismissPendingImport = {
            setPendingImport(null)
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
