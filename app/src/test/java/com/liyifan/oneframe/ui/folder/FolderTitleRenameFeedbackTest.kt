/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 data.MediaTitleRenameResult、domain.MediaTitleError、ui.folder.titleRenameErrorMessage 与 ui/folder/RenameMediaDialog.kt 源码
[OUTPUT]: 导出 FolderTitleRenameFeedbackTest（媒体显示标题更新结果文案映射测试与 RenameMediaDialog 错误态 polite liveRegion、弹窗窗口 LocalFocusManager 下沉源码门禁，5 个用例）
[POS]: ui/folder 的单元测试。锁定 Success 无错误、Invalid 映射标题校验文案、NotFound 与 Failure 映射可读中文提示，以及重命名弹窗错误态 liveRegion 附加方式。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import org.junit.Rule
import com.liyifan.oneframe.testing.DomainStringsTestRule
import com.liyifan.oneframe.data.MediaTitleRenameResult
import com.liyifan.oneframe.domain.MediaTitleError
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderTitleRenameFeedbackTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun success_result_has_no_error_message() {
        assertNull(titleRenameErrorMessage(MediaTitleRenameResult.Success))
    }

    @Test
    fun invalid_result_maps_title_error_messages() {
        assertEquals(
            "标题不能为空",
            titleRenameErrorMessage(MediaTitleRenameResult.Invalid(MediaTitleError.EMPTY)),
        )
        assertEquals(
            "标题不能超过 80 个字",
            titleRenameErrorMessage(MediaTitleRenameResult.Invalid(MediaTitleError.TOO_LONG)),
        )
        assertEquals(
            "标题不能包含控制字符",
            titleRenameErrorMessage(MediaTitleRenameResult.Invalid(MediaTitleError.INVALID_CHARACTER)),
        )
    }

    @Test
    fun not_found_and_failure_map_readable_messages() {
        assertEquals("该媒体已不在媒体库中", titleRenameErrorMessage(MediaTitleRenameResult.NotFound))
        assertEquals("标题更新失败，请重试", titleRenameErrorMessage(MediaTitleRenameResult.Failure))
    }

    @Test
    fun rename_dialog_error_message_uses_merged_polite_live_region() {
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(
            File(System.getProperty("user.dir") ?: ".").absoluteFile,
        )
        val code = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/RenameMediaDialog.kt"
        }.let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }
        assertTrue(
            "RenameMediaDialog 错误态必须附加 mergeDescendants polite liveRegion 且不重复播报",
            Regex(
                """if \(errorMessage != null\) \{\s*Modifier\.semantics\(mergeDescendants = true\) \{\s*liveRegion = LiveRegionMode\.Polite\s*\}""",
            ).containsMatchIn(code) &&
                Regex("""liveRegion = LiveRegionMode\.""").findAll(code).count() == 1,
        )
    }

    @Test
    fun rename_dialog_uses_dialog_window_focus_manager_inside_dialog_lambdas() {
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(
            File(System.getProperty("user.dir") ?: ".").absoluteFile,
        )
        val code = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/RenameMediaDialog.kt"
        }.let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }
        val dialogIndex = code.indexOf("AppAlertDialog(")
        assertTrue("应找到 AppAlertDialog 调用", dialogIndex >= 0)
        assertFalse(
            "不得在 AppAlertDialog 之外（父窗口）读取 LocalFocusManager.current",
            code.substring(0, dialogIndex).contains("LocalFocusManager.current"),
        )
        val textStart = code.indexOf("text = {", dialogIndex)
        val confirmStart = code.indexOf("confirmButton = {", dialogIndex)
        val confirmEnd = code.indexOf("dismissButton = {", confirmStart)
        assertTrue("应找到 text 与 confirmButton 内容 lambda", textStart >= 0 && confirmStart > textStart && confirmEnd > confirmStart)
        assertTrue(
            "清焦与兜底移焦必须在弹窗内容 lambda 内经弹窗窗口焦点管理器执行",
            code.substring(textStart, confirmStart).contains("val dialogFocusManager = LocalFocusManager.current") &&
                code.substring(confirmStart, confirmEnd).contains("val dialogFocusManager = LocalFocusManager.current") &&
                code.contains("dialogFocusManager.clearFocus()") &&
                code.contains("dialogFocusManager.moveFocus(FocusDirection.Next)"),
        )
    }
}
