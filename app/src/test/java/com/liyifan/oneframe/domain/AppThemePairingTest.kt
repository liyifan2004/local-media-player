/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.AppThemeId 的明暗配对与 resolveThemeId
[OUTPUT]: 导出 AppThemePairingTest（四组浅深配对主题、跟随系统深浅解析与主题场景描述测试）
[POS]: domain 层主题配对规则的单元测试。锁定 ZINC_LIGHT↔ZINC_DARK、PAPER_CINNABAR↔INK_GILT、MOON_BAMBOO↔PINE_PERSIMMON、ROSE_PLUM↔NIGHT_BERRY 及系统深浅解析结果。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Rule
import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Test

class AppThemePairingTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun four_theme_pairs_map_to_dark_and_light_counterparts() {
        assertEquals(AppThemeId.ZINC_DARK, AppThemeId.ZINC_LIGHT.darkCounterpart())
        assertEquals(AppThemeId.ZINC_LIGHT, AppThemeId.ZINC_DARK.lightCounterpart())
        assertEquals(AppThemeId.INK_GILT, AppThemeId.PAPER_CINNABAR.darkCounterpart())
        assertEquals(AppThemeId.PAPER_CINNABAR, AppThemeId.INK_GILT.lightCounterpart())
        assertEquals(AppThemeId.PINE_PERSIMMON, AppThemeId.MOON_BAMBOO.darkCounterpart())
        assertEquals(AppThemeId.MOON_BAMBOO, AppThemeId.PINE_PERSIMMON.lightCounterpart())
        assertEquals(AppThemeId.NIGHT_BERRY, AppThemeId.ROSE_PLUM.darkCounterpart())
        assertEquals(AppThemeId.ROSE_PLUM, AppThemeId.NIGHT_BERRY.lightCounterpart())
    }

    @Test
    fun resolve_theme_id_follows_system_dark_mode_from_any_base_theme() {
        AppThemeId.entries.forEach { themeId ->
            assertEquals(themeId.darkCounterpart(), themeId.resolveThemeId(systemDark = true))
            assertEquals(themeId.lightCounterpart(), themeId.resolveThemeId(systemDark = false))
            assertEquals(
                themeId.resolveThemeId(systemDark = true),
                AppThemeId.resolveThemeId(themeId, systemDark = true),
            )
        }
    }
    @Test
    fun every_theme_description_contains_scene_positioning_and_is_distinct() {
        val descriptions = AppThemeId.entries.map { it.description }
        descriptions.forEach { description ->
            org.junit.Assert.assertTrue("主题描述为空", description.isNotBlank())
            org.junit.Assert.assertTrue(
                "主题描述缺少逗号分隔的场景与配色说明：$description",
                description.contains("，"),
            )
        }
        org.junit.Assert.assertEquals(AppThemeId.entries.size, descriptions.toSet().size)
    }

}
