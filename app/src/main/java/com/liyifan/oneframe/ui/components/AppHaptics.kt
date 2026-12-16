/*
[INPUT]: 依赖 Compose HapticFeedback 与 HapticFeedbackType
[OUTPUT]: 导出 AppHaptics（perform / light / confirm / warning）
[POS]: ui/components 的触觉反馈语义封装。轻点用 TextHandleMove，确认与警告用 LongPress，统一受 enabled 开关控制；播放器 PlayerHaptics 委托 perform。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

object AppHaptics {
    fun perform(
        haptic: HapticFeedback,
        enabled: Boolean,
        type: HapticFeedbackType,
    ) {
        if (enabled) haptic.performHapticFeedback(type)
    }

    /** 轻点反馈：进度条拖动、步进微调。 */
    fun light(haptic: HapticFeedback, enabled: Boolean = true) =
        perform(haptic, enabled, HapticFeedbackType.TextHandleMove)

    /** 确认反馈：播放暂停、长按倍速起止等状态切换。 */
    fun confirm(haptic: HapticFeedback, enabled: Boolean = true) =
        perform(haptic, enabled, HapticFeedbackType.LongPress)

    /** 警告/边界反馈：到达端点、无效操作提示。 */
    fun warning(haptic: HapticFeedback, enabled: Boolean = true) =
        perform(haptic, enabled, HapticFeedbackType.LongPress)
}
