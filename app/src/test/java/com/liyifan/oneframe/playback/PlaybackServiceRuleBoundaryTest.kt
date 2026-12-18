/*
[INPUT]: 依赖 JUnit 4、Media3 Player 与主源码 playback（isAuthorizedPlaybackServiceCommand、isTrustedPlaybackController、isMedia3SelfStartCommand、shouldStopServiceOnUnauthorizedStart、shouldPromoteForegroundOnUnauthorizedStart、resolvePipPlaybackToggle、PipPlaybackToggle、PlaybackService）
[OUTPUT]: 导出 PlaybackServiceRuleBoundaryTest（命令授权空动作/空字符串/空令牌边界、可信控制器空包名与受信任优先、Media3 自启空字符串动作边界、未授权停服与补前台互补矩阵、画中画切换全状态矩阵，3 个用例）
[POS]: test/playback 的播放服务纯规则边界测试。补足既有门禁未覆盖的空值组合与互补关系，不重复完整矩阵。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackServiceRuleBoundaryTest {
    @Test
    fun command_auth_and_controller_trust_handle_empty_and_null_boundaries() {
        val token = "token-123"
        assertFalse(isAuthorizedPlaybackServiceCommand(action = null, commandToken = null, expectedToken = token))
        assertFalse(isAuthorizedPlaybackServiceCommand(action = null, commandToken = "other", expectedToken = token))
        assertFalse(isAuthorizedPlaybackServiceCommand(action = "", commandToken = token, expectedToken = token))
        assertFalse(isAuthorizedPlaybackServiceCommand(action = null, commandToken = null, expectedToken = ""))
        assertFalse(isAuthorizedPlaybackServiceCommand(action = null, commandToken = "", expectedToken = ""))
        assertTrue(isAuthorizedPlaybackServiceCommand(action = null, commandToken = token, expectedToken = token))
        assertTrue(
            isAuthorizedPlaybackServiceCommand(
                action = PlaybackService.ACTION_MEDIA_KEY,
                commandToken = token,
                expectedToken = token,
            ),
        )

        assertTrue(
            "Media3 判定受信任的控制者即使包名为空也放行",
            isTrustedPlaybackController(
                controllerPackageName = null,
                isTrustedController = true,
                ownPackageName = "com.liyifan.oneframe",
            ),
        )
        assertFalse(
            "空包名未受信任拒绝",
            isTrustedPlaybackController(
                controllerPackageName = "",
                isTrustedController = false,
                ownPackageName = "",
            ),
        )
        assertFalse(
            "包名与空自包名不得误匹配",
            isTrustedPlaybackController(
                controllerPackageName = "com.liyifan.oneframe",
                isTrustedController = false,
                ownPackageName = "",
            ),
        )
    }

    @Test
    fun self_start_and_unauthorized_start_rules_cover_empty_action_and_complement() {
        assertFalse(
            "空字符串动作不是空 action 自启",
            isMedia3SelfStartCommand(action = "", commandToken = null, isPlaybackOngoing = true),
        )
        assertTrue(
            isMedia3SelfStartCommand(action = null, commandToken = null, isPlaybackOngoing = true),
        )
        assertFalse(
            isMedia3SelfStartCommand(action = null, commandToken = "token", isPlaybackOngoing = true),
        )

        for (hasLoadedMedia in listOf(false, true)) {
            for (isPlaying in listOf(false, true)) {
                val stop = shouldStopServiceOnUnauthorizedStart(hasLoadedMedia, isPlaying)
                val promote = shouldPromoteForegroundOnUnauthorizedStart(hasLoadedMedia, isPlaying)
                assertTrue("停服与补前台必须互补", stop != promote)
                assertEquals(!hasLoadedMedia && !isPlaying, stop)
            }
        }
    }

    @Test
    fun pip_toggle_matrix_prioritizes_missing_media_and_ended_state() {
        val states = listOf(
            Player.STATE_IDLE,
            Player.STATE_BUFFERING,
            Player.STATE_READY,
            Player.STATE_ENDED,
        )
        for (state in states) {
            assertEquals(
                "无媒体时始终为播放 state=$state",
                PipPlaybackToggle.PLAY,
                resolvePipPlaybackToggle(playWhenReady = true, playbackState = state, hasMedia = false),
            )
            val expectedWithMedia = if (state == Player.STATE_ENDED) {
                PipPlaybackToggle.PLAY
            } else {
                PipPlaybackToggle.PAUSE
            }
            assertEquals(
                "有媒体时仅结束态回播放，其余按 playWhenReady 判定 state=$state",
                expectedWithMedia,
                resolvePipPlaybackToggle(playWhenReady = true, playbackState = state, hasMedia = true),
            )
            if (state != Player.STATE_ENDED) {
                assertEquals(
                    "暂停态有媒体给出播放 state=$state",
                    PipPlaybackToggle.PLAY,
                    resolvePipPlaybackToggle(playWhenReady = false, playbackState = state, hasMedia = true),
                )
            }
        }
    }
}
