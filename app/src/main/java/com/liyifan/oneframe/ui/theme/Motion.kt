/*
[INPUT]: 依赖 androidx.compose.animation.core（CubicBezierEasing、Easing、SpringSpec、spring）
[OUTPUT]: 导出 MotionDuration（Micro/Fast/Standard/Comfortable/Entrance/Slow/LoadingDelay/BreadcrumbScroll 毫秒 token）、MotionEasing（Standard、Emphasized 强减速、EmphasizedDecelerate 进入减速、EmphasizedAccelerate 退出加速曲线）与 MotionSpring（Snappy/Smooth 弹簧 token）
[POS]: ui/theme 的动效唯一真相源。页面转场、浮层显隐、缩略图淡入与选中变色统一引用这里的时长与缓动 token，界面代码不写动画魔法数字；按住重复与 HUD/自动隐藏等交互停留时序位于 domain.InteractionTiming。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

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

    /** 180ms：延迟加载指示器出现前的等待阈值。 */
    const val LoadingDelay: Int = 180

    /** 60ms：面包屑路径切换后等待布局完成再滚动到末尾。 */
    const val BreadcrumbScroll: Int = 60
}

/** 全局动效缓动 token。 */
object MotionEasing {
    /** M3 标准曲线 (0.2, 0, 0, 1)，用于位置与尺寸变化。 */
    val Standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** 强减速曲线 (0.23, 1, 0.32, 1)，用于页面转场与进入动画。 */
    val Emphasized: Easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

    /** M3 Emphasized decelerate (0.05, 0.7, 0.1, 1)，用于进入与展开。 */
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    /** M3 Emphasized accelerate (0.3, 0, 0.8, 0.15)，用于退出与收起。 */
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
}

/** 全局弹簧动效 token（可中断的物理过渡）。 */
object MotionSpring {
    /** 轻快响应：按压弹性与快捷显隐。 */
    val Snappy: SpringSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 400f)

    /** 柔和落位：卡片与浮层位置过渡。 */
    val Smooth: SpringSpec<Float> = spring(dampingRatio = 0.9f, stiffness = 260f)
}
