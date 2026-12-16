/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.favorites（FavoriteEntry、FavoriteGroup、FAVORITES_PLAYLIST_EXPORT_MIME_TYPE、favoritePlaylistEntries）与 data.MediaItemEntity、domain（M3uPlaylistPolicy、MediaType）
[OUTPUT]: 导出 FavoritesPlaylistExportTest（可见收藏到 M3uEntry 的顺序与标题回退映射、空白 URI 过滤、MIME 常量与 M3U 输出集成用例）
[POS]: ui/favorites 的单元测试。锁定收藏页导出 M3U 播放列表的条目快照映射：保持分组展平展示顺序、标题为空回退文件名、过滤空白 URI，并校验 SAF MIME 为 M3U8 标准值。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import com.liyifan.oneframe.domain.MediaType
import org.junit.Assert.assertEquals
import org.junit.Test

class FavoritesPlaylistExportTest {
    @Test
    fun entries_preserve_group_display_order_and_map_fields() {
        val groups = listOf(
            group("位置 A", item(id = 30L, title = "第一集", uri = "content://media/30", durationMs = 12_000L)),
            group(
                "位置 B",
                item(id = 20L, title = "  ", fileName = "clip.mp3", uri = "content://media/20", durationMs = -1L),
                item(id = 10L, title = "第二集", uri = "content://media/10", durationMs = 0L),
            ),
        )
        assertEquals(
            listOf(
                M3uEntry(title = "第一集", uri = "content://media/30", durationMs = 12_000L),
                M3uEntry(title = "clip.mp3", uri = "content://media/20", durationMs = -1L),
                M3uEntry(title = "第二集", uri = "content://media/10", durationMs = 0L),
            ),
            favoritePlaylistEntries(groups),
        )
    }

    @Test
    fun entries_filter_out_blank_uris() {
        val groups = listOf(
            group(
                "位置 A",
                item(id = 1L, title = "有效", uri = "content://media/1"),
                item(id = 2L, title = "空白", uri = "   "),
                item(id = 3L, title = "空串", uri = ""),
                item(id = 4L, title = "控制字符", uri = "content://media/\n4"),
            ),
        )
        assertEquals(
            listOf(M3uEntry(title = "有效", uri = "content://media/1", durationMs = 1_000L)),
            favoritePlaylistEntries(groups),
        )
    }

    @Test
    fun empty_groups_produce_empty_entries() {
        assertEquals(emptyList<M3uEntry>(), favoritePlaylistEntries(emptyList()))
    }

    @Test
    fun mime_type_is_m3u8_saf_value() {
        assertEquals("audio/x-mpegurl", FAVORITES_PLAYLIST_EXPORT_MIME_TYPE)
    }

    @Test
    fun entries_build_valid_m3u_text() {
        val entries = favoritePlaylistEntries(
            listOf(
                group(
                    "位置 A",
                    item(id = 1L, title = "第一集", uri = "content://media/1", durationMs = 12_500L),
                ),
            ),
        )
        assertEquals(
            "#EXTM3U\n#EXTINF:12,第一集\ncontent://media/1\n",
            M3uPlaylistPolicy.buildM3u(entries),
        )
    }

    private fun group(label: String, vararg items: MediaItemEntity): FavoriteGroup =
        FavoriteGroup(
            key = label,
            locationLabel = label,
            entries = items.map { item ->
                FavoriteEntry(item = item, locationLabel = label)
            },
        )

    private fun item(
        id: Long,
        title: String,
        fileName: String = "media-$id.mp4",
        uri: String = "content://media/$id",
        durationMs: Long = 1_000L,
    ): MediaItemEntity = MediaItemEntity(
        id = id,
        folderId = 1L,
        uri = uri,
        title = title,
        fileName = fileName,
        mediaType = MediaType.VIDEO,
        durationMs = durationMs,
        sizeBytes = 1_000L,
        relativePath = fileName,
        parentPath = "",
        addedAt = id,
        isFavorite = true,
    )
}
