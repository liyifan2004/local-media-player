/*
[INPUT]: 依赖 JUnit 4、java.util.TimeZone 与同包 FolderAddedDate/folderAddedDateParts/formatFolderAddedDate
[OUTPUT]: 导出 FolderAddedDateTest（时间戳分解、中文年月日与英文月/日/年格式、非正时间戳回退未知文案）
[POS]: ui/folder 列表「添加于」日期本地化纯函数单测，锁定与历史页一致的本地日期输出。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderAddedDateTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val shanghai: TimeZone = TimeZone.getTimeZone("Asia/Shanghai")
    private val sampleEpochMs = 1_700_000_000_000L

    @Test
    fun parts_follow_requested_time_zone() {
        val utcParts = folderAddedDateParts(sampleEpochMs, utc)
        assertEquals(FolderAddedDate(year = 2023, month = 11, day = 14), utcParts)

        val shanghaiParts = folderAddedDateParts(sampleEpochMs, shanghai)
        assertEquals(FolderAddedDate(year = 2023, month = 11, day = 15), shanghaiParts)
    }

    @Test
    fun format_uses_localized_resource_pattern() {
        assertEquals(
            "2023年11月15日",
            formatFolderAddedDate(sampleEpochMs, "%1\$d年%2\$d月%3\$d日", "未知", shanghai),
        )
        assertEquals(
            "11/15/2023",
            formatFolderAddedDate(sampleEpochMs, "%2\$d/%3\$d/%1\$d", "Unknown", shanghai),
        )
    }

    @Test
    fun non_positive_timestamp_returns_unknown() {
        assertNull(folderAddedDateParts(0L, utc))
        assertNull(folderAddedDateParts(-1L, utc))
        assertEquals(
            "添加时间未知",
            formatFolderAddedDate(0L, "%1\$d年%2\$d月%3\$d日", "添加时间未知", utc),
        )
    }
}
