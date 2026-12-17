/*
[INPUT]: 依赖 androidx.room Dao/Insert/OnConflictStrategy/Query 与同包 MediaResumeStateEntity
[OUTPUT]: 导出 MediaResumeStateDao（按 pathKey 批量读取与 upsert 移除后恢复快照）
[POS]: data 层的删除快照账本访问边界。仅被 MediaRepository 在删除与导入时使用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface MediaResumeStateDao {
    @Query("SELECT * FROM media_resume_states WHERE pathKey IN (:pathKeys)")
    suspend fun getByPathKeys(pathKeys: List<String>): List<MediaResumeStateEntity>

    @Query("SELECT * FROM media_resume_states WHERE pathKey = :pathKey LIMIT 1")
    suspend fun getByPathKey(pathKey: String): MediaResumeStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(states: List<MediaResumeStateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: MediaResumeStateEntity)
}
