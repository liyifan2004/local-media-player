/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.settings（settingsOverviewGroups、SettingsOverviewSearchEntry、filterSettingsOverviewGroups、SettingsOverviewGroup、SettingsPage）；读取 SettingsScreen.kt 与中英 strings_settings.xml
[OUTPUT]: 导出 SettingsOverviewSearchTest（空白查询保留三组与全部入口、按标题/摘要过滤且隐藏空分组、无匹配返回空列表的纯规则用例，以及搜索框/清除/IME/空态/中英资源源码门禁用例，共 2 个用例）
[POS]: test/ui/settings 的设置概览搜索纯 JVM 测试。锁定过滤规则只裁剪入口与空分组而不改动未匹配分组顺序，并检查设置页搜索框接线与资源键齐备。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsOverviewSearchTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private val entries = listOf(
        SettingsOverviewSearchEntry(SettingsPage.APPEARANCE, "外观", "Zinc Light，标准"),
        SettingsOverviewSearchEntry(SettingsPage.PLAYBACK, "播放", "跟随系统，开"),
        SettingsOverviewSearchEntry(SettingsPage.GESTURES, "手势与触控", "3/3 项手势，触觉 开"),
        SettingsOverviewSearchEntry(SettingsPage.SUBTITLES, "字幕", "标准，底部"),
        SettingsOverviewSearchEntry(SettingsPage.SCREEN, "屏幕与后台", "后台 开，画中画 开"),
        SettingsOverviewSearchEntry(SettingsPage.LIBRARY, "媒体库", "2 个标签，已隐藏 1 项"),
        SettingsOverviewSearchEntry(SettingsPage.ADVANCED, "高级设置", "无痕 关，仅离线 关"),
        SettingsOverviewSearchEntry(SettingsPage.UPDATES, "软件更新", "自动检查与手动更新"),
        SettingsOverviewSearchEntry(SettingsPage.ABOUT, "关于与数据", "版本 v0.9.34，备份与重置"),
        SettingsOverviewSearchEntry(SettingsPage.HELP, "帮助与功能说明", "入口速查"),
    )

    @Test
    fun filter_rule_keeps_groups_hides_empty_groups_and_matches_title_or_summary() {
        val groups = settingsOverviewGroups(includeUpdates = true)
        assertEquals(groups, filterSettingsOverviewGroups(groups, entries, ""))
        assertEquals(groups, filterSettingsOverviewGroups(groups, entries, "   "))

        val subtitleMatch = filterSettingsOverviewGroups(groups, entries, "已隐藏")
        assertEquals(
            listOf(SettingsOverviewGroup.LIBRARY),
            subtitleMatch.map { it.group },
        )
        assertEquals(listOf(SettingsPage.LIBRARY), subtitleMatch.single().pages)

        val titleMatch = filterSettingsOverviewGroups(groups, entries, "  外观 ")
        assertEquals(
            listOf(SettingsOverviewGroup.WATCHING),
            titleMatch.map { it.group },
        )
        assertEquals(listOf(SettingsPage.APPEARANCE), titleMatch.single().pages)

        val multipleGroups = filterSettingsOverviewGroups(groups, entries, "开")
        assertEquals(
            listOf(SettingsOverviewGroup.WATCHING),
            multipleGroups.map { it.group },
        )
        assertEquals(
            listOf(
                SettingsPage.PLAYBACK,
                SettingsPage.GESTURES,
                SettingsPage.SCREEN,
            ),
            multipleGroups.single().pages,
        )

        assertTrue(filterSettingsOverviewGroups(groups, entries, "不存在的设置").isEmpty())
    }

    @Test
    fun settings_screen_wires_search_field_clear_ime_empty_state_and_localized_resources() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/settings/SettingsScreen.kt" }
            .readText(Charsets.UTF_8)
        val code = KotlinSourceScanner.maskNonCode(source)
        assertTrue(
            "概览搜索框必须复用 AppOutlinedTextField 并接入搜索词状态与过滤纯规则",
            code.contains("SettingsOverviewSearchField(") &&
                code.contains("AppOutlinedTextField(") &&
                code.contains("filterSettingsOverviewGroups(") &&
                code.contains("var overviewSearchQuery by rememberSaveable"),
        )
        assertTrue(
            "搜索框必须带 label/placeholder、清除按钮、IME Search 与共享焦点兜底",
            code.contains("R.string.settings_search_label") &&
                code.contains("R.string.settings_search_placeholder") &&
                code.contains("R.string.settings_search_clear") &&
                code.contains("AppFocusIconButton(") &&
                code.contains("ImeAction.Search") &&
                code.contains("requestFocusBestEffort()") &&
                code.contains("moveFocusOrClear()"),
        )
        assertTrue(
            "无结果必须展示中性空态与清除搜索动作并隐藏空分组",
            code.contains("R.string.settings_search_empty_title") &&
                code.contains("R.string.settings_search_empty_description") &&
                code.contains("R.string.settings_search_clear_action") &&
                code.contains("groupSpecs.isEmpty()") &&
                code.contains("EmptyState("),
        )
        val zh = resource("values/strings_settings.xml")
        val en = resource("values-en/strings_settings.xml")
        listOf(
            "settings_search_label",
            "settings_search_placeholder",
            "settings_search_clear",
            "settings_search_clear_action",
            "settings_search_empty_title",
            "settings_search_empty_description",
        ).forEach { name ->
            assertTrue("中文字符串缺少 $name", zh.contains("<string name=\"$name\">"))
            assertTrue("英文字符串缺少 $name", en.contains("<string name=\"$name\">"))
        }
        assertTrue(zh.contains("<string name=\"settings_search_empty_title\">没有匹配的设置</string>"))
        assertTrue(zh.contains("<string name=\"settings_search_label\">搜索设置</string>"))
        assertTrue(zh.contains("<string name=\"settings_search_placeholder\">搜索设置</string>"))
    }

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }
}
