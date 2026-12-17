/*
[INPUT]: 依赖同包的 MediaType 与 NaturalOrder，仅使用 Kotlin 标准库
[OUTPUT]: 导出 FolderInput、MediaInput、FolderTotalsInput、LibraryTotalsInput、FolderStats、LibraryStats 与 LibraryStatsPolicy（媒体库统计：条目与音视频计数、负数大小夹取、未知文件夹归属、文件夹排序与前 N 截取；compute 逐条目汇总与 computeAggregated 从 SQL 聚合值组装）
[POS]: domain 层的媒体库统计纯规则。SettingsLibraryStatsSection 把 Room 实体映射为 FolderInput 与 MediaInput 后调用 compute，渲染总览与文件夹排行；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/** 统计输入的最小文件夹键；与 data 层实体解耦。 */
data class FolderInput(
    val id: Long,
    val name: String,
)

/** 统计输入的最小媒体键；sizeBytes 为负时按 0 计入。 */
data class MediaInput(
    val folderId: Long,
    val mediaType: MediaType,
    val sizeBytes: Long,
)

/** SQL 聚合输入的总库计数。 */
data class LibraryTotalsInput(
    val totalCount: Int,
    val videoCount: Int,
    val audioCount: Int,
    val totalSizeBytes: Long,
)

/** SQL 聚合输入的单个文件夹汇总。 */
data class FolderTotalsInput(
    val folderId: Long,
    val itemCount: Int,
    val totalSizeBytes: Long,
)

/** 单个已导入文件夹的统计：条目数与大小均已排除负数大小。 */
data class FolderStats(
    val folderId: Long,
    val folderName: String,
    val itemCount: Int,
    val totalSizeBytes: Long,
)

/**
 * 媒体库统计总览。totalCount 与 totalSizeBytes 包含未知 folderId 的条目；
 * folders 只含传入文件夹且已按占用降序、条目数降序、名称自然序、id 升序排序。
 */
data class LibraryStats(
    val totalCount: Int,
    val videoCount: Int,
    val audioCount: Int,
    val totalSizeBytes: Long,
    val folderCount: Int,
    val folders: List<FolderStats>,
) {
    /** 按占用与条目数排序后的前 [limit] 个文件夹；limit 非正时返回空列表。 */
    fun topFolders(limit: Int = LibraryStatsPolicy.TOP_FOLDERS_LIMIT): List<FolderStats> =
        if (limit <= 0) emptyList() else folders.take(limit)
}

object LibraryStatsPolicy {
    const val TOP_FOLDERS_LIMIT: Int = 3

    /**
     * 汇总媒体库统计：重复文件夹 id 保留首次出现；负大小按 0 处理；
     * 未知 folderId 的条目计入总条目数、视频/音频计数与总占用，但不归属任何文件夹。
     */
    fun compute(
        folders: List<FolderInput>,
        items: List<MediaInput>,
    ): LibraryStats {
        val uniqueFolders = LinkedHashMap<Long, FolderInput>()
        for (folder in folders) uniqueFolders.putIfAbsent(folder.id, folder)

        val itemCountByFolder = HashMap<Long, Int>()
        val sizeByFolder = HashMap<Long, Long>()
        var videoCount = 0
        var audioCount = 0
        var totalSizeBytes = 0L
        for (item in items) {
            when (item.mediaType) {
                MediaType.VIDEO -> videoCount++
                MediaType.AUDIO -> audioCount++
            }
            val clampedSize = item.sizeBytes.coerceAtLeast(0L)
            totalSizeBytes += clampedSize
            if (item.folderId in uniqueFolders) {
                itemCountByFolder[item.folderId] = (itemCountByFolder[item.folderId] ?: 0) + 1
                sizeByFolder[item.folderId] = (sizeByFolder[item.folderId] ?: 0L) + clampedSize
            }
        }

        val folderStats = uniqueFolders.values
            .map { folder ->
                FolderStats(
                    folderId = folder.id,
                    folderName = folder.name,
                    itemCount = itemCountByFolder[folder.id] ?: 0,
                    totalSizeBytes = sizeByFolder[folder.id] ?: 0L,
                )
            }
            .sortedWith(
                compareByDescending<FolderStats> { it.totalSizeBytes }
                    .thenByDescending { it.itemCount }
                    .thenComparator { first, second -> NaturalOrder.compare(first.folderName, second.folderName) }
                    .thenBy { it.folderId },
            )

        return LibraryStats(
            totalCount = items.size,
            videoCount = videoCount,
            audioCount = audioCount,
            totalSizeBytes = totalSizeBytes,
            folderCount = uniqueFolders.size,
            folders = folderStats,
        )
    }

    /**
     * 从 SQL 聚合结果组装媒体库统计：文件夹仍按占用降序、条目数降序、名称自然序、id 升序排序，
     * 缺失聚合汇总的文件夹计为 0 条目与 0 字节；重复文件夹 id 保留首次出现，负值按 0 夹取。
     */
    fun computeAggregated(
        folders: List<FolderInput>,
        totals: LibraryTotalsInput,
        folderSummaries: List<FolderTotalsInput>,
    ): LibraryStats {
        val uniqueFolders = LinkedHashMap<Long, FolderInput>()
        for (folder in folders) uniqueFolders.putIfAbsent(folder.id, folder)
        val summaryById = HashMap<Long, FolderTotalsInput>()
        for (summary in folderSummaries) {
            summaryById.putIfAbsent(
                summary.folderId,
                summary.copy(
                    itemCount = summary.itemCount.coerceAtLeast(0),
                    totalSizeBytes = summary.totalSizeBytes.coerceAtLeast(0L),
                ),
            )
        }
        val folderStats = uniqueFolders.values
            .map { folder ->
                val summary = summaryById[folder.id]
                FolderStats(
                    folderId = folder.id,
                    folderName = folder.name,
                    itemCount = summary?.itemCount ?: 0,
                    totalSizeBytes = summary?.totalSizeBytes ?: 0L,
                )
            }
            .sortedWith(
                compareByDescending<FolderStats> { it.totalSizeBytes }
                    .thenByDescending { it.itemCount }
                    .thenComparator { first, second -> NaturalOrder.compare(first.folderName, second.folderName) }
                    .thenBy { it.folderId },
            )
        return LibraryStats(
            totalCount = totals.totalCount.coerceAtLeast(0),
            videoCount = totals.videoCount.coerceAtLeast(0),
            audioCount = totals.audioCount.coerceAtLeast(0),
            totalSizeBytes = totals.totalSizeBytes.coerceAtLeast(0L),
            folderCount = uniqueFolders.size,
            folders = folderStats,
        )
    }
}
