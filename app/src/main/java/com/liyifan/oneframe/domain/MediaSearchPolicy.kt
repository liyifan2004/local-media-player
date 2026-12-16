/*
[INPUT]: 依赖同包 MediaType
[OUTPUT]: 导出 MediaSearchFilter（全部/视频/音频/未看完）与 MediaSearchPolicy（查询规范化、LIKE 转义、查询匹配、筛选判定、目录位置标签）
[POS]: domain 层的搜索规则纯函数。SearchViewModel 用 normalizeQuery 与 buildLikePattern 构造查询，用 matchesFilter 筛选结果，用 buildLocationLabel 生成结果路径标签；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

enum class MediaSearchFilter {
    ALL,
    VIDEO,
    AUDIO,
    UNFINISHED,
}

object MediaSearchPolicy {
    fun normalizeQuery(query: String): String = query.trim()

    /** 转义 SQLite LIKE 通配符，使关键词按字面量匹配。 */
    fun escapeLikePattern(query: String): String = buildString(query.length) {
        for (char in query) {
            if (char == '\\' || char == '%' || char == '_') append('\\')
            append(char)
        }
    }

    /** 生成前后通配的 LIKE 模式；空白查询返回 null，调用方不得发起查询。 */
    fun buildLikePattern(query: String): String? {
        val normalized = normalizeQuery(query)
        if (normalized.isEmpty()) return null
        return "%${escapeLikePattern(normalized)}%"
    }

    /** 标题或文件名任一包含关键词即命中，不区分大小写；空白查询不命中。 */
    fun matchesQuery(title: String, fileName: String, query: String): Boolean {
        val normalized = normalizeQuery(query)
        if (normalized.isEmpty()) return false
        return title.contains(normalized, ignoreCase = true) ||
            fileName.contains(normalized, ignoreCase = true)
    }

    /** 有已保存进度且未到片尾视为未看完；时长未知时只要进度大于 0 即视为未看完。 */
    fun isUnfinished(positionMs: Long, durationMs: Long): Boolean =
        positionMs > 0L && (durationMs <= 0L || positionMs < durationMs)

    fun matchesFilter(
        mediaType: MediaType,
        positionMs: Long,
        durationMs: Long,
        filter: MediaSearchFilter,
    ): Boolean = when (filter) {
        MediaSearchFilter.ALL -> true
        MediaSearchFilter.VIDEO -> mediaType == MediaType.VIDEO
        MediaSearchFilter.AUDIO -> mediaType == MediaType.AUDIO
        MediaSearchFilter.UNFINISHED -> isUnfinished(positionMs, durationMs)
    }

    /** 组合导入文件夹名与相对目录路径作为结果所在位置标签。 */
    fun buildLocationLabel(folderName: String, parentPath: String): String {
        val folder = folderName.trim()
        val parent = parentPath.trim().trim('/')
        return when {
            folder.isEmpty() && parent.isEmpty() -> "根目录"
            folder.isEmpty() -> parent
            parent.isEmpty() -> folder
            else -> "$folder / $parent"
        }
    }
}
