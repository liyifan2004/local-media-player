/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner、ui.graphics.Color 与 ui.theme.MediaOverlayTokens；依赖主源码 ui.components.shouldDrawTrackOverlay、resolveProgressBoundaryX、clampProgressSeparatorLeft
[OUTPUT]: 导出 MediaBadgesTest（透明叠加轨不绘制、同色叠加轨不绘制避免双重轨道、异色叠加轨绘制、分隔带边界 LTR/RTL 镜像、分隔带左侧居中夹取与 AppLinearProgress RTL 接线源码门禁，6 个用例）
[POS]: test/ui/components 的线性进度条纯逻辑单测。锁定 PlaybackProgressBar 传同色 ProgressTrack 时只绘制单层底轨防止半透明叠加变深，并锁定 AppLinearProgress 双色分隔带在 RTL 下与填充段同源镜像、居中且不溢出。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.ui.graphics.Color
import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaBadgesTest {
    @Test
    fun transparent_overlay_is_not_drawn() {
        assertFalse(shouldDrawTrackOverlay(MediaOverlayTokens.ProgressTrack, Color.Transparent))
    }

    @Test
    fun overlay_matching_track_color_is_not_drawn_to_avoid_double_track() {
        assertFalse(
            shouldDrawTrackOverlay(
                trackColor = MediaOverlayTokens.ProgressTrack,
                trackOverlayColor = MediaOverlayTokens.ProgressTrack,
            ),
        )
    }

    @Test
    fun distinct_overlay_color_is_drawn() {
        assertTrue(
            shouldDrawTrackOverlay(
                trackColor = Color.Black,
                trackOverlayColor = MediaOverlayTokens.ProgressTrack,
            ),
        )
    }

    @Test
    fun separator_boundary_follows_layout_direction() {
        assertEquals(80f, resolveProgressBoundaryX(widthPx = 320f, fraction = 0.25f, isRtl = false), 0.001f)
        assertEquals(240f, resolveProgressBoundaryX(widthPx = 320f, fraction = 0.25f, isRtl = true), 0.001f)
        assertEquals(160f, resolveProgressBoundaryX(widthPx = 320f, fraction = 0.5f, isRtl = true), 0.001f)
        assertEquals(0f, resolveProgressBoundaryX(widthPx = 320f, fraction = 1f, isRtl = true), 0.001f)
        assertEquals(320f, resolveProgressBoundaryX(widthPx = 320f, fraction = 0f, isRtl = true), 0.001f)
    }

    @Test
    fun separator_left_centers_on_boundary_and_clamps_to_track() {
        assertEquals(78.5f, clampProgressSeparatorLeft(boundaryX = 80f, widthPx = 320f, separatorWidthPx = 3f), 0.001f)
        assertEquals(0f, clampProgressSeparatorLeft(boundaryX = 0.5f, widthPx = 320f, separatorWidthPx = 3f), 0.001f)
        assertEquals(317f, clampProgressSeparatorLeft(boundaryX = 319.5f, widthPx = 320f, separatorWidthPx = 3f), 0.001f)
        assertEquals(0f, clampProgressSeparatorLeft(boundaryX = 10f, widthPx = 2f, separatorWidthPx = 3f), 0.001f)
    }

    @Test
    fun linear_progress_reads_layout_direction_and_uses_shared_separator_rules() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/components/MediaBadges.kt" }
        val code = KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
        assertTrue(
            "AppLinearProgress 必须读取 LocalLayoutDirection 判断 RTL",
            code.contains("import androidx.compose.ui.platform.LocalLayoutDirection") &&
                code.contains("import androidx.compose.ui.unit.LayoutDirection") &&
                code.contains("LocalLayoutDirection.current == LayoutDirection.Rtl"),
        )
        assertTrue(
            "分隔带边界必须经 resolveProgressBoundaryX 与填充段同源计算并忽略旧固定左侧公式",
            code.contains("resolveProgressBoundaryX(") &&
                code.contains("clampProgressSeparatorLeft(") &&
                !code.contains("val boundary = size.width * clamped"),
        )
    }
}
