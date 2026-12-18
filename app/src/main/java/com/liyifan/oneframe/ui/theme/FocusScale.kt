/*
[INPUT]: 依赖 Compose foundation interaction（InteractionSource、collectIsFocusedAsState）、animation.core（animateFloatAsState、tween）、runtime（Composable、getValue）、ui.Modifier、ui.graphics.graphicsLayer、ui.components.rememberShouldScaleFocusedItem、同包 AppFocusDefaults、MotionDuration、MotionEasing
[OUTPUT]: 导出 @Composable Modifier.tvFocusScale(interactionSource)（仅 TV/键盘且非触摸探索时按实际焦点态在 1.0 与 AppFocusDefaults.TvFocusScale 间动画，graphicsLayer 只改绘制阶段缩放；触屏与触摸探索直接透传原 Modifier 不新增图层）
[POS]: ui/theme 的 TV/键盘焦点缩放唯一实现。调用方把该修饰挂在自身 clip/clickable 外层，使缩放不改变布局占位、不触发测量且不裁切焦点环；触屏与触摸探索直接返回原 Modifier 保持现状不缩放。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.liyifan.oneframe.ui.components.rememberShouldScaleFocusedItem

@Composable
fun Modifier.tvFocusScale(interactionSource: InteractionSource): Modifier {
    if (!rememberShouldScaleFocusedItem()) return this
    val focused by interactionSource.collectIsFocusedAsState()
    val scale = animateFloatAsState(
        targetValue = if (focused) AppFocusDefaults.TvFocusScale else 1f,
        animationSpec = tween(
            durationMillis = MotionDuration.Fast,
            easing = MotionEasing.Standard,
        ),
        label = "tv-focus-scale",
    )
    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
