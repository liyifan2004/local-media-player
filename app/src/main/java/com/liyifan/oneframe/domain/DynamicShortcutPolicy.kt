/*
[INPUT]: 依赖同包 HistoryPolicy（有效历史时间戳）、WidgetPolicy（未看完 3 秒阈值判定）与 MediaTitlePolicy（本地化回退标题）；仅使用 Kotlin 标准库
[OUTPUT]: 导出 DynamicShortcutEntry、DynamicShortcutTarget 与 DynamicShortcutPolicy（buildDynamicShortcuts、deepLinkFor、displayLabel（空标题经 MediaTitlePolicy 本地化回退）、sanitizeTitle、signature、shouldUpdate、HISTORY_FETCH_LIMIT 与上限常量）
[POS]: domain 层的动态应用快捷方式纯规则。DynamicShortcutUpdater 把播放历史映射为 DynamicShortcutEntry 后调用 buildDynamicShortcuts 得到最多 3 个「继续观看」目标，并用 signature 与上次结果比较避免重复写入系统；不依赖 Android，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/** 动态快捷方式选取所需的最小播放历史条目；与 data 层实体解耦。 */
data class DynamicShortcutEntry(
    val mediaId: Long,
    val title: String,
    val fileName: String,
    val lastPlayedAtMs: Long?,
    val positionMs: Long,
    val durationMs: Long,
)

/** 单个动态快捷方式的展示与跳转目标；longLabel 用于长按菜单，shortLabel 用于桌面展示。 */
data class DynamicShortcutTarget(
    val mediaId: Long,
    val longLabel: String,
    val shortLabel: String,
)

object DynamicShortcutPolicy {
    const val MAX_DYNAMIC_SHORTCUTS: Int = 3

    /** 刷新动态快捷方式时最多映射的最近历史条数，足以覆盖过滤、去重与上限截断。 */
    const val HISTORY_FETCH_LIMIT: Int = 20
    const val SHORT_LABEL_MAX_CODE_POINTS: Int = 12
    const val LONG_LABEL_MAX_CODE_POINTS: Int = 24
    val FALLBACK_TITLE: String get() = MediaTitlePolicy.FALLBACK_TITLE
    const val ELLIPSIS: String = "…"

    private const val DEEP_LINK_PREFIX: String = "oneframe://player/"
    private const val SIGNATURE_FIELD_SEPARATOR: String = "\u0001"
    private const val SIGNATURE_TARGET_SEPARATOR: String = "\n"

    /**
     * 从历史条目构建动态快捷方式目标：
     * 1. 保留 mediaId > 0、lastPlayedAt 为正、未看完（正进度且距片尾超过 3 秒、时长已知）的条目；
     * 2. 按 mediaId 去重并保留最大 lastPlayedAt；
     * 3. 按 lastPlayedAt 倒序、mediaId 倒序，取前 maxCount 条；
     * 4. 标签取 title → fileName → 未命名媒体，清理控制字符并折叠空白后按码点截断。
     */
    fun buildDynamicShortcuts(
        entries: List<DynamicShortcutEntry>,
        maxCount: Int = MAX_DYNAMIC_SHORTCUTS,
    ): List<DynamicShortcutTarget> {
        if (maxCount <= 0) return emptyList()
        val latestById = LinkedHashMap<Long, DynamicShortcutEntry>()
        entries.forEach { entry ->
            if (!isCandidate(entry)) return@forEach
            val playedAt = entry.lastPlayedAtMs ?: return@forEach
            val existing = latestById[entry.mediaId]
            if (existing == null || playedAt > (existing.lastPlayedAtMs ?: Long.MIN_VALUE)) {
                latestById[entry.mediaId] = entry
            }
        }
        return latestById.values
            .sortedWith(
                compareByDescending<DynamicShortcutEntry> { it.lastPlayedAtMs ?: Long.MIN_VALUE }
                    .thenByDescending { it.mediaId },
            )
            .take(maxCount)
            .map { entry ->
                DynamicShortcutTarget(
                    mediaId = entry.mediaId,
                    longLabel = displayLabel(entry.title, entry.fileName, LONG_LABEL_MAX_CODE_POINTS),
                    shortLabel = displayLabel(entry.title, entry.fileName, SHORT_LABEL_MAX_CODE_POINTS),
                )
            }
    }

    /** 合法正 mediaId 生成播放器深链；非正 id 返回 null。 */
    fun deepLinkFor(mediaId: Long): String? =
        if (mediaId > 0L) "$DEEP_LINK_PREFIX$mediaId" else null

    /** 标题清理：控制字符与空白折叠为单个空格并去首尾空白；保留中文、Emoji 与其他可见字符。 */
    fun sanitizeTitle(raw: String): String {
        val builder = StringBuilder(raw.length)
        var pendingSpace = false
        var index = 0
        while (index < raw.length) {
            val codePoint = raw.codePointAt(index)
            index += Character.charCount(codePoint)
            val isSeparator = Character.isWhitespace(codePoint) ||
                Character.isISOControl(codePoint)
            if (isSeparator) {
                if (builder.isNotEmpty()) pendingSpace = true
            } else {
                if (pendingSpace) {
                    builder.append(' ')
                    pendingSpace = false
                }
                builder.appendCodePoint(codePoint)
            }
        }
        return builder.toString()
    }

    /** 标签：清理后的 title 优先，其次 fileName，均空回退「未命名媒体」；按码点截断，超长含省略号。 */
    fun displayLabel(title: String, fileName: String, maxCodePoints: Int): String {
        val cleanedTitle = sanitizeTitle(title)
        val cleanedFileName = sanitizeTitle(fileName)
        val base = when {
            cleanedTitle.isNotEmpty() -> cleanedTitle
            cleanedFileName.isNotEmpty() -> cleanedFileName
            else -> FALLBACK_TITLE
        }
        return truncateByCodePoints(base, maxCodePoints)
    }

    /** 目标列表的稳定签名，用于比较是否需要再次写入系统快捷方式。 */
    fun signature(targets: List<DynamicShortcutTarget>): String =
        targets.joinToString(SIGNATURE_TARGET_SEPARATOR) { target ->
            listOf(
                target.mediaId.toString(),
                target.shortLabel,
                target.longLabel,
            ).joinToString(SIGNATURE_FIELD_SEPARATOR)
        }

    /** 上次签名与本次目标不同才需要更新系统快捷方式；首次（null）总是更新。 */
    fun shouldUpdate(previousSignature: String?, targets: List<DynamicShortcutTarget>): Boolean =
        previousSignature != signature(targets)

    private fun isCandidate(entry: DynamicShortcutEntry): Boolean =
        entry.mediaId > 0L &&
            HistoryPolicy.isHistoryEntry(entry.lastPlayedAtMs) &&
            WidgetPolicy.isResumable(positionMs = entry.positionMs, durationMs = entry.durationMs)

    private fun truncateByCodePoints(text: String, maxCodePoints: Int): String {
        if (maxCodePoints <= 0) return ELLIPSIS
        val codePointCount = text.codePointCount(0, text.length)
        if (codePointCount <= maxCodePoints) return text
        if (maxCodePoints == 1) return ELLIPSIS
        val cutIndex = text.offsetByCodePoints(0, maxCodePoints - 1)
        val cut = text.substring(0, cutIndex).trimEnd()
        if (cut.isEmpty()) return ELLIPSIS
        return cut + ELLIPSIS
    }
}
