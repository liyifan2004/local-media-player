/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 playback.isAuthorizedPlaybackServiceCommand、isTrustedMediaSessionAction、isMedia3SelfStartCommand、isTrustedPlaybackController、shouldStopServiceOnUnauthorizedStart、shouldPromoteForegroundOnUnauthorizedStart、PlaybackService 命令常量与 AndroidManifest.xml、MainActivity.kt 源码
[OUTPUT]: 导出 PlaybackServiceCommandAuthTest（命令令牌校验纯规则、动作白名单、Media3 媒体会话可信动作白名单与随机会话 URI 规则、Media3 前台自启纯规则、暂停态通知/锁屏媒体键恢复放行与非播放中空 action 拒绝回归、未授权启动仅在无已加载媒体且未播放时 stopSelf(startId) 而有效会话忽略且不停止服务的纯规则与源码门禁、有效会话被未授权 startForegroundService 拉起时补发 Media3 同 id 静默前台通知完成 5 秒义务且不停止服务的源码门禁、所有启动路径显式返回 START_NOT_STICKY 不透传 super 结果的门禁、进程随机会话 id、清单 exported=true 且不设服务级签名权限并保留 MediaSessionService intent-filter、可信控制器白名单纯规则与 onGetSession/onConnect 信任门禁、应用内启动统一经 createCommandIntent 注入令牌）
[POS]: test/playback 的播放服务启动命令授权与媒体会话连接信任门禁。防止任意应用向 PlaybackService 发送暂停/seek/拉起动作或绑定控制，同时允许可信 MediaBrowser 控制器绑定与 Media3 自身通知媒体动作在暂停态经会话 URI 路由恢复，并锁定 MediaSession 系统回调所需清单组件与令牌注入路径。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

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

    private fun strippedCode(path: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$path")
        assertTrue("找不到 $path", file.isFile)
        return KotlinSourceScanner.stripComments(file.readText(Charsets.UTF_8))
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
        assertFalse(
            "Media3 媒体通知动作不得仅凭令牌视为应用内命令，须走可信会话动作校验",
            isAuthorizedPlaybackServiceCommand("android.intent.action.MEDIA_BUTTON", token, token),
        )
    }

    @Test
    fun trusted_media_session_action_requires_whitelist_action_and_matching_random_session_uri() {
        val scheme = "androidx"
        val authority = "media3.session"
        val sessionId = "3f6c9b0e-7a1d-4e92-9b6f-2c4d8e1a5b70"
        assertTrue(
            "Media3 通知媒体键动作携带本会话 URI 时放行",
            isTrustedMediaSessionAction(
                "android.intent.action.MEDIA_BUTTON",
                scheme,
                authority,
                sessionId,
                sessionId,
            ),
        )
        assertTrue(
            "Media3 自定义通知动作携带本会话 URI 时放行",
            isTrustedMediaSessionAction(
                "androidx.media3.session.CUSTOM_NOTIFICATION_ACTION",
                scheme,
                authority,
                sessionId,
                sessionId,
            ),
        )
        assertTrue(
            "会话 URI scheme 大小写不敏感",
            isTrustedMediaSessionAction(
                "android.intent.action.MEDIA_BUTTON",
                scheme.uppercase(),
                authority,
                sessionId,
                sessionId,
            ),
        )
        assertFalse(
            "其它会话 id 必须拒绝",
            isTrustedMediaSessionAction(
                "android.intent.action.MEDIA_BUTTON",
                scheme,
                authority,
                "other-session",
                sessionId,
            ),
        )
        assertFalse(
            "非 Media3 会话 scheme 必须拒绝",
            isTrustedMediaSessionAction(
                "android.intent.action.MEDIA_BUTTON",
                "http",
                authority,
                sessionId,
                sessionId,
            ),
        )
        assertFalse(
            "非 Media3 会话 authority 必须拒绝",
            isTrustedMediaSessionAction(
                "android.intent.action.MEDIA_BUTTON",
                scheme,
                "media3.session.evil",
                sessionId,
                sessionId,
            ),
        )
        assertFalse(
            "缺少 authority 时必须拒绝",
            isTrustedMediaSessionAction(
                "android.intent.action.MEDIA_BUTTON",
                scheme,
                null,
                sessionId,
                sessionId,
            ),
        )
        assertFalse(
            "缺少会话 URI 段时必须拒绝",
            isTrustedMediaSessionAction(
                "android.intent.action.MEDIA_BUTTON",
                scheme,
                authority,
                null,
                sessionId,
            ),
        )
        assertFalse(
            "缺少 scheme 时必须拒绝",
            isTrustedMediaSessionAction(
                "android.intent.action.MEDIA_BUTTON",
                null,
                authority,
                sessionId,
                sessionId,
            ),
        )
        assertFalse(
            "期望会话 id 为空时不得放行",
            isTrustedMediaSessionAction(
                "android.intent.action.MEDIA_BUTTON",
                scheme,
                authority,
                sessionId,
                "",
            ),
        )
        assertFalse(
            "未知动作不得绕过令牌校验通过",
            isTrustedMediaSessionAction(
                PlaybackService.ACTION_PIP_TOGGLE_PLAYBACK,
                scheme,
                authority,
                sessionId,
                sessionId,
            ),
        )
        assertFalse(
            "action 为空时不得作为可信媒体会话动作放行",
            isTrustedMediaSessionAction(null, scheme, authority, sessionId, sessionId),
        )
    }

    @Test
    fun media_session_uri_form_is_bound_to_the_declared_media3_version() {
        val catalog = listOf(
            File(workingDir, "gradle/libs.versions.toml"),
            File(workingDir, "../gradle/libs.versions.toml"),
        ).firstOrNull { it.isFile }?.readText(Charsets.UTF_8).orEmpty()
        assertTrue(
            "会话 URI 形态与 Media3 版本绑定：升级 Media3 后必须复核 MediaSessionImpl.createSessionUri 并同步 isTrustedMediaSessionAction",
            catalog.contains("media3 = \"1.11.1\""),
        )
    }

    @Test
    fun paused_playback_allows_notification_media_button_resume() {
        val scheme = "androidx"
        val authority = "media3.session"
        val sessionId = "3f6c9b0e-7a1d-4e92-9b6f-2c4d8e1a5b70"
        val token = "token-123"
        val mediaButtonAllowed = isAuthorizedPlaybackServiceCommand(
            "android.intent.action.MEDIA_BUTTON",
            commandToken = null,
            expectedToken = token,
        ) ||
            isTrustedMediaSessionAction(
                action = "android.intent.action.MEDIA_BUTTON",
                sessionUriScheme = scheme,

                sessionUriAuthority = authority,
                sessionUriFirstPathSegment = sessionId,
                expectedSessionId = sessionId,
            ) ||
            isMedia3SelfStartCommand(
                action = "android.intent.action.MEDIA_BUTTON",
                commandToken = null,
                isPlaybackOngoing = false,
            )
        assertTrue("暂停退前台后通知/锁屏媒体键必须可经会话 URI 放行恢复播放", mediaButtonAllowed)

        val customNotificationAllowed = isTrustedMediaSessionAction(
            action = "androidx.media3.session.CUSTOM_NOTIFICATION_ACTION",
            sessionUriScheme = scheme,

            sessionUriAuthority = authority,
            sessionUriFirstPathSegment = sessionId,
            expectedSessionId = sessionId,
        )
        assertTrue("暂停态 Media3 通知自定义动作携带本会话 URI 必须放行", customNotificationAllowed)

        val tokenlessSelfStartAllowed = isAuthorizedPlaybackServiceCommand(
            null,
            commandToken = null,
            expectedToken = token,
        ) ||
            isTrustedMediaSessionAction(
                action = null,
                sessionUriScheme = scheme,

                sessionUriAuthority = authority,
                sessionUriFirstPathSegment = sessionId,
                expectedSessionId = sessionId,
            ) ||
            isMedia3SelfStartCommand(
                action = null,
                commandToken = null,
                isPlaybackOngoing = false,
            )
        assertFalse("非播放中空 action 无令牌 startService 仍必须拒绝", tokenlessSelfStartAllowed)
    }

    @Test
    fun media3_self_start_allows_only_empty_action_tokenless_while_playback_ongoing() {
        assertTrue(
            "前台播放进行中 Media3 空 action 无令牌自启必须放行",
            isMedia3SelfStartCommand(
                action = null,
                commandToken = null,
                isPlaybackOngoing = true,
            ),
        )
        assertFalse(
            "服务未进入前台播放时外部空 action 启动必须拒绝",
            isMedia3SelfStartCommand(
                action = null,
                commandToken = null,
                isPlaybackOngoing = false,
            ),
        )
        assertFalse(
            "携带令牌的应用内同步启动不走 Media3 自启规则",
            isMedia3SelfStartCommand(
                action = null,
                commandToken = "token-123",
                isPlaybackOngoing = true,
            ),
        )
        assertFalse(
            "携带动作的启动不走 Media3 自启规则",
            isMedia3SelfStartCommand(
                action = PlaybackService.ACTION_ENSURE_RUNNING,
                commandToken = null,
                isPlaybackOngoing = true,
            ),
        )
        assertFalse(
            "空字符串令牌不是 Media3 自启 Intent",
            isMedia3SelfStartCommand(
                action = null,
                commandToken = "",
                isPlaybackOngoing = true,
            ),
        )
    }

    @Test
    fun unauthorized_start_only_stops_service_without_active_session() {
        assertTrue(
            "冷启动第三方 startForegroundService 无已加载媒体且未播放时必须 stopSelf 防超时",
            shouldStopServiceOnUnauthorizedStart(hasLoadedMedia = false, isPlaying = false),
        )
        assertFalse(
            "已加载媒体的暂停会话必须忽略未授权启动且不停止服务",
            shouldStopServiceOnUnauthorizedStart(hasLoadedMedia = true, isPlaying = false),
        )
        assertFalse(
            "正在播放的有效会话必须忽略未授权启动且不停止服务",
            shouldStopServiceOnUnauthorizedStart(hasLoadedMedia = true, isPlaying = true),
        )
        assertFalse(
            "播放标志为真时同样不得停止服务",
            shouldStopServiceOnUnauthorizedStart(hasLoadedMedia = false, isPlaying = true),
        )
        val onStartCommand = strippedCode("playback/PlaybackService.kt")
            .substringAfter("override fun onStartCommand(")
            .substringBefore("private fun armForegroundStartWatchdog()")
        assertTrue(
            "未授权分支必须经 shouldStopServiceOnUnauthorizedStart 判定是否停止",
            onStartCommand.contains("if (shouldStopServiceOnUnauthorizedStart(") &&
                onStartCommand.contains("hasLoadedMedia = hasLoadedMedia") &&
                onStartCommand.contains("isPlaying = isPlaying"),
        )
        val unauthBlock = onStartCommand
            .substringAfter("if (!isAuthorizedCommand && !isTrustedMediaAction && !isMedia3SelfStart) {")
            .substringBefore("super.onStartCommand(intent, flags, startId)")
        assertTrue(
            "存在有效会话时必须忽略未授权 Intent 并记录 AppLog，不调用 stopSelf",
            unauthBlock.contains("忽略未授权启动且不停止服务") &&
                unauthBlock.indexOf("if (shouldStopServiceOnUnauthorizedStart(") >
                unauthBlock.indexOf("AppLog.w(TAG, \"忽略未授权的 PlaybackService 命令") &&
                unauthBlock.indexOf("stopSelf(startId)") >
                unauthBlock.indexOf("if (shouldStopServiceOnUnauthorizedStart("),
        )
        assertTrue(
            "stopSelf(startId) 必须位于条件分支内而非无条件执行",
            Regex("""if \(shouldStopServiceOnUnauthorizedStart\([\s\S]*?\)\s*\{\s*stopSelf\(startId\)\s*\}""")
                .containsMatchIn(unauthBlock),
        )
        assertTrue(
            "未授权分支无论是否停止服务都返回 START_NOT_STICKY 且不调用 super",
            unauthBlock.contains("return START_NOT_STICKY") &&
                !unauthBlock.contains("super.onStartCommand"),
        )
        assertTrue(
            "存在有效会话时未授权启动必须补发前台通知完成 5 秒义务且不停止服务",
            shouldPromoteForegroundOnUnauthorizedStart(hasLoadedMedia = true, isPlaying = true) &&
                shouldPromoteForegroundOnUnauthorizedStart(hasLoadedMedia = true, isPlaying = false) &&
                !shouldPromoteForegroundOnUnauthorizedStart(hasLoadedMedia = false, isPlaying = false) &&
                unauthBlock.contains("ensureForegroundForUnauthorizedStart()"),
        )
        val fullService = strippedCode("playback/PlaybackService.kt")
        val promoteBlock = fullService
            .substringAfter("private fun ensureForegroundForUnauthorizedStart()")
            .substringBefore("private fun armForegroundStartWatchdog()")
        assertTrue(
            "补发前台通知复用 Media3 通知 id 并以 mediaPlayback 类型调用 startForeground，失败仅记录日志不崩溃",
            promoteBlock.contains("ServiceCompat.startForeground(") &&
                promoteBlock.contains("DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID") &&
                promoteBlock.contains("ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK") &&
                promoteBlock.contains("runCatching") &&
                promoteBlock.contains("AppLog.w(TAG, \"未授权启动时补发前台播放通知失败\"") &&
                !promoteBlock.contains("stopSelf"),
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
        val onStartCommand = service
            .substringAfter("override fun onStartCommand(")
            .substringBefore("private fun armForegroundStartWatchdog()")
        val authIndex = onStartCommand.indexOf("isAuthorizedPlaybackServiceCommand(")
        val stopIndex = onStartCommand.indexOf("stopSelf(startId)")
        val superIndex = onStartCommand.indexOf("super.onStartCommand(intent, flags, startId)")
        assertTrue(
            "onStartCommand 必须先校验令牌再决定是否停止",
            authIndex >= 0 && stopIndex > authIndex,
        )
        assertTrue(
            "未授权启动必须在调用 super.onStartCommand 前 stopSelf 防前台服务超时",
            superIndex > stopIndex && stopIndex >= 0,
        )
        assertTrue(
            "未授权启动必须返回 START_NOT_STICKY",
            onStartCommand.substring(0, superIndex).contains("return START_NOT_STICKY"),
        )
        assertTrue(
            "所有启动路径（含授权命令与 Media3 自启）均显式返回 START_NOT_STICKY，不透传 super 结果",
            !onStartCommand.contains("val result = super.onStartCommand(") &&
                onStartCommand.substringAfter("super.onStartCommand(intent, flags, startId)")
                    .contains("if (!isAuthorizedCommand) return START_NOT_STICKY") &&
                Regex("""when \(action\)\s*\{[\s\S]*?\}\s*return START_NOT_STICKY""").containsMatchIn(onStartCommand),
        )
        assertTrue(
            "onStartCommand 必须放行携带本会话 URI 的 Media3 可信媒体动作",
            onStartCommand.contains("isTrustedMediaSessionAction("),
        )
        val trustedMediaCall = onStartCommand
            .substringAfter("isTrustedMediaSessionAction(")
            .substringBefore("isMedia3SelfStartCommand(")
        assertTrue(
            "可信媒体会话动作只校验动作白名单与本会话 URI，不以播放进行中为前提",
            trustedMediaCall.contains("expectedSessionId = SESSION_ID") &&
                !trustedMediaCall.contains("isPlaybackOngoing"),
        )
        assertTrue(
            "onStartCommand 必须经 isPlaybackOngoing() 放行前台播放中的 Media3 空 action 自启",
            onStartCommand.contains("isMedia3SelfStartCommand(") &&
                onStartCommand.contains("isPlaybackOngoing = isPlaybackOngoing()"),
        )
        val strippedService = strippedCode("playback/PlaybackService.kt")
        assertFalse(
            "PlaybackService 不得再使用固定常量会话 id",
            strippedService.contains("\"oneframe-playback\""),
        )
        assertTrue(
            "PlaybackService 会话 id 必须在进程内随机生成且仍用于 MediaSession.Builder().setId",
            service.contains("private val SESSION_ID: String by lazy { UUID.randomUUID().toString() }") &&
                service.contains(".setId(SESSION_ID)"),
        )
        assertTrue(
            "未授权拦截条件必须排除 Media3 自启",
            onStartCommand.contains(
                "if (!isAuthorizedCommand && !isTrustedMediaAction && !isMedia3SelfStart)",
            ),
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
