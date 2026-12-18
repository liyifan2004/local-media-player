/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.settings（appearanceThemeGridThemes、appearanceModeForPreviewCard、isLegacyAppearanceTheme）与 domain.AppThemeId
[OUTPUT]: 导出 SettingsThemeGridPolicyTest（外观主题网格仅含 Zinc Light/Zinc Dark、旧七套主题仅显示旧主题提示且 Zinc 卡对应浅深模式、ThemeGrid 源码不遍历 AppThemeId.entries 且为 SettingLabel 标题 + 可点预览卡无独立选中态、BoxWithConstraints 经 ScreenLayoutPolicy.themeGridColumns 依据宽度与字体倍率降单列并保持两卡等高，4 个用例）
[POS]: test/ui/settings 的外观主题精简纯规则与响应式网格源码门禁。锁定设置外观页只展示 Zinc 浅色与深色两张预览卡，其余主题仍保留在枚举中用于旧备份兼容，预览卡仅作快捷切换到对应浅深模式，并锁定大字号单列与两卡等高。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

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
    fun legacy_themes_show_legacy_hint_while_zinc_cards_target_light_and_dark_modes() {
        val legacyThemes = AppThemeId.entries.filterNot { it in appearanceThemeGridThemes() }
        assertEquals(7, legacyThemes.size)
        legacyThemes.forEach { theme ->
            assertTrue("$theme 应判定为旧主题", isLegacyAppearanceTheme(theme))
            assertNull("$theme 不得映射到预览卡模式", appearanceModeForPreviewCard(theme))
        }
        appearanceThemeGridThemes().forEach { theme ->
            assertFalse("$theme 不应判定为旧主题", isLegacyAppearanceTheme(theme))
            assertEquals(theme, appearanceModeTargetThemeId(appearanceModeForPreviewCard(theme)!!))
        }
        assertEquals(AppearanceMode.LIGHT, appearanceModeForPreviewCard(AppThemeId.ZINC_LIGHT))
        assertEquals(AppearanceMode.DARK, appearanceModeForPreviewCard(AppThemeId.ZINC_DARK))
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
            "ThemeGrid 使用精简主题列表、SettingLabel 标题层级与旧主题提示资源",
            source.contains("appearanceThemeGridThemes()") &&
                source.contains("SettingLabel(") &&
                source.contains("R.string.settings_theme_section_subtitle") &&
                source.contains("R.string.settings_theme_legacy_hint") &&
                source.contains("R.string.settings_theme_section_title"),
        )
        val gridCode = KotlinSourceScanner.maskNonCode(source)
        val cardStart = gridCode.indexOf("private fun ThemeCard(")
        assertTrue("应找到 ThemeCard 实现", cardStart >= 0)
        val cardBlock = gridCode.substring(cardStart)
        assertTrue(
            "主题预览卡只作为 Role.Button 快捷入口并复用形状焦点环",
            cardBlock.contains("role = Role.Button") &&
                cardBlock.contains("rememberAppFocusIndicationForShape(shape)") &&
                cardBlock.contains("border(AppComponentTokens.CardBorderWidth, appColors.controlBorder, shape)"),
        )
        assertFalse(
            "主题预览卡不得绘制独立选中描边或勾选标记",
            cardBlock.contains("selectable(") ||
                cardBlock.contains("selected =") ||
                cardBlock.contains("AppIcons.Check"),
        )
    }

    @Test
    fun theme_grid_uses_responsive_columns_and_single_column_at_large_font() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/settings/SettingsThemeSection.kt" }
            .readText(Charsets.UTF_8)
        val code = KotlinSourceScanner.maskNonCode(source)
        val gridStart = code.indexOf("internal fun ThemeGrid(")
        val cardStart = code.indexOf("private fun ThemeCard(", gridStart)
        assertTrue("应找到 ThemeGrid 实现块", gridStart >= 0 && cardStart > gridStart)
        val gridBlock = code.substring(gridStart, cardStart)
        assertTrue(
            "ThemeGrid 必须以 BoxWithConstraints 读取可用宽度并经 ScreenLayoutPolicy.themeGridColumns 结合 fontScale 决定列数",
            gridBlock.contains("BoxWithConstraints(") &&
                gridBlock.contains("ScreenLayoutPolicy.themeGridColumns(maxWidth.value, fontScale)"),
        )
        assertTrue(
            "多列分支保留 Row + height(IntrinsicSize.Max) 使两卡等高，单列分支纵向堆叠并保留卡片间距",
            gridBlock.contains("Row(") &&
                gridBlock.contains("height(IntrinsicSize.Max)") &&
                gridBlock.contains("fillMaxHeight()") &&
                gridBlock.contains("Column(") &&
                gridBlock.contains("Arrangement.spacedBy(AppSpacing.cardGap)") &&
                gridBlock.contains("reserveTextLines = true"),
        )
        val cardBlock = code.substring(cardStart)
        assertTrue(
            "ThemeCard 单列时以 minLines 预留标题与描述行数保持两卡等高，并保留大字号 2/4 行省略",
            cardBlock.contains("reserveTextLines: Boolean = false") &&
                cardBlock.contains("minLines = if (reserveTextLines) titleMaxLines else 1") &&
                cardBlock.contains("minLines = if (reserveTextLines) descriptionMaxLines else 1") &&
                cardBlock.contains("val titleMaxLines = if (largeFont) 2 else 1") &&
                cardBlock.contains("val descriptionMaxLines = if (largeFont) 4 else 2"),
        )
        assertTrue(
            "大字体降单列阈值复用 ScreenLayoutPolicy.THEME_GRID_LARGE_FONT_SCALE",
            gridBlock.contains("ScreenLayoutPolicy.THEME_GRID_LARGE_FONT_SCALE"),
        )
    }
}
