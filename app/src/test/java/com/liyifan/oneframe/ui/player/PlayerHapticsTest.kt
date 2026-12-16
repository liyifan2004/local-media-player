/*
[INPUT]: 依赖 JUnit 4；依赖 Compose HapticFeedback 与 HapticFeedbackType；依赖主源码 ui.player.performPlayerHaptic 与 gatedPlayerHapticFeedback
[OUTPUT]: 导出 PlayerHapticsTest（performPlayerHaptic 开关过滤与 gatedPlayerHapticFeedback 实时读取最新 enabled 状态 2 个用例）
[POS]: ui/player 触觉统一闸门的纯 JVM 单元测试，不依赖 Android 振动服务；用记录型假 HapticFeedback 验证关闭后不转发、运行时切换后下一次调用立即生效。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerHapticsTest {
    private class RecordingHapticFeedback : HapticFeedback {
        val types = mutableListOf<HapticFeedbackType>()

        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            types += hapticFeedbackType
        }
    }

    @Test
    fun perform_player_haptic_only_forwards_when_enabled() {
        val haptic = RecordingHapticFeedback()
        performPlayerHaptic(haptic, true, HapticFeedbackType.LongPress)
        performPlayerHaptic(haptic, false, HapticFeedbackType.TextHandleMove)
        assertEquals(listOf(HapticFeedbackType.LongPress), haptic.types)
    }

    @Test
    fun gated_player_haptic_reads_latest_enabled_state() {
        val delegate = RecordingHapticFeedback()
        var enabled = true
        val gated = gatedPlayerHapticFeedback(delegate) { enabled }
        gated.performHapticFeedback(HapticFeedbackType.LongPress)
        enabled = false
        gated.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        enabled = true
        gated.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        assertEquals(
            listOf(HapticFeedbackType.LongPress, HapticFeedbackType.TextHandleMove),
            delegate.types,
        )
    }
}
