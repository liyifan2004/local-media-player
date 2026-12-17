/*
[INPUT]: 依赖 JUnit 4 与 java.io.File；读取 app/src/main/java 下全部 Kotlin 源码
[OUTPUT]: 导出 AccessibilityGateTest（每个 Icon 调用必须声明 contentDescription，每个 IconButton/AppFocusIconButton 必须有可见文本、非空 contentDescription 或 semantics 描述，界面不再引用 Material 图标库，统一使用 Lucide AppIcons，页面禁止裸 Material3 IconButton/TextButton/Surface(onClick) 绕过焦点环，对话框必须使用 AppAlertDialog）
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
    fun ui_uses_app_icons_instead_of_material_icon_library() {
        val materialImport = Regex("""import\s+androidx\.compose\.material\.icons\.([A-Za-z0-9_.]+)""")
        val violations = kotlinSources().flatMap { file ->
            val content = stripComments(file.readText(Charsets.UTF_8))
            materialImport.findAll(content).mapNotNull { match ->
                "${relativePath(file)}: 仍引用 Material 图标库 ${match.groupValues[1]}，请改用 AppIcons"
            }.toList()
        }
        assertTrue(
            "图标必须统一使用 AppIcons（Lucide）：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun page_icon_buttons_use_app_focus_icon_button() {
        val rawIconButton = Regex("""(?<!App)\bIconButton\s*\(""")
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            if (path == "ui/components/AppFocusIconButton.kt" ||
                path.startsWith("ui/player/") ||
                path.startsWith("ui/importflow/")
            ) {
                return@flatMap emptyList()
            }
            val content = stripComments(file.readText(Charsets.UTF_8))
            rawIconButton.findAll(content).map {
                "$path:${lineOf(content, it.range.first)}: 裸 IconButton，请改用 AppFocusIconButton"
            }.toList()
        }
        assertTrue(
            "页面图标按钮必须复用 AppFocusIconButton 以获得统一焦点环：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun page_text_buttons_use_app_text_button() {
        val rawTextButton = Regex("""(?<!App)\bTextButton\s*\(""")
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            if (path == "ui/components/AppTextButton.kt" ||
                path.startsWith("ui/player/") ||
                path.startsWith("ui/importflow/")
            ) {
                return@flatMap emptyList()
            }
            val content = stripComments(file.readText(Charsets.UTF_8))
            rawTextButton.findAll(content).map {
                "$path:${lineOf(content, it.range.first)}: 裸 TextButton，请改用 AppTextButton"
            }.toList()
        }
        assertTrue(
            "页面文本按钮必须复用 AppTextButton 以获得统一焦点环：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    private fun hasTopLevelNamedArgument(callText: String, name: String): Boolean {
        val start = callText.indexOf('(')
        if (start < 0) return false
        var parenDepth = 0
        var braceDepth = 0
        var index = start
        while (index < callText.length) {
            when (callText[index]) {
                '(' -> parenDepth++
                ')' -> {
                    parenDepth--
                    if (parenDepth == 0) return false
                }
                '{' -> braceDepth++
                '}' -> braceDepth--
            }
            if (parenDepth == 1 && braceDepth == 0 && callText.startsWith(name, index)) {
                val before = callText.getOrNull(index - 1)
                val boundaryBefore = before == null || !(before.isLetterOrDigit() || before == '_')
                if (boundaryBefore) {
                    var cursor = index + name.length
                    while (cursor < callText.length && callText[cursor].isWhitespace()) cursor++
                    if (cursor < callText.length && callText[cursor] == '=') return true
                }
            }
            index++
        }
        return false
    }

    @Test
    fun page_clickable_surfaces_use_app_clickable_surface() {
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            if (path == "ui/components/AppClickableSurface.kt" ||
                path == "ui/components/AppButtons.kt" ||
                path.startsWith("ui/player/") ||
                path.startsWith("ui/importflow/")
            ) {
                return@flatMap emptyList()
            }
            val content = stripComments(file.readText(Charsets.UTF_8))
            callBlocks(content, "Surface").mapNotNull { block ->
                if (hasTopLevelNamedArgument(block.text, "onClick")) {
                    "$path:${lineOf(content, block.start)}: 可点击 Surface 未叠加焦点环，请改用 AppClickableSurface"
                } else {
                    null
                }
            }
        }
        assertTrue(
            "可点击 Surface 必须复用 AppClickableSurface 以获得统一焦点环：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun ui_alert_dialogs_use_app_alert_dialog() {
        val rawAlertDialog = Regex("""(?<!App)\bAlertDialog\s*\(""")
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            if (path == "ui/components/AppAlertDialog.kt") return@flatMap emptyList()
            val content = stripComments(file.readText(Charsets.UTF_8))
            rawAlertDialog.findAll(content).map {
                "$path:${lineOf(content, it.range.first)}: 裸 AlertDialog，请改用 AppAlertDialog（统一初始焦点与关闭归还）"
            }.toList()
        }
        assertTrue(
            "对话框必须复用 AppAlertDialog：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun main_source_directory_contains_audited_icons() {
        val count = kotlinSources().sumOf { callBlocks(stripComments(it.readText(Charsets.UTF_8)), "Icon").size }
        assertTrue("应扫描到 Icon 调用", count > 0)
    }
}
