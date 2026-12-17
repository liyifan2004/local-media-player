/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 playback.isAuthorizedPlaybackServiceCommand、PlaybackService 命令常量与 AndroidManifest.xml、MainActivity.kt 源码
[OUTPUT]: 导出 PlaybackServiceCommandAuthTest（命令令牌校验纯规则、动作白名单、清单 exported=false + signature 权限 + MediaSessionService intent-filter、应用内启动统一经 createCommandIntent 注入令牌 4 个用例）
[POS]: test/playback 的播放服务启动命令授权门禁。防止任意应用向 PlaybackService 发送暂停/seek/拉起动作，同时锁定 MediaSession 系统回调所需清单组件与令牌注入路径。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackServiceCommandAuthTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun manifestText(): String {
        val candidates = listOf(
            File(workingDir, "app/src/main/AndroidManifest.xml"),
            File(workingDir, "src/main/AndroidManifest.xml"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    private fun mainCode(path: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$path")
        assertTrue("找不到 $path", file.isFile)
        return KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Test
    fun authorized_command_requires_matching_process_token() {
        val token = "token-123"
        assertTrue(
            isAuthorizedPlaybackServiceCommand(PlaybackService.ACTION_PIP_TOGGLE_PLAYBACK, token, token),
        )
        assertTrue(
            isAuthorizedPlaybackServiceCommand(PlaybackService.ACTION_PIP_REWIND, token, token),
        )
        assertTrue(
            isAuthorizedPlaybackServiceCommand(PlaybackService.ACTION_PIP_FORWARD, token, token),
        )
        assertTrue(
            isAuthorizedPlaybackServiceCommand(PlaybackService.ACTION_ENSURE_RUNNING, token, token),
        )
        assertTrue(
            "同步启动（action 为空）携带令牌时允许",
            isAuthorizedPlaybackServiceCommand(null, token, token),
        )
        assertFalse(
            "缺少令牌时必须拒绝",
            isAuthorizedPlaybackServiceCommand(PlaybackService.ACTION_PIP_TOGGLE_PLAYBACK, null, token),
        )
        assertFalse(
            "令牌不匹配时必须拒绝",
            isAuthorizedPlaybackServiceCommand(PlaybackService.ACTION_PIP_REWIND, "other", token),
        )
        assertFalse(
            "期望令牌为空时不得放行任何命令",
            isAuthorizedPlaybackServiceCommand(PlaybackService.ACTION_PIP_FORWARD, "", ""),
        )
    }

    @Test
    fun rejects_unknown_actions_even_with_matching_token() {
        val token = "token-123"
        assertFalse(
            isAuthorizedPlaybackServiceCommand("com.liyifan.oneframe.action.UNKNOWN", token, token),
        )
        assertFalse(
            isAuthorizedPlaybackServiceCommand("android.media.action.MEDIA_PLAY_FROM_SEARCH", token, token),
        )
    }

    @Test
    fun manifest_keeps_playback_service_private_with_media_session_filter_and_signature_permission() {
        val manifest = manifestText()
        val service = Regex(
            """<service\b[^>]*android:name="\.playback\.PlaybackService"[^>]*>(.*?)</service>""",
            RegexOption.DOT_MATCHES_ALL,
        ).find(manifest)?.value ?: throw AssertionError("AndroidManifest 缺少 PlaybackService")
        assertTrue("PlaybackService 必须声明 exported=false", service.contains("android:exported=\"false\""))
        assertFalse("PlaybackService 不得导出", service.contains("android:exported=\"true\""))
        assertTrue(
            "PlaybackService 必须受 signature 级权限保护",
            service.contains("android:permission=\"com.liyifan.oneframe.permission.INTERNAL_PLAYBACK_COMMAND\""),
        )
        assertTrue(
            "PlaybackService 必须保留 Media3 MediaSessionService intent-filter",
            service.contains("android:name=\"androidx.media3.session.MediaSessionService\""),
        )
        assertTrue(
            "清单必须声明 signature 级 INTERNAL_PLAYBACK_COMMAND 权限并自用授权",
            Regex(
                """<permission\s+android:name="com\.liyifan\.oneframe\.permission\.INTERNAL_PLAYBACK_COMMAND"\s+android:protectionLevel="signature"\s*/>""",
            ).containsMatchIn(manifest) &&
                manifest.contains(
                    """<uses-permission android:name="com.liyifan.oneframe.permission.INTERNAL_PLAYBACK_COMMAND" />""",
                ),
        )
    }

    @Test
    fun internal_callers_use_authenticated_command_intents() {
        val service = mainCode("playback/PlaybackService.kt")
        assertTrue(
            "PlaybackService 必须提供 createCommandIntent 注入私有命令令牌",
            service.contains("internal fun createCommandIntent(") &&
                service.contains("putExtra(EXTRA_COMMAND_TOKEN, processCommandToken)"),
        )
        assertTrue(
            "onStartCommand 必须先经 isAuthorizedPlaybackServiceCommand 授权",
            service.contains("isAuthorizedPlaybackServiceCommand(action, commandToken, processCommandToken)"),
        )
        assertTrue(
            "sync 与 ensureRunning 必须复用 createCommandIntent",
            service.contains("createCommandIntent(context, action = null)") &&
                service.contains("createCommandIntent(context, ACTION_ENSURE_RUNNING)"),
        )
        val main = mainCode("MainActivity.kt")
        assertTrue(
            "画中画 RemoteAction 必须使用 PlaybackService.createCommandIntent",
            main.contains("PlaybackService.createCommandIntent(this, action)"),
        )
        assertFalse(
            "MainActivity 不得再直接构造裸 PlaybackService Intent",
            main.contains("Intent(this, PlaybackService::class.java)"),
        )
    }
}
