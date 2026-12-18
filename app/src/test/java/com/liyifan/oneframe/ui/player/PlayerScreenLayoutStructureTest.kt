/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取主源码 ui/player/PlayerScreenLayout.kt 与中英 strings_player.xml
[OUTPUT]: 导出 PlayerScreenLayoutStructureTest（模态焦点入口关闭接线、手势提示门控与 onClickLabel/liveRegion、截图与队列撤销 Snackbar 分流接线与队列撤销 Long 时长、中英关闭手势提示资源键门禁）
[POS]: test/ui/player 的播放页结构门禁。经词法遮蔽验证 PlayerScreenLayout 使用纯规则关闭终态/错误遮罩底层可聚焦入口、拆分 Snackbar 处理并保留提示条可访问点击动作。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlayerScreenLayoutStructureTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }
    private val source: String by lazy {
        val file = File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt")
        assertTrue("找不到 PlayerScreenLayout.kt", file.isFile)
        KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    private fun resolveResDir(): File {
        val candidates = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: throw AssertionError("找不到 res 目录：${workingDir.absolutePath}")
    }

    @Test
    fun terminalOverlayClosesUnderlyingFocusTargets() {
        assertTrue(
            "根节点 focusable 必须在终态/错误遮罩下关闭",
            source.contains("enabled = isPlayerRootFocusable(terminalOverlayActive)"),
        )
        val audioLayoutBlock = KotlinSourceScanner.callBlocks(source, "AudioPlayerLayout")
            .firstOrNull { it.text.contains("onOpenDirectory =") }
        assertTrue("必须存在 AudioPlayerLayout 调用", audioLayoutBlock != null)
        assertTrue(
            "音频目录行必须在终态/错误遮罩下关闭点击入口",
            audioLayoutBlock!!.text.contains("isAudioOpenDirectoryEnabled(") &&
                audioLayoutBlock.text.contains("terminalOverlayActive = terminalOverlayActive"),
        )
        val recordingCondition = KotlinSourceScanner.callBlocks(source, "shouldShowRecordingIndicator")
            .firstOrNull { it.text.contains("terminalOverlayActive") }
        assertTrue(
            "录制指示条必须在终态/错误遮罩下隐藏",
            recordingCondition != null &&
                source.contains("shouldShowRecordingIndicator("),
        )
    }

    @Test
    fun gestureHintIsGatedForTouchAndExposesDismissLabel() {
        assertTrue(
            "手势提示展示必须经 shouldShowGestureHint 门控",
            source.contains("shouldShowGestureHint("),
        )
        assertTrue(
            "手势提示展示与隐藏条件必须使用 gestureHintAllowed 排除 TV/键盘与触摸探索",
            source.contains("val gestureHintAllowed = isPlayerGestureHintAllowed(") &&
                source.contains("gestureHintAllowed &&"),
        )
        val banner = source.substringAfter("private fun GestureHintBanner")
        assertTrue(
            "手势提示条必须提供「关闭手势提示」点击动作标签",
            banner.contains("R.string.player_gesture_hint_dismiss") &&
                banner.contains("onClick(label = dismissLabel)") &&
                banner.contains("role = Role.Button"),
        )
        assertTrue(
            "手势提示条必须保留 polite liveRegion 与可见文本描述",
            banner.contains("liveRegion = LiveRegionMode.Polite") &&
                banner.contains("contentDescription = text"),
        )
        val dismissLabel = "player_gesture_hint_dismiss"
        val resDir = resolveResDir()
        val zh = File(resDir, "values/strings_player.xml").readText(Charsets.UTF_8)
        val en = File(resDir, "values-en/strings_player.xml").readText(Charsets.UTF_8)
        assertTrue("中文手势提示关闭动作资源缺失", zh.contains("name=\"$dismissLabel\""))
        assertTrue("英文手势提示关闭动作资源缺失", en.contains("name=\"$dismissLabel\""))
    }

    @Test
    fun captureAndQueueUndoSnackbarsAreSplitWithCapturePriority() {
        assertTrue(
            "截图 Snackbar 必须使用独立 LaunchedEffect(captureResult)",
            source.contains("LaunchedEffect(captureResult)"),
        )
        val captureEffectStart = source.indexOf("LaunchedEffect(captureResult)")
        val captureEffect = source.substring(captureEffectStart, (captureEffectStart + 1400).coerceAtMost(source.length))
        assertTrue(
            "截图 Snackbar 展示前必须抢占正在显示的队列撤销提示",
            captureEffect.contains("currentSnackbarData?.dismiss()"),
        )
        assertTrue(
            "截图 Snackbar 展示后必须消费结果状态",
            captureEffect.contains("currentOnDismissCaptureResult()"),
        )
        assertTrue(
            "队列撤销 Snackbar 必须经 decidePlayerSnackbar 去重并让位于截图",
            source.contains("decidePlayerSnackbar(") &&
                source.contains("handledQueueUndo") &&
                source.contains("PlayerSnackbarDecision.SHOW_QUEUE_UNDO"),
        )
        val queueUndoEffect = source.substringAfter("LaunchedEffect(queueUndo, captureResult)")
            .substringBefore("val centerControlsContent")
        assertTrue(
            "队列撤销 Snackbar 必须使用 Long 时长便于用户完成撤销",
            queueUndoEffect.contains("SnackbarDuration.Long") &&
                !queueUndoEffect.contains("SnackbarDuration.Short"),
        )
    }
}
