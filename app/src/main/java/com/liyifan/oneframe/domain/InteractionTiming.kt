/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 InteractionTiming（PressRepeatDelayMs 350、PressRepeatIntervalMs 150、HudVisibleMs 1100、ControlsAutoHideMs 3500、LockAutoHideMs 3000）
[POS]: domain 层的交互停留与重复时序纯常量真相源。PlayerControlMath 的步长键长按延迟/间隔引用本对象；播放器 HUD 停留、控制层自动收起与锁层隐藏时长后续迁移到此，不引入 Android 依赖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

object InteractionTiming {
    /** 步长键长按：按下后进入连续跳转前的等待毫秒数。 */
    const val PressRepeatDelayMs: Long = 350L

    /** 步长键长按：连续跳转相邻两次的间隔毫秒数。 */
    const val PressRepeatIntervalMs: Long = 150L

    /** 播放器 HUD 反馈停留时长（毫秒）。 */
    const val HudVisibleMs: Long = 1_100L

    /** 播放器控制层无操作自动隐藏时长（毫秒）。 */
    const val ControlsAutoHideMs: Long = 3_500L

    /** 锁定浮层自动隐藏时长（毫秒）。 */
    const val LockAutoHideMs: Long = 3_000L
}
