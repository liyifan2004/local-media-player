/*
[INPUT]: 依赖 domain.HistoryPolicy、HistoryFilter、HistoryRecord、MediaBrowsePolicy、MediaTagPair、TagSummary；仅使用 Kotlin 标准库
[OUTPUT]: 导出 effectiveHistoryTagId、filterHistoryByTag 与 filterHistoryRecords 纯函数
[POS]: ui/history 的标签筛选纯规则层。effectiveHistoryTagId 在标签删除时把选中标签回落 null；filterHistoryByTag 用允许集合过滤并保持顺序；filterHistoryRecords 先按 HistoryFilter 筛选再叠加标签过滤，HistoryViewModel 合并流时调用；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import com.liyifan.oneframe.domain.HistoryFilter
import com.liyifan.oneframe.domain.HistoryPolicy
import com.liyifan.oneframe.domain.HistoryRecord
import com.liyifan.oneframe.domain.MediaBrowsePolicy
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.TagSummary

/** 当前生效的标签筛选 id：选中标签已不在摘要列表时回落 null。 */
internal fun effectiveHistoryTagId(selectedTagId: Long?, tags: List<TagSummary>): Long? =
    selectedTagId?.takeIf { id -> tags.any { tag -> tag.id == id } }

/** 按标签允许集合过滤历史记录并保持原有顺序；允许集合为 null 不筛选，空集全不匹配。 */
internal fun filterHistoryByTag(
    records: List<HistoryRecord>,
    allowedMediaIds: Set<Long>?,
): List<HistoryRecord> =
    records.filter { record -> MediaBrowsePolicy.matchesTag(record.id, allowedMediaIds) }

/** 先按 HistoryFilter 筛选，再按选中标签的关联媒体集合过滤；标签 id 为 null 不筛选。 */
internal fun filterHistoryRecords(
    records: List<HistoryRecord>,
    filter: HistoryFilter,
    selectedTagId: Long?,
    pairs: List<MediaTagPair>,
): List<HistoryRecord> {
    val allowedMediaIds = MediaBrowsePolicy.mediaIdsForTag(selectedTagId, pairs)
    return filterHistoryByTag(HistoryPolicy.filter(records, filter), allowedMediaIds)
}
