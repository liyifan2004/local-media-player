/*
[INPUT]: 依赖 JUnit 4、java.io.File、kotlinx.coroutines（runBlocking/withTimeout/flow.first、Unconfined 调度器）、同包 HomeViewModel/HomeUiState/HomeMessage/HomeUndoAction、data.MediaRepository/ImportedFolderEntity/TagEntity/MediaTagCrossRef/SubtitleAssociationAccess/LyricsAssociationAccess、domain.MediaType/SubtitleAssociation、util.AppLog/AppLogWriter、R.string 与 testing 的 MainDispatcherRule/Fake 存储
[OUTPUT]: 导出 HomeViewModelTest（首页聚合统计与继续观看卡片、文件夹重命名成功消息与失败仅回调、删除文件夹清理与按 folderId 定向撤销恢复快照及冲突失败提示、删除对话框与撤销文案中英资源、清空最近播放、重扫分类权限缺失提示）
[POS]: ui/home ViewModel 的 JVM 单元测试，使用内存 Fake DAO 与外挂关联存储验证首页派生状态（经 Dispatchers.Default 计算后等待 Ready）与文件夹写操作消息状态机；重命名失败只回调弹窗、不写入全局 Snackbar 消息；文件夹移除后按 undoFolderId 定向撤销恢复目录、条目、进度/收藏、标签与字幕/歌词关联，连续移除多个文件夹时互不覆盖，路径冲突时记录 AppLog 并提示撤销失败。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.LyricsAssociationAccess
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.MediaStoreScanResult
import com.liyifan.oneframe.data.MediaTagCrossRef
import com.liyifan.oneframe.data.SubtitleAssociationAccess
import com.liyifan.oneframe.data.TagEntity
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.SubtitleAssociation
import com.liyifan.oneframe.testing.FakeImportedFolderDao
import com.liyifan.oneframe.testing.FakeMediaItemDao
import com.liyifan.oneframe.testing.FakeTagDao
import com.liyifan.oneframe.testing.MainDispatcherRule
import com.liyifan.oneframe.testing.makeMediaItem
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.util.AppLogWriter
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private class FakeSubtitleStore(
        initial: Map<String, SubtitleAssociation> = emptyMap(),
    ) : SubtitleAssociationAccess {
        val associations: MutableMap<String, SubtitleAssociation> = initial.toMutableMap()

        override fun get(mediaUri: String): SubtitleAssociation? = associations[mediaUri]

        override fun put(mediaUri: String, association: SubtitleAssociation): Boolean {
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

        override fun get(mediaUri: String): String? = associations[mediaUri]

        override fun put(mediaUri: String, lyricsUri: String): Boolean {
            associations[mediaUri] = lyricsUri
            return true
        }

        override fun removeAll(mediaUris: Collection<String>) {
            mediaUris.forEach { uri -> associations.remove(uri) }
        }
    }

    private data class Fixture(
        val viewModel: HomeViewModel,
        val folderDao: FakeImportedFolderDao,
        val mediaDao: FakeMediaItemDao,
        val repository: MediaRepository,
        val tagDao: FakeTagDao,
        val subtitleStore: FakeSubtitleStore,
        val lyricsStore: FakeLyricsStore,
    )

    private fun createFixture(
        hasMediaTypeAccess: (MediaType) -> Boolean = { true },
        scanMediaStore: (suspend () -> MediaStoreScanResult)? = null,
        tagDao: FakeTagDao = FakeTagDao(),
        subtitleStore: FakeSubtitleStore = FakeSubtitleStore(),
        lyricsStore: FakeLyricsStore = FakeLyricsStore(),
    ): Fixture {
        val mediaDao = FakeMediaItemDao(
            initial = listOf(
                makeMediaItem(
                    id = 1L,
                    folderId = 1L,
                    title = "Episode 1",
                    fileName = "ep1.mp4",
                    mediaType = MediaType.VIDEO,
                    relativePath = "ep1.mp4",
                    positionMs = 10_000L,
                    durationMs = 60_000L,
                    lastPlayedAt = 200L,
                    sizeBytes = 1_000L,
                ),
                makeMediaItem(
                    id = 2L,
                    folderId = 1L,
                    title = "Episode 2",
                    fileName = "ep2.mp4",
                    mediaType = MediaType.VIDEO,
                    relativePath = "ep2.mp4",
                    durationMs = 60_000L,
                    lastPlayedAt = 100L,
                    sizeBytes = 2_000L,
                ),
                makeMediaItem(
                    id = 3L,
                    folderId = 1L,
                    title = "Theme",
                    fileName = "theme.mp3",
                    mediaType = MediaType.AUDIO,
                    relativePath = "Music/theme.mp3",
                    parentPath = "Music",
                    sizeBytes = 500L,
                ),
                makeMediaItem(
                    id = 4L,
                    folderId = 1L,
                    title = "Favorite",
                    fileName = "fav.mp4",
                    mediaType = MediaType.VIDEO,
                    relativePath = "fav.mp4",
                    isFavorite = true,
                    sizeBytes = 1_500L,
                ),
            ),
        )
        val folderDao = FakeImportedFolderDao(
            initial = listOf(
                ImportedFolderEntity(id = 1L, name = "Show", sourcePath = "Show", importedAt = 1L),
            ),
            mediaDao = mediaDao,
        )
        val repository = MediaRepository(
            folderDao = folderDao,
            mediaItemDao = mediaDao,
            externalScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
            subtitleAssociationStore = subtitleStore,
            lyricsAssociationStore = lyricsStore,
            tagDao = tagDao,
            associationDispatcher = Dispatchers.Unconfined,
        )
        return Fixture(
            viewModel = HomeViewModel(
                repository = repository,
                hasMediaPermission = { true },
                hasMediaTypeAccess = hasMediaTypeAccess,
                scanMediaStore = scanMediaStore,
                computationDispatcher = Dispatchers.Unconfined,
                ioDispatcher = Dispatchers.Unconfined,
            ),
            folderDao = folderDao,
            mediaDao = mediaDao,
            repository = repository,
            tagDao = tagDao,
            subtitleStore = subtitleStore,
            lyricsStore = lyricsStore,
        )
    }

    @Test
    fun builds_ready_state_with_folder_counts_and_continue_card() = runBlocking {
        val fixture = createFixture()
        val ready = withTimeout(5_000L) {
            fixture.viewModel.uiState.first { it is HomeUiState.Ready }
        } as HomeUiState.Ready

        assertEquals(4, ready.totalMediaCount)
        val summary = ready.folders.single()
        assertEquals("Show", summary.folder.name)
        assertEquals(3, summary.videoCount)
        assertEquals(1, summary.audioCount)
        assertEquals(1, summary.subfolderCount)
        assertEquals(5_000L, summary.totalSizeBytes)
        assertEquals(3, summary.coverItems.size)
        assertEquals(listOf(1L, 2L), ready.recentlyPlayed.map { it.id })
        assertEquals(listOf(4L), ready.favorites.map { it.id })
        assertEquals(1L, ready.continueCard?.primaryItem?.id)
        assertTrue(ready.continueCard?.isResume == true)
    }

    @Test
    fun rename_folder_emits_success_or_validation_message() = runBlocking {
        val fixture = createFixture()
        val viewModel = fixture.viewModel

        var result: HomeMessage? = null
        var invocations = 0
        viewModel.renameFolder(1L, "  New Name  ") {
            invocations++
            result = it
        }
        assertEquals(1, invocations)
        assertNull(result)
        assertEquals("New Name", fixture.folderDao.currentFolders().single().name)
        assertEquals(R.string.home_rename_success_format, viewModel.rescanState.value.message?.resId)
        viewModel.consumeRescanMessage()
        assertNull(viewModel.rescanState.value.message)

        viewModel.renameFolder(1L, "   ") { result = it }
        assertEquals(R.string.folder_alias_error_empty, result?.resId)
        assertNull(viewModel.rescanState.value.message)
    }

    @Test
    fun rescan_reports_permission_required_when_existing_media_type_is_not_readable() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(
            hasMediaTypeAccess = { mediaType -> mediaType != MediaType.AUDIO },
            scanMediaStore = { error("permission check must run before scanning") },
        )
        fixture.viewModel.rescanFolder(1L)
        advanceUntilIdle()
        val state = fixture.viewModel.rescanState.value
        assertEquals(R.string.home_rescan_permission_required, state.message?.resId)
        assertEquals(true, state.message?.openSettingsAction)
        assertNull(state.scanningFolderId)
    }

    @Test
    fun rescan_reports_permission_required_when_scanner_skips_denied_media_type() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(
            scanMediaStore = {
                MediaStoreScanResult(
                    candidates = emptyList(),
                    deniedMediaTypes = setOf(MediaType.AUDIO),
                )
            },
        )
        fixture.viewModel.rescanFolder(1L)
        advanceUntilIdle()
        val state = fixture.viewModel.rescanState.value
        assertEquals(R.string.home_rescan_permission_required, state.message?.resId)
        assertEquals(true, state.message?.openSettingsAction)
        assertNull(state.scanningFolderId)
    }

    @Test
    fun rescan_permission_check_only_flags_denied_types_needed_by_folder() {
        assertEquals(
            true,
            rescanRequiresMissingPermission(
                existingMediaTypes = setOf(MediaType.AUDIO),
                deniedMediaTypes = setOf(MediaType.AUDIO),
            ),
        )
        assertEquals(
            true,
            rescanRequiresMissingPermission(
                existingMediaTypes = emptySet(),
                deniedMediaTypes = setOf(MediaType.VIDEO),
            ),
        )
        assertEquals(
            false,
            rescanRequiresMissingPermission(
                existingMediaTypes = setOf(MediaType.AUDIO),
                deniedMediaTypes = setOf(MediaType.VIDEO),
            ),
        )
        assertEquals(
            false,
            rescanRequiresMissingPermission(
                existingMediaTypes = setOf(MediaType.AUDIO),
                deniedMediaTypes = emptySet(),
            ),
        )
    }

    @Test
    fun delete_folder_and_clear_recently_played_update_storage() = runBlocking {
        val fixture = createFixture()
        val viewModel = fixture.viewModel

        viewModel.clearRecentlyPlayed()
        assertTrue(fixture.mediaDao.currentItems().all { it.lastPlayedAt == null })

        viewModel.deleteFolder(1L)
        assertTrue(fixture.folderDao.currentFolders().isEmpty())
        assertTrue(fixture.mediaDao.currentItems().isEmpty())
    }

    @Test
    fun delete_folder_is_undoable_and_undo_restores_snapshot_with_tags_and_associations() = runBlocking {
        val tagDao = FakeTagDao(
            initialTags = listOf(TagEntity(id = 1L, name = "Fav", createdAt = 1L)),
            initialRefs = listOf(MediaTagCrossRef(mediaId = 1L, tagId = 1L)),
        )
        val subtitle = SubtitleAssociation(
            uri = "content://subs/1.srt",
            mimeType = "application/x-subrip",
            language = "zh",
            label = "中文",
        )
        val fixture = createFixture(
            tagDao = tagDao,
            subtitleStore = FakeSubtitleStore(mapOf("content://media/1" to subtitle)),
            lyricsStore = FakeLyricsStore(mapOf("content://media/1" to "content://lyrics/1.lrc")),
        )
        fixture.mediaDao.setItems(
            fixture.mediaDao.currentItems().map { item ->
                if (item.id == 2L) item.copy(isHidden = true) else item
            },
        )
        val originalItems = fixture.mediaDao.currentItems()

        fixture.viewModel.deleteFolder(1L)

        assertTrue(fixture.folderDao.currentFolders().isEmpty())
        assertTrue(fixture.mediaDao.currentItems().isEmpty())
        assertTrue("移除文件夹需清理外挂字幕关联", fixture.subtitleStore.associations.isEmpty())
        assertTrue("移除文件夹需清理外挂歌词关联", fixture.lyricsStore.associations.isEmpty())
        val removedMessage = fixture.viewModel.rescanState.value.message
        assertEquals(R.string.home_delete_folder_success_format, removedMessage?.resId)
        assertEquals(listOf("Show"), removedMessage?.args)
        assertEquals(true, removedMessage?.undoable)
        assertEquals(HomeUndoAction.RESTORE_FOLDER, removedMessage?.undoAction)
        assertEquals(1L, removedMessage?.undoFolderId)

        // 模拟生产数据库对 media_tags 的级联删除，验证撤销会写回标签关联。
        tagDao.deleteCrossRefsByMedia(listOf(1L, 2L, 3L, 4L))
        fixture.viewModel.consumeRescanMessage()
        fixture.viewModel.undoRemovedFolder(1L)

        val restoredFolder = fixture.folderDao.currentFolders().single()
        assertEquals(1L, restoredFolder.id)
        assertEquals("Show", restoredFolder.name)
        assertEquals("Show", restoredFolder.sourcePath)
        val restoredItems = fixture.mediaDao.currentItems().associateBy { it.id }
        assertEquals(originalItems.associateBy { it.id }, restoredItems)
        assertEquals(10_000L, restoredItems.getValue(1L).positionMs)
        assertEquals(200L, restoredItems.getValue(1L).lastPlayedAt)
        assertTrue(restoredItems.getValue(4L).isFavorite)
        assertTrue(restoredItems.getValue(2L).isHidden)
        assertEquals(mapOf(1L to setOf(1L)), fixture.repository.tags.getTagIdsForMedia(listOf(1L)))
        assertEquals(subtitle, fixture.subtitleStore.associations["content://media/1"])
        assertEquals("content://lyrics/1.lrc", fixture.lyricsStore.associations["content://media/1"])
        val restoredMessage = fixture.viewModel.rescanState.value.message
        assertNotNull(restoredMessage)
        assertEquals(R.string.home_delete_folder_restore_success_format, restoredMessage?.resId)
        assertEquals(listOf("Show"), restoredMessage?.args)
        assertEquals(false, restoredMessage?.undoable)
    }

    @Test
    fun undo_removed_folder_reports_failure_and_logs_when_path_is_reoccupied() = runBlocking {
        val fixture = createFixture()
        fixture.viewModel.deleteFolder(1L)
        fixture.folderDao.insert(
            ImportedFolderEntity(name = "Other", sourcePath = "Show", importedAt = 2L),
        )
        fixture.viewModel.consumeRescanMessage()
        val logs = mutableListOf<String>()
        AppLog.installWriterForTest(
            AppLogWriter { _, tag, message, _ -> logs += "$tag:$message" },
        )
        try {
            fixture.viewModel.undoRemovedFolder(1L)
        } finally {
            AppLog.installWriterForTest(null)
        }

        assertEquals(
            R.string.home_delete_folder_restore_failed,
            fixture.viewModel.rescanState.value.message?.resId,
        )
        assertEquals(listOf("Other"), fixture.folderDao.currentFolders().map { it.name })
        assertTrue(fixture.mediaDao.currentItems().isEmpty())
        assertTrue(
            "撤销写库失败必须记录 AppLog",
            logs.any { line -> line.contains("MediaRepository") && line.contains("恢复已移除文件夹失败") },
        )
    }

    @Test
    fun removed_folder_undo_snapshots_are_keyed_by_folder_id() = runBlocking {
        val fixture = createFixture()
        val secondId = fixture.folderDao.insert(
            ImportedFolderEntity(name = "Second", sourcePath = "Second", importedAt = 2L),
        )

        fixture.viewModel.deleteFolder(1L)
        val firstMessage = fixture.viewModel.rescanState.value.message
        assertEquals(R.string.home_delete_folder_success_format, firstMessage?.resId)
        assertEquals(1L, firstMessage?.undoFolderId)
        fixture.viewModel.deleteFolder(secondId)
        val secondMessage = fixture.viewModel.rescanState.value.message
        assertEquals(R.string.home_delete_folder_success_format, secondMessage?.resId)
        assertEquals(secondId, secondMessage?.undoFolderId)
        assertTrue(fixture.folderDao.currentFolders().isEmpty())

        // 旧提示条（folderId=1）与新提示条（folderId=2）各自按 id 恢复对应文件夹，互不覆盖。
        fixture.viewModel.undoRemovedFolder(1L)
        assertEquals(listOf("Show"), fixture.folderDao.currentFolders().map { it.name })
        fixture.viewModel.consumeRescanMessage()
        fixture.viewModel.undoRemovedFolder(secondId)
        assertEquals(setOf("Show", "Second"), fixture.folderDao.currentFolders().map { it.name }.toSet())
        val restoredMessage = fixture.viewModel.rescanState.value.message
        assertEquals(R.string.home_delete_folder_restore_success_format, restoredMessage?.resId)
        assertNull(restoredMessage?.undoFolderId)
    }

    @Test
    fun delete_folder_dialog_and_restore_strings_exist_in_both_languages() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val resDir = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        ).first { File(it, "values").isDirectory && File(it, "values-en").isDirectory }
        val zh = File(resDir, "values/strings_home.xml").readText(Charsets.UTF_8)
        val en = File(resDir, "values-en/strings_home.xml").readText(Charsets.UTF_8)
        assertTrue(
            "中文移除确认文案需说明可在提示条中撤销",
            zh.contains("home_delete_folder_dialog_message") && zh.contains("可在提示条中撤销"),
        )
        assertTrue(
            "英文移除确认文案需说明可在提示条中撤销",
            en.contains("home_delete_folder_dialog_message") && en.contains("undo from the message bar"),
        )
        listOf("home_delete_folder_restore_success_format", "home_delete_folder_restore_success_generic", "home_delete_folder_restore_failed")
            .forEach { key ->
                assertTrue("中文缺少 $key", zh.contains("name=\"$key\""))
                assertTrue("英文缺少 $key", en.contains("name=\"$key\""))
            }
    }
}
