/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.AppIconStyle 与 AppIconStylePolicy
[OUTPUT]: 导出 AppIconStylePolicyTest（三种样式存储键解析、大小写空白归一与非法值回退黑框白芯默认测试）
[POS]: domain 层应用图标样式纯规则的单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AppIconStylePolicyTest {
    @Test
    fun parse_accepts_all_three_storage_keys() {
        assertEquals(AppIconStyle.DEFAULT, AppIconStylePolicy.parse("default"))
        assertEquals(AppIconStyle.INVERTED, AppIconStylePolicy.parse("inverted"))
        assertEquals(AppIconStyle.BLACK_FRAME, AppIconStylePolicy.parse("black_frame"))
    }

    @Test
    fun parse_normalizes_case_and_whitespace() {
        assertEquals(AppIconStyle.INVERTED, AppIconStylePolicy.parse("  INVERTED "))
        assertEquals(AppIconStyle.BLACK_FRAME, AppIconStylePolicy.parse("Black_Frame"))
    }

    @Test
    fun parse_falls_back_to_black_frame_for_unknown_or_blank() {
        assertEquals(AppIconStyle.BLACK_FRAME, AppIconStylePolicy.DEFAULT_STYLE)
        assertEquals(AppIconStyle.BLACK_FRAME, AppIconStylePolicy.parse(null))
        assertEquals(AppIconStyle.BLACK_FRAME, AppIconStylePolicy.parse(""))
        assertEquals(AppIconStyle.BLACK_FRAME, AppIconStylePolicy.parse("   "))
        assertEquals(AppIconStyle.BLACK_FRAME, AppIconStylePolicy.parse("rainbow"))
        assertEquals(AppIconStyle.DEFAULT, AppIconStylePolicy.parse("default"))
        AppIconStyle.entries.forEach { style ->
            assertEquals(style, AppIconStylePolicy.parse(AppIconStylePolicy.storageKey(style)))
        }
    }
}
