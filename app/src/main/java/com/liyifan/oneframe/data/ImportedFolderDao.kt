/*
[INPUT]: 依赖 androidx.room 注解、协程 Flow；依赖同包的 ImportedFolderEntity；依赖 domain.ImportSummary
[OUTPUT]: 导出 ImportedFolderDao 接口（导入文件夹的观察、插入去重、重命名显示名、级联删除，runImportTransaction 单事务执行整批导入）
[POS]: data 层的文件夹表访问边界。仅被 MediaRepository 使用；重命名只更新 name 列，删除文件夹时在同一事务内先删其媒体条目再删根记录；runImportTransaction 在单个 Room 事务内执行整批导入块，抛错或取消时整体回滚。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.liyifan.oneframe.domain.ImportSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface ImportedFolderDao {
    @Query("SELECT * FROM imported_folders ORDER BY importedAt DESC, id DESC")
    fun observeAll(): Flow<List<ImportedFolderEntity>>

    @Query("SELECT * FROM imported_folders WHERE id = :id")
    fun observeById(id: Long): Flow<ImportedFolderEntity?>

    @Query("SELECT * FROM imported_folders WHERE id = :id")
    suspend fun getById(id: Long): ImportedFolderEntity?

    @Query("SELECT * FROM imported_folders ORDER BY importedAt DESC, id DESC")
    suspend fun getAll(): List<ImportedFolderEntity>

    @Query("SELECT * FROM imported_folders WHERE sourcePath = :sourcePath LIMIT 1")
    suspend fun getBySourcePath(sourcePath: String): ImportedFolderEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(folder: ImportedFolderEntity): Long

    @Query("UPDATE imported_folders SET name = :name WHERE id = :id")
    suspend fun updateName(id: Long, name: String): Int

    @Query("DELETE FROM media_items WHERE folderId = :folderId")
    suspend fun deleteFolderItems(folderId: Long)

    @Query("DELETE FROM imported_folders WHERE id = :folderId")
    suspend fun deleteFolderRow(folderId: Long)

    @Transaction
    suspend fun deleteFolderWithItems(folderId: Long) {
        deleteFolderItems(folderId)
        deleteFolderRow(folderId)
    }

    @Transaction
    suspend fun runImportTransaction(block: suspend () -> ImportSummary): ImportSummary = block()
}
