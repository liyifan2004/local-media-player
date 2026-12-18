/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.settings（appearanceThemeGridThemes、appearanceThemeGridSelection、isLegacyAppearanceTheme）与 domain.AppThemeId
[OUTPUT]: 导出 SettingsThemeGridPolicyTest（外观主题网格仅含 Zinc Light/Zinc Dark、旧七套主题不选中并提示、ThemeGrid 源码不遍历 AppThemeId.entries，3 个用例）
[POS]: test/ui/settings 的外观主题精简纯规则与源码门禁。锁定设置外观页只展示 Zinc 浅色与深色两张卡片，其余主题仍保留在枚举中用于旧备份兼容。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsThemeGridPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    @Test
    fun appearance_grid_lists_only_zinc_light_and_dark() {
        assertEquals(
            listOf(AppThemeId.ZINC_LIGHT, AppThemeId.ZINC_DARK),
            appearanceThemeGridThemes(),
        )
    }

    @Test
    fun legacy_themes_are_not_selected_while_zinc_themes_are_selected() {
        val legacyThemes = AppThemeId.entries.filterNot { it in appearanceThemeGridThemes() }
        assertEquals(7, legacyThemes.size)
        legacyThemes.forEach { theme ->
            assertTrue("$theme 应判定为旧主题", isLegacyAppearanceTheme(theme))
            assertNull("$theme 不得在外观网格中显示选中态", appearanceThemeGridSelection(theme))
        }
        appearanceThemeGridThemes().forEach { theme ->
            assertFalse("$theme 不应判定为旧主题", isLegacyAppearanceTheme(theme))
            assertEquals(theme, appearanceThemeGridSelection(theme))
        }
    }

    @Test
    fun theme_grid_source_does_not_enumerate_all_theme_entries() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/settings/SettingsThemeSection.kt" }
            .readText(Charsets.UTF_8)
        assertFalse(
            "ThemeGrid 不得继续遍历 AppThemeId.entries 展示九套主题",
            KotlinSourceScanner.stripComments(source).contains("AppThemeId.entries"),
        )
        assertTrue(
            "ThemeGrid 使用精简主题列表与旧主题提示资源",
            source.contains("appearanceThemeGridThemes()") &&
                source.contains("R.string.settings_theme_legacy_hint") &&
                source.contains("R.string.settings_theme_section_title"),
        )
    }
}
