/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/update/UpdatePrompt.kt 与 strings_update 中英资源
[OUTPUT]: 导出 UpdatePromptActionStyleTest（忽略版本确认等可逆操作使用 accent/中性色、UpdatePrompt 不出现危险红 error、真正破坏性操作保留 error 的资源与实现位置门禁、AppTextButton 内容不显式覆盖 labelLarge 样式或字重门禁，2 个用例）
[POS]: test/ui/update 的操作按钮配色与字体门禁。锁定仅删除/移除等不可逆危险操作使用错误红，忽略版本等可逆操作使用 accent 或中性文字，文本按钮排版统一由 AppTextButton 承担。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePromptActionStyleTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    @Test
    fun skip_confirm_action_uses_accent_not_destructive_error_red() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/update/UpdatePrompt.kt" }
            .readText(Charsets.UTF_8)
        val code = KotlinSourceScanner.maskNonCode(source)
        val skipBlock = KotlinSourceScanner.callBlocks(source, "AppTextButton")
            .firstOrNull { block -> block.text.contains("updateManager.skipCurrentVersion()") }
        assertTrue("必须找到忽略版本确认按钮", skipBlock != null)
        assertTrue(
            "忽略版本确认按钮必须使用 accent 主色而非 error 危险红",
            skipBlock!!.text.contains("color = appColors.accent") &&
                !skipBlock.text.contains("color = appColors.error"),
        )
        assertFalse(
            "UpdatePrompt 内的操作均为可逆或中性操作，不得再引用 appColors.error 危险红",
            code.contains("appColors.error"),
        )
        val resDir = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        ).first { File(it, "values/strings_update.xml").isFile }
        val zh = File(resDir, "values/strings_update.xml").readText(Charsets.UTF_8)
        val en = File(resDir, "values-en/strings_update.xml").readText(Charsets.UTF_8)
        assertTrue("中文忽略确认按钮应为可逆措辞「忽略」而非删除", zh.contains("<string name=\"update_skip_confirm_action\">忽略</string>"))
        assertTrue("英文忽略确认按钮应为可逆措辞 Skip", en.contains("<string name=\"update_skip_confirm_action\">Skip</string>"))
    }

    @Test
    fun text_buttons_delegate_label_typography_to_app_text_button() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/update/UpdatePrompt.kt" }
            .readText(Charsets.UTF_8)
        val blocks = KotlinSourceScanner.callBlocks(source, "AppTextButton")
        assertTrue("必须扫描到 UpdatePrompt 内的文本按钮", blocks.isNotEmpty())
        blocks.forEach { block ->
            assertFalse(
                "文本按钮内容不得显式覆盖 labelLarge 或 fontStyle 字重",
                Regex("""\b(labelLarge|fontWeight)\b""").containsMatchIn(block.text),
            )
            assertFalse(
                "文本按钮内容 Text 不得显式设置标签层级 style，由 AppTextButton 统一提供",
                Regex("""style\s*=\s*MaterialTheme\.typography\.label""").containsMatchIn(block.text),
            )
        }
    }
}
