/*
[INPUT]: 依赖 JUnit 4、test/testing.KotlinSourceScanner；依赖主源码 ui.settings.themeToPersistOnFollowSystemChange、domain.AppThemeId 与页面源码
[OUTPUT]: 导出 SettingsFollowSystemThemeTest（关闭跟随系统前保存当前生效主题纯规则、概览行复用 SettingsEntryRow 且入口行 ChevronRight 统一 AppIconSize.s20 RTL 镜像、统计文件夹名允许两行、LongPressInfoRow 标题与芯片左缘对齐无前置图标缩进、图标卡禁用外观统一 borderSubtle/textTertiary 无手写透明度、三处设置对话框标题 heading 与主题网格大字体单列源码门禁）
[POS]: test/ui/settings 的交互与外观回归门禁。锁定关闭跟随系统不跳回旧主题、图标尺寸使用既有 token、大字号文件夹名不截断、禁用外观统一 token、设置对话框标题具备 heading 语义且主题网格大字体降单列。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsFollowSystemThemeTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    @Test
    fun disabling_follow_system_freezes_current_effective_theme() {
        assertEquals(
            AppThemeId.INK_GILT,
            themeToPersistOnFollowSystemChange(
                currentTheme = AppThemeId.PAPER_CINNABAR,
                currentlyFollowing = true,
                nextFollowing = false,
                systemDark = true,
            ),
        )
        assertEquals(
            AppThemeId.PAPER_CINNABAR,
            themeToPersistOnFollowSystemChange(
                currentTheme = AppThemeId.PAPER_CINNABAR,
                currentlyFollowing = true,
                nextFollowing = false,
                systemDark = false,
            ),
        )
        assertEquals(
            AppThemeId.ZINC_DARK,
            themeToPersistOnFollowSystemChange(
                currentTheme = AppThemeId.ZINC_LIGHT,
                currentlyFollowing = false,
                nextFollowing = true,
                systemDark = true,
            ),
        )
        assertNull(
            themeToPersistOnFollowSystemChange(
                currentTheme = AppThemeId.ZINC_LIGHT,
                currentlyFollowing = false,
                nextFollowing = false,
                systemDark = false,
            ),
        )
    }

    @Test
    fun settings_design_tokens_heading_and_disabled_appearance_are_unified() {
        val screen = source("ui/settings/SettingsScreen.kt")
        val components = source("ui/settings/SettingsComponents.kt")
        assertTrue(
            "概览行复用 SettingsEntryRow 且入口行 ChevronRight 统一使用 AppIconSize.s20 并 RTL 镜像",
            screen.contains("SettingsEntryRow(") &&
                !screen.contains("SettingsCategoryRow(") &&
                Regex("""imageVector = AppIcons\.ChevronRight,[\s\S]*?size\(AppIconSize\.s20\)[\s\S]*?scale\(scaleX = if \(isRtl\) -1f else 1f, scaleY = 1f\)""")
                    .containsMatchIn(components),
        )
        val stats = source("ui/settings/SettingsLibraryStatsSection.kt")
        assertTrue(
            "统计文件夹名允许两行避免 200% 字体截断",
            stats.contains("text = folderName") && stats.contains("maxLines = 2"),
        )
        assertTrue(
            "图标样式卡禁用时统一使用 textTertiary 标签色与 borderSubtle 描边，不再叠加手写透明度",
            components.contains("if (enabled) appColors.textPrimary else appColors.textTertiary") &&
                components.contains("BorderStroke(AppComponentTokens.CardBorderWidth, appColors.borderSubtle)") &&
                !components.contains(".alpha(if (enabled)"),
        )
        val longPressStart = components.indexOf("internal fun LongPressInfoRow(")
        val longPressEnd = components.indexOf("internal fun Modifier.selectableCardBorder(", longPressStart)
        assertTrue("找不到 LongPressInfoRow 实现块", longPressStart >= 0 && longPressEnd > longPressStart)
        val longPressBlock = components.substring(longPressStart, longPressEnd)
        assertTrue(
            "LongPressInfoRow 标题与下方 ChoiceChip 芯片同左缘对齐，不再由前置图标缩进",
            longPressBlock.indexOf("text = sectionTitle") in 0 until longPressBlock.indexOf("FlowRow(") &&
                !longPressBlock.contains("AppIcons.FastForward") &&
                !longPressBlock.contains("Icon("),
        )
        listOf(
            "ui/settings/SettingsResetSection.kt",
            "ui/settings/SettingsMissingMediaSection.kt",
            "ui/settings/SettingsBackupSection.kt",
        ).forEach { path ->
            val code = source(path)
            assertTrue(
                "$path 确认对话框标题必须具备 heading 语义",
                code.contains("Modifier.semantics { heading() }") &&
                    code.contains("import androidx.compose.ui.semantics.heading"),
            )
        }
    }

    @Test
    fun theme_grid_switches_to_single_column_for_large_font_scale() {
        val themeSection = source("ui/settings/SettingsThemeSection.kt")
        assertTrue(
            "外观主题网格必须经 ScreenLayoutPolicy.themeGridColumns 按可用宽度与字体倍率排布",
            themeSection.contains("ScreenLayoutPolicy.themeGridColumns(maxWidth.value, fontScale)") &&
                themeSection.contains("BoxWithConstraints("),
        )
        assertTrue(
            "大字体单列分支必须纵向堆叠主题卡并预留行数保持等高",
            themeSection.contains("if (columns > 1)") &&
                themeSection.contains("reserveTextLines = true") &&
                themeSection.contains("minLines = if (reserveTextLines) titleMaxLines else 1") &&
                themeSection.contains("minLines = if (reserveTextLines) descriptionMaxLines else 1"),
        )
        assertTrue(
            "大字体单列阈值复用共享常量 1.5×",
            themeSection.contains("ScreenLayoutPolicy.THEME_GRID_LARGE_FONT_SCALE"),
        )
    }
}
