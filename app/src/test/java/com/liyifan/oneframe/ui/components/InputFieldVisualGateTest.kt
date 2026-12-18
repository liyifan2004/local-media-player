/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.components（resolveTextFieldVisualState、AppTextFieldVisualState）；读取 ui/components/AppOutlinedTextField.kt 源码
[OUTPUT]: 导出 InputFieldVisualGateTest（resolveTextFieldVisualState 禁用优先于错误/聚焦的纯规则，填充式输入框 surfaceElevated/1dp 描边/48dp 高度/error 语义与完整参数兼容源码门禁，2 个用例）
[POS]: test/ui/components 的输入框视觉与语义门禁。锁定 AppOutlinedTextField 保持填充式外观、紧凑触达与原有错误语义契约，防止回退到 M3 默认描边外观。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class InputFieldVisualGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOnly(path: String): String {
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
        return KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Test
    fun text_field_visual_state_prefers_disabled_then_error_then_focus() {
        assertEquals(
            AppTextFieldVisualState.DISABLED,
            resolveTextFieldVisualState(enabled = false, isError = true, focused = true),
        )
        assertEquals(
            AppTextFieldVisualState.DISABLED,
            resolveTextFieldVisualState(enabled = false, isError = false, focused = false),
        )
        assertEquals(
            AppTextFieldVisualState.ERROR,
            resolveTextFieldVisualState(enabled = true, isError = true, focused = true),
        )
        assertEquals(
            AppTextFieldVisualState.ERROR,
            resolveTextFieldVisualState(enabled = true, isError = true, focused = false),
        )
        assertEquals(
            AppTextFieldVisualState.FOCUSED,
            resolveTextFieldVisualState(enabled = true, isError = false, focused = true),
        )
        assertEquals(
            AppTextFieldVisualState.DEFAULT,
            resolveTextFieldVisualState(enabled = true, isError = false, focused = false),
        )
    }

    @Test
    fun filled_text_field_keeps_compact_surface_border_and_error_semantics() {
        val code = codeOnly("ui/components/AppOutlinedTextField.kt")
        assertTrue(
            "输入框必须改为 BasicTextField + decorationBox 填充式实现",
            code.contains("BasicTextField(") && code.contains("decorationBox = { innerTextField ->"),
        )
        assertFalse(
            "输入框不得继续使用 Material3 OutlinedTextField 或 OutlinedTextFieldDefaults",
            code.contains("material3.OutlinedTextField") || code.contains("OutlinedTextFieldDefaults"),
        )
        assertTrue(
            "填充容器必须使用 surfaceElevated 底色、shapes.small 默认圆角与 48dp 最小触达",
            code.contains("background(appColors.surfaceElevated)") &&
                code.contains("shape: Shape = MaterialTheme.shapes.small") &&
                code.contains("heightIn(min = AppComponentTokens.TouchTarget)"),
        )
        assertTrue(
            "描边必须为 1dp 且区分错误/聚焦/默认/禁用语义色",
            code.contains(".border(AppComponentTokens.CardBorderWidth, borderColor, shape)") &&
                code.contains("AppTextFieldVisualState.DISABLED -> appColors.borderSubtle") &&
                code.contains("AppTextFieldVisualState.ERROR -> appColors.error") &&
                code.contains("AppTextFieldVisualState.FOCUSED -> appColors.accent") &&
                code.contains("AppTextFieldVisualState.DEFAULT -> appColors.controlBorder"),
        )
        assertTrue(
            "错误语义仍只关联非空 errorMessage，且保留 supportingText 错误槽",
            code.contains("errorMessage?.takeIf { it.isNotBlank() }") &&
                code.contains("modifier.semantics { error(normalizedError) }") &&
                code.contains("visibleSupporting"),
        )
        listOf(
            "label: String? = null",
            "placeholder: String? = null",
            "supportingText: String? = null",
            "errorMessage: String? = null",
            "leadingIcon: ImageVector? = null",
            "trailingIcon: (@Composable () -> Unit)? = null",
            "keyboardOptions: KeyboardOptions = KeyboardOptions.Default",
            "keyboardActions: KeyboardActions = KeyboardActions.Default",
            "enabled: Boolean = true",
            "singleLine: Boolean = true",
            "isError: Boolean = false",
            "textStyle: TextStyle = MaterialTheme.typography.bodyMedium",
        ).forEach { signaturePart ->
            assertTrue("AppOutlinedTextField 必须保持参数 API：缺少 $signaturePart", code.contains(signaturePart))
        }
        assertFalse("输入框组件不得引入内联 FontWeight", code.contains("fontWeight"))
    }
}
