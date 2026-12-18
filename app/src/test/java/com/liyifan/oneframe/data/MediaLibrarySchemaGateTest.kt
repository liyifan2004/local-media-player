/*
[INPUT]: 依赖 JUnit 4 与 java.io.File；读取 app/schemas 导出的 7.json、MediaItemEntity.kt、MediaItemFtsEntity.kt 与 MediaLibraryDatabase.kt
[OUTPUT]: 导出 MediaLibrarySchemaGateTest（校验 schema 7 导出版本与 identityHash 闭环、三个 media_items 索引名/列/建索引 SQL、media_items_fts 虚拟表与四条内容同步触发器、以及实体声明与 MIGRATION_6_7 的迁移 SQL 同构）
[POS]: test/data 的纯 JVM 迁移与索引门禁。守护 media_items 索引与 media_items_fts 全文索引在实体、迁移与导出 schema 三处一致，防止 Room 版本、索引或 FTS 配置漂移。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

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

    private val schemaSeven: String
        get() = File(
            appDir,
            "schemas/com.liyifan.oneframe.data.MediaLibraryDatabase/7.json",
        ).readText()

    private val entitySource: String
        get() = File(appDir, "src/main/java/com/liyifan/oneframe/data/MediaItemEntity.kt").readText()

    private val ftsEntitySource: String
        get() = File(appDir, "src/main/java/com/liyifan/oneframe/data/MediaItemFtsEntity.kt").readText()

    private val databaseSource: String
        get() = File(appDir, "src/main/java/com/liyifan/oneframe/data/MediaLibraryDatabase.kt").readText()

    private data class IndexExpectation(val name: String, val column: String)

    private val expectedIndices = listOf(
        IndexExpectation("index_last_played_at", "lastPlayedAt"),
        IndexExpectation("index_is_favorite", "isFavorite"),
        IndexExpectation("index_is_hidden", "isHidden"),
    )

    private val expectedFtsTriggers = listOf(
        "room_fts_content_sync_media_items_fts_BEFORE_UPDATE",
        "room_fts_content_sync_media_items_fts_BEFORE_DELETE",
        "room_fts_content_sync_media_items_fts_AFTER_UPDATE",
        "room_fts_content_sync_media_items_fts_AFTER_INSERT",
    )

    @Test
    fun schema_v7_exports_version_identity_hash_media_item_indices_and_fts_table() {
        val schema = schemaSeven
        assertTrue(schema.contains("\"version\": 7"))
        val identityHash = Regex("\"identityHash\": \"([0-9a-f]{32})\"")
            .find(schema)?.groupValues?.get(1)
        assertNotNull("schema 7 缺少 identityHash", identityHash)
        assertTrue(
            schema.contains(
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) " +
                    "VALUES(42, '$identityHash')",
            ),
        )
        expectedIndices.forEach { expected ->
            assertTrue(
                "schema 7 缺少索引 ${expected.name}",
                schema.contains("\"name\": \"${expected.name}\""),
            )
            val createSql = "CREATE INDEX IF NOT EXISTS `${expected.name}` " +
                "ON `\${TABLE_NAME}` (`${expected.column}`)"
            assertTrue("schema 7 缺少 ${expected.name} 的建索引 SQL", schema.contains(createSql))
        }
        assertTrue(
            "schema 7 缺少 media_items_fts 虚拟表",
            schema.contains("\"tableName\": \"media_items_fts\""),
        )
        assertTrue(
            "schema 7 缺少 FTS4 建表 SQL",
            schema.contains(
                "CREATE VIRTUAL TABLE IF NOT EXISTS `\${TABLE_NAME}` USING FTS4(" +
                    "`title` TEXT NOT NULL, `fileName` TEXT NOT NULL, " +
                    "tokenize=unicode61, content=`media_items`)",
            ),
        )
        assertTrue(schema.contains("\"ftsVersion\": \"FTS4\""))
        assertTrue(schema.contains("\"tokenizer\": \"unicode61\""))
        assertTrue(schema.contains("\"contentTable\": \"media_items\""))
        expectedFtsTriggers.forEach { triggerName ->
            assertTrue("schema 7 缺少同步触发器 $triggerName", schema.contains(triggerName))
        }
    }

    @Test
    fun entity_and_migration_6_7_declare_matching_indices_fts_and_version_7() {
        val entity = entitySource
        expectedIndices.forEach { expected ->
            assertTrue(
                "MediaItemEntity 缺少索引 ${expected.name}",
                entity.contains(
                    "Index(value = [\"${expected.column}\"], name = \"${expected.name}\")",
                ),
            )
        }
        val ftsEntity = ftsEntitySource
        assertTrue(
            "MediaItemFtsEntity 未绑定 MediaItemEntity 作为 external content",
            ftsEntity.contains("contentEntity = MediaItemEntity::class"),
        )
        assertTrue(
            "MediaItemFtsEntity 未使用 unicode61 分词",
            ftsEntity.contains("tokenizer = \"unicode61\""),
        )
        assertTrue(
            "MediaItemFtsEntity 表名不是 media_items_fts",
            ftsEntity.contains("@Entity(tableName = \"media_items_fts\")"),
        )
        assertTrue(ftsEntity.contains("val title: String"))
        assertTrue(ftsEntity.contains("val fileName: String"))

        val database = databaseSource
        assertTrue("数据库版本未升到 7", database.contains("version = 7"))
        assertTrue(
            "MediaLibraryDatabase 未注册 MediaItemFtsEntity",
            database.contains("MediaItemFtsEntity::class"),
        )
        assertTrue("缺少 MIGRATION_6_7", database.contains("MIGRATION_6_7"))
        assertTrue(
            "addMigrations 未注册 MIGRATION_6_7",
            Regex("addMigrations\\([\\s\\S]*MIGRATION_6_7[\\s\\S]*\\)").containsMatchIn(database),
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
            "MIGRATION_6_7 缺少 media_items_fts 虚拟表建表语句",
            database.contains("`media_items_fts` USING FTS4("),
        )
        assertTrue(
            "MIGRATION_6_7 未配置 unicode61 与 external content",
            database.contains("tokenize=unicode61, content=`media_items`"),
        )
        expectedFtsTriggers.forEach { triggerName ->
            assertTrue("MIGRATION_6_7 缺少同步触发器 $triggerName", database.contains(triggerName))
        }
        assertTrue(
            "MIGRATION_6_7 缺少既有条目索引重建语句",
            database.contains("INSERT INTO `media_items_fts`(`media_items_fts`) VALUES('rebuild')"),
        )
    }
}
