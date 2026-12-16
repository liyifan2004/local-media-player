/*
[INPUT]: 依赖 androidx.compose.animation.core.CubicBezierEasing 与 Easing
[OUTPUT]: 导出 MotionDuration（Micro/Fast/Standard/Comfortable/Entrance/Slow 毫秒 token）与 MotionEasing（Emphasized 曲线）
[POS]: ui/theme 的动效唯一真相源。页面转场、浮层显隐、缩略图淡入与选中变色统一引用这里的时长与缓动 token，界面代码不写动画魔法数字。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing

/** 全局动效时长阶梯（毫秒）。 */
object MotionDuration {
    /** 120ms：微反馈、加载淡出与 HUD 淡入。 */
    const val Micro: Int = 120

    /** 140ms：退出淡出、选中变色与快捷缩放。 */
    const val Fast: Int = 140

    /** 160ms：标准淡入淡出与悬浮层退出。 */
    const val Standard: Int = 160

    /** 180ms：常规进入与页面淡入。 */
    const val Comfortable: Int = 180

    /** 220ms：页面切换进入与滑入。 */
    const val Entrance: Int = 220

    /** 320ms：缩略图大图淡入。 */
    const val Slow: Int = 320
}

/** 全局动效缓动 token。 */
object MotionEasing {
    /** 强减速曲线 (0.23, 1, 0.32, 1)，用于页面转场与进入动画。 */
    val Emphasized: Easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
}
