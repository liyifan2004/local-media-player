/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.theme.computeCombinedFontScale、TELEVISION_FONT_SCALE_MULTIPLIER 与 MAX_COMBINED_FONT_SCALE
[OUTPUT]: 导出 TvTypographyPolicyTest（TV 字号倍率 1.2×、仅 TV 生效、应用倍率夹取与总倍率 2.0× 封顶测试）
[POS]: ui/theme 的 TV 字号策略单元测试。锁定 TV 10-foot 字号放大不改变触屏手机倍率，且始终受总倍率上限约束。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class TvTypographyPolicyTest {
    @Test
    fun television_multiplier_is_within_ten_foot_range() {
        assertEquals(1.2f, TELEVISION_FONT_SCALE_MULTIPLIER, 0.0001f)
        assertEquals(2.0f, MAX_COMBINED_FONT_SCALE, 0.0001f)
    }

    @Test
    fun touch_phone_scale_matches_existing_behavior() {
        assertEquals(1.0f, computeCombinedFontScale(1f, 1f, television = false), 0.0001f)
        assertEquals(1.3f, computeCombinedFontScale(1f, 1.3f, television = false), 0.0001f)
        assertEquals(1.15f, computeCombinedFontScale(1f, 1.15f, television = false), 0.0001f)
        assertEquals(0.9f, computeCombinedFontScale(1f, 0.9f, television = false), 0.0001f)
        assertEquals(1.8f, computeCombinedFontScale(1.5f, 1.2f, television = false), 0.0001f)
    }

    @Test
    fun television_applies_extra_scale_and_respects_total_cap() {
        assertEquals(1.2f, computeCombinedFontScale(1f, 1f, television = true), 0.0001f)
        assertEquals(1.08f, computeCombinedFontScale(1f, 0.9f, television = true), 0.0001f)
        assertEquals(1.38f, computeCombinedFontScale(1f, 1.15f, television = true), 0.0001f)
        assertEquals(1.56f, computeCombinedFontScale(1f, 1.3f, television = true), 0.0001f)
        assertEquals(2.0f, computeCombinedFontScale(2f, 1.3f, television = true), 0.0001f)
        assertEquals(2.0f, computeCombinedFontScale(1.7f, 1f, television = true), 0.0001f)
    }

    @Test
    fun invalid_system_scale_and_theme_scale_fall_back_safely() {
        assertEquals(1.2f, computeCombinedFontScale(Float.NaN, 1f, television = true), 0.0001f)
        assertEquals(1.2f, computeCombinedFontScale(Float.POSITIVE_INFINITY, 1f, television = true), 0.0001f)
        assertEquals(1.2f, computeCombinedFontScale(1f, Float.NaN, television = true), 0.0001f)
        assertEquals(1.0f, computeCombinedFontScale(Float.NaN, Float.NaN, television = false), 0.0001f)
        assertEquals(1.4f, computeCombinedFontScale(1f, 5f, television = false), 0.0001f)
    }
}
