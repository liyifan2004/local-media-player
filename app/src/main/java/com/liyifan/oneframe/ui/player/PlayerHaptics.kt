/*
[INPUT]: 依赖 Compose HapticFeedback 与 HapticFeedbackType；依赖 ui.components.AppHaptics
[OUTPUT]: 导出 performPlayerHaptic（hapticsEnabled=false 时不调用平台触觉）与 gatedPlayerHapticFeedback（稳定包装 HapticFeedback，按最新 enabled 状态决定是否转发）
[POS]: ui/player 的触觉反馈统一闸门。PlayerScreenActions 与 PlayerGestureHost 的自定义触觉统一经 performPlayerHaptic 发出；PlayerControls 经 gatedPlayerHapticFeedback 用 LocalHapticFeedback 包裹 PlayerSeekBar，使拖动进度条与端点磁吸触觉即时受 settings.hapticsEnabled 控制；不接管系统默认触觉。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.liyifan.oneframe.ui.components.AppHaptics

internal fun performPlayerHaptic(
    haptic: HapticFeedback,
    hapticsEnabled: Boolean,
    type: HapticFeedbackType,
) {
    AppHaptics.perform(haptic = haptic, enabled = hapticsEnabled, type = type)
}

internal fun gatedPlayerHapticFeedback(
    delegate: HapticFeedback,
    hapticsEnabled: () -> Boolean,
): HapticFeedback = object : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        performPlayerHaptic(delegate, hapticsEnabled(), hapticFeedbackType)
    }
}
