/*
[INPUT]: 依赖 JUnit 4；依赖 ui.theme 的 AppThemePreviewTokens、Spacing 与 AppComponentTokens
[OUTPUT]: 导出 ThemePreviewTokensTest（主题迷你样张容器高度容纳上下内边距与双行内容，且高于 48dp 触控基线 2 个用例）
[POS]: test/ui/theme 的主题迷你样张尺寸单测。锁定 AppThemePreviewTokens.previewHeight 足以容纳第二行强调色条与进度轨，防止主题卡样张再次被固定 48dp 高度裁切。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePreviewTokensTest {
    @Test
    fun preview_height_fits_two_row_mini_preview_content() {
        val requiredContentHeight =
            Spacing.s12.value * 2f +
                AppThemePreviewTokens.swatchHeight.value +
                Spacing.s8.value +
                AppThemePreviewTokens.barHeight.value
        assertTrue(
            "AppThemePreviewTokens.previewHeight=${AppThemePreviewTokens.previewHeight} " +
                "小于双行样张所需高度 ${requiredContentHeight}dp",
            AppThemePreviewTokens.previewHeight.value >= requiredContentHeight,
        )
    }

    @Test
    fun preview_height_exceeds_touch_target_baseline() {
        assertTrue(
            "AppThemePreviewTokens.previewHeight 必须高于 48dp 触控基线以容纳双行样张内容",
            AppThemePreviewTokens.previewHeight > AppComponentTokens.TouchTarget,
        )
    }
}
