/*
[INPUT]: 依赖 android.content.Context 与 resources.getQuantityString、R.string/R.plurals 的 import_* 字符串资源；依赖 domain.ImportSummary 与同包 ImportNotice
[OUTPUT]: 导出 internal formatImportSummary(context, summary)、internal formatImportNotice(context, notice) 与 internal importTaskStateNotice(state)
[POS]: ui/importflow 的导入结果与一次性通知文案格式化层。AppNavHost 在导入完成后调用 formatImportSummary 回传首页 Snackbar，ImportRoute 用 formatImportNotice 展示离开页面后的结果/失效选择/取消扫描提示；数量文案按复数资源本地化，中文与英文共用同一实现。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import android.content.Context
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.ImportTaskState
import com.liyifan.oneframe.domain.ImportSummary

/** 按当前语言格式化导入汇总；首页回传消息与导入页离开后通知共用同一实现。 */
internal fun formatImportSummary(context: Context, summary: ImportSummary): String {
    if (
        summary.foldersImported == 0 &&
        summary.foldersReused > 0 &&
        summary.filesImported == 0 &&
        summary.filesSkipped > 0
    ) {
        return context.resources.getQuantityString(
            R.plurals.import_result_already_imported_format,
            summary.filesSkipped,
            summary.filesSkipped,
        )
    }
    val resources = context.resources
    val folderPart = when {
        summary.foldersImported > 0 && summary.foldersReused > 0 -> resources.getQuantityString(
            R.plurals.import_result_folders_imported_and_reused,
            summary.foldersImported,
            summary.foldersImported,
            summary.foldersReused,
        )
        summary.foldersImported > 0 -> resources.getQuantityString(
            R.plurals.import_result_folders_imported,
            summary.foldersImported,
            summary.foldersImported,
        )
        summary.foldersReused > 0 -> context.getString(R.string.import_result_folders_reused)
        else -> return context.getString(R.string.import_result_no_media)
    }
    val filePart = when {
        summary.filesImported > 0 && summary.filesSkipped > 0 -> resources.getQuantityString(
            R.plurals.import_result_file_imported_and_skipped,
            summary.filesImported,
            summary.filesImported,
            summary.filesSkipped,
        )
        summary.filesImported > 0 -> resources.getQuantityString(
            R.plurals.import_result_file_imported,
            summary.filesImported,
            summary.filesImported,
        )
        summary.filesSkipped > 0 -> resources.getQuantityString(
            R.plurals.import_result_file_skipped,
            summary.filesSkipped,
            summary.filesSkipped,
        )
        else -> return folderPart
    }
    return folderPart + context.getString(R.string.import_result_separator) + filePart
}

/** 把后台导入任务终态映射为一次性通知；进行中或空闲返回 null。 */
internal fun importTaskStateNotice(state: ImportTaskState): ImportNotice? = when (state) {
    ImportTaskState.Idle,
    ImportTaskState.Running,
    -> null
    is ImportTaskState.Succeeded -> ImportNotice.Succeeded(state.summary)
    is ImportTaskState.Failed -> ImportNotice.Failed(state.detail)
}

/** 把后台导入终态与恢复/取消提示翻译为当前语言文本。 */
internal fun formatImportNotice(context: Context, notice: ImportNotice): String = when (notice) {
    is ImportNotice.Succeeded -> formatImportSummary(context, notice.summary)
    is ImportNotice.Failed -> context.getString(R.string.import_error_import_failed_format)
    is ImportNotice.DroppedSelections -> context.resources.getQuantityString(
        R.plurals.import_restore_dropped_format,
        notice.count,
        notice.count,
    )
    ImportNotice.ScanCancelled -> context.getString(R.string.import_scan_cancelled)
}
