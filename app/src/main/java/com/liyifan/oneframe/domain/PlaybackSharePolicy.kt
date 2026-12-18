/*
[INPUT]: 无外部依赖（纯 Kotlin），仅使用 Kotlin 标准库；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 PlaybackSharePolicy（播放时间点分享纯规则：buildShareText 生成分享正文、shareSubject 生成分享主题按资源模板构建（两者接受可选本地化 fallbackTitle）、经 UserFacingText 读取资源的 CHOOSER_TITLE/FALLBACK_TITLE/UNKNOWN_DURATION_LABEL 属性、MAX_TITLE_CODE_POINTS=80）
[POS]: domain 层的播放时间点分享文案唯一入口。供播放页在队列弹层点击「分享播放时间点」时生成 ACTION_SEND 文本；不依赖 Android，也不接触 data 层实体。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

object PlaybackSharePolicy {
    const val MAX_TITLE_CODE_POINTS = 80
    val FALLBACK_TITLE: String get() = UserFacingText.string(DomainStringKey.UNTITLED_MEDIA)
    val UNKNOWN_DURATION_LABEL: String get() = UserFacingText.string(DomainStringKey.UNKNOWN_DURATION)
    val CHOOSER_TITLE: String
        get() = UserFacingText.string(DomainStringKey.SHARE_POSITION_CHOOSER_TITLE)

    /**
     * 生成分享正文：标题优先非空 title，否则回退 fileName，再回退「未命名媒体」。
     * 标题折叠连续空白并按码点截断至 MAX_TITLE_CODE_POINTS；位置 ≤0 显示 0:00；
     * 总时长 ≤0 显示「时长未知」；relativePath 为空时省略位置行。
     */
    fun buildShareText(
        title: String,
        fileName: String,
        relativePath: String,
        positionMs: Long,
        durationMs: Long,
        fallbackTitle: String = UserFacingText.string(DomainStringKey.UNTITLED_MEDIA),
    ): String {
        val displayTitle = resolveTitle(title, fileName, fallbackTitle)
        val position = formatClock(positionMs.coerceAtLeast(0L))
        val durationLabel = if (durationMs > 0L) formatClock(durationMs) else UNKNOWN_DURATION_LABEL
        val location = collapseWhitespace(relativePath)
        return if (location.isNotEmpty()) {
            UserFacingText.string(
                DomainStringKey.SHARE_POSITION_BODY_FORMAT,
                displayTitle,
                position,
                durationLabel,
                location,
            )
        } else {
            UserFacingText.string(
                DomainStringKey.SHARE_POSITION_BODY_NO_LOCATION_FORMAT,
                displayTitle,
                position,
                durationLabel,
            )
        }
    }

    /** 生成 Intent EXTRA_SUBJECT 主题文本，标题回退与截断规则与 buildShareText 一致；fallbackTitle 可由调用层本地化传入。 */
    fun shareSubject(
        title: String,
        fileName: String,
        fallbackTitle: String = UserFacingText.string(DomainStringKey.UNTITLED_MEDIA),
    ): String = UserFacingText.string(
        DomainStringKey.SHARE_POSITION_SUBJECT_FORMAT,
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

    private fun formatClock(durationMs: Long): String {
        val totalSeconds = durationMs.coerceAtLeast(0L) / 1_000L
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "$hours:${minutes.twoDigits()}:${seconds.twoDigits()}"
        } else {
            "$minutes:${seconds.twoDigits()}"
        }
    }

    private fun Long.twoDigits(): String = if (this < 10L) "0$this" else toString()
}
