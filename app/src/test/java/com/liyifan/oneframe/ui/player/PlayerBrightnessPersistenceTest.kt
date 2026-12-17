/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines.runBlocking 与主源码同包 PlayerBrightnessPersistence、PlayerBrightnessStorage、PlayerBrightnessWriteCoordinator
[OUTPUT]: 导出 PlayerBrightnessPersistenceTest（亮度夹取/跟随系统编码、损坏回退、系统原始值换算、写入协调器代际丢弃过期写入与乱序覆盖时序）
[POS]: ui/player 播放亮度持久化纯规则与写入时序单元测试，锁定跨会话亮度记忆、跟随系统的边界行为与快速拖动/清空时最新值最终生效。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerBrightnessPersistenceTest {
    @Test
    fun normalizeClampsManualBrightnessAndTreatsNonPositiveAsFollowSystem() {
        assertNull(PlayerBrightnessPersistence.normalize(null))
        assertNull(PlayerBrightnessPersistence.normalize(0f))
        assertNull(PlayerBrightnessPersistence.normalize(-0.2f))
        assertNull(PlayerBrightnessPersistence.normalize(Float.NaN))
        assertEquals(0.01f, PlayerBrightnessPersistence.normalize(0.001f)!!, 0.0001f)
        assertEquals(1f, PlayerBrightnessPersistence.normalize(2f)!!, 0.0001f)
        assertEquals(0.42f, PlayerBrightnessPersistence.normalize(0.42f)!!, 0.0001f)
    }

    @Test
    fun encodeDecodeRoundTripAndRejectCorruptValues() {
        val encoded = PlayerBrightnessPersistence.encode(0.65f)
        assertEquals(0.65f, PlayerBrightnessPersistence.decode(encoded)!!, 0.0001f)
        assertNull(PlayerBrightnessPersistence.encode(null))
        assertNull(PlayerBrightnessPersistence.decode(null))
        assertNull(PlayerBrightnessPersistence.decode("bad"))
        assertNull(PlayerBrightnessPersistence.decode("v1:not-a-number"))
        assertNull(PlayerBrightnessPersistence.decode("v1:0"))
    }

    @Test
    fun systemSettingConversionFallsBackAndClamps() {
        assertEquals(0.5f, PlayerBrightnessPersistence.fromSystemSetting(null), 0.0001f)
        assertEquals(0.5f, PlayerBrightnessPersistence.fromSystemSetting(-1), 0.0001f)
        assertEquals(0.01f, PlayerBrightnessPersistence.fromSystemSetting(0), 0.0001f)
        assertEquals(1f, PlayerBrightnessPersistence.fromSystemSetting(255), 0.0001f)
        assertEquals(0.6f, PlayerBrightnessPersistence.fromSystemSetting(153), 0.001f)
    }

    private class RecordingBrightnessStorage : PlayerBrightnessStorage {
        val operations = mutableListOf<String>()

        override fun load(): Float? = null

        override fun save(value: Float) {
            operations += "save:$value"
        }

        override fun clear() {
            operations += "clear"
        }
    }

    @Test
    fun coordinatorDropsStalePendingWritesAndKeepsLatestOperation() = runBlocking {
        val storage = RecordingBrightnessStorage()
        val coordinator = PlayerBrightnessWriteCoordinator(storage)
        val olderSave = coordinator.enqueueSave(0.2f)
        val newerSave = coordinator.enqueueSave(0.8f)
        val clear = coordinator.enqueueClear()
        coordinator.execute(olderSave)
        coordinator.execute(newerSave)
        coordinator.execute(clear)
        assertEquals(listOf("clear"), storage.operations)
    }

    @Test
    fun coordinatorDiscardsOutOfOrderOlderWriteAfterNewerEnqueued() = runBlocking {
        val storage = RecordingBrightnessStorage()
        val coordinator = PlayerBrightnessWriteCoordinator(storage)
        val first = coordinator.enqueueSave(0.3f)
        val second = coordinator.enqueueSave(0.7f)
        // 模拟 IO 乱序：新写入先执行，旧写入后到也必须被代际丢弃。
        coordinator.execute(second)
        coordinator.execute(first)
        assertEquals(listOf("save:0.7"), storage.operations)

        val afterClear = coordinator.enqueueSave(0.4f)
        coordinator.execute(afterClear)
        assertEquals(listOf("save:0.7", "save:0.4"), storage.operations)
    }
}
