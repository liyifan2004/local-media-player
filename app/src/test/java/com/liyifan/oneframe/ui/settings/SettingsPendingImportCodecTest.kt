/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.settings 的 PendingBackupImport、encodePendingBackupImport、decodePendingBackupImport、isLibraryBackupWithinLimit 与 domain（LibraryBackup）
[OUTPUT]: 导出 SettingsPendingImportCodecTest（空值、设置导入 URI 往返、媒体库导入摘要往返且不携带完整 JSON、特殊字符转义、损坏文本回退 null 与媒体库导出大小上限判定）
[POS]: ui/settings 的单元测试。锁定待确认备份导入的 rememberSaveable 轻量编码格式（仅来源 URI 与摘要计数）及媒体库导出 2MB 上限门禁。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.domain.LibraryBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsPendingImportCodecTest {
    @Test
    fun null_pending_import_encodes_and_decodes_as_null() {
        assertNull(encodePendingBackupImport(null))
        assertNull(decodePendingBackupImport(null))
    }

    @Test
    fun settings_import_round_trips_source_uri_only() {
        val pending = PendingBackupImport.SettingsImport(
            sourceUri = "content://com.android.providers.downloads.documents/document/42",
        )
        val encoded = encodePendingBackupImport(pending)
        assertEquals(pending, decodePendingBackupImport(encoded))
        assertEquals("settings:content://com.android.providers.downloads.documents/document/42", encoded)
    }

    @Test
    fun library_import_round_trips_summary_without_entries_json() {
        val pending = PendingBackupImport.LibraryImport(
            sourceUri = "content://com.android.providers.downloads.documents/document/99",
            totalCount = 3000,
            matchedCount = 2400,
            skippedCount = 600,
            taggedCount = 120,
        )
        val encoded = encodePendingBackupImport(pending)
        assertEquals(pending, decodePendingBackupImport(encoded))
        assertTrue(encoded.orEmpty().length < 256)
        assertFalse(encoded.orEmpty().contains("\"items\""))
    }

    @Test
    fun uri_special_characters_are_escaped_and_restored() {
        val uri = "content://media/external/file/1%0Aline\nbreak"
        val encoded = encodePendingBackupImport(PendingBackupImport.SettingsImport(sourceUri = uri))
        assertFalse(encoded.orEmpty().contains("\n"))
        assertEquals(
            PendingBackupImport.SettingsImport(sourceUri = uri),
            decodePendingBackupImport(encoded),
        )
    }

    @Test
    fun malformed_payload_restores_as_null() {
        assertNull(decodePendingBackupImport("unknown:payload"))
        assertNull(decodePendingBackupImport("settings:"))
        assertNull(decodePendingBackupImport("library:\nuri-only"))
        assertNull(decodePendingBackupImport("library:\n\n1\n2\n3\n4"))
        assertNull(decodePendingBackupImport("library:content://x\nnot-int\n2\n3\n4"))
    }

    @Test
    fun library_backup_export_limit_matches_import_max_bytes() {
        assertEquals(2 * 1024 * 1024, LibraryBackup.MAX_BYTES)
        assertEquals("2MB", LibraryBackup.MAX_SIZE_LABEL)
        assertEquals(LibraryBackup.MAX_SIZE_LABEL, LIBRARY_BACKUP_LIMIT_LABEL)
        val small = LibraryBackup.encode(
            listOf(
                com.liyifan.oneframe.domain.LibraryBackupEntry(
                    uri = "content://media/video/1",
                    positionMs = 1_000L,
                ),
            ),
        )
        assertTrue(isLibraryBackupWithinLimit(small))
        val exact = "a".repeat(LibraryBackup.MAX_BYTES)
        assertTrue(isLibraryBackupWithinLimit(exact))
        assertFalse(isLibraryBackupWithinLimit(exact + "a"))
        assertFalse(isLibraryBackupWithinLimit("a".repeat(LibraryBackup.MAX_BYTES - 1) + "汉"))
    }
}
