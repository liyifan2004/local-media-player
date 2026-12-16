/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.MediaSelectionPolicy、MediaSelectionTarget 与 MediaSelectionSummary
[OUTPUT]: 导出 MediaSelectionPolicyTest（目录页多选批量操作纯规则测试）
[POS]: domain 层多选规则的单元测试。锁定选择切换、仅媒体可选、全选/取消全选、可见保留、选中媒体 id 提取、部分选择汇总与批量收藏目标推导。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSelectionPolicyTest {
    private fun media(
        id: Long,
        isFavorite: Boolean = false,
        durationMs: Long = 0L,
    ) = MediaSelectionTarget(
        id = id,
        isMediaItem = true,
        isFavorite = isFavorite,
        durationMs = durationMs,
    )

    private fun folder(id: Long = 99L) = MediaSelectionTarget(
        id = id,
        isMediaItem = false,
    )

    @Test
    fun selection_mode_is_derived_from_non_empty_selection() {
        assertFalse(MediaSelectionPolicy.isSelectionMode(emptySet()))
        assertTrue(MediaSelectionPolicy.isSelectionMode(setOf(1L)))
    }

    @Test
    fun toggle_adds_then_removes_same_id() {
        val once = MediaSelectionPolicy.toggle(emptySet(), media(1L))
        assertEquals(setOf(1L), once)
        val twice = MediaSelectionPolicy.toggle(once, media(1L))
        assertEquals(emptySet<Long>(), twice)
    }

    @Test
    fun toggle_does_not_select_non_media_target() {
        val selected = MediaSelectionPolicy.toggle(emptySet(), folder())
        assertTrue(selected.isEmpty())
    }

    @Test
    fun toggle_ignores_non_media_target_when_selection_exists() {
        val selected = MediaSelectionPolicy.toggle(setOf(1L), folder())
        assertEquals(setOf(1L), selected)
    }

    @Test
    fun select_all_selects_only_media_targets() {
        val targets = listOf(media(1L), folder(2L), media(3L), media(1L))
        assertEquals(setOf(1L, 3L), MediaSelectionPolicy.selectAll(targets))
    }

    @Test
    fun select_all_with_no_media_returns_empty() {
        assertEquals(emptySet<Long>(), MediaSelectionPolicy.selectAll(listOf(folder(1L))))
        assertEquals(emptySet<Long>(), MediaSelectionPolicy.selectAll(emptyList()))
    }

    @Test
    fun toggle_select_all_switches_between_all_and_empty() {
        val targets = listOf(media(1L), media(2L), folder(3L))
        val all = MediaSelectionPolicy.toggleSelectAll(emptySet(), targets)
        assertEquals(setOf(1L, 2L), all)
        val cleared = MediaSelectionPolicy.toggleSelectAll(all, targets)
        assertTrue(cleared.isEmpty())
    }

    @Test
    fun toggle_select_all_from_partial_selects_all() {
        val targets = listOf(media(1L), media(2L), media(3L))
        val result = MediaSelectionPolicy.toggleSelectAll(setOf(2L), targets)
        assertEquals(setOf(1L, 2L, 3L), result)
    }

    @Test
    fun retain_selectable_drops_invisible_and_non_media_ids() {
        val targets = listOf(media(1L), media(2L), folder(3L))
        val retained = MediaSelectionPolicy.retainSelectable(setOf(1L, 3L, 42L), targets)
        assertEquals(setOf(1L), retained)
    }

    @Test
    fun selected_media_ids_keeps_only_selected_media_targets() {
        val targets = listOf(media(1L), media(2L), folder(3L), media(4L))
        assertEquals(
            listOf(1L, 4L),
            MediaSelectionPolicy.selectedMediaIds(setOf(1L, 4L), targets),
        )
    }

    @Test
    fun selected_media_ids_ignores_selected_folder_target() {
        val targets = listOf(media(1L), folder(2L))
        assertTrue(MediaSelectionPolicy.selectedMediaIds(setOf(2L), targets).isEmpty())
    }

    @Test
    fun selected_media_ids_ignores_unselected_and_unknown_ids() {
        val targets = listOf(media(1L), media(2L))
        assertEquals(
            listOf(1L),
            MediaSelectionPolicy.selectedMediaIds(setOf(1L, 99L), targets),
        )
    }

    @Test
    fun selected_media_ids_deduplicates_repeated_targets() {
        val targets = listOf(media(1L), media(1L), media(2L), media(2L))
        assertEquals(
            listOf(1L, 2L),
            MediaSelectionPolicy.selectedMediaIds(setOf(1L, 2L), targets),
        )
    }

    @Test
    fun selected_media_ids_is_empty_without_selection_or_targets() {
        val targets = listOf(media(1L), folder(2L))
        assertTrue(MediaSelectionPolicy.selectedMediaIds(emptySet(), targets).isEmpty())
        assertTrue(MediaSelectionPolicy.selectedMediaIds(setOf(1L), emptyList()).isEmpty())
    }

    @Test
    fun summary_reports_partial_selection() {
        val targets = listOf(media(1L), media(2L), media(3L), folder(4L))
        val summary = MediaSelectionPolicy.summary(setOf(1L), targets)
        assertEquals(1, summary.selectedCount)
        assertEquals(3, summary.selectableCount)
        assertFalse(summary.allSelected)
        assertTrue(summary.partiallySelected)
        assertTrue(summary.selectionMode)
    }

    @Test
    fun summary_reports_all_selected_and_sums_duration() {
        val targets = listOf(
            media(1L, durationMs = 60_000L),
            media(2L, durationMs = 90_000L),
            folder(3L),
        )
        val summary = MediaSelectionPolicy.summary(setOf(1L, 2L), targets)
        assertEquals(2, summary.selectedCount)
        assertTrue(summary.allSelected)
        assertFalse(summary.partiallySelected)
        assertEquals(150_000L, summary.totalDurationMs)
    }

    @Test
    fun summary_clamps_negative_duration_and_ignores_non_media_selection() {
        val targets = listOf(
            media(1L, durationMs = 30_000L),
            media(2L, durationMs = -5_000L),
            folder(3L),
        )
        val summary = MediaSelectionPolicy.summary(setOf(1L, 2L, 3L), targets)
        assertEquals(2, summary.selectedCount)
        assertEquals(30_000L, summary.totalDurationMs)
    }

    @Test
    fun summary_with_no_selection_is_not_selection_mode() {
        val summary = MediaSelectionPolicy.summary(emptySet(), listOf(media(1L)))
        assertFalse(summary.selectionMode)
        assertFalse(summary.allSelected)
        assertFalse(summary.partiallySelected)
        assertEquals(0, summary.selectedCount)
    }

    @Test
    fun desired_favorite_is_false_when_every_selected_item_is_favorite() {
        val targets = listOf(media(1L, isFavorite = true), media(2L, isFavorite = true))
        assertEquals(false, MediaSelectionPolicy.desiredFavorite(setOf(1L, 2L), targets))
    }

    @Test
    fun desired_favorite_is_true_when_any_selected_item_is_not_favorite() {
        val targets = listOf(media(1L, isFavorite = true), media(2L, isFavorite = false))
        assertEquals(true, MediaSelectionPolicy.desiredFavorite(setOf(1L, 2L), targets))
        val none = listOf(media(1L), media(2L))
        assertEquals(true, MediaSelectionPolicy.desiredFavorite(setOf(1L, 2L), none))
    }

    @Test
    fun desired_favorite_returns_null_without_visible_selected_media() {
        val targets = listOf(media(1L), folder(2L))
        assertNull(MediaSelectionPolicy.desiredFavorite(emptySet(), targets))
        assertNull(MediaSelectionPolicy.desiredFavorite(setOf(2L, 99L), targets))
    }

    @Test
    fun desired_favorite_ignores_unselected_items() {
        val targets = listOf(media(1L, isFavorite = true), media(2L, isFavorite = false))
        assertEquals(false, MediaSelectionPolicy.desiredFavorite(setOf(1L), targets))
    }

    @Test
    fun clear_returns_empty_selection() {
        assertTrue(MediaSelectionPolicy.clear().isEmpty())
    }
}
