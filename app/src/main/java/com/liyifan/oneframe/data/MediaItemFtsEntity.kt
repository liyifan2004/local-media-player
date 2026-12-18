/*
[INPUT]: 依赖 androidx.room 的 Entity 与 Fts4 注解；依赖同包 MediaItemEntity 作为 external content 内容表
[OUTPUT]: 导出 MediaItemFtsEntity（media_items_fts FTS4 虚拟表映射，索引 title 与 fileName 两列，unicode61 分词）
[POS]: data 层的全文索引模型，对应 media_items_fts 虚拟表；content 绑定 media_items，由 Room 生成与迁移触发器随 media_items 的插入、更新、删除同步；仅供 MediaItemDao 搜索查询与 Room schema 校验使用，不参与仓库实体读写。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import androidx.room.Entity
import androidx.room.Fts4

@Fts4(
    contentEntity = MediaItemEntity::class,
    tokenizer = "unicode61",
)
@Entity(tableName = "media_items_fts")
data class MediaItemFtsEntity(
    val title: String,
    val fileName: String,
)
