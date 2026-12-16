/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.favorites（FavoriteEntry、FavoriteGroup、flattenVisibleFavoriteIds、buildFavoritePlayOrder）与 data.MediaItemEntity、domain.MediaType
[OUTPUT]: 导出 FavoritesPlayOrderTest（分组展平保序、空分组、顺序模式保序去重、洗牌包含全部可见条目与无效 id 过滤用例）
[POS]: ui/favorites 的单元测试。锁定收藏页「播放全部/随机播放」队列构建：按当前筛选排序标签过滤后的分组展示顺序展平，顺序模式保序，随机模式覆盖全部可见收藏。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoritesPlayOrderTest {
    @Test
    fun flatten_preserves_group_and_entry_display_order() {
        val groups = listOf(
            group("位置 A", 30L, 10L),
            group("位置 B", 20L, 40L),
        )
        assertEquals(listOf(30L, 10L, 20L, 40L), flattenVisibleFavoriteIds(groups))
    }

    @Test
    fun empty_groups_produce_empty_order_for_both_modes() {
        assertTrue(buildFavoritePlayOrder(emptyList(), shuffle = false).isEmpty())
        assertTrue(buildFavoritePlayOrder(emptyList(), shuffle = true).isEmpty())
    }

    @Test
    fun sequential_keeps_flattened_order_and_deduplicates() {
        val groups = listOf(
            group("位置 A", 5L, 2L),
            group("位置 B", 5L, 9L, 2L),
        )
        val order = buildFavoritePlayOrder(
            groups = groups,
            shuffle = false,
            randomIndex = { error("顺序播放不应调用随机源") },
        )
        assertEquals(listOf(5L, 2L, 9L), order)
    }

    @Test
    fun sequential_filters_non_positive_ids() {
        val groups = listOf(group("位置 A", 0L, 7L, -1L, 3L))
        assertEquals(
            listOf(7L, 3L),
            buildFavoritePlayOrder(groups = groups, shuffle = false),
        )
    }

    @Test
    fun shuffle_contains_all_visible_entries_with_injected_random() {
        val groups = listOf(
            group("位置 A", 1L, 2L),
            group("位置 B", 3L, 4L),
        )
        val order = buildFavoritePlayOrder(
            groups = groups,
            shuffle = true,
            randomIndex = { 0 },
        )
        assertEquals(listOf(2L, 3L, 4L, 1L), order)
        assertEquals(listOf(1L, 2L, 3L, 4L).toSet(), order.toSet())
    }

    private fun group(label: String, vararg ids: Long): FavoriteGroup =
        FavoriteGroup(
            key = label,
            locationLabel = label,
            entries = ids.map { id ->
                FavoriteEntry(
                    item = MediaItemEntity(
                        id = id,
                        folderId = 1L,
                        uri = "content://media/$id",
                        title = "媒体 $id",
                        fileName = "media-$id.mp4",
                        mediaType = MediaType.VIDEO,
                        durationMs = 1_000L,
                        sizeBytes = 1_000L,
                        relativePath = "media-$id.mp4",
                        parentPath = "",
                        addedAt = id,
                        isFavorite = true,
                    ),
                    locationLabel = label,
                )
            },
        )
}
