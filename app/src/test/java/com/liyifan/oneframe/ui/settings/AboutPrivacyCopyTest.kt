/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 javax.xml.parsers.DocumentBuilderFactory；读取 app/src/main/res/values/strings.xml 与 values-en/strings.xml 的 about_privacy_* 文案
[OUTPUT]: 导出 AboutPrivacyCopyTest（中英隐私说明不含 Room/SharedPreferences/allowBackup/URI 等技术术语、本机存储与关闭云备份与备份不含文件名路径等事实保留、两语言键集一致，2 个用例）
[POS]: test/ui/settings 的隐私说明文案纯 JVM 测试。锁定隐私说明使用普通用户可懂的本机存储表述，同时保留数据只存本机、系统云备份关闭、导出不含文件名路径等事实。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class AboutPrivacyCopyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile

    private fun resourceFile(relativePath: String): File {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }
    }

    private fun readStrings(relativePath: String): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(resourceFile(relativePath))
        val nodes = document.getElementsByTagName("string")
        val result = linkedMapOf<String, String>()
        for (index in 0 until nodes.length) {
            val element = nodes.item(index) as Element
            val name = element.getAttribute("name")
            if (name.startsWith("about_privacy_")) {
                result[name] = element.textContent.trim()
            }
        }
        return result
    }

    @Test
    fun privacy_copy_avoids_technical_jargon_in_both_languages() {
        val forbidden = listOf(
            Regex("\\bRoom\\b"),
            Regex("\\bSharedPreferences\\b"),
            Regex("\\ballowBackup\\b"),
            Regex("\\bURI\\b"),
            Regex("\\bURIs\\b"),
            Regex("\\bdatabase\\b", RegexOption.IGNORE_CASE),
        )
        listOf("values/strings.xml", "values-en/strings.xml").forEach { path ->
            val strings = readStrings(path)
            val privacy = strings.filterKeys { it != "about_privacy_section_title" }
            assertTrue("$path 应包含隐私说明条目", privacy.size >= 7)
            privacy.forEach { (name, value) ->
                assertTrue("$path:$name 不得为空", value.isNotBlank())
                forbidden.forEach { pattern ->
                    assertFalse(
                        "$path:$name 出现技术术语 ${pattern.pattern}：$value",
                        pattern.containsMatchIn(value),
                    )
                }
            }
        }
    }

    @Test
    fun privacy_copy_preserves_local_storage_backup_and_export_facts() {
        val zh = readStrings("values/strings.xml")
        val en = readStrings("values-en/strings.xml")
        assertEquals("中英隐私说明键集必须一致", zh.keys, en.keys)

        assertTrue("中文说明数据只存本机", zh.getValue("about_privacy_local_database").contains("只保存在本机"))
        assertEquals(
            "中文说明设置与使用记录只存本机且使用普通用户表述",
            "设置与使用记录只保存在本机。",
            zh.getValue("about_privacy_local_preferences"),
        )
        assertFalse(
            "中文隐私说明不得出现通知引导标记等内部术语",
            zh.getValue("about_privacy_local_preferences").contains("通知引导标记") ||
                zh.getValue("about_privacy_local_preferences").contains("应用设置中"),
        )
        assertTrue("中文说明系统云备份关闭", zh.getValue("about_privacy_cloud_backup_disabled").contains("系统云备份已关闭"))
        assertTrue("中文说明系统备份不离开本机", zh.getValue("about_privacy_cloud_backup_disabled").contains("不会随系统备份离开本机"))
        assertTrue(
            "中文说明媒体库备份不含文件名与路径",
            zh.getValue("about_privacy_library_backup").contains("不包含文件名与路径") &&
                zh.getValue("about_privacy_library_backup").contains("主动导出"),
        )
        assertTrue("中文说明无账号无追踪", zh.getValue("about_privacy_no_account_or_tracking").contains("无账号"))
        assertTrue("中文说明网络只用于更新与主动播放", zh.getValue("about_privacy_network_usage").contains("不会自动上传本地媒体信息"))

        assertTrue("英文说明数据只存本机", en.getValue("about_privacy_local_database").contains("local app data on this device"))
        assertEquals(
            "英文说明设置与使用记录只存本机且与中文一致",
            "Settings and usage records are stored only on this device.",
            en.getValue("about_privacy_local_preferences"),
        )
        assertFalse(
            "英文隐私说明不得出现通知引导或 onboarding 等内部术语",
            en.getValue("about_privacy_local_preferences").contains("notification") ||
                en.getValue("about_privacy_local_preferences").contains("onboarding"),
        )
        assertTrue("英文说明系统云备份关闭", en.getValue("about_privacy_cloud_backup_disabled").contains("System cloud backup is turned off"))
        assertTrue(
            "英文说明媒体库备份不含文件名与路径",
            en.getValue("about_privacy_library_backup").contains("never include file names or paths") &&
                en.getValue("about_privacy_library_backup").contains("only when you ask"),
        )
        assertTrue("英文说明无账号无追踪", en.getValue("about_privacy_no_account_or_tracking").contains("No accounts"))
    }
}
