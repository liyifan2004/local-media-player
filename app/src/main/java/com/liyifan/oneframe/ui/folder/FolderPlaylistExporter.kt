/*
[INPUT]: 依赖 android.content.Context、androidx.annotation.StringRes、Compose runtime.Composable、ui.platform.LocalContext/LocalResources、R.string 的 folder_playlist_export_* 字符串资源；依赖 domain.M3uEntry；依赖 ui.components（rememberM3uPlaylistExport、M3uPlaylistExportResult、M3uPlaylistExportRejection、M3U_PLAYLIST_EXPORT_MIME_TYPE、M3U_EXPORT_MAX_ENTRY_COUNT、M3U_EXPORT_MAX_PAYLOAD_BYTES）
[OUTPUT]: 导出 FolderPlaylistExport、rememberFolderPlaylistExport、FolderPlaylistExportRejectionMessage、folderPlaylistExportRejectionMessageSpec、PLAYLIST_EXPORT_MIME_TYPE 与 playlistSourceName
[POS]: ui/folder 的 M3U8 播放列表导出适配层。rememberFolderPlaylistExport 把来源文件夹名与当前可见条目交给共享 ui.components 导出控制器，并把成功结果、写入失败与条目过多/文件过大拒绝原因按当前语言资源化为目录页文案经 onMessage 回传；拒绝文案不引导重试；不持有文件选择器、待写入快照或 IO 逻辑，取消选择不提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.ui.components.M3U_EXPORT_MAX_ENTRY_COUNT
import com.liyifan.oneframe.ui.components.M3U_EXPORT_MAX_PAYLOAD_BYTES
import com.liyifan.oneframe.ui.components.M3U_PLAYLIST_EXPORT_MIME_TYPE
import com.liyifan.oneframe.ui.components.M3uPlaylistExportRejection
import com.liyifan.oneframe.ui.components.M3uPlaylistExportResult
import com.liyifan.oneframe.ui.components.rememberM3uPlaylistExport

internal const val PLAYLIST_EXPORT_MIME_TYPE = M3U_PLAYLIST_EXPORT_MIME_TYPE
internal fun playlistSourceName(folderName: String?, currentPath: String): String =
    folderName?.trim().orEmpty().ifEmpty { currentPath.substringAfterLast('/') }

internal class FolderPlaylistExport(
    val isExporting: Boolean,
    val onExportRequested: (folderName: String, entries: List<M3uEntry>) -> Unit,
)

/** 导出上限拒绝原因对应的文案资源与格式化参数；空列表静默无文案。 */
internal data class FolderPlaylistExportRejectionMessage(
    @StringRes val messageRes: Int,
    val formatArg: Int,
)

internal fun folderPlaylistExportRejectionMessageSpec(
    reason: M3uPlaylistExportRejection,
): FolderPlaylistExportRejectionMessage? = when (reason) {
    M3uPlaylistExportRejection.EMPTY -> null
    M3uPlaylistExportRejection.ENTRY_COUNT_LIMIT -> FolderPlaylistExportRejectionMessage(
        messageRes = R.string.folder_playlist_export_too_many_entries,
        formatArg = M3U_EXPORT_MAX_ENTRY_COUNT,
    )
    M3uPlaylistExportRejection.PAYLOAD_BYTE_LIMIT -> FolderPlaylistExportRejectionMessage(
        messageRes = R.string.folder_playlist_export_too_large,
        formatArg = M3U_EXPORT_MAX_PAYLOAD_BYTES / 1024,
    )
}

internal fun folderPlaylistExportRejectionMessage(
    context: Context,
    reason: M3uPlaylistExportRejection,
): String? = folderPlaylistExportRejectionMessageSpec(reason)?.let { spec ->
    context.getString(spec.messageRes, spec.formatArg)
}

@Composable
internal fun rememberFolderPlaylistExport(
    onMessage: (String) -> Unit,
): FolderPlaylistExport {
    val context = LocalContext.current
    val resources = LocalResources.current
    val controller = rememberM3uPlaylistExport(
        onResult = { result ->
            onMessage(
                when (result) {
                    is M3uPlaylistExportResult.Success -> context.resources.getQuantityString(
                        R.plurals.folder_playlist_export_success_format,
                        result.entryCount,
                        result.entryCount,
                    )
                    M3uPlaylistExportResult.Failure ->
                        resources.getString(R.string.folder_playlist_export_failed)
                },
            )
        },
        onRejected = { reason ->
            folderPlaylistExportRejectionMessage(context, reason)?.let(onMessage)
        },
    )
    return FolderPlaylistExport(
        isExporting = controller.isExporting,
        onExportRequested = { folderName, entries ->
            controller.launch(entries = entries, sourceName = folderName)
        },
    )
}
