/*
[INPUT]: 依赖 JUnit 4 与 java.io.File；读取 app/src/main/java 下全部 Kotlin 源码
[OUTPUT]: 导出 AccessibilityGateTest（每个 Icon 调用必须声明 contentDescription，每个 IconButton/AppFocusIconButton 必须有可见文本、非空 contentDescription 或 semantics 描述，图标导入仅允许 Material Rounded 集）
[POS]: test/ui/a11y 的无障碍源码门禁。用机器扫描守护 TalkBack 语义：图标必须显式声明装饰(null)或语义描述，纯图标按钮必须有可访问名称。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.a11y

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AccessibilityGateTest {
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

    private fun kotlinSources(): List<File> =
        resolveMainJavaDir().walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    private fun relativePath(file: File): String =
        file.relativeTo(resolveMainJavaDir()).invariantSeparatorsPath
            .removePrefix("com/liyifan/oneframe/")

    private fun stripComments(source: String): String {
        val withoutBlock = source.replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
        return withoutBlock.lineSequence()
            .map { line -> line.substringBefore("//") }
            .joinToString("\n")
    }

    private data class CallBlock(val start: Int, val text: String)

    private fun callBlocks(source: String, name: String): List<CallBlock> {
        val regex = Regex("\\b$name\\s*\\(")
        val result = ArrayList<CallBlock>()
        for (match in regex.findAll(source)) {
            var depth = 1
            var index = match.range.last + 1
            while (index < source.length && depth > 0) {
                when (source[index]) {
                    '(' -> depth++
                    ')' -> depth--
                }
                index++
            }
            var end = index
            var cursor = index
            while (cursor < source.length && source[cursor].isWhitespace()) cursor++
            if (cursor < source.length && source[cursor] == '{') {
                var braceDepth = 0
                while (cursor < source.length) {
                    when (source[cursor]) {
                        '{' -> braceDepth++
                        '}' -> {
                            braceDepth--
                            if (braceDepth == 0) {
                                cursor++
                                end = cursor
                                break
                            }
                        }
                    }
                    cursor++
                }
            }
            result += CallBlock(match.range.first, source.substring(match.range.first, end))
        }
        return result
    }

    private fun lineOf(source: String, offset: Int): Int = source.take(offset).count { it == '\n' } + 1

    @Test
    fun every_icon_call_declares_content_description() {
        val violations = kotlinSources().flatMap { file ->
            val content = stripComments(file.readText(Charsets.UTF_8))
            callBlocks(content, "Icon").mapNotNull { block ->
                if ("contentDescription" in block.text) null
                else "${relativePath(file)}:${lineOf(content, block.start)}: Icon 缺少 contentDescription"
            }
        }
        assertTrue(
            "发现未声明 contentDescription 的 Icon 调用：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun icon_buttons_expose_accessible_names() {
        val violations = kotlinSources().flatMap { file ->
            if (relativePath(file) == "ui/components/AppFocusIconButton.kt") return@flatMap emptyList()
            val content = stripComments(file.readText(Charsets.UTF_8))
            val buttons = callBlocks(content, "IconButton") + callBlocks(content, "AppFocusIconButton")
            buttons.mapNotNull { block ->
                val text = block.text
                val hasNonEmptyDescription = Regex("contentDescription\\s*=\\s*(?!null\\b)").containsMatchIn(text)
                val hasSemanticsLabel = "semantics" in text && "contentDescription" in text
                val hasVisibleText = "Text(" in text
                if (hasNonEmptyDescription || hasSemanticsLabel || hasVisibleText) null
                else "${relativePath(file)}:${lineOf(content, block.start)}: 图标按钮缺少可访问名称"
            }
        }
        assertTrue(
            "发现缺少可访问名称的图标按钮：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun material_icon_imports_use_rounded_whitelist() {
        val iconImport = Regex("""import\s+(androidx\.compose\.material\.icons\.[A-Za-z0-9_.]+)""")
        val allowed = Regex("""androidx\.compose\.material\.icons\.(Icons|rounded\.[A-Za-z0-9_]+|automirrored\.rounded\.[A-Za-z0-9_]+)""")
        val violations = kotlinSources().flatMap { file ->
            val content = stripComments(file.readText(Charsets.UTF_8))
            iconImport.findAll(content).mapNotNull { match ->
                val import = match.groupValues[1]
                if (allowed.matches(import)) null
                else "${relativePath(file)}: 禁止的图标集导入 $import"
            }.toList()
        }
        assertTrue(
            "图标导入必须使用 Material Rounded 白名单：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun main_source_directory_contains_audited_icons() {
        val count = kotlinSources().sumOf { callBlocks(stripComments(it.readText(Charsets.UTF_8)), "Icon").size }
        assertTrue("应扫描到 Icon 调用", count > 0)
    }
}
