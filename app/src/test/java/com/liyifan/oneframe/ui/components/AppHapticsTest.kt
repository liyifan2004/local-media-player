/*
[INPUT]: 依赖 JUnit 4；依赖 Compose HapticFeedback/HapticFeedbackType 与主源码 ui.components.AppHaptics
[OUTPUT]: 导出 AppHapticsTest（light/confirm/warning 类型映射与 enabled=false 过滤 2 个用例）
[POS]: ui/components 触觉语义封装的纯 JVM 单元测试。验证三类语义触觉与禁用开关。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import org.junit.Assert.assertEquals
import org.junit.Test

class AppHapticsTest {
    private class Recording : HapticFeedback {
        val types = mutableListOf<HapticFeedbackType>()
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            types += hapticFeedbackType
        }
    }

    @Test
    fun semantic_haptics_map_to_expected_types() {
        val haptic = Recording()
        AppHaptics.light(haptic)
        AppHaptics.confirm(haptic)
        AppHaptics.warning(haptic)
        assertEquals(
            listOf(
                HapticFeedbackType.TextHandleMove,
                HapticFeedbackType.LongPress,
                HapticFeedbackType.LongPress,
            ),
            haptic.types,
        )
    }

    @Test
    fun disabled_haptics_are_dropped() {
        val haptic = Recording()
        AppHaptics.light(haptic, enabled = false)
        AppHaptics.confirm(haptic, enabled = false)
        assertEquals(emptyList<HapticFeedbackType>(), haptic.types)
    }
}
