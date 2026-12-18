/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 app/src/main/res/values/strings_update.xml、values-en/strings_update.xml 与 ui/update/UpdatePrompt.kt
[OUTPUT]: 导出 UpdatePromptCopyConsistencyTest（需要安装权限的更新提示文案与按钮名一致：中文「去开启安装权限」、英文 “Open install permission”；多段弹窗/横幅正文改用中英占位符格式资源且 Kotlin 不再手工拼接换行符，2 个用例）
[POS]: ui/update 的文案一致性与资源化门禁测试。防止需要安装权限时提示仍写「立即更新」而按钮实际为「去开启安装权限」，并锁定组合文案由中英资源占位符承载而非代码内硬编码换行拼接。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePromptCopyConsistencyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile

    private fun resolveResDir(): File {
        val candidates = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        )
        return candidates.firstOrNull { File(it, "values/strings_update.xml").isFile }
            ?: error("找不到 strings_update.xml，当前目录：${workingDir.absolutePath}")
    }

    private fun read(relativePath: String): String =
        File(resolveResDir(), relativePath).readText(Charsets.UTF_8)

    @Test
    fun needs_permission_prompt_matches_button_label_in_chinese_and_english() {
        val zh = read("values/strings_update.xml")
        val en = read("values-en/strings_update.xml")
        val zhPrompt = Regex("""<string name="update_prompt_needs_permission">([^<]*)</string>""")
            .find(zh)?.groupValues?.get(1).orEmpty()
        val zhButton = Regex("""<string name="update_open_install_permission">([^<]*)</string>""")
            .find(zh)?.groupValues?.get(1).orEmpty()
        val enPrompt = Regex("""<string name="update_prompt_needs_permission">([^<]*)</string>""")
            .find(en)?.groupValues?.get(1).orEmpty()
        val enButton = Regex("""<string name="update_open_install_permission">([^<]*)</string>""")
            .find(en)?.groupValues?.get(1).orEmpty()

        assertTrue("中文提示应引用按钮名「$zhButton」", zhButton.isNotBlank() && zhPrompt.contains("「$zhButton」"))
        assertTrue("中文提示不应写「立即更新」", !zhPrompt.contains("立即更新"))
        assertTrue("英文提示应引用按钮名 “$enButton”", enButton.isNotBlank() && enPrompt.contains("“$enButton”"))
        assertTrue("英文提示不应写 Update now", !enPrompt.contains("Update now"))
    }

    @Test
    fun multi_part_prompt_and_banner_copy_uses_localized_format_resources_without_manual_newlines() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val promptSource = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/update/UpdatePrompt.kt" }
            .readText(Charsets.UTF_8)
        val promptCode = KotlinSourceScanner.maskNonCode(promptSource)
        val promptWithoutComments = KotlinSourceScanner.stripComments(promptSource)
        val keys = listOf(
            "update_prompt_with_error_format" to listOf("%1${'$'}s", "%2${'$'}s"),
            "update_prompt_with_permission_missing_format" to listOf("%1${'$'}s", "%2${'$'}s"),
            "update_prompt_with_error_and_permission_missing_format" to listOf("%1${'$'}s", "%2${'$'}s", "%3${'$'}s"),
            "update_banner_error_with_ready_permission_format" to listOf("%1${'$'}s", "%2${'$'}s"),
        )
        assertTrue(
            "UpdatePrompt 必须经中英格式资源拼接多段正文",
            keys.all { (key, _) -> promptCode.contains("R.string.$key") },
        )
        assertFalse(
            "UpdatePrompt 代码内不得再手工拼接换行符",
            promptWithoutComments.contains("\\n"),
        )
        val zh = read("values/strings_update.xml")
        val en = read("values-en/strings_update.xml")
        keys.forEach { (key, placeholders) ->
            listOf("中文" to zh, "英文" to en).forEach { (language, xml) ->
                val value = Regex("""<string name="$key">([^<]*)</string>""")
                    .find(xml)?.groupValues?.get(1).orEmpty()
                assertTrue("${language}缺少 $key 资源", value.isNotBlank())
                placeholders.forEach { placeholder ->
                    assertTrue("${language} $key 缺少占位符 $placeholder", value.contains(placeholder))
                }
                assertTrue("${language} $key 需包含段落换行格式", value.contains("\\n"))
            }
        }
    }
}
