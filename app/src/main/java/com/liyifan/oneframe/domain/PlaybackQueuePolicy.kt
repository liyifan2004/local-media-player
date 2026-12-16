/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 RepeatMode（含中文标签 labelZh）、PlaybackEndAction（ADVANCE/REPLAY_CURRENT/SHOW_ENDED）、PlaybackQueuePolicy（resolveNextIndex、resolvePreviousIndex、resolveEndAction）
[POS]: domain 层的播放队列顺序规则。PlayerViewModel 依据用户手动上一首/下一首计算目标索引；PlayerScreenActions 依据播放结束动作规则决定自动前进、重播当前项或停在结束页；PlayerSheets 与 PlayerScreen 使用 RepeatMode 与中文标签。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

enum class RepeatMode(val labelZh: String) {
    OFF("关闭循环"),
    ALL("列表循环"),
    ONE("单曲循环"),
}

enum class PlaybackEndAction {
    ADVANCE,
    REPLAY_CURRENT,
    SHOW_ENDED,
}

object PlaybackQueuePolicy {
    /**
     * 计算播放结束后的动作。
     * 队列为空或当前索引越界返回 SHOW_ENDED。
     * autoPlayNext = false 时 OFF/ALL 返回 SHOW_ENDED，ONE 返回 REPLAY_CURRENT。
     * autoPlayNext = true 时按 resolveNextIndex 自动前进语义：null 返回 SHOW_ENDED，同索引返回 REPLAY_CURRENT，其余返回 ADVANCE。
     */
    fun resolveEndAction(
        currentIndex: Int,
        size: Int,
        repeatMode: RepeatMode,
        autoPlayNext: Boolean,
    ): PlaybackEndAction {
        if (size <= 0 || currentIndex !in 0 until size) return PlaybackEndAction.SHOW_ENDED
        if (!autoPlayNext) {
            return if (repeatMode == RepeatMode.ONE) {
                PlaybackEndAction.REPLAY_CURRENT
            } else {
                PlaybackEndAction.SHOW_ENDED
            }
        }
        val nextIndex = resolveNextIndex(currentIndex, size, repeatMode, userInitiated = false)
            ?: return PlaybackEndAction.SHOW_ENDED
        return if (nextIndex == currentIndex) {
            PlaybackEndAction.REPLAY_CURRENT
        } else {
            PlaybackEndAction.ADVANCE
        }
    }

    /**
     * 计算下一首索引。
     * userInitiated = true 表示用户手动点下一首：优先 currentIndex + 1，越界时仅 ALL 回到 0，OFF/ONE 返回 null。
     * userInitiated = false 表示播放结束自动前进：ONE 重复当前项，ALL 环绕，OFF 到末尾返回 null。
     * size <= 0 或 currentIndex 越界时返回 null。
     */
    fun resolveNextIndex(
        currentIndex: Int,
        size: Int,
        repeatMode: RepeatMode,
        userInitiated: Boolean,
    ): Int? {
        if (size <= 0 || currentIndex !in 0 until size) return null
        if (userInitiated) {
            val next = currentIndex + 1
            if (next < size) return next
            return if (repeatMode == RepeatMode.ALL) 0 else null
        }
        return when (repeatMode) {
            RepeatMode.ONE -> currentIndex
            RepeatMode.ALL -> (currentIndex + 1) % size
            RepeatMode.OFF -> if (currentIndex + 1 < size) currentIndex + 1 else null
        }
    }

    /**
     * 计算上一首索引（始终为用户手动触发）。
     * 优先 currentIndex - 1；在队首时仅 ALL 回到末尾，OFF/ONE 返回 null。
     * size <= 0 或 currentIndex 越界时返回 null。
     */
    fun resolvePreviousIndex(currentIndex: Int, size: Int, repeatMode: RepeatMode): Int? {
        if (size <= 0 || currentIndex !in 0 until size) return null
        val previous = currentIndex - 1
        if (previous >= 0) return previous
        return if (repeatMode == RepeatMode.ALL) size - 1 else null
    }
}
