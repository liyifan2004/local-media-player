/*
[INPUT]: 依赖 androidx.room Entity、Index、PrimaryKey 注解
[OUTPUT]: 导出 TagEntity（媒体标签 Room 实体）
[POS]: data 层的持久化模型，对应 tags 表。name 保存 TagPolicy 规范化后的唯一名称，createdAt 记录创建时间戳。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)],
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val createdAt: Long,
)
