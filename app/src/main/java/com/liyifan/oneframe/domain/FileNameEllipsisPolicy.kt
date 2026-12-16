/*
[INPUT]: 不依赖其它模块，仅 Kotlin 标准库
[OUTPUT]: 导出 FileNameEllipsisPolicy.ellipsizeMiddle(name, maxCodePoints)
[POS]: domain 层的长文件名省略纯规则。媒体信息区展示文件名与相对路径时使用中间省略，保留扩展名与尾部集数信息，按码点计数避免拆分 emoji 代理对。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

object FileNameEllipsisPolicy {
    private const val ELLIPSIS = "…"
    private const val MAX_EXTENSION_CODE_POINTS = 10

    private val EPISODE_PATTERN = Regex(
        """S\d{1,2}E\d{1,3}|第\d+[集话回]|EP?\d{1,3}""",
        RegexOption.IGNORE_CASE,
    )

    /** 超过 [maxCodePoints] 时中间省略：保留前半段、省略号、尾部片段、集数标记与文件扩展名。 */
    fun ellipsizeMiddle(name: String, maxCodePoints: Int = 44): String {
        if (maxCodePoints <= 0) return ""
        val codePoints = name.codePoints().toArray()
        if (codePoints.size <= maxCodePoints) return name
        if (maxCodePoints == 1) return ELLIPSIS
        val extension = extensionOf(name)
            ?.takeIf { it.codePointCount(0, it.length) <= MAX_EXTENSION_CODE_POINTS }
            .orEmpty()
        val extensionLength = extension.codePointCount(0, extension.length)
        val withoutExtension = if (extensionLength > 0) {
            name.dropLast(extension.length)
        } else {
            name
        }
        val episodeMatch = EPISODE_PATTERN.find(withoutExtension)
            ?.takeIf { it.range.first > 0 }
        val episode = episodeMatch?.value.orEmpty()
        val episodeLength = episode.codePointCount(0, episode.length)
        val tailSource = if (episodeMatch != null) {
            withoutExtension.removeRange(episodeMatch.range)
        } else {
            withoutExtension
        }
        val available = maxCodePoints - 1 - extensionLength - episodeLength
        if (available <= 1) {
            return String(codePoints, 0, maxCodePoints - 1) + ELLIPSIS
        }
        val headCount = (available + 1) / 2
        val tailCount = available - headCount
        val headEnd = headCount.coerceAtMost(withoutExtension.codePointCount(0, withoutExtension.length))
        val head = String(withoutExtension.codePoints().toArray(), 0, headEnd)
        val tailPoints = tailSource.codePoints().toArray()
        val tailStart = (tailPoints.size - tailCount).coerceAtLeast(0)
        val tail = if (tailStart < tailPoints.size) {
            String(tailPoints, tailStart, tailPoints.size - tailStart)
        } else {
            ""
        }
        return head + ELLIPSIS + tail + episode + extension
    }

    private fun extensionOf(name: String): String? {
        val lastSegment = name.substringAfterLast('/').substringAfterLast('\\')
        val dotIndex = lastSegment.lastIndexOf('.')
        if (dotIndex <= 0) return null
        val extension = lastSegment.substring(dotIndex)
        return if (extension.length > 1) extension else null
    }
}
