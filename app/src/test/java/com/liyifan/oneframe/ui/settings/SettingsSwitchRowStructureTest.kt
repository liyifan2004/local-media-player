/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing/KotlinSourceScanner；读取 ui/settings/SettingsComponents.kt
[OUTPUT]: 导出 SettingsSwitchRowStructureTest（SwitchRow 整行热区位于 padding 之前 1 个用例）
[POS]: test/ui/settings 的开关行触控热区门禁。防止垂直内边距缩在 toggleable 前导致热区不足 48dp。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SettingsSwitchRowStructureTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    @Test
    fun switch_row_toggleable_wraps_vertical_padding() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/settings/SettingsComponents.kt" }
            .readText(Charsets.UTF_8)
        val start = source.indexOf("internal fun SwitchRow(")
        val end = source.indexOf("@Composable", start + 1).let { if (it < 0) source.length else it }
        val block = source.substring(start, end)
        val toggleIndex = block.indexOf(".toggleable(")
        val paddingIndex = block.indexOf(".padding(vertical = Spacing.s4)")
        assertTrue("SwitchRow 必须存在 toggleable 与垂直内边距", toggleIndex >= 0 && paddingIndex >= 0)
        assertTrue("SwitchRow 必须先 heightIn 再 toggleable 再 padding", toggleIndex < paddingIndex)
        assertTrue(block.contains("heightIn(min = AppSettingsLayout.entryRowMinHeight)"))
    }
}
