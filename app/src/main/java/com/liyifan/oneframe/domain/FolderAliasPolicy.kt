/*
[INPUT]: 依赖 Kotlin 标准库；复用同包 MediaFolderTree 的路径规范化与末段提取；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 FolderAliasError、FolderAliasPolicy（normalizeAlias、validateAlias、aliasErrorMessage、displayName 支持传入本地化回退名、isRootFolder、renameSuccessMessage 与经 UserFacingText 读取资源的回退/提示属性）
[POS]: domain 层的导入文件夹显示名称纯规则。MediaRepository 校验并规范化重命名输入，HomeViewModel 映射结果文案，HomeDialogs 实时校验，HomeComponents 与 HomeScreen 展示显示名；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

enum class FolderAliasError {
    EMPTY,
    TOO_LONG,
    INVALID_CHARACTER,
}

object FolderAliasPolicy {
    const val MAX_ALIAS_CODE_POINTS: Int = 40
    val FALLBACK_NAME: String get() = UserFacingText.string(DomainStringKey.UNTITLED_FOLDER)
    val MESSAGE_FOLDER_MISSING: String get() = UserFacingText.string(DomainStringKey.FOLDER_MISSING)
    val MESSAGE_RENAME_FAILED: String get() = UserFacingText.string(DomainStringKey.FOLDER_RENAME_FAILED)

    /** 去首尾空白并把连续空白（空格、Tab、换行）折叠为单个空格；保留中文与 Emoji。 */
    fun normalizeAlias(raw: String): String {
        val builder = StringBuilder(raw.length)
        var pendingSpace = false
        for (char in raw) {
            if (char.isWhitespace()) {
                if (builder.isNotEmpty()) pendingSpace = true
            } else {
                if (pendingSpace) {
                    builder.append(' ')
                    pendingSpace = false
                }
                builder.append(char)
            }
        }
        return builder.toString()
    }

    /** 校验原始输入：先规范化，再检查空串、控制字符/斜杠，最后按码点限制长度。 */
    fun validateAlias(raw: String): FolderAliasError? {
        val normalized = normalizeAlias(raw)
        if (normalized.isEmpty()) return FolderAliasError.EMPTY
        if (normalized.any { char -> char.isISOControl() || char == '/' || char == '\\' }) {
            return FolderAliasError.INVALID_CHARACTER
        }
        if (normalized.codePointCount(0, normalized.length) > MAX_ALIAS_CODE_POINTS) {
            return FolderAliasError.TOO_LONG
        }
        return null
    }

    fun aliasErrorMessage(error: FolderAliasError): String = when (error) {
        FolderAliasError.EMPTY -> UserFacingText.string(DomainStringKey.FOLDER_ALIAS_ERROR_EMPTY)
        FolderAliasError.TOO_LONG -> UserFacingText.string(
            DomainStringKey.FOLDER_ALIAS_ERROR_TOO_LONG_FORMAT,
            MAX_ALIAS_CODE_POINTS,
        )
        FolderAliasError.INVALID_CHARACTER -> UserFacingText.string(
            DomainStringKey.FOLDER_ALIAS_ERROR_INVALID,
        )
    }

    /** 判断是否为导入文件夹中的存储根文件夹：路径规范化后为空。根文件夹不提供重命名入口。 */
    fun isRootFolder(sourcePath: String): Boolean =
        MediaFolderTree.normalizePath(sourcePath.trim()).isEmpty()

    /** 展示名优先非空规范化 storedName；否则回退 sourcePath 末段目录名；再回退「未命名文件夹」。 */
    fun displayName(
        storedName: String,
        sourcePath: String,
        fallbackName: String = UserFacingText.string(DomainStringKey.UNTITLED_FOLDER),
    ): String {
        val stored = normalizeAlias(storedName)
        if (stored.isNotEmpty()) return stored
        val normalizedPath = MediaFolderTree.normalizePath(sourcePath.trim())
        if (normalizedPath.isNotEmpty()) {
            val leaf = MediaFolderTree.leafName(normalizedPath)
            if (leaf.isNotBlank()) return leaf
        }
        return fallbackName
    }

    fun renameSuccessMessage(name: String): String = UserFacingText.string(
        DomainStringKey.FOLDER_RENAMED_FORMAT,
        normalizeAlias(name),
    )
}
