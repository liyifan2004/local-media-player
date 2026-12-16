/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.HomeLibraryPolicy、HomeSection、HomePlayedKey、HomeFavoriteKey、FavoritesKey、FavoritesFilter、FavoriteLocationGroup、MediaType
[OUTPUT]: 导出 HomeLibraryPolicyTest（首页区块顺序与可见性、空态、最近播放排序截断、收藏标签与分组、收藏页筛选/统计/排序/位置分组规则测试）
[POS]: domain 层首页与收藏页纯规则的单元测试。覆盖区块顺序、可见区块过滤、空态判断、最近播放倒序与截断、同时间戳 id 兜底、收藏目录/类型标签与按文件夹分组、收藏筛选、类型计数、自然序稳定排序与按位置分组。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLibraryPolicyTest {
    @Test
    fun section_order_places_favorites_between_recently_played_and_folders() {
        assertEquals(
            listOf(
                HomeSection.CONTINUE_HERO,
                HomeSection.RECENTLY_PLAYED,
                HomeSection.FAVORITES,
                HomeSection.FOLDERS,
            ),
            HomeLibraryPolicy.sectionOrder,
        )
    }

    @Test
    fun visible_sections_skips_empty_blocks_and_keeps_order() {
        val sections = HomeLibraryPolicy.visibleSections(
            hasContinueCard = false,
            recentlyPlayedCount = 2,
            favoriteCount = 3,
            folderCount = 0,
        )
        assertEquals(
            listOf(HomeSection.RECENTLY_PLAYED, HomeSection.FAVORITES),
            sections,
        )
    }

    @Test
    fun visible_sections_shows_only_continue_hero_when_rest_empty() {
        val sections = HomeLibraryPolicy.visibleSections(
            hasContinueCard = true,
            recentlyPlayedCount = 0,
            favoriteCount = 0,
            folderCount = 0,
        )
        assertEquals(listOf(HomeSection.CONTINUE_HERO), sections)
    }

    @Test
    fun home_is_empty_when_all_sections_hidden() {
        assertTrue(
            HomeLibraryPolicy.isHomeEmpty(
                hasContinueCard = false,
                recentlyPlayedCount = 0,
                favoriteCount = 0,
                folderCount = 0,
            ),
        )
    }

    @Test
    fun home_is_not_empty_when_only_favorites_exist() {
        assertFalse(
            HomeLibraryPolicy.isHomeEmpty(
                hasContinueCard = false,
                recentlyPlayedCount = 0,
                favoriteCount = 1,
                folderCount = 0,
            ),
        )
    }

    @Test
    fun recently_played_ids_filter_sort_desc_and_truncate() {
        val keys = listOf(
            HomePlayedKey(id = 1L, lastPlayedAt = 100L),
            HomePlayedKey(id = 2L, lastPlayedAt = null),
            HomePlayedKey(id = 3L, lastPlayedAt = 300L),
            HomePlayedKey(id = 4L, lastPlayedAt = 200L),
        )
        assertEquals(
            listOf(3L, 4L),
            HomeLibraryPolicy.recentlyPlayedIds(keys, limit = 2),
        )
    }

    @Test
    fun recently_played_ids_use_full_order_when_limit_exceeds_count() {
        val keys = listOf(
            HomePlayedKey(id = 1L, lastPlayedAt = 100L),
            HomePlayedKey(id = 2L, lastPlayedAt = 300L),
            HomePlayedKey(id = 3L, lastPlayedAt = null),
            HomePlayedKey(id = 4L, lastPlayedAt = 200L),
        )
        assertEquals(
            listOf(2L, 4L, 1L),
            HomeLibraryPolicy.recentlyPlayedIds(keys),
        )
    }

    @Test
    fun recently_played_ids_break_timestamp_ties_by_id_descending() {
        val keys = listOf(
            HomePlayedKey(id = 7L, lastPlayedAt = 500L),
            HomePlayedKey(id = 9L, lastPlayedAt = 500L),
            HomePlayedKey(id = 2L, lastPlayedAt = 500L),
        )
        assertEquals(
            listOf(9L, 7L, 2L),
            HomeLibraryPolicy.recentlyPlayedIds(keys),
        )
    }

    @Test
    fun recently_played_ids_return_empty_for_non_positive_limit() {
        val keys = listOf(HomePlayedKey(id = 1L, lastPlayedAt = 100L))
        assertTrue(HomeLibraryPolicy.recentlyPlayedIds(keys, limit = 0).isEmpty())
        assertTrue(HomeLibraryPolicy.recentlyPlayedIds(keys, limit = -1).isEmpty())
    }

    @Test
    fun favorite_meta_label_combines_location_and_media_type() {
        assertEquals(
            "电影 / Season1 · 视频",
            HomeLibraryPolicy.favoriteMetaLabel(
                folderName = "电影",
                parentPath = "/Season1/",
                mediaType = MediaType.VIDEO,
            ),
        )
        assertEquals(
            "音乐 · 音频",
            HomeLibraryPolicy.favoriteMetaLabel(
                folderName = "音乐",
                parentPath = "",
                mediaType = MediaType.AUDIO,
            ),
        )
    }

    @Test
    fun favorite_location_label_handles_blank_inputs() {
        assertEquals("媒体库", HomeLibraryPolicy.favoriteLocationLabel("", ""))
        assertEquals("电影", HomeLibraryPolicy.favoriteLocationLabel("电影", "   "))
        assertEquals("Season1", HomeLibraryPolicy.favoriteLocationLabel("", "Season1"))
        assertEquals("电影 / Season1/Extras", HomeLibraryPolicy.favoriteLocationLabel("电影", "/Season1/Extras/"))
    }

    @Test
    fun group_favorites_by_folder_preserves_first_seen_order_and_item_order() {
        val favorites = listOf(
            HomeFavoriteKey(11L, 2L, "音乐", "", MediaType.AUDIO),
            HomeFavoriteKey(12L, 1L, "电影", "Season1", MediaType.VIDEO),
            HomeFavoriteKey(13L, 2L, "音乐", "Live", MediaType.AUDIO),
        )
        val groups = HomeLibraryPolicy.groupFavoritesByFolder(favorites)
        assertEquals(2, groups.size)
        assertEquals(FavoriteFolderGroup(2L, "音乐", listOf(11L, 13L)), groups[0])
        assertEquals(FavoriteFolderGroup(1L, "电影", listOf(12L)), groups[1])
    }

    @Test
    fun favorites_stats_count_total_video_and_audio() {
        val favorites = listOf(
            favoriteKey(id = 1L, title = "A", mediaType = MediaType.VIDEO),
            favoriteKey(id = 2L, title = "B", mediaType = MediaType.AUDIO),
            favoriteKey(id = 3L, title = "C", mediaType = MediaType.VIDEO),
        )
        assertEquals(
            FavoritesStats(totalCount = 3, videoCount = 2, audioCount = 1),
            HomeLibraryPolicy.favoritesStats(favorites),
        )
        assertEquals(
            FavoritesStats(totalCount = 0, videoCount = 0, audioCount = 0),
            HomeLibraryPolicy.favoritesStats(emptyList()),
        )
    }

    @Test
    fun favorite_filter_matches_media_type() {
        assertTrue(HomeLibraryPolicy.favoriteMatchesFilter(MediaType.VIDEO, FavoritesFilter.ALL))
        assertTrue(HomeLibraryPolicy.favoriteMatchesFilter(MediaType.AUDIO, FavoritesFilter.ALL))
        assertTrue(HomeLibraryPolicy.favoriteMatchesFilter(MediaType.VIDEO, FavoritesFilter.VIDEO))
        assertFalse(HomeLibraryPolicy.favoriteMatchesFilter(MediaType.AUDIO, FavoritesFilter.VIDEO))
        assertTrue(HomeLibraryPolicy.favoriteMatchesFilter(MediaType.AUDIO, FavoritesFilter.AUDIO))
        assertFalse(HomeLibraryPolicy.favoriteMatchesFilter(MediaType.VIDEO, FavoritesFilter.AUDIO))
    }

    @Test
    fun sort_favorites_orders_by_folder_then_path_then_natural_title_then_id() {
        val favorites = listOf(
            favoriteKey(id = 5L, folderName = "音乐", title = "Track 10"),
            favoriteKey(id = 4L, folderName = "音乐", title = "Track 2"),
            favoriteKey(id = 3L, folderName = "电影", parentPath = "Season2", title = "A"),
            favoriteKey(id = 2L, folderName = "电影", parentPath = "Season1", title = "B"),
            favoriteKey(id = 1L, folderName = "电影", parentPath = "Season1", title = "B"),
        )
        val sorted = HomeLibraryPolicy.sortFavorites(favorites)
        assertEquals(
            listOf(1L, 2L, 3L, 4L, 5L),
            sorted.map { it.id },
        )
    }

    @Test
    fun filter_favorites_applies_filter_and_preserves_stable_order() {
        val favorites = listOf(
            favoriteKey(id = 1L, folderName = "音乐", title = "B", mediaType = MediaType.AUDIO),
            favoriteKey(id = 2L, folderName = "音乐", title = "A", mediaType = MediaType.AUDIO),
            favoriteKey(id = 3L, folderName = "电影", title = "C", mediaType = MediaType.VIDEO),
        )
        assertEquals(
            listOf(3L),
            HomeLibraryPolicy.filterFavorites(favorites, FavoritesFilter.VIDEO).map { it.id },
        )
        assertEquals(
            listOf(2L, 1L),
            HomeLibraryPolicy.filterFavorites(favorites, FavoritesFilter.AUDIO).map { it.id },
        )
        assertEquals(
            listOf(3L, 2L, 1L),
            HomeLibraryPolicy.filterFavorites(favorites, FavoritesFilter.ALL).map { it.id },
        )
    }

    @Test
    fun group_favorites_by_location_merges_same_folder_and_parent_path() {
        val favorites = listOf(
            favoriteKey(id = 1L, folderName = "电影", parentPath = "Season1", title = "A"),
            favoriteKey(id = 2L, folderName = "电影", parentPath = "Season2", title = "B"),
            favoriteKey(id = 3L, folderName = "电影", parentPath = "Season1", title = "C"),
            favoriteKey(id = 4L, folderName = "", parentPath = "", title = "D"),
        )
        val groups = HomeLibraryPolicy.groupFavoritesByLocation(favorites)
        assertEquals(
            listOf(
                FavoriteLocationGroup(1L, "Season1", "电影 / Season1", listOf(1L, 3L)),
                FavoriteLocationGroup(1L, "Season2", "电影 / Season2", listOf(2L)),
                FavoriteLocationGroup(1L, "", "媒体库", listOf(4L)),
            ),
            groups,
        )
    }

    private fun favoriteKey(
        id: Long,
        folderId: Long = 1L,
        folderName: String = "电影",
        parentPath: String = "",
        relativePath: String = "$id.mp4",
        title: String = "Title $id",
        mediaType: MediaType = MediaType.VIDEO,
    ): FavoritesKey = FavoritesKey(
        id = id,
        folderId = folderId,
        folderName = folderName,
        parentPath = parentPath,
        relativePath = relativePath,
        title = title,
        mediaType = mediaType,
    )
}
