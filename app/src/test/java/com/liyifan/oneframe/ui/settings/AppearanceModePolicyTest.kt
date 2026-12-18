/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner；依赖主源码 ui.settings（AppearanceMode、appearanceModeFor、appearanceModeTargetThemeId）与 domain.AppThemeId
[OUTPUT]: 导出 AppearanceModePolicyTest（跟随系统与固定浅深模式映射、浅色/深色目标主题为 Zinc Light/Dark、外观页顶部三段等宽选择与资源源码门禁，3 个用例）
[POS]: test/ui/settings 的外观明暗模式纯 JVM 测试与源码门禁。锁定跟随系统/浅色/深色三段选择与 followSystemTheme/themeId 的映射及旧存储主题兼容。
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

class AppearanceModePolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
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
    fun explicit_themes_map_by_lightness_and_pin_modes_target_zinc() {
        assertEquals(AppearanceMode.LIGHT, appearanceModeFor(AppThemeId.ZINC_LIGHT, false))
        assertEquals(AppearanceMode.DARK, appearanceModeFor(AppThemeId.ZINC_DARK, false))
        assertEquals(AppearanceMode.LIGHT, appearanceModeFor(AppThemeId.PAPER_CINNABAR, false))
        assertEquals(AppearanceMode.DARK, appearanceModeFor(AppThemeId.INK_GILT, false))
        assertEquals(AppearanceMode.LIGHT, appearanceModeFor(AppThemeId.MOON_BAMBOO, false))
        assertEquals(AppearanceMode.DARK, appearanceModeFor(AppThemeId.AMOLED_BLACK, false))
        assertNull(appearanceModeTargetThemeId(AppearanceMode.SYSTEM))
        assertEquals(AppThemeId.ZINC_LIGHT, appearanceModeTargetThemeId(AppearanceMode.LIGHT))
        assertEquals(AppThemeId.ZINC_DARK, appearanceModeTargetThemeId(AppearanceMode.DARK))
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
                themeSection.contains("expand = true") &&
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
        val screen = source("ui/settings/SettingsScreen.kt")
        val appearanceStart = screen.indexOf("SettingsPage.APPEARANCE -> {")
        val appearanceEnd = screen.indexOf("SettingsPage.PLAYBACK -> {", appearanceStart)
        assertTrue("找不到外观页区块", appearanceStart >= 0 && appearanceEnd > appearanceStart)
        val appearanceBlock = screen.substring(appearanceStart, appearanceEnd)
        assertTrue(
            "外观页顶部先渲染主题模式卡再渲染主题网格",
            appearanceBlock.contains("item(key = \"appearance-mode-card\"") &&
                appearanceBlock.contains("AppearanceModeSection(") &&
                appearanceBlock.contains("appearanceModeFor(") &&
                appearanceBlock.contains("item(key = \"theme-grid\"") &&
                appearanceBlock.indexOf("appearance-mode-card") < appearanceBlock.indexOf("theme-grid"),
        )
        assertTrue(
            "浅色/深色选择在关闭跟随后写入目标 Zinc 主题",
            screen.contains("appearanceModeTargetThemeId(mode)") &&
                screen.contains("if (wasFollowing || settings.themeId != targetTheme)"),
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
    }
}
