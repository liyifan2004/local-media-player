/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/home/HomeScreen.kt、ui/home/HomeNavigationRail.kt 与 strings_home 中英资源
[OUTPUT]: 导出 HomeNavigationCompactTest（短导航标签资源长度与双语文案、navigationLabelMaxLines/SoftWrap 字体倍率 ≥1.3× 两行阈值纯规则、底部自定义 Row heightIn(min = AppSize.NavigationBarMinHeight) 最小高度与 HomeNavigationBarItem 复用源码门禁、NavigationRail 自定义项与底部共享短标签/图标源码门禁、自定义非 Material3 导航项经 selectable(indication = focusIndication) 绘制焦点环与按压覆盖层且无 NavigationBarItem/NavigationRailItem/ripple 门禁、共享导航项配色与 NavigationLabel 水平内边距居中门禁，7 个用例）
[POS]: test/ui/home 的底部导航与侧边导航现代化门禁。锁定底部导航使用短标签避免换行臃肿、导航栏总高紧凑且底部安全区由外层承接，自定义导航项经共享 selectable 与 AppFocusIndication 绘制焦点环和按压覆盖层且彻底移除 Material3 导航项与 ripple；NavigationLabel 以 fillMaxWidth 与 4dp 水平内边距居中避免长标签贴边。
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

    private fun codeOf(path: String): String = KotlinSourceScanner.kotlinSources(mainJavaDir)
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
        val rail = codeOf("ui/home/HomeNavigationRail.kt")
        val navRowStart = Regex("""\.heightIn\(min = AppSize\.NavigationBarMinHeight\)\s*\.selectableGroup\(\),""")
            .find(home)?.range?.first ?: -1
        val navEnd = home.indexOf("HomeNavigationRail(", navRowStart)
        assertTrue("应找到自定义底部导航 Row 块", navRowStart >= 0 && navEnd > navRowStart)
        val navStart = home.indexOf("HomeNavigationBarItem(", navRowStart)
        val navCode = home.substring(navStart, navEnd)
        assertTrue(
            "底部导航栏必须以 heightIn(min = AppSize.NavigationBarMinHeight) 保持 64dp 最小高度并允许大字号撑高",
            Regex("""\.heightIn\(min = AppSize\.NavigationBarMinHeight\)\s*\.selectableGroup\(\),""").containsMatchIn(home) &&
                !home.contains("Modifier.height(AppSize.NavigationBarMinHeight)"),
        )
        assertTrue(
            "底部导航必须使用自定义非 Material3 导航项且保留四项",
            Regex("""HomeNavigationBarItem\(""").findAll(navCode).count() == 4 &&
                !Regex("""(?<![A-Za-z])NavigationBarItem\(""").containsMatchIn(home) &&
                !home.contains("NavigationBar("),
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
            "导航标签必须使用 labelSmall 并经倍率阈值规则控制单行/大字号两行",
            rail.contains("style = MaterialTheme.typography.labelSmall") &&
                rail.contains("navigationLabelMaxLines(fontScale)") &&
                rail.contains("navigationLabelSoftWrap(fontScale)") &&
                rail.contains("LocalDensity.current.fontScale"),
        )
        assertTrue(
            "导航图标必须使用 AppIconSize.s22",
            rail.contains("AppIconSize.s22"),
        )
        assertTrue(
            "底部导航四项必须经自定义 selectable 绘制焦点环与按压覆盖层",
            Regex("""HomeNavigationBarItem\(""").findAll(navCode).count() == 4 &&
                rail.contains("internal fun HomeNavigationBarItem(") &&
                rail.contains("indication = focusIndication") &&
                rail.contains("drawPressOverlay = true"),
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
        val labelStart = rail.indexOf("private fun NavigationLabel(")
        assertTrue("找不到 NavigationLabel 实现", labelStart >= 0)
        val labelBlock = rail.substring(labelStart)
        assertTrue(
            "NavigationLabel 必须 fillMaxWidth + 水平内边距 + 居中对齐，避免长标签在展开侧栏贴边",
            labelBlock.contains(".fillMaxWidth()") &&
                labelBlock.contains(".padding(horizontal = Spacing.s4)") &&
                labelBlock.contains("textAlign = TextAlign.Center"),
        )
        assertTrue(
            "侧栏导航项保持 56dp 最小高度与 64dp 指示器尺寸",
            rail.contains(".heightIn(min = AppSize.NavigationRailItemMinHeight)") &&
                rail.contains("indicatorWidth = AppSize.NavigationRailIndicatorWidth"),
        )
        assertTrue(
            "NavigationRail 使用自定义非 Material3 导航项并保留焦点环与按压覆盖层",
            Regex("""HomeNavigationRailItem\(""").findAll(rail).count() >= 5 &&
                !Regex("""(?<![A-Za-z])NavigationRailItem\(""").containsMatchIn(rail) &&
                rail.contains("internal fun HomeNavigationRailItem(") &&
                rail.contains("indication = focusIndication") &&
                rail.contains("drawPressOverlay = true") &&
                rail.contains("interactionSource = interactionSource"),
        )
    }

    @Test
    fun navigation_items_are_custom_without_material3_items_or_ripple() {
        val home = codeOf("ui/home/HomeScreen.kt")
        val rail = codeOf("ui/home/HomeNavigationRail.kt")
        val ripplePattern = Regex("""(?i)\bripple\b|LocalRippleConfiguration|rememberRipple""")
        val materialBarItem = Regex("""(?<![A-Za-z])NavigationBarItem\(""")
        val materialRailItem = Regex("""(?<![A-Za-z])NavigationRailItem\(""")
        listOf("HomeScreen.kt" to home, "HomeNavigationRail.kt" to rail).forEach { (name, code) ->
            assertFalse("$name 不得再使用 Material3 NavigationBarItem", materialBarItem.containsMatchIn(code))
            assertFalse("$name 不得再使用 Material3 NavigationRailItem", materialRailItem.containsMatchIn(code))
            assertFalse("$name 不得出现 ripple 配置或实现", ripplePattern.containsMatchIn(code))
            assertFalse("$name 导航项不得关闭按压覆盖层", code.contains("drawPressOverlay = false"))
        }
        val barItemStart = rail.indexOf("internal fun HomeNavigationBarItem(")
        val railItemStart = rail.indexOf("internal fun HomeNavigationRailItem(", barItemStart)
        val contentStart = rail.indexOf("private fun NavigationItemContent(", railItemStart)
        assertTrue("找不到 HomeNavigationBarItem/HomeNavigationRailItem", barItemStart >= 0 && railItemStart > barItemStart && contentStart > railItemStart)
        listOf(
            "HomeNavigationBarItem" to rail.substring(barItemStart, railItemStart),
            "HomeNavigationRailItem" to rail.substring(railItemStart, contentStart),
        ).forEach { (name, block) ->
            assertTrue("$name 必须共享 MutableInteractionSource", block.contains("remember { MutableInteractionSource() }"))
            assertTrue(
                "$name 必须经 rememberAppFocusIndicationForShape(shapes.small, drawPressOverlay = true) 绘制焦点环与按压覆盖层",
                block.contains("rememberAppFocusIndicationForShape(") &&
                    block.contains("shape = MaterialTheme.shapes.small") &&
                    block.contains("drawPressOverlay = true"),
            )
            assertTrue(
                "$name 必须经 selectable(indication = focusIndication) 保留选中语义与 Role.Tab",
                block.contains(".selectable(") &&
                    block.contains("selected = selected") &&
                    block.contains("interactionSource = interactionSource") &&
                    block.contains("indication = focusIndication") &&
                    block.contains("role = Role.Tab"),
            )
            assertTrue(
                "$name 必须保留 clip shapes.small、48dp 以上触达与最小高度",
                block.contains(".clip(MaterialTheme.shapes.small)") &&
                    block.contains("heightIn(min = AppSize.") &&
                    block.contains("padding("),
            )
        }
        assertTrue(
            "底部导航与侧栏容器均声明 selectableGroup",
            home.contains(".selectableGroup()") && rail.contains(".selectableGroup()"),
        )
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
            "侧栏与底部导航共用同一导航项配色：accent 指示器、onAccent 图标、textPrimary 选中文字、textSecondary 未选项",
            rail.contains(".then(if (selected) Modifier.background(appColors.accent) else Modifier)") &&
                rail.contains("tint = if (selected) appColors.onAccent else appColors.textSecondary") &&
                rail.contains("color = if (selected) appColors.textPrimary else appColors.textSecondary"),
        )
        val home = codeOf("ui/home/HomeScreen.kt")
        assertTrue(
            "底部导航复用共享 HomeNavigationBarItem，不自行维护第二套导航配色",
            Regex("""HomeNavigationBarItem\(""").findAll(home).count() == 4 &&
                !home.contains("NavigationBarItemDefaults"),
        )
        assertFalse(
            "导航项不得回退 accentContainer 指示器配 accent 文本",
            rail.contains("appColors.accentContainer") ||
                rail.contains("selectedIconColor = appColors.accent") ||
                rail.contains("tint = if (selected) appColors.accent"),
        )
    }
}
