package com.liyifan.oneframe.ui.navigation

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 页签骨架门禁：四个一级页签必须共用 RootTabShell，导航项保持自绘（无 Material3 导航项、无 ripple），
 * 选中态只用颜色层级表达，底栏与侧栏形态一致。
 */
class RootTabShellGateTest {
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
    fun root_tab_labels_are_short_in_both_locales() {
        val zh = File(resDir(), "values/strings_home.xml").readText(Charsets.UTF_8)
        val en = File(resDir(), "values-en/strings_home.xml").readText(Charsets.UTF_8)
        val enLimits = mapOf(
            "home_nav_library" to 7,
            "home_nav_history" to 7,
            "home_nav_favorites" to 9,
            "home_nav_settings" to 8,
        )
        enLimits.keys.forEach { name ->
            val zhLabel = stringValue(zh, name)
            val enLabel = stringValue(en, name)
            assertTrue("中文页签标签 $name 必须非空", zhLabel.isNotBlank())
            assertTrue(
                "中文页签标签 $name 过长（$zhLabel），应不超过 4 个字符",
                zhLabel.codePointCount(0, zhLabel.length) <= 4,
            )
            assertTrue(
                "英文页签标签 $name 过长（$enLabel），应不超过 ${enLimits.getValue(name)} 个字符",
                enLabel.length <= enLimits.getValue(name),
            )
            assertFalse("英文页签标签 $name 不得含空格换行风险", enLabel.contains(' '))
        }
    }

    @Test
    fun tab_bar_and_rail_are_custom_without_material3_items_or_ripple() {
        val shell = codeOf("ui/navigation/RootTabShell.kt")
        val ripplePattern = Regex("""(?i)\bripple\b|LocalRippleConfiguration|rememberRipple""")
        assertFalse("页签骨架不得使用 Material3 NavigationBarItem", Regex("""(?<![A-Za-z])NavigationBarItem\(""").containsMatchIn(shell))
        assertFalse("页签骨架不得使用 Material3 NavigationRailItem", Regex("""(?<![A-Za-z])NavigationRailItem\(""").containsMatchIn(shell))
        assertFalse("页签骨架不得出现 ripple 配置或实现", ripplePattern.containsMatchIn(shell))
        assertFalse("页签项不得关闭按压覆盖层", shell.contains("drawPressOverlay = false"))
        assertTrue("底栏与侧栏容器均声明 selectableGroup", Regex("""\.selectableGroup\(\)""").findAll(shell).count() >= 2)
        assertTrue("底栏与侧栏都由 RootTab.entries 渲染同一组页签", Regex("""RootTab\.entries\.forEach""").findAll(shell).count() == 2)
        val itemStart = shell.indexOf("private fun RootTabItem(")
        assertTrue("找不到 RootTabItem 实现", itemStart >= 0)
        val item = shell.substring(itemStart)
        assertTrue("RootTabItem 必须共享 MutableInteractionSource", item.contains("remember { MutableInteractionSource() }"))
        assertTrue(
            "RootTabItem 必须经 rememberAppFocusIndicationForShape(shapes.small, drawPressOverlay = true) 绘制焦点环与按压覆盖层",
            item.contains("rememberAppFocusIndicationForShape(") &&
                item.contains("shape = MaterialTheme.shapes.small") &&
                item.contains("drawPressOverlay = true"),
        )
        assertTrue(
            "RootTabItem 必须经 selectable 保留选中语义与 Role.Tab",
            item.contains(".selectable(") &&
                item.contains("selected = selected") &&
                item.contains("interactionSource = interactionSource") &&
                item.contains("indication = focusIndication") &&
                item.contains("role = Role.Tab"),
        )
        assertTrue(
            "RootTabItem 必须保留 clip shapes.small、48dp 以上触达与最小高度",
            item.contains(".clip(MaterialTheme.shapes.small)") &&
                item.contains("heightIn(min = AppSize.NavigationRailItemMinHeight)") &&
                item.contains("widthIn(min = AppComponentTokens.TouchTarget)"),
        )
        assertTrue("RootTabItem 必须调用 interactivePointerIcon() 设置桌面手型光标", item.contains(".interactivePointerIcon()"))
    }

    @Test
    fun tab_bar_is_compact_with_single_line_labels() {
        val shell = codeOf("ui/navigation/RootTabShell.kt")
        assertTrue(
            "底栏必须以 heightIn(min = AppSize.NavigationBarMinHeight) 保持最小高度并允许大字号撑高",
            shell.contains(".heightIn(min = AppSize.NavigationBarMinHeight)") &&
                !shell.contains("Modifier.height(AppSize.NavigationBarMinHeight)"),
        )
        assertTrue("底栏必须承接系统导航栏安全区", shell.contains("WindowInsets.navigationBars"))
        assertTrue("骨架必须消费底部安全区，避免页面 Scaffold 重复叠加", shell.contains("consumeWindowInsets(WindowInsets.navigationBars)"))
        assertTrue(
            "页签标签必须使用 labelSmall 并仅在大字号倍率下允许两行",
            shell.contains("style = MaterialTheme.typography.labelSmall") &&
                shell.contains("fontScale >= FontScaleOption.XLARGE.scale") &&
                shell.contains("maxLines = if (wrapLabel) 2 else 1"),
        )
        assertTrue("页签标签必须居中并占满宽度", shell.contains("textAlign = TextAlign.Center") && shell.contains(".fillMaxWidth()"))
        assertTrue("页签图标必须使用 AppIconSize.s24", shell.contains("AppIconSize.s24"))
    }

    @Test
    fun selected_tab_uses_color_hierarchy_without_pill() {
        val shell = codeOf("ui/navigation/RootTabShell.kt")
        val item = shell.substring(shell.indexOf("private fun RootTabItem("))
        assertTrue(
            "选中页签只用颜色层级表达：图标与文字一级色，未选三级色",
            item.contains("tint = if (selected) appColors.textPrimary else appColors.textTertiary") &&
                item.contains("color = if (selected) appColors.textPrimary else appColors.textTertiary"),
        )
        assertFalse("页签项不得使用强调色或胶囊底色", item.contains("appColors.accent") || item.contains("appColors.onAccent"))
    }

    @Test
    fun app_nav_host_mounts_shell_for_four_root_tabs_and_hides_back() {
        val nav = codeOf("ui/navigation/AppNavHost.kt")
        listOf("RootTab.LIBRARY", "RootTab.HISTORY", "RootTab.FAVORITES", "RootTab.SETTINGS").forEach { tab ->
            assertTrue("$tab 必须挂载 RootTabShell", nav.contains("RootTabShell(currentTab = $tab"))
        }
        assertTrue("页签根页面必须隐藏返回键", Regex("""showBack = false""").findAll(nav).count() >= 2)
        assertTrue("页签切换必须保存并恢复各页签状态", nav.contains("saveState = true") && nav.contains("restoreState = true"))
        assertTrue("从播放页进入设置仍是带返回键的下钻页", nav.contains("showBack = !settingsAsTab"))
    }
}
