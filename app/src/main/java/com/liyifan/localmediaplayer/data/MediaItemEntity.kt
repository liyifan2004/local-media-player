/*
[INPUT]: 依赖同包的 MediaType、androidx.room 注解
[OUTPUT]: 导出 MediaItemEntity（媒体库条目 Room 实体）
[POS]: data 层的持久化模型，对应 media_items 表。每条记录同时保存媒体元数据、播放进度（positionMs）与最近播放时间（lastPlayedAt）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "media_items",
    indices = [Index(value = ["uri"], unique = true)],
)
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val uri: String,
    val title: String,
    val folderName: String,
    val mediaType: MediaType,
    val durationMs: Long,
    val sizeBytes: Long,
    val addedAt: Long,
    val positionMs: Long = 0L,
    val lastPlayedAt: Long? = null,
)
