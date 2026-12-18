/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.DynamicShortcutEntry、DynamicShortcutTarget、DynamicShortcutPolicy、DeepLinkPolicy 与 DeepLinkTarget
[OUTPUT]: 导出 DynamicShortcutPolicyTest（动态应用快捷方式纯规则单元测试）
[POS]: domain 层动态快捷方式规则的单元测试。覆盖空列表、过滤无效/已看完/零进度/未知时长/片尾 3 秒边界、倒序与 id 兜底、去重保留最新、最大数量、标签清洗与码点安全截断、深链格式、签名与 shouldUpdate、输入乱序确定性。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Rule
import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicShortcutPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    private fun entry(
        id: Long,
        lastPlayedAtMs: Long? = 1_000L,
        positionMs: Long = 10_000L,
        durationMs: Long = 60_000L,
        title: String = "标题$id",
        fileName: String = "file$id.mp4",
    ): DynamicShortcutEntry = DynamicShortcutEntry(
        mediaId = id,
        title = title,
        fileName = fileName,
        lastPlayedAtMs = lastPlayedAtMs,
        positionMs = positionMs,
        durationMs = durationMs,
    )

    @Test
    fun build_returns_empty_for_empty_entries() {
        assertEquals(emptyList<DynamicShortcutTarget>(), DynamicShortcutPolicy.buildDynamicShortcuts(emptyList()))
    }

    @Test
    fun build_filters_invalid_id_and_timestamps() {
        val result = DynamicShortcutPolicy.buildDynamicShortcuts(
            listOf(
                entry(0, lastPlayedAtMs = 500L),
                entry(-1, lastPlayedAtMs = 600L),
                entry(1, lastPlayedAtMs = null),
                entry(2, lastPlayedAtMs = 0L),
                entry(3, lastPlayedAtMs = -5L),
                entry(4, lastPlayedAtMs = 100L),
            ),
        )
        assertEquals(listOf(4L), result.map { it.mediaId })
    }

    @Test
    fun build_skips_zero_progress_finished_unknown_duration_and_end_threshold() {
        val result = DynamicShortcutPolicy.buildDynamicShortcuts(
            listOf(
                entry(1, lastPlayedAtMs = 900L, positionMs = 0L),
                entry(2, lastPlayedAtMs = 800L, positionMs = -10L),
                entry(3, lastPlayedAtMs = 700L, positionMs = 60_000L),
                entry(4, lastPlayedAtMs = 600L, positionMs = 70_000L),
                entry(5, lastPlayedAtMs = 500L, positionMs = 10_000L, durationMs = 0L),
                entry(6, lastPlayedAtMs = 400L, positionMs = 10_000L, durationMs = -1L),
                // 片尾 3 秒阈值：position == duration - 3000 视为已看完
                entry(7, lastPlayedAtMs = 300L, positionMs = 57_000L, durationMs = 60_000L),
                entry(8, lastPlayedAtMs = 200L, positionMs = 56_999L, durationMs = 60_000L),
            ),
        )
        assertEquals(listOf(8L), result.map { it.mediaId })
    }

    @Test
    fun build_orders_by_last_played_desc_then_id_desc() {
        val result = DynamicShortcutPolicy.buildDynamicShortcuts(
            listOf(
                entry(1, lastPlayedAtMs = 100L),
                entry(2, lastPlayedAtMs = 300L),
                entry(4, lastPlayedAtMs = 200L),
                entry(3, lastPlayedAtMs = 200L),
            ),
        )
        assertEquals(listOf(2L, 4L, 3L), result.map { it.mediaId })
    }

    @Test
    fun build_deduplicates_by_id_keeping_latest_played_entry() {
        val result = DynamicShortcutPolicy.buildDynamicShortcuts(
            listOf(
                entry(1, lastPlayedAtMs = 100L, title = "旧标题"),
                entry(2, lastPlayedAtMs = 200L, title = "另一个"),
                entry(1, lastPlayedAtMs = 300L, title = "新标题"),
            ),
        )
        assertEquals(listOf(1L, 2L), result.map { it.mediaId })
        assertEquals("新标题", result.first().longLabel)
    }

    @Test
    fun build_limits_default_to_three_and_respects_custom_max_count() {
        val entries = (1L..5L).map { id -> entry(id, lastPlayedAtMs = id * 100L) }
        assertEquals(
            listOf(5L, 4L, 3L),
            DynamicShortcutPolicy.buildDynamicShortcuts(entries).map { it.mediaId },
        )
        assertEquals(
            listOf(5L, 4L),
            DynamicShortcutPolicy.buildDynamicShortcuts(entries, maxCount = 2).map { it.mediaId },
        )
        assertEquals(
            emptyList<DynamicShortcutTarget>(),
            DynamicShortcutPolicy.buildDynamicShortcuts(entries, maxCount = 0),
        )
        assertEquals(
            emptyList<DynamicShortcutTarget>(),
            DynamicShortcutPolicy.buildDynamicShortcuts(entries, maxCount = -1),
        )
    }

    @Test
    fun build_is_deterministic_regardless_of_input_order() {
        val entries = listOf(
            entry(1, lastPlayedAtMs = 100L),
            entry(2, lastPlayedAtMs = 300L),
            entry(3, lastPlayedAtMs = 200L),
            entry(4, lastPlayedAtMs = 200L),
        )
        val forward = DynamicShortcutPolicy.buildDynamicShortcuts(entries)
        val reversed = DynamicShortcutPolicy.buildDynamicShortcuts(entries.reversed())
        assertEquals(forward, reversed)
    }

    @Test
    fun display_label_prefers_title_then_file_name_then_fallback() {
        assertEquals(
            "标题",
            DynamicShortcutPolicy.displayLabel(title = "标题", fileName = "file.mp4", maxCodePoints = 24),
        )
        assertEquals(
            "file.mp4",
            DynamicShortcutPolicy.displayLabel(title = "  \n\t ", fileName = "file.mp4", maxCodePoints = 24),
        )
        assertEquals(
            "未命名媒体",
            DynamicShortcutPolicy.displayLabel(title = "", fileName = " ", maxCodePoints = 24),
        )
    }

    @Test
    fun display_label_collapses_whitespace_and_cleans_control_characters() {
        assertEquals(
            "Hello World 测试",
            DynamicShortcutPolicy.sanitizeTitle("  Hello\t\n  World\u0007\u0001测试  "),
        )
        assertEquals(
            "A B",
            DynamicShortcutPolicy.displayLabel(title = "A\u0000B", fileName = "", maxCodePoints = 24),
        )
    }

    @Test
    fun display_label_truncates_by_code_points_with_ellipsis() {
        val short = DynamicShortcutPolicy.displayLabel(
            title = "a".repeat(30),
            fileName = "",
            maxCodePoints = DynamicShortcutPolicy.SHORT_LABEL_MAX_CODE_POINTS,
        )
        assertEquals("a".repeat(11) + "…", short)
        assertEquals(12, short.codePointCount(0, short.length))

        val exact = DynamicShortcutPolicy.displayLabel(
            title = "a".repeat(12),
            fileName = "",
            maxCodePoints = DynamicShortcutPolicy.SHORT_LABEL_MAX_CODE_POINTS,
        )
        assertEquals("a".repeat(12), exact)

        val long = DynamicShortcutPolicy.displayLabel(
            title = "a".repeat(30),
            fileName = "",
            maxCodePoints = DynamicShortcutPolicy.LONG_LABEL_MAX_CODE_POINTS,
        )
        assertEquals("a".repeat(23) + "…", long)
        assertEquals(24, long.codePointCount(0, long.length))
    }

    @Test
    fun display_label_truncation_keeps_surrogate_pairs_intact() {
        val emoji = "😀"
        val label = DynamicShortcutPolicy.displayLabel(
            title = emoji.repeat(20),
            fileName = "",
            maxCodePoints = DynamicShortcutPolicy.SHORT_LABEL_MAX_CODE_POINTS,
        )
        assertEquals(emoji.repeat(11) + "…", label)
        assertEquals(12, label.codePointCount(0, label.length))
    }

    @Test
    fun build_produces_short_and_long_labels_from_same_cleaned_title() {
        val title = "这是一部名字非常非常长的测试影片标题用于验证截断行为是否正确生效"
        val result = DynamicShortcutPolicy.buildDynamicShortcuts(
            listOf(entry(7, title = title, fileName = "ignored.mp4")),
        )
        val target = result.single()
        assertEquals(7L, target.mediaId)
        assertEquals(
            DynamicShortcutPolicy.displayLabel(title, "ignored.mp4", DynamicShortcutPolicy.SHORT_LABEL_MAX_CODE_POINTS),
            target.shortLabel,
        )
        assertEquals(
            DynamicShortcutPolicy.displayLabel(title, "ignored.mp4", DynamicShortcutPolicy.LONG_LABEL_MAX_CODE_POINTS),
            target.longLabel,
        )
        assertTrue(target.shortLabel.endsWith("…"))
        assertTrue(target.longLabel.endsWith("…"))
    }

    @Test
    fun deep_link_for_positive_id_matches_deep_link_policy() {
        val link = DynamicShortcutPolicy.deepLinkFor(42L)
        assertEquals("oneframe://player/42", link)
        assertEquals(DeepLinkTarget.Player(42L), DeepLinkPolicy.parseDeepLink(link))
    }

    @Test
    fun deep_link_for_non_positive_id_returns_null() {
        assertNull(DynamicShortcutPolicy.deepLinkFor(0L))
        assertNull(DynamicShortcutPolicy.deepLinkFor(-3L))
    }

    @Test
    fun signature_and_should_update_detect_changes() {
        val targets = DynamicShortcutPolicy.buildDynamicShortcuts(
            listOf(entry(1, lastPlayedAtMs = 200L), entry(2, lastPlayedAtMs = 100L)),
        )
        val signature = DynamicShortcutPolicy.signature(targets)
        assertTrue(DynamicShortcutPolicy.shouldUpdate(null, targets))
        assertFalse(DynamicShortcutPolicy.shouldUpdate(signature, targets))
        assertFalse(
            DynamicShortcutPolicy.shouldUpdate(signature, targets),
        )
        assertEquals(signature, DynamicShortcutPolicy.signature(targets.toList()))

        val reordered = targets.reversed()
        assertTrue(DynamicShortcutPolicy.shouldUpdate(signature, reordered))

        val relabeled = listOf(targets.first().copy(longLabel = "改过的标题"), targets.last())
        assertTrue(DynamicShortcutPolicy.shouldUpdate(signature, relabeled))

        assertTrue(DynamicShortcutPolicy.shouldUpdate(null, emptyList()))
        assertFalse(DynamicShortcutPolicy.shouldUpdate("", emptyList()))
        assertTrue(DynamicShortcutPolicy.shouldUpdate(signature, emptyList()))
    }
}
