/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/home/HomeScreen.kt、ui/home/HomeNavigationRail.kt 与 strings_home 中英资源
[OUTPUT]: 导出 HomeNavigationCompactTest（短导航标签资源长度与双语文案、navigationLabelMaxLines/SoftWrap 字体倍率 ≥1.3× 两行阈值纯规则、底部导航栏 heightIn(min = Spacing.s64) 最小高度与大字号标签换行及图标尺寸/焦点环源码门禁、NavigationRail 与底部导航标签统一源码门禁、NavigationRail 选中配色与底部导航一致源码门禁，5 个用例）
[POS]: test/ui/home 的底部导航与侧边导航现代化门禁。锁定底部导航使用短标签避免换行臃肿、导航栏总高紧凑且底部安全区由外层承接，并锁定 NavigationRail 复用同一组短标签。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HomeNavigationCompactTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    private fun resDir(): File {
        val candidates = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        )
        return candidates.firstOrNull { File(it, "values").isDirectory && File(it, "values-en").isDirectory }
            ?: error("找不到 res 目录，当前目录：${workingDir.absolutePath}")
    }

    private fun stringValue(stringsXml: String, name: String): String {
        val match = Regex("""<string name="$name">([^<]*)</string>""").find(stringsXml)
        assertTrue("strings_home.xml 缺少 $name", match != null)
        return match!!.groupValues[1]
    }

    @Test
    fun navigation_labels_are_short_in_both_locales() {
        val zh = File(resDir(), "values/strings_home.xml").readText(Charsets.UTF_8)
        val en = File(resDir(), "values-en/strings_home.xml").readText(Charsets.UTF_8)
        val names = listOf(
            "home_nav_library",
            "home_nav_search",
            "home_nav_history",
            "home_nav_favorites",
            "home_nav_settings",
        )
        val enLimits = mapOf(
            "home_nav_library" to 7,
            "home_nav_search" to 6,
            "home_nav_history" to 7,
            "home_nav_favorites" to 9,
            "home_nav_settings" to 8,
        )
        names.forEach { name ->
            val zhLabel = stringValue(zh, name)
            val enLabel = stringValue(en, name)
            assertTrue("中文导航标签 $name 必须非空", zhLabel.isNotBlank())
            assertTrue(
                "中文导航标签 $name 过长（$zhLabel），应不超过 4 个字符",
                zhLabel.codePointCount(0, zhLabel.length) <= 4,
            )
            assertTrue(
                "英文导航标签 $name 过长（$enLabel），应不超过 ${enLimits.getValue(name)} 个字符",
                enLabel.length <= enLimits.getValue(name),
            )
            assertFalse("英文导航标签 $name 不得含空格换行风险", enLabel.contains(' '))
        }
    }

    @Test
    fun bottom_navigation_is_compact_with_single_line_labels_and_focus_rings() {
        val home = codeOf("ui/home/HomeScreen.kt")
        val navStart = home.indexOf("NavigationBar(")
        val navEnd = home.indexOf("HomeNavigationRail(", navStart)
        assertTrue("应找到 NavigationBar 块", navStart >= 0 && navEnd > navStart)
        val navCode = home.substring(navStart, navEnd)
        assertTrue(
            "底部导航栏必须以 heightIn(min = Spacing.s64) 保持 64dp 最小高度并允许大字号撑高",
            navCode.contains("Modifier.heightIn(min = Spacing.s64)") &&
                !navCode.contains("Modifier.height(Spacing.s64)"),
        )
        assertTrue(
            "底部导航栏必须清零 tonalElevation 与内部 windowInsets",
            navCode.contains("tonalElevation = AppComponentTokens.NoElevation") &&
                navCode.contains("windowInsets = WindowInsets(0, 0, 0, 0)"),
        )
        assertTrue(
            "底部导航外层必须承接 navigationBarsPadding 与 surface 底色",
            home.contains("navigationBarsPadding()") && home.contains(".background(appColors.surface)"),
        )
        assertTrue(
            "底部导航四项必须使用 home_nav_* 短标签",
            listOf(
                "R.string.home_nav_library",
                "R.string.home_nav_history",
                "R.string.home_nav_favorites",
                "R.string.home_nav_settings",
            ).all { navCode.contains(it) },
        )
        assertFalse(
            "底部导航不得继续使用会换行的完整页面标题",
            navCode.contains("R.string.history_title") || navCode.contains("R.string.home_favorites"),
        )
        assertTrue(
            "底部导航标签必须使用 labelSmall 并经倍率阈值规则控制单行/大字号两行",
            navCode.contains("NavigationBarLabel(") &&
                home.contains("navigationLabelMaxLines(fontScale)") &&
                home.contains("navigationLabelSoftWrap(fontScale)") &&
                home.contains("LocalDensity.current.fontScale"),
        )
        assertTrue(
            "底部导航图标必须使用 AppIconSize.s22",
            navCode.contains("AppIconSize.s22"),
        )
        assertTrue(
            "底部导航四项必须保留 appFocusRing 与共享 interactionSource",
            Regex("""appFocusRing\(""").findAll(navCode).count() >= 4 &&
                home.contains("interactionSource = libraryInteractionSource"),
        )
    }

    @Test
    fun navigation_rail_uses_same_short_labels_and_compact_label_style() {
        val rail = codeOf("ui/home/HomeNavigationRail.kt")
        listOf(
            "R.string.home_nav_library",
            "R.string.home_nav_search",
            "R.string.home_nav_history",
            "R.string.home_nav_favorites",
            "R.string.home_nav_settings",
        ).forEach { label ->
            assertTrue("NavigationRail 必须复用短标签 $label", rail.contains(label))
        }
        assertTrue("NavigationRail 标签必须使用 labelSmall", rail.contains("labelSmall"))
        assertTrue(
            "NavigationRail 标签必须经倍率阈值规则控制单行/大字号两行",
            rail.contains("navigationLabelMaxLines(fontScale)") &&
                rail.contains("navigationLabelSoftWrap(fontScale)") &&
                rail.contains("LocalDensity.current.fontScale"),
        )
        assertTrue("NavigationRail 图标必须使用 AppIconSize.s22", rail.contains("AppIconSize.s22"))
        assertTrue("NavigationRail 必须保留 appFocusRing 与共享 interactionSource", rail.contains("appFocusRing(") && rail.contains("interactionSource ="))
    }

    @Test
    fun navigation_label_wraps_only_at_large_font_scale() {
        assertEquals(1, navigationLabelMaxLines(1f))
        assertEquals(1, navigationLabelMaxLines(1.29f))
        assertEquals(2, navigationLabelMaxLines(1.3f))
        assertEquals(2, navigationLabelMaxLines(2f))
        assertFalse(navigationLabelSoftWrap(1f))
        assertFalse(navigationLabelSoftWrap(1.29f))
        assertTrue(navigationLabelSoftWrap(1.3f))
        assertTrue(navigationLabelSoftWrap(2f))
    }

    @Test
    fun navigation_rail_selected_colors_match_bottom_navigation() {
        val rail = codeOf("ui/home/HomeNavigationRail.kt")
        assertTrue(
            "NavigationRail 选中项必须与底部导航一致：accent 指示器、onAccent 图标、textPrimary 文字",
            rail.contains("indicatorColor = appColors.accent") &&
                rail.contains("selectedIconColor = appColors.onAccent") &&
                rail.contains("selectedTextColor = appColors.textPrimary") &&
                rail.contains("unselectedIconColor = appColors.textSecondary") &&
                rail.contains("unselectedTextColor = appColors.textSecondary"),
        )
        val home = codeOf("ui/home/HomeScreen.kt")
        val colorsStart = home.indexOf("NavigationBarItemDefaults.colors(")
        val colorsEnd = home.indexOf("NavigationBar(", colorsStart)
        assertTrue("应找到底部导航配色块", colorsStart >= 0 && colorsEnd > colorsStart)
        val navColors = home.substring(colorsStart, colorsEnd)
        assertTrue(
            "底部导航保持同一套 accent 指示器、onAccent 图标、textPrimary 文字配色作为侧栏对齐基准",
            navColors.contains("indicatorColor = appColors.accent") &&
                navColors.contains("selectedIconColor = appColors.onAccent") &&
                navColors.contains("selectedTextColor = appColors.textPrimary"),
        )
        assertFalse(
            "NavigationRail 不得再使用 accentContainer 指示器配 accent 文本",
            rail.contains("indicatorColor = appColors.accentContainer") ||
                rail.contains("selectedTextColor = appColors.accent,") ||
                rail.contains("selectedIconColor = appColors.accent,"),
        )
    }
}
