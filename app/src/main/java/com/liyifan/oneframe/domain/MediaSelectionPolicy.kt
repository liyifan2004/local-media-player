/*
[INPUT]: 不依赖其他模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 MediaSelectionTarget、MediaSelectionSummary 与 MediaSelectionPolicy（选择模式判断、切换选中、全选、取消全选切换、保留可见可选集合、提取选中媒体 id 列表、汇总统计与批量收藏目标推导）
[POS]: domain 层的目录页多选批量操作纯规则。仅媒体条目可选，子文件夹等非媒体目标被忽略；供 FolderViewModel 与 FolderScreen 共用，无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/** 多选目标描述；只有 isMediaItem 为真的条目参与选择。 */
data class MediaSelectionTarget(
    val id: Long,
    val isMediaItem: Boolean = true,
    val isFavorite: Boolean = false,
    val durationMs: Long = 0L,
)

/** 当前可见选择汇总；selectedCount 与 totalDurationMs 只统计可见且可选的条目。 */
data class MediaSelectionSummary(
    val selectedCount: Int,
    val selectableCount: Int,
    val allSelected: Boolean,
    val partiallySelected: Boolean,
    val selectionMode: Boolean,
    val totalDurationMs: Long,
)

object MediaSelectionPolicy {
    /** 有选中项即处于多选模式。 */
    fun isSelectionMode(selectedIds: Set<Long>): Boolean = selectedIds.isNotEmpty()

    /** 切换单个条目的选中状态；非媒体目标不改变选择。 */
    fun toggle(selectedIds: Set<Long>, target: MediaSelectionTarget): Set<Long> {
        if (!target.isMediaItem) return selectedIds
        return if (target.id in selectedIds) selectedIds - target.id else selectedIds + target.id
    }

    /** 全选全部媒体条目；非媒体目标与重复 id 自动忽略。 */
    fun selectAll(targets: List<MediaSelectionTarget>): Set<Long> =
        targets.asSequence()
            .filter { it.isMediaItem }
            .map { it.id }
            .toSet()

    /** 清空选择。 */
    fun clear(): Set<Long> = emptySet()

    /** 全选与取消全选切换：全部可选项已选中时清空，否则全选可选项。 */
    fun toggleSelectAll(selectedIds: Set<Long>, targets: List<MediaSelectionTarget>): Set<Long> {
        val all = selectAll(targets)
        return if (all.isNotEmpty() && selectedIds.containsAll(all)) emptySet() else all
    }

    /** 仅保留当前可见且可选的已选项，丢弃不可见与非媒体条目。 */
    fun retainSelectable(selectedIds: Set<Long>, targets: List<MediaSelectionTarget>): Set<Long> {
        if (selectedIds.isEmpty()) return emptySet()
        return targets.asSequence()
            .filter { it.isMediaItem && it.id in selectedIds }
            .map { it.id }
            .toSet()
    }

    /** 从可见目标中提取已选媒体 id 列表，忽略非媒体目标并按目标顺序去重。 */
    fun selectedMediaIds(selectedIds: Set<Long>, targets: List<MediaSelectionTarget>): List<Long> =
        targets.asSequence()
            .filter { it.isMediaItem && it.id in selectedIds }
            .map { it.id }
            .distinct()
            .toList()

    /** 汇总当前可见选择：选中数、可选项数、全选/部分选择状态、多选模式与选中项总时长。 */
    fun summary(selectedIds: Set<Long>, targets: List<MediaSelectionTarget>): MediaSelectionSummary {
        val selectable = targets.filter { it.isMediaItem }
        val visibleSelected = selectable.filter { it.id in selectedIds }
        val selectedCount = visibleSelected.size
        val allSelected = selectable.isNotEmpty() && selectedCount == selectable.size
        return MediaSelectionSummary(
            selectedCount = selectedCount,
            selectableCount = selectable.size,
            allSelected = allSelected,
            partiallySelected = selectedCount > 0 && !allSelected,
            selectionMode = selectedCount > 0,
            totalDurationMs = visibleSelected.sumOf { it.durationMs.coerceAtLeast(0L) },
        )
    }

    /**
     * 批量收藏目标推导：选中项全部已收藏时取消收藏（false），否则收藏（true）。
     * 没有可见的可选选中项时返回 null。
     */
    fun desiredFavorite(selectedIds: Set<Long>, targets: List<MediaSelectionTarget>): Boolean? {
        val selected = targets.filter { it.isMediaItem && it.id in selectedIds }
        if (selected.isEmpty()) return null
        return !selected.all { it.isFavorite }
    }
}
