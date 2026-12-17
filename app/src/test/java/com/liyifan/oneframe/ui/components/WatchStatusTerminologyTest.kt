/*
[INPUT]: 依赖 JUnit 4 与 java.io.File；读取 res/values 与 res/values-en 的 watch 状态字符串资源
[OUTPUT]: 导出 WatchStatusTerminologyTest（WATCHED 统一已播完/Finished、历史未播完统一看到/未播完，其他 IN_PROGRESS 统一播放中 2 个用例）
[POS]: test/ui/components 的观看状态术语门禁。锁定徽标、筛选与历史对 WATCHED 与 IN_PROGRESS 的统一措辞。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WatchStatusTerminologyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile

    private fun resolveResDir(): File {
        val candidates = buildList {
            add(File(workingDir, "src/main/res"))
            add(File(workingDir, "app/src/main/res"))
            var cursor: File? = workingDir
            while (cursor != null) {
                add(File(cursor, "src/main/res"))
                add(File(cursor, "app/src/main/res"))
                cursor = cursor.parentFile
            }
        }.distinct()
        return candidates.firstOrNull { File(it, "values").isDirectory && File(it, "values-en").isDirectory }
            ?: throw AssertionError("找不到资源目录")
    }

    private fun stringValue(localeDir: String, fileName: String, key: String): String {
        val file = File(resolveResDir(), "$localeDir/$fileName")
        val content = file.readText(Charsets.UTF_8)
        val regex = Regex("<string name=\"${Regex.escape(key)}\">(.*?)</string>")
        return regex.find(content)?.groupValues?.get(1)
            ?: throw AssertionError("在 $localeDir/$fileName 找不到 $key")
    }

    @Test
    fun watched_status_is_terminology_finished_everywhere() {
        assertTrue(stringValue("values", "strings_components.xml", "media_status_watched") == "已播完")
        assertTrue(stringValue("values-en", "strings_components.xml", "media_status_watched") == "Finished")
        assertTrue(stringValue("values", "strings_folder.xml", "folder_filter_watched") == "已播完")
        assertTrue(stringValue("values-en", "strings_folder.xml", "folder_filter_watched") == "Finished")
        assertTrue(stringValue("values", "strings_folder.xml", "folder_list_meta_watched") == "已播完")
        assertTrue(stringValue("values-en", "strings_folder.xml", "folder_list_meta_watched") == "Finished")
        assertTrue(stringValue("values", "strings_history.xml", "history_progress_finished") == "已播完")
        assertTrue(stringValue("values-en", "strings_history.xml", "history_progress_finished") == "Finished")
        assertTrue(stringValue("values", "strings_home.xml", "home_recent_finished") == "已播完")
        assertTrue(stringValue("values-en", "strings_home.xml", "home_recent_finished") == "Finished")
    }

    @Test
    fun in_progress_status_uses_consistent_playing_wording() {
        assertTrue(
            stringValue("values", "strings_components.xml", "media_status_in_progress_format")
                .startsWith("播放中 "),
        )
        assertTrue(
            stringValue("values-en", "strings_components.xml", "media_status_in_progress_format")
                .endsWith(" played"),
        )
        assertTrue(
            stringValue("values", "strings_folder.xml", "folder_list_meta_progress_format")
                .startsWith("播放中 "),
        )
        assertTrue(
            stringValue("values-en", "strings_folder.xml", "folder_list_meta_progress_format")
                .endsWith(" played"),
        )
        assertTrue(
            stringValue("values", "strings_history.xml", "history_progress_watched")
                .startsWith("看到 "),
        )
        assertTrue(
            stringValue("values-en", "strings_history.xml", "history_progress_watched")
                .startsWith("Watched "),
        )
        assertTrue(
            stringValue("values", "strings_history.xml", "history_state_in_progress") == "未播完",
        )
        assertTrue(
            stringValue("values-en", "strings_history.xml", "history_state_in_progress") == "In progress",
        )
        assertTrue(
            stringValue("values", "strings_home.xml", "home_watched_percent_format")
                .startsWith("播放中 "),
        )
        assertTrue(
            stringValue("values-en", "strings_home.xml", "home_watched_percent_format")
                .endsWith(" played"),
        )
    }
}
