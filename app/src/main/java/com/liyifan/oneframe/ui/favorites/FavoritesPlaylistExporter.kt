/*
[INPUT]: 依赖 Compose runtime.Composable、ui.platform.LocalContext/LocalResources、R.string 的 favorites_export_* 字符串资源；依赖 domain（M3uEntry、M3uPlaylistPolicy）；依赖同包 FavoriteGroup；依赖 ui.components（rememberM3uPlaylistExport、M3uPlaylistExportResult、M3U_PLAYLIST_EXPORT_MIME_TYPE）
[OUTPUT]: 导出 FavoritesPlaylistExport、rememberFavoritesPlaylistExport、FAVORITES_PLAYLIST_EXPORT_MIME_TYPE 与纯函数 favoritePlaylistEntries
[POS]: ui/favorites 的 M3U8 播放列表导出适配层。favoritePlaylistEntries 把当前筛选/标签/排序后的分组按展示顺序展平为 M3uEntry 快照并过滤空白 URI；rememberFavoritesPlaylistExport 把来源名与条目交给共享 ui.components 导出控制器，并把成功/失败结果资源化为收藏页文案经 onMessage 回传；不持有文件选择器、待写入快照或 IO 逻辑，取消选择不提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import com.liyifan.oneframe.ui.components.M3U_PLAYLIST_EXPORT_MIME_TYPE
import com.liyifan.oneframe.ui.components.M3uPlaylistExportResult
import com.liyifan.oneframe.ui.components.rememberM3uPlaylistExport

internal const val FAVORITES_PLAYLIST_EXPORT_MIME_TYPE = M3U_PLAYLIST_EXPORT_MIME_TYPE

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

@Composable
internal fun rememberFavoritesPlaylistExport(
    onMessage: (String) -> Unit,
): FavoritesPlaylistExport {
    val context = LocalContext.current
    val resources = LocalResources.current
    val controller = rememberM3uPlaylistExport(onResult = { result ->
        onMessage(
            when (result) {
                is M3uPlaylistExportResult.Success -> context.resources.getQuantityString(
                    R.plurals.favorites_export_playlist_success_format,
                    result.entryCount,
                    result.entryCount,
                )
                M3uPlaylistExportResult.Failure ->
                    resources.getString(R.string.favorites_export_playlist_failed)
            },
        )
    })
    return FavoritesPlaylistExport(
        isExporting = controller.isExporting,
        onExportRequested = { sourceName, entries ->
            controller.launch(entries = entries, sourceName = sourceName)
        },
    )
}
