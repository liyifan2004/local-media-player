/*
[INPUT]: 依赖 R.string 的 history_message_* 字符串资源、同包 HistoryMessage；依赖 domain 的 HistoryPolicy、HistoryRecord、HistoryStats；依赖 data 的 PlaybackProgressResult
[OUTPUT]: 导出 HistoryRowProgressKind、进度快捷操作文案常量、isHistoryFinished、canMarkWatched、canResetProgress、rowProgressKind、rowStateDescription、statsRecords、historyStats、markWatchedResultMessage、resetProgressResultMessage、markWatchedResultLocalizedMessage、resetProgressResultLocalizedMessage
[POS]: ui/history 的纯规则层。已看完/观看中/已播放判定与统计全部委托 domain.HistoryPolicy（片尾 3 秒阈值、全长与自然播完归零一致）；HistoryViewModel 用 historyStats 与资源化结果消息函数刷新统计与提示，HistoryScreen 用 rowProgressKind 与资源渲染菜单禁用态与无障碍状态描述；纯文本文案常量与函数保留供既有单元测试兼容。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.PlaybackProgressResult
import com.liyifan.oneframe.domain.HistoryProgressKind
import com.liyifan.oneframe.domain.HistoryPolicy
import com.liyifan.oneframe.domain.HistoryRecord
import com.liyifan.oneframe.domain.HistoryStats

internal const val MARK_WATCHED_SUCCESS_MESSAGE = "已标记为已看完"
internal const val RESET_PROGRESS_SUCCESS_MESSAGE = "已重置观看进度"
internal const val PROGRESS_ACTION_FAILED_MESSAGE = "操作失败，请重试"
internal const val DURATION_UNKNOWN_MESSAGE = "无法标记：时长未知"

/** 播放历史行进度展示分组：已看完、观看中、已播放（时长未知）。 */
internal enum class HistoryRowProgressKind {
    FINISHED,
    IN_PROGRESS,
    PLAYED,
}

/** 已看完判定委托 HistoryPolicy：片尾 3 秒阈值、到达全长与自然播完归零约定均为已看完。 */
internal fun isHistoryFinished(positionMs: Long, durationMs: Long): Boolean =
    HistoryPolicy.progressKind(positionMs, durationMs) == HistoryProgressKind.FINISHED

/** 标记为已看完仅对未看完条目可用；时长未知仍允许点击，由仓库返回时长未知提示。 */
internal fun canMarkWatched(positionMs: Long, durationMs: Long): Boolean =
    !isHistoryFinished(positionMs, durationMs)

/** 重置观看进度对存在正进度或已看完的条目可用。 */
internal fun canResetProgress(positionMs: Long, durationMs: Long = 0L): Boolean =
    positionMs > 0L || isHistoryFinished(positionMs, durationMs)

internal fun rowProgressKind(positionMs: Long, durationMs: Long): HistoryRowProgressKind =
    when (HistoryPolicy.progressKind(positionMs, durationMs)) {
        HistoryProgressKind.FINISHED -> HistoryRowProgressKind.FINISHED
        HistoryProgressKind.IN_PROGRESS -> HistoryRowProgressKind.IN_PROGRESS
        HistoryProgressKind.PLAYED -> HistoryRowProgressKind.PLAYED
    }

internal fun rowStateDescription(positionMs: Long, durationMs: Long): String =
    when (rowProgressKind(positionMs, durationMs)) {
        HistoryRowProgressKind.FINISHED -> "已看完"
        HistoryRowProgressKind.IN_PROGRESS -> "观看中"
        HistoryRowProgressKind.PLAYED -> "已播放"
    }

/** 统计摘要直接委托 HistoryPolicy，与筛选和行内进度展示保持同一语义。 */
internal fun statsRecords(records: List<HistoryRecord>): List<HistoryRecord> = records

internal fun historyStats(records: List<HistoryRecord>): HistoryStats =
    HistoryPolicy.stats(records)

internal fun markWatchedResultMessage(result: PlaybackProgressResult): String = when (result) {
    PlaybackProgressResult.Success -> MARK_WATCHED_SUCCESS_MESSAGE
    PlaybackProgressResult.DurationUnknown -> DURATION_UNKNOWN_MESSAGE
    PlaybackProgressResult.NotFound,
    PlaybackProgressResult.Failure -> PROGRESS_ACTION_FAILED_MESSAGE
}

internal fun resetProgressResultMessage(result: PlaybackProgressResult): String = when (result) {
    PlaybackProgressResult.Success -> RESET_PROGRESS_SUCCESS_MESSAGE
    PlaybackProgressResult.DurationUnknown,
    PlaybackProgressResult.NotFound,
    PlaybackProgressResult.Failure -> PROGRESS_ACTION_FAILED_MESSAGE
}

/** 标记已看完结果的资源化消息；HistoryViewModel 运行时使用并交由页面按当前语言解析。 */
internal fun markWatchedResultLocalizedMessage(result: PlaybackProgressResult): HistoryMessage = when (result) {
    PlaybackProgressResult.Success ->
        HistoryMessage.LocalizedInfo(R.string.history_message_mark_watched)
    PlaybackProgressResult.DurationUnknown ->
        HistoryMessage.LocalizedInfo(R.string.history_message_duration_unknown)
    PlaybackProgressResult.NotFound,
    PlaybackProgressResult.Failure ->
        HistoryMessage.LocalizedInfo(R.string.history_message_action_failed)
}

/** 重置进度结果的资源化消息；HistoryViewModel 运行时使用并交由页面按当前语言解析。 */
internal fun resetProgressResultLocalizedMessage(result: PlaybackProgressResult): HistoryMessage = when (result) {
    PlaybackProgressResult.Success ->
        HistoryMessage.LocalizedInfo(R.string.history_message_reset_progress)
    PlaybackProgressResult.DurationUnknown,
    PlaybackProgressResult.NotFound,
    PlaybackProgressResult.Failure ->
        HistoryMessage.LocalizedInfo(R.string.history_message_action_failed)
}
