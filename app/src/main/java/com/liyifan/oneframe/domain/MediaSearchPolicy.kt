/*
[INPUT]: 依赖同包 MediaType
[OUTPUT]: 导出 MediaSearchFilter（全部/视频/音频/未看完）与 MediaSearchPolicy（查询规范化、LIKE 转义、查询匹配、筛选判定、目录位置标签、搜索历史规范化/去重/限制条数/删除与转义编解码）
[POS]: domain 层的搜索规则纯函数。SearchViewModel 用 normalizeQuery 与 buildLikePattern 构造查询，用 matchesFilter 筛选结果，用 buildLocationLabel 生成结果路径标签，用搜索历史规则维护最近搜索；无 Android 依赖，可直接单元测试。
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
    const val DEFAULT_HISTORY_LIMIT: Int = 10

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

    /** 搜索历史条目规范化：去首尾空白，空白输入返回 null。 */
    fun normalizeHistoryQuery(raw: String): String? {
        val normalized = raw.trim()
        return normalized.ifEmpty { null }
    }

    /** 新搜索置顶、不区分大小写去重、截断到 maxItems 条；空白查询不改变历史。 */
    fun updateHistory(
        history: List<String>,
        query: String,
        maxItems: Int = DEFAULT_HISTORY_LIMIT,
    ): List<String> {
        if (maxItems <= 0) return emptyList()
        val normalized = normalizeHistoryQuery(query) ?: return dedupeHistory(history).take(maxItems)
        val remaining = dedupeHistory(history)
            .filterNot { it.equals(normalized, ignoreCase = true) }
        return (listOf(normalized) + remaining).take(maxItems)
    }

    /** 按不区分大小写匹配移除指定历史条目；空白查询不改变历史。 */
    fun removeHistory(history: List<String>, query: String): List<String> {
        val normalized = normalizeHistoryQuery(query) ?: return dedupeHistory(history)
        return dedupeHistory(history)
            .filterNot { it.equals(normalized, ignoreCase = true) }
    }

    /** 将历史条目编码为单行转义文本（换行分隔，反斜杠与换行转义）。 */
    fun encodeHistory(history: List<String>): String =
        history.mapNotNull(::normalizeHistoryQuery)
            .distinctBy { it.lowercase() }
            .joinToString("\n") { escapeHistoryEntry(it) }

    /** 解码 encodeHistory 的输出：坏转义按字面回退，空白条目丢弃并按大小写不敏感去重。 */
    fun decodeHistory(raw: String?): List<String> {
        if (raw.isNullOrEmpty()) return emptyList()
        val entries = mutableListOf<String>()
        val current = StringBuilder()
        var escaped = false
        for (char in raw) {
            when {
                escaped -> {
                    when (char) {
                        'n' -> current.append('\n')
                        'r' -> current.append('\r')
                        '\\' -> current.append('\\')
                        else -> {
                            current.append('\\')
                            current.append(char)
                        }
                    }
                    escaped = false
                }

                char == '\\' -> escaped = true
                char == '\n' -> {
                    entries.add(current.toString())
                    current.clear()
                }

                else -> current.append(char)
            }
        }
        if (escaped) current.append('\\')
        if (current.isNotEmpty()) entries.add(current.toString())
        return dedupeHistory(entries)
    }

    private fun dedupeHistory(history: List<String>): List<String> =
        history.mapNotNull(::normalizeHistoryQuery).distinctBy { it.lowercase() }

    private fun escapeHistoryEntry(entry: String): String = buildString(entry.length) {
        for (char in entry) {
            when (char) {
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                else -> append(char)
            }
        }
    }
}
