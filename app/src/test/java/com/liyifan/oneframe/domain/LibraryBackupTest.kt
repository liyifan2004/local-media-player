/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.LibraryBackup、LibraryBackupEntry、MergeStats
[OUTPUT]: 导出 LibraryBackupTest（16 个用例：round-trip、空库、字符串转义与 Unicode、未知字段忽略、版本校验、坏 JSON、字段类型错误、缺失/空 URI、缺少条目列表、超大文件、负进度与缺失字段归一化、合并匹配统计、重复 URI 去重、空 URI 跳过、同时间戳保留后者、sanitizeEntry）
[POS]: domain 层媒体库备份编解码与合并规则的纯 JVM 单元测试。锁定 version=1 的 JSON 契约（仅 uri/positionMs/lastPlayedAt/isFavorite）、512KB 上限、字段校验、进度夹取与按 URI 合并统计规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryBackupTest {
    private fun decodeSuccess(raw: String): List<LibraryBackupEntry> =
        when (val result = LibraryBackup.decode(raw)) {
            is LibraryBackup.DecodeResult.Success -> result.entries
            is LibraryBackup.DecodeResult.Failure -> throw AssertionError("解码失败：${result.message}")
        }

    private fun decodeFailure(raw: String): LibraryBackup.DecodeResult.Failure =
        when (val result = LibraryBackup.decode(raw)) {
            is LibraryBackup.DecodeResult.Failure -> result
            is LibraryBackup.DecodeResult.Success -> throw AssertionError("预期解码失败，却得到 $result")
        }

    @Test
    fun encode_then_decode_round_trips_all_fields() {
        val original = listOf(
            LibraryBackupEntry(
                uri = "content://media/external/video/media/42?token=a%20b&x=1",
                positionMs = 123_456L,
                lastPlayedAt = 1_700_000_000_000L,
                isFavorite = true,
            ),
            LibraryBackupEntry(
                uri = "content://media/external/audio/media/7",
                positionMs = 0L,
                lastPlayedAt = null,
                isFavorite = false,
            ),
            LibraryBackupEntry(
                uri = "content://media/external/video/media/99",
                positionMs = 5_000L,
                lastPlayedAt = 1_600_000_000_000L,
                isFavorite = false,
            ),
        )
        val encoded = LibraryBackup.encode(original)
        assertTrue(encoded.contains("\"version\":1"))
        assertTrue(encoded.contains("\"items\":["))
        assertEquals(original, decodeSuccess(encoded))
    }

    @Test
    fun empty_library_round_trips() {
        val encoded = LibraryBackup.encode(emptyList())
        assertEquals("""{"version":1,"items":[]}""", encoded)
        assertEquals(emptyList<LibraryBackupEntry>(), decodeSuccess(encoded))
    }

    @Test
    fun string_escapes_round_trip_and_unicode_is_decoded() {
        val trickyUri = "content://media/\"quoted\"\\path/\n\t\u0001中文"
        val original = listOf(
            LibraryBackupEntry(
                uri = trickyUri,
                positionMs = 9L,
                lastPlayedAt = 10L,
                isFavorite = true,
            ),
        )
        val encoded = LibraryBackup.encode(original)
        assertTrue(encoded.contains("\\\""))
        assertTrue(encoded.contains("\\\\"))
        assertTrue(encoded.contains("\\n"))
        assertTrue(encoded.contains("\\t"))
        assertTrue(encoded.contains("\\u0001"))
        assertEquals(original, decodeSuccess(encoded))
        val fromUnicodeEscape = decodeSuccess(
            """{"version":1,"items":[{"uri":"content:\/\/media\/中文","positionMs":1,"isFavorite":false}]}""",
        )
        assertEquals("content://media/中文", fromUnicodeEscape.single().uri)
    }

    @Test
    fun unknown_fields_and_nested_values_are_ignored() {
        val raw = """
            {
              "version": 1,
              "futureMeta": {"schema": [1, true, null, "x"]},
              "items": [
                {
                  "uri": "content://media/1",
                  "positionMs": 42,
                  "isFavorite": true,
                  "fileName": "secret.mkv",
                  "extra": {"nested": [{"a": 1}]}
                }
              ]
            }
        """.trimIndent()
        val entries = decodeSuccess(raw)
        assertEquals(
            listOf(
                LibraryBackupEntry(
                    uri = "content://media/1",
                    positionMs = 42L,
                    lastPlayedAt = null,
                    isFavorite = true,
                ),
            ),
            entries,
        )
    }

    @Test
    fun unsupported_or_missing_version_fails() {
        val failures = listOf(
            """{"version":2,"items":[]}""",
            """{"version":0,"items":[]}""",
            """{"version":"1","items":[]}""",
            """{"items":[]}""",
            """{"version":null,"items":[]}""",
        )
        failures.forEach { raw ->
            assertTrue(decodeFailure(raw).message.contains("版本"))
        }
    }

    @Test
    fun malformed_json_fails_with_format_message() {
        val badInputs = listOf(
            "",
            "   ",
            "not json",
            "[]",
            "{\"version\":1,\"items\":[}",
            "{\"version\":1,\"items\":[],}",
            "{\"version\":1,\"items\":[]} trailing",
            "{version:1,\"items\":[]}",
            "{\"version\":1,\"items\":[{\"uri\":\"x\"},]}",
        )
        badInputs.forEach { raw ->
            val message = decodeFailure(raw).message
            assertTrue(message.contains("JSON") || message.contains("空"))
        }
    }

    @Test
    fun wrong_field_types_and_values_fail_and_name_the_field() {
        assertTrue(decodeFailure("""{"version":1,"items":{}}""").message.contains("items"))
        assertTrue(decodeFailure("""{"version":1,"items":[{"uri":123}]}""").message.contains("uri"))
        assertTrue(
            decodeFailure("""{"version":1,"items":[{"uri":"u","positionMs":"fast"}]}""")
                .message.contains("positionMs"),
        )
        assertTrue(
            decodeFailure("""{"version":1,"items":[{"uri":"u","lastPlayedAt":"yesterday"}]}""")
                .message.contains("lastPlayedAt"),
        )
        assertTrue(
            decodeFailure("""{"version":1,"items":[{"uri":"u","isFavorite":1}]}""")
                .message.contains("isFavorite"),
        )
        assertTrue(
            decodeFailure("""{"version":1,"items":[{"uri":"u","isFavorite":null}]}""")
                .message.contains("isFavorite"),
        )
        assertTrue(
            decodeFailure("""{"version":1,"items":[{"uri":"u","positionMs":1.5}]}""")
                .message.contains("positionMs"),
        )
        assertTrue(
            decodeFailure("""{"version":1,"items":[{"uri":"u","positionMs":1e20}]}""")
                .message.contains("positionMs"),
        )
    }

    @Test
    fun missing_or_blank_uri_is_rejected() {
        val missing = decodeFailure("""{"version":1,"items":[{"positionMs":5}]}""")
        assertTrue(missing.message.contains("uri"))
        val blank = decodeFailure("""{"version":1,"items":[{"uri":"   "}]}""")
        assertTrue(blank.message.contains("uri"))
        val notObject = decodeFailure("""{"version":1,"items":[42]}""")
        assertTrue(notObject.message.contains("条目"))
    }

    @Test
    fun missing_items_list_fails() {
        val failure = decodeFailure("""{"version":1}""")
        assertTrue(failure.message.contains("条目"))
    }

    @Test
    fun files_over_size_limit_are_rejected() {
        val oversized = "{\"version\":1,\"items\":[],\"padding\":\"" +
            "a".repeat(LibraryBackup.MAX_BYTES) + "\"}"
        assertTrue(decodeFailure(oversized).message.contains("512KB"))
    }

    @Test
    fun missing_fields_default_and_negative_values_are_normalized() {
        val entries = decodeSuccess(
            """{"version":1,"items":[{"uri":"content://media/1","positionMs":-500,"lastPlayedAt":-1}]}""",
        )
        assertEquals(
            listOf(
                LibraryBackupEntry(
                    uri = "content://media/1",
                    positionMs = 0L,
                    lastPlayedAt = null,
                    isFavorite = false,
                ),
            ),
            entries,
        )
        val zeroed = decodeSuccess(
            """{"version":1,"items":[{"uri":"content://media/2","positionMs":120,"lastPlayedAt":0}]}""",
        )
        assertEquals(120L, zeroed.single().positionMs)
        assertNull(zeroed.single().lastPlayedAt)
        val encoded = LibraryBackup.encode(
            listOf(
                LibraryBackupEntry(
                    uri = "content://media/3",
                    positionMs = -9L,
                    lastPlayedAt = 0L,
                    isFavorite = true,
                ),
            ),
        )
        val roundTripped = decodeSuccess(encoded).single()
        assertEquals(0L, roundTripped.positionMs)
        assertNull(roundTripped.lastPlayedAt)
        assertTrue(roundTripped.isFavorite)
    }

    @Test
    fun merge_matches_existing_uris_and_counts_skipped() {
        val backup = listOf(
            LibraryBackupEntry(
                uri = "content://media/1",
                positionMs = 100L,
                lastPlayedAt = 10L,
                isFavorite = true,
            ),
            LibraryBackupEntry(
                uri = "content://media/missing",
                positionMs = 200L,
                lastPlayedAt = 20L,
                isFavorite = true,
            ),
            LibraryBackupEntry(
                uri = "content://media/2",
                positionMs = -30L,
                lastPlayedAt = 30L,
                isFavorite = false,
            ),
        )
        val plan = LibraryBackup.mergeIntoExisting(
            backupEntries = backup,
            existingUris = setOf("content://media/1", "content://media/2"),
        )
        assertEquals(
            listOf(
                LibraryBackupEntry(
                    uri = "content://media/1",
                    positionMs = 100L,
                    lastPlayedAt = 10L,
                    isFavorite = true,
                ),
                LibraryBackupEntry(
                    uri = "content://media/2",
                    positionMs = 0L,
                    lastPlayedAt = 30L,
                    isFavorite = false,
                ),
            ),
            plan.entries,
        )
        assertEquals(MergeStats(updated = 2, skipped = 1), plan.stats)
    }

    @Test
    fun merge_duplicate_uris_keep_latest_play_time_and_skip_duplicates() {
        val backup = listOf(
            LibraryBackupEntry(
                uri = "content://media/1",
                positionMs = 10L,
                lastPlayedAt = 100L,
                isFavorite = false,
            ),
            LibraryBackupEntry(
                uri = "content://media/1",
                positionMs = 20L,
                lastPlayedAt = 200L,
                isFavorite = true,
            ),
            LibraryBackupEntry(
                uri = "content://media/missing",
                positionMs = 5L,
                lastPlayedAt = 300L,
                isFavorite = true,
            ),
        )
        val plan = LibraryBackup.mergeIntoExisting(
            backupEntries = backup,
            existingUris = setOf("content://media/1"),
        )
        assertEquals(
            listOf(
                LibraryBackupEntry(
                    uri = "content://media/1",
                    positionMs = 20L,
                    lastPlayedAt = 200L,
                    isFavorite = true,
                ),
            ),
            plan.entries,
        )
        assertEquals(MergeStats(updated = 1, skipped = 2), plan.stats)
    }

    @Test
    fun merge_ignores_blank_uri_entries() {
        val plan = LibraryBackup.mergeIntoExisting(
            backupEntries = listOf(
                LibraryBackupEntry(
                    uri = " ",
                    positionMs = 10L,
                    lastPlayedAt = 5L,
                    isFavorite = true,
                ),
                LibraryBackupEntry(
                    uri = "content://media/1",
                    positionMs = 10L,
                    lastPlayedAt = 5L,
                    isFavorite = true,
                ),
            ),
            existingUris = setOf("content://media/1"),
        )
        assertEquals(listOf("content://media/1"), plan.entries.map { it.uri })
        assertEquals(MergeStats(updated = 1, skipped = 1), plan.stats)
    }

    @Test
    fun merge_same_timestamp_duplicate_prefers_later_entry() {
        val plan = LibraryBackup.mergeIntoExisting(
            backupEntries = listOf(
                LibraryBackupEntry(
                    uri = "content://media/1",
                    positionMs = 5L,
                    lastPlayedAt = 100L,
                    isFavorite = false,
                ),
                LibraryBackupEntry(
                    uri = "content://media/1",
                    positionMs = 6L,
                    lastPlayedAt = 100L,
                    isFavorite = true,
                ),
            ),
            existingUris = setOf("content://media/1"),
        )
        assertEquals(6L, plan.entries.single().positionMs)
        assertTrue(plan.entries.single().isFavorite)
        assertEquals(MergeStats(updated = 1, skipped = 1), plan.stats)
    }

    @Test
    fun sanitize_entry_clamps_negative_progress_and_clears_non_positive_played_at() {
        val sanitized = LibraryBackup.sanitizeEntry(
            LibraryBackupEntry(
                uri = "content://media/1",
                positionMs = -100L,
                lastPlayedAt = -5L,
                isFavorite = true,
            ),
        )
        assertEquals(
            LibraryBackupEntry(
                uri = "content://media/1",
                positionMs = 0L,
                lastPlayedAt = null,
                isFavorite = true,
            ),
            sanitized,
        )
    }
}
