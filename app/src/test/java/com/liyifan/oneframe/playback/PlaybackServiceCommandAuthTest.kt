/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 playback.isAuthorizedPlaybackServiceCommand、isTrustedPlaybackController、PlaybackService 命令常量与 AndroidManifest.xml、MainActivity.kt 源码
[OUTPUT]: 导出 PlaybackServiceCommandAuthTest（命令令牌校验纯规则、动作白名单、清单 exported=true 且不设服务级签名权限并保留 MediaSessionService intent-filter、可信控制器白名单纯规则与 onGetSession/onConnect 信任门禁、应用内启动统一经 createCommandIntent 注入令牌）
[POS]: test/playback 的播放服务启动命令授权与媒体会话连接信任门禁。防止任意应用向 PlaybackService 发送暂停/seek/拉起动作或绑定控制，同时允许可信 MediaBrowser 控制器绑定并锁定 MediaSession 系统回调所需清单组件与令牌注入路径。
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
    fun manifest_exports_playback_service_for_trusted_browsers_with_media_session_filter() {
        val manifest = manifestText()
        val service = Regex(
            """<service\b[^>]*android:name="\.playback\.PlaybackService"[^>]*>(.*?)</service>""",
            RegexOption.DOT_MATCHES_ALL,
        ).find(manifest)?.value ?: throw AssertionError("AndroidManifest 缺少 PlaybackService")
        assertTrue("PlaybackService 必须导出以允许可信 MediaBrowser 绑定", service.contains("android:exported=\"true\""))
        assertFalse("PlaybackService 不得声明 exported=false", service.contains("android:exported=\"false\""))
        assertFalse(
            "PlaybackService 不得附加签名权限阻止系统/可信 MediaBrowser 控制器绑定",
            service.contains("android:permission="),
        )
        assertTrue(
            "PlaybackService 必须保留 Media3 MediaSessionService intent-filter",
            service.contains("android:name=\"androidx.media3.session.MediaSessionService\""),
        )
        assertFalse(
            "清单不得残留会阻止可信控制器绑定的 INTERNAL_PLAYBACK_COMMAND signature 权限",
            manifest.contains("INTERNAL_PLAYBACK_COMMAND"),
        )
    }

    @Test
    fun only_trusted_system_or_same_package_controllers_are_accepted() {
        val ownPackage = "com.liyifan.oneframe"
        assertTrue(
            "Media3 判定受信任的系统/车机控制者应被接受",
            isTrustedPlaybackController(
                controllerPackageName = "com.google.android.projection.gearhead",
                isTrustedController = true,
                ownPackageName = ownPackage,
            ),
        )
        assertTrue(
            "本应用自身控制器应被接受",
            isTrustedPlaybackController(
                controllerPackageName = ownPackage,
                isTrustedController = false,
                ownPackageName = ownPackage,
            ),
        )
        assertFalse(
            "未受信任第三方应用必须被拒绝",
            isTrustedPlaybackController(
                controllerPackageName = "com.example.untrusted",
                isTrustedController = false,
                ownPackageName = ownPackage,
            ),
        )
        assertFalse(
            "缺少包名且未受信任时必须拒绝",
            isTrustedPlaybackController(
                controllerPackageName = null,
                isTrustedController = false,
                ownPackageName = ownPackage,
            ),
        )
        assertFalse(
            "空包名且未受信任时必须拒绝",
            isTrustedPlaybackController(
                controllerPackageName = "",
                isTrustedController = false,
                ownPackageName = ownPackage,
            ),
        )
    }

    @Test
    fun service_gates_connection_and_keeps_token_authenticated_commands() {
        val service = mainCode("playback/PlaybackService.kt")
        assertTrue(
            "onGetSession 与 onConnect 都必须经 isTrustedPlaybackController 校验控制者",
            Regex("""isTrustedPlaybackController\(""").findAll(service).count() >= 2,
        )
        assertTrue(
            "onConnect 拒绝未受信任控制者",
            service.contains("if (!trusted) return MediaSession.ConnectionResult.reject()"),
        )
        val onGetSession = service
            .substringAfter("override fun onGetSession(")
            .substringBefore("override fun onDestroy()")
        assertTrue(
            "onGetSession 必须对未受信任控制者返回 null",
            onGetSession.contains("isTrustedPlaybackController(") && onGetSession.contains("return null"),
        )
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
