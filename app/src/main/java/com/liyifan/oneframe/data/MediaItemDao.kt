/*
[INPUT]: 依赖 androidx.room 注解、协程 Flow；依赖同包的 MediaItemEntity 与 domain.MediaType
[OUTPUT]: 导出 MediaItemDao 接口（媒体条目观察、播放历史观察、收藏条目观察、隐藏条目观察、全库快照查询、按 id 列表查询与删除、按文件夹/兄弟查询、按标题或文件名 LIKE 搜索、去重插入、按快照替换恢复、进度条件更新、仅进度精确写入 updatePosition 与 resetPlaybackProgress 重置进度并清历史、仅标题写入 updateTitle、单条与批量收藏标记更新、清空最近播放时间戳、单条置空与恢复最近播放时间戳、按 uri 写回备份条目）
[POS]: data 层的媒体条目访问边界。仅被 MediaRepository 使用；播放历史按 lastPlayedAt 大于 0 过滤并按 lastPlayedAt、id 倒序返回；兄弟查询返回同目录同类型的原始条目，排序由上层用 NaturalOrder 完成；搜索与兄弟查询排除隐藏条目并接收已转义带通配符的 LIKE 模式；进度更新仅在 positionMs 变化时写库以减少无效写入；updatePosition 按 id 仅写入 positionMs 并返回受影响行数，保持 lastPlayedAt 与 isFavorite 不变；resetPlaybackProgress 将 positionMs 归零且 lastPlayedAt 置空，供重置观看进度使用；updateTitle 按 id 仅写入媒体库显示标题并返回受影响行数，保持 fileName、uri、路径、进度与收藏不变；收藏更新按 id 写入 isFavorite，批量收藏按 id 列表一次 UPDATE；清空最近播放只把 lastPlayedAt 置空，保留 positionMs 进度；clearLastPlayedAt 与 restoreLastPlayedAt 按 id 精确置空或写回 lastPlayedAt，不改 positionMs 与 isFavorite；getAll 提供导出与导入匹配的全库快照；getByIds 与 deleteByIds 供批量移除按 id 查询 uri 并删除媒体库记录；restoreAll 按快照原 id 以 REPLACE 批量恢复记录；applyBackupEntry 按唯一 uri 整体写回 positionMs、lastPlayedAt、isFavorite 与 isHidden。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.liyifan.oneframe.domain.MediaType
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaItemDao {
    @Query("SELECT * FROM media_items ORDER BY addedAt DESC, id DESC")
    fun observeAll(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE folderId = :folderId ORDER BY relativePath ASC")
    fun observeByFolder(folderId: Long): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC, id DESC")
    fun observeHistory(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isFavorite = 1 AND isHidden = 0 ORDER BY addedAt DESC, id DESC")
    fun observeFavorites(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isHidden = 1 ORDER BY addedAt DESC, id DESC")
    fun observeHidden(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id")
    suspend fun getById(id: Long): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE folderId = :folderId ORDER BY id ASC")
    suspend fun getByFolder(folderId: Long): List<MediaItemEntity>

    @Query(
        "UPDATE media_items SET folderId = :folderId, relativePath = :relativePath, " +
            "parentPath = :parentPath WHERE id = :id",
    )
    suspend fun moveToFolder(id: Long, folderId: Long, relativePath: String, parentPath: String)

    @Query(
        "UPDATE media_items SET positionMs = :positionMs, lastPlayedAt = :lastPlayedAt, " +
            "isFavorite = :isFavorite, isHidden = :isHidden WHERE id = :id",
    )
    suspend fun applyResumeState(
        id: Long,
        positionMs: Long,
        lastPlayedAt: Long?,
        isFavorite: Boolean,
        isHidden: Boolean,
    )

    /** 按 id 列表查询条目；调用方保证 ids 非空。 */
    @Query("SELECT * FROM media_items WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<MediaItemEntity>

    /** 按 id 列表删除媒体库记录；调用方保证 ids 非空，返回实际删除行数。 */
    @Query("DELETE FROM media_items WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>): Int

    @Query("SELECT * FROM media_items")
    suspend fun getAll(): List<MediaItemEntity>

    @Query(
        "SELECT * FROM media_items " +
            "WHERE isHidden = 0 AND (title LIKE :pattern ESCAPE '\\' OR fileName LIKE :pattern ESCAPE '\\') " +
            "ORDER BY addedAt DESC, id DESC",
    )
    suspend fun searchByPattern(pattern: String): List<MediaItemEntity>

    @Query(
        "SELECT * FROM media_items " +
            "WHERE folderId = :folderId AND parentPath = :parentPath AND mediaType = :mediaType " +
            "AND isHidden = 0 " +
            "ORDER BY id ASC",
    )
    suspend fun getSiblings(folderId: Long, parentPath: String, mediaType: MediaType): List<MediaItemEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<MediaItemEntity>): List<Long>

    /** 按快照原 id 恢复媒体条目；id 或 uri 冲突时替换旧记录，返回写入行 id。 */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreAll(items: List<MediaItemEntity>): List<Long>

    @Query(
        "UPDATE media_items SET positionMs = :positionMs, lastPlayedAt = :playedAt " +
            "WHERE id = :id AND positionMs != :positionMs",
    )
    suspend fun updateProgress(id: Long, positionMs: Long, playedAt: Long)

    /** 批量标记为未观看：positionMs 归零且清空 lastPlayedAt（移出历史），保持 isFavorite 不变。 */
    @Query("UPDATE media_items SET positionMs = 0, lastPlayedAt = NULL WHERE id IN (:ids)")
    suspend fun resetWatchedBatch(ids: List<Long>): Int

    /** 批量标记为已看完：positionMs 设为 durationMs（仅对已知时长的条目），保持 lastPlayedAt/isFavorite 不变。 */
    @Query("UPDATE media_items SET positionMs = durationMs WHERE id IN (:ids) AND durationMs > 0")
    suspend fun setWatchedBatch(ids: List<Long>): Int

    /** 按 id 仅写入观看进度，保持 lastPlayedAt 与 isFavorite 不变，返回受影响行数。 */
    @Query("UPDATE media_items SET positionMs = :positionMs WHERE id = :id")
    suspend fun updatePosition(id: Long, positionMs: Long): Int

    /** 按 id 重置观看进度并移出播放历史（positionMs 归零且 lastPlayedAt 置空），返回受影响行数。 */
    @Query("UPDATE media_items SET positionMs = 0, lastPlayedAt = NULL WHERE id = :id")
    suspend fun resetPlaybackProgress(id: Long): Int

    /** 按 id 仅写入媒体库显示标题，保持 fileName、uri、路径、进度与收藏不变，返回受影响行数。 */
    @Query("UPDATE media_items SET title = :title WHERE id = :id")
    suspend fun updateTitle(id: Long, title: String): Int

    @Query("UPDATE media_items SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE media_items SET isHidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: Long, hidden: Boolean): Int

    /** 批量更新隐藏标记；调用方保证 ids 非空。 */
    @Query("UPDATE media_items SET isHidden = :hidden WHERE id IN (:ids)")
    suspend fun setHiddenBatch(ids: List<Long>, hidden: Boolean): Int

    /** 批量更新收藏标记；调用方保证 ids 非空。 */
    @Query("UPDATE media_items SET isFavorite = :favorite WHERE id IN (:ids)")
    suspend fun setFavoriteBatch(ids: List<Long>, favorite: Boolean)

    @Query("UPDATE media_items SET lastPlayedAt = NULL WHERE lastPlayedAt IS NOT NULL")
    suspend fun clearRecentPlayed()

    /** 按 id 清空最近播放时间戳，保留观看进度与收藏标记，返回受影响行数。 */
    @Query("UPDATE media_items SET lastPlayedAt = NULL WHERE id = :id")
    suspend fun clearLastPlayedAt(id: Long): Int

    /** 按 id 写回最近播放时间戳，保留观看进度与收藏标记，返回受影响行数。 */
    @Query("UPDATE media_items SET lastPlayedAt = :lastPlayedAt WHERE id = :id")
    suspend fun restoreLastPlayedAt(id: Long, lastPlayedAt: Long): Int

    @Query(
        "UPDATE media_items SET positionMs = :positionMs, lastPlayedAt = :playedAt, " +
            "isFavorite = :isFavorite, isHidden = :isHidden WHERE uri = :uri",
    )
    suspend fun applyBackupEntry(
        uri: String,
        positionMs: Long,
        playedAt: Long?,
        isFavorite: Boolean,
        isHidden: Boolean,
    )
}
