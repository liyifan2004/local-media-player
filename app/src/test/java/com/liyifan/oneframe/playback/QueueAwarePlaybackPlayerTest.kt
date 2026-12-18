/*
[INPUT]: 依赖 JUnit 4、Media3 Player/Player.Commands、test/testing.FakePlayerBackend、主源码 playback（QueueAwarePlaybackPlayer、PlaybackQueueCommands、PlaybackQueueCommandHandler、buildQueueAwarePlayerCommands）
[OUTPUT]: 导出 QueueAwarePlaybackPlayerTest（availableCommands/isCommandAvailable 按处理器可切性增删并保留基础命令、hasNext/hasNextMediaItem/hasNextWindow/hasPreviousMediaItem 转发、next/seekToNext*/seekToPrevious* 全部转发队列桥且不调用委托人 seek/next、buildQueueAwarePlayerCommands 纯增删边界，5 个用例）
[POS]: test/playback 的 MediaSession 播放器适配器纯 JVM 单测。用 Proxy Player 替身验证队列命令桥只驱动播放队列、不触碰 ExoPlayer 单条目时间线。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import androidx.media3.common.Player
import com.liyifan.oneframe.testing.FakePlayerBackend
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

    private val queueCommands = listOf(
        Player.COMMAND_SEEK_TO_NEXT,
        Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
        Player.COMMAND_SEEK_TO_PREVIOUS,
        Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
    )

    private fun baseCommands(): Player.Commands = Player.Commands.Builder()
        .add(Player.COMMAND_PLAY_PAUSE)
        .add(Player.COMMAND_SEEK_BACK)
        .add(Player.COMMAND_SEEK_FORWARD)
        .add(Player.COMMAND_SEEK_TO_NEXT)
        .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
        .add(Player.COMMAND_SEEK_TO_PREVIOUS)
        .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
        .build()

    @Before
    fun setUp() {
        PlaybackQueueCommands.clearForTest()
    }

    @After
    fun tearDown() {
        PlaybackQueueCommands.clearForTest()
    }

    @Test
    fun available_commands_follow_queue_availability_and_preserve_base_commands() {
        val backend = FakePlayerBackend(baseCommands())
        val player = QueueAwarePlaybackPlayer(backend.player)

        val withoutHandler = player.availableCommands
        queueCommands.forEach { command ->
            assertFalse("无处理器时不得暴露队列命令 $command", withoutHandler.contains(command))
            assertFalse(player.isCommandAvailable(command))
        }
        assertTrue(withoutHandler.contains(Player.COMMAND_PLAY_PAUSE))
        assertTrue(withoutHandler.contains(Player.COMMAND_SEEK_BACK))
        assertTrue(withoutHandler.contains(Player.COMMAND_SEEK_FORWARD))
        assertTrue(player.isCommandAvailable(Player.COMMAND_PLAY_PAUSE))

        val handler = FakeQueueHandler(nextAvailable = true, previousAvailable = false)
        PlaybackQueueCommands.register(handler)
        val nextOnly = player.availableCommands
        assertTrue(nextOnly.contains(Player.COMMAND_SEEK_TO_NEXT))
        assertTrue(nextOnly.contains(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM))
        assertFalse(nextOnly.contains(Player.COMMAND_SEEK_TO_PREVIOUS))
        assertFalse(nextOnly.contains(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM))
        assertTrue(player.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT))
        assertFalse(player.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS))
        assertTrue(nextOnly.contains(Player.COMMAND_PLAY_PAUSE))

        handler.nextAvailable = false
        handler.previousAvailable = true
        val previousOnly = player.availableCommands
        assertFalse(previousOnly.contains(Player.COMMAND_SEEK_TO_NEXT))
        assertFalse(previousOnly.contains(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM))
        assertTrue(previousOnly.contains(Player.COMMAND_SEEK_TO_PREVIOUS))
        assertTrue(previousOnly.contains(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM))

        handler.nextAvailable = true
        queueCommands.forEach { command ->
            assertTrue(player.availableCommands.contains(command))
            assertTrue(player.isCommandAvailable(command))
        }
        assertTrue(backend.invocations.contains("getAvailableCommands"))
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
    fun build_queue_aware_commands_adds_and_removes_only_queue_commands() {
        val minimal = Player.Commands.Builder()
            .add(Player.COMMAND_PLAY_PAUSE)
            .build()
        val added = buildQueueAwarePlayerCommands(
            baseCommands = minimal,
            canGoNext = true,
            canGoPrevious = false,
        )
        assertTrue(added.contains(Player.COMMAND_PLAY_PAUSE))
        assertTrue(added.contains(Player.COMMAND_SEEK_TO_NEXT))
        assertTrue(added.contains(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM))
        assertFalse(added.contains(Player.COMMAND_SEEK_TO_PREVIOUS))
        assertFalse(added.contains(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM))

        val removed = buildQueueAwarePlayerCommands(
            baseCommands = baseCommands(),
            canGoNext = false,
            canGoPrevious = false,
        )
        queueCommands.forEach { command -> assertFalse(removed.contains(command)) }
        assertTrue(removed.contains(Player.COMMAND_PLAY_PAUSE))
        assertTrue(removed.contains(Player.COMMAND_SEEK_BACK))
        assertTrue(removed.contains(Player.COMMAND_SEEK_FORWARD))
    }
}
