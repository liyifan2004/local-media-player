/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner 与主源码 ui.folder.shouldStackFolderMediaRowActions
[OUTPUT]: 导出 FolderRowLayoutPolicyTest（目录媒体列表行紧凑阈值委托共享 MediaRowStackPolicy 的纯规则与源码门禁，2 个用例）
[POS]: test/ui/folder 的列表行自适应测试。锁定目录行包装规则与 MediaRowStackPolicy 在 308dp 与 1.3 字体倍率边界一致，且页面不再保留私有阈值副本。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FolderRowLayoutPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    @Test
    fun row_stacks_actions_below_width_threshold() {
        assertTrue(shouldStackFolderMediaRowActions(availableWidthDp = 307.9f, fontScale = 1f))
        assertFalse(shouldStackFolderMediaRowActions(availableWidthDp = 308f, fontScale = 1f))
        assertFalse(shouldStackFolderMediaRowActions(availableWidthDp = 360f, fontScale = 1f))
    }

    @Test
    fun row_stacks_actions_at_large_font_scale() {
        assertTrue(shouldStackFolderMediaRowActions(availableWidthDp = 600f, fontScale = 1.3f))
        assertFalse(shouldStackFolderMediaRowActions(availableWidthDp = 600f, fontScale = 1.29f))
        val code = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/FolderMediaItems.kt" }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }
        assertTrue(
            "目录行紧凑规则必须委托共享 MediaRowStackPolicy",
            code.contains("MediaRowStackPolicy.shouldStackActions("),
        )
        assertFalse(
            "目录文件不得保留私有阈值副本",
            code.contains("CompactRowWidthThreshold") || code.contains("LargeFontScaleThreshold"),
        )
    }
}
