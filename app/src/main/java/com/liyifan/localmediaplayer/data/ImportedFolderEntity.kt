/*
[INPUT]: 依赖 androidx.room 注解
[OUTPUT]: 导出 ImportedFolderEntity（已导入文件夹的根记录）
[POS]: data 层的持久化模型，对应 imported_folders 表。sourcePath 是相对存储根的目录路径且唯一；其下媒体条目通过 folderId 关联。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "imported_folders",
    indices = [Index(value = ["sourcePath"], unique = true)],
)
data class ImportedFolderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val sourcePath: String,
    val importedAt: Long,
)
