/*
[INPUT]: 依赖 JUnit 4 与 java.io.File；读取 app/src/main/java 下全部 Kotlin 源文件
[OUTPUT]: 导出 DesignSystemGateTest（硬编码颜色字面量仅允许在 ui/theme、图标尺寸必须引用 AppIconSize、动画时长/缓动/弹簧只允许引用 Motion.kt、禁止模糊/玻璃效果、顶部安全区必须使用 appTopSafeInsets、页面布局必须引用 AppLayout/AppList/AppSettingsLayout token 的源码扫描门禁）
[POS]: test/ui/theme 的设计系统形式化约束门禁。防止新代码在主题外写死颜色或继续散落 tween 数字与 CubicBezierEasing 曲线。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DesignSystemGateTest {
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

    private fun stripComments(source: String): String {
        val withoutBlockComments = source.replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
        return withoutBlockComments.lineSequence()
            .filterNot { it.trimStart().startsWith("//") }
            .joinToString("\n")
    }

    private fun relativePath(file: File): String =
        file.relativeTo(resolveMainJavaDir()).invariantSeparatorsPath
            .removePrefix("com/liyifan/oneframe/")

    @Test
    fun hardcoded_color_literals_only_allowed_in_theme_package() {
        val colorLiteral = Regex("""Color\(\s*0x[0-9A-Fa-f_]+\s*\)""")
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            if (path.startsWith("ui/theme/")) return@flatMap emptyList()
            val content = stripComments(file.readText(Charsets.UTF_8))
            content.lineSequence().mapIndexedNotNull { index, line ->
                if (colorLiteral.containsMatchIn(line)) "$path:${index + 1}: ${line.trim()}" else null
            }.toList()
        }
        assertTrue(
            "ui/theme 之外出现硬编码颜色字面量，请迁入 Color.kt：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun animation_durations_and_easing_only_use_motion_tokens() {
        val numericTween = Regex("""\btween\(\s*(?:durationMillis\s*=\s*)?\d""")
        val easingCurve = Regex("""CubicBezierEasing\(""")
        val rawSpring = Regex("""\bspring\(""")
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            if (path == "ui/theme/Motion.kt") return@flatMap emptyList()
            val content = stripComments(file.readText(Charsets.UTF_8))
            content.lineSequence().mapIndexedNotNull { index, line ->
                if (numericTween.containsMatchIn(line) || easingCurve.containsMatchIn(line) || rawSpring.containsMatchIn(line)) {
                    "$path:${index + 1}: ${line.trim()}"
                } else {
                    null
                }
            }.toList()
        }
        assertTrue(
            "动画规格出现数字时长、自定义缓动或裸弹簧，请引用 MotionDuration / MotionEasing / MotionSpring：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun icon_sizes_use_app_icon_size_tokens() {
        val rawIconSize = Regex("""Modifier\.size\((12|14|16|18|20|22|24|28|32|36|44)\.dp\)""")
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            if (path.startsWith("ui/theme/")) return@flatMap emptyList()
            val content = stripComments(file.readText(Charsets.UTF_8))
            content.lineSequence().mapIndexedNotNull { index, line ->
                if (rawIconSize.containsMatchIn(line)) "$path:${index + 1}: ${line.trim()}" else null
            }.toList()
        }
        assertTrue(
            "发现未使用 AppIconSize 的图标尺寸字面量：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun no_blur_or_glass_effects_in_ui() {
        val forbidden = Regex("""\.blur\s*\(|RenderEffect|BlurEffect|glassmorphism""", RegexOption.IGNORE_CASE)
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            val content = stripComments(file.readText(Charsets.UTF_8))
            content.lineSequence().mapIndexedNotNull { index, line ->
                if (forbidden.containsMatchIn(line)) "$path:${index + 1}: ${line.trim()}" else null
            }.toList()
        }
        assertTrue(
            "发现禁用模糊/玻璃效果：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun top_insets_use_app_top_safe_insets() {
        val rawTopInset = Regex("""statusBarsPadding\s*\(|WindowInsets\.statusBars\b""")
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            if (!path.startsWith("ui/") || path == "ui/components/AppWindowInsets.kt") return@flatMap emptyList()
            val content = stripComments(file.readText(Charsets.UTF_8))
            content.lineSequence().mapIndexedNotNull { index, line ->
                if (rawTopInset.containsMatchIn(line)) "$path:${index + 1}: ${line.trim()}" else null
            }.toList()
        }
        assertTrue(
            "ui/ 下顶部安全区必须统一引用 appTopSafeInsets()（忽略系统栏显隐并包含开孔），禁止裸用 statusBars：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
        val topBar = kotlinSources().first { relativePath(it) == "ui/components/AppTopBar.kt" }
        assertTrue(
            "AppTopBar 必须显式使用 appTopSafeInsets()",
            stripComments(topBar.readText(Charsets.UTF_8)).contains("appTopSafeInsets()"),
        )
    }

    @Test
    fun page_layout_tokens_are_used_for_shared_row_and_inset_specs() {
        val uiSources = kotlinSources().filter { relativePath(it).startsWith("ui/") }
        val rawRowDims = Regex("""\.(width|height)\((112|63)\.dp\)""")
        val insetSubtraction = Regex("""screenHorizontal\s*-""")
        val violations = uiSources.flatMap { file ->
            val path = relativePath(file)
            val content = stripComments(file.readText(Charsets.UTF_8))
            content.lineSequence().mapIndexedNotNull { index, line ->
                if (rawRowDims.containsMatchIn(line) || insetSubtraction.containsMatchIn(line)) {
                    "$path:${index + 1}: ${line.trim()}"
                } else {
                    null
                }
            }.toList()
        }
        assertTrue(
            "页面布局出现散落尺寸或边距减法，请引用 AppList/AppLayout 语义 token：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
        val settingsScreen = kotlinSources().first { relativePath(it) == "ui/settings/SettingsScreen.kt" }
        val settingsSource = stripComments(settingsScreen.readText(Charsets.UTF_8))
        assertTrue(
            "设置页一级菜单必须引用 AppSettingsLayout 与 AppLayout token",
            settingsSource.contains("AppSettingsLayout.menuRowMinHeight") &&
                settingsSource.contains("AppSettingsLayout.menuRowPaddingHorizontal") &&
                settingsSource.contains("AppLayout.topBarDividerGap"),
        )
    }

    @Test
    fun main_source_directory_is_scanned() {
        assertTrue("主源码目录应包含 ui/theme/Motion.kt", kotlinSources().any { relativePath(it) == "ui/theme/Motion.kt" })
    }
}
