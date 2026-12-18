/*
[INPUT]: 依赖 JUnit 4、Media3 Player/Player.Commands、test/testing.FakePlayerBackend、主源码 playback（QueueAwarePlaybackPlayer、PlaybackQueueCommands、PlaybackQueueCommandHandler、buildQueueAwarePlayerCommands）
[OUTPUT]: 导出 QueueAwarePlaybackPlayerTest（availableCommands/isCommandAvailable 按处理器可切性增删并保留基础命令、hasNext/hasNextMediaItem/hasNextWindow/hasPreviousMediaItem 转发、next 与 seekToNext 系列、seekToPrevious 系列全部转发队列桥且不调用委托人 seek/next、buildQueueAwarePlayerCommands 纯增删边界，5 个用例）
[POS]: test/playback 的 MediaSession 播放器适配器纯 JVM 单测。用 Proxy Player 替身验证队列命令桥只驱动播放队列、不触碰 ExoPlayer 单条目时间线。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import androidx.media3.common.Player
import com.liyifan.oneframe.testing.FakePlayerBackend
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class QueueAwarePlaybackPlayerTest {
    private class FakeQueueHandler(
        var nextAvailable: Boolean = false,
        var previousAvailable: Boolean = false,
    ) : PlaybackQueueCommandHandler {
        var nextCalls = 0
        var previousCalls = 0

        override fun canGoNext(): Boolean = nextAvailable

        override fun canGoPrevious(): Boolean = previousAvailable

        override fun goNext(): Boolean {
            nextCalls++
            return nextAvailable
        }

        override fun goPrevious(): Boolean {
            previousCalls++
            return previousAvailable
        }
    }

    private fun mainSource(relativePath: String): String {
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(
            File(System.getProperty("user.dir") ?: ".").absoluteFile,
        )
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == relativePath }
        return KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Before
    fun setUp() {
        PlaybackQueueCommands.clearForTest()
    }

    @After
    fun tearDown() {
        PlaybackQueueCommands.clearForTest()
    }

    @Test
    fun available_commands_and_is_command_available_delegate_to_queue_aware_builder() {
        // Player.Commands 依赖 Android SparseBooleanArray，纯 JVM 无法构造；改以源码门禁锁定命令集装配。
        val adapter = mainSource("playback/QueueAwarePlaybackPlayer.kt")
        assertTrue(
            "可用命令必须按队列可切性经 buildQueueAwarePlayerCommands 动态增删",
            adapter.contains("override fun getAvailableCommands(): Player.Commands = buildQueueAwarePlayerCommands(") &&
                adapter.contains("baseCommands = super.getAvailableCommands()") &&
                adapter.contains("canGoNext = PlaybackQueueCommands.canGoNext()") &&
                adapter.contains("canGoPrevious = PlaybackQueueCommands.canGoPrevious()") &&
                adapter.contains("override fun isCommandAvailable(command: Int): Boolean = getAvailableCommands().contains(command)"),
        )
        val service = mainSource("playback/PlaybackService.kt")
        val builder = service.substringAfter("internal fun buildQueueAwarePlayerCommands(")
            .substringBefore("internal fun shouldStopServiceOnUnauthorizedStart(")
        listOf(
            "Player.COMMAND_SEEK_TO_NEXT",
            "Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM",
            "Player.COMMAND_SEEK_TO_PREVIOUS",
            "Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM",
        ).forEach { command ->
            assertTrue("$command 必须按可切性移除", builder.contains(".removeIf($command,"))
            assertTrue("$command 必须按可切性加入", builder.contains(".addIf($command,"))
        }
        assertTrue("基础命令必须保留", builder.contains("baseCommands.buildUpon()"))
    }

    @Test
    fun has_next_and_has_previous_media_item_follow_handlers() {
        val backend = FakePlayerBackend()
        val player = QueueAwarePlaybackPlayer(backend.player)

        assertFalse(player.hasNext())
        assertFalse(player.hasNextMediaItem())
        assertFalse(player.hasNextWindow())
        assertFalse(player.hasPreviousMediaItem())

        val handler = FakeQueueHandler(nextAvailable = true, previousAvailable = false)
        PlaybackQueueCommands.register(handler)
        assertTrue(player.hasNext())
        assertTrue(player.hasNextMediaItem())
        assertTrue(player.hasNextWindow())
        assertFalse(player.hasPreviousMediaItem())

        handler.nextAvailable = false
        handler.previousAvailable = true
        assertFalse(player.hasNext())
        assertFalse(player.hasNextMediaItem())
        assertFalse(player.hasNextWindow())
        assertTrue(player.hasPreviousMediaItem())
        assertFalse(backend.invocations.any { name -> name.startsWith("hasNext") || name.startsWith("hasPrevious") })
    }

    @Test
    fun next_and_seek_queue_commands_forward_to_bridge_without_delegate_seek() {
        val backend = FakePlayerBackend()
        val player = QueueAwarePlaybackPlayer(backend.player)
        val handler = FakeQueueHandler(nextAvailable = true, previousAvailable = true)
        PlaybackQueueCommands.register(handler)

        player.next()
        player.seekToNext()
        player.seekToNextMediaItem()
        player.seekToNextWindow()
        assertEquals(4, handler.nextCalls)

        player.seekToPrevious()
        player.seekToPreviousMediaItem()
        player.seekToPreviousWindow()
        assertEquals(3, handler.previousCalls)

        handler.nextAvailable = false
        handler.previousAvailable = false
        player.next()
        player.seekToPrevious()
        assertEquals(5, handler.nextCalls)
        assertEquals(4, handler.previousCalls)

        val forbidden = setOf(
            "next",
            "seekToNext",
            "seekToNextMediaItem",
            "seekToNextWindow",
            "seekToPrevious",
            "seekToPreviousMediaItem",
            "seekToPreviousWindow",
            "seekTo",
        )
        assertTrue(
            "队列适配器不得调用委托人 seek/next：${backend.invocations}",
            backend.invocations.none { name -> name in forbidden },
        )
    }

    @Test
    fun no_handler_queue_commands_are_safe_noops() {
        val backend = FakePlayerBackend()
        val player = QueueAwarePlaybackPlayer(backend.player)

        player.next()
        player.seekToNext()
        player.seekToNextMediaItem()
        player.seekToNextWindow()
        player.seekToPrevious()
        player.seekToPreviousMediaItem()
        player.seekToPreviousWindow()

        assertTrue(backend.invocations.isEmpty())
    }

    @Test
    fun queue_commands_are_never_taken_from_the_delegate_timeline() {
        val backend = FakePlayerBackend()
        val player = QueueAwarePlaybackPlayer(backend.player)
        val handler = FakeQueueHandler(nextAvailable = true, previousAvailable = true)
        PlaybackQueueCommands.register(handler)

        player.hasNext()
        player.hasNextMediaItem()
        player.hasNextWindow()
        player.hasPreviousMediaItem()
        assertTrue(
            "队列可用性判定不得回退到委托时间线：${backend.invocations}",
            backend.invocations.none { name -> name.startsWith("hasNext") || name.startsWith("hasPrevious") },
        )
    }
}
