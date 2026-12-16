/*
[INPUT]: 不依赖其他模块，仅使用 Kotlin 标准库；复用同包 NaturalOrder
[OUTPUT]: 导出 TagSummary、MediaTagPair、TagNameError、TagSelection 与 TagPolicy（名称规范化、名称校验与中文错误文案、标签搜索匹配、按自然序排序、多选媒体三态判定与勾选切换纯函数）
[POS]: domain 层的媒体标签纯规则。供 MediaRepository 校验写入名称、TagsViewModel 管理标签、FolderTagDialog 计算三态与更新乐观关联；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/** 标签管理列表摘要：名称与关联媒体数。 */
data class TagSummary(
    val id: Long,
    val name: String,
    val mediaCount: Int,
)

/** 媒体与标签的关联行：由数据层查询结果与领域筛选规则共享。 */
data class MediaTagPair(
    val mediaId: Long,
    val tagId: Long,
)

enum class TagNameError {
    EMPTY,
    TOO_LONG,
    INVALID_CHARACTER,
}

enum class TagSelection {
    ALL,
    SOME,
    NONE,
}

object TagPolicy {
    const val MAX_NAME_CODE_POINTS: Int = 24

    /** 去首尾空白并把连续空白折叠为单个空格。 */
    fun normalizeName(raw: String): String {
        val builder = StringBuilder(raw.length)
        var pendingSpace = false
        for (char in raw) {
            if (char.isWhitespace()) {
                if (builder.isNotEmpty()) pendingSpace = true
            } else {
                if (pendingSpace) {
                    builder.append(' ')
                    pendingSpace = false
                }
                builder.append(char)
            }
        }
        return builder.toString()
    }

    /** 校验原始输入；先规范化，再检查控制字符/斜杠，最后按码点限制长度。 */
    fun validateName(raw: String): TagNameError? {
        val normalized = normalizeName(raw)
        if (normalized.isEmpty()) return TagNameError.EMPTY
        if (raw.any { char -> char.isISOControl() || char == '/' || char == '\\' }) {
            return TagNameError.INVALID_CHARACTER
        }
        if (normalized.codePointCount(0, normalized.length) > MAX_NAME_CODE_POINTS) {
            return TagNameError.TOO_LONG
        }
        return null
    }

    fun isValidName(raw: String): Boolean = validateName(raw) == null

    fun nameErrorMessage(error: TagNameError): String = when (error) {
        TagNameError.EMPTY -> "标签名称不能为空"
        TagNameError.TOO_LONG -> "标签名称不能超过 $MAX_NAME_CODE_POINTS 个字"
        TagNameError.INVALID_CHARACTER -> "标签名称不能包含换行、控制字符或斜杠"
    }

    /** 空白查询匹配全部标签；其余按规范化后不区分大小写子串匹配。 */
    fun matchesQuery(tagName: String, query: String): Boolean {
        val normalizedQuery = normalizeName(query)
        if (normalizedQuery.isEmpty()) return true
        return tagName.contains(normalizedQuery, ignoreCase = true)
    }

    /** 按名称自然序排序，名称相同按 id 升序保证稳定。 */
    fun sortSummaries(summaries: List<TagSummary>): List<TagSummary> =
        summaries.sortedWith { first, second ->
            val comparison = NaturalOrder.compare(first.name, second.name)
            if (comparison != 0) comparison else first.id.compareTo(second.id)
        }

    /** 判定标签在所选媒体集合中的三态：ALL 全部拥有，SOME 部分拥有，NONE 全部没有；空集合返回 NONE。 */
    fun tagSelectionState(
        selectedMediaIds: Collection<Long>,
        tagIdsByMedia: Map<Long, Set<Long>>,
        tagId: Long,
    ): TagSelection {
        val ids = selectedMediaIds.distinct()
        if (ids.isEmpty()) return TagSelection.NONE
        val taggedCount = ids.count { mediaId -> tagId in tagIdsByMedia[mediaId].orEmpty() }
        return when {
            taggedCount == 0 -> TagSelection.NONE
            taggedCount == ids.size -> TagSelection.ALL
            else -> TagSelection.SOME
        }
    }

    /** 三态勾选切换：全部已选则移除，部分或全未选则添加。 */
    fun applyToggle(
        state: TagSelection,
        currentTagIds: Set<Long>,
        tagId: Long,
    ): Set<Long> = when (state) {
        TagSelection.ALL -> currentTagIds - tagId
        TagSelection.SOME, TagSelection.NONE -> currentTagIds + tagId
    }
}
