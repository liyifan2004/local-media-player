/*
[INPUT]: 无外部依赖（纯 Kotlin）
[OUTPUT]: 导出 PlaybackRestartAction（NONE / PREPARE / SEEK_TO_START）与 PlaybackRestartPolicy.resolve(isIdle, isEnded)
[POS]: domain 层的播放器播放前准备纯规则。桌面挂件与快速设置磁贴在非播放态调用 play() 前用它决定在 STATE_IDLE 先 prepare()、在 STATE_ENDED 先 seekToDefaultPosition() 回到开头，避免播完后点击播放无反应；不依赖 Android 与 Media3。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/** 播放器进入可播放态前的准备动作。 */
enum class PlaybackRestartAction {
    /** 已处于可播放状态，无需准备。 */
    NONE,

    /** 播放器处于空闲态，需要 prepare() 回到缓冲/就绪态。 */
    PREPARE,

    /** 播放器处于播放结束态，需要 seekToDefaultPosition() 回到开头后再 play()。 */
    SEEK_TO_START,
}

object PlaybackRestartPolicy {
    /** IDLE 优先于 ENDED 判定；其余状态无需额外准备。 */
    fun resolve(isIdle: Boolean, isEnded: Boolean): PlaybackRestartAction = when {
        isIdle -> PlaybackRestartAction.PREPARE
        isEnded -> PlaybackRestartAction.SEEK_TO_START
        else -> PlaybackRestartAction.NONE
    }
}
