/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（AppThemeId、SettingsCodec、StartupThemePolicy）
[OUTPUT]: 导出 StartupThemePolicyTest（存储主题、非法键回退、跟随系统深浅配对解析断言）
[POS]: test/domain 的启动主题纯规则测试。锁定 MainActivity 冷启动主题解析与设置页主题/跟随系统行为一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StartupThemePolicyTest {
    @Test
    fun stored_theme_applies_when_follow_system_disabled() {
        assertEquals(
            AppThemeId.INK_GILT,
            StartupThemePolicy.resolve(
                storedThemeKey = AppThemeId.INK_GILT.storageKey,
                followSystemTheme = false,
                systemDark = false,
            ),
        )
        assertEquals(
            AppThemeId.MOON_BAMBOO,
            StartupThemePolicy.resolve(
                storedThemeKey = AppThemeId.MOON_BAMBOO.storageKey,
                followSystemTheme = false,
                systemDark = true,
            ),
        )
    }

    @Test
    fun follow_system_resolves_paired_theme_from_stored_theme() {
        assertEquals(
            AppThemeId.ZINC_DARK,
            StartupThemePolicy.resolve(
                storedThemeKey = AppThemeId.ZINC_LIGHT.storageKey,
                followSystemTheme = true,
                systemDark = true,
            ),
        )
        assertEquals(
            AppThemeId.PAPER_CINNABAR,
            StartupThemePolicy.resolve(
                storedThemeKey = AppThemeId.INK_GILT.storageKey,
                followSystemTheme = true,
                systemDark = false,
            ),
        )
        assertEquals(
            AppThemeId.NIGHT_BERRY,
            StartupThemePolicy.resolve(
                storedThemeKey = AppThemeId.ROSE_PLUM.storageKey,
                followSystemTheme = true,
                systemDark = true,
            ),
        )
    }

    @Test
    fun missing_or_invalid_stored_key_falls_back_to_default_theme() {
        assertEquals(
            AppThemeId.ZINC_LIGHT,
            StartupThemePolicy.resolve(null, followSystemTheme = false, systemDark = true),
        )
        assertEquals(
            AppThemeId.ZINC_LIGHT,
            StartupThemePolicy.resolve("legacy_blue", followSystemTheme = false, systemDark = true),
        )
        assertEquals(
            AppThemeId.ZINC_DARK,
            StartupThemePolicy.resolve("legacy_blue", followSystemTheme = true, systemDark = true),
        )
    }
}
