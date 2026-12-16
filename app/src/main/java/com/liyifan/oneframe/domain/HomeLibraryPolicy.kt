/*
[INPUT]: 依赖同包的 MediaType，仅使用 Kotlin 标准库
[OUTPUT]: 导出 HomePlayedKey、HomeFavoriteKey、FavoriteFolderGroup、HomeSection 与 HomeLibraryPolicy（首页区块顺序与可见性、空态判断、最近播放排序截断、收藏展示标签与按文件夹分组）
[POS]: domain 层的首页纯规则。HomeViewModel 用 recentlyPlayedIds 生成最近播放列表，HomeScreen 用 visibleSections 决定区块与空态，收藏卡片用 favoriteMetaLabel 展示目录与类型；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/** 最近播放排序所需的最小键；与 data 层实体解耦。 */
data class HomePlayedKey(
    val id: Long,
    val lastPlayedAt: Long?,
)

/** 收藏卡片展示所需的最小键；folderName 由调用方从导入文件夹映射。 */
data class HomeFavoriteKey(
    val id: Long,
    val folderId: Long,
    val folderName: String,
    val parentPath: String,
    val mediaType: MediaType,
)

/** 按导入文件夹归并的收藏条目组。 */
data class FavoriteFolderGroup(
    val folderId: Long,
    val folderName: String,
    val itemIds: List<Long>,
)

/** 首页自上而下的内容区块。 */
enum class HomeSection {
    CONTINUE_HERO,
    RECENTLY_PLAYED,
    FAVORITES,
    FOLDERS,
}

object HomeLibraryPolicy {
    const val RECENT_PLAYED_LIMIT: Int = 10

    /** 首页区块自上而下的唯一顺序：继续观看、最近播放、我的收藏、已导入文件夹。 */
    val sectionOrder: List<HomeSection> = listOf(
        HomeSection.CONTINUE_HERO,
        HomeSection.RECENTLY_PLAYED,
        HomeSection.FAVORITES,
        HomeSection.FOLDERS,
    )

    /**
     * 最近播放条目 id 列表：过滤未播放条目，按 lastPlayedAt 倒序、id 倒序兜底，
     * 截断到 [limit]；limit 非正时返回空列表。
     */
    fun recentlyPlayedIds(
        items: List<HomePlayedKey>,
        limit: Int = RECENT_PLAYED_LIMIT,
    ): List<Long> {
        if (limit <= 0) return emptyList()
        return items
            .filter { it.lastPlayedAt != null }
            .sortedWith(
                compareByDescending<HomePlayedKey> { it.lastPlayedAt ?: Long.MIN_VALUE }
                    .thenByDescending { it.id },
            )
            .take(limit)
            .map { it.id }
    }

    /** 区块可见性：继续观看需有卡片，最近播放需非空，收藏需非空，文件夹需非空。 */
    fun isSectionVisible(
        section: HomeSection,
        hasContinueCard: Boolean,
        recentlyPlayedCount: Int,
        favoriteCount: Int,
        folderCount: Int,
    ): Boolean = when (section) {
        HomeSection.CONTINUE_HERO -> hasContinueCard
        HomeSection.RECENTLY_PLAYED -> recentlyPlayedCount > 0
        HomeSection.FAVORITES -> favoriteCount > 0
        HomeSection.FOLDERS -> folderCount > 0
    }

    /** 按 [sectionOrder] 返回当前可见区块。 */
    fun visibleSections(
        hasContinueCard: Boolean,
        recentlyPlayedCount: Int,
        favoriteCount: Int,
        folderCount: Int,
    ): List<HomeSection> = sectionOrder.filter { section ->
        isSectionVisible(
            section = section,
            hasContinueCard = hasContinueCard,
            recentlyPlayedCount = recentlyPlayedCount,
            favoriteCount = favoriteCount,
            folderCount = folderCount,
        )
    }

    /** 首页无任何可见区块时进入导入引导空态。 */
    fun isHomeEmpty(
        hasContinueCard: Boolean,
        recentlyPlayedCount: Int,
        favoriteCount: Int,
        folderCount: Int,
    ): Boolean = visibleSections(
        hasContinueCard = hasContinueCard,
        recentlyPlayedCount = recentlyPlayedCount,
        favoriteCount = favoriteCount,
        folderCount = folderCount,
    ).isEmpty()

    /** 收藏卡片所在目录标签：文件夹名优先，拼接相对目录；两者皆空回落「媒体库」。 */
    fun favoriteLocationLabel(folderName: String, parentPath: String): String {
        val folder = folderName.trim()
        val path = parentPath.trim().trim('/', '\\')
        return when {
            folder.isEmpty() && path.isEmpty() -> "媒体库"
            path.isEmpty() -> folder
            folder.isEmpty() -> path
            else -> "$folder / $path"
        }
    }

    fun favoriteTypeLabel(mediaType: MediaType): String = when (mediaType) {
        MediaType.VIDEO -> "视频"
        MediaType.AUDIO -> "音频"
    }

    /** 收藏卡片元信息：所在目录 · 媒体类型。 */
    fun favoriteMetaLabel(
        folderName: String,
        parentPath: String,
        mediaType: MediaType,
    ): String = "${favoriteLocationLabel(folderName, parentPath)} · ${favoriteTypeLabel(mediaType)}"

    /** 按 folderId 分组，分组按首次出现顺序排列，组内保持输入顺序。 */
    fun groupFavoritesByFolder(favorites: List<HomeFavoriteKey>): List<FavoriteFolderGroup> {
        val itemIdsByFolder = LinkedHashMap<Long, MutableList<Long>>()
        val folderNames = LinkedHashMap<Long, String>()
        favorites.forEach { favorite ->
            itemIdsByFolder.getOrPut(favorite.folderId) { mutableListOf() }.add(favorite.id)
            folderNames.putIfAbsent(favorite.folderId, favorite.folderName)
        }
        return itemIdsByFolder.map { (folderId, itemIds) ->
            FavoriteFolderGroup(
                folderId = folderId,
                folderName = folderNames[folderId].orEmpty(),
                itemIds = itemIds,
            )
        }
    }
}
