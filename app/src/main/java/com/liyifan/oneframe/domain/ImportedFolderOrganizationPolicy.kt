/*
[INPUT]: 依赖同包 MediaFolderTree（normalizePath、parentDirectory、leafName）
[OUTPUT]: 导出 FolderGroup（parentPath 与组内下标列表）、ImportedFolderOrganizationPolicy（pathKey、parentGroupKey、groupIndices、mergeTargetName 支持传入本地化根名、mergedItemPaths、directChildSubfolderNames、splitItemPaths）
[POS]: domain 层的已导入文件夹分组、合并到父级与拆分子文件夹纯路径规则。ui/home 与 MediaRepository 共用，不依赖 Android。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

data class FolderGroup(
    val parentPath: String,
    val indices: List<Int>,
)

object ImportedFolderOrganizationPolicy {
    /** 稳定文件路径键：导入文件夹 sourcePath 与条目 relativePath 拼接，合并/拆分后保持不变。 */
    fun pathKey(folderSourcePath: String, relativePath: String): String {
        val folder = MediaFolderTree.normalizePath(folderSourcePath)
        val relative = MediaFolderTree.normalizePath(relativePath)
        return when {
            folder.isEmpty() -> relative
            relative.isEmpty() -> folder
            else -> "$folder/$relative"
        }
    }

    fun parentGroupKey(sourcePath: String): String =
        MediaFolderTree.parentDirectory(sourcePath)

    fun mergeTargetName(
        parentPath: String,
        rootName: String = MediaFolderTree.STORAGE_ROOT_NAME,
    ): String {
        val normalized = MediaFolderTree.normalizePath(parentPath)
        return if (normalized.isEmpty()) rootName else MediaFolderTree.leafName(normalized)
    }

    /** 按父级路径分组，组和组内下标保持首次出现顺序。 */
    fun groupIndices(sourcePaths: List<String>): List<FolderGroup> {
        val order = LinkedHashMap<String, MutableList<Int>>()
        sourcePaths.forEachIndexed { index, sourcePath ->
            val key = parentGroupKey(sourcePath)
            order.getOrPut(key) { mutableListOf() }.add(index)
        }
        return order.map { (parentPath, indices) -> FolderGroup(parentPath, indices) }
    }

    /** 把子文件夹条目路径换算为归入父级文件夹后的相对路径与父路径。 */
    fun mergedItemPaths(
        parentSourcePath: String,
        childSourcePath: String,
        relativePath: String,
        parentPath: String,
    ): Pair<String, String> {
        val parent = MediaFolderTree.normalizePath(parentSourcePath)
        val child = MediaFolderTree.normalizePath(childSourcePath)
        val prefix = when {
            parent.isEmpty() -> child
            child == parent -> ""
            child.startsWith("$parent/") -> child.removePrefix("$parent/").trim('/')
            else -> MediaFolderTree.leafName(child)
        }
        val relative = MediaFolderTree.normalizePath(relativePath)
        val itemParent = MediaFolderTree.normalizePath(parentPath)
        val newRelative = listOf(prefix, relative).filter { it.isNotEmpty() }.joinToString("/")
        val newParent = listOf(prefix, itemParent).filter { it.isNotEmpty() }.joinToString("/")
        return newRelative to newParent
    }

    /** 从媒体相对路径中提取直接子文件夹名（第一段目录），按自然序返回。 */
    fun directChildSubfolderNames(relativePaths: List<String>): List<String> {
        val names = relativePaths.mapNotNull { path ->
            val normalized = MediaFolderTree.normalizePath(path)
            val slash = normalized.indexOf('/')
            if (slash > 0) normalized.substring(0, slash) else null
        }.distinct()
        return names.sortedWith { first, second -> NaturalOrder.compare(first, second) }
    }

    /** 判断条目是否属于指定直接子文件夹，并返回拆分后的相对路径与父路径。 */
    fun splitItemPaths(
        childName: String,
        relativePath: String,
        parentPath: String,
    ): Pair<String, String>? {
        val relative = MediaFolderTree.normalizePath(relativePath)
        if (!relative.startsWith("$childName/")) return null
        val newRelative = relative.removePrefix("$childName/").trim('/')
        val itemParent = MediaFolderTree.normalizePath(parentPath)
        val newParent = when {
            itemParent == childName -> ""
            itemParent.startsWith("$childName/") -> itemParent.removePrefix("$childName/").trim('/')
            else -> ""
        }
        return newRelative to newParent
    }
}
