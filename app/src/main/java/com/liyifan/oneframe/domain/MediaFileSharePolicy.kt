/*
[INPUT]: 无外部依赖（纯 Kotlin），仅使用 Kotlin 标准库、java.util.Locale 与同包 MediaType；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 MediaFileSharePolicy（媒体文件分享纯规则：resolveMimeType 规范化分享/打开 MIME 并在空白、通配 MIME、`application/octet-stream` 时按媒体类型回退、shareSubject（接受可选本地化 fallbackTitle）经资源模板生成主题、MAX_TITLE_CODE_POINTS=80、经 UserFacingText 读取资源的 FALLBACK_TITLE/CHOOSER 标题属性、VIDEO_FALLBACK_MIME、AUDIO_FALLBACK_MIME）
[POS]: domain 层的媒体文件分享与外部打开文案及 MIME 规则唯一入口。供播放页在队列弹层点击「分享文件」与「用其他应用打开」时构造 ACTION_SEND / ACTION_VIEW；不依赖 Android，也不接触 data 层实体。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.util.Locale

object MediaFileSharePolicy {
    const val MAX_TITLE_CODE_POINTS = 80
    val FALLBACK_TITLE: String get() = UserFacingText.string(DomainStringKey.UNTITLED_MEDIA)
    const val VIDEO_FALLBACK_MIME = "video/*"
    const val AUDIO_FALLBACK_MIME = "audio/*"
    val SHARE_CHOOSER_TITLE: String get() = UserFacingText.string(DomainStringKey.SHARE_CHOOSER_TITLE)
    val OPEN_CHOOSER_TITLE: String get() = UserFacingText.string(DomainStringKey.OPEN_CHOOSER_TITLE)

    /**
     * 解析媒体 MIME：ContentResolver 检测值去首尾空白与参数后，若为空白、通配 MIME 或
     * `application/octet-stream` 这类通用 MIME，则视为未识别并按媒体类型回退
     * video 或 audio 通配 MIME；其余具体 MIME 保留小写规范形式。
     */
    fun resolveMimeType(detectedMime: String?, mediaType: MediaType): String {
        val normalized = detectedMime
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase(Locale.ROOT)
            .orEmpty()
        if (normalized.isNotEmpty() &&
            normalized != "*/*" &&
            normalized != GENERIC_BINARY_MIME
        ) {
            return normalized
        }
        return when (mediaType) {
            MediaType.VIDEO -> VIDEO_FALLBACK_MIME
            MediaType.AUDIO -> AUDIO_FALLBACK_MIME
        }
    }

    private const val GENERIC_BINARY_MIME = "application/octet-stream"

    /** 生成 Intent EXTRA_SUBJECT 主题文本：标题优先，空白回退文件名，再回退 fallbackTitle（默认本地化未命名媒体）；折叠空白并按码点截断。 */
    fun shareSubject(
        title: String,
        fileName: String,
        fallbackTitle: String = UserFacingText.string(DomainStringKey.UNTITLED_MEDIA),
    ): String = UserFacingText.string(
        DomainStringKey.SHARE_FILE_SUBJECT_FORMAT,
        resolveTitle(title, fileName, fallbackTitle),
    )

    private fun resolveTitle(title: String, fileName: String, fallbackTitle: String): String {
        val primary = collapseWhitespace(title)
        val fallback = collapseWhitespace(fileName)
        val chosen = primary.ifEmpty { fallback }
            .ifEmpty { fallbackTitle.ifBlank { FALLBACK_TITLE } }
        return truncateByCodePoints(chosen, MAX_TITLE_CODE_POINTS)
    }

    private fun collapseWhitespace(raw: String): String {
        val builder = StringBuilder(raw.length)
        var pendingSpace = false
        for (character in raw) {
            if (character.isWhitespace()) {
                if (builder.isNotEmpty()) pendingSpace = true
            } else {
                if (pendingSpace) {
                    builder.append(' ')
                    pendingSpace = false
                }
                builder.append(character)
            }
        }
        return builder.toString()
    }

    private fun truncateByCodePoints(text: String, maxCodePoints: Int): String {
        val codePoints = text.codePointCount(0, text.length)
        if (codePoints <= maxCodePoints) return text
        val endIndex = text.offsetByCodePoints(0, maxCodePoints)
        return text.substring(0, endIndex) + "…"
    }
}
