/*
[INPUT]: 依赖 android.database.sqlite.SQLiteDatabase、androidx.room.Room、androidx.test.core.app.ApplicationProvider；依赖 data（MediaLibraryDatabase、MIGRATION_1_2/2_3/3_4/4_5/5_6、MediaItemDao、MediaResumeStateDao）与 domain.MediaType
[OUTPUT]: 导出 MigrationInstrumentedTest（v1 数据库经 1→6 全链迁移保留数据、默认标记并回填移除恢复账本；v5 数据库经 5→6 迁移创建 index_last_played_at、index_is_favorite 与 index_is_hidden 并保留行）
[POS]: androidTest 数据层的 Room 迁移链路测试。手工构造 v1 与 v5 表结构与媒体数据，打开 Room v6 触发迁移并验证索引名称、索引列与预期 schema 一致。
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
import org.junit.Assert.assertTrue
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

    private fun createVersionFiveDatabase() {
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
                "`isFavorite` INTEGER NOT NULL DEFAULT 0, `isHidden` INTEGER NOT NULL DEFAULT 0, " +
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
            "CREATE TABLE IF NOT EXISTS `tags` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",
        )
        sqlite.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name` ON `tags` (`name`)",
        )
        sqlite.execSQL(
            "CREATE TABLE IF NOT EXISTS `media_tags` (" +
                "`mediaId` INTEGER NOT NULL, `tagId` INTEGER NOT NULL, " +
                "PRIMARY KEY(`mediaId`, `tagId`), " +
                "FOREIGN KEY(`mediaId`) REFERENCES `media_items`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        sqlite.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_media_tags_tagId` " +
                "ON `media_tags` (`tagId`)",
        )
        sqlite.execSQL(
            "CREATE TABLE IF NOT EXISTS `media_resume_states` (" +
                "`pathKey` TEXT NOT NULL, `positionMs` INTEGER NOT NULL, " +
                "`lastPlayedAt` INTEGER, `isFavorite` INTEGER NOT NULL, " +
                "`isHidden` INTEGER NOT NULL, `tagNames` TEXT NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`pathKey`))",
        )
        sqlite.execSQL(
            "INSERT INTO imported_folders (id, name, sourcePath, importedAt) " +
                "VALUES (1, '测试文件夹', 'Movies/Test', 100)",
        )
        sqlite.execSQL(
            "INSERT INTO media_items (id, folderId, uri, title, fileName, mediaType, durationMs, " +
                "sizeBytes, relativePath, parentPath, addedAt, positionMs, lastPlayedAt, " +
                "isFavorite, isHidden) " +
                "VALUES (1, 1, 'content://test/1', '老视频', '老视频.mp4', 'VIDEO', 60000, 1024, " +
                "'老视频.mp4', '', 100, 1200, 200, 1, 0)",
        )
        sqlite.execSQL(
            "INSERT INTO media_resume_states (pathKey, positionMs, lastPlayedAt, isFavorite, " +
                "isHidden, tagNames, updatedAt) " +
                "VALUES ('Movies/Test/老视频.mp4', 1200, 200, 1, 0, '', 200)",
        )
        sqlite.version = 5
        sqlite.close()
    }

    private fun indexNames(database: MediaLibraryDatabase, tableName: String): Set<String> {
        val names = mutableSetOf<String>()
        database.openHelper.readableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = ?",
            arrayOf(tableName),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                names += cursor.getString(0)
            }
        }
        return names
    }

    private fun indexColumns(database: MediaLibraryDatabase, indexName: String): List<String> {
        val columns = mutableListOf<String>()
        database.openHelper.readableDatabase.query("PRAGMA index_info(`$indexName`)").use { cursor ->
            val nameColumn = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) {
                columns += cursor.getString(nameColumn)
            }
        }
        return columns
    }

    @Test
    fun migrating_from_v1_to_v6_preserves_rows_defaults_new_flags_and_backfills_resume_state() = runBlocking {
        createVersionOneDatabase()
        val opened = Room.databaseBuilder(context, MediaLibraryDatabase::class.java, databaseName)
            .addMigrations(
                MediaLibraryDatabase.MIGRATION_1_2,
                MediaLibraryDatabase.MIGRATION_2_3,
                MediaLibraryDatabase.MIGRATION_3_4,
                MediaLibraryDatabase.MIGRATION_4_5,
                MediaLibraryDatabase.MIGRATION_5_6,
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
        val indices = indexNames(opened, "media_items")
        assertTrue(indices.contains("index_last_played_at"))
        assertTrue(indices.contains("index_is_favorite"))
        assertTrue(indices.contains("index_is_hidden"))
    }

    @Test
    fun migrating_from_v5_to_v6_creates_media_item_indices_and_preserves_rows() = runBlocking {
        createVersionFiveDatabase()
        val opened = Room.databaseBuilder(context, MediaLibraryDatabase::class.java, databaseName)
            .addMigrations(MediaLibraryDatabase.MIGRATION_5_6)
            .allowMainThreadQueries()
            .build()
        database = opened
        val item = opened.mediaItemDao().getById(1L)
        assertEquals("老视频", item?.title)
        assertEquals(1200L, item?.positionMs)
        assertEquals(200L, item?.lastPlayedAt)
        assertTrue(item?.isFavorite ?: false)
        assertFalse(item?.isHidden ?: true)
        val indices = indexNames(opened, "media_items")
        assertTrue(indices.contains("index_last_played_at"))
        assertTrue(indices.contains("index_is_favorite"))
        assertTrue(indices.contains("index_is_hidden"))
        assertEquals(listOf("lastPlayedAt"), indexColumns(opened, "index_last_played_at"))
        assertEquals(listOf("isFavorite"), indexColumns(opened, "index_is_favorite"))
        assertEquals(listOf("isHidden"), indexColumns(opened, "index_is_hidden"))
    }
}
