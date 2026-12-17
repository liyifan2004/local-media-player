/*
[INPUT]: 依赖 JUnit 4、kotlinx-coroutines-test、同包 TagsViewModel/TagsError/TagsMessage、data.MediaRepository/TagEntity/MediaTagCrossRef 与 testing 的 MainDispatcherRule/Fake 存储
[OUTPUT]: 导出 TagsViewModelTest（标签观察与搜索过滤、创建校验/成功/重名/异常、busy 防重复提交、重命名与删除消息、合并成功与校验失败）
[POS]: ui/tags ViewModel 的 JVM 单元测试，使用内存 Fake DAO 驱动真实 MediaRepository 与 viewModelScope 状态机，不依赖 Android 或网络。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.tags

import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.MediaTagCrossRef
import com.liyifan.oneframe.data.TagEntity
import com.liyifan.oneframe.testing.FakeImportedFolderDao
import com.liyifan.oneframe.testing.FakeMediaItemDao
import com.liyifan.oneframe.testing.FakeTagDao
import com.liyifan.oneframe.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TagsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun createRepository(tagDao: FakeTagDao, scope: kotlinx.coroutines.CoroutineScope): MediaRepository {
        val mediaDao = FakeMediaItemDao()
        return MediaRepository(
            folderDao = FakeImportedFolderDao(mediaDao = mediaDao),
            mediaItemDao = mediaDao,
            externalScope = scope,
            tagDao = tagDao,
        )
    }

    @Test
    fun observes_sorted_tags_and_filters_by_search_query() = runTest(mainDispatcherRule.testDispatcher) {
        val tagDao = FakeTagDao(
            initialTags = listOf(
                TagEntity(id = 1L, name = "beta", createdAt = 1L),
                TagEntity(id = 2L, name = "Alpha", createdAt = 2L),
            ),
            initialRefs = listOf(MediaTagCrossRef(mediaId = 10L, tagId = 2L)),
        )
        val viewModel = TagsViewModel(createRepository(tagDao, backgroundScope))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        assertEquals(listOf("Alpha", "beta"), viewModel.uiState.value.tags.map { it.name })
        assertEquals(1, viewModel.uiState.value.tags.first().mediaCount)

        viewModel.setSearchQuery("AL")
        advanceUntilIdle()
        assertEquals(listOf("Alpha"), viewModel.uiState.value.visibleTags.map { it.name })
        assertTrue(viewModel.uiState.value.isSearchActive)

        viewModel.clearSearch()
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.visibleTags.size)
        assertFalse(viewModel.uiState.value.isSearchActive)
    }

    @Test
    fun create_tag_validates_blocks_reentrancy_and_reports_duplicate() = runTest(mainDispatcherRule.testDispatcher) {
        val tagDao = FakeTagDao()
        val viewModel = TagsViewModel(createRepository(tagDao, backgroundScope))
        val results = mutableListOf<TagsError?>()

        viewModel.createTag("   ") { results += it }
        assertEquals(listOf(TagsError.NAME_EMPTY), results)
        assertFalse(viewModel.busy.value)

        viewModel.createTag("新标签") { results += it }
        assertTrue(viewModel.busy.value)
        viewModel.createTag("另一个") { results += it }
        advanceUntilIdle()

        assertEquals(2, results.size)
        assertNull(results[1])
        assertFalse(viewModel.busy.value)
        assertEquals(listOf("新标签"), tagDao.currentTags().map { it.name })

        viewModel.createTag("新标签") { results += it }
        advanceUntilIdle()
        assertEquals(TagsError.DUPLICATE_NAME, results.last())
    }

    @Test
    fun create_tag_exception_maps_to_create_failed_and_releases_busy() = runTest(mainDispatcherRule.testDispatcher) {
        val tagDao = FakeTagDao().apply { insertFailure = IllegalStateException("db closed") }
        val viewModel = TagsViewModel(createRepository(tagDao, backgroundScope))
        var result: TagsError? = null

        viewModel.createTag("新标签") { result = it }
        advanceUntilIdle()

        assertEquals(TagsError.CREATE_FAILED, result)
        assertFalse(viewModel.busy.value)
    }

    @Test
    fun rename_tag_sets_not_found_message_and_releases_busy() = runTest(mainDispatcherRule.testDispatcher) {
        val tagDao = FakeTagDao(initialTags = listOf(TagEntity(id = 1L, name = "Alpha", createdAt = 1L)))
        val viewModel = TagsViewModel(createRepository(tagDao, backgroundScope))
        var result: TagsError? = null

        viewModel.renameTag(tagId = 999L, rawName = "Beta") { result = it }
        advanceUntilIdle()

        assertEquals(TagsError.NOT_FOUND, result)
        assertEquals(TagsMessage.Error(TagsError.NOT_FOUND), viewModel.message.value)
        assertFalse(viewModel.busy.value)
        viewModel.consumeMessage()
        assertNull(viewModel.message.value)
    }

    @Test
    fun delete_tag_emits_deleted_or_delete_failed_message() = runTest(mainDispatcherRule.testDispatcher) {
        val tagDao = FakeTagDao(initialTags = listOf(TagEntity(id = 1L, name = "Alpha", createdAt = 1L)))
        val viewModel = TagsViewModel(createRepository(tagDao, backgroundScope))

        viewModel.deleteTag(1L)
        advanceUntilIdle()
        assertEquals(TagsMessage.Deleted, viewModel.message.value)
        assertFalse(viewModel.busy.value)
        viewModel.consumeMessage()

        tagDao.deleteFailure = IllegalStateException("io")
        viewModel.deleteTag(1L)
        advanceUntilIdle()
        assertEquals(TagsMessage.DeleteFailed, viewModel.message.value)
        assertFalse(viewModel.busy.value)
    }

    @Test
    fun merge_tags_reports_validation_and_success_message() = runTest(mainDispatcherRule.testDispatcher) {
        val tagDao = FakeTagDao(
            initialTags = listOf(
                TagEntity(id = 1L, name = "Alpha", createdAt = 1L),
                TagEntity(id = 2L, name = "Beta", createdAt = 2L),
            ),
            initialRefs = listOf(MediaTagCrossRef(mediaId = 10L, tagId = 1L)),
        )
        val viewModel = TagsViewModel(createRepository(tagDao, backgroundScope))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.tags.collect {}
        }
        advanceUntilIdle()

        var validationError: TagsError? = null
        viewModel.mergeTags(sourceId = 1L, targetId = 1L, targetName = "Alpha") { validationError = it }
        assertEquals(TagsError.MERGE_SAME_TAG, validationError)

        var missingError: TagsError? = null
        viewModel.mergeTags(sourceId = 99L, targetId = 2L, targetName = "Beta") { missingError = it }
        assertEquals(TagsError.MERGE_SOURCE_MISSING, missingError)

        var mergeError: TagsError? = TagsError.MERGE_FAILED
        viewModel.mergeTags(sourceId = 1L, targetId = 2L, targetName = "Beta") { mergeError = it }
        advanceUntilIdle()
        assertNull(mergeError)
        assertEquals(TagsMessage.Merged("Beta"), viewModel.message.value)
        assertEquals(listOf("Beta"), tagDao.currentTags().map { it.name })
        assertFalse(viewModel.busy.value)
    }
}
