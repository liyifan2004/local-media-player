/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines（runBlocking）、util.AppLog/AppLogLevel/AppLogWriter、testing（FakeImportedFolderDao、FakeMediaItemDao、makeMediaItem）；依赖主源码 data（MediaRepository、MediaAssociationSnapshot、MediaItemEntity、SubtitleAssociationAccess、LyricsAssociationAccess）与 domain.SubtitleAssociation
[OUTPUT]: 导出 MediaAssociationSnapshotTest（移除前字幕/歌词关联快照、快照按 URI 过滤、撤销恢复写回、读取与写回失败记录 AppLog 且不外泄异常的纯 JVM 测试，6 个用例）
[POS]: test/data 的外挂字幕/歌词关联快照与撤销恢复单元测试。用内存 Fake 存储驱动真实 MediaRepository 的 snapshotMediaAssociations/restoreMediaAssociations/removeMediaByIds，锁定失败安全降级与日志记录。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.SubtitleAssociation
import com.liyifan.oneframe.testing.FakeImportedFolderDao
import com.liyifan.oneframe.testing.FakeMediaItemDao
import com.liyifan.oneframe.testing.makeMediaItem
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.util.AppLogLevel
import com.liyifan.oneframe.util.AppLogWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaAssociationSnapshotTest {
    private class FakeSubtitleStore(
        initial: Map<String, SubtitleAssociation> = emptyMap(),
    ) : SubtitleAssociationAccess {
        val associations: MutableMap<String, SubtitleAssociation> = initial.toMutableMap()
        var failGetFor: Set<String> = emptySet()
        var failPutFor: Set<String> = emptySet()

        override fun get(mediaUri: String): SubtitleAssociation? {
            if (mediaUri in failGetFor) throw IllegalStateException("subtitle read failed")
            return associations[mediaUri]
        }

        override fun put(mediaUri: String, association: SubtitleAssociation): Boolean {
            if (mediaUri in failPutFor) throw IllegalStateException("subtitle write failed")
            associations[mediaUri] = association
            return true
        }

        override fun removeAll(mediaUris: Collection<String>) {
            mediaUris.forEach { uri -> associations.remove(uri) }
        }
    }

    private class FakeLyricsStore(
        initial: Map<String, String> = emptyMap(),
    ) : LyricsAssociationAccess {
        val associations: MutableMap<String, String> = initial.toMutableMap()
        var failGetFor: Set<String> = emptySet()
        var failPutFor: Set<String> = emptySet()
        var rejectPutFor: Set<String> = emptySet()

        override fun get(mediaUri: String): String? {
            if (mediaUri in failGetFor) throw IllegalStateException("lyrics read failed")
            return associations[mediaUri]
        }

        override fun put(mediaUri: String, lyricsUri: String): Boolean {
            if (mediaUri in failPutFor) throw IllegalStateException("lyrics write failed")
            if (mediaUri in rejectPutFor) return false
            associations[mediaUri] = lyricsUri
            return true
        }

        override fun removeAll(mediaUris: Collection<String>) {
            mediaUris.forEach { uri -> associations.remove(uri) }
        }
    }

    private val subtitle = SubtitleAssociation(
        uri = "content://subtitles/1.srt",
        mimeType = "application/x-subrip",
        language = "zh",
        label = "中文",
    )

    private fun repository(
        items: List<MediaItemEntity>,
        subtitles: SubtitleAssociationAccess? = null,
        lyrics: LyricsAssociationAccess? = null,
    ): MediaRepository = MediaRepository(
        folderDao = FakeImportedFolderDao(),
        mediaItemDao = FakeMediaItemDao(items),
        externalScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
        subtitleAssociationStore = subtitles,
        lyricsAssociationStore = lyrics,
        associationDispatcher = Dispatchers.Unconfined,
    )

    @Test
    fun snapshot_reads_both_association_stores_by_media_uri() = runBlocking {
        val subtitles = FakeSubtitleStore(mapOf("content://media/1" to subtitle))
        val lyrics = FakeLyricsStore(mapOf("content://media/1" to "content://lyrics/1.lrc"))
        val repository = repository(
            listOf(makeMediaItem(id = 1)),
            subtitles,
            lyrics,
        )

        val snapshot = repository.snapshotMediaAssociations(listOf("content://media/1", "  ", "content://media/1"))

        assertEquals(mapOf("content://media/1" to subtitle), snapshot.subtitlesByUri)
        assertEquals(mapOf("content://media/1" to "content://lyrics/1.lrc"), snapshot.lyricsByUri)
        assertFalse(snapshot.isEmpty)
    }

    @Test
    fun empty_uris_and_missing_stores_yield_empty_snapshot() = runBlocking {
        val withStores = repository(listOf(makeMediaItem(id = 1)), FakeSubtitleStore(), FakeLyricsStore())
        assertTrue(withStores.snapshotMediaAssociations(listOf(" ", "")).isEmpty)
        val withoutStores = repository(listOf(makeMediaItem(id = 1)))
        assertTrue(withoutStores.snapshotMediaAssociations(listOf("content://media/1")).isEmpty)
        assertTrue(withoutStores.restoreMediaAssociations(MediaAssociationSnapshot()))
    }

    @Test
    fun snapshot_skips_failing_uri_and_logs_without_leaking_exception() {
        val logged = mutableListOf<Triple<AppLogLevel, String, String>>()
        AppLog.installWriterForTest(
            AppLogWriter { level, tag, message, _ ->
                logged += Triple(level, tag, message)
            },
        )
        try {
            runBlocking {
                val subtitles = FakeSubtitleStore(mapOf("content://media/1" to subtitle)).apply {
                    failGetFor = setOf("content://media/1")
                }
                val lyrics = FakeLyricsStore(mapOf("content://media/1" to "content://lyrics/1.lrc")).apply {
                    failGetFor = setOf("content://media/1")
                }
                val repository = repository(listOf(makeMediaItem(id = 1)), subtitles, lyrics)

                val snapshot = repository.snapshotMediaAssociations(listOf("content://media/1"))

                assertTrue(snapshot.isEmpty)
                assertTrue(logged.any { it.third.contains("snapshotSubtitleAssociation") })
                assertTrue(logged.any { it.third.contains("snapshotLyricsAssociation") })
            }
        } finally {
            AppLog.installWriterForTest(null)
        }
    }

    @Test
    fun remove_clears_associations_after_snapshot_and_restore_writes_them_back() = runBlocking {
        val subtitles = FakeSubtitleStore(mapOf("content://media/1" to subtitle))
        val lyrics = FakeLyricsStore(mapOf("content://media/1" to "content://lyrics/1.lrc"))
        val repository = repository(
            listOf(makeMediaItem(id = 1), makeMediaItem(id = 2)),
            subtitles,
            lyrics,
        )
        val snapshot = repository.snapshotMediaAssociations(listOf("content://media/1"))

        val removal = repository.removeMediaByIds(listOf(1L))
        assertEquals(1, removal.removedCount)
        assertNull(subtitles.associations["content://media/1"])
        assertNull(lyrics.associations["content://media/1"])

        repository.restoreMediaItems(removal.removedItems)
        assertTrue(repository.restoreMediaAssociations(snapshot))
        assertEquals(subtitle, subtitles.associations["content://media/1"])
        assertEquals("content://lyrics/1.lrc", lyrics.associations["content://media/1"])
    }

    @Test
    fun restore_logs_and_returns_false_when_store_rejects_or_missing_without_throwing() {
        val logged = mutableListOf<String>()
        AppLog.installWriterForTest(
            AppLogWriter { _, _, message, _ ->
                logged += message
            },
        )
        try {
            runBlocking {
                val snapshot = MediaAssociationSnapshot(
                    subtitlesByUri = mapOf("content://media/1" to subtitle),
                    lyricsByUri = mapOf(
                        "content://media/1" to "content://lyrics/1.lrc",
                        "content://media/2" to "content://lyrics/2.lrc",
                    ),
                )
                val noStores = repository(listOf(makeMediaItem(id = 1)))
                assertFalse(noStores.restoreMediaAssociations(snapshot))
                assertTrue(logged.any { it.contains("恢复字幕关联失败") })
                assertTrue(logged.any { it.contains("恢复歌词关联失败") })

                logged.clear()
                val subtitles = FakeSubtitleStore().apply { failPutFor = setOf("content://media/1") }
                val lyrics = FakeLyricsStore().apply {
                    failPutFor = setOf("content://media/1")
                    rejectPutFor = setOf("content://media/2")
                }
                val stores = repository(listOf(makeMediaItem(id = 1)), subtitles, lyrics)
                assertFalse(stores.restoreMediaAssociations(snapshot))
                assertTrue(logged.any { it.contains("restoreSubtitleAssociation") })
                assertTrue(logged.any { it.contains("restoreLyricsAssociation") })
                assertTrue(logged.any { it.contains("恢复歌词关联失败") })
            }
        } finally {
            AppLog.installWriterForTest(null)
        }
    }

    @Test
    fun snapshot_and_restore_failures_in_subtitle_put_do_not_block_lyrics() = runBlocking {
        val subtitles = FakeSubtitleStore()
        val lyrics = FakeLyricsStore()
        val repository = repository(listOf(makeMediaItem(id = 1)), subtitles, lyrics)
        val snapshot = MediaAssociationSnapshot(
            subtitlesByUri = mapOf("content://media/1" to subtitle),
            lyricsByUri = mapOf("content://media/1" to "content://lyrics/1.lrc"),
        )
        subtitles.failPutFor = setOf("content://media/1")

        assertFalse(repository.restoreMediaAssociations(snapshot))
        assertEquals("content://lyrics/1.lrc", lyrics.associations["content://media/1"])
    }
}
