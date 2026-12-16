/*
[INPUT]: 依赖 androidx.room 注解与协程、Flow；依赖同包的 MediaItemEntity
[OUTPUT]: 导出 MediaItemDao 接口（媒体库查询、去重导入、进度更新、删除）
[POS]: data 层的数据库访问边界。仅被 MediaLibraryDatabase 与 MediaRepository 使用，UI 层不直接接触 DAO。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaItemDao {
    @Query("SELECT * FROM media_items ORDER BY addedAt DESC, id DESC")
    fun observeAll(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id")
    suspend fun getById(id: Long): MediaItemEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<MediaItemEntity>): List<Long>

    @Query("UPDATE media_items SET positionMs = :positionMs, lastPlayedAt = :playedAt WHERE id = :id")
    suspend fun updateProgress(id: Long, positionMs: Long, playedAt: Long)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}
