/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.settings 的 PendingBackupImport、encodePendingBackupImport、decodePendingBackupImport 与 domain（AppSettings、AppThemeId、LibraryBackupEntry）
[OUTPUT]: 导出 SettingsPendingImportCodecTest（空值、设置导入往返、媒体库导入往返、损坏文本回退 null 4 个用例）
[POS]: ui/settings 的单元测试。锁定待确认备份导入的 rememberSaveable 编码格式与恢复缺失语义。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.LibraryBackupEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsPendingImportCodecTest {
    @Test
    fun null_pending_import_encodes_and_decodes_as_null() {
        assertNull(encodePendingBackupImport(null))
        assertNull(decodePendingBackupImport(null))
    }

    @Test
    fun settings_import_round_trips() {
        val pending = PendingBackupImport.SettingsImport(
            AppSettings(
                themeId = AppThemeId.INK_GILT,
                offlineMode = true,
                resumeRewindSeconds = 5,
            ),
        )
        val encoded = encodePendingBackupImport(pending)
        assertEquals(pending, decodePendingBackupImport(encoded))
    }

    @Test
    fun library_import_round_trips_entries_and_summary_counts() {
        val pending = PendingBackupImport.LibraryImport(
            entries = listOf(
                LibraryBackupEntry(
                    uri = "content://media/video/1",
                    positionMs = 42_000L,
                    lastPlayedAt = 1_700_000_000_000L,
                    isFavorite = true,
                    tags = listOf("收藏", "课程"),
                    isHidden = true,
                ),
            ),
            totalCount = 3,
            matchedCount = 2,
            skippedCount = 1,
            taggedCount = 1,
        )
        val encoded = encodePendingBackupImport(pending)
        assertEquals(pending, decodePendingBackupImport(encoded))
    }

    @Test
    fun malformed_payload_restores_as_null() {
        assertNull(decodePendingBackupImport("unknown:payload"))
        assertNull(decodePendingBackupImport("settings:{bad json"))
        assertNull(decodePendingBackupImport("library:\n1\n2\n3\n4\nnot-json"))
    }
}
