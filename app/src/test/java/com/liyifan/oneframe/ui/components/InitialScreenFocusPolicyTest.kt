/*
[INPUT]: 依赖 JUnit 4 与主源码 ui.components.shouldStartInitialScreenFocus
[OUTPUT]: 导出 InitialScreenFocusPolicyTest（首焦准入纯规则：未就绪/触屏不请求、同 key 只请求一次、状态 key 变化重新请求，3 个用例）
[POS]: test/ui/components 的初始焦点请求纯 JVM 单测。锁定输入模式翻转与重复 ready 不重跑首焦、只有状态 key 变化才允许再次请求，配合 rememberInitialScreenFocusRequester 使用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InitialScreenFocusPolicyTest {
    @Test
    fun not_ready_or_touch_phone_does_not_request_initial_focus() {
        assertFalse(shouldStartInitialScreenFocus(isReady = false, enabled = true, lastRequestedKey = null, currentKey = "ready"))
        assertFalse(shouldStartInitialScreenFocus(isReady = true, enabled = false, lastRequestedKey = null, currentKey = "ready"))
        assertTrue(shouldStartInitialScreenFocus(isReady = true, enabled = true, lastRequestedKey = null, currentKey = "ready"))
    }

    @Test
    fun same_key_requests_only_once_even_if_ready_toggles_or_input_mode_flips() {
        val key = "content"
        assertFalse(
            "同一状态 key 已请求过首焦后不得重复请求",
            shouldStartInitialScreenFocus(isReady = true, enabled = true, lastRequestedKey = key, currentKey = key),
        )
        assertFalse(
            "触屏手机首键翻转输入模式后 enabled 变为 true 仍不得重跑已请求的 key",
            shouldStartInitialScreenFocus(isReady = true, enabled = true, lastRequestedKey = key, currentKey = key),
        )
    }

    @Test
    fun state_key_change_allows_new_initial_focus_request() {
        assertTrue(
            "空态到内容态等 key 变化后重新允许请求首焦",
            shouldStartInitialScreenFocus(
                isReady = true,
                enabled = true,
                lastRequestedKey = "empty",
                currentKey = "content",
            ),
        )
    }
}
