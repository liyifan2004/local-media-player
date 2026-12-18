/*
[INPUT]: 依赖 JUnit 4；依赖 data 包的 PlaybackStateSnapshot、PlaybackStateSnapshotStore
[OUTPUT]: 导出 PlaybackStateSnapshotStoreTest（初始未观测、noteEngineObserved 标记、record 写入快照并标记观测、覆盖旧快照、noteEngineObserved 保留既有快照、resetForTest 清空快照与观测标记、并发写入与读取总是一致配对 7 个用例）
[POS]: data 层的进程内播放快照单测。锁定挂件/磁贴冷启动只读快照而不触发 ExoPlayer 构造所需的状态语义与并发原子性。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PlaybackStateSnapshotStoreTest {
    @Before
    fun setUp() {
        PlaybackStateSnapshotStore.resetForTest()
    }

    @After
    fun tearDown() {
        PlaybackStateSnapshotStore.resetForTest()
    }

    @Test
    fun initial_state_is_unobserved_without_snapshot() {
        assertNull(PlaybackStateSnapshotStore.snapshot())
        assertFalse(PlaybackStateSnapshotStore.isEngineObserved())
    }

    @Test
    fun noteEngineObserved_marks_engine_without_changing_snapshot() {
        PlaybackStateSnapshotStore.noteEngineObserved()
        assertTrue(PlaybackStateSnapshotStore.isEngineObserved())
        assertNull(PlaybackStateSnapshotStore.snapshot())
    }

    @Test
    fun record_stores_snapshot_and_marks_engine_observed() {
        PlaybackStateSnapshotStore.record(
            PlaybackStateSnapshot(isPlaying = true, hasLoadedMedia = true),
        )
        assertTrue(PlaybackStateSnapshotStore.isEngineObserved())
        assertEquals(
            PlaybackStateSnapshot(isPlaying = true, hasLoadedMedia = true),
            PlaybackStateSnapshotStore.snapshot(),
        )
    }

    @Test
    fun record_overwrites_previous_snapshot() {
        PlaybackStateSnapshotStore.record(
            PlaybackStateSnapshot(isPlaying = true, hasLoadedMedia = true),
        )
        PlaybackStateSnapshotStore.record(
            PlaybackStateSnapshot(isPlaying = false, hasLoadedMedia = true),
        )
        assertEquals(
            PlaybackStateSnapshot(isPlaying = false, hasLoadedMedia = true),
            PlaybackStateSnapshotStore.snapshot(),
        )
    }

    @Test
    fun noteEngineObserved_preserves_existing_snapshot() {
        PlaybackStateSnapshotStore.record(
            PlaybackStateSnapshot(isPlaying = true, hasLoadedMedia = true),
        )
        PlaybackStateSnapshotStore.noteEngineObserved()
        assertTrue(PlaybackStateSnapshotStore.isEngineObserved())
        assertEquals(
            PlaybackStateSnapshot(isPlaying = true, hasLoadedMedia = true),
            PlaybackStateSnapshotStore.snapshot(),
        )
    }

    @Test
    fun concurrent_records_and_reads_observe_consistent_snapshots() {
        val allowed = setOf(
            PlaybackStateSnapshot(isPlaying = true, hasLoadedMedia = true),
            PlaybackStateSnapshot(isPlaying = false, hasLoadedMedia = true),
            PlaybackStateSnapshot(isPlaying = false, hasLoadedMedia = false),
        )
        val executor = java.util.concurrent.Executors.newFixedThreadPool(4)
        try {
            val futures = (0 until 200).map { index ->
                executor.submit {
                    val snapshot = allowed.toList()[index % allowed.size]
                    PlaybackStateSnapshotStore.record(snapshot)
                    PlaybackStateSnapshotStore.noteEngineObserved()
                    val observed = PlaybackStateSnapshotStore.snapshot()
                    assertTrue("快照读到了未写入的配对：$observed", observed == null || observed in allowed)
                }
            }
            futures.forEach { it.get() }
            assertTrue(PlaybackStateSnapshotStore.isEngineObserved())
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun resetForTest_clears_snapshot_and_observed_marker() {
        PlaybackStateSnapshotStore.record(
            PlaybackStateSnapshot(isPlaying = true, hasLoadedMedia = true),
        )
        PlaybackStateSnapshotStore.noteEngineObserved()

        PlaybackStateSnapshotStore.resetForTest()

        assertNull(PlaybackStateSnapshotStore.snapshot())
        assertFalse(PlaybackStateSnapshotStore.isEngineObserved())
    }
}
