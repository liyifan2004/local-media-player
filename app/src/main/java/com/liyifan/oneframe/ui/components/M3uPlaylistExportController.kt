/*
[INPUT]: 依赖 android.content.Context/Uri、ActivityResultContracts.CreateDocument、Compose rememberLauncherForActivityResult/rememberCoroutineScope/rememberUpdatedState/LocalContext；依赖 domain（M3uEntry、M3uPlaylistPolicy）；依赖 kotlinx.coroutines（Dispatchers.IO、launch、withContext）
[OUTPUT]: 导出 M3U_PLAYLIST_EXPORT_MIME_TYPE、M3uPlaylistExportResult、M3uPlaylistExportPayload、M3uPlaylistExportController、rememberM3uPlaylistExport 与纯函数 exportableM3uEntries、suggestedM3uPlaylistExportFileName、createM3uPlaylistExportPayload
[POS]: ui/components 的可复用 M3U8 播放列表导出控制器。导出时经字符串资源传入本地化回退标题与文件名主干。rememberM3uPlaylistExport 持有 CreateDocument 文件选择器、待写入条目快照与导出中状态；调用方按来源名或给定文件名启动导出，回调 Uri 后在 IO 线程写 UTF-8 M3U 文本并经 onResult 回传成功条目数或失败；取消选择不回调。不依赖具体页面，目录/收藏/历史导出层仅负责条目映射与结果文案。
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
    var pendingExport by remember { mutableStateOf<M3uPlaylistExportPayload?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(M3U_PLAYLIST_EXPORT_MIME_TYPE),
    ) { uri ->
        val pending = pendingExport
        pendingExport = null
        if (uri == null || pending == null) {
            isExporting = false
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
