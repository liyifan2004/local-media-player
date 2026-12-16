/*
[INPUT]: 依赖 androidx.room Dao、Insert、OnConflictStrategy、Query 注解与协程 Flow；依赖 domain.TagSummary 与 domain.MediaTagPair
[OUTPUT]: 导出 TagDao 接口（标签摘要观察、全部媒体标签对观察、按名/按 id 查询、创建标签、重命名、删除、关联查询、关联 IGNORE 批量插入、按媒体集合与标签集合删除关联）
[POS]: data 层的标签与媒体标签关联访问边界。仅被 MediaRepository 使用；摘要查询 LEFT JOIN media_tags 统计每个标签的媒体数；全部关联对 Flow 供目录页响应式标签筛选；关联插入采用 IGNORE 去重；删除标签与删除媒体由外键级联清理关联。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.TagSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    @Query(
        "SELECT tags.id AS id, tags.name AS name, COUNT(media_tags.mediaId) AS mediaCount " +
            "FROM tags LEFT JOIN media_tags ON tags.id = media_tags.tagId " +
            "GROUP BY tags.id, tags.name",
    )
    fun observeSummaries(): Flow<List<TagSummary>>

    /** 观察 media_tags 的全部媒体-标签关联对，供目录页按标签响应式过滤可见媒体。 */
    @Query("SELECT mediaId, tagId FROM media_tags")
    fun observeAllMediaTagPairs(): Flow<List<MediaTagPair>>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): TagEntity?

    @Query("SELECT * FROM tags WHERE id = :tagId LIMIT 1")
    suspend fun getById(tagId: Long): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Query("UPDATE tags SET name = :newName WHERE id = :tagId")
    suspend fun updateName(tagId: Long, newName: String)

    @Query("DELETE FROM tags WHERE id = :tagId")
    suspend fun deleteTag(tagId: Long): Int

    /** 查询指定媒体集合的全部关联对；调用方保证 mediaIds 非空。 */
    @Query("SELECT mediaId, tagId FROM media_tags WHERE mediaId IN (:mediaIds)")
    suspend fun getCrossRefsForMedia(mediaIds: List<Long>): List<MediaTagPair>

    /** 批量插入媒体-标签关联并忽略主键冲突，返回各插入行 id（忽略项为 -1）；调用方保证 refs 非空。 */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRefs(refs: List<MediaTagCrossRef>): List<Long>

    /** 删除指定媒体集合与指定标签集合之间的全部关联；调用方保证两个列表均非空。 */
    @Query("DELETE FROM media_tags WHERE mediaId IN (:mediaIds) AND tagId IN (:tagIds)")
    suspend fun deleteCrossRefs(mediaIds: List<Long>, tagIds: List<Long>): Int

    /** 删除指定媒体集合的全部标签关联；调用方保证 mediaIds 非空。 */
    @Query("DELETE FROM media_tags WHERE mediaId IN (:mediaIds)")
    suspend fun deleteCrossRefsByMedia(mediaIds: List<Long>): Int
}
