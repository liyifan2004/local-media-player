/*
[INPUT]: 依赖 android.content.Context/Uri、ActivityResultContracts.CreateDocument、Compose rememberLauncherForActivityResult/rememberUpdatedState/LocalContext、lifecycle-runtime-compose.collectAsStateWithLifecycle、runtime（saveable.Saver、rememberSaveable）；依赖 domain（M3uEntry、M3uPlaylistPolicy）；依赖 util.AppLog、util.withAppLocale；依赖 kotlinx.coroutines（CancellationException、CoroutineScope、Dispatchers、SupervisorJob、flow.MutableStateFlow/StateFlow/asStateFlow、launch）
[OUTPUT]: 导出 M3U_PLAYLIST_EXPORT_MIME_TYPE、M3U_EXPORT_MAX_ENTRY_COUNT、M3U_EXPORT_MAX_PAYLOAD_BYTES、M3uPlaylistExportResult、M3uPlaylistExportRejection、M3uPlaylistExportPayload、M3uPlaylistExportRejection、M3uPlaylistExportPlan、M3uPlaylistExportSavedState、M3uPlaylistExportCompletion、M3uPlaylistExportRunState、M3uPlaylistExportSessionStore、M3uPlaylistExportExecutor、M3uPlaylistExportController、rememberM3uPlaylistExport、M3uPlaylistExportSavedStateSaver 与纯函数 exportableM3uEntries、suggestedM3uPlaylistExportFileName、m3uPlaylistExportPayloadSizeBytes、planM3uPlaylistExport、createM3uPlaylistExportPayload、encodeM3uPlaylistExportSavedState、decodeM3uPlaylistExportSavedState
[POS]: ui/components 的可复用 M3U8 播放列表导出控制器。条目数上限 M3uPlaylistPolicy.MAX_ENTRY_COUNT、快照字节上限 512KiB 经 planM3uPlaylistExport 校验：空条目静默不启动，条目数或字节超限经可选 onRejected 回调明确拒绝原因（调用方未提供时回退 Failure 保持兼容）；写入失败或 token 丢失回调 Failure 引导重试。待写入完整条目快照仅保存在进程内有界 M3uPlaylistExportSessionStore（最多 4 份，逐出最旧），rememberSaveable 经 M3uPlaylistExportSavedStateSaver 只保存 token 与条目数/字节数元数据；配置重建后凭 token 取回快照，进程重建 token 丢失时回调 Failure 不静默。Uri 写入由进程级 M3uPlaylistExportExecutor 在 IO 协程执行并广播运行状态与结果，组合经 collectAsStateWithLifecycle 随生命周期收集运行状态，组合重建仍可恢复导出中状态并消费结果；取消选择不回调；不依赖具体页面，目录/收藏/历史导出层仅负责条目映射与结果文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.util.withAppLocale
import java.util.LinkedHashMap
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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

internal data class M3uPlaylistExportCompletion(
    val token: String,
    val result: M3uPlaylistExportResult,
)

internal data class M3uPlaylistExportRunState(
    val token: String? = null,
    val isExporting: Boolean = false,
    val completion: M3uPlaylistExportCompletion? = null,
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

/**
 * 进程级 M3U 导出写入执行器：写入任务不随组合销毁取消，运行状态与结果经 StateFlow 广播，
 * 页面配置重建后继续显示导出中并消费同一 token 的结果；新导出开始时清空未消费的旧结果。
 */
internal class M3uPlaylistExportExecutor(
    private val scope: CoroutineScope,
) {
    private val lock = Any()
    private val _state = MutableStateFlow(M3uPlaylistExportRunState())
    val state: StateFlow<M3uPlaylistExportRunState> = _state.asStateFlow()

    fun start(token: String, entryCount: Int, write: suspend () -> Boolean) {
        synchronized(lock) {
            _state.value = M3uPlaylistExportRunState(token = token, isExporting = true)
        }
        scope.launch {
            val succeeded = try {
                write()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                AppLog.w(TAG, "写入 M3U 播放列表失败 token=$token", error)
                false
            }
            synchronized(lock) {
                if (_state.value.token == token) {
                    _state.value = M3uPlaylistExportRunState(
                        token = token,
                        isExporting = false,
                        completion = M3uPlaylistExportCompletion(
                            token = token,
                            result = if (succeeded) {
                                M3uPlaylistExportResult.Success(entryCount)
                            } else {
                                M3uPlaylistExportResult.Failure
                            },
                        ),
                    )
                }
            }
        }
    }

    fun consume(token: String) {
        synchronized(lock) {
            if (_state.value.completion?.token == token) {
                _state.value = _state.value.copy(completion = null)
            }
        }
    }

    internal fun resetForTest() {
        synchronized(lock) {
            _state.value = M3uPlaylistExportRunState()
        }
    }

    private companion object {
        const val TAG = "M3uPlaylistExportExecutor"
    }
}

private val SharedM3uPlaylistExportStore = M3uPlaylistExportSessionStore()
private val SharedM3uPlaylistExportExecutor = M3uPlaylistExportExecutor(
    CoroutineScope(SupervisorJob() + Dispatchers.IO),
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
    onRejected: ((M3uPlaylistExportRejection) -> Unit)? = null,
): M3uPlaylistExportController {
    val context = LocalContext.current.applicationContext
    val localizedContext = context.withAppLocale()
    val fallbackTitle = localizedContext.getString(com.liyifan.oneframe.R.string.media_fallback_untitled)
    val fallbackStem = localizedContext.getString(com.liyifan.oneframe.R.string.playlist_fallback_file_stem)
    val latestOnResult by rememberUpdatedState(onResult)
    val latestOnRejected by rememberUpdatedState(onRejected)
    var isAwaitingDocument by rememberSaveable { mutableStateOf(false) }
    var activeExportToken by rememberSaveable { mutableStateOf("") }
    var pendingSavedState by rememberSaveable(stateSaver = M3uPlaylistExportSavedStateSaver) {
        mutableStateOf<M3uPlaylistExportSavedState?>(null)
    }
    val runState by SharedM3uPlaylistExportExecutor.state.collectAsStateWithLifecycle()
    val completion = runState.completion
    LaunchedEffect(completion?.token, activeExportToken) {
        val current = completion ?: return@LaunchedEffect
        if (current.token != activeExportToken) return@LaunchedEffect
        activeExportToken = ""
        SharedM3uPlaylistExportExecutor.consume(current.token)
        latestOnResult(current.result)
    }
    val isExporting = isAwaitingDocument ||
        runState.isExporting ||
        (completion != null && completion.token == activeExportToken)

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(M3U_PLAYLIST_EXPORT_MIME_TYPE),
    ) { uri ->
        val savedState = pendingSavedState
        pendingSavedState = null
        isAwaitingDocument = false
        val pending = savedState?.let { state -> SharedM3uPlaylistExportStore.take(state.token) }
        if (uri == null) {
            activeExportToken = ""
            return@rememberLauncherForActivityResult
        }
        if (pending == null) {
            activeExportToken = ""
            latestOnResult(M3uPlaylistExportResult.Failure)
            return@rememberLauncherForActivityResult
        }
        val token = savedState?.token.orEmpty()
        activeExportToken = token
        SharedM3uPlaylistExportExecutor.start(token, pending.entries.size) {
            runCatching {
                writeM3uPlaylistText(context, uri, pending.entries, fallbackTitle)
            }.isSuccess
        }
    }

    fun startExport(entries: List<M3uEntry>, suggestedFileName: String) {
        if (isAwaitingDocument || SharedM3uPlaylistExportExecutor.state.value.isExporting) return
        when (val plan = planM3uPlaylistExport(entries, suggestedFileName)) {
            is M3uPlaylistExportPlan.Rejected -> {
                val fallbackResult = M3uPlaylistExportResult.Failure
                val rejectionHandler = latestOnRejected
                when (plan.reason) {
                    M3uPlaylistExportRejection.EMPTY -> Unit
                    M3uPlaylistExportRejection.ENTRY_COUNT_LIMIT,
                    M3uPlaylistExportRejection.PAYLOAD_BYTE_LIMIT,
                    -> if (rejectionHandler != null) {
                        rejectionHandler(plan.reason)
                    } else {
                        latestOnResult(fallbackResult)
                    }
                }
            }
            is M3uPlaylistExportPlan.Ready -> {
                val savedState = SharedM3uPlaylistExportStore.put(plan.payload)
                pendingSavedState = savedState
                activeExportToken = savedState.token
                isAwaitingDocument = true
                val launched = runCatching { launcher.launch(plan.payload.suggestedFileName) }
                if (launched.isFailure) {
                    SharedM3uPlaylistExportStore.discard(savedState.token)
                    pendingSavedState = null
                    activeExportToken = ""
                    isAwaitingDocument = false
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
