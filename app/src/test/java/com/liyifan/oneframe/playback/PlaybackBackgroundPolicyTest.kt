/*
[INPUT]: 依赖 JUnit 4 与主源码 playback.shouldPauseOnActivityStop
[OUTPUT]: 导出 PlaybackBackgroundPolicyTest（后台播放关闭时后台 STOP 暂停、配置重建与画中画不暂停、后台播放开启不暂停）
[POS]: test/playback 的后台暂停纯规则单元测试。锁定旋转/配置重建不因 backgroundPlayback=false 暂停播放的回归行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackBackgroundPolicyTest {
    @Test
    fun pauses_only_when_background_playback_disabled_on_real_background_stop() {
        assertTrue(
            shouldPauseOnActivityStop(
                backgroundPlayback = false,
                isInPictureInPicture = false,
                isChangingConfigurations = false,
            ),
        )
    }

    @Test
    fun configuration_change_never_pauses() {
        assertFalse(
            shouldPauseOnActivityStop(
                backgroundPlayback = false,
                isInPictureInPicture = false,
                isChangingConfigurations = true,
            ),
        )
    }

    @Test
    fun picture_in_picture_and_background_playback_do_not_pause() {
        assertFalse(
            shouldPauseOnActivityStop(
                backgroundPlayback = false,
                isInPictureInPicture = true,
                isChangingConfigurations = false,
            ),
        )
        assertFalse(
            shouldPauseOnActivityStop(
                backgroundPlayback = true,
                isInPictureInPicture = false,
                isChangingConfigurations = false,
            ),
        )
    }
}
