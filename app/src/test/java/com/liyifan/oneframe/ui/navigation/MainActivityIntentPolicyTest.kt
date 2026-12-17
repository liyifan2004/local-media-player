/*
[INPUT]: 依赖 JUnit 4 与主源码 com.liyifan.oneframe.shouldHandleRestoredIncomingIntent
[OUTPUT]: 导出 MainActivityIntentPolicyTest（带 savedInstanceState 重建时已消费旧载荷跳过、新分享/深链/快捷方式指纹处理、空指纹跳过 3 个用例）
[POS]: test/ui/navigation 的 MainActivity 入口 Intent 恢复策略纯 JVM 单测。锁定带恢复状态重建时仅处理新的入口载荷，避免旧启动 Intent 被重复消费或新分享/深链被跳过。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import com.liyifan.oneframe.shouldHandleRestoredIncomingIntent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainActivityIntentPolicyTest {
    @Test
    fun skips_restored_payload_without_new_intent() {
        assertFalse(shouldHandleRestoredIncomingIntent(incomingFingerprint = null, handledFingerprint = null))
        assertFalse(
            shouldHandleRestoredIncomingIntent(
                incomingFingerprint = "   ",
                handledFingerprint = "deeplink:oneframe://player/7",
            ),
        )
    }

    @Test
    fun skips_already_consumed_launch_intent_replayed_with_saved_state() {
        val handled = "external:android.intent.action.SEND|video/mp4||content://media/1"
        assertFalse(
            shouldHandleRestoredIncomingIntent(
                incomingFingerprint = handled,
                handledFingerprint = handled,
            ),
        )
        assertFalse(
            shouldHandleRestoredIncomingIntent(
                incomingFingerprint = "shortcut:com.liyifan.oneframe.action.SEARCH",
                handledFingerprint = "shortcut:com.liyifan.oneframe.action.SEARCH",
            ),
        )
    }

    @Test
    fun handles_new_share_deeplink_or_shortcut_during_restore() {
        assertTrue(
            shouldHandleRestoredIncomingIntent(
                incomingFingerprint = "deeplink:oneframe://player/9",
                handledFingerprint = "deeplink:oneframe://player/7",
            ),
        )
        assertTrue(
            shouldHandleRestoredIncomingIntent(
                incomingFingerprint = "external:android.intent.action.VIEW|video/mp4|content://media/2|content://media/2",
                handledFingerprint = "external:android.intent.action.SEND|video/mp4||content://media/1",
            ),
        )
        assertTrue(
            shouldHandleRestoredIncomingIntent(
                incomingFingerprint = "shortcut:com.liyifan.oneframe.action.IMPORT",
                handledFingerprint = "shortcut:com.liyifan.oneframe.action.SEARCH",
            ),
        )
        assertTrue(
            shouldHandleRestoredIncomingIntent(
                incomingFingerprint = "deeplink:oneframe://folder/3",
                handledFingerprint = null,
            ),
        )
    }
}
