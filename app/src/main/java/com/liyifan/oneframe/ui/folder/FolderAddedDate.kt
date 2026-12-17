/*
[INPUT]: 依赖 java.util.Calendar、java.util.Locale 与 java.util.TimeZone
[OUTPUT]: 导出 FolderAddedDate 与 folderAddedDateParts、formatFolderAddedDate 纯函数
[POS]: ui/folder 的列表「添加于」日期本地化纯规则。FolderMediaItems 按中英资源格式串（中文年月日、英文月/日/年，与播放历史一致）渲染时间戳，替换固定 yyyy-MM-dd；非正时间戳返回未知文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

internal data class FolderAddedDate(
    val year: Int,
    val month: Int,
    val day: Int,
)

internal fun folderAddedDateParts(
    epochMs: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
): FolderAddedDate? {
    if (epochMs <= 0L) return null
    val calendar = Calendar.getInstance(timeZone, Locale.ROOT)
    calendar.timeInMillis = epochMs
    return FolderAddedDate(
        year = calendar.get(Calendar.YEAR),
        month = calendar.get(Calendar.MONTH) + 1,
        day = calendar.get(Calendar.DAY_OF_MONTH),
    )
}

internal fun formatFolderAddedDate(
    epochMs: Long,
    fullDateFormat: String,
    unknownText: String,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val parts = folderAddedDateParts(epochMs, timeZone) ?: return unknownText
    return String.format(Locale.ROOT, fullDateFormat, parts.year, parts.month, parts.day)
}
