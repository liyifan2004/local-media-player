/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/folder/FolderMediaItems.kt
[OUTPUT]: 导出 FolderGridTileHeightTest（子文件夹网格卡标题两行最小高度预留门禁，1 个用例）
[POS]: test/ui/folder 的子文件夹网格卡同行等高门禁。标题按 titleSmall 两行行高预留最小高度，避免同行卡片底边参差。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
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
        val end = source.indexOf("internal fun MediaGridTile(", start)
        assertTrue("找不到 SubfolderGridTile 函数块", start >= 0 && end > start)
        val tile = source.substring(start, end)
        assertTrue(
            "SubfolderGridTile 标题必须按 titleSmall 两行行高预留最小高度",
            tile.contains("MaterialTheme.typography.titleSmall.lineHeight.toDp()") &&
                tile.contains("modifier = Modifier.heightIn(min = titleMinHeight)"),
        )
    }
}
