/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test.testing.KotlinSourceScanner；依赖主源码 ui.player（resolveReenterUrlSubmit、ReenterUrlSubmitDecision）与 domain.NetworkUrlError
[OUTPUT]: 导出 PlayerReenterUrlSubmitPolicyTest（重新输入链接 IME 完成判定纯规则、非法保留焦点/播报错误、内联错误 polite liveRegion 与弹窗窗口焦点管理器经 text lambda/holder 下沉源码门禁）
[POS]: test/ui/player 的重新输入链接弹窗提交规则单元测试。锁定非法或空白链接不提交且保留焦点并播报错误，仅合法链接清焦点提交，且焦点操作只作用于弹窗窗口焦点树。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.NetworkUrlError
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerReenterUrlSubmitPolicyTest {
    @Test
    fun valid_https_url_submits_and_invalid_input_reports_specific_error() {
        assertEquals(
            ReenterUrlSubmitDecision.Submit,
            resolveReenterUrlSubmit("https://example.com/video.mp4"),
        )
        assertEquals(
            ReenterUrlSubmitDecision.Submit,
            resolveReenterUrlSubmit("  https://example.com/a.mp3?x=1  "),
        )
        assertEquals(
            ReenterUrlSubmitDecision.Invalid(NetworkUrlError.EMPTY),
            resolveReenterUrlSubmit(""),
        )
        assertEquals(
            ReenterUrlSubmitDecision.Invalid(NetworkUrlError.EMPTY),
            resolveReenterUrlSubmit("   "),
        )
        assertEquals(
            ReenterUrlSubmitDecision.Invalid(NetworkUrlError.INSECURE_SCHEME),
            resolveReenterUrlSubmit("http://example.com/video.mp4"),
        )
        assertEquals(
            ReenterUrlSubmitDecision.Invalid(NetworkUrlError.MISSING_HOST),
            resolveReenterUrlSubmit("https://"),
        )
        assertEquals(
            ReenterUrlSubmitDecision.Invalid(NetworkUrlError.INVALID_FORMAT),
            resolveReenterUrlSubmit("not a url"),
        )
    }

    @Test
    fun dialog_keeps_focus_and_announces_error_on_invalid_ime_done() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val route = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerRoute.kt").readText(Charsets.UTF_8),
        )
        assertFalse(
            "IME 完成不得无条件先 clearFocus",
            Regex("""onDone\s*=\s*\{\s*focusManager\.clearFocus\(\)""").containsMatchIn(route),
        )
        val doneBlock = route.substringAfter("onDone = {").substringBefore("},", missingDelimiterValue = "")
        assertTrue(
            "IME 完成必须经纯规则判定提交或保留焦点",
            doneBlock.contains("resolveReenterUrlSubmit(url)"),
        )
        val submitBranch = route.substringAfter("ReenterUrlSubmitDecision.Submit ->")
            .substringBefore("is ReenterUrlSubmitDecision.Invalid", missingDelimiterValue = "")
        assertTrue(
            "仅合法链接清焦点并提交",
            submitBranch.indexOf("focusManager.clearFocus()") in 0 until submitBranch.indexOf("onConfirm(trimmed)"),
        )
        val invalidBranch = route.substringAfter("is ReenterUrlSubmitDecision.Invalid ->")
        assertTrue(
            "非法链接必须标记错误并 live 播报提示",
            invalidBranch.contains("submitAttempted = true") &&
                invalidBranch.contains("view.announceForAccessibility(message)") &&
                !invalidBranch.substringBefore("}").contains("focusManager.clearFocus()"),
        )
        assertTrue(
            "校验错误时输入框必须声明 mergeDescendants polite liveRegion 实时播报内联错误",
            Regex(
                """if \(validation != null\) \{\s*Modifier\.semantics\(mergeDescendants = true\) \{\s*liveRegion = LiveRegionMode\.Polite\s*\}\s*\} else \{\s*Modifier\s*\}""",
            ).containsMatchIn(route),
        )
    }

    @Test
    fun reenter_dialog_uses_dialog_window_focus_manager_via_text_lambda_holder() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val route = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerRoute.kt").readText(Charsets.UTF_8),
        )
        val dialog = route.substringAfter("private fun ReenterExternalUrlDialog")
        val beforeDialogCall = dialog.substringBefore("AppAlertDialog(")
        assertFalse(
            "ReenterExternalUrlDialog 顶部不得从父窗口读取 LocalFocusManager.current",
            beforeDialogCall.contains("LocalFocusManager.current"),
        )
        assertTrue(
            "父组合的初始聚焦失败兜底经 holder 获取弹窗窗口焦点管理器",
            beforeDialogCall.contains("val dialogFocusManagerHolder = remember { DialogFocusManagerHolder() }") &&
                beforeDialogCall.contains("dialogFocusManagerHolder.focusManager") &&
                beforeDialogCall.contains("moveFocusOrClear()"),
        )
        val textLambda = dialog.substringAfter("text = {").substringBefore("confirmButton = {")
        assertTrue(
            "LocalFocusManager.current 下沉到 AppAlertDialog 的 text 内容 lambda 并经 SideEffect 写入 holder",
            textLambda.contains("val focusManager = LocalFocusManager.current") &&
                textLambda.contains("SideEffect { dialogFocusManagerHolder.focusManager = focusManager }") &&
                textLambda.contains("focusManager.clearFocus()"),
        )
        assertTrue(
            "仅操作弹窗窗口焦点树的 holder 类型存在",
            route.contains("private class DialogFocusManagerHolder") &&
                route.contains("var focusManager: FocusManager? = null"),
        )
    }
}
