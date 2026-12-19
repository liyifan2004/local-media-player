/*
[INPUT]: 依赖同包的 NaturalOrder
[OUTPUT]: 导出 FolderCover、FolderDirectoryNode（含 covers 封面来源列表）与 RelativeFolderTree（按已导入文件夹内的相对路径列出子文件夹及统计，含 normalizePath 与 isWithinDirectory 子树归属判定）
[POS]: domain 层的目录浏览规则。FolderViewModel 用它对媒体条目的 parentPath 集合计算当前目录的直接子文件夹、递归媒体数与子文件夹数；FolderCover 描述子文件夹封面来源的 URI 与是否视频，covers 由调用方填充。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/** 文件夹封面的一个来源条目：媒体 URI 与是否为视频。 */
data class FolderCover(
    val uri: String,
    val isVideo: Boolean,
)

data class FolderDirectoryNode(
    val path: String,
    val name: String,
    val mediaCount: Int,
    val subfolderCount: Int,
    val covers: List<FolderCover> = emptyList(),
)

object RelativeFolderTree {
    fun normalizePath(path: String): String = path.trim('/').let { if (it == ".") "" else it }

    /** 路径是否位于目录自身或其任意子目录下；目录为空串（导入文件夹根）时任何路径都算在内。 */
    fun isWithinDirectory(path: String, directory: String): Boolean {
        val normalizedPath = normalizePath(path)
        val normalizedDirectory = normalizePath(directory)
        if (normalizedDirectory.isEmpty()) return true
        return normalizedPath == normalizedDirectory || normalizedPath.startsWith("$normalizedDirectory/")
    }

    fun parentDirectory(path: String): String {
        val normalized = normalizePath(path)
        return if (normalized.isEmpty()) "" else normalized.substringBeforeLast('/', "")
    }

    fun allDirectoryPaths(parentPaths: List<String>): Set<String> {
        val allDirectories = mutableSetOf<String>()
        for (parent in parentPaths) {
            val normalized = normalizePath(parent)
            if (normalized.isEmpty()) continue
            var prefix = ""
            for (segment in normalized.split('/')) {
                prefix = if (prefix.isEmpty()) segment else "$prefix/$segment"
                allDirectories += prefix
            }
        }
        return allDirectories
    }

    fun childDirectories(parentPaths: List<String>, currentPath: String): List<FolderDirectoryNode> {
        val current = normalizePath(currentPath)
        val normalizedParents = parentPaths.map { normalizePath(it) }
        val allDirectories = allDirectoryPaths(parentPaths)
        return allDirectories
            .filter { parentDirectory(it) == current }
            .map { directory ->
                FolderDirectoryNode(
                    path = directory,
                    name = directory.substringAfterLast('/'),
                    mediaCount = normalizedParents.count { parent ->
                        parent == directory || parent.startsWith("$directory/")
                    },
                    subfolderCount = allDirectories.count { other ->
                        other != directory && other.startsWith("$directory/")
                    },
                )
            }
            .sortedWith { first, second -> NaturalOrder.compare(first.name, second.name) }
    }
}
