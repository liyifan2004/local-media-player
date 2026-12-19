/*
[INPUT]: 依赖 JUnit 4 与 java.io.File；读取 app/schemas 导出的 7.json、8.json、9.json、MediaItemEntity.kt、MediaItemDao.kt 与 MediaLibraryDatabase.kt
[OUTPUT]: 导出 MediaLibrarySchemaGateTest（校验 schema 9 导出版本与 identityHash 闭环、四个 media_items 索引（含复合搜索排序索引 index_media_items_isHidden_addedAt_id）与无 FTS；校验 schema 8 历史基线含三个索引无 FTS；校验 schema 7 历史基线仍保留 FTS4 配置；校验数据库 version 9、MIGRATION_8_9 新建复合索引、MIGRATION_7_8 删除触发器与虚拟表、MIGRATION_6_7 历史保留以及 FTS 实体与查询已移除）
[POS]: test/data 的纯 JVM 迁移与索引门禁。守护 media_items 索引与 FTS 撤回在实体、迁移与导出 schema 三处一致，防止 Room 版本、索引或历史基线漂移。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MediaLibrarySchemaGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile

    private fun resolveAppDir(): File {
        val candidates = buildList {
            add(File(workingDir, "schemas"))
            add(File(workingDir, "app/schemas"))
            var cursor: File? = workingDir
            while (cursor != null) {
                add(File(cursor, "schemas"))
                add(File(cursor, "app/schemas"))
                cursor = cursor.parentFile
            }
        }.distinct()
        val schemaDir = candidates.firstOrNull { it.isDirectory } ?: throw AssertionError(
            "找不到 Room schema 目录。当前工作目录：${workingDir.absolutePath}",
        )
        return schemaDir.parentFile ?: throw AssertionError("无法解析 app 目录：${schemaDir.absolutePath}")
    }

    private val appDir: File get() = resolveAppDir()

    private val schemaDir: File
        get() = File(appDir, "schemas/com.liyifan.oneframe.data.MediaLibraryDatabase")

    private val schemaSeven: String
        get() = File(schemaDir, "7.json").readText()

    private val schemaEight: String
        get() = File(schemaDir, "8.json").readText()

    private val schemaNine: String
        get() = File(schemaDir, "9.json").readText()

    private val entitySource: String
        get() = File(appDir, "src/main/java/com/liyifan/oneframe/data/MediaItemEntity.kt").readText()

    private val daoSource: String
        get() = File(appDir, "src/main/java/com/liyifan/oneframe/data/MediaItemDao.kt").readText()

    private val databaseSource: String
        get() = File(appDir, "src/main/java/com/liyifan/oneframe/data/MediaLibraryDatabase.kt").readText()

    private data class IndexExpectation(val name: String, val column: String)

    private val expectedIndices = listOf(
        IndexExpectation("index_last_played_at", "lastPlayedAt"),
        IndexExpectation("index_is_favorite", "isFavorite"),
        IndexExpectation("index_is_hidden", "isHidden"),
    )

    private val searchOrderIndex = IndexExpectation(
        "index_media_items_isHidden_addedAt_id",
        "isHidden`, `addedAt`, `id",
    )

    private val expectedFtsTriggers = listOf(
        "room_fts_content_sync_media_items_fts_BEFORE_UPDATE",
        "room_fts_content_sync_media_items_fts_BEFORE_DELETE",
        "room_fts_content_sync_media_items_fts_AFTER_UPDATE",
        "room_fts_content_sync_media_items_fts_AFTER_INSERT",
    )

    private fun assertIdentityHashClosed(schema: String, label: String) {
        val identityHash = Regex("\"identityHash\": \"([0-9a-f]{32})\"")
            .find(schema)?.groupValues?.get(1)
        assertNotNull("$label 缺少 identityHash", identityHash)
        assertTrue(
            "$label 的 room_master_table 未写入 identityHash",
            schema.contains(
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) " +
                    "VALUES(42, '$identityHash')",
            ),
        )
    }

    @Test
    fun schema_v9_exports_version_identity_hash_search_order_index_and_no_fts() {
        assertTrue("缺少历史 schema 6.json", File(schemaDir, "6.json").exists())
        assertTrue("缺少历史 schema 7.json", File(schemaDir, "7.json").exists())
        assertTrue("缺少历史 schema 8.json", File(schemaDir, "8.json").exists())
        val schema = schemaNine
        assertTrue("schema 9 版本不是 9", schema.contains("\"version\": 9"))
        assertIdentityHashClosed(schema, "schema 9")
        (expectedIndices + searchOrderIndex).forEach { expected ->
            assertTrue(
                "schema 9 缺少索引 ${expected.name}",
                schema.contains("\"name\": \"${expected.name}\""),
            )
            val createSql = "CREATE INDEX IF NOT EXISTS `${expected.name}` " +
                "ON `\${TABLE_NAME}` (`${expected.column}`)"
            assertTrue("schema 9 缺少 ${expected.name} 的建索引 SQL", schema.contains(createSql))
        }
        assertTrue(
            "schema 9 的复合索引列顺序应为 isHidden、addedAt、id",
            schema.contains(
                "\"columnNames\": [\n              \"isHidden\",\n              \"addedAt\",\n              \"id\"\n            ]",
            ),
        )
        assertFalse(
            "schema 9 不应包含 media_items_fts 虚拟表",
            schema.contains("media_items_fts"),
        )
        assertFalse(
            "schema 9 不应包含 FTS4 配置",
            schema.contains("\"ftsVersion\"") || schema.contains("\"contentTable\""),
        )
        expectedFtsTriggers.forEach { triggerName ->
            assertFalse("schema 9 不应包含同步触发器 $triggerName", schema.contains(triggerName))
        }
    }

    @Test
    fun schema_v8_remains_as_historical_baseline_without_fts() {
        val schema = schemaEight
        assertTrue("schema 8 版本不是 8", schema.contains("\"version\": 8"))
        assertIdentityHashClosed(schema, "schema 8")
        expectedIndices.forEach { expected ->
            assertTrue(
                "schema 8 缺少索引 ${expected.name}",
                schema.contains("\"name\": \"${expected.name}\""),
            )
            val createSql = "CREATE INDEX IF NOT EXISTS `${expected.name}` " +
                "ON `\${TABLE_NAME}` (`${expected.column}`)"
            assertTrue("schema 8 缺少 ${expected.name} 的建索引 SQL", schema.contains(createSql))
        }
        assertFalse(
            "schema 8 不应包含 media_items_fts 虚拟表",
            schema.contains("media_items_fts"),
        )
        assertFalse(
            "schema 8 不应包含 FTS4 配置",
            schema.contains("\"ftsVersion\"") || schema.contains("\"contentTable\""),
        )
        expectedFtsTriggers.forEach { triggerName ->
            assertFalse("schema 8 不应包含同步触发器 $triggerName", schema.contains(triggerName))
        }
    }

    @Test
    fun schema_v7_remains_as_historical_baseline_with_fts() {
        val schema = schemaSeven
        assertTrue("schema 7 版本不是 7", schema.contains("\"version\": 7"))
        assertIdentityHashClosed(schema, "schema 7")
        assertTrue(
            "schema 7 历史基线缺少 media_items_fts 虚拟表",
            schema.contains("\"tableName\": \"media_items_fts\""),
        )
        assertTrue(
            "schema 7 历史基线缺少 FTS4 建表 SQL",
            schema.contains(
                "CREATE VIRTUAL TABLE IF NOT EXISTS `\${TABLE_NAME}` USING FTS4(" +
                    "`title` TEXT NOT NULL, `fileName` TEXT NOT NULL, " +
                    "tokenize=unicode61, content=`media_items`)",
            ),
        )
        assertTrue(schema.contains("\"ftsVersion\": \"FTS4\""))
        expectedFtsTriggers.forEach { triggerName ->
            assertTrue("schema 7 历史基线缺少同步触发器 $triggerName", schema.contains(triggerName))
        }
    }

    @Test
    fun database_declares_version_9_and_migration_8_9_adds_search_order_index() {
        val entity = entitySource
        expectedIndices.forEach { expected ->
            assertTrue(
                "MediaItemEntity 缺少索引 ${expected.name}",
                entity.contains(
                    "Index(value = [\"${expected.column}\"], name = \"${expected.name}\")",
                ),
            )
        }
        assertTrue(
            "MediaItemEntity 缺少默认命名复合索引 (isHidden, addedAt, id)",
            entity.contains("Index(value = [\"isHidden\", \"addedAt\", \"id\"])"),
        )
        assertFalse(
            "MediaItemFtsEntity.kt 应已删除",
            File(appDir, "src/main/java/com/liyifan/oneframe/data/MediaItemFtsEntity.kt").exists(),
        )
        val dao = daoSource
        assertTrue("MediaItemDao 缺少单次多模式查询 searchByPatterns", dao.contains("searchByPatterns("))
        assertTrue("MediaItemDao 缺少只投影 id 的搜索查询 searchIdsByPatterns", dao.contains("searchIdsByPatterns("))
        assertFalse("MediaItemDao 不应残留 searchIdsByFts", dao.contains("searchIdsByFts"))
        assertFalse("MediaItemDao 不应再查询 media_items_fts", dao.contains("media_items_fts"))

        val database = databaseSource
        assertTrue("数据库版本未升到 9", database.contains("version = 9"))
        assertFalse(
            "MediaLibraryDatabase 不应再注册 MediaItemFtsEntity",
            database.contains("MediaItemFtsEntity"),
        )
        assertTrue("缺少 MIGRATION_7_8", database.contains("MIGRATION_7_8"))
        assertTrue("缺少 MIGRATION_8_9", database.contains("MIGRATION_8_9"))
        assertTrue(
            "addMigrations 未注册 MIGRATION_7_8",
            Regex("addMigrations\\([\\s\\S]*MIGRATION_7_8[\\s\\S]*\\)").containsMatchIn(database),
        )
        assertTrue(
            "addMigrations 未注册 MIGRATION_8_9",
            Regex("addMigrations\\([\\s\\S]*MIGRATION_8_9[\\s\\S]*\\)").containsMatchIn(database),
        )
        assertTrue(
            "MIGRATION_8_9 缺少复合搜索排序索引建索引语句",
            database.contains("CREATE INDEX IF NOT EXISTS `index_media_items_isHidden_addedAt_id`"),
        )
        assertTrue(
            "MIGRATION_8_9 复合索引未指向 (isHidden, addedAt, id)",
            database.contains("ON `media_items` (`isHidden`, `addedAt`, `id`)"),
        )
        expectedIndices.forEach { expected ->
            assertTrue(
                "MIGRATION_5_6 缺少 ${expected.name} 建索引语句",
                database.contains("CREATE INDEX IF NOT EXISTS `${expected.name}`"),
            )
            assertTrue(
                "MIGRATION_5_6 的 ${expected.name} 未指向 ${expected.column}",
                database.contains("ON `media_items` (`${expected.column}`)"),
            )
        }
        assertTrue(
            "MIGRATION_6_7 历史建 FTS 表语句应保留",
            database.contains("`media_items_fts` USING FTS4("),
        )
        assertTrue(
            "MIGRATION_7_8 缺少删除 media_items_fts 虚拟表语句",
            database.contains("DROP TABLE IF EXISTS `media_items_fts`"),
        )
        expectedFtsTriggers.forEach { triggerName ->
            assertTrue(
                "MIGRATION_7_8 缺少删除触发器 $triggerName 的语句",
                database.contains("DROP TRIGGER IF EXISTS `$triggerName`"),
            )
        }
    }
}
