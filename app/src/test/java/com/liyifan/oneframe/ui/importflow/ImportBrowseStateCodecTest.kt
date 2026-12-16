/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.importflow.ImportBrowseState、ImportBrowseStateCodec
[OUTPUT]: 导出 ImportBrowseStateCodecTest（浏览状态编码/解码往返、根目录、特殊字符转义、坏数据回退、超限截断与去重测试）
[POS]: ui/importflow 的单元测试。锁定 ImportBrowseStateCodec 的转义文本格式与长度/条目上限，防止路径特殊字符破坏格式或坏数据进入状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportBrowseStateCodecTest {
    @Test
    fun round_trip_keeps_current_path_and_selected_paths() {
        val state = ImportBrowseState(
            currentPath = "Movies/2025/第一季",
            selectedPaths = setOf("Movies", "Music/华语"),
        )
        val decoded = ImportBrowseStateCodec.decode(ImportBrowseStateCodec.encode(state))
        assertEquals(state, decoded)
    }

    @Test
    fun round_trip_allows_root_directory_as_empty_current_path() {
        val state = ImportBrowseState(currentPath = "", selectedPaths = setOf("Movies"))
        val decoded = ImportBrowseStateCodec.decode(ImportBrowseStateCodec.encode(state))
        assertEquals(state, decoded)
    }

    @Test
    fun round_trip_allows_root_directory_as_selected_path() {
        val state = ImportBrowseState(currentPath = "", selectedPaths = setOf(""))
        val decoded = ImportBrowseStateCodec.decode(ImportBrowseStateCodec.encode(state))
        assertEquals(state, decoded)
    }

    @Test
    fun round_trip_preserves_special_characters_in_paths() {
        val tricky = "Download/剧集|合集\\花絮\n第二行\r尾"
        val state = ImportBrowseState(
            currentPath = tricky,
            selectedPaths = setOf("a|b", "c\\d", "e\nf", "g\rh", "中文/空格 目录"),
        )
        val encoded = ImportBrowseStateCodec.encode(state)
        assertEquals(state, ImportBrowseStateCodec.decode(encoded))
    }

    @Test
    fun decode_returns_empty_state_for_null_empty_or_bad_data() {
        assertEquals(ImportBrowseState(), ImportBrowseStateCodec.decode(null))
        assertEquals(ImportBrowseState(), ImportBrowseStateCodec.decode(""))
        assertEquals(ImportBrowseState(), ImportBrowseStateCodec.decode("   "))
        assertEquals(ImportBrowseState(), ImportBrowseStateCodec.decode("v2|Movies|0"))
        assertEquals(ImportBrowseState(), ImportBrowseStateCodec.decode("v1|Movies|abc"))
        assertEquals(ImportBrowseState(), ImportBrowseStateCodec.decode("v1|Movies|2|OnlyOne"))
        assertEquals(ImportBrowseState(), ImportBrowseStateCodec.decode("v1|Movies|0|Extra"))
        assertEquals(ImportBrowseState(), ImportBrowseStateCodec.decode("v1|Movies|1|bad\\qescape"))
        assertEquals(ImportBrowseState(), ImportBrowseStateCodec.decode("v1|Movies\\"))
    }

    @Test
    fun decode_rejects_data_over_max_encoded_length() {
        val raw = "v1|Movies|1|" + "x".repeat(ImportBrowseStateCodec.MAX_ENCODED_LENGTH)
        assertTrue(raw.length > ImportBrowseStateCodec.MAX_ENCODED_LENGTH)
        assertEquals(ImportBrowseState(), ImportBrowseStateCodec.decode(raw))
    }

    @Test
    fun encode_truncates_selected_paths_to_max_count() {
        val total = ImportBrowseStateCodec.MAX_SELECTED_PATHS + 120
        val selected = (0 until total).map { "folder/$it" }.toSet()
        val state = ImportBrowseState(currentPath = "folder", selectedPaths = selected)
        val decoded = ImportBrowseStateCodec.decode(ImportBrowseStateCodec.encode(state))
        assertEquals(ImportBrowseStateCodec.MAX_SELECTED_PATHS, decoded.selectedPaths.size)
        assertTrue(decoded.selectedPaths.all { it.startsWith("folder/") })
    }

    @Test
    fun encode_truncates_oversized_current_path_and_stays_decodable() {
        val longPath = "p".repeat(ImportBrowseStateCodec.MAX_PATH_LENGTH + 50)
        val encoded = ImportBrowseStateCodec.encode(
            ImportBrowseState(currentPath = longPath, selectedPaths = emptySet()),
        )
        val decoded = ImportBrowseStateCodec.decode(encoded)
        assertEquals(ImportBrowseStateCodec.MAX_PATH_LENGTH, decoded.currentPath.length)
    }

    @Test
    fun encode_drops_trailing_selections_to_fit_max_encoded_length() {
        val selected = (0 until 100).map { "长目录" + "a".repeat(3000) + it }.toSet()
        val encoded = ImportBrowseStateCodec.encode(
            ImportBrowseState(currentPath = "", selectedPaths = selected),
        )
        assertTrue(encoded.length <= ImportBrowseStateCodec.MAX_ENCODED_LENGTH)
        val decoded = ImportBrowseStateCodec.decode(encoded)
        assertTrue(decoded.selectedPaths.isNotEmpty())
        assertTrue(selected.containsAll(decoded.selectedPaths))
    }

    @Test
    fun encode_and_decode_deduplicate_repeated_paths() {
        val encoded = ImportBrowseStateCodec.encode(
            ImportBrowseState(currentPath = "Movies", selectedPaths = setOf("Movies", "Movies")),
        )
        assertEquals(setOf("Movies"), ImportBrowseStateCodec.decode(encoded).selectedPaths)

        val duplicatedRaw = "v1|Movies|3|Music|Music|Movies"
        assertEquals(
            setOf("Music", "Movies"),
            ImportBrowseStateCodec.decode(duplicatedRaw).selectedPaths,
        )
    }
}
