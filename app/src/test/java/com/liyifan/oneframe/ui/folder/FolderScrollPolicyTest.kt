/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.folder.shouldApplyFolderScroll
[OUTPUT]: 导出 FolderScrollPolicyTest（scrollKey 实际变化判定纯规则与滚动恢复源码门禁 2 个用例）
[POS]: test/ui/folder 的滚动恢复规则测试。锁定仅 scrollKey 变化时滚动、配置重建由 LazyState Saver 恢复并持续经 snapshotFlow 写回滚动记忆。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FolderScrollPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    @Test
    fun scroll_applies_only_when_scroll_key_changes() {
        assertFalse(shouldApplyFolderScroll(restoredKey = "grid:Movies", nextKey = "grid:Movies"))
        assertTrue(shouldApplyFolderScroll(restoredKey = "grid:Movies", nextKey = "list:Movies"))
        assertTrue(shouldApplyFolderScroll(restoredKey = "grid:Movies", nextKey = "grid:Movies/search"))
    }

    @Test
    fun folder_content_persists_scroll_continuously_and_skips_same_key_scroll() {
        val sources = KotlinSourceScanner.kotlinSources(mainJavaDir)
        val content = sources.first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/FolderContent.kt"
        }.readText(Charsets.UTF_8)
        val code = KotlinSourceScanner.maskNonCode(content)
        assertTrue("网格与列表都必须使用 rememberSaveable 记住已应用的 scrollKey", code.contains("rememberSaveable"))
        assertTrue("滚动前必须判断 scrollKey 是否实际变化", code.contains("shouldApplyFolderScroll(restoredScrollKey, scrollKey)"))
        assertTrue("滚动位置必须持续经 snapshotFlow 写回", code.contains("snapshotFlow"))
        assertTrue("网格与列表都必须写回带 key 的滚动快照", code.contains("saveScrollForComposition(scrollKey"))
        assertFalse("不得用 DisposableEffect 依赖旧 key 的 onDispose 覆盖滚动记忆", code.contains("DisposableEffect"))

        val screen = sources.first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/FolderScreen.kt"
        }.readText(Charsets.UTF_8)
        assertTrue(
            "FolderScreen 必须把 scrollKey 传给 saveScroll 并写入 FolderScrollMemory",
            screen.contains("val saveScroll: (String, Int, Int) -> Unit") &&
                screen.contains("scrollMemory.put(key, index, offset)"),
        )
    }
}
