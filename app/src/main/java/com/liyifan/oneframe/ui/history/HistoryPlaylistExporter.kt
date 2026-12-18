/*
[INPUT]: 依赖 Compose runtime.Composable、ui.platform.LocalContext/LocalResources、R.string 的 history_export_* 字符串资源；依赖 domain（HistoryGroupingPolicy、HistoryGroupKey、M3uEntry、M3uPlaylistPolicy）；依赖同包 HistoryEntry；依赖 ui.components（rememberM3uPlaylistExport、M3uPlaylistExportResult、M3U_PLAYLIST_EXPORT_MIME_TYPE）
[OUTPUT]: 导出 HistoryPlaylistExport、rememberHistoryPlaylistExport、HISTORY_PLAYLIST_EXPORT_MIME_TYPE 与纯函数 historyPlaylistEntries
[POS]: ui/history 的 M3U8 播放列表导出适配层。historyPlaylistEntries 把当前筛选后的可见历史条目按页面日期分组展示顺序展平为 M3uEntry 快照，标题为空回退文件名并跳过空白 URI；rememberHistoryPlaylistExport 把来源名与条目交给共享 ui.components 导出控制器，并把成功/失败结果资源化为历史页文案经 onMessage 回传；不持有文件选择器、待写入快照或 IO 逻辑，取消选择不提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.HistoryGroupKey
import com.liyifan.oneframe.domain.HistoryGroupingPolicy
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import com.liyifan.oneframe.ui.components.M3U_PLAYLIST_EXPORT_MIME_TYPE
import com.liyifan.oneframe.ui.components.M3uPlaylistExportResult
import com.liyifan.oneframe.ui.components.rememberM3uPlaylistExport
import java.util.TimeZone

internal const val HISTORY_PLAYLIST_EXPORT_MIME_TYPE = M3U_PLAYLIST_EXPORT_MIME_TYPE

/** 按页面日期分组展示顺序把可见历史条目映射为 M3uEntry 快照，标题为空回退文件名并跳过空白 URI。 */
internal fun historyPlaylistEntries(
    entries: List<HistoryEntry>,
    nowMs: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
): List<M3uEntry> {
    val entriesById = entries.associateBy { entry -> entry.item.id }
    val groups = HistoryGroupingPolicy.groupHistoryPages(
        entries = entries.map { entry ->
            HistoryGroupKey(
                id = entry.item.id,
                playedAtMs = entry.item.lastPlayedAt ?: 0L,
            )
        },
        nowMs = nowMs,
        timeZone = timeZone,
    )
    return groups
        .flatMap { group -> group.entries.mapNotNull { key -> entriesById[key.id] } }
        .mapNotNull { entry ->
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

internal class HistoryPlaylistExport(
    val isExporting: Boolean,
    val onExportRequested: (sourceName: String, entries: List<M3uEntry>) -> Unit,
)

@Composable
internal fun rememberHistoryPlaylistExport(
    onMessage: (String) -> Unit,
): HistoryPlaylistExport {
    val context = LocalContext.current
    val resources = LocalResources.current
    val controller = rememberM3uPlaylistExport(onResult = { result ->
        onMessage(
            when (result) {
                is M3uPlaylistExportResult.Success -> context.resources.getQuantityString(
                    R.plurals.history_export_playlist_success_format,
                    result.entryCount,
                    result.entryCount,
                )
                M3uPlaylistExportResult.Failure ->
                    resources.getString(R.string.history_export_playlist_failed)
            },
        )
    })
    return HistoryPlaylistExport(
        isExporting = controller.isExporting,
        onExportRequested = { sourceName, entries ->
            controller.launch(entries = entries, sourceName = sourceName)
        },
    )
}
