/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/settings/SettingsHelpSection.kt 与 ui/settings/SettingsScreen.kt
[OUTPUT]: 导出 SettingsHelpFocusGateTest（帮助页条目带共享焦点环可聚焦、首条接入初始焦点 requester 与失败 moveFocus 兜底门禁，1 个用例）
[POS]: test/ui/settings 的 TV 帮助页焦点门禁。锁定帮助内容提供可见焦点环的可聚焦节点供遥控器滚动，且二级页初始焦点失败有 moveFocus 兜底。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsHelpFocusGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun help_entries_are_focusable_and_subpage_focus_falls_back_with_move_focus() {
        val help = codeOf("ui/settings/SettingsHelpSection.kt")
        assertTrue(
            "帮助内容必须提供 focusGroup 供 TV 方向键遍历",
            help.contains("focusGroup()"),
        )
        assertTrue(
            "帮助条目必须经共享 MutableInteractionSource 可聚焦以驱动遥控器滚动",
            help.contains("val interactionSource = remember { MutableInteractionSource() }") &&
                help.contains("focusable(interactionSource = interactionSource)"),
        )
        assertTrue(
            "帮助条目必须使用统一焦点指示绘制可见焦点环",
            help.contains("rememberAppFocusIndicationForShape(") &&
                help.contains(".indication(interactionSource = interactionSource, indication = focusIndication)"),
        )
        assertTrue(
            "帮助条目标题必须保留 heading 语义",
            help.contains("heading()"),
        )
        assertTrue(
            "帮助首条必须接收外部焦点修饰符",
            help.contains("firstEntryModifier: Modifier = Modifier") &&
                help.contains("modifier = firstEntryModifier"),
        )

        val screen = codeOf("ui/settings/SettingsScreen.kt")
        assertTrue(
            "帮助页必须把 subPageFocusRequester 接到首个可聚焦说明条目",
            screen.contains("SettingsHelpSection(") &&
                screen.contains("Modifier.focusRequester(") &&
                screen.contains("subPageFocusRequester"),
        )
        assertTrue(
            "二级页初始焦点失败必须 moveFocus(FocusDirection.Next) 兜底",
            screen.contains("moveFocus(FocusDirection.Next)") &&
                screen.contains("if (focused) lastFocusedSubPage = page"),
        )
    }
}
