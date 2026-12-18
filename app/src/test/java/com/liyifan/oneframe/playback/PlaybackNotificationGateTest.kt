/*
[INPUT]: 依赖 JUnit 4、Media3 Player 与 test/testing.KotlinSourceScanner；依赖主源码 playback（buildQueueAwarePlayerCommands、PlaybackService.kt、PlaybackEngine.kt）与 strings_player 中英资源
[OUTPUT]: 导出 PlaybackNotificationGateTest（队列命令适配保留播放暂停与 seek 命令且按队列可切性增删上一首/下一首的纯规则测试，播放通知渠道本地化与低重要性配置、DefaultMediaNotificationProvider 渠道参数与小图标、sessionActivity/媒体按钮/队列命令刷新源码门禁，暂停态通知媒体动作不依赖 isPlaybackOngoing 而自启仍依赖的源码门禁，标题/艺术家/封面元数据源码门禁与渠道文案键中英断言）
[POS]: test/playback 的后台播放通知结构门禁。锁定 Media3 媒体会话通知的渠道名称与描述本地化、进度与 seek 能力保留、队列切歌动态命令、暂停态通知恢复门禁、点击回到播放页及元数据填充不回归。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlaybackNotificationGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun strippedSource(relativePath: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码文件 $relativePath", file.isFile)
        return KotlinSourceScanner.stripComments(file.readText(Charsets.UTF_8))
    }

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun queue_aware_commands_keep_play_pause_and_seek_commands() {
        val service = strippedSource("playback/PlaybackService.kt")
        val block = service
            .substringAfter("internal fun buildQueueAwarePlayerCommands(")
            .substringBefore("internal fun isAuthorizedPlaybackServiceCommand(")
        assertTrue(
            "队列命令适配必须基于原有命令集合 buildUpon 保留播放暂停与进度/快进快退命令",
            block.contains("baseCommands.buildUpon()"),
        )
        assertTrue(
            "不可切下一首时移除下一首命令，可切时添加下一首及下一媒体命令",
            block.contains(".removeIf(Player.COMMAND_SEEK_TO_NEXT, !canGoNext)") &&
                block.contains(".removeIf(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, !canGoNext)") &&
                block.contains(".addIf(Player.COMMAND_SEEK_TO_NEXT, canGoNext)") &&
                block.contains(".addIf(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, canGoNext)"),
        )
        assertTrue(
            "不可切上一首时移除上一首命令，可切时添加上一首及上一媒体命令",
            block.contains(".removeIf(Player.COMMAND_SEEK_TO_PREVIOUS, !canGoPrevious)") &&
                block.contains(".removeIf(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM, !canGoPrevious)") &&
                block.contains(".addIf(Player.COMMAND_SEEK_TO_PREVIOUS, canGoPrevious)") &&
                block.contains(".addIf(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM, canGoPrevious)"),
        )
        assertFalse(
            "不得移除播放暂停或进度跳转/快退/快进基础命令",
            block.contains("removeIf(Player.COMMAND_PLAY_PAUSE") ||
                block.contains("removeIf(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM") ||
                block.contains("removeIf(Player.COMMAND_SEEK_BACK") ||
                block.contains("removeIf(Player.COMMAND_SEEK_FORWARD"),
        )
    }

    @Test
    fun playback_service_configures_localized_channel_and_default_provider() {
        val service = strippedSource("playback/PlaybackService.kt")
        val onCreate = service
            .substringAfter("override fun onCreate()")
            .substringBefore("private fun refreshQueueCommands()")
        val ensureIndex = onCreate.indexOf("ensurePlaybackNotificationChannel(this)")
        val providerIndex = onCreate.indexOf("DefaultMediaNotificationProvider.Builder(this)")
        assertTrue("onCreate 必须创建本地化播放通知渠道", ensureIndex >= 0)
        assertTrue("通知渠道必须先于媒体通知提供者配置", providerIndex > ensureIndex)
        assertTrue(
            "媒体通知提供者必须配置 Media3 默认渠道 id 与本地化渠道名",
            onCreate.contains(".setChannelId(DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID)") &&
                onCreate.contains(".setChannelName(R.string.player_playback_channel_name)"),
        )
        assertTrue(
            "媒体通知必须保留应用通知小图标",
            onCreate.contains("notificationProvider.setSmallIcon(R.drawable.ic_notification_oneframe)"),
        )
        assertTrue(
            "媒体通知提供者必须交给 MediaSessionService",
            onCreate.contains("setMediaNotificationProvider(notificationProvider)"),
        )

        val channelBlock = service
            .substringAfter("internal fun ensurePlaybackNotificationChannel(")
            .substringBefore("internal fun buildQueueAwarePlayerCommands")
        assertTrue("播放渠道必须创建 NotificationChannel", channelBlock.contains("NotificationChannel("))
        assertTrue(
            "播放渠道复用 Media3 默认渠道 id 以保留既有用户设置",
            channelBlock.contains("DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID"),
        )
        assertTrue(
            "播放渠道必须使用低重要性与本地化名称描述",
            channelBlock.contains("NotificationManager.IMPORTANCE_LOW") &&
                channelBlock.contains("R.string.player_playback_channel_name") &&
                channelBlock.contains("R.string.player_playback_channel_description"),
        )
        assertTrue(
            "播放渠道不显示角标且静音",
            channelBlock.contains("setShowBadge(false)") &&
                channelBlock.contains("setSound(null, null)") &&
                channelBlock.contains("enableVibration(false)"),
        )
        assertTrue(
            "播放渠道创建失败必须记录日志而不崩溃",
            channelBlock.contains("AppLog.w("),
        )
    }

    @Test
    fun playback_notification_keeps_session_activity_media_buttons_and_queue_refresh() {
        val service = strippedSource("playback/PlaybackService.kt")
        assertTrue(
            "会话点击目标必须指向播放页深链",
            service.contains("setSessionActivity(buildSessionActivity(currentMediaId()))") &&
                service.contains("session.setSessionActivity(buildSessionActivity(currentMediaId()))"),
        )
        assertTrue(
            "队列可切性变化必须刷新已连接控制者命令",
            service.contains("PlaybackQueueCommands.addListener(queueCommandsListener)") &&
                service.contains("refreshQueueCommands()") &&
                service.contains("session.setAvailableCommands(controller, sessionCommands, commands)"),
        )
        val mediaButtonBlock = service
            .substringAfter("override fun onMediaButtonEvent(")
            .substringBefore("private val playerListener")
        assertTrue(
            "媒体上一首/下一首按键必须转发到队列桥",
            mediaButtonBlock.contains("KeyEvent.KEYCODE_MEDIA_NEXT") &&
                mediaButtonBlock.contains("KeyEvent.KEYCODE_MEDIA_PREVIOUS") &&
                mediaButtonBlock.contains("PlaybackQueueCommands.goNext()") &&
                mediaButtonBlock.contains("PlaybackQueueCommands.goPrevious()"),
        )
        val onConnect = service
            .substringAfter("override fun onConnect(")
            .substringBefore("override fun onPlayerCommandRequest(")
        assertTrue(
            "连接控制者时按队列能力暴露上一首/下一首命令",
            onConnect.contains("buildQueueAwarePlayerCommands("),
        )
    }

    @Test
    fun playback_metadata_provides_title_artist_and_artwork_for_notification() {
        val engine = strippedSource("playback/PlaybackEngine.kt")
        assertTrue("播放元数据必须写入标题", engine.contains("metadataBuilder.setTitle(title)"))
        assertTrue("播放元数据必须写入艺术家", engine.contains("metadataBuilder.setArtist(resolvedArtist)"))
        assertTrue(
            "播放元数据必须写入封面地址",
            engine.contains("metadataBuilder.setArtworkUri(Uri.parse(artworkUri))"),
        )
    }

    @Test
    fun paused_notification_media_action_gate_does_not_require_ongoing_playback() {
        val service = strippedSource("playback/PlaybackService.kt")
        val onStartCommand = service
            .substringAfter("override fun onStartCommand(")
            .substringBefore("private fun armForegroundStartWatchdog()")
        val trustedMediaCall = onStartCommand
            .substringAfter("isTrustedMediaSessionAction(")
            .substringBefore("isMedia3SelfStartCommand(")
        assertTrue(
            "媒体通知动作必须按当前随机会话 URI 校验",
            trustedMediaCall.contains("expectedSessionId = SESSION_ID"),
        )
        assertFalse(
            "暂停退前台后媒体通知动作不得再以 isPlaybackOngoing 为前提",
            trustedMediaCall.contains("isPlaybackOngoing"),
        )
        val selfStartCall = onStartCommand
            .substringAfter("isMedia3SelfStartCommand(")
            .substringBefore("if (!isAuthorizedCommand")
        assertTrue(
            "非播放中空 action 无令牌自启仍须以 isPlaybackOngoing 为前提",
            selfStartCall.contains("isPlaybackOngoing = isPlaybackOngoing()"),
        )
    }

    @Test
    fun playback_channel_strings_exist_in_both_locales() {
        val zh = resource("values/strings_player.xml")
        val en = resource("values-en/strings_player.xml")
        for (key in listOf("player_playback_channel_name", "player_playback_channel_description")) {
            assertTrue("中文 strings_player 缺少 $key", zh.contains("name=\"$key\""))
            assertTrue("英文 strings_player 缺少 $key", en.contains("name=\"$key\""))
        }
    }
}
