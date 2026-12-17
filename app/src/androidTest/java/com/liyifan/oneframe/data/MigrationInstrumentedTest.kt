/*
[INPUT]: 依赖 android.database.sqlite.SQLiteDatabase、androidx.room.Room、androidx.test.core.app.ApplicationProvider；依赖 data（MediaLibraryDatabase、MIGRATION_1_2/2_3/3_4/4_5、MediaItemDao、MediaResumeStateDao）与 domain.MediaType
[OUTPUT]: 导出 MigrationInstrumentedTest（v1 数据库经 1→2→3→4→5 全链迁移保留数据、默认标记并回填移除恢复账本）
[POS]: androidTest 数据层的 Room 迁移链路测试。手工构造 v1 表结构与一行媒体数据，打开 Room v5 触发器验证迁移 SQL 与预期 schema 一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

class MigrationInstrumentedTest {
    private val databaseName = "oneframe-migration-test.db"
    private lateinit var context: Context
    private var database: MediaLibraryDatabase? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
    }

    @After
    fun tearDown() {
        database?.close()
        context.deleteDatabase(databaseName)
    }

    private fun createVersionOneDatabase() {
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()
        val sqlite = SQLiteDatabase.openOrCreateDatabase(file, null)
        sqlite.execSQL(
            "CREATE TABLE IF NOT EXISTS `imported_folders` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `sourcePath` TEXT NOT NULL, `importedAt` INTEGER NOT NULL)",
        )
        sqlite.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_imported_folders_sourcePath` " +
                "ON `imported_folders` (`sourcePath`)",
        )
        sqlite.execSQL(
            "CREATE TABLE IF NOT EXISTS `media_items` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`folderId` INTEGER NOT NULL, `uri` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                "`fileName` TEXT NOT NULL, `mediaType` TEXT NOT NULL, " +
                "`durationMs` INTEGER NOT NULL, `sizeBytes` INTEGER NOT NULL, " +
                "`relativePath` TEXT NOT NULL, `parentPath` TEXT NOT NULL, " +
                "`addedAt` INTEGER NOT NULL, `positionMs` INTEGER NOT NULL, `lastPlayedAt` INTEGER, " +
                "FOREIGN KEY(`folderId`) REFERENCES `imported_folders`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        sqlite.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_media_items_uri` ON `media_items` (`uri`)",
        )
        sqlite.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_media_items_folderId_parentPath` " +
                "ON `media_items` (`folderId`, `parentPath`)",
        )
        sqlite.execSQL(
            "INSERT INTO imported_folders (id, name, sourcePath, importedAt) " +
                "VALUES (1, '测试文件夹', 'Movies/Test', 100)",
        )
        sqlite.execSQL(
            "INSERT INTO media_items (id, folderId, uri, title, fileName, mediaType, durationMs, " +
                "sizeBytes, relativePath, parentPath, addedAt, positionMs, lastPlayedAt) " +
                "VALUES (1, 1, 'content://test/1', '老视频', '老视频.mp4', 'VIDEO', 60000, 1024, " +
                "'老视频.mp4', '', 100, 1200, 200)",
        )
        sqlite.version = 1
        sqlite.close()
    }

    @Test
    fun migrating_from_v1_to_v5_preserves_rows_defaults_new_flags_and_backfills_resume_state() = runBlocking {
        createVersionOneDatabase()
        val opened = Room.databaseBuilder(context, MediaLibraryDatabase::class.java, databaseName)
            .addMigrations(
                MediaLibraryDatabase.MIGRATION_1_2,
                MediaLibraryDatabase.MIGRATION_2_3,
                MediaLibraryDatabase.MIGRATION_3_4,
                MediaLibraryDatabase.MIGRATION_4_5,
            )
            .allowMainThreadQueries()
            .build()
        database = opened
        val item = opened.mediaItemDao().getById(1L)
        assertEquals("老视频", item?.title)
        assertEquals(1200L, item?.positionMs)
        assertEquals(200L, item?.lastPlayedAt)
        assertFalse(item?.isFavorite ?: true)
        assertFalse(item?.isHidden ?: true)
        assertEquals(1, opened.importedFolderDao().getById(1L)?.let { 1 } ?: 0)
        val resume = opened.mediaResumeStateDao().getByPathKey("Movies/Test/老视频.mp4")
        assertEquals(1200L, resume?.positionMs)
        assertEquals(200L, resume?.lastPlayedAt)
        assertFalse(resume?.isFavorite ?: true)
        assertFalse(resume?.isHidden ?: true)
    }
}
