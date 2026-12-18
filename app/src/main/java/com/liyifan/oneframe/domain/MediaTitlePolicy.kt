/*
[INPUT]: 依赖 Kotlin 标准库；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 MediaTitleError、MediaTitlePolicy（normalizeTitle、validateTitle、titleErrorMessage、displayTitle 与经 UserFacingText 读取资源的回退/提示属性）
[POS]: domain 层的媒体库显示标题纯规则。MediaRepository 校验并规范化标题更新输入，FolderTitleController 映射结果文案，RenameMediaDialog 实时校验并回退预填文本，目录/搜索结果展示经数据库 title 读取；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

enum class MediaTitleError {
    EMPTY,
    TOO_LONG,
    INVALID_CHARACTER,
}

object MediaTitlePolicy {
    const val MAX_TITLE_CODE_POINTS: Int = 80
    val FALLBACK_TITLE: String get() = UserFacingText.string(DomainStringKey.UNTITLED_MEDIA)
    val MESSAGE_MEDIA_MISSING: String get() = UserFacingText.string(DomainStringKey.TITLE_MEDIA_MISSING)
    val MESSAGE_RENAME_FAILED: String get() = UserFacingText.string(DomainStringKey.TITLE_RENAME_FAILED)
    val MESSAGE_RENAMED: String get() = UserFacingText.string(DomainStringKey.TITLE_RENAMED)

    /** 去首尾空白并把连续空白（空格、Tab、换行）折叠为单个空格；保留中文、Emoji 与斜杠。 */
    fun normalizeTitle(raw: String): String {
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

    /** 校验原始输入：先规范化折叠换行与空白，再检查空串、剩余控制字符，最后按码点限制长度。 */
    fun validateTitle(raw: String): MediaTitleError? {
        val normalized = normalizeTitle(raw)
        if (normalized.isEmpty()) return MediaTitleError.EMPTY
        if (normalized.any { char -> char.isISOControl() }) {
            return MediaTitleError.INVALID_CHARACTER
        }
        if (normalized.codePointCount(0, normalized.length) > MAX_TITLE_CODE_POINTS) {
            return MediaTitleError.TOO_LONG
        }
        return null
    }

    fun titleErrorMessage(error: MediaTitleError): String = when (error) {
        MediaTitleError.EMPTY -> UserFacingText.string(DomainStringKey.TITLE_ERROR_EMPTY)
        MediaTitleError.TOO_LONG -> UserFacingText.string(
            DomainStringKey.TITLE_ERROR_TOO_LONG_FORMAT,
            MAX_TITLE_CODE_POINTS,
        )
        MediaTitleError.INVALID_CHARACTER -> UserFacingText.string(DomainStringKey.TITLE_ERROR_INVALID)
    }

    /** 展示标题优先非空规范化 title；否则规范化 fileName；再否则「未命名媒体」。 */
    fun displayTitle(title: String, fileName: String): String {
        val normalizedTitle = normalizeTitle(title)
        if (normalizedTitle.isNotEmpty()) return normalizedTitle
        val normalizedFileName = normalizeTitle(fileName)
        if (normalizedFileName.isNotEmpty()) return normalizedFileName
        return FALLBACK_TITLE
    }
}
