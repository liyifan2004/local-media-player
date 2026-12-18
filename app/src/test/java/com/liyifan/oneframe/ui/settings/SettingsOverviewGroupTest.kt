/*
[INPUT]: 依赖 JUnit 4、java.io.File；依赖主源码 ui.settings.settingsOverviewGroups、SettingsOverviewGroup 与 SettingsPage
[OUTPUT]: 导出 SettingsOverviewGroupTest（三个任务频率分组与入口归属、更新管理器不可用时省略软件更新、中英分组标题资源存在，3 个用例）
[POS]: test/ui/settings 的设置概览分组纯 JVM 测试。锁定观看/播放五入口、媒体库三入口、其他两入口的固定顺序与无重复覆盖，防止概览分组回归。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsOverviewGroupTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun overview_groups_follow_task_frequency_order_and_membership() {
        val groups = settingsOverviewGroups(includeUpdates = true)
        assertEquals(
            listOf(
                SettingsOverviewGroup.WATCHING,
                SettingsOverviewGroup.LIBRARY,
                SettingsOverviewGroup.OTHER,
            ),
            groups.map { it.group },
        )
        assertEquals(
            listOf(
                SettingsPage.APPEARANCE,
                SettingsPage.PLAYBACK,
                SettingsPage.GESTURES,
                SettingsPage.SUBTITLES,
                SettingsPage.SCREEN,
            ),
            groups[0].pages,
        )
        assertEquals(
            listOf(SettingsPage.LIBRARY, SettingsPage.ADVANCED, SettingsPage.UPDATES),
            groups[1].pages,
        )
        assertEquals(
            listOf(SettingsPage.ABOUT, SettingsPage.HELP),
            groups[2].pages,
        )
        val allPages = groups.flatMap { it.pages }
        assertEquals("概览分组不得出现重复入口", allPages.size, allPages.toSet().size)
        assertEquals(
            "概览分组必须覆盖除概览自身外的全部设置页",
            SettingsPage.entries.toSet() - SettingsPage.OVERVIEW,
            allPages.toSet(),
        )
    }

    @Test
    fun overview_groups_omit_updates_when_update_manager_is_unavailable() {
        val groups = settingsOverviewGroups(includeUpdates = false)
        assertEquals(
            listOf(SettingsPage.LIBRARY, SettingsPage.ADVANCED),
            groups[1].pages,
        )
        assertEquals(
            SettingsPage.entries.toSet() - setOf(SettingsPage.OVERVIEW, SettingsPage.UPDATES),
            groups.flatMap { it.pages }.toSet(),
        )
    }

    @Test
    fun overview_group_titles_exist_in_both_locales() {
        val zh = resource("values/strings_settings.xml")
        val en = resource("values-en/strings_settings.xml")
        listOf(
            "settings_overview_group_watching",
            "settings_overview_group_library",
            "settings_overview_group_other",
        ).forEach { name ->
            assertTrue("中文字符串缺少 $name", zh.contains("<string name=\"$name\">"))
            assertTrue("英文字符串缺少 $name", en.contains("<string name=\"$name\">"))
        }
        assertTrue(zh.contains("<string name=\"settings_overview_group_watching\">观看/播放</string>"))
        assertTrue(zh.contains("<string name=\"settings_overview_group_library\">媒体库</string>"))
        assertTrue(zh.contains("<string name=\"settings_overview_group_other\">其他</string>"))
    }
}
