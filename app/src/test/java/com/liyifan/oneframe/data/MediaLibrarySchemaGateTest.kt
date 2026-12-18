/*
[INPUT]: 依赖 JUnit 4 与 java.io.File；读取 app/schemas 导出的 6.json、MediaItemEntity.kt 与 MediaLibraryDatabase.kt
[OUTPUT]: 导出 MediaLibrarySchemaGateTest（校验 schema 6 导出版本与 identityHash 闭环、三个 media_items 索引名/列/建索引 SQL，以及实体声明与 MIGRATION_5_6 的迁移 SQL 同构）
[POS]: test/data 的纯 JVM 迁移与索引门禁。守护 media_items 的 lastPlayedAt/isFavorite/isHidden 索引在实体、迁移与导出 schema 三处一致，防止 Room 版本或索引漂移。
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

    private val schemaSix: String
        get() = File(
            appDir,
            "schemas/com.liyifan.oneframe.data.MediaLibraryDatabase/6.json",
        ).readText()

    private val entitySource: String
        get() = File(appDir, "src/main/java/com/liyifan/oneframe/data/MediaItemEntity.kt").readText()

    private val databaseSource: String
        get() = File(appDir, "src/main/java/com/liyifan/oneframe/data/MediaLibraryDatabase.kt").readText()

    private data class IndexExpectation(val name: String, val column: String)

    private val expectedIndices = listOf(
        IndexExpectation("index_last_played_at", "lastPlayedAt"),
        IndexExpectation("index_is_favorite", "isFavorite"),
        IndexExpectation("index_is_hidden", "isHidden"),
    )

    @Test
    fun schema_v6_exports_version_identity_hash_and_three_media_item_indices() {
        val schema = schemaSix
        assertTrue(schema.contains("\"version\": 6"))
        val identityHash = Regex("\"identityHash\": \"([0-9a-f]{32})\"")
            .find(schema)?.groupValues?.get(1)
        assertNotNull("schema 6 缺少 identityHash", identityHash)
        assertTrue(
            schema.contains(
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) " +
                    "VALUES(42, '$identityHash')",
            ),
        )
        expectedIndices.forEach { expected ->
            assertTrue(
                "schema 6 缺少索引 ${expected.name}",
                schema.contains("\"name\": \"${expected.name}\""),
            )
            val createSql = "CREATE INDEX IF NOT EXISTS `${expected.name}` " +
                "ON `\${TABLE_NAME}` (`${expected.column}`)"
            assertTrue("schema 6 缺少 ${expected.name} 的建索引 SQL", schema.contains(createSql))
        }
    }

    @Test
    fun entity_and_migration_5_6_declare_matching_indices_and_version_6() {
        val entity = entitySource
        expectedIndices.forEach { expected ->
            assertTrue(
                "MediaItemEntity 缺少索引 ${expected.name}",
                entity.contains(
                    "Index(value = [\"${expected.column}\"], name = \"${expected.name}\")",
                ),
            )
        }
        val database = databaseSource
        assertTrue("数据库版本未升到 6", database.contains("version = 6"))
        assertTrue("缺少 MIGRATION_5_6", database.contains("MIGRATION_5_6"))
        assertTrue(
            "addMigrations 未注册 MIGRATION_5_6",
            Regex("addMigrations\\([\\s\\S]*MIGRATION_5_6[\\s\\S]*\\)").containsMatchIn(database),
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
    }
}
