/*
[INPUT]: 依赖同包 MediaSearchPolicy 与 RelativeFolderTree，仅使用 Kotlin 标准库
[OUTPUT]: 导出 FolderSearchPolicy（目录内搜索查询规范化与激活判定、关键词匹配、直属/递归目录归属判定、组合匹配）
[POS]: domain 层的目录内搜索纯规则。FolderViewModel 用 isSearchActive 判定搜索态，用 matches 过滤当前目录或递归子目录媒体；复用 MediaSearchPolicy 查询匹配与 RelativeFolderTree 路径规范化；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

object FolderSearchPolicy {
    /** 规范化查询：复用全局搜索的去首尾空白规则。 */
    fun normalizeQuery(query: String): String = MediaSearchPolicy.normalizeQuery(query)

    /** 查询去除首尾空白后非空即处于搜索态；空白返回 false 回退正常浏览。 */
    fun isSearchActive(query: String): Boolean = normalizeQuery(query).isNotEmpty()

    /** 空白查询视为不过滤；非空查询复用标题与文件名不区分大小写匹配。 */
    fun matchesKeyword(title: String, fileName: String, query: String): Boolean {
        if (!isSearchActive(query)) return true
        return MediaSearchPolicy.matchesQuery(title, fileName, query)
    }

    /**
     * 相对目录归属判定：
     * 直属模式仅匹配规范化后与当前目录相同的 parentPath；
     * 递归模式匹配当前目录及所有后代目录，使用「当前目录/」前缀避免 dir 误匹配 directory2；
     * 空当前目录表示导入文件夹根目录，递归包含全部目录，非递归仅匹配根目录直属媒体。
     */
    fun belongsToDirectory(parentPath: String, currentPath: String, recursive: Boolean): Boolean {
        val parent = RelativeFolderTree.normalizePath(parentPath)
        val current = RelativeFolderTree.normalizePath(currentPath)
        if (parent == current) return true
        if (!recursive) return false
        if (current.isEmpty()) return true
        return parent.startsWith("$current/")
    }

    /** 同时满足目录归属与关键词匹配；空白查询保留目录归属过滤。 */
    fun matches(
        title: String,
        fileName: String,
        parentPath: String,
        currentPath: String,
        query: String,
        recursive: Boolean,
    ): Boolean = belongsToDirectory(parentPath, currentPath, recursive) &&
        matchesKeyword(title, fileName, query)
}
