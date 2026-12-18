/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 playback.isMedia3SelfStartCommand、isAuthorizedPlaybackServiceCommand、isTrustedMediaSessionAction 与 playback/PlaybackService.kt 源码
[OUTPUT]: 导出 PlaybackServiceSelfStartTest（Media3 前台自启与外部未授权启动组合判定纯规则回归、暂停态通知媒体键恢复放行回归、onStartCommand 自启放行顺序、受信任媒体会话动作不依赖播放进行中、授权命令隔离与全路径显式返回 START_NOT_STICKY 源码门禁）
[POS]: test/playback 的 Media3 前台自启回归门禁。锁定 Media3 起前台时 startSelfIntent 不被误判为未授权而停服，暂停后通知/锁屏媒体键可经会话 URI 恢复播放，同时保持非播放中空 action 无令牌启动与外部未授权 startForegroundService 不调用 super 且仅无有效会话时 stopSelf 的安全边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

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
        val scheme = "androidx"
        val authority = "media3.session"
        val sessionId = "3f6c9b0e-7a1d-4e92-9b6f-2c4d8e1a5b70"
        val action: String? = null
        val commandToken: String? = null

        val allowed = isAuthorizedPlaybackServiceCommand(action, commandToken, token) ||
            isTrustedMediaSessionAction(action, scheme, authority, sessionId, sessionId) ||
            isMedia3SelfStartCommand(
                action = action,
                commandToken = commandToken,
                isPlaybackOngoing = true,
            )
        assertTrue("前台播放进行中 Media3 空 action 无令牌自启必须通过启动校验", allowed)
    }

    @Test
    fun paused_media_button_and_custom_notification_reach_super_without_ongoing_playback() {
        val token = "token-123"
        val scheme = "androidx"
        val authority = "media3.session"
        val sessionId = "3f6c9b0e-7a1d-4e92-9b6f-2c4d8e1a5b70"
        for (resumeAction in listOf(
            "android.intent.action.MEDIA_BUTTON",
            "androidx.media3.session.CUSTOM_NOTIFICATION_ACTION",
        )) {
            val allowed = isAuthorizedPlaybackServiceCommand(resumeAction, null, token) ||
                isTrustedMediaSessionAction(resumeAction, scheme, authority, sessionId, sessionId) ||
                isMedia3SelfStartCommand(
                    action = resumeAction,
                    commandToken = null,
                    isPlaybackOngoing = false,
                )
            assertTrue(
                "暂停退前台后 Media3 通知动作 $resumeAction 必须携带会话 URI 放行恢复播放",
                allowed,
            )
        }
        val wrongSessionAllowed = isTrustedMediaSessionAction(
            "android.intent.action.MEDIA_BUTTON",
            scheme,
            authority,
            "other-session",
            sessionId,
        )
        assertFalse("会话 URI 不匹配的暂停态媒体键仍必须拒绝", wrongSessionAllowed)
    }

    @Test
    fun external_unauthorized_foreground_start_stays_rejected_when_playback_not_ongoing() {
        val token = "token-123"
        val scheme = "androidx"
        val authority = "media3.session"
        val sessionId = "3f6c9b0e-7a1d-4e92-9b6f-2c4d8e1a5b70"
        val emptyAction: String? = null

        val emptyActionAllowed = isAuthorizedPlaybackServiceCommand(emptyAction, null, token) ||
            isTrustedMediaSessionAction(emptyAction, scheme, authority, sessionId, sessionId) ||
            isMedia3SelfStartCommand(
                action = emptyAction,
                commandToken = null,
                isPlaybackOngoing = false,
            )
        assertFalse("服务未运行时外部空 action startForegroundService 必须保持未授权", emptyActionAllowed)

        val unknownAction = "com.example.EXTERNAL_START"
        val unknownActionAllowed = isAuthorizedPlaybackServiceCommand(unknownAction, null, token) ||
            isTrustedMediaSessionAction(unknownAction, scheme, authority, sessionId, sessionId) ||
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
            "受信任媒体会话动作只校验动作白名单与本会话 URI，不依赖播放进行中",
            trustedMediaCall.contains("expectedSessionId = SESSION_ID") &&
                !trustedMediaCall.contains("isPlaybackOngoing"),
        )
        val selfStartCall = onStartCommand.substring(
            selfStartIndex,
            onStartCommand.indexOf("if (!isAuthorizedCommand && !isTrustedMediaAction && !isMedia3SelfStart)"),
        )
        assertTrue(
            "Media3 空 action 自启仍须以 isPlaybackOngoing() 为前提",
            selfStartCall.contains("isPlaybackOngoing = isPlaybackOngoing()"),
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
            "放行的 Media3 自启交给 super 后显式返回 START_NOT_STICKY，不执行应用内命令",
            onStartCommand
                .substringAfter("super.onStartCommand(intent, flags, startId)")
                .contains("if (!isAuthorizedCommand) return START_NOT_STICKY") &&
                Regex("""when \(action\)\s*\{[\s\S]*?\}\s*return START_NOT_STICKY""").containsMatchIn(onStartCommand),
        )
    }
}
