/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner 与 ui.hidden.HiddenMediaScreen 源码
[OUTPUT]: 导出 HiddenRowLayoutPolicyTest（隐藏媒体页迁移共享 MediaListRow/MediaRowStackPolicy、保留恢复按钮、空态/错误态唯一主救援操作统一 AppPrimaryButton、输入模式翻转不重跑首焦/补焦与仅聚焦成功才记录 lastRequestedKey 源码门禁的 4 个用例）
[POS]: test/ui/hidden 的隐藏媒体行演化与焦点源码测试。锁定页面复用共享无描边媒体行与紧凑规则、尾部取消隐藏按钮保留，空态/错误态唯一主救援操作统一使用 AppPrimaryButton，且首焦与 LifecycleResume 仅按状态 key 注册、首焦失败不占用 key。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.hidden

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenRowLayoutPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun hiddenSource(): String = KotlinSourceScanner.kotlinSources(mainJavaDir)
        .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/hidden/HiddenMediaScreen.kt" }
        .readText(Charsets.UTF_8)

    private fun hiddenCode(): String = KotlinSourceScanner.maskNonCode(hiddenSource())

    @Test
    fun hidden_rows_use_shared_media_row_and_stack_policy() {
        val code = hiddenCode()
        assertTrue(
            "隐藏页必须经共享 MediaRowStackPolicy 计算紧凑标志",
            code.contains("MediaRowStackPolicy.shouldStackActions("),
        )
        assertTrue(
            "隐藏行必须复用共享 MediaListRow 并保留取消隐藏按钮插槽",
            code.contains("MediaListRow(") && code.contains("HiddenMediaUnhideButton("),
        )
        assertFalse(
            "隐藏页不得保留私有阈值副本",
            code.contains("CompactRowWidthThreshold") || code.contains("LargeFontScaleThreshold"),
        )
    }

    @Test
    fun hidden_rows_keep_unhide_button_wired_to_accessible_description() {
        val source = hiddenSource()
        assertTrue(
            "取消隐藏按钮必须保留带标题的资源化可访问描述",
            source.contains("R.string.hidden_unhide_content_description") &&
                source.contains("contentDescription = description"),
        )
    }

    @Test
    fun empty_and_error_rescue_actions_use_primary_button_only() {
        val source = hiddenSource()
        val emptyStateBlocks = KotlinSourceScanner.callBlocks(source, "EmptyState")
        assertTrue("隐藏页应存在错误态、空态与搜索无结果三个 EmptyState", emptyStateBlocks.size == 3)
        emptyStateBlocks.forEach { block ->
            val text = block.text
            assertTrue(
                "每个空态/错误态的唯一主救援操作必须使用 AppPrimaryButton",
                KotlinSourceScanner.callBlocks(text, "AppPrimaryButton").isNotEmpty(),
            )
            assertFalse(
                "空态唯一救援操作不得使用中性 AppSecondaryButton",
                KotlinSourceScanner.callBlocks(text, "AppSecondaryButton").isNotEmpty(),
            )
        }
        assertFalse(
            "隐藏页不得再引入 AppSecondaryButton",
            KotlinSourceScanner.maskNonCode(source).contains("AppSecondaryButton"),
        )
    }

    @Test
    fun focus_effects_ignore_input_mode_flip() {
        val source = hiddenSource()
        val code = hiddenCode()
        assertTrue(
            "首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式",
            code.contains("val currentEnabled by rememberUpdatedState(enabled)") &&
                code.contains("LaunchedEffect(isReady, key)"),
        )
        assertFalse(
            "首焦 LaunchedEffect 不得以 enabled 为键",
            code.contains("LaunchedEffect(enabled, isReady, key)"),
        )
        assertTrue(
            "LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式",
            code.contains("LifecycleResumeEffect(initialFocusKey)") &&
                code.contains("val currentTelevisionOrKeyboardInput by rememberUpdatedState(televisionOrKeyboardInput)"),
        )
        assertFalse(
            "LifecycleResumeEffect 不得以输入模式为 key",
            code.contains("LifecycleResumeEffect(televisionOrKeyboardInput"),
        )
        assertTrue(
            "首焦必须仅在聚焦成功时写入 lastRequestedKey，失败后同 key 仍可补焦",
            code.contains("if (focused) lastRequestedKey = targetKey") &&
                !code.contains("lastRequestedKey = targetKey\n        withFrameNanos"),
        )
        assertTrue(source.isNotEmpty())
    }
}
