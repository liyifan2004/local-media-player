/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.MediaSearchPolicy、MediaSearchFilter、MediaSortField、SortDirection、MediaSortKey、MediaType
[OUTPUT]: 导出 SearchSortPolicyTest（搜索结果排序纯规则测试）
[POS]: domain 层搜索排序规则的单元测试。锁定默认名称自然升序、五种排序字段与升降序、相同主键兜底稳定、先筛选后排序与组合筛选叠加排序。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchSortPolicyTest {
    private fun key(
        id: Long = 0L,
        fileName: String = "a.mp4",
        addedAt: Long = 0L,
        durationMs: Long = 0L,
        sizeBytes: Long = 0L,
        positionMs: Long = 0L,
    ) = MediaSortKey(
        id = id,
        fileName = fileName,
        addedAt = addedAt,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        positionMs = positionMs,
    )

    private data class Row(
        val tag: String,
        val key: MediaSortKey,
    )

    @Test
    fun default_sort_constants_are_name_and_ascending() {
        assertEquals(MediaSortField.NAME, MediaSearchPolicy.DEFAULT_SORT_FIELD)
        assertEquals(SortDirection.ASC, MediaSearchPolicy.DEFAULT_SORT_DIRECTION)
    }

    @Test
    fun sort_defaults_to_name_natural_ascending() {
        val items = listOf(
            key(id = 1L, fileName = "ep10.mp4"),
            key(id = 2L, fileName = "ep2.mp4"),
            key(id = 3L, fileName = "ep1.mp4"),
        )
        val sorted = MediaSearchPolicy.sortSearchResults(items) { it }
        assertEquals(listOf(3L, 2L, 1L), sorted.map { it.id })
    }

    @Test
    fun sort_maps_items_to_sort_keys_without_losing_payload() {
        val rows = listOf(
            Row(tag = "second", key = key(id = 2L, fileName = "b.mp4")),
            Row(tag = "first", key = key(id = 1L, fileName = "a.mp4")),
        )
        val sorted = MediaSearchPolicy.sortSearchResults(
            items = rows,
            field = MediaSortField.NAME,
            direction = SortDirection.ASC,
            toSortKey = { row -> row.key },
        )
        assertEquals(listOf("first", "second"), sorted.map { it.tag })
    }

    @Test
    fun empty_list_sorts_to_empty() {
        val sorted = MediaSearchPolicy.sortSearchResults(emptyList<MediaSortKey>()) { it }
        assertTrue(sorted.isEmpty())
    }

    @Test
    fun sort_by_name_supports_descending() {
        val items = listOf(
            key(id = 1L, fileName = "ep10.mp4"),
            key(id = 2L, fileName = "ep2.mp4"),
            key(id = 3L, fileName = "ep1.mp4"),
        )
        val sorted = MediaSearchPolicy.sortSearchResults(items, MediaSortField.NAME, SortDirection.DESC) { it }
        assertEquals(listOf(1L, 2L, 3L), sorted.map { it.id })
    }

    @Test
    fun sort_by_added_at_supports_both_directions() {
        val items = listOf(
            key(id = 1L, fileName = "a.mp4", addedAt = 200L),
            key(id = 2L, fileName = "b.mp4", addedAt = 100L),
            key(id = 3L, fileName = "c.mp4", addedAt = 300L),
        )
        val ascending = MediaSearchPolicy.sortSearchResults(items, MediaSortField.ADDED_AT, SortDirection.ASC) { it }
        val descending = MediaSearchPolicy.sortSearchResults(items, MediaSortField.ADDED_AT, SortDirection.DESC) { it }
        assertEquals(listOf(2L, 1L, 3L), ascending.map { it.id })
        assertEquals(listOf(3L, 1L, 2L), descending.map { it.id })
    }

    @Test
    fun sort_by_duration_supports_both_directions() {
        val items = listOf(
            key(id = 1L, fileName = "a.mp4", durationMs = 3_000L),
            key(id = 2L, fileName = "b.mp4", durationMs = 1_000L),
            key(id = 3L, fileName = "c.mp4", durationMs = 2_000L),
        )
        val ascending = MediaSearchPolicy.sortSearchResults(items, MediaSortField.DURATION, SortDirection.ASC) { it }
        val descending = MediaSearchPolicy.sortSearchResults(items, MediaSortField.DURATION, SortDirection.DESC) { it }
        assertEquals(listOf(2L, 3L, 1L), ascending.map { it.id })
        assertEquals(listOf(1L, 3L, 2L), descending.map { it.id })
    }

    @Test
    fun sort_by_size_supports_both_directions() {
        val items = listOf(
            key(id = 1L, fileName = "a.mp4", sizeBytes = 500L),
            key(id = 2L, fileName = "b.mp4", sizeBytes = 100L),
            key(id = 3L, fileName = "c.mp4", sizeBytes = 900L),
        )
        val ascending = MediaSearchPolicy.sortSearchResults(items, MediaSortField.SIZE, SortDirection.ASC) { it }
        val descending = MediaSearchPolicy.sortSearchResults(items, MediaSortField.SIZE, SortDirection.DESC) { it }
        assertEquals(listOf(2L, 1L, 3L), ascending.map { it.id })
        assertEquals(listOf(3L, 1L, 2L), descending.map { it.id })
    }

    @Test
    fun sort_by_progress_uses_normalized_ratio() {
        val items = listOf(
            key(id = 1L, fileName = "a.mp4", durationMs = 100_000L, positionMs = 50_000L),
            key(id = 2L, fileName = "b.mp4", durationMs = 10_000L, positionMs = 1_000L),
            key(id = 3L, fileName = "c.mp4", durationMs = 1_000L, positionMs = 900L),
            key(id = 4L, fileName = "d.mp4", durationMs = 0L, positionMs = 0L),
        )
        val ascending = MediaSearchPolicy.sortSearchResults(items, MediaSortField.PROGRESS, SortDirection.ASC) { it }
        val descending = MediaSearchPolicy.sortSearchResults(items, MediaSortField.PROGRESS, SortDirection.DESC) { it }
        assertEquals(listOf(4L, 2L, 1L, 3L), ascending.map { it.id })
        assertEquals(listOf(3L, 1L, 2L, 4L), descending.map { it.id })
    }

    @Test
    fun equal_primary_key_keeps_name_natural_tie_break_in_both_directions() {
        val items = listOf(
            key(id = 1L, fileName = "b.mp4", durationMs = 5_000L),
            key(id = 2L, fileName = "a.mp4", durationMs = 5_000L),
        )
        val ascending = MediaSearchPolicy.sortSearchResults(items, MediaSortField.DURATION, SortDirection.ASC) { it }
        val descending = MediaSearchPolicy.sortSearchResults(items, MediaSortField.DURATION, SortDirection.DESC) { it }
        assertEquals(listOf(2L, 1L), ascending.map { it.id })
        assertEquals(listOf(2L, 1L), descending.map { it.id })
    }

    @Test
    fun equal_name_and_primary_key_keeps_id_tie_break_in_both_directions() {
        val items = listOf(
            key(id = 9L, fileName = "same.mp4", sizeBytes = 1_000L),
            key(id = 3L, fileName = "same.mp4", sizeBytes = 1_000L),
        )
        val ascending = MediaSearchPolicy.sortSearchResults(items, MediaSortField.SIZE, SortDirection.ASC) { it }
        val descending = MediaSearchPolicy.sortSearchResults(items, MediaSortField.SIZE, SortDirection.DESC) { it }
        assertEquals(listOf(3L, 9L), ascending.map { it.id })
        assertEquals(listOf(3L, 9L), descending.map { it.id })
    }

    @Test
    fun filter_then_sort_keeps_only_matching_items_in_sort_order() {
        val items = listOf(
            key(id = 1L, fileName = "c.mp4", durationMs = 30_000L, positionMs = 0L),
            key(id = 2L, fileName = "b.mp4", durationMs = 10_000L, positionMs = 6_000L),
            key(id = 3L, fileName = "a.mp4", durationMs = 20_000L, positionMs = 5_000L),
        )
        val filtered = items.filter { item ->
            MediaSearchPolicy.matchesFilter(
                mediaId = item.id,
                mediaType = MediaType.VIDEO,
                positionMs = item.positionMs,
                durationMs = item.durationMs,
                isFavorite = false,
                filter = MediaSearchFilter.UNFINISHED,
            )
        }
        val sorted = MediaSearchPolicy.sortSearchResults(
            items = filtered,
            field = MediaSortField.DURATION,
            direction = SortDirection.DESC,
        ) { it }
        assertEquals(listOf(1L, 3L, 2L), sorted.map { it.id })
    }

    @Test
    fun combined_filters_then_sort_preserve_subset_and_order() {
        val items = listOf(
            key(id = 1L, fileName = "d.mp4", sizeBytes = 400L, durationMs = 100L),
            key(id = 2L, fileName = "c.mp4", sizeBytes = 300L, durationMs = 200L),
            key(id = 3L, fileName = "b.mp4", sizeBytes = 200L, durationMs = 300L),
            key(id = 4L, fileName = "a.mp4", sizeBytes = 100L, durationMs = 400L),
        )
        val favorites = setOf(1L, 2L, 4L)
        val tagIds = setOf(2L, 3L, 4L)
        val filtered = items.filter { item ->
            MediaSearchPolicy.matchesFilter(
                mediaId = item.id,
                mediaType = MediaType.VIDEO,
                positionMs = 0L,
                durationMs = item.durationMs,
                isFavorite = item.id in favorites,
                filter = MediaSearchFilter.ALL,
                favoritesOnly = true,
                allowedMediaIds = tagIds,
            )
        }
        val sorted = MediaSearchPolicy.sortSearchResults(
            items = filtered,
            field = MediaSortField.SIZE,
            direction = SortDirection.ASC,
        ) { it }
        assertEquals(listOf(4L, 2L), sorted.map { it.id })
    }
}
