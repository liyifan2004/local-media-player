/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/folder/FolderScreen.kt、FolderContent.kt、FolderMediaItems.kt 源码
[OUTPUT]: 导出 FolderRenameFocusReturnTest（单条重命名弹窗关闭归还至实际挂载的行菜单触发 requester 的源码门禁，1 个用例）
[POS]: test/ui/folder 的目录单条重命名焦点归还门禁。防止单条重命名弹窗关闭时归还到未挂载的多选操作栏 requester。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderRenameFocusReturnTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun single_item_rename_returns_focus_to_actual_mounted_trigger_requester() {
        val screen = codeOf("ui/folder/FolderScreen.kt")
        assertTrue(
            "单条重命名入口必须记录实际触发 requester 并在弹窗关闭时归还",
            screen.contains("var singleItemRenameTriggerRequester by remember") &&
                screen.contains("singleItemRenameTriggerRequester = triggerRequester") &&
                screen.contains("returnFocusRequester = singleItemRenameTriggerRequester ?: selectionRenameFocusRequester") &&
                screen.contains("val onRequestRenameItem: (Long, FocusRequester) -> Unit"),
        )
        val content = codeOf("ui/folder/FolderContent.kt")
        assertTrue(
            "目录内容必须把行菜单触发 requester 透传给单条重命名回调",
            content.contains("onRequestRenameItem: (Long, FocusRequester) -> Unit") &&
                content.contains("onRequestRename = { trigger -> onRequestRenameItem(item.id, trigger) }"),
        )
        val items = codeOf("ui/folder/FolderMediaItems.kt")
        assertTrue(
            "行菜单必须把菜单关闭实际归还的触发 requester 传给重命名回调",
            items.contains("val menuReturnRequester = if (menuOpenedFromButton)") &&
                items.contains("onRequestRename(menuReturnRequester)"),
        )
    }
}
