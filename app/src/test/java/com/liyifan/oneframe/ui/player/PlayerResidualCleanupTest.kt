/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/player 全部 Kotlin 源码（排除 PlayerScreenRecording.kt）
[OUTPUT]: 导出 PlayerResidualCleanupTest（TopBarOverlay/PlayerBottomControls 无死参数与兼容抑制、PlayerTopBarOverlay/PlayerBottomControls/PlayerBottomControlsLive 的 modifier 位于可选参数首位、ui/player 反馈与动效延迟统一引用 InteractionTiming 且无裸 delay 数字常量，3 个用例）
[POS]: test/ui/player 的播放器残余清单项门禁。经 KotlinSourceScanner 遮蔽注释与字符串后锁定死参数清理、modifier 参数顺序与交互时长 token 单一真相源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlayerResidualCleanupTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(relativePath: String): String {
        if (relativePath == "ui/player/PlayerScreenLayout.kt") {
            return KotlinSourceScanner.playerScreenLayoutSource(mainJavaDir, mask = false)
        }
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码：$relativePath", file.isFile)
        return file.readText(Charsets.UTF_8)
    }

    private fun source(relativePath: String): String = KotlinSourceScanner.maskNonCode(rawSource(relativePath))

    @Test
    fun top_bar_and_bottom_controls_remove_dead_parameters() {
        val topBarControls = source("ui/player/PlayerTopBarControls.kt")
        val topBar = topBarControls.substringAfter("fun TopBarOverlay(").substringBefore(") {")
        assertFalse(
            "TopBarOverlay 不得保留 @Suppress UNUSED_PARAMETER 兼容参数",
            topBar.contains("Suppress") || topBar.contains("UNUSED_PARAMETER"),
        )
        listOf(
            "hasActiveTimer",
            "onTimerClick",
            "onCycleResize",
            "onTracksClick",
            "showQueue",
            "onQueueClick",
            "onOpenDirectory",
            "showDirectory",
        ).forEach { dead ->
            assertFalse("TopBarOverlay 不得保留未使用参数 $dead", topBar.contains(dead))
        }
        val controls = source("ui/player/PlayerControls.kt")
        val bottom = controls.substringAfter("fun PlayerBottomControls(").substringBefore(") {")
        assertFalse(
            "PlayerBottomControls 不得保留亮度兼容参数与 @Suppress",
            bottom.contains("UNUSED_PARAMETER") ||
                bottom.contains("brightnessValue") ||
                bottom.contains("onBrightnessClick"),
        )
        val overlays = source("ui/player/PlayerOverlays.kt")
        assertFalse(
            "PlayerTopBarOverlay 调 TopBarOverlay 不得再传递已删除参数",
            overlays.contains("onOpenDirectory =") || overlays.contains("showDirectory ="),
        )
    }

    @Test
    fun player_controls_place_modifier_first_among_optional_parameters() {
        val controls = source("ui/player/PlayerControls.kt")
        val bottom = controls.substringAfter("fun PlayerBottomControls(").substringBefore(") {")
        val bottomModifier = bottom.indexOf("modifier: Modifier = Modifier,")
        assertTrue("PlayerBottomControls 必须声明 modifier 可选参数", bottomModifier > 0)
        assertTrue(
            "PlayerBottomControls 的 modifier 必须位于首个可选参数位置",
            bottomModifier < bottom.indexOf("onScrubCancel: () -> Unit = {},") &&
                bottomModifier < bottom.indexOf("onLockClick: () -> Unit = {},") &&
                bottomModifier < bottom.indexOf("darkOverlay: Boolean = true,"),
        )
        val live = controls.substringAfter("internal fun PlayerBottomControlsLive(").substringBefore(") {")
        val liveModifier = live.indexOf("modifier: Modifier = Modifier,")
        assertTrue(
            "PlayerBottomControlsLive 的 modifier 必须紧接必填参数并位于首个可选参数位置",
            liveModifier > 0 &&
                liveModifier < live.indexOf("onScrubCancel: () -> Unit = {},") &&
                liveModifier < live.indexOf("onLockClick: () -> Unit = {},"),
        )
        val overlays = source("ui/player/PlayerOverlays.kt")
        val topBar = overlays
            .substringAfter("internal fun BoxScope.PlayerTopBarOverlay(")
            .substringBefore(") {")
        val topBarModifier = topBar.indexOf("modifier: Modifier = Modifier,")
        assertTrue(
            "PlayerTopBarOverlay 的 modifier 必须位于首个可选参数位置",
            topBarModifier > 0 &&
                topBarModifier < topBar.indexOf("downFocusRequester: FocusRequester? = null,") &&
                topBarModifier < topBar.indexOf("isEnded: Boolean = false,"),
        )
    }

    @Test
    fun player_timing_delays_use_interaction_timing_tokens() {
        val playerDir = File(mainJavaDir, "com/liyifan/oneframe/ui/player")
        val rawDelay = Regex("""delay\(\s*\d""")
        val violations = playerDir.listFiles()
            .orEmpty()
            .filter { it.isFile && it.extension == "kt" && it.name != "PlayerScreenRecording.kt" }
            .flatMap { file ->
                KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
                    .lineSequence()
                    .mapIndexedNotNull { index, line ->
                        if (rawDelay.containsMatchIn(line)) "${file.name}:${index + 1}: ${line.trim()}" else null
                    }
                    .toList()
            }
        assertTrue(
            "ui/player 不得出现裸数字 delay，统一引用 domain.InteractionTiming：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
        val layout = source("ui/player/PlayerScreenLayout.kt")
        assertTrue(
            "弹层焦点归还与手势提示停留引用 InteractionTiming",
            layout.contains("delay(InteractionTiming.SheetFocusReturnDelayMs)") &&
                layout.contains("delay(InteractionTiming.GestureHintDurationMs)") &&
                !layout.contains("SHEET_FOCUS_RETURN_DELAY_MS") &&
                !layout.contains("GESTURE_HINT_DURATION_MS"),
        )
        val sheets = source("ui/player/PlayerSheets.kt")
        assertTrue(
            "弹层初始焦点重试引用 InteractionTiming",
            sheets.contains("delay(InteractionTiming.SheetInitialFocusRetryDelayMs)") &&
                !sheets.contains("INITIAL_FOCUS_RETRY_DELAY_MS"),
        )
        val tracks = source("ui/player/TrackSelectionSheet.kt")
        assertTrue(
            "轨道切换确认回滚引用 InteractionTiming",
            tracks.contains("delay(InteractionTiming.TrackSwitchConfirmDelayMs)") &&
                !tracks.contains("TRACK_SWITCH_CONFIRM_DELAY_MS"),
        )
        val stateViews = source("ui/player/PlayerStateViews.kt")
        assertTrue(
            "焦点重试引用 InteractionTiming",
            stateViews.contains("delay(InteractionTiming.FocusRetryDelayMs)") &&
                !stateViews.contains("delay(80L)"),
        )
        val seekPreview = source("ui/player/PlayerSeekPreview.kt")
        assertTrue(
            "帧预览防抖引用 InteractionTiming",
            seekPreview.contains("delay(InteractionTiming.SeekPreviewDebounceMs)") &&
                !seekPreview.contains("SEEK_PREVIEW_DEBOUNCE_MS"),
        )
        assertTrue(
            "进度快照轮询引用 InteractionTiming",
            source("ui/player/PlayerScreenEffects.kt")
                .contains("delay(InteractionTiming.ProgressSnapshotIntervalMs)"),
        )
        val screen = source("ui/player/PlayerScreen.kt")
        assertTrue(
            "等待弹层退场轮询引用 InteractionTiming",
            screen.contains("delay(InteractionTiming.SheetDismissPollIntervalMs)") &&
                !screen.contains("delay(16L)"),
        )
    }
}
