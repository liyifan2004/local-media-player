/*
[INPUT]: 依赖 Compose UI Test、LocalMediaPlayerTheme、ui.components.PlayerGestureLayer/PlayerGestureHandlers、同包 LongPressSpeedBanner/PlayerHudPill/PlayerHud 与 material3 图标；依赖 JUnit4 断言
[OUTPUT]: 导出 PlayerFeedbackTest（长按显示 2x 倍速提示条、松手切换为恢复倍速 HUD 的集成仪器测试）
[POS]: androidTest 的播放器长按反馈测试。组合真实手势层与长按提示条/HUD 组件，验证长按开始与松手后的界面反馈切换。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.liyifan.localmediaplayer.ui.components.PlayerGestureHandlers
import com.liyifan.localmediaplayer.ui.components.PlayerGestureLayer
import com.liyifan.localmediaplayer.ui.theme.LocalMediaPlayerTheme
import org.junit.Rule
import org.junit.Test

class PlayerFeedbackTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun long_press_shows_banner_then_restore_hud_on_release() {
        composeRule.setContent {
            LocalMediaPlayerTheme {
                var holding by remember { mutableStateOf(false) }
                var hud by remember { mutableStateOf<PlayerHud?>(null) }
                Box(modifier = Modifier.fillMaxSize()) {
                    PlayerGestureLayer(
                        handlers = PlayerGestureHandlers(
                            onTap = {},
                            onDoubleTap = { _, _ -> },
                            onLongPressStart = { holding = true },
                            onLongPressEnd = {
                                holding = false
                                hud = PlayerHud(
                                    icon = Icons.Rounded.Speed,
                                    text = "恢复 1.5x 倍速",
                                )
                            },
                            onHorizontalDragStart = {},
                            onHorizontalDrag = {},
                            onHorizontalDragEnd = {},
                            onVerticalDragStart = {},
                            onVerticalDrag = {},
                            onVerticalDragEnd = {},
                        ),
                        modifier = Modifier.matchParentSize(),
                    )
                    if (holding) {
                        LongPressSpeedBanner(modifier = Modifier.align(Alignment.TopCenter))
                    }
                    hud?.let { currentHud ->
                        Box(
                            modifier = Modifier.align(Alignment.Center),
                        ) {
                            PlayerHudPill(hud = currentHud)
                        }
                    }
                }
            }
        }
        composeRule.onNodeWithText("2x 倍速播放中 · 松手恢复").assertDoesNotExist()
        composeRule.onRoot().performTouchInput { down(center) }
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("2x 倍速播放中 · 松手恢复")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText("2x 倍速播放中 · 松手恢复").assertIsDisplayed()

        composeRule.onRoot().performTouchInput { up() }
        composeRule.waitUntil(timeoutMillis = 1_500L) {
            composeRule.onAllNodesWithText("恢复 1.5x 倍速")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText("恢复 1.5x 倍速").assertIsDisplayed()
        composeRule.onNodeWithText("2x 倍速播放中 · 松手恢复").assertDoesNotExist()
    }
}
