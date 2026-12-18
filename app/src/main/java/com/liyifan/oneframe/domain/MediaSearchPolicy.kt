/*
[INPUT]: 依赖同包 MediaType、MediaBrowsePolicy、MediaWatchStatusPolicy、MediaSortField、SortDirection、MediaSortKey 与 Kotlin/Java 标准库 Locale
[OUTPUT]: 导出 MatchRange（UTF-16 char 半开命中区间）与 MediaSearchFilter（全部/视频/音频/未看完/仅收藏）及 MediaSearchPolicy（查询规范化与 MAX_QUERY_LENGTH=200 截断、词元拆分 tokenizeQuery 与 MAX_QUERY_TOKENS=8、LIKE 转义、FTS4 MATCH 表达式构造 buildFtsMatchExpression 与词元适用判定 MIN_FTS_TOKEN_LENGTH/isFtsEligibleToken、查询匹配、关键词匹配区间 matchRanges、单项与组合筛选判定、目录位置标签、搜索历史规范化/长度上限/去重/限制条数/删除与转义编解码（总长 MAX_HISTORY_STORAGE_LENGTH=4096）、默认排序常量 DEFAULT_SORT_FIELD/DEFAULT_SORT_DIRECTION 与排序纯函数 sortSearchResults）
[POS]: domain 层的搜索规则纯函数。isUnfinished 委托 MediaWatchStatusPolicy 表示仅观看中；搜索筛选 UNFINISHED 排除已看完并包含未看零进度条目。MediaRepository 用 tokenizeQuery 拆分多词 AND 查询，优先用 buildFtsMatchExpression 构造单条 FTS4 MATCH 前缀表达式（多词空格隐式 AND、词元双引号包裹并转义引号、非 ASCII 或过短或纯特殊词元返回 null），不适用或 FTS 抛错时回退对每词生成 LIKE 模式；用单项与组合 matchesFilter 叠加类型、未播完、仅收藏与标签筛选结果，经 sortSearchResults 先筛选后按目录浏览规则排序，用 buildLocationLabel 生成结果路径标签，用搜索历史规则维护最近搜索；HighlightedText 用 matchRanges 高亮标题与文件名命中片段；matchesQuery 按词元 AND 语义判定标题或文件名命中；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.util.Locale

enum class MediaSearchFilter {
    ALL,
    VIDEO,
    AUDIO,
    UNFINISHED,
    FAVORITES,
}

/** 文本命中区间：[start, end) 为原始字符串的 UTF-16 char 索引半开区间。 */
data class MatchRange(
    val start: Int,
    val end: Int,
)

object MediaSearchPolicy {
    const val DEFAULT_HISTORY_LIMIT: Int = 10

    /** 查询与单条搜索历史的最大长度（UTF-16 字符），超长输入在规范化时截断。 */
    const val MAX_QUERY_LENGTH: Int = 200

    /** 搜索历史编码后的总存储长度上限，超限时丢弃较早条目。 */
    const val MAX_HISTORY_STORAGE_LENGTH: Int = 4_096

    /** 多词查询的词元上限：限制 FTS 表达式词元数与 LIKE 回退查询次数（N ≤ 8）。 */
    const val MAX_QUERY_TOKENS: Int = 8

    /** FTS 前缀搜索的单个词元最小码点长度；短于该长度回退 LIKE 子串搜索。 */
    const val MIN_FTS_TOKEN_LENGTH: Int = 2

    val DEFAULT_SORT_FIELD: MediaSortField = MediaSortField.NAME
    val DEFAULT_SORT_DIRECTION: SortDirection = SortDirection.ASC

    /**
     * 搜索结果排序：调用方先完成筛选，再对保留条目排序。
     * 主键比较复用 MediaBrowsePolicy.compareMedia；主键相等时按文件名自然序升序与 id 升序兜底，不随方向反转。
     */
    fun <T> sortSearchResults(
        items: List<T>,
        field: MediaSortField = DEFAULT_SORT_FIELD,
        direction: SortDirection = DEFAULT_SORT_DIRECTION,
        toSortKey: (T) -> MediaSortKey,
    ): List<T> = items.sortedWith { first, second ->
        MediaBrowsePolicy.compareMedia(
            first = toSortKey(first),
            second = toSortKey(second),
            field = field,
            direction = direction,
        )
    }

    fun normalizeQuery(query: String): String = query.trim().take(MAX_QUERY_LENGTH)

    /**
     * 将查询按任意空白（空格、制表符、换行等）拆分为词元列表。
     * 丢弃空词元，按大小写不敏感（Locale.ROOT）去重并保留首次出现的顺序与原始大小写，
     * 最多保留前 [MAX_QUERY_TOKENS] 个词元；空或纯空白查询返回空列表。
     */
    fun tokenizeQuery(query: String): List<String> {
        val normalized = normalizeQuery(query)
        if (normalized.isEmpty()) return emptyList()
        val tokens = ArrayList<String>(MAX_QUERY_TOKENS)
        val seen = HashSet<String>(MAX_QUERY_TOKENS)
        for (token in splitTokens(normalized)) {
            if (tokens.size >= MAX_QUERY_TOKENS) break
            if (seen.add(token.uppercase(Locale.ROOT))) tokens.add(token)
        }
        return tokens
    }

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

    /**
     * 构造 FTS4 MATCH 表达式：按 [tokenizeQuery] 拆词去重后，每个词元用双引号包裹（内部 " 双写转义），
     * 末尾追加 * 前缀通配，多词元以空格连接（FTS 隐式 AND）。
     * 以下场景返回 null，由调用方回退 LIKE 搜索以保证既有语义：
     * 空白查询；任一词元码点数小于 [MIN_FTS_TOKEN_LENGTH]；任一词元不含 ASCII 字母或数字（仅特殊字符）；
     * 任一词元含非 ASCII 字符（unicode61 分词边界无法保证子串语义一致）。
     */
    fun buildFtsMatchExpression(query: String): String? {
        val tokens = tokenizeQuery(query)
        if (tokens.isEmpty()) return null
        if (tokens.any { !isFtsEligibleToken(it) }) return null
        return tokens.joinToString(separator = " ") { token ->
            val escaped = token.replace("\"", "\"\"")
            "\"$escaped\"*"
        }
    }

    /** 判断单个词元是否适合交给 FTS4 unicode61 前缀匹配。 */
    fun isFtsEligibleToken(token: String): Boolean {
        if (token.codePointCount(0, token.length) < MIN_FTS_TOKEN_LENGTH) return false
        if (!token.all { it.code < 0x80 }) return false
        return token.any { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }
    }

    /**
     * 多词 AND 语义：所有词元均需在标题或文件名任一字段命中（每个词元独立命中任一字段），
     * 顺序与位置不限，不区分大小写；空白查询不命中。单词查询退化为单次子串匹配。
     */
    fun matchesQuery(title: String, fileName: String, query: String): Boolean {
        val tokens = tokenizeQuery(query)
        if (tokens.isEmpty()) return false
        return tokens.all { token ->
            title.contains(token, ignoreCase = true) ||
                fileName.contains(token, ignoreCase = true)
        }
    }

    /**
     * 返回文本中命中查询的区间列表，区间按 start 升序且互不重叠、不相邻。
     * 查询按空白拆分为多个词元，各词元按 Locale.ROOT 不区分大小写匹配所有不重叠出现；
     * 区间边界落在原始字符串的完整码点上，不切割代理对。
     */
    fun matchRanges(text: String, query: String): List<MatchRange> {
        if (text.isEmpty()) return emptyList()
        val normalized = normalizeQuery(query)
        if (normalized.isEmpty()) return emptyList()
        val tokens = splitTokens(normalized)
        if (tokens.isEmpty()) return emptyList()
        val foldedText = foldWithOrigins(text)
        val ranges = mutableListOf<MatchRange>()
        for (token in tokens) {
            val foldedToken = token.uppercase(Locale.ROOT)
            if (foldedToken.isEmpty()) continue
            var searchFrom = 0
            val maxStart = foldedText.value.length - foldedToken.length
            while (searchFrom <= maxStart) {
                val found = foldedText.value.indexOf(foldedToken, searchFrom)
                if (found < 0) break
                val lastIndex = found + foldedToken.length - 1
                ranges.add(
                    MatchRange(
                        start = foldedText.originStarts[found],
                        end = foldedText.originEnds[lastIndex],
                    ),
                )
                searchFrom = found + foldedToken.length
            }
        }
        return mergeRanges(ranges)
    }

    private fun splitTokens(normalized: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        for (char in normalized) {
            if (char.isWhitespace()) {
                if (current.isNotEmpty()) {
                    tokens.add(current.toString())
                    current.clear()
                }
            } else {
                current.append(char)
            }
        }
        if (current.isNotEmpty()) tokens.add(current.toString())
        return tokens
    }

    private fun foldWithOrigins(text: String): FoldedText {
        val builder = StringBuilder(text.length)
        val starts = ArrayList<Int>(text.length)
        val ends = ArrayList<Int>(text.length)
        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            val charCount = Character.charCount(codePoint)
            val folded = text.substring(index, index + charCount).uppercase(Locale.ROOT)
            repeat(folded.length) {
                starts.add(index)
                ends.add(index + charCount)
            }
            builder.append(folded)
            index += charCount
        }
        return FoldedText(
            value = builder.toString(),
            originStarts = starts.toIntArray(),
            originEnds = ends.toIntArray(),
        )
    }

    private fun mergeRanges(ranges: List<MatchRange>): List<MatchRange> {
        if (ranges.isEmpty()) return emptyList()
        val sorted = ranges.sortedBy { it.start }
        val merged = ArrayList<MatchRange>(sorted.size)
        for (range in sorted) {
            if (range.end <= range.start) continue
            val last = merged.lastOrNull()
            if (last != null && range.start <= last.end) {
                merged[merged.lastIndex] = MatchRange(last.start, maxOf(last.end, range.end))
            } else {
                merged.add(range)
            }
        }
        return merged
    }

    private class FoldedText(
        val value: String,
        val originStarts: IntArray,
        val originEnds: IntArray,
    )

    /** 未看完统一委托 MediaWatchStatusPolicy：仅观看中状态算未看完，零进度视为未看或已看完。 */
    fun isUnfinished(
        positionMs: Long,
        durationMs: Long,
        lastPlayedAt: Long? = null,
    ): Boolean = MediaWatchStatusPolicy.isUnfinished(positionMs, durationMs, lastPlayedAt)

    /**
     * 单项筛选：FAVORITES 只匹配已收藏；其余维度互斥单选。
     * UNFINISHED 表示「未播完」：包含未看零进度与观看中条目，排除已达片尾阈值或自然播完归零的已看完条目。
     */
    fun matchesFilter(
        mediaType: MediaType,
        positionMs: Long,
        durationMs: Long,
        filter: MediaSearchFilter,
        isFavorite: Boolean = false,
        lastPlayedAt: Long? = null,
    ): Boolean = when (filter) {
        MediaSearchFilter.ALL -> true
        MediaSearchFilter.VIDEO -> mediaType == MediaType.VIDEO
        MediaSearchFilter.AUDIO -> mediaType == MediaType.AUDIO
        MediaSearchFilter.UNFINISHED ->
            !MediaWatchStatusPolicy.isWatched(positionMs, durationMs, lastPlayedAt)
        MediaSearchFilter.FAVORITES -> isFavorite
    }

    /**
     * 组合筛选：单选 filter、仅收藏开关与标签允许集合可叠加。
     * allowedMediaIds 为 null 表示不做标签筛选；空集合表示不匹配任何媒体。
     */
    fun matchesFilter(
        mediaId: Long,
        mediaType: MediaType,
        positionMs: Long,
        durationMs: Long,
        isFavorite: Boolean,
        filter: MediaSearchFilter,
        favoritesOnly: Boolean = false,
        allowedMediaIds: Set<Long>? = null,
        lastPlayedAt: Long? = null,
    ): Boolean {
        if (
            !matchesFilter(
                mediaType = mediaType,
                positionMs = positionMs,
                durationMs = durationMs,
                filter = filter,
                isFavorite = isFavorite,
                lastPlayedAt = lastPlayedAt,
            )
        ) {
            return false
        }
        if (favoritesOnly && !isFavorite) return false
        return MediaBrowsePolicy.matchesTag(mediaId, allowedMediaIds)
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

    /** 搜索历史条目规范化：去首尾空白并按 MAX_QUERY_LENGTH 截断，空白输入返回 null。 */
    fun normalizeHistoryQuery(raw: String): String? {
        val normalized = raw.trim().take(MAX_QUERY_LENGTH)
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

    /** 将历史条目编码为单行转义文本（换行分隔，反斜杠与换行转义），总长度不超过 MAX_HISTORY_STORAGE_LENGTH。 */
    fun encodeHistory(history: List<String>): String {
        val entries = history.mapNotNull(::normalizeHistoryQuery)
            .distinctBy { it.lowercase() }
            .map(::escapeHistoryEntry)
        val builder = StringBuilder()
        for (entry in entries) {
            val addedLength = if (builder.isEmpty()) entry.length else entry.length + 1
            if (builder.length + addedLength > MAX_HISTORY_STORAGE_LENGTH) break
            if (builder.isNotEmpty()) builder.append('\n')
            builder.append(entry)
        }
        return builder.toString()
    }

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
