/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.PlaybackRestartAction 与 PlaybackRestartPolicy
[OUTPUT]: 导出 PlaybackRestartPolicyTest（空闲态 PREPARE、结束态 SEEK_TO_START、就绪/缓冲态 NONE、空闲优先于结束态 4 个用例）
[POS]: domain 层挂件/磁贴播放前准备规则的单元测试。锁定播完结束态必须回到开头而非直接 play、空闲态先 prepare 的行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackRestartPolicyTest {
    @Test
    fun idle_player_requires_prepare() {
        assertEquals(
            PlaybackRestartAction.PREPARE,
            PlaybackRestartPolicy.resolve(isIdle = true, isEnded = false),
        )
    }

    @Test
    fun ended_player_requires_seek_to_start() {
        assertEquals(
            PlaybackRestartAction.SEEK_TO_START,
            PlaybackRestartPolicy.resolve(isIdle = false, isEnded = true),
        )
    }

    @Test
    fun ready_or_buffering_player_needs_no_restart_action() {
        assertEquals(
            PlaybackRestartAction.NONE,
            PlaybackRestartPolicy.resolve(isIdle = false, isEnded = false),
        )
    }

    @Test
    fun idle_takes_precedence_over_ended() {
        assertEquals(
            PlaybackRestartAction.PREPARE,
            PlaybackRestartPolicy.resolve(isIdle = true, isEnded = true),
        )
    }
}
