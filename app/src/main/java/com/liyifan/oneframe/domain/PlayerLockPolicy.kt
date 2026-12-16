/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 LockBackAction 枚举与 PlayerLockPolicy（锁定态手势判定、锁徽标可见性、系统返回动作、切集与 PiP 自动解锁判定）
[POS]: domain 层的播放页防误触锁定纯规则。PlayerScreen 与 PlayerGestureHost 读取锁定态时调用它决定手势是否生效、返回键是否先解锁、切集与进入 PiP 是否解除锁定。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

enum class LockBackAction {
    UNLOCK,
    DEFAULT,
}

object PlayerLockPolicy {
    /** 锁定时禁用播放器手势层，解锁后恢复。 */
    fun canHandleGesture(locked: Boolean): Boolean = !locked

    /** 锁定时在常规控制层隐藏的情况下显示半透明锁徽标提示。 */
    fun shouldShowLockBadge(locked: Boolean, controlsVisible: Boolean): Boolean =
        locked && !controlsVisible

    /** 锁定时系统返回键只解锁并消费事件，未锁定时交还默认导航。 */
    fun consumeBackWhenLocked(locked: Boolean): LockBackAction =
        if (locked) LockBackAction.UNLOCK else LockBackAction.DEFAULT

    /** 切换媒体（itemId 变化）时自动解除锁定。 */
    fun resolveLockStateAfterMediaChange(locked: Boolean, mediaChanged: Boolean): Boolean =
        if (mediaChanged) false else locked

    /** 进入画中画时自动解除锁定，避免 PiP 中不可操作。 */
    fun shouldUnlockOnPipEnter(isInPip: Boolean): Boolean = isInPip
}
