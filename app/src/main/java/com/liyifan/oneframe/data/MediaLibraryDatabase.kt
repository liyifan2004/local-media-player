/*
[INPUT]: 依赖 androidx.room RoomDatabase、TypeConverter；依赖同包的 ImportedFolderEntity、MediaItemEntity、两个 DAO 与 domain.MediaType
[OUTPUT]: 导出 MediaLibraryDatabase（单例 Room 数据库）与 MediaTypeConverter
[POS]: data 层的持久化入口，数据库名 local_media_library.db，当前 version 2，包含 imported_folders 与 media_items 两张表；MIGRATION_1_2 为 media_items 增加 isFavorite 列。由 AppContainer 持有唯一实例。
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
    entities = [ImportedFolderEntity::class, MediaItemEntity::class],
    version = 2,
    exportSchema = true,
)
@TypeConverters(MediaTypeConverter::class)
abstract class MediaLibraryDatabase : RoomDatabase() {
    abstract fun importedFolderDao(): ImportedFolderDao

    abstract fun mediaItemDao(): MediaItemDao

    companion object {
        private const val DATABASE_NAME = "local_media_library.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE media_items ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        fun create(context: Context): MediaLibraryDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                MediaLibraryDatabase::class.java,
                DATABASE_NAME,
            ).addMigrations(MIGRATION_1_2).build()
    }
}

class MediaTypeConverter {
    @TypeConverter
    fun fromMediaType(mediaType: MediaType): String = mediaType.name

    @TypeConverter
    fun toMediaType(value: String): MediaType = MediaType.valueOf(value)
}
