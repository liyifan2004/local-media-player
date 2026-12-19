/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner；依赖主源码 ui.settings（AppearanceMode、appearanceModeFor、appearanceModeTargetThemeId、appearanceModeForPreviewCard）与 domain.AppThemeId；读取 SettingsThemeSection.kt 与 SettingsAppearancePage.kt
[OUTPUT]: 导出 AppearanceModePolicyTest（跟随系统与固定浅深模式映射、浅色/深色目标主题为 Zinc Light/Dark、外观页三段等宽选择位于九套主题网格上方且主题卡直接选择主题并关闭跟随、资源源码门禁，3 个用例）
[POS]: test/ui/settings 的外观明暗模式纯 JVM 测试与源码门禁。锁定跟随系统/浅色/深色三段选择与 followSystemTheme/themeId 的映射及任意主题明暗兼容，并锁定主题网格直接选择主题且明暗模式位于其上方。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.ui.theme.toPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppearanceModePolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(path: String): String = KotlinSourceScanner.kotlinSources(mainJavaDir)
        .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
        .readText(Charsets.UTF_8)

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun follow_system_flag_maps_to_system_mode_regardless_of_theme() {
        assertEquals(AppearanceMode.SYSTEM, appearanceModeFor(AppThemeId.ZINC_LIGHT, true))
        assertEquals(AppearanceMode.SYSTEM, appearanceModeFor(AppThemeId.ZINC_DARK, true))
        assertEquals(AppearanceMode.SYSTEM, appearanceModeFor(AppThemeId.INK_GILT, true))
    }

    @Test
    fun explicit_themes_map_by_lightness_and_modes_keep_theme_family() {
        assertEquals(AppearanceMode.LIGHT, appearanceModeFor(AppThemeId.ZINC_LIGHT, false))
        assertEquals(AppearanceMode.DARK, appearanceModeFor(AppThemeId.ZINC_DARK, false))
        assertEquals(AppearanceMode.LIGHT, appearanceModeFor(AppThemeId.PAPER_CINNABAR, false))
        assertEquals(AppearanceMode.DARK, appearanceModeFor(AppThemeId.INK_GILT, false))
        assertEquals(AppearanceMode.LIGHT, appearanceModeFor(AppThemeId.MOON_BAMBOO, false))
        assertEquals(AppearanceMode.DARK, appearanceModeFor(AppThemeId.AMOLED_BLACK, false))
        assertNull(appearanceModeTargetThemeId(AppearanceMode.SYSTEM, AppThemeId.ZINC_LIGHT))
        assertEquals(
            AppThemeId.PAPER_CINNABAR,
            appearanceModeTargetThemeId(AppearanceMode.LIGHT, AppThemeId.INK_GILT),
        )
        assertEquals(
            AppThemeId.INK_GILT,
            appearanceModeTargetThemeId(AppearanceMode.DARK, AppThemeId.PAPER_CINNABAR),
        )
        assertEquals(
            AppThemeId.PINE_PERSIMMON,
            appearanceModeTargetThemeId(AppearanceMode.DARK, AppThemeId.MOON_BAMBOO),
        )
        assertEquals(
            AppThemeId.ZINC_LIGHT,
            appearanceModeTargetThemeId(AppearanceMode.LIGHT, AppThemeId.AMOLED_BLACK),
        )
    }

    @Test
    fun every_theme_maps_to_light_or_dark_by_palette_and_follow_system_wins() {
        AppThemeId.entries.forEach { theme ->
            val expected = if (theme.toPalette().isLight) AppearanceMode.LIGHT else AppearanceMode.DARK
            assertEquals("$theme 显式选择时按调色板明暗映射", expected, appearanceModeFor(theme, followSystemTheme = false))
            assertEquals("$theme 跟随系统时统一映射 SYSTEM", AppearanceMode.SYSTEM, appearanceModeFor(theme, followSystemTheme = true))
        }
        assertEquals(4, AppThemeId.entries.count { it.toPalette().isLight })
        assertEquals(5, AppThemeId.entries.count { !it.toPalette().isLight })
    }

    @Test
    fun appearance_mode_section_renders_three_equal_width_chips_above_theme_grid() {
        val themeSection = source("ui/settings/SettingsThemeSection.kt")
        assertTrue(
            "外观主题控件必须导出三段模式与映射纯规则",
            themeSection.contains("internal enum class AppearanceMode") &&
                themeSection.contains("AppearanceMode.SYSTEM") &&
                themeSection.contains("AppearanceMode.LIGHT") &&
                themeSection.contains("AppearanceMode.DARK"),
        )
        assertTrue(
            "三段选择使用现有 ChoiceChip tonal 风格等宽三枚与 selectableGroup 语义",
            themeSection.contains("internal fun AppearanceModeSection(") &&
                themeSection.contains("ChoiceChip(") &&
                !themeSection.contains("expand =") &&
                themeSection.contains(".weight(1f)") &&
                themeSection.contains("selectableGroup()") &&
                themeSection.contains("R.string.settings_option_content_description_format"),
        )
        assertTrue(
            "三段选择读取 appearance_mode_* 资源",
            themeSection.contains("R.string.appearance_mode_title") &&
                themeSection.contains("R.string.appearance_mode_subtitle") &&
                themeSection.contains("R.string.appearance_mode_system") &&
                themeSection.contains("R.string.appearance_mode_light") &&
                themeSection.contains("R.string.appearance_mode_dark"),
        )
        val screen = source("ui/settings/SettingsAppearancePage.kt")
        val appearanceBlock = screen
        assertTrue(
            "找不到外观页区块",
            appearanceBlock.contains("internal fun LazyListScope.settingsAppearanceItems("),
        )
        assertTrue(
            "外观页顶部先渲染主题模式卡再渲染主题网格",
            appearanceBlock.contains("item(key = \"appearance-mode-card\"") &&
                appearanceBlock.contains("AppearanceModeSection(") &&
                appearanceBlock.contains("appearanceModeFor(") &&
                appearanceBlock.contains("item(key = \"theme-grid\"") &&
                appearanceBlock.indexOf("appearance-mode-card") < appearanceBlock.indexOf("theme-grid"),
        )
        assertTrue(
            "浅色/深色选择在关闭跟随后写入当前主题的配对主题",
            screen.contains("appearanceModeTargetThemeId(mode, settings.themeId)") &&
                screen.contains("wasFollowing || settings.themeId != targetTheme"),
        )
        assertTrue(
            "主题预览卡位于统一 SettingsCard 内，点击主题卡直接选择该主题并在跟随系统时先关闭跟随",
            appearanceBlock.contains("SettingsCard {") &&
                appearanceBlock.contains("ThemeGrid(") &&
                appearanceBlock.contains("actions.onFollowSystemThemeChange(false)") &&
                appearanceBlock.contains("actions.onThemeSelect(chosen)"),
        )
        assertTrue(
            "ThemeGrid 标题采用 SettingLabel 层级并按当前明暗显示主题说明",
            themeSection.contains("SettingLabel(") &&
                themeSection.contains("R.string.settings_theme_section_subtitle_light") &&
                themeSection.contains("R.string.settings_theme_section_subtitle_dark") &&
                themeSection.contains("selectableCardBorder("),
        )
        assertTrue(
            "主题卡以 Role.RadioButton 可选状态呈现当前主题",
            themeSection.contains("role = Role.RadioButton") &&
                themeSection.contains("selected = theme == effectiveTheme"),
        )
        assertFalse(
            "外观页不再保留旧主题判断与预览卡模式映射",
            themeSection.contains("isLegacyAppearanceTheme") ||
                themeSection.contains("appearanceModeForPreviewCard"),
        )
        assertFalse(
            "外观页不再保留旧跟随系统开关行",
            appearanceBlock.contains("settings_follow_system_title") ||
                appearanceBlock.contains("follow-system-theme"),
        )
        val zh = resource("values/strings_settings.xml")
        val en = resource("values-en/strings_settings.xml")
        listOf(
            "appearance_mode_title",
            "appearance_mode_subtitle",
            "appearance_mode_system",
            "appearance_mode_light",
            "appearance_mode_dark",
        ).forEach { name ->
            assertTrue("中文字符串缺少 $name", zh.contains("<string name=\"$name\">"))
            assertTrue("英文字符串缺少 $name", en.contains("<string name=\"$name\">"))
        }
        assertTrue(zh.contains("<string name=\"appearance_mode_system\">跟随系统</string>"))
        assertTrue(zh.contains("<string name=\"appearance_mode_light\">浅色</string>"))
        assertTrue(zh.contains("<string name=\"appearance_mode_dark\">深色</string>"))
        val zhSettings = resource("values/strings_settings.xml")
        val enSettings = resource("values-en/strings_settings.xml")
        assertTrue(
            "主题区与预览说明资源在中英资源中存在",
            zhSettings.contains("<string name=\"settings_theme_section_subtitle_light\">") &&
                zhSettings.contains("<string name=\"settings_theme_section_subtitle_dark\">") &&
                enSettings.contains("<string name=\"settings_theme_section_subtitle_light\">") &&
                enSettings.contains("<string name=\"settings_theme_section_subtitle_dark\">"),
        )
    }
}
