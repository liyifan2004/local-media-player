/*
[INPUT]: 依赖同包 ImportFolderTreeNode、MediaFolderTree、MediaSearchPolicy，仅使用 Kotlin 标准库
[OUTPUT]: 导出 FolderTreeSearchRow（节点/深度/是否命中）与 FolderTreeSearchPolicy（normalizeQuery、isSearchActive、matchesNode、visibleRows）
[POS]: domain 层的导入文件夹树搜索纯规则。ImportViewModel 保存查询词，ImportScreen 用 visibleRows 派生含祖先上下文的扁平行列表并保持原有勾选规则；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

data class FolderTreeSearchRow(
    val node: ImportFolderTreeNode,
    val depth: Int,
    val matched: Boolean,
)

object FolderTreeSearchPolicy {
    /** 规范化查询：复用全局搜索的去首尾空白规则。 */
    fun normalizeQuery(query: String): String = MediaSearchPolicy.normalizeQuery(query)

    /** 查询去除首尾空白后非空即处于搜索态；空白返回 false 恢复全量浏览。 */
    fun isSearchActive(query: String): Boolean = normalizeQuery(query).isNotEmpty()

    /**
     * 目录名大小写不敏感子串匹配；查询含「/」时额外按相对路径子串匹配。
     * 空白查询与仅含斜杠的查询不命中任何节点。
     */
    fun matchesNode(node: ImportFolderTreeNode, query: String): Boolean {
        val normalized = normalizeQuery(query)
        if (normalized.isEmpty()) return false
        if (node.name.contains(normalized, ignoreCase = true)) return true
        if (!normalized.contains('/')) return false
        val pathQuery = normalized.trim('/')
        if (pathQuery.isEmpty()) return false
        val path = MediaFolderTree.normalizePath(node.path)
        return path.isNotEmpty() && path.contains(pathQuery, ignoreCase = true)
    }

    /**
     * 将树转为扁平行列表：
     * 空白查询返回全量节点（前序遍历，matched 全为 false）；
     * 非空查询只保留命中节点及其祖先链，祖先行 matched=false 用于展示层级，命中行 matched=true；
     * 父节点仅因名称命中时不自动包含未命中的子节点；多个命中共享的祖先只出现一次。
     */
    fun visibleRows(root: ImportFolderTreeNode, query: String): List<FolderTreeSearchRow> {
        val normalized = normalizeQuery(query)
        val active = normalized.isNotEmpty()
        val output = mutableListOf<FolderTreeSearchRow>()
        collectRows(root, depth = 0, active = active, query = normalized, output = output)
        return output
    }

    private fun collectRows(
        node: ImportFolderTreeNode,
        depth: Int,
        active: Boolean,
        query: String,
        output: MutableList<FolderTreeSearchRow>,
    ): Boolean {
        if (!active) {
            output += FolderTreeSearchRow(node = node, depth = depth, matched = false)
            for (child in node.children) {
                collectRows(child, depth + 1, active = false, query = query, output = output)
            }
            return true
        }
        val insertIndex = output.size
        val matched = matchesNode(node, query)
        var hasIncludedDescendant = false
        for (child in node.children) {
            val childIncluded = collectRows(child, depth + 1, active = true, query = query, output = output)
            if (childIncluded) hasIncludedDescendant = true
        }
        return if (matched || hasIncludedDescendant) {
            output.add(insertIndex, FolderTreeSearchRow(node = node, depth = depth, matched = matched))
            true
        } else {
            false
        }
    }
}
