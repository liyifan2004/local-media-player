/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 IncognitoPolicy（shouldPersistProgress、shouldRecordPosition、shouldUpdateRecentPlayed、shouldShowIndicator）
[POS]: domain 层的无痕播放纯规则。PlayerScreen 与 PlayerViewModel 依据这些规则在无痕播放开启时跳过进度写入、最近播放更新与进度落盘，并在播放页显示无痕标识。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

object IncognitoPolicy {
    /** 无痕播放开启时不写入任何播放进度。 */
    fun shouldPersistProgress(isIncognito: Boolean): Boolean = !isIncognito

    /** 无痕播放开启或时长未知时不记录播放位置。 */
    fun shouldRecordPosition(isIncognito: Boolean, durationMs: Long): Boolean =
        !isIncognito && durationMs > 0L

    /** 无痕播放开启时不更新最近播放时间。 */
    fun shouldUpdateRecentPlayed(isIncognito: Boolean): Boolean = !isIncognito

    /** 无痕播放开启时在播放页显示无痕标识。 */
    fun shouldShowIndicator(isIncognito: Boolean): Boolean = isIncognito
}
