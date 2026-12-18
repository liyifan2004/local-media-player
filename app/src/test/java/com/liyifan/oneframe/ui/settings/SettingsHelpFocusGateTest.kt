/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/settings/SettingsHelpSection.kt、ui/settings/SettingsHelpPage.kt 与 ui/settings/SettingsScreen.kt
[OUTPUT]: 导出 SettingsHelpFocusGateTest（帮助页条目带共享焦点环可聚焦并合并子文本语义且 heading 不重复、首条接入初始焦点 requester 与共享 requestFocusVerified/moveFocusOrClear 兜底门禁，1 个用例）
[POS]: test/ui/settings 的 TV 帮助页焦点门禁。锁定帮助内容提供可见焦点环的可聚焦节点供遥控器滚动，且二级页初始焦点经共享 requestFocusVerified 校验并有 moveFocusOrClear 兜底。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SettingsHelpFocusGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String = KotlinSourceScanner.kotlinSources(mainJavaDir)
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

        assertTrue(
            "帮助条目必须在 focusable 前合并子文本语义并把 heading 挂在合并节点",
            help.indexOf("semantics(mergeDescendants = true)") in 0 until help.indexOf("focusable(interactionSource = interactionSource)") &&
                help.contains("semantics(mergeDescendants = true) { heading() }"),
        )
        assertTrue(
            "帮助条目 heading 语义只在合并焦点节点声明一次",
            Regex("""heading\(\)""").findAll(help).count() == 1,
        )

        val helpPage = codeOf("ui/settings/SettingsHelpPage.kt")
        assertTrue(
            "帮助页必须把 subPageFocusRequester 接到首个可聚焦说明条目",
            helpPage.contains("SettingsHelpSection(") &&
                helpPage.contains("Modifier.focusRequester(") &&
                helpPage.contains("subPageFocusRequester"),
        )
        val screen = codeOf("ui/settings/SettingsScreen.kt")
        assertTrue(
            "二级页初始焦点必须经共享 requestFocusVerified 校验实际焦点并通过共享 helper 兜底",
            screen.contains("subPageFocusRequester.requestFocusVerified(") &&
                screen.contains("hasFocus = { subPageFocusStates[page] == true }") &&
                screen.contains("if (focused) lastFocusedSubPage = page"),
        )
        val focusHelper = codeOf("ui/components/InputDeviceFocus.kt")
        assertTrue(
            "共享焦点辅助必须保留 moveFocusOrClear(FocusDirection.Next) 兜底",
            focusHelper.contains("moveFocusOrClear(FocusDirection.Next)"),
        )
    }
}
