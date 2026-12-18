/*
[INPUT]: 依赖 JUnit 4、java.io.File、java.lang.reflect.Proxy、Media3 Player 与 test/testing.KotlinSourceScanner；依赖主源码 playback（resolvePipPlaybackToggle、PipPlaybackToggle、PlaybackService、QueueAwarePlaybackPlayer、PlaybackMediaButtonReceiver、isSupportedMediaButtonKeyCode、shouldForwardMediaButtonEvent、isAuthorizedPlaybackServiceCommand、PlaybackQueueCommands/PlaybackQueueCommandHandler）与 AndroidManifest.xml、MainActivity.kt 源码
[OUTPUT]: 导出 PlaybackRound21Test（画中画播放/暂停按 playWhenReady 与结束态判定纯规则、QueueAwarePlaybackPlayer hasPrevious/hasPreviousWindow 转发测试、媒体按键受控入口与清单非导出接收器门禁、PlaybackService 画中画切换与媒体按键命令源码门禁、MainActivity PiP 监听 playWhenReady 与参数刷新门禁）
[POS]: test/playback 的第二十一轮验收门禁。锁定缓冲/准备中可暂停、结束态可重播、上一首能力完整转发、冷启动媒体键经私有令牌转发且第三方显式 Intent 仍被拒绝。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import androidx.media3.common.Player
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import java.lang.reflect.Proxy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackRound21Test {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private class FakeQueueHandler(
        var nextAvailable: Boolean = true,
        var previousAvailable: Boolean = true,
    ) : PlaybackQueueCommandHandler {
        var previousCalls = 0

        override fun canGoNext(): Boolean = nextAvailable

        override fun canGoPrevious(): Boolean = previousAvailable

        override fun goNext(): Boolean = nextAvailable

        override fun goPrevious(): Boolean {
            previousCalls++
            return previousAvailable
        }
    }

    @Before
    fun setUp() {
        PlaybackQueueCommands.clearForTest()
    }

    @After
    fun tearDown() {
        PlaybackQueueCommands.clearForTest()
    }

    private fun mainSource(relativePath: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码：$relativePath", file.isFile)
        return KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    private fun manifestText(): String {
        val candidates = listOf(
            File(workingDir, "app/src/main/AndroidManifest.xml"),
            File(workingDir, "src/main/AndroidManifest.xml"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun pip_toggle_uses_play_when_ready_and_treats_ended_as_play() {
        assertEquals(
            "缓冲或准备中 playWhenReady 为真时应给出暂停动作",
            PipPlaybackToggle.PAUSE,
            resolvePipPlaybackToggle(
                playWhenReady = true,
                playbackState = Player.STATE_BUFFERING,
                hasMedia = true,
            ),
        )
        assertEquals(
            PipPlaybackToggle.PAUSE,
            resolvePipPlaybackToggle(
                playWhenReady = true,
                playbackState = Player.STATE_READY,
                hasMedia = true,
            ),
        )
        assertEquals(
            "暂停态应给出播放动作",
            PipPlaybackToggle.PLAY,
            resolvePipPlaybackToggle(
                playWhenReady = false,
                playbackState = Player.STATE_READY,
                hasMedia = true,
            ),
        )
        assertEquals(
            "结束态即使 playWhenReady 仍为真也必须显示播放并可重播",
            PipPlaybackToggle.PLAY,
            resolvePipPlaybackToggle(
                playWhenReady = true,
                playbackState = Player.STATE_ENDED,
                hasMedia = true,
            ),
        )
        assertEquals(
            "无媒体时给出播放动作",
            PipPlaybackToggle.PLAY,
            resolvePipPlaybackToggle(
                playWhenReady = true,
                playbackState = Player.STATE_READY,
                hasMedia = false,
            ),
        )
    }

    @Test
    fun queue_aware_player_forwards_has_previous_and_has_previous_window() {
        val handler = FakeQueueHandler(previousAvailable = true)
        PlaybackQueueCommands.register(handler)
        val delegate = Proxy.newProxyInstance(
            Player::class.java.classLoader,
            arrayOf(Player::class.java),
        ) { _, method, _ ->
            when (method.returnType) {
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                Long::class.javaPrimitiveType -> 0L
                Float::class.javaPrimitiveType -> 0f
                else -> null
            }
        } as Player
        val player = QueueAwarePlaybackPlayer(delegate)
        assertTrue(player.hasPrevious())
        assertTrue(player.hasPreviousWindow())
        assertTrue(player.hasPreviousMediaItem())

        handler.previousAvailable = false
        assertFalse(player.hasPrevious())
        assertFalse(player.hasPreviousWindow())
        assertFalse(player.hasPreviousMediaItem())

        player.seekToPrevious()
        assertEquals("seekToPrevious 必须继续转发队列桥", 1, handler.previousCalls)
    }

    @Test
    fun media_button_receiver_is_private_forwarder_with_recognized_key_filter() {
        val receiver = mainSource("playback/PlaybackMediaButtonReceiver.kt")
        assertTrue(
            "接收器只处理系统媒体键并过滤按下/重复事件",
            receiver.contains("shouldForwardMediaButtonEvent(action, keyEvent.action, keyEvent.repeatCount)") &&
                receiver.contains("isSupportedMediaButtonKeyCode(keyEvent.keyCode)"),
        )
        assertTrue(
            "服务未运行时经私有命令令牌工厂拉起前台播放服务",
            receiver.contains("if (PlaybackService.isRunning()) return") &&
                receiver.contains("PlaybackService.createMediaButtonIntent(context, keyEvent.keyCode)") &&
                receiver.contains("ContextCompat.startForegroundService(context.applicationContext, serviceIntent)") &&
                receiver.contains("AppLog.w("),
        )
        assertFalse(
            "接收器不得直接构造裸 PlaybackService Intent",
            receiver.contains("Intent(context, PlaybackService::class.java)"),
        )
        assertTrue(
            "支持的媒体键覆盖播放/暂停/切换/耳机钩键/停止/上一首/下一首",
            isSupportedMediaButtonKeyCode(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) &&
                isSupportedMediaButtonKeyCode(android.view.KeyEvent.KEYCODE_MEDIA_TOGGLE) &&
                isSupportedMediaButtonKeyCode(android.view.KeyEvent.KEYCODE_HEADSETHOOK) &&
                isSupportedMediaButtonKeyCode(android.view.KeyEvent.KEYCODE_MEDIA_PLAY) &&
                isSupportedMediaButtonKeyCode(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE) &&
                isSupportedMediaButtonKeyCode(android.view.KeyEvent.KEYCODE_MEDIA_STOP) &&
                isSupportedMediaButtonKeyCode(android.view.KeyEvent.KEYCODE_MEDIA_NEXT) &&
                isSupportedMediaButtonKeyCode(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS),
        )
        assertFalse(isSupportedMediaButtonKeyCode(android.view.KeyEvent.KEYCODE_VOLUME_UP))

        assertTrue(
            shouldForwardMediaButtonEvent(
                action = "android.intent.action.MEDIA_BUTTON",
                keyAction = android.view.KeyEvent.ACTION_DOWN,
                repeatCount = 0,
            ),
        )
        assertFalse(
            shouldForwardMediaButtonEvent(
                action = "android.intent.action.MEDIA_BUTTON",
                keyAction = android.view.KeyEvent.ACTION_UP,
                repeatCount = 0,
            ),
        )
        assertFalse(
            shouldForwardMediaButtonEvent(
                action = "android.intent.action.MEDIA_BUTTON",
                keyAction = android.view.KeyEvent.ACTION_DOWN,
                repeatCount = 1,
            ),
        )
        assertFalse(
            shouldForwardMediaButtonEvent(
                action = "android.intent.action.VIEW",
                keyAction = android.view.KeyEvent.ACTION_DOWN,
                repeatCount = 0,
            ),
        )

        val manifest = manifestText()
        val receiverEntry = Regex(
            """<receiver\b[^>]*android:name="\.playback\.PlaybackMediaButtonReceiver"[^>]*>(.*?)</receiver>""",
            RegexOption.DOT_MATCHES_ALL,
        ).find(manifest)?.value ?: throw AssertionError("AndroidManifest 缺少 PlaybackMediaButtonReceiver")
        assertTrue(
            "媒体按键接收器必须非导出以拒绝第三方伪造显式 Intent",
            receiverEntry.contains("android:exported=\"false\"") &&
                !receiverEntry.contains("android:exported=\"true\""),
        )
        assertTrue(
            "媒体按键接收器必须声明系统 MEDIA_BUTTON 广播过滤器",
            receiverEntry.contains("android:name=\"android.intent.action.MEDIA_BUTTON\""),
        )
    }

    @Test
    fun playback_service_handles_pip_toggle_by_play_when_ready_and_authorized_media_key() {
        val service = mainSource("playback/PlaybackService.kt")
        val toggleBlock = service.substringAfter("private fun togglePlaybackFromPip()")
            .substringBefore("private fun handleMediaButtonKeyCommand(")
        assertTrue(
            "画中画切换按 resolvePipPlaybackToggle 而非 isPlaying 决定暂停/播放",
            toggleBlock.contains("resolvePipPlaybackToggle(") &&
                toggleBlock.contains("playWhenReady = player.playWhenReady") &&
                toggleBlock.contains("playbackState = player.playbackState") &&
                toggleBlock.contains("hasMedia = player.mediaItemCount > 0") &&
                toggleBlock.contains("PipPlaybackToggle.PAUSE ->") &&
                toggleBlock.contains("PipPlaybackToggle.PLAY ->") &&
                !toggleBlock.contains("if (player.isPlaying)"),
        )
        val mediaKeyBlock = service.substringAfter("private fun handleMediaButtonKeyCommand(")
            .substringBefore("private fun playFromCommand(")
        assertTrue(
            "媒体按键入口支持播放/暂停/切换与切集并复用准备播放逻辑",
            mediaKeyBlock.contains("KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE") &&
                mediaKeyBlock.contains("KeyEvent.KEYCODE_MEDIA_PLAY") &&
                mediaKeyBlock.contains("KeyEvent.KEYCODE_MEDIA_PAUSE") &&
                mediaKeyBlock.contains("togglePlaybackFromPip()") &&
                mediaKeyBlock.contains("playFromCommand(source =") &&
                mediaKeyBlock.contains("PlaybackQueueCommands.goNext()") &&
                mediaKeyBlock.contains("PlaybackQueueCommands.goPrevious()"),
        )
        val playBlock = service.substringAfter("private fun playFromCommand(")
            .substringBefore("private fun seekFromPip(")
        assertTrue(
            "恢复播放经 ensurePreparedForPlayback 处理结束态/空闲态后调用 play",
            playBlock.contains("engine.ensurePreparedForPlayback()") &&
                playBlock.contains("player.play()"),
        )
        val onStart = service.substringAfter("override fun onStartCommand(")
            .substringBefore("private fun armForegroundStartWatchdog()")
        assertTrue(
            "ACTION_MEDIA_KEY 分支先布防前台启动看门狗再处理按键",
            onStart.contains("ACTION_MEDIA_KEY ->") &&
                onStart.contains("armForegroundStartWatchdog()") &&
                onStart.contains("handleMediaButtonKeyCommand(intent)"),
        )
        assertTrue(
            "媒体按键命令经私有令牌工厂注入令牌并纳入授权动作白名单",
            service.contains("createMediaButtonIntent(context: Context, keyCode: Int)") &&
                service.contains("createCommandIntent(context, ACTION_MEDIA_KEY)") &&
                service.contains("PlaybackService.ACTION_MEDIA_KEY,"),
        )
        val token = "token-123"
        assertTrue(isAuthorizedPlaybackServiceCommand(PlaybackService.ACTION_MEDIA_KEY, token, token))
        assertFalse(isAuthorizedPlaybackServiceCommand(PlaybackService.ACTION_MEDIA_KEY, null, token))
        assertFalse(isAuthorizedPlaybackServiceCommand(PlaybackService.ACTION_MEDIA_KEY, token, ""))
    }

    @Test
    fun main_activity_refreshes_pip_on_play_when_ready_and_builds_actions_from_toggle() {
        val main = mainSource("MainActivity.kt")
        val listenerBlock = main.substringAfter("private val pipPlayerListener")
            .substringBefore("override fun onPictureInPictureModeChanged(")
        assertTrue(
            "PiP 监听播放意图、播放态与正在播放变化并刷新参数",
            listenerBlock.contains("override fun onIsPlayingChanged(") &&
                listenerBlock.contains("override fun onPlayWhenReadyChanged(") &&
                listenerBlock.contains("override fun onPlaybackStateChanged(") &&
                Regex("""onPlayWhenReadyChanged\([\s\S]*?updatePictureInPictureParams\(\)""")
                    .containsMatchIn(listenerBlock),
        )
        assertTrue(
            "PiP 参数与动作按 resolvePipPlaybackToggle 结果构造",
            main.contains("resolvePipPlaybackToggleFor(player)") &&
                main.contains("buildPipParams(toggle = toggle") &&
                main.contains("buildPipActions(toggle)") &&
                main.contains("resolvePipPlaybackToggle(") &&
                main.contains("playWhenReady = runCatching { player?.playWhenReady == true }") &&
                main.contains("toggle == PipPlaybackToggle.PAUSE") &&
                !main.contains("buildPipActions(isPlaying)"),
        )
    }
}
