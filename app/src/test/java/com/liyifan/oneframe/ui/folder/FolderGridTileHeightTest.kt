/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/folder/FolderMediaItems.kt、ui/folder/FolderContent.kt 并调用 FolderGridPolicy 纯规则
[OUTPUT]: 导出 FolderGridTileHeightTest（子文件夹网格卡标题两行最小高度预留与禁用态无手写透明度门禁、大字号计数两行与同行等高、目录网格大字号降列纯规则与源码接线，5 个用例）
[POS]: test/ui/folder 的子文件夹网格卡同行等高、禁用外观与大字号完整可读门禁。标题按 titleMedium 两行行高预留最小高度，≥1.3× 时计数允许两行并预留两行高度，字体倍率 ≥1.5 时目录网格按倍率降列保证 360dp 2.0× 完整可读；媒体网格卡拆出后仍校验 FolderMediaItems.kt 内子文件夹卡与列表行的标题预留。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderGridTileHeightTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    @Test
    fun subfolder_grid_tile_reserves_two_line_title_height() {
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/FolderMediaItems.kt"
        }
        val source = KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
        val start = source.indexOf("internal fun SubfolderGridTile(")
        val end = source.indexOf("internal fun SubfolderListRow(", start)
        assertTrue("找不到 SubfolderGridTile 函数块", start >= 0 && end > start)
        val tile = source.substring(start, end)
        assertTrue(
            "SubfolderGridTile 标题必须按 titleMedium 两行行高预留最小高度",
            tile.contains("MaterialTheme.typography.titleMedium.lineHeight.toDp()") &&
                tile.contains("modifier = Modifier.heightIn(min = titleMinHeight)"),
        )
    }

    @Test
    fun subfolder_disabled_state_uses_text_tertiary_without_manual_alpha() {
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/FolderMediaItems.kt"
        }
        val code = KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
        assertFalse("子文件夹条目禁用态不得再叠加手写 alpha", code.contains(".alpha("))
        assertTrue(
            "子文件夹条目禁用态切换 textTertiary 文本色",
            code.contains("if (enabled) appColors.textPrimary else appColors.textTertiary"),
        )
    }

    @Test
    fun subfolder_grid_meta_allows_two_lines_with_reserved_height_at_large_font_scale() {
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/FolderMediaItems.kt"
        }
        val code = KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
        val start = code.indexOf("internal fun SubfolderGridTile(")
        val end = code.indexOf("internal fun SubfolderListRow(", start)
        assertTrue("找不到 SubfolderGridTile 函数块", start >= 0 && end > start)
        val tile = code.substring(start, end)
        assertTrue(
            "子文件夹计数必须按大字号策略允许两行并预留两行行高保持同行等高",
            tile.contains("shouldWrapSubfolderMetaText(fontScale)") &&
                tile.contains("maxLines = if (wrapMetaText) 2 else 1") &&
                tile.contains("metaLineHeight + metaLineHeight") &&
                tile.contains("heightIn(min = metaMinHeight)") &&
                tile.contains("bodySmall.tabular()"),
        )
        assertTrue("1.0× 不允许换行", !shouldWrapSubfolderMetaText(1.0f))
        assertTrue("1.3× 起允许两行", shouldWrapSubfolderMetaText(1.3f))
        assertTrue("2.0× 允许两行", shouldWrapSubfolderMetaText(2.0f))
    }

    @Test
    fun folder_grid_columns_shrink_at_large_font_scale_for_360dp_readability() {
        assertEquals("常规 411dp 保持 2 列", 2, folderGridColumns(411f, 1f))
        assertEquals("常规 360dp 保持 2 列", 2, folderGridColumns(360f, 1f))
        assertEquals("1.3× 仍保持 2 列", 2, folderGridColumns(360f, 1.3f))
        assertEquals("360dp 1.5× 降为 1 列", 1, folderGridColumns(360f, 1.5f))
        assertEquals("360dp 2.0× 降为 1 列保证计数完整可读", 1, folderGridColumns(360f, 2.0f))
        assertEquals("411dp 2.0× 降为 1 列", 1, folderGridColumns(411f, 2.0f))
        assertEquals("宽屏 891dp 2.0× 保留 2 列", 2, folderGridColumns(891f, 2.0f))
        assertEquals("TV 1280dp 常规保持 4 列", 4, folderGridColumns(1280f, 1f, televisionDevice = true))
        assertEquals("异常窄宽大字号至少 1 列", 1, folderGridColumns(20f, 2f))
    }

    @Test
    fun folder_content_grid_uses_font_scale_aware_columns() {
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/FolderContent.kt"
        }
        val code = KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
        assertTrue(
            "FolderGridContent 必须经 folderGridColumns 同时传入宽度、字体倍率与 TV 标记",
            code.contains("folderGridColumns(") &&
                code.contains("widthDp = maxWidth.value") &&
                code.contains("fontScale = LocalDensity.current.fontScale") &&
                code.contains("televisionDevice = televisionDevice"),
        )
    }
}
