/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/folder/FolderMediaItems.kt
[OUTPUT]: 导出 FolderGridTileHeightTest（子文件夹网格卡标题两行最小高度预留与禁用态无手写透明度门禁，2 个用例）
[POS]: test/ui/folder 的子文件夹网格卡同行等高与禁用外观门禁。标题按 titleMedium 两行行高预留最小高度，避免同行卡片底边参差，禁用态仅切换 textTertiary；媒体网格卡拆出后仍校验 FolderMediaItems.kt 内子文件夹卡与列表行的标题预留。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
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
}
