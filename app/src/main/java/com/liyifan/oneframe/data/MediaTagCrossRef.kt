/*
[INPUT]: 依赖 androidx.room Entity、ForeignKey、Index 注解；依赖同包 MediaItemEntity 与 TagEntity
[OUTPUT]: 导出 MediaTagCrossRef（媒体与标签多对多关联 Room 实体）
[POS]: data 层的持久化模型，对应 media_tags 表。联合主键为 mediaId 与 tagId；两列外键均级联删除；tagId 建普通索引供按标签反查。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "media_tags",
    primaryKeys = ["mediaId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["tagId"])],
)
data class MediaTagCrossRef(
    val mediaId: Long,
    val tagId: Long,
)
