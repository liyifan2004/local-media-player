/*
[INPUT]: 依赖同包 SubtitleFilePolicy.inferLanguage 识别语言后缀，使用 Kotlin 标准库与 java.util.Locale
[OUTPUT]: 导出 SubtitleAutoMatchKind、SubtitleAutoMatchCandidate、SubtitleAutoMatchSkipReason、SubtitleAutoMatchSkipped、SubtitleAutoMatchSelection 与 SubtitleAutoMatchPolicy（mediaStem、select：同目录同名外挂字幕/歌词匹配、扩展名白名单、确定性优先级与跳过原因）
[POS]: domain 层的同目录同名外挂字幕/歌词自动匹配纯规则。给定媒体文件名、相对目录与候选列表，去扩展名并大小写不敏感比较媒体名，接受 `.zh` 等语言后缀与 `.forced`/`.sdh` 等标记后缀；候选按字幕（srt/ass/ssa/vtt/ttml）与歌词（lrc）分池，优先语言后缀、其次字幕扩展名 srt 优先，并以解码后的名称与 URI 兜底保证顺序无关；每个未入选候选给出跳过原因。供 data.SubtitleCandidateScanner 与 PlayerExternalSubtitle/PlayerLyrics 自动附加路径使用，不依赖 Android。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.util.Locale

/** 自动匹配候选类别：外挂字幕或外挂 LRC 歌词。 */
enum class SubtitleAutoMatchKind {
    SUBTITLE,
    LYRICS,
}

/** MediaStore 同目录扫描候选：内容 URI、显示文件名与相对目录。 */
data class SubtitleAutoMatchCandidate(
    val uri: String,
    val fileName: String,
    val relativePath: String = "",
)

/** 单个候选未入选的原因。 */
enum class SubtitleAutoMatchSkipReason {
    MISSING_MEDIA_NAME,
    EMPTY_FILE_NAME,
    DIRECTORY_MISMATCH,
    UNSUPPORTED_EXTENSION,
    NOT_SAME_NAME,
}

data class SubtitleAutoMatchSkipped(
    val candidate: SubtitleAutoMatchCandidate,
    val reason: SubtitleAutoMatchSkipReason,
)

data class SubtitleAutoMatchSelection(
    val subtitle: SubtitleAutoMatchCandidate? = null,
    val lyrics: SubtitleAutoMatchCandidate? = null,
    val skipped: List<SubtitleAutoMatchSkipped> = emptyList(),
)

object SubtitleAutoMatchPolicy {
    private const val LYRICS_EXTENSION = "lrc"
    private const val SUFFIX_CLASS_LANGUAGE = 0
    private const val SUFFIX_CLASS_MARKER = 1
    private const val SUFFIX_CLASS_NONE = 2
    private const val LANGUAGE_PROBE_SUFFIX = ".srt"

    /** 字幕扩展名白名单与确定性优先级：srt 优先于其余格式。 */
    private val SUBTITLE_EXTENSIONS: Map<String, Int> = mapOf(
        "srt" to 0,
        "vtt" to 1,
        "ass" to 2,
        "ssa" to 3,
        "ttml" to 4,
    )

    private val QUALIFIER_TOKENS: Set<String> = setOf(
        "forced",
        "default",
        "full",
        "cc",
        "sdh",
        "hi",
        "sub",
        "subs",
        "track",
        "dub",
    )

    /** 去除目录与扩展名后的媒体文件名主干；空文件名或仅前导点返回空串。 */
    fun mediaStem(fileName: String): String {
        val baseName = baseName(fileName)
        if (baseName.isEmpty()) return ""
        val dotIndex = baseName.lastIndexOf('.')
        return when {
            dotIndex > 0 -> baseName.substring(0, dotIndex)
            dotIndex == 0 -> ""
            else -> baseName
        }
    }

    /**
     * 从候选中分别选出最优先的同名字幕与歌词，并返回其余候选的跳过原因。
     * 媒体文件名缺失时全部候选以 MISSING_MEDIA_NAME 跳过。
     */
    fun select(
        mediaFileName: String,
        mediaRelativePath: String,
        candidates: List<SubtitleAutoMatchCandidate>,
    ): SubtitleAutoMatchSelection {
        val mediaStem = mediaStem(mediaFileName)
        if (mediaStem.isBlank()) {
            return SubtitleAutoMatchSelection(
                skipped = candidates.map { candidate ->
                    SubtitleAutoMatchSkipped(
                        candidate = candidate,
                        reason = SubtitleAutoMatchSkipReason.MISSING_MEDIA_NAME,
                    )
                },
            )
        }
        val mediaStemLower = mediaStem.lowercase(Locale.ROOT)
        val mediaDirectory = normalizeDirectory(mediaRelativePath)
        val subtitleMatches = ArrayList<RankedCandidate>()
        val lyricsMatches = ArrayList<RankedCandidate>()
        val skipped = ArrayList<SubtitleAutoMatchSkipped>()
        for (candidate in candidates) {
            val baseName = baseName(candidate.fileName)
            if (baseName.isEmpty()) {
                skipped += SubtitleAutoMatchSkipped(
                    candidate,
                    SubtitleAutoMatchSkipReason.EMPTY_FILE_NAME,
                )
                continue
            }
            if (mediaDirectory.isNotEmpty()) {
                val candidateDirectory = normalizeDirectory(candidate.relativePath)
                if (candidateDirectory.isNotEmpty() && candidateDirectory != mediaDirectory) {
                    skipped += SubtitleAutoMatchSkipped(
                        candidate,
                        SubtitleAutoMatchSkipReason.DIRECTORY_MISMATCH,
                    )
                    continue
                }
            }
            val extensionDot = baseName.lastIndexOf('.')
            if (extensionDot <= 0 || extensionDot == baseName.length - 1) {
                skipped += SubtitleAutoMatchSkipped(
                    candidate,
                    SubtitleAutoMatchSkipReason.UNSUPPORTED_EXTENSION,
                )
                continue
            }
            val extension = baseName.substring(extensionDot + 1).lowercase(Locale.ROOT)
            val subtitlePriority = SUBTITLE_EXTENSIONS[extension]
            val kind = when {
                subtitlePriority != null -> SubtitleAutoMatchKind.SUBTITLE
                extension == LYRICS_EXTENSION -> SubtitleAutoMatchKind.LYRICS
                else -> null
            }
            if (kind == null) {
                skipped += SubtitleAutoMatchSkipped(
                    candidate,
                    SubtitleAutoMatchSkipReason.UNSUPPORTED_EXTENSION,
                )
                continue
            }
            val candidateStem = baseName.substring(0, extensionDot)
            val match = matchStem(mediaStemLower, candidateStem)
            if (match == null) {
                skipped += SubtitleAutoMatchSkipped(
                    candidate,
                    SubtitleAutoMatchSkipReason.NOT_SAME_NAME,
                )
                continue
            }
            val ranked = RankedCandidate(
                candidate = candidate,
                extensionPriority = subtitlePriority ?: 0,
                suffixClass = suffixClass(match.suffixTokens),
                suffixTokenCount = match.suffixTokens.size,
                stemLower = candidateStem.lowercase(Locale.ROOT),
            )
            if (kind == SubtitleAutoMatchKind.SUBTITLE) {
                subtitleMatches += ranked
            } else {
                lyricsMatches += ranked
            }
        }
        return SubtitleAutoMatchSelection(
            subtitle = subtitleMatches.minWithOrNull(RankedOrder)?.candidate,
            lyrics = lyricsMatches.minWithOrNull(RankedOrder)?.candidate,
            skipped = skipped,
        )
    }

    private fun baseName(fileName: String): String =
        fileName.trim()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .trim()

    private fun normalizeDirectory(path: String): String =
        path.trim()
            .replace('\\', '/')
            .trim('/')
            .lowercase(Locale.ROOT)

    private fun matchStem(mediaStemLower: String, candidateStem: String): StemMatch? {
        val candidateStemLower = candidateStem.lowercase(Locale.ROOT)
        if (candidateStemLower == mediaStemLower) return StemMatch(emptyList())
        val prefix = "$mediaStemLower."
        if (!candidateStemLower.startsWith(prefix)) return null
        val remainder = candidateStemLower.substring(prefix.length)
        if (remainder.isEmpty() || remainder.startsWith('.') ||
            remainder.endsWith('.') || remainder.contains("..")
        ) {
            return null
        }
        val tokens = remainder.split('.')
        if (tokens.any { token -> token.isEmpty() || !isSuffixToken(token) }) return null
        return StemMatch(tokens)
    }

    private fun isSuffixToken(token: String): Boolean =
        token in QUALIFIER_TOKENS || isLanguageToken(token)

    private fun isLanguageToken(token: String): Boolean {
        if (token.isEmpty() || token in QUALIFIER_TOKENS) return false
        return SubtitleFilePolicy.inferLanguage("x.$token$LANGUAGE_PROBE_SUFFIX") != null
    }

    private fun suffixClass(tokens: List<String>): Int = when {
        tokens.isEmpty() -> SUFFIX_CLASS_NONE
        tokens.any { token -> isLanguageToken(token) } -> SUFFIX_CLASS_LANGUAGE
        else -> SUFFIX_CLASS_MARKER
    }
}

private data class StemMatch(
    val suffixTokens: List<String>,
)

private data class RankedCandidate(
    val candidate: SubtitleAutoMatchCandidate,
    val extensionPriority: Int,
    val suffixClass: Int,
    val suffixTokenCount: Int,
    val stemLower: String,
)

private object RankedOrder : Comparator<RankedCandidate> {
    override fun compare(first: RankedCandidate, second: RankedCandidate): Int {
        var order = first.suffixClass.compareTo(second.suffixClass)
        if (order != 0) return order
        order = first.extensionPriority.compareTo(second.extensionPriority)
        if (order != 0) return order
        order = first.suffixTokenCount.compareTo(second.suffixTokenCount)
        if (order != 0) return order
        order = first.stemLower.compareTo(second.stemLower)
        if (order != 0) return order
        order = first.candidate.fileName.lowercase(Locale.ROOT)
            .compareTo(second.candidate.fileName.lowercase(Locale.ROOT))
        if (order != 0) return order
        order = first.candidate.fileName.compareTo(second.candidate.fileName)
        if (order != 0) return order
        return first.candidate.uri.compareTo(second.candidate.uri)
    }
}
