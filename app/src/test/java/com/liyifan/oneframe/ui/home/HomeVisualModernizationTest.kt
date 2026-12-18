/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/home/HomeComponents.kt、ui/home/HomeRails.kt 与 ui/home/HomeScreen.kt
[OUTPUT]: 导出 HomeVisualModernizationTest（首页文件夹卡无描边并使用 large 圆角与 titleMedium 标题、封面 16:9 比例、空态限宽与 Hero 按钮层级统一、轨道头复用 SectionHeader 与 medium 圆角卡片，4 个用例）
[POS]: test/ui/home 的首页视觉现代化源码门禁。锁定首页卡片去描边改底色分层、标题元信息层级、封面比例、空态说明宽度上限、Hero 次级按钮底色统一与轨道头统一 SectionHeader。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HomeVisualModernizationTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    private fun functionBlock(code: String, startMarker: String, endMarker: String): String {
        val start = code.indexOf(startMarker)
        val end = code.indexOf(endMarker, start + startMarker.length)
        assertTrue("找不到 $startMarker 区块", start >= 0 && end > start)
        return code.substring(start, end)
    }

    @Test
    fun folder_tile_uses_borderless_surface_large_radius_and_title_hierarchy() {
        val code = codeOf("ui/home/HomeComponents.kt")
        val tile = functionBlock(code, "internal fun FolderTile(", "@Composable\ninternal fun FolderGroupHeader(")
        assertFalse("FolderTile 不得再使用外框描边", tile.contains("BorderStroke") || tile.contains("border ="))
        assertTrue(
            "FolderTile 必须使用 surface 底色与 shapes.large 16dp 圆角",
            tile.contains("color = appColors.surface") && tile.contains("shape = MaterialTheme.shapes.large"),
        )
        assertTrue(
            "FolderTile 标题必须使用 titleMedium",
            tile.contains("style = MaterialTheme.typography.titleMedium"),
        )
        assertTrue(
            "FolderTile 封面必须使用 16:9 比例",
            tile.contains("aspectRatio(if (wide) 2.8f else 16f / 9f)"),
        )
        assertTrue(
            "FolderTile 更多按钮应使用克制的 28dp 遮罩圆与 16dp 图标",
            tile.contains("size(AppIconSize.s28)") && tile.contains("size(AppIconSize.s16)"),
        )
    }

    @Test
    fun empty_home_caps_description_width_and_keeps_compact_actions() {
        val code = codeOf("ui/home/HomeComponents.kt")
        val empty = functionBlock(code, "internal fun EmptyHome(", "\n}\n")
        assertTrue(
            "EmptyHome 必须把空态内容限制到 AppLayout.dialogMaxWidth 宽度",
            empty.contains("widthIn(max = AppLayout.dialogMaxWidth)"),
        )
        assertTrue(
            "EmptyHome 主按钮保留强调层级、次按钮使用 secondary 样式",
            empty.contains("AppPrimaryButton(") && empty.contains("AppSecondaryButton("),
        )
    }

    @Test
    fun hero_buttons_share_padding_and_restrained_secondary_surface() {
        val code = codeOf("ui/home/HomeComponents.kt")
        val hero = functionBlock(code, "internal fun ContinueHeroCard(", "@Composable\ninternal fun FolderTile(")
        assertTrue(
            "Hero 次级按钮必须使用 OverlayPillScrim 底色与统一 20dp 水平内边距",
            hero.contains("MediaOverlayTokens.OverlayPillScrim") &&
                hero.contains("horizontal = Spacing.s20, vertical = Spacing.s8"),
        )
        assertTrue(
            "Hero 主按钮与次级按钮图标文案间距统一为 8dp",
            Regex("""Spacer\(Modifier\.width\(Spacing\.s8\)\)""").findAll(hero).count() >= 2,
        )
    }

    @Test
    fun rails_use_shared_section_header_and_medium_card_radius() {
        val rails = codeOf("ui/home/HomeRails.kt")
        assertTrue(
            "最近播放标题必须复用 SectionHeader 并在大字号下保留独立操作行",
            rails.contains("SectionHeader(") &&
                rails.contains("trailing = {") &&
                rails.contains("R.string.home_recently_played"),
        )
        assertFalse("HomeRails 不得保留旧 RecentRailTitle 私有标题", rails.contains("RecentRailTitle"))
        assertTrue(
            "轨道卡片与封面统一 shapes.medium 圆角",
            Regex("""MaterialTheme\.shapes\.medium""").findAll(rails).count() >= 4 &&
                !rails.contains("MaterialTheme.shapes.small"),
        )
        assertTrue(
            "轨道卡片标题与封面间距收敛为 8dp",
            rails.contains("Spacer(Modifier.height(Spacing.s8))") &&
                !rails.contains("Spacer(Modifier.height(AppSpacing.sectionHeaderGap))"),
        )
    }
}
