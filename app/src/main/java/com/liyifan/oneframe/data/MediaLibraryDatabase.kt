/*
[INPUT]: 依赖 androidx.room RoomDatabase、TypeConverter；依赖同包的 ImportedFolderEntity、MediaItemEntity、TagEntity、MediaTagCrossRef、三个 DAO 与 domain.MediaType
[OUTPUT]: 导出 MediaLibraryDatabase（单例 Room 数据库）与 MediaTypeConverter
[POS]: data 层的持久化入口，数据库名 local_media_library.db，当前 version 4，包含 imported_folders、media_items、tags 与 media_tags 四张表；MIGRATION_1_2 为 media_items 增加 isFavorite 列，MIGRATION_2_3 新建 tags 与 media_tags 表及其索引，MIGRATION_3_4 为 media_items 增加 isHidden 列。由 AppContainer 持有唯一实例。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.liyifan.oneframe.domain.MediaType

@Database(
    entities = [
        ImportedFolderEntity::class,
        MediaItemEntity::class,
        TagEntity::class,
        MediaTagCrossRef::class,
    ],
    version = 4,
    exportSchema = true,
)
@TypeConverters(MediaTypeConverter::class)
abstract class MediaLibraryDatabase : RoomDatabase() {
    abstract fun importedFolderDao(): ImportedFolderDao

    abstract fun mediaItemDao(): MediaItemDao

    abstract fun tagDao(): TagDao

    companion object {
        private const val DATABASE_NAME = "local_media_library.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE media_items ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tags` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name` ON `tags` (`name`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `media_tags` (" +
                        "`mediaId` INTEGER NOT NULL, " +
                        "`tagId` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`mediaId`, `tagId`), " +
                        "FOREIGN KEY(`mediaId`) REFERENCES `media_items`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE , " +
                        "FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_media_tags_tagId` " +
                        "ON `media_tags` (`tagId`)",
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE media_items ADD COLUMN isHidden INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        fun create(context: Context): MediaLibraryDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                MediaLibraryDatabase::class.java,
                DATABASE_NAME,
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()
    }
}

class MediaTypeConverter {
    @TypeConverter
    fun fromMediaType(mediaType: MediaType): String = mediaType.name

    @TypeConverter
    fun toMediaType(value: String): MediaType = MediaType.valueOf(value)
}
