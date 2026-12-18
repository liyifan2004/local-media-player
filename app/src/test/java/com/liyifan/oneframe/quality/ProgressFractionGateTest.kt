/*
[INPUT]: 依赖 JUnit 4 与 java.io.File；读取首页、历史、收藏、搜索与隐藏媒体页面源码
[OUTPUT]: 导出 ProgressFractionGateTest（校验六个页面均复用统一 progressFraction 且不再内联 progress 除法公式）
[POS]: test/quality 的进度比例源码门禁。守护 ui/home、ui/history、ui/favorites、ui/search 与 ui/hidden 的进度比例统一入口，防止内联除法回归。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.quality

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProgressFractionGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile

    private fun resolveMainJavaDir(): File {
        val candidates = buildList {
            add(File(workingDir, "src/main/java"))
            add(File(workingDir, "app/src/main/java"))
            var cursor: File? = workingDir
            while (cursor != null) {
                add(File(cursor, "src/main/java"))
                add(File(cursor, "app/src/main/java"))
                cursor = cursor.parentFile
            }
        }.distinct()
        return candidates.firstOrNull { it.isDirectory } ?: throw AssertionError(
            "找不到主源码目录。当前工作目录：${workingDir.absolutePath}",
        )
    }

    private val unifiedExtensionPages = listOf(
        "ui/home/HomeComponents.kt",
        "ui/home/HomeRails.kt",
        "ui/search/SearchResults.kt",
        "ui/hidden/HiddenMediaScreen.kt",
    )

    private val policyCallPages = listOf(
        "ui/history/HistoryMediaItemRow.kt",
        "ui/favorites/FavoritesComponents.kt",
    )

    private val allPages = unifiedExtensionPages + policyCallPages

    private fun stripComments(source: String): String {
        val withoutBlock = source.replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
        return withoutBlock.lineSequence()
            .map { line -> line.substringBefore("//") }
            .joinToString("\n")
    }

    private fun readPage(relativePath: String): String {
        val file = File(resolveMainJavaDir(), "com/liyifan/oneframe/$relativePath")
        assertTrue("缺少页面源码：$relativePath", file.isFile)
        return stripComments(file.readText())
    }

    @Test
    fun pages_reuse_unified_progress_fraction() {
        unifiedExtensionPages.forEach { relativePath ->
            val source = readPage(relativePath)
            assertTrue("$relativePath 未复用 progressFraction()", source.contains(".progressFraction()"))
        }
        policyCallPages.forEach { relativePath ->
            val source = readPage(relativePath)
            assertTrue(
                "$relativePath 未调用 HistoryPolicy.progressFraction",
                source.contains("HistoryPolicy.progressFraction("),
            )
        }
    }

    @Test
    fun pages_do_not_inline_progress_division() {
        val inlineDivision = Regex(
            "positionMs\\s*\\.to(?:Float|Double)\\(\\)\\s*/|" +
                "durationMs\\s*\\.to(?:Float|Double)\\(\\)\\s*/|" +
                "positionMs[^\\n]{0,80}/[^\\n]{0,80}durationMs|" +
                "durationMs[^\\n]{0,80}/[^\\n]{0,80}positionMs",
        )
        allPages.forEach { relativePath ->
            val source = readPage(relativePath)
            assertFalse(
                "$relativePath 仍内联 progress 除法公式",
                inlineDivision.containsMatchIn(source),
            )
        }
    }
}
