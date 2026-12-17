/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner 与主源码 ui.hidden.shouldStackHiddenRowActions 及 HiddenMediaScreen.kt 源码
[OUTPUT]: 导出 HiddenRowLayoutPolicyTest（隐藏媒体行紧凑阈值与字体倍率切换纯规则 2 个用例与输入模式翻转不重跑首焦/补焦源码门禁 1 个用例）
[POS]: test/ui/hidden 的隐藏媒体行自适应纯规则与焦点源码测试。锁定页面容器计算的紧凑标志边界，首焦与 LifecycleResume 仅按状态 key 注册。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.hidden

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenRowLayoutPolicyTest {
    @Test
    fun row_stacks_actions_below_width_threshold() {
        assertTrue(shouldStackHiddenRowActions(availableWidthDp = 307.9f, fontScale = 1f))
        assertFalse(shouldStackHiddenRowActions(availableWidthDp = 308f, fontScale = 1f))
    }

    @Test
    fun row_stacks_actions_at_large_font_scale() {
        assertTrue(shouldStackHiddenRowActions(availableWidthDp = 600f, fontScale = 1.3f))
        assertFalse(shouldStackHiddenRowActions(availableWidthDp = 600f, fontScale = 1.29f))
    }

    @Test
    fun focus_effects_ignore_input_mode_flip() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/hidden/HiddenMediaScreen.kt"
        }.readText(Charsets.UTF_8)
        val code = KotlinSourceScanner.maskNonCode(source)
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
    }
}
