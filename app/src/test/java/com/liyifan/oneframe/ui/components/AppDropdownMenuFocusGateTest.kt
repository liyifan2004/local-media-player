/*
[INPUT]: 依赖 JUnit 4 与 test/testing.KotlinSourceScanner；读取 app/src/main/java 源码
[OUTPUT]: 导出 AppDropdownMenuFocusGateTest（页面、共享组件与播放器子包禁止裸 Material3 DropdownMenuItem/DropdownMenu（仅 AppDropdownMenu.kt 内部豁免）、AppDropdownMenuItem 必须使用 AppFocusIndication、AppDropdownMenu 展开时在 TV/键盘输入下聚焦首项并保留关闭归还、首页导航项必须使用 appFocusRing）
[POS]: test/ui/components 的焦点环源码门禁。防止页面、共享组件与播放器重新引入绕过 AppFocusIndication 的 Material3 菜单项或丢失首页 NavigationRail/NavigationBar 焦点环。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppDropdownMenuFocusGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun kotlinSources(): List<File> = KotlinSourceScanner.kotlinSources(mainJavaDir)

    private fun relativePath(file: File): String = KotlinSourceScanner.relativePath(file, mainJavaDir)

    private fun codeOnly(file: File): String =
        KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))

    private val pagePackages = listOf(
        "ui/home/",
        "ui/folder/",
        "ui/importflow/",
        "ui/search/",
        "ui/history/",
        "ui/favorites/",
        "ui/tags/",
        "ui/hidden/",
        "ui/settings/",
        "ui/about/",
        "ui/update/",
        "ui/components/",
        "ui/player/",
    )

    private val rawMenuExemptFiles = setOf("ui/components/AppDropdownMenu.kt")

    @Test
    fun page_packages_use_app_dropdown_menu_item_not_raw_material_menu() {
        val bareMenuItem = Regex("""(?<!App)\bDropdownMenuItem\s*\(""")
        val bareMenu = Regex("""(?<!App)\bDropdownMenu\s*\(""")
        val violations = kotlinSources().flatMap { file ->
            val path = relativePath(file)
            if (pagePackages.none { path.startsWith(it) } || path in rawMenuExemptFiles) {
                return@flatMap emptyList()
            }
            val content = codeOnly(file)
            content.lineSequence().mapIndexedNotNull { index, line ->
                if (bareMenuItem.containsMatchIn(line) || bareMenu.containsMatchIn(line)) {
                    "$path:${index + 1}: ${line.trim()}"
                } else {
                    null
                }
            }.toList()
        }
        assertTrue(
            "页面、共享组件与播放器菜单必须使用 AppDropdownMenu + AppDropdownMenuItem 以获得统一焦点环：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun app_dropdown_menu_item_applies_app_focus_indication() {
        val source = kotlinSources().first { relativePath(it) == "ui/components/AppDropdownMenu.kt" }
        val code = codeOnly(source)
        assertTrue("AppDropdownMenu.kt 必须导出 AppDropdownMenuItem", code.contains("fun AppDropdownMenuItem("))
        val start = code.indexOf("fun AppDropdownMenuItem(")
        val end = code.indexOf("\n}\n", start)
        val itemCode = code.substring(start, end)
        assertTrue(
            "AppDropdownMenuItem 必须显式使用 AppFocusIndication（rememberAppFocusIndicationForShape）",
            itemCode.contains("rememberAppFocusIndicationForShape(") ||
                itemCode.contains("rememberAppFocusIndication("),
        )
        assertTrue(
            "AppDropdownMenuItem 必须在同一 InteractionSource 上使用 clickable/indication",
            itemCode.contains("clickable(") && itemCode.contains("indication = focusIndication"),
        )
        assertTrue(
            "AppDropdownMenuItem 必须保持菜单项语义角色",
            itemCode.contains("role = Role.Button"),
        )
    }

    @Test
    fun app_dropdown_menu_focuses_first_item_on_expand_and_restores_return_focus() {
        val source = kotlinSources().first { relativePath(it) == "ui/components/AppDropdownMenu.kt" }
        val code = codeOnly(source)
        val start = code.indexOf("fun AppDropdownMenu(")
        val end = code.indexOf("fun AppDropdownMenuItem(", start)
        val menuCode = code.substring(start, end)
        assertTrue(
            "AppDropdownMenu 必须为菜单内容挂 FocusRequester 与 initialFocusGroup",
            menuCode.contains("FocusRequester()") &&
                menuCode.contains("initialFocusGroup(menuFocusRequester)"),
        )
        assertTrue(
            "AppDropdownMenu 必须在 expanded 且 TV/键盘输入时等待一帧聚焦首项",
            menuCode.contains("LaunchedEffect(expanded, televisionOrKeyboardInput)") &&
                menuCode.contains("withFrameNanos") &&
                menuCode.contains("menuFocusRequester.requestFocus()"),
        )
        assertTrue(
            "AppDropdownMenu 首次聚焦失败必须 moveFocus(Next) 兜底",
            menuCode.contains("moveFocus(FocusDirection.Next)"),
        )
        assertTrue(
            "AppDropdownMenu 必须保留关闭后 returnFocusRequester 归还",
            menuCode.contains("rememberFocusReturnOnDismiss") &&
                menuCode.contains("returnFocusRequester"),
        )
    }

    @Test
    fun home_navigation_items_have_focus_ring() {
        val rail = kotlinSources().first { relativePath(it) == "ui/home/HomeNavigationRail.kt" }
        val railCode = codeOnly(rail)
        assertTrue("NavigationRailItem 必须叠加 appFocusRing", railCode.contains("appFocusRing("))
        assertTrue("NavigationRailItem 必须共享 interactionSource", railCode.contains("interactionSource ="))

        val home = kotlinSources().first { relativePath(it) == "ui/home/HomeScreen.kt" }
        val homeCode = codeOnly(home)
        val navBarStart = homeCode.indexOf("NavigationBar(")
        val navBarEnd = homeCode.indexOf("HomeNavigationRail(", navBarStart)
        val navBarCode = homeCode.substring(navBarStart, navBarEnd)
        val focusRingCount = Regex("""appFocusRing\(""").findAll(navBarCode).count()
        assertTrue(
            "NavigationBar 四个导航项都必须叠加 appFocusRing（实际 $focusRingCount）",
            focusRingCount >= 4,
        )
    }
}
