/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.home.NetworkMediaEntry、NetworkMediaHistoryPolicy、NetworkMediaHistoryCodec；依赖 domain.MediaType
[OUTPUT]: 导出 NetworkMediaHistoryTest（网络媒体记录纯规则、播放交接元数据、按原索引撤销删除、同步与挂起写盘失败回滚及挂起等待写盘完成测试与编解码测试）
[POS]: ui/home 的单元测试。锁定 URL 规范化与去重键、最近记录置顶/上限/收藏保留、收藏切换、updateEntry 编辑保留收藏与拒绝重复、排序规则、再次播放复用已保存标题/类型、playbackFor 交接元数据回退、删除撤销只按原索引插回当前列表不覆盖后续修改，以及单行转义编解码的往返、特殊字符、坏数据回退与上限截断。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.testing.DomainStringsTestRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NetworkMediaHistoryTest {

    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    private fun entry(
        url: String,
        title: String = "标题",
        type: MediaType? = MediaType.VIDEO,
        favorite: Boolean = false,
        lastUsedAt: Long = 0L,
    ) = NetworkMediaEntry(
        url = url,
        title = title,
        mediaType = type,
        isFavorite = favorite,
        lastUsedAt = lastUsedAt,
    )

    @Test
    fun normalizeUrl_trims_valid_and_rejects_invalid() {
        assertEquals("https://example.com/a.mp4", NetworkMediaHistoryPolicy.normalizeUrl("  https://example.com/a.mp4  "))
        assertNull(NetworkMediaHistoryPolicy.normalizeUrl(""))
        assertNull(NetworkMediaHistoryPolicy.normalizeUrl("   "))
        assertNull(NetworkMediaHistoryPolicy.normalizeUrl("http://example.com/a.mp4"))
        assertNull(NetworkMediaHistoryPolicy.normalizeUrl("ftp://example.com/a.mp4"))
        assertNull(NetworkMediaHistoryPolicy.normalizeUrl("not a url"))
        assertNull(NetworkMediaHistoryPolicy.normalizeUrl("https://example.com/a b.mp4"))
    }

    @Test
    fun updateRecent_adds_new_entry_at_top_and_updates_existing() {
        val first = entry("https://example.com/one.mp4", title = "一", lastUsedAt = 100L)
        val second = entry("https://example.com/two.mp4", title = "二", lastUsedAt = 200L)
        val updated = NetworkMediaHistoryPolicy.updateRecent(listOf(first), second)
        assertEquals(listOf("https://example.com/two.mp4", "https://example.com/one.mp4"), updated.map { it.url })

        val revisited = NetworkMediaHistoryPolicy.updateRecent(
            updated,
            entry("https://example.com/one.mp4", title = "一·新", lastUsedAt = 300L),
        )
        assertEquals(2, revisited.size)
        assertEquals("https://example.com/one.mp4", revisited.first().url)
        assertEquals("一·新", revisited.first().title)
        assertEquals(300L, revisited.first().lastUsedAt)
    }

    @Test
    fun updateRecent_deduplicates_host_case_but_keeps_path_case() {
        val upperHost = entry("https://EXAMPLE.COM/Video.mp4", title = "大写主机", lastUsedAt = 100L)
        val lowerHost = entry("https://example.com/Video.mp4", title = "小写主机", lastUsedAt = 200L)
        val merged = NetworkMediaHistoryPolicy.updateRecent(listOf(upperHost), lowerHost)
        assertEquals(1, merged.size)
        assertEquals(lowerHost.url, merged.single().url)
        assertEquals(200L, merged.single().lastUsedAt)

        val otherPath = entry("https://example.com/video.mp4", title = "小写路径", lastUsedAt = 300L)
        val twoPaths = NetworkMediaHistoryPolicy.updateRecent(merged, otherPath)
        assertEquals(2, twoPaths.size)
        assertEquals(otherPath.url, twoPaths.first().url)
    }

    @Test
    fun updateRecent_ignores_invalid_entry_and_keeps_existing() {
        val existing = listOf(entry("https://example.com/one.mp4", lastUsedAt = 10L))
        val updated = NetworkMediaHistoryPolicy.updateRecent(
            existing,
            entry("http://example.com/two.mp4", lastUsedAt = 20L),
        )
        assertEquals(existing.map { it.url }, updated.map { it.url })
    }

    @Test
    fun updateRecent_preserves_favorite_and_limits_recent_to_ten() {
        val favorite = entry("https://example.com/fav.mp4", favorite = true, lastUsedAt = 1L)
        var entries = NetworkMediaHistoryPolicy.updateRecent(emptyList(), favorite)
        for (index in 1..12) {
            entries = NetworkMediaHistoryPolicy.updateRecent(
                entries,
                entry("https://example.com/$index.mp4", lastUsedAt = 1000L + index),
            )
        }
        assertEquals(11, entries.size)
        val favoriteEntry = entries.first()
        assertEquals(favorite.url, favoriteEntry.url)
        assertTrue(favoriteEntry.isFavorite)
        val recent = entries.filterNot { it.isFavorite }
        assertEquals(NetworkMediaHistoryPolicy.MAX_RECENT, recent.size)
        assertEquals("https://example.com/12.mp4", recent.first().url)
        assertEquals("https://example.com/3.mp4", recent.last().url)
    }

    @Test
    fun updateRecent_playing_favorite_keeps_favorite_flag() {
        val favorite = entry("https://example.com/fav.mp4", favorite = true, lastUsedAt = 10L)
        val updated = NetworkMediaHistoryPolicy.updateRecent(
            listOf(favorite),
            entry("https://example.com/fav.mp4", title = "新标题", lastUsedAt = 20L),
        )
        assertTrue(updated.single().isFavorite)
        assertEquals("新标题", updated.single().title)
    }

    @Test
    fun updateRecent_zero_limit_keeps_only_favorites() {
        val favorite = entry("https://example.com/fav.mp4", favorite = true, lastUsedAt = 1L)
        val recent = entry("https://example.com/recent.mp4", lastUsedAt = 2L)
        val updated = NetworkMediaHistoryPolicy.clearRecentKeepFavorites(listOf(favorite, recent))
        assertEquals(listOf(favorite.url), updated.map { it.url })
    }

    @Test
    fun toggleFavorite_flips_existing_and_pins_to_top() {
        val older = entry("https://example.com/older.mp4", lastUsedAt = 10L)
        val newer = entry("https://example.com/newer.mp4", lastUsedAt = 20L)
        val favorited = NetworkMediaHistoryPolicy.toggleFavorite(listOf(newer, older), older.url)
        assertEquals(listOf(older.url, newer.url), favorited.map { it.url })
        assertTrue(favorited.first().isFavorite)

        val unfavorited = NetworkMediaHistoryPolicy.toggleFavorite(favorited, older.url)
        assertEquals(listOf(newer.url, older.url), unfavorited.map { it.url })
        assertTrue(unfavorited.none { it.isFavorite })
    }

    @Test
    fun toggleFavorite_adds_new_favorite_entry_for_valid_url() {
        val result = NetworkMediaHistoryPolicy.toggleFavorite(emptyList(), " https://cdn.example.com/a.mp4 ")
        val added = result.single()
        assertEquals("https://cdn.example.com/a.mp4", added.url)
        assertTrue(added.isFavorite)
        assertEquals("a.mp4", added.title)
        assertEquals(MediaType.VIDEO, added.mediaType)

        val invalid = NetworkMediaHistoryPolicy.toggleFavorite(emptyList(), "http://example.com/a.mp4")
        assertTrue(invalid.isEmpty())
    }

    @Test
    fun removeEntry_removes_by_normalized_url_key() {
        val entries = listOf(
            entry("https://EXAMPLE.COM/one.mp4", lastUsedAt = 10L),
            entry("https://example.com/two.mp4", lastUsedAt = 20L),
        )
        val removed = NetworkMediaHistoryPolicy.removeEntry(entries, " https://example.com/one.mp4 ")
        assertEquals(listOf("https://example.com/two.mp4"), removed.map { it.url })
    }

    @Test
    fun clearRecentKeepFavorites_keeps_only_favorites() {
        val favorites = listOf(
            entry("https://example.com/fav-1.mp4", favorite = true, lastUsedAt = 10L),
            entry("https://example.com/fav-2.mp4", favorite = true, lastUsedAt = 30L),
        )
        val recents = listOf(
            entry("https://example.com/recent.mp4", lastUsedAt = 40L),
        )
        val cleared = NetworkMediaHistoryPolicy.clearRecentKeepFavorites(favorites + recents)
        assertEquals(listOf(favorites[1].url, favorites[0].url), cleared.map { it.url })
        assertTrue(cleared.all { it.isFavorite })
    }

    @Test
    fun sortEntries_orders_favorites_then_recent_then_natural_title() {
        val entries = listOf(
            entry("https://example.com/b.mp4", title = "第10集", lastUsedAt = 50L),
            entry("https://example.com/a.mp4", title = "第2集", lastUsedAt = 50L),
            entry("https://example.com/recent.mp4", title = "最近", lastUsedAt = 80L),
            entry("https://example.com/fav-old.mp4", title = "旧收藏", favorite = true, lastUsedAt = 1L),
            entry("https://example.com/fav-new.mp4", title = "新收藏", favorite = true, lastUsedAt = 30L),
        )
        val sorted = NetworkMediaHistoryPolicy.sortEntries(entries)
        assertEquals(
            listOf(
                "https://example.com/fav-new.mp4",
                "https://example.com/fav-old.mp4",
                "https://example.com/recent.mp4",
                "https://example.com/a.mp4",
                "https://example.com/b.mp4",
            ),
            sorted.map { it.url },
        )
    }

    @Test
    fun codec_round_trip_preserves_fields_types_and_special_title() {
        val entries = listOf(
            entry(
                url = "https://example.com/video.mp4?token=AbC",
                title = "A|B\\C\nD\rE · 中文",
                type = MediaType.VIDEO,
                favorite = true,
                lastUsedAt = 1_700_000_000_123L,
            ),
            entry(
                url = "https://example.com/audio.mp3",
                title = "音乐",
                type = MediaType.AUDIO,
                favorite = false,
                lastUsedAt = 42L,
            ),
            entry(
                url = "https://example.com/unknown",
                title = "未知类型",
                type = null,
                favorite = false,
                lastUsedAt = 0L,
            ),
        )
        val encoded = NetworkMediaHistoryCodec.encode(entries)
        assertTrue(encoded.none { it == '\n' || it == '\r' })
        assertEquals(entries, NetworkMediaHistoryCodec.decode(encoded))
    }

    @Test
    fun codec_decode_bad_data_returns_empty_list() {
        assertTrue(NetworkMediaHistoryCodec.decode(null).isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("   ").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("v2|0").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("v1|abc").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("v1|-1").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("v1|2|https://example.com/a|t|v|0|1").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("v1|0|extra").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("v1|1|http://example.com/a|t|v|0|1").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("v1|1|https://example.com/a|t|x|0|1").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("v1|1|https://example.com/a|t|v|2|1").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("v1|1|https://example.com/a|t|v|0|abc").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("v1|1|https://example.com/a|t|v|0|-1").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("v1|1|https://example.com/a|bad\\q|v|0|1").isEmpty())
        assertTrue(NetworkMediaHistoryCodec.decode("v1|1|https://example.com/a|t|v|0|1\n").isEmpty())
        val tooMany = (0..NetworkMediaHistoryCodec.MAX_ENTRIES).joinToString("|") {
            "https://example.com/$it|t|v|0|1"
        }
        assertTrue(NetworkMediaHistoryCodec.decode("v1|${NetworkMediaHistoryCodec.MAX_ENTRIES + 1}|$tooMany").isEmpty())
    }

    @Test
    fun codec_decode_rejects_data_over_max_encoded_length() {
        val raw = "v1|1|https://example.com/a|t|v|0|1" + "x".repeat(NetworkMediaHistoryCodec.MAX_ENCODED_LENGTH)
        assertTrue(raw.length > NetworkMediaHistoryCodec.MAX_ENCODED_LENGTH)
        assertTrue(NetworkMediaHistoryCodec.decode(raw).isEmpty())
    }

    @Test
    fun codec_encode_skips_invalid_urls_and_caps_entries() {
        val invalid = entry("http://example.com/bad.mp4", title = "坏")
        val many = (0 until NetworkMediaHistoryCodec.MAX_ENTRIES + 12).map {
            entry("https://example.com/$it.mp4", title = "条$it", lastUsedAt = it.toLong())
        }
        val encoded = NetworkMediaHistoryCodec.encode(listOf(invalid) + many)
        val decoded = NetworkMediaHistoryCodec.decode(encoded)
        assertEquals(NetworkMediaHistoryCodec.MAX_ENTRIES, decoded.size)
        assertTrue(decoded.none { it.url == invalid.url })
        assertEquals(many.take(NetworkMediaHistoryCodec.MAX_ENTRIES).map { it.url }, decoded.map { it.url })
    }

    @Test
    fun codec_encode_drops_trailing_entries_to_fit_max_encoded_length() {
        val longTitle = "长".repeat(NetworkMediaHistoryPolicy.MAX_TITLE_LENGTH)
        val longPath = "a".repeat(1900)
        val entries = (0 until NetworkMediaHistoryCodec.MAX_ENTRIES).map {
            entry("https://example.com/$longPath/$it.mp4", title = longTitle, lastUsedAt = it.toLong())
        }
        val encoded = NetworkMediaHistoryCodec.encode(entries)
        assertTrue(encoded.length <= NetworkMediaHistoryCodec.MAX_ENCODED_LENGTH)
        val decoded = NetworkMediaHistoryCodec.decode(encoded)
        assertTrue(decoded.isNotEmpty())
        assertTrue(decoded.size < entries.size)
        assertEquals(entries.take(decoded.size).map { it.url }, decoded.map { it.url })
    }

    @Test
    fun codec_clamps_title_and_keeps_entries_decodable() {
        val longTitle = "标".repeat(NetworkMediaHistoryPolicy.MAX_TITLE_LENGTH + 30)
        val encoded = NetworkMediaHistoryCodec.encode(
            listOf(entry("https://example.com/a.mp4", title = longTitle)),
        )
        val decoded = NetworkMediaHistoryCodec.decode(encoded)
        assertEquals(NetworkMediaHistoryPolicy.MAX_TITLE_LENGTH, decoded.single().title.length)
    }

    @Test
    fun updateEntry_edits_url_and_title_while_preserving_favorite() {
        val favorite = entry(
            url = "https://example.com/old.mp4",
            title = "旧标题",
            favorite = true,
            lastUsedAt = 123L,
        )
        val other = entry(url = "https://example.com/other.mp4", title = "其它", lastUsedAt = 456L)
        val updated = NetworkMediaHistoryPolicy.updateEntry(
            entries = listOf(favorite, other),
            originalUrl = "https://example.com/old.mp4",
            newUrl = "https://cdn.example.com/new.mp4",
            newTitle = "新标题",
            fallbackTitle = "网络媒体",
        )
        val edited = updated?.first { it.url == "https://cdn.example.com/new.mp4" }
        assertTrue(edited?.isFavorite == true)
        assertEquals("新标题", edited?.title)
        assertEquals(123L, edited?.lastUsedAt)
        assertEquals(2, updated?.size)
    }

    @Test
    fun updateEntry_rejects_invalid_or_duplicate_url() {
        val existing = listOf(
            entry(url = "https://example.com/one.mp4", title = "一", lastUsedAt = 10L),
            entry(url = "https://example.com/two.mp4", title = "二", lastUsedAt = 20L),
        )
        assertNull(
            NetworkMediaHistoryPolicy.updateEntry(
                entries = existing,
                originalUrl = "https://example.com/one.mp4",
                newUrl = "http://insecure.example.com/one.mp4",
                newTitle = "一",
            ),
        )
        assertNull(
            NetworkMediaHistoryPolicy.updateEntry(
                entries = existing,
                originalUrl = "https://example.com/one.mp4",
                newUrl = "https://example.com/two.mp4",
                newTitle = "一",
            ),
        )
    }

    @Test
    fun savedMetadataFor_reuses_custom_title_and_media_type_for_existing_url() {
        val custom = entry(
            url = "https://example.com/movie.mp4",
            title = "我的自定义标题",
            type = MediaType.AUDIO,
            favorite = true,
            lastUsedAt = 50L,
        )
        val other = entry(url = "https://example.com/other.mp4", title = "其它", lastUsedAt = 80L)
        val entries = listOf(custom, other)

        val found = NetworkMediaHistoryPolicy.savedMetadataFor(entries, "https://EXAMPLE.COM/movie.mp4")
        assertEquals("我的自定义标题", found?.title)
        assertEquals(MediaType.AUDIO, found?.mediaType)
        assertNull(NetworkMediaHistoryPolicy.savedMetadataFor(entries, "https://example.com/new.mp4"))
    }

    @Test
    fun removalSnapshot_restores_removed_entry_at_original_index_with_custom_title_and_favorite() {
        val recent = entry(
            url = "https://example.com/recent.mp4",
            title = "最近",
            lastUsedAt = 200L,
        )
        val favorite = entry(
            url = "https://example.com/fav.mp4",
            title = "自定义收藏",
            favorite = true,
            lastUsedAt = 100L,
        )
        val entries = listOf(recent, favorite)

        val snapshot = NetworkMediaHistoryPolicy.removalSnapshot(entries, favorite.url)
        assertEquals("自定义收藏", snapshot?.removed?.title)
        assertEquals(true, snapshot?.removed?.isFavorite)
        assertEquals(1, snapshot?.index)

        val afterRemove = NetworkMediaHistoryPolicy.removeEntry(entries, favorite.url)
        assertEquals(listOf("https://example.com/recent.mp4"), afterRemove.map { it.url })
        val restored = NetworkMediaHistoryPolicy.restoreRemoval(snapshot!!, afterRemove)
        assertEquals(listOf(recent.url, favorite.url), restored.map { it.url })
        assertEquals(favorite, restored[1])
        assertEquals(entries, restored)
        assertNull(NetworkMediaHistoryPolicy.removalSnapshot(entries, "https://example.com/missing.mp4"))
    }

    @Test
    fun restoreRemoval_preserves_changes_after_removal_and_ignores_existing_entry() {
        val first = entry("https://example.com/first.mp4", title = "一", lastUsedAt = 100L)
        val removed = entry("https://example.com/removed.mp4", title = "被删", lastUsedAt = 200L)
        val third = entry("https://example.com/third.mp4", title = "三", lastUsedAt = 300L)
        val snapshot = NetworkMediaHistoryPolicy.removalSnapshot(listOf(first, removed, third), removed.url)!!

        val addedLater = entry("https://example.com/later.mp4", title = "新加", lastUsedAt = 400L)
        val editedFirst = first.copy(title = "一·改")
        val current = listOf(addedLater, editedFirst, third)

        val restored = NetworkMediaHistoryPolicy.restoreRemoval(snapshot, current)
        assertEquals(
            listOf(addedLater, removed, editedFirst, third).map { it.url },
            restored.map { it.url },
        )
        assertEquals("被删", restored[1].title)
        assertEquals("一·改", restored[2].title)

        val alreadyPresent = listOf(first, removed.copy(title = "已存在的版本"), addedLater)
        assertEquals(
            alreadyPresent,
            NetworkMediaHistoryPolicy.restoreRemoval(snapshot, alreadyPresent),
        )
    }

    @Test
    fun restoreRemoval_clamps_original_index_to_current_list_size() {
        val first = entry("https://example.com/first.mp4", title = "一", lastUsedAt = 100L)
        val second = entry("https://example.com/second.mp4", title = "二", lastUsedAt = 200L)
        val snapshot = NetworkMediaHistoryPolicy.removalSnapshot(listOf(first, second), second.url)!!
        val restored = NetworkMediaHistoryPolicy.restoreRemoval(snapshot, listOf(first))
        assertEquals(listOf(first.url, second.url), restored.map { it.url })
    }

    @Test
    fun playbackFor_preserves_saved_title_and_type_and_falls_back_only_when_missing() {
        val saved = entry(
            url = " https://example.com/clip.mp4 ",
            title = "我的标题",
            type = MediaType.AUDIO,
        )
        val playback = NetworkMediaHistoryPolicy.playbackFor(saved, fallbackTitle = "Network")
        assertEquals("https://example.com/clip.mp4", playback.url)
        assertEquals("我的标题", playback.title)
        assertEquals(MediaType.AUDIO, playback.mediaType)

        val missingTitleAndType = NetworkMediaEntry(
            url = "https://cdn.example.com/music/song.mp3",
            title = "   ",
            mediaType = null,
        )
        val derived = NetworkMediaHistoryPolicy.playbackFor(
            missingTitleAndType,
            fallbackTitle = "Network",
        )
        assertEquals("song.mp3", derived.title)
        assertEquals(MediaType.AUDIO, derived.mediaType)

        val emptyTitleWithPath = NetworkMediaEntry(
            url = "https://cdn.example.com/",
            title = "",
            mediaType = MediaType.VIDEO,
        )
        val fallback = NetworkMediaHistoryPolicy.playbackFor(
            emptyTitleWithPath,
            fallbackTitle = "Network",
        )
        assertEquals("Network", fallback.title)
        assertEquals(MediaType.VIDEO, fallback.mediaType)
    }

    @Test
    fun persistNetworkMediaHistory_keeps_updated_on_success_and_rolls_back_on_failure() {
        val current = listOf(entry("https://example.com/one.mp4", title = "一", lastUsedAt = 10L))
        val updated = listOf(
            entry("https://example.com/two.mp4", title = "二", lastUsedAt = 20L),
            current.first(),
        )
        var written: List<NetworkMediaEntry>? = null
        val success = persistNetworkMediaHistory(current, updated) { candidate ->
            written = candidate
            true
        }
        assertEquals(updated, success.entries)
        assertTrue(success.saved)
        assertEquals(updated, written)

        val failure = persistNetworkMediaHistory(current, updated) { false }
        assertEquals("写盘失败必须回滚到写盘前列表", current, failure.entries)
        assertFalse(failure.saved)
    }

    @Test
    fun persistNetworkMediaHistorySuspending_awaits_write_and_rolls_back_on_failure() = runTest {
        val current = listOf(entry("https://example.com/one.mp4", title = "一", lastUsedAt = 10L))
        val updated = listOf(
            entry("https://example.com/two.mp4", title = "二", lastUsedAt = 20L),
            current.first(),
        )
        val gate = CompletableDeferred<Unit>()
        var written: List<NetworkMediaEntry>? = null
        val pendingFailure = async {
            persistNetworkMediaHistorySuspending(current, updated) { candidate ->
                written = candidate
                gate.await()
                false
            }
        }
        runCurrent()
        assertEquals(updated, written)
        assertFalse("挂起写盘未完成前不得返回结果", pendingFailure.isCompleted)
        gate.complete(Unit)
        val failure = pendingFailure.await()
        assertEquals("挂起写盘失败必须回滚到写盘前列表", current, failure.entries)
        assertFalse(failure.saved)

        val success = persistNetworkMediaHistorySuspending(current, updated) { true }
        assertEquals(updated, success.entries)
        assertTrue(success.saved)
    }
}
