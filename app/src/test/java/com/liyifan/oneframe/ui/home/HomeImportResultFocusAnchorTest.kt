/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner；依赖主源码 ui.home.resolveImportedTargetFolder、data.ImportedFolderEntity 与 ui/home/HomeScreen.kt 源码
[OUTPUT]: 导出 HomeImportResultFocusAnchorTest（导入结果保留空字符串根路径匹配「打开」目标的纯规则 1 个用例、HomeRoute 根路径匹配与文件夹弹窗旋转后回退持久锚点的源码门禁 1 个用例）
[POS]: test/ui/home 的导入结果与弹窗焦点门禁。锁定内部存储根路径导入后结果 Snackbar 可提供「打开」入口，并锁定文件夹弹窗关闭时优先实际触发 requester、旋转后临时 requester 丢失回退顶栏导入按钮持久锚点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeImportResultFocusAnchorTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun summary(id: Long, name: String, sourcePath: String): FolderSummary = FolderSummary(
        folder = ImportedFolderEntity(id = id, name = name, sourcePath = sourcePath, importedAt = 0L),
        videoCount = 0,
        audioCount = 0,
        subfolderCount = 0,
        totalSizeBytes = 0L,
        coverItems = emptyList(),
    )

    @Test
    fun imported_target_folder_keeps_empty_root_source_path_match() {
        val root = summary(id = 1L, name = "内部存储", sourcePath = "")
        val movies = summary(id = 2L, name = "Movies", sourcePath = "/storage/emulated/0/Movies")
        val folders = listOf(root, movies)

        assertEquals(root, resolveImportedTargetFolder(folders, listOf("")))
        assertEquals(root, resolveImportedTargetFolder(folders, listOf("/")))
        assertEquals(movies, resolveImportedTargetFolder(folders, listOf("/storage/emulated/0/Movies/")))
        assertNull(resolveImportedTargetFolder(folders, emptyList()))
        assertNull(resolveImportedTargetFolder(folders, listOf("/storage/emulated/0/Music")))
    }

    @Test
    fun home_route_matches_root_import_and_returns_folder_dialog_focus_to_persistent_anchor() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/home/HomeScreen.kt"
        }.readText(Charsets.UTF_8)
        val code = KotlinSourceScanner.maskNonCode(source)
        assertTrue(
            "导入结果目标解析必须委托 resolveImportedTargetFolder 且不预先过滤空路径",
            code.contains("resolveImportedTargetFolder(") &&
                code.contains("importResultSourcePaths.isNotEmpty() && targetFolder == null") &&
                !code.contains(".filter { path -> path.isNotEmpty() }"),
        )
        assertTrue(
            "文件夹弹窗关闭归还焦点必须优先实际触发 requester，缺失时回退持久锚点",
            code.contains("val folderDialogFallbackFocusRequester = remember { FocusRequester() }") &&
                code.contains("returnFocusRequester = folderDialogTriggerRequester ?: folderDialogFallbackFocusRequester") &&
                code.contains("folderDialogFallbackFocusRequester: FocusRequester? = null") &&
                code.contains("Modifier.focusRequester(folderDialogFallbackFocusRequester)"),
        )
        assertFalse(
            "不得在旋转重建后直接向丢失/失效的 folderDialogTriggerRequester 请求焦点",
            code.contains("returnFocusRequester = folderDialogTriggerRequester,"),
        )
    }
}
