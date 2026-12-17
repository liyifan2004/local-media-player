/*
[INPUT]: 依赖同包 DoubleTapAction
[OUTPUT]: 导出 PlayerGesturePolicy（effectiveDoubleTapAction 关闭快进/快退时保留中间播放暂停、shouldSeekHorizontally、shouldEnterLongPressSpeed）
[POS]: domain 层的播放手势开关纯判断规则。PlayerGestureHost 与 PlayerGestureLayer 按设置中的横向滑动、双击与长按倍速三个开关调用它决定手势是否生效；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

object PlayerGesturePolicy {
    /** 双击左右快进/快退开关开启时返回原动作；关闭时仅保留中间双击播放/暂停，两侧 seek 返回 null。 */
    fun effectiveDoubleTapAction(
        enabled: Boolean,
        action: DoubleTapAction,
    ): DoubleTapAction? = when {
        action == DoubleTapAction.TOGGLE_PLAY -> action
        enabled -> action
        else -> null
    }

    /** 横向滑动调进度开启且位移为非零有限值时才执行 seek。 */
    fun shouldSeekHorizontally(enabled: Boolean, deltaX: Float): Boolean =
        enabled && deltaX.isFinite() && deltaX != 0f

    /** 长按临时倍速开启时才进入长按倍速。 */
    fun shouldEnterLongPressSpeed(enabled: Boolean): Boolean = enabled
}
