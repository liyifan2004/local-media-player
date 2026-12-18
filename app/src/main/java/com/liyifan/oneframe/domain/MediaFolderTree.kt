/*
[INPUT]: 依赖同包的 MediaCandidate、MediaType、NaturalOrder；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 ImportFolderTreeNode、Breadcrumb、PlannedImportItem、PlannedImportFolder 与 MediaFolderTree（构树、查找、面包屑、勾选归一化、导入计划；STORAGE_ROOT_NAME 经 UserFacingText 读取资源，build、breadcrumbs 与 planImport 支持传入本地化根目录名）
[POS]: domain 层的导入核心规则。ImportViewModel 用它展示系统文件夹层级并生成导入计划；MediaRepository 按计划落库。所有路径为相对存储根的 POSIX 形式（不含首尾斜杠，根为空字符串）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

data class ImportFolderTreeNode(
    val path: String,
    val name: String,
    val directMedia: List<MediaCandidate>,
    val children: List<ImportFolderTreeNode>,
    val recursiveMediaCount: Int,
)

data class Breadcrumb(
    val path: String,
    val label: String,
)

data class PlannedImportItem(
    val candidate: MediaCandidate,
    val relativePath: String,
    val parentPath: String,
    val fileName: String,
)

data class PlannedImportFolder(
    val sourcePath: String,
    val name: String,
    val items: List<PlannedImportItem>,
)

object MediaFolderTree {
    val STORAGE_ROOT_NAME: String get() = UserFacingText.string(DomainStringKey.INTERNAL_STORAGE)

    fun build(
        candidates: List<MediaCandidate>,
        rootName: String = UserFacingText.string(DomainStringKey.INTERNAL_STORAGE),
    ): ImportFolderTreeNode {
        val allDirectories = mutableSetOf("")
        val directMediaByDirectory = mutableMapOf<String, MutableList<MediaCandidate>>()
        for (candidate in candidates) {
            val directory = normalizePath(candidate.directoryPath)
            directMediaByDirectory.getOrPut(directory) { mutableListOf() }.add(candidate)
            allDirectories += directory
            var parent = parentDirectory(directory)
            while (parent.isNotEmpty()) {
                allDirectories += parent
                parent = parentDirectory(parent)
            }
        }
        return buildNode(
            path = "",
            name = rootName,
            allDirectories = allDirectories,
            directMediaByDirectory = directMediaByDirectory,
        )
    }

    fun findNode(root: ImportFolderTreeNode, path: String): ImportFolderTreeNode? {
        val normalized = normalizePath(path)
        if (normalized.isEmpty()) return root
        var current = root
        for (segment in normalized.split('/')) {
            current = current.children.firstOrNull { it.name == segment } ?: return null
        }
        return current
    }

    fun breadcrumbs(
        path: String,
        rootLabel: String = UserFacingText.string(DomainStringKey.INTERNAL_STORAGE),
    ): List<Breadcrumb> {
        val normalized = normalizePath(path)
        val result = mutableListOf(Breadcrumb(path = "", label = rootLabel))
        if (normalized.isEmpty()) return result
        var currentPath = ""
        for (segment in normalized.split('/')) {
            currentPath = if (currentPath.isEmpty()) segment else "$currentPath/$segment"
            result += Breadcrumb(path = currentPath, label = segment)
        }
        return result
    }

    fun normalizePath(path: String): String = path.trim('/').let { if (it == ".") "" else it }

    fun parentDirectory(path: String): String {
        val normalized = normalizePath(path)
        return if (normalized.isEmpty()) "" else normalized.substringBeforeLast('/', "")
    }

    fun leafName(path: String): String = normalizePath(path).substringAfterLast('/')

    fun isSameOrDescendant(path: String, ancestor: String): Boolean {
        val normalizedPath = normalizePath(path)
        val normalizedAncestor = normalizePath(ancestor)
        if (normalizedAncestor.isEmpty()) return true
        return normalizedPath == normalizedAncestor || normalizedPath.startsWith("$normalizedAncestor/")
    }

    /** 去掉被其他已选祖先覆盖的路径，保证选中的文件夹互不嵌套。 */
    fun normalizeSelection(selectedPaths: Set<String>): Set<String> {
        val sorted = selectedPaths.map { normalizePath(it) }.distinct().sortedBy { it.length }
        val result = mutableListOf<String>()
        for (path in sorted) {
            if (result.none { isSameOrDescendant(path, it) }) {
                result += path
            }
        }
        return result.toSet()
    }

    /** 判断路径是否被已选中的严格上级覆盖（用于禁用子级复选框）。 */
    fun isCoveredBySelectedAncestor(path: String, selectedPaths: Set<String>): Boolean {
        val normalized = normalizePath(path)
        return selectedPaths.any { selected ->
            val normalizedSelected = normalizePath(selected)
            normalizedSelected != normalized && isSameOrDescendant(normalized, normalizedSelected)
        }
    }

    fun collectMedia(node: ImportFolderTreeNode): List<MediaCandidate> {
        val result = mutableListOf<MediaCandidate>()
        result += node.directMedia
        for (child in node.children) {
            result += collectMedia(child)
        }
        return result
    }

    fun planImport(
        root: ImportFolderTreeNode,
        selectedPaths: Set<String>,
        rootName: String = root.name,
    ): List<PlannedImportFolder> {
        return normalizeSelection(selectedPaths)
            .sortedWith { first, second -> NaturalOrder.compare(first, second) }
            .mapNotNull { path ->
                val node = findNode(root, path) ?: return@mapNotNull null
                val plannedItems = collectMedia(node)
                    .map { candidate ->
                        val directory = normalizePath(candidate.directoryPath)
                        val relativeDirectory = if (path.isEmpty()) {
                            directory
                        } else {
                            directory.removePrefix(path).trim('/')
                        }
                        val relativePath = if (relativeDirectory.isEmpty()) {
                            candidate.fileName
                        } else {
                            "$relativeDirectory/${candidate.fileName}"
                        }
                        PlannedImportItem(
                            candidate = candidate,
                            relativePath = relativePath,
                            parentPath = relativeDirectory,
                            fileName = candidate.fileName,
                        )
                    }
                    .sortedWith { first, second -> NaturalOrder.compare(first.relativePath, second.relativePath) }
                if (plannedItems.isEmpty()) {
                    null
                } else {
                    PlannedImportFolder(
                        sourcePath = path,
                        name = if (path.isEmpty()) rootName else leafName(path),
                        items = plannedItems,
                    )
                }
            }
    }

    fun countMediaInSubtree(root: ImportFolderTreeNode, selectedPaths: Set<String>): Int {
        return normalizeSelection(selectedPaths).sumOf { path ->
            findNode(root, path)?.recursiveMediaCount ?: 0
        }
    }

    private fun buildNode(
        path: String,
        name: String,
        allDirectories: Set<String>,
        directMediaByDirectory: Map<String, List<MediaCandidate>>,
    ): ImportFolderTreeNode {
        val children = allDirectories
            .filter { it.isNotEmpty() && parentDirectory(it) == path }
            .map { childPath -> childPath to leafName(childPath) }
            .sortedWith { first, second -> NaturalOrder.compare(first.second, second.second) }
            .map { (childPath, childName) ->
                buildNode(childPath, childName, allDirectories, directMediaByDirectory)
            }
        val directMedia = directMediaByDirectory[path].orEmpty()
            .sortedWith { first, second -> NaturalOrder.compare(first.fileName, second.fileName) }
        val recursiveCount = directMedia.size + children.sumOf { it.recursiveMediaCount }
        return ImportFolderTreeNode(
            path = path,
            name = name,
            directMedia = directMedia,
            children = children,
            recursiveMediaCount = recursiveCount,
        )
    }
}
