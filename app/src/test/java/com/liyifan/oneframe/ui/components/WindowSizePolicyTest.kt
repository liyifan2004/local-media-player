/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.components（appWindowSize、AppWindowSize）、domain（ScreenLayoutPolicy、ScreenWidthClass）与 ui.player.isCompactDeviceConfiguration
[OUTPUT]: 导出 WindowSizePolicyTest（分屏/自由窗口/折叠屏尺寸分级纯规则测试与 ui 尺寸读取收敛源码门禁）
[POS]: test/ui/components 的窗口尺寸来源测试。锁定分屏单侧窄窗、自由窗口实测宽高、折叠屏折叠/展开切换的宽度分级、横竖屏与最短边判定，并扫描 ui/ 禁止在 AppWindowSize.kt 之外直接读取 screenWidthDp/screenHeightDp。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.ScreenWidthClass
import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.ui.player.isCompactDeviceConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WindowSizePolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    @Test
    fun split_screen_panes_are_classified_by_window_width() {
        val portraitPane = appWindowSize(widthDp = 360, heightDp = 780)
        assertEquals(ScreenWidthClass.COMPACT, portraitPane.widthClass)
        assertFalse(portraitPane.isLandscape)
        assertTrue(portraitPane.isPortrait)
        assertTrue(isCompactDeviceConfiguration(portraitPane.widthDp, portraitPane.heightDp))

        val topBottomPane = appWindowSize(widthDp = 780, heightDp = 360)
        assertEquals(ScreenWidthClass.MEDIUM, topBottomPane.widthClass)
        assertTrue(topBottomPane.isLandscape)
        assertEquals(360f, topBottomPane.shorterSideDp, 0.001f)
        assertTrue(isCompactDeviceConfiguration(topBottomPane.widthDp, topBottomPane.heightDp))
    }

    @Test
    fun freeform_window_uses_measured_window_bounds() {
        val wideFreeform = appWindowSize(widthDp = 900, heightDp = 600)
        assertEquals(ScreenWidthClass.EXPANDED, wideFreeform.widthClass)
        assertTrue(wideFreeform.isLandscape)
        assertEquals(600f, wideFreeform.shorterSideDp, 0.001f)
        assertFalse(isCompactDeviceConfiguration(wideFreeform.widthDp, wideFreeform.heightDp))
        assertEquals(840, ScreenLayoutPolicy.contentMaxWidthDp(wideFreeform.widthDp))

        val narrowFreeform = appWindowSize(widthDp = 480, heightDp = 640)
        assertEquals(ScreenWidthClass.COMPACT, narrowFreeform.widthClass)
        assertTrue(narrowFreeform.isPortrait)
        assertTrue(isCompactDeviceConfiguration(narrowFreeform.widthDp, narrowFreeform.heightDp))
    }

    @Test
    fun foldable_switches_class_between_folded_and_unfolded() {
        val folded = appWindowSize(widthDp = 344, heightDp = 882)
        assertEquals(ScreenWidthClass.COMPACT, folded.widthClass)
        assertTrue(folded.isPortrait)

        val unfolded = appWindowSize(widthDp = 720, heightDp = 344)
        assertEquals(ScreenWidthClass.MEDIUM, unfolded.widthClass)
        assertTrue(unfolded.isLandscape)
        assertEquals(344f, unfolded.shorterSideDp, 0.001f)
        assertFalse(isCompactDeviceConfiguration(unfolded.widthDp, unfolded.heightDp))
    }

    @Test
    fun width_class_and_shorter_side_match_screen_layout_policy_breakpoints() {
        val samples = listOf(
            320 to 720,
            599 to 400,
            600 to 840,
            839 to 400,
            840 to 600,
            1280 to 800,
        )
        samples.forEach { (widthDp, heightDp) ->
            val size = appWindowSize(widthDp, heightDp)
            assertEquals(ScreenLayoutPolicy.widthClass(widthDp.toFloat()), size.widthClass)
            assertEquals(ScreenLayoutPolicy.isLandscape(widthDp.toFloat(), heightDp.toFloat()), size.isLandscape)
            assertEquals(minOf(widthDp, heightDp).toFloat(), size.shorterSideDp, 0.001f)
        }
    }

    @Test
    fun ui_screen_size_reads_converge_to_app_window_size() {
        val allowedPath = "ui/components/AppWindowSize.kt"
        val violations = KotlinSourceScanner.kotlinSources(mainJavaDir).flatMap { file ->
            val path = KotlinSourceScanner.relativePath(file, mainJavaDir)
            if (!path.startsWith("ui/") || path == allowedPath) return@flatMap emptyList()
            val code = KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
            code.lineSequence().mapIndexedNotNull { index, line ->
                if (line.contains("screenWidthDp") || line.contains("screenHeightDp")) {
                    "$path:${index + 1}: ${line.trim()}"
                } else {
                    null
                }
            }.toList()
        }
        assertTrue(
            "ui/ 屏幕尺寸读取必须收敛到 AppWindowSize.kt，禁止直接读 screenWidthDp/screenHeightDp：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }
}
