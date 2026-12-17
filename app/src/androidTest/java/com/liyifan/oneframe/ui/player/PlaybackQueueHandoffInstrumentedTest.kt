/*
[INPUT]: 依赖 AndroidJUnit4、InstrumentationRegistry、Room.inMemoryDatabaseBuilder、MediaLibraryDatabase、MediaRepository、MediaItemEntity、domain（MediaType、MediaCandidate、PlannedImportFolder、PlannedImportItem）与同包 PlaybackQueueHandoff、PlayerViewModel、PlayerUiState；依赖 kotlinx.coroutines（runBlocking、flow.first）
[OUTPUT]: 导出 PlaybackQueueHandoffInstrumentedTest（4 个仪器测试：混合队列顺序与起始下标、playNext/playIndex 跨媒体类型切换、handoff 单次消费后回退自然序兄弟队列、缺失 id 跳过与当前项不在队列时回退兄弟队列）
[POS]: androidTest/ui/player 的播放队列交接测试。用内存 Room 库 + 真实 MediaRepository 构造 2 音频 + 2 视频同目录条目，在主线程创建并驱动 PlayerViewModel，仅断言 ViewModel 状态，不启动 ExoPlayer、不依赖真实媒体文件。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.os.SystemClock
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaLibraryDatabase
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.MediaCandidate
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.PlannedImportFolder
import com.liyifan.oneframe.domain.PlannedImportItem
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaybackQueueHandoffInstrumentedTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext.applicationContext

    private lateinit var database: MediaLibraryDatabase
    private lateinit var externalScope: CoroutineScope
    private lateinit var repository: MediaRepository
    private lateinit var itemsByFileName: Map<String, MediaItemEntity>

    @Before
    fun setUp() {
        PlaybackQueueHandoff.clear()
        database = Room.inMemoryDatabaseBuilder(context, MediaLibraryDatabase::class.java).build()
        externalScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        repository = MediaRepository(
            folderDao = database.importedFolderDao(),
            mediaItemDao = database.mediaItemDao(),
            externalScope = externalScope,
        )
        runBlocking {
            // 故意让 b_audio 先于 a_audio 插入，使 b_audio 的 id 更小，
            // 以证明回退兄弟队列按文件名自然序而非 id 顺序排列。
            repository.importFolders(
                listOf(
                    PlannedImportFolder(
                        sourcePath = "Handoff/Mixed",
                        name = "混合媒体测试目录",
                        items = listOf(
                            plannedItem("b_audio.wav", "B 音频", MediaType.AUDIO),
                            plannedItem("b_video.mp4", "B 视频", MediaType.VIDEO),
                            plannedItem("a_audio.wav", "A 音频", MediaType.AUDIO),
                            plannedItem("a_video.mp4", "A 视频", MediaType.VIDEO),
                        ),
                    ),
                ),
            )
            itemsByFileName = repository.observeAllItems().first().associateBy { it.fileName }
        }
    }

    @After
    fun tearDown() {
        PlaybackQueueHandoff.clear()
        runCatching { externalScope.cancel() }
        runCatching { database.close() }
    }

    @Test
    fun handoff_loads_mixed_queue_in_order_with_initial_index() {
        val audioA = item("a_audio.wav")
        val audioB = item("b_audio.wav")
        val videoA = item("a_video.mp4")
        val videoB = item("b_video.mp4")
        val handoffOrder = listOf(videoB.id, audioB.id, videoA.id, audioA.id)
        PlaybackQueueHandoff.set(handoffOrder)

        val state = awaitLoaded(launchPlayer(audioB.id))

        assertNull(state.errorMessage)
        assertEquals(handoffOrder, state.siblings.map { it.id })
        assertEquals(
            listOf(MediaType.VIDEO, MediaType.AUDIO, MediaType.VIDEO, MediaType.AUDIO),
            state.siblings.map { it.mediaType },
        )
        assertEquals(audioB.id, requireNotNull(state.item).id)
        assertEquals(1, state.currentIndex)
        assertTrue(state.hasPrevious)
        assertTrue(state.hasNext)
        assertEquals(videoB.id, state.previousItem?.id)
        assertEquals(videoA.id, state.nextItem?.id)
    }

    @Test
    fun play_next_and_play_index_follow_handoff_order_across_media_types() {
        val audioA = item("a_audio.wav")
        val audioB = item("b_audio.wav")
        val videoA = item("a_video.mp4")
        val videoB = item("b_video.mp4")
        val handoffOrder = listOf(audioA.id, videoA.id, audioB.id, videoB.id)
        PlaybackQueueHandoff.set(handoffOrder)
        val viewModel = launchPlayer(audioA.id)

        val initial = awaitLoaded(viewModel)
        assertEquals(handoffOrder, initial.siblings.map { it.id })
        assertEquals(audioA.id, requireNotNull(initial.item).id)
        assertEquals(MediaType.AUDIO, requireNotNull(initial.item).mediaType)
        assertEquals(0, initial.currentIndex)
        assertFalse(initial.hasPrevious)
        assertTrue(initial.hasNext)

        onMain { viewModel.playPrevious() }
        assertEquals(initial, viewModel.uiState.value)

        onMain { viewModel.playNext() }
        val firstNext = viewModel.uiState.value
        assertEquals(videoA.id, requireNotNull(firstNext.item).id)
        assertEquals(MediaType.VIDEO, requireNotNull(firstNext.item).mediaType)
        assertEquals(1, firstNext.currentIndex)
        assertTrue(firstNext.hasPrevious)
        assertTrue(firstNext.hasNext)
        assertEquals(handoffOrder, firstNext.siblings.map { it.id })
        assertEquals(initial.playRequestId + 1, firstNext.playRequestId)

        onMain { viewModel.playNext() }
        val secondNext = viewModel.uiState.value
        assertEquals(audioB.id, requireNotNull(secondNext.item).id)
        assertEquals(MediaType.AUDIO, requireNotNull(secondNext.item).mediaType)
        assertEquals(2, secondNext.currentIndex)
        assertEquals(handoffOrder, secondNext.siblings.map { it.id })

        onMain { viewModel.playIndex(3) }
        val last = viewModel.uiState.value
        assertEquals(videoB.id, requireNotNull(last.item).id)
        assertEquals(MediaType.VIDEO, requireNotNull(last.item).mediaType)
        assertEquals(3, last.currentIndex)
        assertTrue(last.hasPrevious)
        assertFalse(last.hasNext)

        onMain { viewModel.playNext() }
        assertEquals(last, viewModel.uiState.value)

        onMain { viewModel.playIndex(0) }
        val wrapped = viewModel.uiState.value
        assertEquals(audioA.id, requireNotNull(wrapped.item).id)
        assertEquals(MediaType.AUDIO, requireNotNull(wrapped.item).mediaType)
        assertEquals(0, wrapped.currentIndex)
        assertFalse(wrapped.hasPrevious)
        assertTrue(wrapped.hasNext)
        assertEquals(last.playRequestId + 1, wrapped.playRequestId)

        val beforeInvalidIndex = viewModel.uiState.value
        onMain { viewModel.playIndex(99) }
        assertEquals(beforeInvalidIndex, viewModel.uiState.value)
    }

    @Test
    fun handoff_is_consumed_once_then_next_viewmodel_uses_natural_same_type_siblings() {
        val audioA = item("a_audio.wav")
        val audioB = item("b_audio.wav")
        val videoA = item("a_video.mp4")
        val videoB = item("b_video.mp4")
        val handoffOrder = listOf(videoB.id, audioB.id, videoA.id, audioA.id)
        PlaybackQueueHandoff.set(handoffOrder)

        val handoffState = awaitLoaded(launchPlayer(audioB.id))
        assertEquals(handoffOrder, handoffState.siblings.map { it.id })
        assertEquals(1, handoffState.currentIndex)
        assertNull(PlaybackQueueHandoff.consume())

        val fallbackState = awaitLoaded(launchPlayer(audioB.id))
        assertTrue(audioA.id > audioB.id)
        assertEquals(listOf(audioA.id, audioB.id), fallbackState.siblings.map { it.id })
        assertEquals(
            listOf(MediaType.AUDIO, MediaType.AUDIO),
            fallbackState.siblings.map { it.mediaType },
        )
        assertEquals(audioB.id, requireNotNull(fallbackState.item).id)
        assertEquals(1, fallbackState.currentIndex)
        assertTrue(fallbackState.hasPrevious)
        assertFalse(fallbackState.hasNext)
    }

    @Test
    fun missing_handoff_ids_are_skipped_and_absent_current_falls_back_to_siblings() {
        val audioA = item("a_audio.wav")
        val audioB = item("b_audio.wav")
        val videoA = item("a_video.mp4")
        val videoB = item("b_video.mp4")
        val missingId = 999_999L
        PlaybackQueueHandoff.set(listOf(audioA.id, missingId, videoB.id, audioB.id))

        val withMissing = awaitLoaded(launchPlayer(videoB.id))
        assertEquals(
            listOf(audioA.id, videoB.id, audioB.id),
            withMissing.siblings.map { it.id },
        )
        assertEquals(
            listOf(MediaType.AUDIO, MediaType.VIDEO, MediaType.AUDIO),
            withMissing.siblings.map { it.mediaType },
        )
        assertEquals(videoB.id, requireNotNull(withMissing.item).id)
        assertEquals(1, withMissing.currentIndex)
        assertTrue(withMissing.hasPrevious)
        assertTrue(withMissing.hasNext)

        PlaybackQueueHandoff.set(listOf(videoA.id, audioA.id))
        val absentCurrent = awaitLoaded(launchPlayer(audioB.id))
        assertEquals(
            listOf(audioA.id, audioB.id),
            absentCurrent.siblings.map { it.id },
        )
        assertEquals(audioB.id, requireNotNull(absentCurrent.item).id)
        assertEquals(1, absentCurrent.currentIndex)
        assertTrue(absentCurrent.hasPrevious)
        assertFalse(absentCurrent.hasNext)
    }

    @Test
    fun session_resume_position_remembers_latest_reported_position() {
        val audioA = item("a_audio.wav")
        val viewModel = launchPlayer(audioA.id)
        awaitLoaded(viewModel)
        assertNull(viewModel.sessionResumePositionMs(audioA.id))
        viewModel.recordPosition(42_000L, 60_000L)
        assertEquals(42_000L, viewModel.sessionResumePositionMs(audioA.id))
    }

    private fun plannedItem(
        fileName: String,
        title: String,
        mediaType: MediaType,
        durationMs: Long = 60_000L,
    ): PlannedImportItem {
        val candidate = MediaCandidate(
            uri = "content://test/handoff/$fileName",
            fileName = fileName,
            title = title,
            directoryPath = "Handoff/Mixed",
            mediaType = mediaType,
            durationMs = durationMs,
            sizeBytes = 1_024L,
            dateModifiedMs = 0L,
        )
        return PlannedImportItem(
            candidate = candidate,
            relativePath = fileName,
            parentPath = "",
            fileName = fileName,
        )
    }

    private fun item(fileName: String): MediaItemEntity =
        requireNotNull(itemsByFileName[fileName]) { "缺少测试条目：$fileName" }

    private fun launchPlayer(mediaId: Long): PlayerViewModel =
        onMain { PlayerViewModel(repository, mediaId) }

    private fun awaitLoaded(viewModel: PlayerViewModel): PlayerUiState {
        val deadline = SystemClock.uptimeMillis() + LOAD_TIMEOUT_MS
        while (SystemClock.uptimeMillis() < deadline) {
            val state = viewModel.uiState.value
            if (!state.isLoading) return state
            Thread.sleep(POLL_INTERVAL_MS)
        }
        throw AssertionError("PlayerViewModel 加载超时：${viewModel.uiState.value}")
    }

    private fun <T> onMain(block: () -> T): T {
        val result = AtomicReference<T>()
        val failure = AtomicReference<Throwable?>()
        instrumentation.runOnMainSync {
            try {
                result.set(block())
            } catch (throwable: Throwable) {
                failure.set(throwable)
            }
        }
        failure.get()?.let { throw it }
        @Suppress("UNCHECKED_CAST")
        return result.get() as T
    }

    private companion object {
        const val LOAD_TIMEOUT_MS: Long = 3_000L
        const val POLL_INTERVAL_MS: Long = 20L
    }
}
