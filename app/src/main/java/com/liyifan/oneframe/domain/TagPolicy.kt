/*
[INPUT]: 不依赖其他模块，仅使用 Kotlin 标准库；复用同包 NaturalOrder；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 TagSummary、MediaTagPair、TagNameError、TagSelection、TagMergeError、TagMergeStats 与 TagPolicy（名称规范化、名称校验与经 UserFacingText 读取资源的错误文案、合并校验与合并说明文案、合并目标候选、标签搜索匹配与摘要列表过滤、按自然序排序、多选媒体三态判定与勾选切换纯函数）
[POS]: domain 层的媒体标签纯规则。供 MediaRepository 校验写入名称与合并标签、TagsViewModel 管理标签与合并标签、MergeTagDialog 列出合并目标、FolderTagDialog 计算三态与更新乐观关联；无 Android 依赖，可直接单元测试。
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

enum class TagMergeError {
    SAME_TAG,
    SOURCE_NOT_FOUND,
    TARGET_NOT_FOUND,
}

/** 标签合并统计：sourceMediaCount 为来源标签原有媒体数，addedMediaCount 为合并后新归入目标的媒体数。 */
data class TagMergeStats(
    val sourceMediaCount: Int,
    val addedMediaCount: Int,
) {
    val alreadyTaggedCount: Int
        get() = (sourceMediaCount - addedMediaCount).coerceAtLeast(0)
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
        TagNameError.EMPTY -> UserFacingText.string(DomainStringKey.TAG_NAME_ERROR_EMPTY)
        TagNameError.TOO_LONG -> UserFacingText.string(
            DomainStringKey.TAG_NAME_ERROR_TOO_LONG_FORMAT,
            MAX_NAME_CODE_POINTS,
        )
        TagNameError.INVALID_CHARACTER -> UserFacingText.string(DomainStringKey.TAG_NAME_ERROR_INVALID)
    }

    /** 空白查询匹配全部标签；其余按规范化后不区分大小写子串匹配。 */
    fun matchesQuery(tagName: String, query: String): Boolean {
        val normalizedQuery = normalizeName(query)
        if (normalizedQuery.isEmpty()) return true
        return tagName.contains(normalizedQuery, ignoreCase = true)
    }

    /** 按名称过滤标签摘要并保持既有顺序；空白查询返回全部标签。 */
    fun filterSummaries(tags: List<TagSummary>, query: String): List<TagSummary> =
        tags.filter { tag -> matchesQuery(tag.name, query) }

    /** 校验合并参数：先判来源与目标相同，再按标签列表检查来源与目标是否存在。 */
    fun validateMerge(sourceId: Long, targetId: Long, tags: List<TagSummary>): TagMergeError? {
        if (sourceId == targetId) return TagMergeError.SAME_TAG
        if (tags.none { tag -> tag.id == sourceId }) return TagMergeError.SOURCE_NOT_FOUND
        if (tags.none { tag -> tag.id == targetId }) return TagMergeError.TARGET_NOT_FOUND
        return null
    }

    fun mergeErrorMessage(error: TagMergeError): String = when (error) {
        TagMergeError.SAME_TAG -> UserFacingText.string(DomainStringKey.TAG_MERGE_ERROR_SAME)
        TagMergeError.SOURCE_NOT_FOUND -> UserFacingText.string(DomainStringKey.TAG_MERGE_ERROR_SOURCE_MISSING)
        TagMergeError.TARGET_NOT_FOUND -> UserFacingText.string(DomainStringKey.TAG_MERGE_ERROR_TARGET_MISSING)
    }

    fun mergeDescription(sourceName: String): String =
        UserFacingText.string(DomainStringKey.TAG_MERGE_DESCRIPTION_FORMAT, sourceName)

    /** 可作为合并目标的标签：排除来源自身并保持既有排序。 */
    fun mergeTargets(tags: List<TagSummary>, sourceId: Long): List<TagSummary> =
        tags.filter { tag -> tag.id != sourceId }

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
