/*
[INPUT]: 依赖 JUnit 4 与主源码同包 PlayerBrightnessPersistence
[OUTPUT]: 导出 PlayerBrightnessPersistenceTest（亮度夹取/跟随系统编码、损坏回退、系统原始值换算）
[POS]: ui/player 播放亮度持久化纯规则单元测试，锁定跨会话亮度记忆与跟随系统的边界行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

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
}
