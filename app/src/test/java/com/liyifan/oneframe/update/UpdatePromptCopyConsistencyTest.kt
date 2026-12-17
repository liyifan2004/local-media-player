/*
[INPUT]: 依赖 JUnit 4、java.io.File；读取 app/src/main/res/values/strings_update.xml 与 values-en/strings_update.xml
[OUTPUT]: 导出 UpdatePromptCopyConsistencyTest（需要安装权限的更新提示文案与按钮名一致：中文「去开启安装权限」、英文 “Open install permission”）
[POS]: ui/update 的文案一致性门禁测试。防止需要安装权限时提示仍写「立即更新」而按钮实际为「去开启安装权限」。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import java.io.File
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
}
