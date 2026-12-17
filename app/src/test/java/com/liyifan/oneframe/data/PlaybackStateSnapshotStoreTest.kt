/*
[INPUT]: 依赖 JUnit 4；依赖 data 包的 PlaybackStateSnapshot、PlaybackStateSnapshotStore
[OUTPUT]: 导出 PlaybackStateSnapshotStoreTest（初始未观测、noteEngineObserved 标记、record 写入快照并标记观测、重置后清空 4 个用例）
[POS]: data 层的进程内播放快照单测。锁定挂件/磁贴冷启动只读快照而不触发 ExoPlayer 构造所需的状态语义。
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
}
