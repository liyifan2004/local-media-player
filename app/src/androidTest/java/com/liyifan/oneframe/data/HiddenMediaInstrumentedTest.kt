/*
[INPUT]: 依赖 JUnit 4、androidx.test 与 Room.inMemoryDatabaseBuilder；依赖 data（ImportedFolderEntity、MediaItemEntity、MediaLibraryDatabase、MediaRepository）与 domain.MediaType
[OUTPUT]: 导出 HiddenMediaInstrumentedTest（隐藏条目从目录/收藏/历史/搜索/全库列表排除，仅出现在 observeHiddenItems，取消隐藏后恢复可见）
[POS]: androidTest 数据层的隐藏媒体链路测试。使用内存 Room 库验证 DAO 查询与 MediaRepository 观察流过滤语义，不触碰本机数据库。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.liyifan.oneframe.domain.MediaType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HiddenMediaInstrumentedTest {
    private lateinit var database: MediaLibraryDatabase
    private lateinit var repository: MediaRepository
    private var folderId: Long = 0L

    @Before
    fun setUp() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            database = Room.inMemoryDatabaseBuilder(context, MediaLibraryDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            repository = MediaRepository(
                folderDao = database.importedFolderDao(),
                mediaItemDao = database.mediaItemDao(),
                externalScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
            )
            folderId = database.importedFolderDao().insert(
                ImportedFolderEntity(name = "测试", sourcePath = "Movies/Test", importedAt = 1L),
            )
            database.mediaItemDao().insertAll(
                listOf(
                    media(uri = "content://test/visible", title = "可见视频", isFavorite = true, lastPlayedAt = 10L),
                    media(uri = "content://test/hidden", title = "隐藏视频", isFavorite = true, lastPlayedAt = 20L, isHidden = true),
                ),
            )
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun media(
        uri: String,
        title: String,
        isFavorite: Boolean = false,
        lastPlayedAt: Long? = null,
        isHidden: Boolean = false,
    ) = MediaItemEntity(
        folderId = folderId,
        uri = uri,
        title = title,
        fileName = "$title.mp4",
        mediaType = MediaType.VIDEO,
        durationMs = 60_000L,
        sizeBytes = 1024L,
        relativePath = "$title.mp4",
        parentPath = "",
        addedAt = 1L,
        lastPlayedAt = lastPlayedAt,
        isFavorite = isFavorite,
        isHidden = isHidden,
    )

    @Test
    fun hidden_item_is_excluded_from_regular_observers_and_search() = runBlocking {
        val all = repository.observeAllItems().first()
        assertEquals(listOf("可见视频"), all.map { it.title })
        assertEquals(listOf("可见视频"), repository.observeItemsByFolder(folderId).first().map { it.title })
        assertEquals(listOf("可见视频"), repository.observeFavorites().first().map { it.title })
        assertEquals(listOf("可见视频"), repository.observeHistory().first().map { it.title })
        assertEquals(listOf("可见视频"), repository.searchItems("视频").map { it.title })
        assertEquals(listOf("隐藏视频"), repository.observeHiddenItems().first().map { it.title })
    }

    @Test
    fun unhide_batch_restores_visibility() = runBlocking {
        val hidden = repository.observeHiddenItems().first().single()
        assertEquals(1, repository.setHiddenBatch(listOf(hidden.id), hidden = false))
        assertTrue(repository.observeHiddenItems().first().isEmpty())
        assertEquals(
            setOf("可见视频", "隐藏视频"),
            repository.observeAllItems().first().map { it.title }.toSet(),
        )
    }
}
