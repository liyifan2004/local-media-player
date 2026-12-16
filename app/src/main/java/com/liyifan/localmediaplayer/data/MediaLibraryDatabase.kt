/*
[INPUT]: 依赖 androidx.room RoomDatabase、TypeConverter；依赖同包的 MediaItemEntity、MediaItemDao、MediaType
[OUTPUT]: 导出 MediaLibraryDatabase（单例 Room 数据库）与 MediaTypeConverter
[POS]: data 层的持久化入口，数据库名 local_media_library.db，只包含 media_items 一张表。由 LocalMediaPlayerApplication 持有唯一实例。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@Database(
    entities = [MediaItemEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(MediaTypeConverter::class)
abstract class MediaLibraryDatabase : RoomDatabase() {
    abstract fun mediaItemDao(): MediaItemDao

    companion object {
        private const val DATABASE_NAME = "local_media_library.db"

        fun create(context: Context): MediaLibraryDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                MediaLibraryDatabase::class.java,
                DATABASE_NAME,
            ).build()
    }
}

class MediaTypeConverter {
    @TypeConverter
    fun fromMediaType(mediaType: MediaType): String = mediaType.name

    @TypeConverter
    fun toMediaType(value: String): MediaType = MediaType.valueOf(value)
}
