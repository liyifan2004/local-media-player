/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.components.SemanticProgressThrottle、clampSeekBubbleOffset、resolveSeekBubbleFraction、resolveSeekStepMs、seekStepLabelSeconds、clampSetProgressFraction、seekRelativeTargetPositionMs 与 ui.theme.AppComponentTokens
[OUTPUT]: 导出 PlayerSeekBarSemanticsTest（TalkBack 语义进度 1 秒节流边界、拖动实时更新、松手恢复节流、气泡偏移夹取、RTL 气泡分数镜像与滑块位置一致、步长解析与秒数文案、setProgress 分数夹取、相对跳转位置夹取、时长未知时状态描述资源与隐藏无效无障碍语义/动作源码门禁、SetProgress/动态动作/RTL 气泡接线源码门禁 12 个用例）
[POS]: test/ui/components 的进度条纯逻辑单测。锁定语义进度节流在非拖动时按 1 秒差值更新、拖动时实时更新、气泡在两端不溢出进度条且 RTL 下跟随镜像后的滑块物理位置，以及标准 SetProgress 语义、按键盘步长动态本地化文案的自定义动作与时长未知时无虚假进度语义/动作的边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlayerSeekBarSemanticsTest {
    @Test
    fun initial_position_is_returned_unchanged() {
        val throttle = SemanticProgressThrottle(initialPositionMs = 5_000L, initialScrubbing = false)
        assertEquals(5_000L, throttle.update(5_400L, isScrubbing = false))
    }

    @Test
    fun non_scrubbing_updates_after_one_second_delta() {
        val throttle = SemanticProgressThrottle(initialPositionMs = 0L, initialScrubbing = false)
        assertEquals(0L, throttle.update(999L, isScrubbing = false))
        assertEquals(1_000L, throttle.update(1_000L, isScrubbing = false))
    }

    @Test
    fun scrubbing_updates_immediately_and_releases_after_stop() {
        val throttle = SemanticProgressThrottle(initialPositionMs = 0L, initialScrubbing = false)
        assertEquals(1_250L, throttle.update(1_250L, isScrubbing = true))
        assertEquals(1_300L, throttle.update(1_300L, isScrubbing = true))
        assertEquals(1_700L, throttle.update(1_700L, isScrubbing = false))
        assertEquals(1_700L, throttle.update(2_100L, isScrubbing = false))
    }

    @Test
    fun bubble_offset_clamps_to_track_bounds() {
        fun assertOffset(expected: Float, actual: Float) {
            assertEquals(expected.toDouble(), actual.toDouble(), 0.001)
        }
        assertOffset(0f, clampSeekBubbleOffset(barWidthPx = 320f, bubbleWidthPx = 80f, fraction = 0f))
        assertOffset(
            120f,
            clampSeekBubbleOffset(barWidthPx = 320f, bubbleWidthPx = 80f, fraction = 0.5f),
        )
        assertOffset(
            240f,
            clampSeekBubbleOffset(barWidthPx = 320f, bubbleWidthPx = 80f, fraction = 1f),
        )
        assertOffset(
            0f,
            clampSeekBubbleOffset(barWidthPx = 60f, bubbleWidthPx = 80f, fraction = 0.5f),
        )
    }

    @Test
    fun bubble_fraction_mirrors_in_rtl() {
        assertEquals(0.25f, resolveSeekBubbleFraction(0.25f, isRtl = false), 0f)
        assertEquals(0.75f, resolveSeekBubbleFraction(0.25f, isRtl = true), 0f)
        assertEquals(0.5f, resolveSeekBubbleFraction(0.5f, isRtl = true), 0f)
        assertEquals(0f, resolveSeekBubbleFraction(1f, isRtl = true), 0f)
        assertEquals(1f, resolveSeekBubbleFraction(0f, isRtl = true), 0f)
    }

    @Test
    fun rtl_bubble_center_matches_thumb_position() {
        val width = 400f
        val bubbleWidth = 80f
        listOf(0.25f, 0.5f, 0.75f).forEach { fraction ->
            listOf(false, true).forEach { isRtl ->
                val mirroredFraction = resolveSeekBubbleFraction(fraction, isRtl = isRtl)
                val offset = clampSeekBubbleOffset(
                    barWidthPx = width,
                    bubbleWidthPx = bubbleWidth,
                    fraction = mirroredFraction,
                )
                val bubbleCenter = offset + bubbleWidth / 2f
                val thumbX = if (isRtl) width * (1f - fraction) else width * fraction
                assertEquals(
                    "RTL=$isRtl fraction=$fraction 时气泡中心必须与滑块 x 对齐",
                    thumbX.toDouble(),
                    bubbleCenter.toDouble(),
                    0.001,
                )
            }
        }
    }

    @Test
    fun scrub_bubble_tokens_remain_minimum_widths() {
        assertTrue(AppComponentTokens.ScrubBubbleWidth.value >= 76f)
        assertTrue(AppComponentTokens.ScrubBubblePreviewWidth.value >= 188f)
        assertTrue(AppComponentTokens.ProgressSeparatorWidth.value >= 1f)
    }

    @Test
    fun seek_step_resolution_and_label_seconds_follow_configured_value() {
        assertEquals(10_000L, resolveSeekStepMs(0L))
        assertEquals(10_000L, resolveSeekStepMs(-5_000L))
        assertEquals(15_000L, resolveSeekStepMs(15_000L))
        assertEquals(10, seekStepLabelSeconds(10_000L))
        assertEquals(5, seekStepLabelSeconds(5_000L))
        assertEquals(15, seekStepLabelSeconds(15_000L))
        assertEquals(1, seekStepLabelSeconds(200L))
    }

    @Test
    fun set_progress_fraction_clamps_nan_and_out_of_range_values() {
        assertEquals(0f, clampSetProgressFraction(Float.NaN), 0f)
        assertEquals(0f, clampSetProgressFraction(-0.4f), 0f)
        assertEquals(1f, clampSetProgressFraction(1.8f), 0f)
        assertEquals(0.35f, clampSetProgressFraction(0.35f), 0f)
    }

    @Test
    fun relative_seek_target_clamps_to_duration_and_rejects_unknown_duration() {
        assertNull(seekRelativeTargetPositionMs(positionMs = 1_000L, deltaMs = 5_000L, durationMs = 0L))
        assertNull(seekRelativeTargetPositionMs(positionMs = 1_000L, deltaMs = 5_000L, durationMs = -1L))
        assertEquals(
            0L,
            seekRelativeTargetPositionMs(positionMs = 1_000L, deltaMs = -10_000L, durationMs = 60_000L),
        )
        assertEquals(
            60_000L,
            seekRelativeTargetPositionMs(positionMs = 58_000L, deltaMs = 10_000L, durationMs = 60_000L),
        )
        assertEquals(
            27_500L,
            seekRelativeTargetPositionMs(positionMs = 20_000L, deltaMs = 7_500L, durationMs = 60_000L),
        )
    }

    @Test
    fun seek_bar_exposes_set_progress_and_localized_dynamic_step_actions() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/components/PlayerSeekBar.kt" }
        val code = KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
        assertTrue(
            "PlayerSeekBar 必须声明标准 setProgress 语义动作并回调 seek",
            code.contains("setProgress {") && code.contains("seekToFraction(requestedFraction)"),
        )
        assertTrue(
            "自定义前后动作文案必须按 keyboardSeekStepMs 的秒数动态本地化",
            code.contains("R.string.components_seek_back_format") &&
                code.contains("R.string.components_seek_forward_format") &&
                code.contains("seekStepLabelSeconds(keyboardSeekStepMs)"),
        )
        assertTrue(
            "自定义前后动作步长必须取解析后的 keyboardStepMs，不得写死 10 秒",
            code.contains("seekRelative(-keyboardStepMs)") &&
                code.contains("seekRelative(keyboardStepMs)") &&
                !code.contains("seekRelative(-10_000L)") &&
                !code.contains("seekRelative(10_000L)"),
        )
        assertTrue(
            "保留语义状态描述与 1 秒节流",
            code.contains("SemanticProgressThrottle(") &&
                code.contains("stateDescription = seekStateFormat.format("),
        )
        assertFalse(
            "不得重新使用硬编码 10 秒动作文案资源",
            code.contains("R.string.components_seek_back_10s") ||
                code.contains("R.string.components_seek_forward_10s"),
        )
    }

    @Test
    fun seek_bar_hides_progress_semantics_and_actions_when_duration_unknown() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/components/PlayerSeekBar.kt" }
        val code = KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
        assertTrue(
            "时长未知状态描述必须复用中英 player_time_unknown 资源",
            code.contains("R.string.player_time_unknown") &&
                code.contains("val unknownDurationLabel = stringResource(R.string.player_time_unknown)") &&
                code.contains("if (hasKnownDuration) formatPlaybackTime(durationMs) else unknownDurationLabel"),
        )
        val guardStart = code.indexOf("if (hasKnownDuration) {")
        val guardEnd = code.indexOf(".pointerInput(isRtl)", guardStart)
        val guardedBlock = if (guardStart >= 0 && guardEnd > guardStart) {
            code.substring(guardStart, guardEnd)
        } else {
            ""
        }
        assertTrue(
            "progressBarRangeInfo、setProgress 与四个自定义动作必须仅在时长已知时设置",
            guardedBlock.contains("progressBarRangeInfo = ProgressBarRangeInfo(semanticFraction, 0f..1f)") &&
                guardedBlock.contains("setProgress {") &&
                guardedBlock.contains("customActions = listOf(") &&
                guardedBlock.contains("CustomAccessibilityAction(seekBackLabel) { seekRelative(-keyboardStepMs) }") &&
                guardedBlock.contains("CustomAccessibilityAction(seekToEndLabel) { seekRelative(durationMs) }"),
        )
        assertFalse(
            "时长未知时不得保留必然返回 false 的无障碍动作",
            code.contains("if (durationMs <= 0L) false else seekRelative"),
        )
        val chineseStrings = File(mainJavaDir, "../res/values/strings_player.xml").readText(Charsets.UTF_8)
        val englishStrings = File(mainJavaDir, "../res/values-en/strings_player.xml").readText(Charsets.UTF_8)
        assertTrue(
            "中英资源必须包含 player_time_unknown",
            chineseStrings.contains("<string name=\"player_time_unknown\">时长未知</string>") &&
                englishStrings.contains("<string name=\"player_time_unknown\">Duration unknown</string>"),
        )
    }

    @Test
    fun seek_bubble_mirrors_fraction_before_clamping() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/components/PlayerSeekBar.kt" }
        val code = KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
        assertTrue(
            "拖动气泡必须把逻辑分数经 resolveSeekBubbleFraction 按布局方向镜像后再传入 clampSeekBubbleOffset",
            code.contains("internal fun resolveSeekBubbleFraction(") &&
                code.contains("): Float = if (isRtl) 1f - fraction else fraction") &&
                code.contains("fraction = resolveSeekBubbleFraction(fraction, isRtl),"),
        )
    }
}
