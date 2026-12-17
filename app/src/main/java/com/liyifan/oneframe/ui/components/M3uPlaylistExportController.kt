/*
[INPUT]: 依赖 android.content.Context/Uri、ActivityResultContracts.CreateDocument、Compose rememberLauncherForActivityResult/rememberCoroutineScope/rememberUpdatedState/LocalContext、runtime.saveable（Saver、rememberSaveable）；依赖 domain（M3uEntry、M3uPlaylistPolicy）；依赖 kotlinx.coroutines（Dispatchers.IO、launch、withContext）
[OUTPUT]: 导出 M3U_PLAYLIST_EXPORT_MIME_TYPE、M3uPlaylistExportResult、M3uPlaylistExportPayload、M3uPlaylistExportController、rememberM3uPlaylistExport、M3uPlaylistExportPayloadSaver 与纯函数 exportableM3uEntries、suggestedM3uPlaylistExportFileName、createM3uPlaylistExportPayload、encodeM3uPlaylistExportPayload、decodeM3uPlaylistExportPayload
[POS]: ui/components 的可复用 M3U8 播放列表导出控制器。导出时经字符串资源传入本地化回退标题与文件名主干。rememberM3uPlaylistExport 持有 CreateDocument 文件选择器、经 rememberSaveable + M3uPlaylistExportPayloadSaver 编码保存的待写入条目快照（标题、URI、时长与建议文件名，配置重建后恢复）与导出中状态；调用方按来源名或给定文件名启动导出，回调 Uri 后在 IO 线程写 UTF-8 M3U 文本并经 onResult 回传成功条目数或失败；取消选择不回调，若 Uri 非空但待写入快照缺失则回调 Failure 避免静默。不依赖具体页面，目录/收藏/历史导出层仅负责条目映射与结果文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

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
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val M3U_PLAYLIST_EXPORT_MIME_TYPE = "audio/x-mpegurl"

internal sealed interface M3uPlaylistExportResult {
    data class Success(val entryCount: Int) : M3uPlaylistExportResult
    data object Failure : M3uPlaylistExportResult
}

internal data class M3uPlaylistExportPayload(
    val entries: List<M3uEntry>,
    val suggestedFileName: String,
)

private const val M3U_EXPORT_PAYLOAD_FORMAT_VERSION = "m3u-export-v1"
private const val M3U_EXPORT_PAYLOAD_HEADER_SIZE = 3
private const val M3U_EXPORT_ENTRY_FIELD_COUNT = 3

/** 将待导出载荷编码为平铺字符串列表（版本、建议文件名、条目数、逐条标题/URI/时长），供 rememberSaveable 保存。 */
internal fun encodeM3uPlaylistExportPayload(payload: M3uPlaylistExportPayload): List<String> {
    val encoded = ArrayList<String>(
        M3U_EXPORT_PAYLOAD_HEADER_SIZE + payload.entries.size * M3U_EXPORT_ENTRY_FIELD_COUNT,
    )
    encoded += M3U_EXPORT_PAYLOAD_FORMAT_VERSION
    encoded += payload.suggestedFileName
    encoded += payload.entries.size.toString()
    for (entry in payload.entries) {
        encoded += entry.title
        encoded += entry.uri
        encoded += entry.durationMs.toString()
    }
    return encoded
}

/** 从平铺字符串列表恢复待导出载荷；格式版本不符、字段缺失、数量不符或条目无效时返回 null。 */
internal fun decodeM3uPlaylistExportPayload(encoded: List<String>): M3uPlaylistExportPayload? {
    if (encoded.size < M3U_EXPORT_PAYLOAD_HEADER_SIZE) return null
    if (encoded[0] != M3U_EXPORT_PAYLOAD_FORMAT_VERSION) return null
    val entryCount = encoded[2].toIntOrNull() ?: return null
    if (entryCount <= 0) return null
    val expectedSize = M3U_EXPORT_PAYLOAD_HEADER_SIZE + entryCount * M3U_EXPORT_ENTRY_FIELD_COUNT
    if (encoded.size != expectedSize) return null
    val entries = ArrayList<M3uEntry>(entryCount)
    for (index in 0 until entryCount) {
        val offset = M3U_EXPORT_PAYLOAD_HEADER_SIZE + index * M3U_EXPORT_ENTRY_FIELD_COUNT
        val title = encoded[offset]
        val uri = encoded[offset + 1]
        val durationMs = encoded[offset + 2].toLongOrNull() ?: return null
        if (M3uPlaylistPolicy.sanitizeUri(uri) == null) return null
        entries += M3uEntry(
            title = title,
            uri = uri,
            durationMs = durationMs,
        )
    }
    return M3uPlaylistExportPayload(
        entries = entries,
        suggestedFileName = encoded[1],
    )
}

internal val M3uPlaylistExportPayloadSaver: Saver<M3uPlaylistExportPayload?, ArrayList<String>> =
    Saver(
        save = { payload -> payload?.let { ArrayList(encodeM3uPlaylistExportPayload(it)) } },
        restore = { saved -> decodeM3uPlaylistExportPayload(saved) },
    )

internal fun exportableM3uEntries(entries: List<M3uEntry>): List<M3uEntry> =
    entries.filter { entry -> M3uPlaylistPolicy.sanitizeUri(entry.uri) != null }

internal fun suggestedM3uPlaylistExportFileName(
    sourceName: String,
    nowMs: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
    fallbackStem: String = M3uPlaylistPolicy.FALLBACK_FILE_NAME_STEM,
): String = M3uPlaylistPolicy.suggestedFileName(
    folderName = sourceName,
    nowMs = nowMs,
    timeZone = timeZone,
    fallbackStem = fallbackStem,
)

internal fun createM3uPlaylistExportPayload(
    entries: List<M3uEntry>,
    suggestedFileName: String,
): M3uPlaylistExportPayload? {
    val validEntries = exportableM3uEntries(entries)
    if (validEntries.isEmpty()) return null
    return M3uPlaylistExportPayload(
        entries = validEntries,
        suggestedFileName = suggestedFileName,
    )
}

internal class M3uPlaylistExportController(
    val isExporting: Boolean,
    private val launchWithSourceName: (List<M3uEntry>, String) -> Unit,
    private val launchWithSuggestedFileName: (List<M3uEntry>, String) -> Unit,
) {
    fun launch(entries: List<M3uEntry>, sourceName: String) {
        launchWithSourceName(entries, sourceName)
    }

    fun launchWithSuggestedName(entries: List<M3uEntry>, suggestedName: String) {
        launchWithSuggestedFileName(entries, suggestedName)
    }
}

@Composable
internal fun rememberM3uPlaylistExport(
    onResult: (M3uPlaylistExportResult) -> Unit,
): M3uPlaylistExportController {
    val context = LocalContext.current.applicationContext
    val fallbackTitle = context.getString(com.liyifan.oneframe.R.string.media_fallback_untitled)
    val fallbackStem = context.getString(com.liyifan.oneframe.R.string.playlist_fallback_file_stem)
    val scope = rememberCoroutineScope()
    val latestOnResult by rememberUpdatedState(onResult)
    var isExporting by remember { mutableStateOf(false) }
    var pendingExport by rememberSaveable(stateSaver = M3uPlaylistExportPayloadSaver) {
        mutableStateOf<M3uPlaylistExportPayload?>(null)
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(M3U_PLAYLIST_EXPORT_MIME_TYPE),
    ) { uri ->
        val pending = pendingExport
        pendingExport = null
        if (uri == null) {
            isExporting = false
            return@rememberLauncherForActivityResult
        }
        if (pending == null) {
            isExporting = false
            latestOnResult(M3uPlaylistExportResult.Failure)
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val writeSucceeded = withContext(Dispatchers.IO) {
                runCatching {
                    writeM3uPlaylistText(context, uri, pending.entries, fallbackTitle)
                }.isSuccess
            }
            isExporting = false
            latestOnResult(
                if (writeSucceeded) {
                    M3uPlaylistExportResult.Success(pending.entries.size)
                } else {
                    M3uPlaylistExportResult.Failure
                },
            )
        }
    }

    fun startExport(createPayload: () -> M3uPlaylistExportPayload?) {
        if (isExporting) return
        val payload = createPayload() ?: return
        pendingExport = payload
        isExporting = true
        val launched = runCatching { launcher.launch(payload.suggestedFileName) }
        if (launched.isFailure) {
            pendingExport = null
            isExporting = false
            latestOnResult(M3uPlaylistExportResult.Failure)
        }
    }

    return M3uPlaylistExportController(
        isExporting = isExporting,
        launchWithSourceName = { entries, sourceName ->
            startExport {
                createM3uPlaylistExportPayload(
                    entries = entries,
                    suggestedFileName = suggestedM3uPlaylistExportFileName(
                        sourceName = sourceName,
                        fallbackStem = fallbackStem,
                    ),
                )
            }
        },
        launchWithSuggestedFileName = { entries, suggestedName ->
            startExport {
                createM3uPlaylistExportPayload(
                    entries = entries,
                    suggestedFileName = suggestedName,
                )
            }
        },
    )
}

private fun writeM3uPlaylistText(
    context: Context,
    uri: Uri,
    entries: List<M3uEntry>,
    fallbackTitle: String,
) {
    val text = M3uPlaylistPolicy.buildM3u(entries, fallbackTitle)
    val stream = context.contentResolver.openOutputStream(uri, "wt")
        ?: throw IllegalStateException("无法打开所选文件")
    stream.use { output ->
        output.write(text.toByteArray(Charsets.UTF_8))
    }
}
