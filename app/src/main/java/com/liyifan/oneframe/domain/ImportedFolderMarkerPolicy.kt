/*
[INPUT]: 依赖同包 MediaFolderTree 的 normalizePath，仅使用 Kotlin 标准库；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 ImportedFolderStatus（NONE / EXACT / ANCESTOR_IMPORTED）与 ImportedFolderMarkerPolicy（normalizeImportedPaths、importedStatus、经 UserFacingText 读取资源的 label 与标签属性）
[POS]: domain 层的导入页已导入标记纯规则。ImportViewModel 把已导入 sourcePath 集合写入状态，ImportScreen 与搜索结果用 importedStatus 判断文件夹行标记；无 Android 依赖，大小写敏感与 planImport 一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

enum class ImportedFolderStatus {
    NONE,
    EXACT,
    ANCESTOR_IMPORTED,
}

object ImportedFolderMarkerPolicy {
    val LABEL_EXACT: String get() = UserFacingText.string(DomainStringKey.IMPORT_MARKER_EXACT)
    val LABEL_ANCESTOR: String get() = UserFacingText.string(DomainStringKey.IMPORT_MARKER_ANCESTOR)

    fun normalizeImportedPaths(importedPaths: Set<String>): Set<String> =
        importedPaths.mapTo(mutableSetOf<String>()) { MediaFolderTree.normalizePath(it) }

    /**
     * 判定文件夹相对已导入路径集合的标记状态：
     * 当前路径与某已导入 sourcePath 相同返回 EXACT；
     * 当前路径位于某已导入文件夹之下（含根目录 "" 被导入）返回 ANCESTOR_IMPORTED；
     * 路径段前缀比较保证 Movies 不匹配 Movies2；大小写敏感，首尾斜杠经 normalizePath 归一化。
     */
    fun importedStatus(nodePath: String, importedPaths: Set<String>): ImportedFolderStatus {
        val normalizedNode = MediaFolderTree.normalizePath(nodePath)
        val normalizedImported = normalizeImportedPaths(importedPaths)
        if (normalizedNode in normalizedImported) return ImportedFolderStatus.EXACT
        val underImported = normalizedImported.any { imported ->
            imported.isEmpty() || normalizedNode.startsWith("$imported/")
        }
        return if (underImported) ImportedFolderStatus.ANCESTOR_IMPORTED else ImportedFolderStatus.NONE
    }

    fun label(status: ImportedFolderStatus): String? = when (status) {
        ImportedFolderStatus.EXACT -> LABEL_EXACT
        ImportedFolderStatus.ANCESTOR_IMPORTED -> LABEL_ANCESTOR
        ImportedFolderStatus.NONE -> null
    }
}
