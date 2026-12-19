/*
[INPUT]: 依赖同包 MediaItemDao、MediaItemEntity、MediaRepository；依赖 domain.MediaSearchPolicy
[OUTPUT]: 导出 internal 类 MediaSearchDelegate（searchItems、getSiblings）
[POS]: data 层媒体查询委托。多词 AND 子串搜索经 tokenizeQuery/buildLikePattern 生成 LIKE 模式，先调用 searchIdsByPatterns 只取 id，再按 ITEM_QUERY_CHUNK_SIZE 分块调用 getByIds 并按 id 原顺序还原实体；兄弟条目查询按 folderId、parentPath 与 mediaType 过滤；空白查询直接返回空列表不访问数据库。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.MediaSearchPolicy

internal class MediaSearchDelegate(
    private val mediaItemDao: MediaItemDao,
) {
    /**
     * 多词 AND 子串搜索：标题或文件名需同时包含全部词元（顺序与位置不限，不区分大小写），排除隐藏条目。
     * 空白查询直接返回空列表，不访问数据库。
     * 每个词元经 MediaSearchPolicy.buildLikePattern 生成 LIKE 模式，未使用的槽位传匹配全部的模式 `%`，
     * 经 MediaItemDao.searchIdsByPatterns 单次查询按 addedAt、id 倒序取 id，再分块批量取实体并按 id 顺序还原。
     */
    suspend fun searchItems(query: String): List<MediaItemEntity> {
        val tokens = MediaSearchPolicy.tokenizeQuery(query)
        if (tokens.isEmpty()) return emptyList()
        val patterns = tokens.map { token ->
            MediaSearchPolicy.buildLikePattern(token) ?: return emptyList()
        }
        val padded = List(MediaSearchPolicy.MAX_QUERY_TOKENS) { index ->
            patterns.getOrElse(index) { SEARCH_MATCH_ALL_PATTERN }
        }
        val orderedIds = mediaItemDao.searchIdsByPatterns(
            pattern1 = padded[0],
            pattern2 = padded[1],
            pattern3 = padded[2],
            pattern4 = padded[3],
            pattern5 = padded[4],
            pattern6 = padded[5],
            pattern7 = padded[6],
            pattern8 = padded[7],
        )
        if (orderedIds.isEmpty()) return emptyList()
        val byId = HashMap<Long, MediaItemEntity>(orderedIds.size)
        for (chunk in orderedIds.chunked(MediaRepository.ITEM_QUERY_CHUNK_SIZE)) {
            mediaItemDao.getByIds(chunk).forEach { item -> byId[item.id] = item }
        }
        return buildList(orderedIds.size) {
            for (id in orderedIds) {
                byId[id]?.let(::add)
            }
        }
    }

    suspend fun getSiblings(item: MediaItemEntity): List<MediaItemEntity> = mediaItemDao.getSiblings(
        folderId = item.folderId,
        parentPath = item.parentPath,
        mediaType = item.mediaType,
    )

    private companion object {
        const val SEARCH_MATCH_ALL_PATTERN = "%"
    }
}
