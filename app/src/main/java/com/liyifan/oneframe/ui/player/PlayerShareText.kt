/*
[INPUT]: 依赖 android.content.Context、R.string（player_share_position_body、player_share_position_body_no_location、player_share_position_subject、player_share_file_subject、player_time_unknown、player_untitled_media）与 domain（MediaFileSharePolicy.MAX_TITLE_CODE_POINTS、PlaybackSharePolicy.MAX_TITLE_CODE_POINTS）及 Kotlin 标准库
[OUTPUT]: 导出 internal PlayerShareText（buildSharePositionBody、buildSharePositionSubject、buildShareFileSubject）
[POS]: ui/player 的分享文案本地化构建器。PlayerScreenMediaCallbacks 在「分享播放时间点」与「分享文件」时调用；复刻 domain 分享规则（标题空白折叠、文件名回退与未命名媒体回退、80 码点截断加省略号、时间格式、空位置省略、未知时长回退），模板与回退文案取自字符串资源，中文默认输出与 PlaybackSharePolicy/MediaFileSharePolicy 逐字一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.MediaFileSharePolicy
import com.liyifan.oneframe.domain.PlaybackSharePolicy

internal object PlayerShareText {
    fun buildSharePositionBody(
        context: Context,
        title: String,
        fileName: String,
        relativePath: String,
        positionMs: Long,
        durationMs: Long,
    ): String {
        val displayTitle = resolveTitle(
            context = context,
            title = title,
            fileName = fileName,
            maxCodePoints = PlaybackSharePolicy.MAX_TITLE_CODE_POINTS,
        )
        val position = formatClock(positionMs.coerceAtLeast(0L))
        val durationLabel = if (durationMs > 0L) {
            formatClock(durationMs)
        } else {
            context.getString(R.string.player_time_unknown)
        }
        val location = collapseWhitespace(relativePath)
        return if (location.isNotEmpty()) {
            context.getString(
                R.string.player_share_position_body,
                displayTitle,
                position,
                durationLabel,
                location,
            )
        } else {
            context.getString(
                R.string.player_share_position_body_no_location,
                displayTitle,
                position,
                durationLabel,
            )
        }
    }

    fun buildSharePositionSubject(context: Context, title: String, fileName: String): String {
        val displayTitle = resolveTitle(
            context = context,
            title = title,
            fileName = fileName,
            maxCodePoints = PlaybackSharePolicy.MAX_TITLE_CODE_POINTS,
        )
        return context.getString(R.string.player_share_position_subject, displayTitle)
    }

    fun buildShareFileSubject(context: Context, title: String, fileName: String): String {
        val displayTitle = resolveTitle(
            context = context,
            title = title,
            fileName = fileName,
            maxCodePoints = MediaFileSharePolicy.MAX_TITLE_CODE_POINTS,
        )
        return context.getString(R.string.player_share_file_subject, displayTitle)
    }

    private fun resolveTitle(
        context: Context,
        title: String,
        fileName: String,
        maxCodePoints: Int,
    ): String {
        val primary = collapseWhitespace(title)
        val fallback = collapseWhitespace(fileName)
        val fallbackTitle = context.getString(R.string.player_untitled_media)
        val chosen = primary.ifEmpty { fallback }.ifEmpty { fallbackTitle }
        return truncateByCodePoints(chosen, maxCodePoints)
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
