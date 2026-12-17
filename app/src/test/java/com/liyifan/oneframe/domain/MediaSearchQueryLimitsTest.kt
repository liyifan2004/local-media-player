/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.MediaSearchPolicy
[OUTPUT]: 导出 MediaSearchQueryLimitsTest（搜索查询 200 字符截断、历史单条截断与总存储长度 4096 上限测试）
[POS]: domain 层的搜索输入边界单元测试。锁定超长粘贴文本不会生成超长 LIKE 模式或无限膨胀搜索历史。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSearchQueryLimitsTest {
    @Test
    fun normalizeQuery_trims_and_truncates_to_max_length() {
        val overlong = "  " + "a".repeat(MediaSearchPolicy.MAX_QUERY_LENGTH + 50) + "  "
        val normalized = MediaSearchPolicy.normalizeQuery(overlong)
        assertEquals(MediaSearchPolicy.MAX_QUERY_LENGTH, normalized.length)
        assertEquals("a".repeat(MediaSearchPolicy.MAX_QUERY_LENGTH), normalized)

        val tokenized = MediaSearchPolicy.tokenizeQuery("a".repeat(500))
        assertTrue(tokenized.single().length <= MediaSearchPolicy.MAX_QUERY_LENGTH)
    }

    @Test
    fun normalizeHistoryQuery_truncates_overlong_entries() {
        val normalized = MediaSearchPolicy.normalizeHistoryQuery("b".repeat(400))
        assertEquals(MediaSearchPolicy.MAX_QUERY_LENGTH, normalized?.length)
        assertEquals(MediaSearchPolicy.MAX_QUERY_LENGTH, MediaSearchPolicy.updateHistory(emptyList(), "b".repeat(400)).single().length)
    }

    @Test
    fun encodeHistory_caps_total_storage_length_and_keeps_newest_entries() {
        val history = (0 until 100).map { index -> "第${index}条" + "x".repeat(80) }
        val encoded = MediaSearchPolicy.encodeHistory(history)
        assertTrue(encoded.length <= MediaSearchPolicy.MAX_HISTORY_STORAGE_LENGTH)
        assertTrue(encoded.startsWith("第0条"))
        val decoded = MediaSearchPolicy.decodeHistory(encoded)
        assertEquals(encoded, MediaSearchPolicy.encodeHistory(decoded))
        assertTrue(decoded.isNotEmpty())
        assertTrue(decoded.size < history.size)
    }

    @Test
    fun escaped_newlines_do_not_break_total_storage_cap() {
        val history = List(50) { "quote\"\\\n" + "y".repeat(80) }
        val encoded = MediaSearchPolicy.encodeHistory(history)
        assertTrue(encoded.length <= MediaSearchPolicy.MAX_HISTORY_STORAGE_LENGTH)
        val decoded = MediaSearchPolicy.decodeHistory(encoded)
        assertTrue(decoded.isNotEmpty())
        assertTrue(decoded.first().contains('y'))
    }
}
