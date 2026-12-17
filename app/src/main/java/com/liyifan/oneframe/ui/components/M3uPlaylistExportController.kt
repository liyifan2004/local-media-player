/*
[INPUT]: 依赖 android.content.Context/Uri、ActivityResultContracts.CreateDocument、Compose rememberLauncherForActivityResult/rememberCoroutineScope/rememberUpdatedState/LocalContext、runtime.saveable（Saver、rememberSaveable）；依赖 domain（M3uEntry、M3uPlaylistPolicy）；依赖 kotlinx.coroutines（Dispatchers.IO、launch、withContext）
[OUTPUT]: 导出 M3U_PLAYLIST_EXPORT_MIME_TYPE、M3U_EXPORT_MAX_ENTRY_COUNT、M3U_EXPORT_MAX_PAYLOAD_BYTES、M3uPlaylistExportResult、M3uPlaylistExportPayload、M3uPlaylistExportRejection、M3uPlaylistExportPlan、M3uPlaylistExportSavedState、M3uPlaylistExportSessionStore、M3uPlaylistExportController、rememberM3uPlaylistExport、M3uPlaylistExportSavedStateSaver 与纯函数 exportableM3uEntries、suggestedM3uPlaylistExportFileName、m3uPlaylistExportPayloadSizeBytes、planM3uPlaylistExport、createM3uPlaylistExportPayload、encodeM3uPlaylistExportSavedState、decodeM3uPlaylistExportSavedState
[POS]: ui/components 的可复用 M3U8 播放列表导出控制器。条目数上限 M3uPlaylistPolicy.MAX_ENTRY_COUNT、快照字节上限 512KiB 经 planM3uPlaylistExport 校验：空条目静默不启动，超限回调 Failure 拒绝导出。待写入完整条目快照仅保存在进程内有界 M3uPlaylistExportSessionStore（最多 4 份，逐出最旧），rememberSaveable 经 M3uPlaylistExportSavedStateSaver 只保存 token 与条目数/字节数元数据；配置重建后凭 token 取回快照，进程重建 token 丢失时回调 Failure 不静默。Uri 写入在 IO 线程以 UTF-8 buildM3u 完成，取消选择不回调；不依赖具体页面，目录/收藏/历史导出层仅负责条目映射与结果文案。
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import java.util.LinkedHashMap
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val M3U_PLAYLIST_EXPORT_MIME_TYPE = "audio/x-mpegurl"

/** 单次导出最多条目数，与 M3uPlaylistPolicy 解析上限一致。 */
internal const val M3U_EXPORT_MAX_ENTRY_COUNT: Int = M3uPlaylistPolicy.MAX_ENTRY_COUNT

/** 待写入快照 UTF-8 字节上限（512 KiB），防止超大播放列表占用内存或突破事务限制。 */
internal const val M3U_EXPORT_MAX_PAYLOAD_BYTES: Int = 512 * 1024

private const val M3U_EXPORT_MAX_SESSIONS: Int = 4
private const val M3U_EXPORT_STATE_FORMAT_VERSION: String = "m3u-export-state-v1"
private const val M3U_EXPORT_STATE_FIELD_COUNT: Int = 4

internal sealed interface M3uPlaylistExportResult {
    data class Success(val entryCount: Int) : M3uPlaylistExportResult
    data object Failure : M3uPlaylistExportResult
}

internal data class M3uPlaylistExportPayload(
    val entries: List<M3uEntry>,
    val suggestedFileName: String,
)

internal enum class M3uPlaylistExportRejection {
    EMPTY,
    ENTRY_COUNT_LIMIT,
    PAYLOAD_BYTE_LIMIT,
}

internal sealed interface M3uPlaylistExportPlan {
    data class Ready(val payload: M3uPlaylistExportPayload) : M3uPlaylistExportPlan
    data class Rejected(val reason: M3uPlaylistExportRejection) : M3uPlaylistExportPlan
}

/** rememberSaveable 保存的轻量待导出状态：仅 token 与上限元数据，不携带条目标题/URI。 */
internal data class M3uPlaylistExportSavedState(
    val token: String,
    val entryCount: Int,
    val payloadBytes: Long,
)

internal fun m3uPlaylistExportPayloadSizeBytes(payload: M3uPlaylistExportPayload): Long {
    var total = payload.suggestedFileName.toByteArray(Charsets.UTF_8).size.toLong()
    for (entry in payload.entries) {
        total += entry.title.toByteArray(Charsets.UTF_8).size
        total += entry.uri.toByteArray(Charsets.UTF_8).size
        total += entry.durationMs.toString().toByteArray(Charsets.UTF_8).size
    }
    return total
}

/** 将轻量保存状态编码为平铺字符串列表（版本、token、条目数、字节数），供 Saver 保存。 */
internal fun encodeM3uPlaylistExportSavedState(state: M3uPlaylistExportSavedState): List<String> =
    listOf(
        M3U_EXPORT_STATE_FORMAT_VERSION,
        state.token,
        state.entryCount.toString(),
        state.payloadBytes.toString(),
    )

/** 从平铺字符串列表恢复轻量保存状态；版本、字段数、token 或元数据越界时返回 null。 */
internal fun decodeM3uPlaylistExportSavedState(encoded: List<String>): M3uPlaylistExportSavedState? {
    if (encoded.size != M3U_EXPORT_STATE_FIELD_COUNT) return null
    if (encoded[0] != M3U_EXPORT_STATE_FORMAT_VERSION) return null
    val token = encoded[1]
    if (token.isBlank()) return null
    val entryCount = encoded[2].toIntOrNull() ?: return null
    if (entryCount !in 1..M3U_EXPORT_MAX_ENTRY_COUNT) return null
    val payloadBytes = encoded[3].toLongOrNull() ?: return null
    if (payloadBytes !in 0L..M3U_EXPORT_MAX_PAYLOAD_BYTES.toLong()) return null
    return M3uPlaylistExportSavedState(
        token = token,
        entryCount = entryCount,
        payloadBytes = payloadBytes,
    )
}

internal val M3uPlaylistExportSavedStateSaver: Saver<M3uPlaylistExportSavedState?, ArrayList<String>> =
    Saver(
        save = { state -> state?.let { ArrayList(encodeM3uPlaylistExportSavedState(it)) } },
        restore = { saved -> decodeM3uPlaylistExportSavedState(saved) },
    )

/** 进程内有界待导出快照缓存：token 指向完整条目快照，超出容量逐出最旧快照。 */
internal class M3uPlaylistExportSessionStore(
    private val maxSessions: Int = M3U_EXPORT_MAX_SESSIONS,
) {
    private val lock = Any()
    private var nextToken: Long = 0L
    private val sessions = LinkedHashMap<String, M3uPlaylistExportPayload>()

    fun put(payload: M3uPlaylistExportPayload): M3uPlaylistExportSavedState {
        val payloadBytes = m3uPlaylistExportPayloadSizeBytes(payload)
        synchronized(lock) {
            nextToken += 1L
            val token = "m3u-$nextToken"
            while (sessions.size >= maxSessions) {
                val oldestToken = sessions.keys.firstOrNull() ?: break
                sessions.remove(oldestToken)
            }
            sessions[token] = payload
            return M3uPlaylistExportSavedState(
                token = token,
                entryCount = payload.entries.size,
                payloadBytes = payloadBytes,
            )
        }
    }

    fun take(token: String): M3uPlaylistExportPayload? = synchronized(lock) {
        sessions.remove(token)
    }

    fun discard(token: String) {
        synchronized(lock) {
            sessions.remove(token)
        }
    }
}

private val SharedM3uPlaylistExportStore = M3uPlaylistExportSessionStore()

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

/** 校验可导出条目为空与条目数/字节上限，返回可直接写入或拒绝原因。 */
internal fun planM3uPlaylistExport(
    entries: List<M3uEntry>,
    suggestedFileName: String,
): M3uPlaylistExportPlan {
    val validEntries = exportableM3uEntries(entries)
    if (validEntries.isEmpty()) {
        return M3uPlaylistExportPlan.Rejected(M3uPlaylistExportRejection.EMPTY)
    }
    if (validEntries.size > M3U_EXPORT_MAX_ENTRY_COUNT) {
        return M3uPlaylistExportPlan.Rejected(M3uPlaylistExportRejection.ENTRY_COUNT_LIMIT)
    }
    val payload = M3uPlaylistExportPayload(
        entries = validEntries,
        suggestedFileName = suggestedFileName,
    )
    if (m3uPlaylistExportPayloadSizeBytes(payload) > M3U_EXPORT_MAX_PAYLOAD_BYTES.toLong()) {
        return M3uPlaylistExportPlan.Rejected(M3uPlaylistExportRejection.PAYLOAD_BYTE_LIMIT)
    }
    return M3uPlaylistExportPlan.Ready(payload)
}

internal fun createM3uPlaylistExportPayload(
    entries: List<M3uEntry>,
    suggestedFileName: String,
): M3uPlaylistExportPayload? =
    (planM3uPlaylistExport(entries, suggestedFileName) as? M3uPlaylistExportPlan.Ready)?.payload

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
    var isExporting by rememberSaveable { mutableStateOf(false) }
    var pendingSavedState by rememberSaveable(stateSaver = M3uPlaylistExportSavedStateSaver) {
        mutableStateOf<M3uPlaylistExportSavedState?>(null)
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(M3U_PLAYLIST_EXPORT_MIME_TYPE),
    ) { uri ->
        val savedState = pendingSavedState
        pendingSavedState = null
        val pending = savedState?.let { state -> SharedM3uPlaylistExportStore.take(state.token) }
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

    fun startExport(entries: List<M3uEntry>, suggestedFileName: String) {
        if (isExporting) return
        when (val plan = planM3uPlaylistExport(entries, suggestedFileName)) {
            is M3uPlaylistExportPlan.Rejected -> {
                if (plan.reason != M3uPlaylistExportRejection.EMPTY) {
                    latestOnResult(M3uPlaylistExportResult.Failure)
                }
            }
            is M3uPlaylistExportPlan.Ready -> {
                val savedState = SharedM3uPlaylistExportStore.put(plan.payload)
                pendingSavedState = savedState
                isExporting = true
                val launched = runCatching { launcher.launch(plan.payload.suggestedFileName) }
                if (launched.isFailure) {
                    SharedM3uPlaylistExportStore.discard(savedState.token)
                    pendingSavedState = null
                    isExporting = false
                    latestOnResult(M3uPlaylistExportResult.Failure)
                }
            }
        }
    }

    return M3uPlaylistExportController(
        isExporting = isExporting,
        launchWithSourceName = { entries, sourceName ->
            startExport(
                entries = entries,
                suggestedFileName = suggestedM3uPlaylistExportFileName(
                    sourceName = sourceName,
                    fallbackStem = fallbackStem,
                ),
            )
        },
        launchWithSuggestedFileName = { entries, suggestedName ->
            startExport(entries = entries, suggestedFileName = suggestedName)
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
