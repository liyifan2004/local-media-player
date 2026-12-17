/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/folder/FolderControls.kt、FolderScreen.kt 与 strings_folder 中英资源
[OUTPUT]: 导出 FolderSortStateDescriptionTest（排序按钮当前字段与方向 stateDescription 的中英资源与源码门禁，2 个用例）
[POS]: test/ui/folder 的排序无障碍状态测试。锁定目录排序按钮随 uiState 播报当前排序字段与方向。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderSortStateDescriptionTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    private fun resDir(): File {
        val candidates = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        )
        return candidates.firstOrNull { File(it, "values").isDirectory && File(it, "values-en").isDirectory }
            ?: error("找不到 res 目录，当前目录：${workingDir.absolutePath}")
    }

    @Test
    fun sort_state_description_resources_exist_in_both_locales() {
        listOf("values" to "按", "values-en" to "Sorted by").forEach { (folder, expectedPrefix) ->
            val strings = File(resDir(), "$folder/strings_folder.xml").readText(Charsets.UTF_8)
            assertTrue(
                "$folder/strings_folder.xml 必须定义了带字段与方向占位的 folder_sort_state_description",
                strings.contains("<string name=\"folder_sort_state_description\">") &&
                    strings.contains("%1\$s") &&
                    strings.contains("%2\$s") &&
                    strings.contains(expectedPrefix),
            )
        }
    }

    @Test
    fun folder_sort_button_exposes_state_description_updated_with_ui_state() {
        val controls = codeOf("ui/folder/FolderControls.kt")
        assertTrue(
            "FolderControls 必须提供 sortStateDescription 组合函数并引用新资源",
            controls.contains("internal fun sortStateDescription(field: MediaSortField, direction: SortDirection): String") &&
                controls.contains("R.string.folder_sort_state_description") &&
                controls.contains("sortFieldLabelText(field)") &&
                controls.contains("sortDirectionLabelText(direction)"),
        )
        val screen = codeOf("ui/folder/FolderScreen.kt")
        assertTrue(
            "目录排序按钮必须根据 uiState.sortField/sortDirection 计算 stateDescription",
            screen.contains("val sortStateDescriptionText = sortStateDescription(") &&
                screen.contains("uiState.sortField") &&
                screen.contains("uiState.sortDirection") &&
                screen.contains("stateDescription = sortStateDescriptionText"),
        )
    }
}
