/*
[INPUT]: 依赖 Media3 Player、ForwardingPlayer、util.UnstableApi；依赖同包 PlaybackQueueCommands 与 buildQueueAwarePlayerCommands
[OUTPUT]: 导出 internal QueueAwarePlaybackPlayer（ForwardingPlayer 子类：availableCommands/isCommandAvailable 按队列可切性动态增删上一首/下一首命令，hasNext/hasNextMediaItem/hasNextWindow/hasPrevious/hasPreviousMediaItem/hasPreviousWindow 与 seekToNext/seekToPrevious/seekToNextMediaItem/seekToPreviousMediaItem/seekToNextWindow/seekToPreviousWindow/next 全部转发 PlaybackQueueCommands 而不调用 ExoPlayer 默认 seekTo(0)）
[POS]: playback 层的 MediaSession 播放器适配器。PlaybackService 用它将共享 ExoPlayer 包装后交给 MediaSession：队列可切时系统通知/锁屏/蓝牙命令经默认 Player 命令路径进入队列桥并由播放会话准备引擎，不可切时命令不暴露且直接调用为安全空操作；不持有界面引用、不改变 ExoPlayer 单条目时间线。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi

@androidx.annotation.OptIn(UnstableApi::class)
internal class QueueAwarePlaybackPlayer(delegate: Player) : ForwardingPlayer(delegate) {
    override fun getAvailableCommands(): Player.Commands = buildQueueAwarePlayerCommands(
        baseCommands = super.getAvailableCommands(),
        canGoNext = PlaybackQueueCommands.canGoNext(),
        canGoPrevious = PlaybackQueueCommands.canGoPrevious(),
    )

    override fun isCommandAvailable(command: Int): Boolean = getAvailableCommands().contains(command)

    override fun hasNext(): Boolean = PlaybackQueueCommands.canGoNext()

    override fun hasNextMediaItem(): Boolean = PlaybackQueueCommands.canGoNext()

    override fun hasNextWindow(): Boolean = PlaybackQueueCommands.canGoNext()

    override fun hasPrevious(): Boolean = PlaybackQueueCommands.canGoPrevious()

    override fun hasPreviousWindow(): Boolean = PlaybackQueueCommands.canGoPrevious()

    override fun hasPreviousMediaItem(): Boolean = PlaybackQueueCommands.canGoPrevious()

    override fun next() {
        PlaybackQueueCommands.goNext()
    }

    override fun seekToNext() {
        PlaybackQueueCommands.goNext()
    }

    override fun seekToNextMediaItem() {
        PlaybackQueueCommands.goNext()
    }

    override fun seekToNextWindow() {
        PlaybackQueueCommands.goNext()
    }

    override fun seekToPrevious() {
        PlaybackQueueCommands.goPrevious()
    }

    override fun seekToPreviousMediaItem() {
        PlaybackQueueCommands.goPrevious()
    }

    override fun seekToPreviousWindow() {
        PlaybackQueueCommands.goPrevious()
    }
}
