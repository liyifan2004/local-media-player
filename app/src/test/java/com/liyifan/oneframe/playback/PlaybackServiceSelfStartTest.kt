/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 playback.isMedia3SelfStartCommand、isAuthorizedPlaybackServiceCommand、isTrustedMediaSessionAction 与 playback/PlaybackService.kt 源码
[OUTPUT]: 导出 PlaybackServiceSelfStartTest（Media3 前台自启与外部未授权启动组合判定纯规则回归、onStartCommand 自启放行顺序、受信任媒体会话动作要求前台播放进行中与授权命令隔离源码门禁）
[POS]: test/playback 的 Media3 前台自启回归门禁。锁定 Media3 起前台时 startSelfIntent 不被误判为未授权而停服，同时保持服务未运行时外部未授权 startForegroundService 不调用 super 并立即 stopSelf 的安全边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackServiceSelfStartTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun playbackServiceCode(): String {
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first {
                KotlinSourceScanner.relativePath(it, mainJavaDir) == "playback/PlaybackService.kt"
            }
        return KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    private fun onStartCommandBlock(): String {
        val code = playbackServiceCode()
        return code
            .substringAfter("override fun onStartCommand(")
            .substringBefore("private fun armForegroundStartWatchdog()")
    }

    @Test
    fun media3_foreground_self_start_passes_gate_while_playback_is_ongoing() {
        val token = "token-123"
        val scheme = "androidx.media3.session.MediaSessionImpl"
        val sessionId = "3f6c9b0e-7a1d-4e92-9b6f-2c4d8e1a5b70"
        val action: String? = null
        val commandToken: String? = null

        val allowed = isAuthorizedPlaybackServiceCommand(action, commandToken, token) ||
            isTrustedMediaSessionAction(action, scheme, sessionId, sessionId, isPlaybackOngoing = true) ||
            isMedia3SelfStartCommand(
                action = action,
                commandToken = commandToken,
                isPlaybackOngoing = true,
            )
        assertTrue("前台播放进行中 Media3 空 action 无令牌自启必须通过启动校验", allowed)
    }

    @Test
    fun external_unauthorized_foreground_start_stays_rejected_when_playback_not_ongoing() {
        val token = "token-123"
        val scheme = "androidx.media3.session.MediaSessionImpl"
        val sessionId = "3f6c9b0e-7a1d-4e92-9b6f-2c4d8e1a5b70"
        val emptyAction: String? = null

        val emptyActionAllowed = isAuthorizedPlaybackServiceCommand(emptyAction, null, token) ||
            isTrustedMediaSessionAction(emptyAction, scheme, sessionId, sessionId, isPlaybackOngoing = false) ||
            isMedia3SelfStartCommand(
                action = emptyAction,
                commandToken = null,
                isPlaybackOngoing = false,
            )
        assertFalse("服务未运行时外部空 action startForegroundService 必须保持未授权", emptyActionAllowed)

        val unknownAction = "com.example.EXTERNAL_START"
        val unknownActionAllowed = isAuthorizedPlaybackServiceCommand(unknownAction, null, token) ||
            isTrustedMediaSessionAction(unknownAction, scheme, sessionId, sessionId, isPlaybackOngoing = true) ||
            isMedia3SelfStartCommand(
                action = unknownAction,
                commandToken = null,
                isPlaybackOngoing = true,
            )
        assertFalse("外部未知动作即使在播放中也不得通过启动校验", unknownActionAllowed)
    }

    @Test
    fun on_start_command_passes_media3_self_start_to_super_and_keeps_unauthorized_stop_boundary() {
        val onStartCommand = onStartCommandBlock()
        val authIndex = onStartCommand.indexOf("isAuthorizedPlaybackServiceCommand(")
        val trustedIndex = onStartCommand.indexOf("isTrustedMediaSessionAction(")
        val selfStartIndex = onStartCommand.indexOf("isMedia3SelfStartCommand(")
        val rejectIndex = onStartCommand.indexOf("stopSelf(startId)")
        val superIndex = onStartCommand.indexOf("super.onStartCommand(intent, flags, startId)")
        assertTrue("必须先生成令牌授权结论", authIndex >= 0 && trustedIndex > authIndex)
        assertTrue(
            "自启判定必须使用 isPlaybackOngoing() 且位于未授权拦截之前",
            selfStartIndex > trustedIndex &&
                selfStartIndex < rejectIndex &&
                onStartCommand.contains("isPlaybackOngoing = isPlaybackOngoing()"),
        )
        val trustedMediaCall = onStartCommand.substring(trustedIndex, selfStartIndex)
        assertTrue(
            "受信任媒体会话动作也要求前台播放进行中",
            trustedMediaCall.contains("expectedSessionId = SESSION_ID") &&
                trustedMediaCall.contains("isPlaybackOngoing = isPlaybackOngoing()"),
        )
        assertTrue(
            "未授权拦截条件必须放行 Media3 自启",
            onStartCommand.contains(
                "if (!isAuthorizedCommand && !isTrustedMediaAction && !isMedia3SelfStart)",
            ),
        )
        assertTrue(
            "未授权启动仍须在 super 前 stopSelf 并返回 START_NOT_STICKY",
            rejectIndex < superIndex &&
                onStartCommand.substring(0, superIndex).contains("return START_NOT_STICKY"),
        )
        assertTrue(
            "放行的 Media3 自启交给 super 后直接返回，不执行应用内命令",
            onStartCommand
                .substringAfter("super.onStartCommand(intent, flags, startId)")
                .contains("if (!isAuthorizedCommand) return result"),
        )
    }
}
