/*
[INPUT]: 依赖 JUnit 4 与主源码 ui.theme.AppPlayerLayout
[OUTPUT]: 导出 PlayerLayoutTokensTest（横屏音频页歌词块预留 72dp、封面信息区预留 64dp 与封面最小边长 72dp 语义 token 数值断言，1 个用例）
[POS]: test/ui/theme 的播放器布局 token 纯 JVM 单测。锁定横屏音频页高度预算使用的歌词/封面信息/最小封面 token，供 PlayerAudioLayout 引用并防止裸 dp 常量回流。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerLayoutTokensTest {
    @Test
    fun app_player_layout_exposes_landscape_audio_reserve_tokens() {
        assertEquals(72f, AppPlayerLayout.landscapeLyricsReserve.value, 0f)
        assertEquals(64f, AppPlayerLayout.landscapeArtworkChromeReserve.value, 0f)
        assertEquals(72f, AppPlayerLayout.landscapeArtworkMinSize.value, 0f)
        assertTrue(
            "歌词块预留高度必须覆盖至少一行歌词并高于最小封面边长",
            AppPlayerLayout.landscapeLyricsReserve >= AppPlayerLayout.landscapeArtworkMinSize,
        )
    }
}
