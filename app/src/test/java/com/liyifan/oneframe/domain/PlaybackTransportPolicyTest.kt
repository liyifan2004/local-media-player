/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.PlaybackTransportPolicy
[OUTPUT]: 导出 PlaybackTransportPolicyTest（网络 URI 判定与网络超时/重试/缓冲阈值常量约束测试）
[POS]: domain 层播放传输规则的单元测试。锁定 HTTPS/HTTP 网络直链切换网络唤醒模式、本地 content/file/resource 与裸路径保持本地模式，以及配置常量合法性。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackTransportPolicyTest {
    @Test
    fun http_and_https_uris_are_remote() {
        assertTrue(PlaybackTransportPolicy.isRemoteUri("https://example.com/video.mp4"))
        assertTrue(PlaybackTransportPolicy.isRemoteUri("HTTP://example.com/live.m3u8"))
        assertTrue(PlaybackTransportPolicy.isRemoteUri("  https://cdn.example.com/a.mkv  "))
    }

    @Test
    fun local_and_blank_uris_are_not_remote() {
        assertFalse(PlaybackTransportPolicy.isRemoteUri("content://media/external/video/media/1"))
        assertFalse(PlaybackTransportPolicy.isRemoteUri("file:///storage/emulated/0/a.mp4"))
        assertFalse(PlaybackTransportPolicy.isRemoteUri("android.resource://com.liyifan.oneframe/1"))
        assertFalse(PlaybackTransportPolicy.isRemoteUri("/storage/emulated/0/a.mp4"))
        assertFalse(PlaybackTransportPolicy.isRemoteUri(null))
        assertFalse(PlaybackTransportPolicy.isRemoteUri(""))
        assertFalse(PlaybackTransportPolicy.isRemoteUri("   "))
        assertFalse(PlaybackTransportPolicy.isRemoteUri("ftp://example.com/a.mp4"))
    }

    @Test
    fun transport_thresholds_are_positive_and_ordered() {
        assertEquals(15_000, PlaybackTransportPolicy.NETWORK_CONNECT_TIMEOUT_MS)
        assertEquals(30_000, PlaybackTransportPolicy.NETWORK_READ_TIMEOUT_MS)
        assertTrue(PlaybackTransportPolicy.NETWORK_LOAD_ERROR_RETRY_COUNT >= 1)
        assertTrue(
            PlaybackTransportPolicy.LOAD_CONTROL_BUFFER_FOR_PLAYBACK_MS <=
                PlaybackTransportPolicy.LOAD_CONTROL_MIN_BUFFER_MS,
        )
        assertTrue(
            PlaybackTransportPolicy.LOAD_CONTROL_MIN_BUFFER_MS <=
                PlaybackTransportPolicy.LOAD_CONTROL_MAX_BUFFER_MS,
        )
        assertTrue(
            PlaybackTransportPolicy.LOAD_CONTROL_BUFFER_FOR_PLAYBACK_MS <=
                PlaybackTransportPolicy.LOAD_CONTROL_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS,
        )
    }
}
