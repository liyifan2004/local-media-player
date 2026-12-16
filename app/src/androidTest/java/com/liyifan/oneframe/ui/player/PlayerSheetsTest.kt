/*
[INPUT]: 依赖 Compose UI Test（createComposeRule、语义断言与点击）、OneFrameTheme、同包 SpeedSheetContent/VolumeSheetContent/SleepTimerSheetContent/QueueSheetContent、domain.SleepTimerOption/RepeatMode、data.MediaItemEntity/MediaType 与 JUnit4 断言
[OUTPUT]: 导出 PlayerSheetsTest（倍速弹层预设/步进/恢复/关闭、音量弹层预设与软件增益提示/关闭、定时弹层选中与关闭定时、播放队列弹层条目/当前项/循环模式/选择 4 个仪器测试）
[POS]: androidTest 的播放器弹层交互测试。直接挂载弹层内容组件，验证选项点击回调与状态驱动的界面反馈。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.RepeatMode
import com.liyifan.oneframe.domain.SleepTimerOption
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlayerSheetsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun speed_sheet_handles_presets_step_reset_and_close() {
        val commits = mutableListOf<Float>()
        var closed = 0
        composeRule.setContent {
            OneFrameTheme {
                var speed by remember { mutableFloatStateOf(1f) }
                SpeedSheetContent(
                    currentSpeed = speed,
                    speedScopeLabel = "全局记住倍速",
                    onPreview = { speed = it },
                    onCommit = {
                        speed = it
                        commits += it
                    },
                    onClose = { closed++ },
                )
            }
        }
        composeRule.onNodeWithText("全局记住倍速").assertIsDisplayed()
        composeRule.onNodeWithText("恢复 1x").assertIsNotEnabled()

        composeRule.onNodeWithText("2x").performClick()
        assertEquals(2f, commits.last(), 0.001f)

        composeRule.onNodeWithText("恢复 1x").performClick()
        assertEquals(1f, commits.last(), 0.001f)

        composeRule.onNodeWithContentDescription("提高 0.05x 倍速").performClick()
        assertEquals(1.05f, commits.last(), 0.001f)
        composeRule.onNodeWithText("1.05x").assertIsDisplayed()

        composeRule.onNodeWithText("完成").performClick()
        assertEquals(1, closed)
    }

    @Test
    fun volume_sheet_shows_software_gain_and_closes() {
        val commits = mutableListOf<Float>()
        var dismissed = 0
        composeRule.setContent {
            OneFrameTheme {
                var level by remember { mutableFloatStateOf(1f) }
                VolumeSheetContent(
                    level = level,
                    onLevelChange = { level = it },
                    onCommit = {
                        level = it
                        commits += it
                    },
                    onDismiss = { dismissed++ },
                )
            }
        }
        composeRule.onNodeWithText("播放音量").assertIsDisplayed()
        composeRule.onNodeWithText("150%").performClick()
        assertEquals(1.5f, commits.last(), 0.001f)
        composeRule.onNodeWithText("软件增益").assertIsDisplayed()
        composeRule.onNodeWithText("增益 ×1.50").assertIsDisplayed()

        composeRule.onNodeWithText("100%").performClick()
        assertEquals(1f, commits.last(), 0.001f)
        composeRule.onNodeWithText("软件增益").assertDoesNotExist()

        composeRule.onNodeWithText("完成").performClick()
        assertEquals(1, dismissed)
    }

    @Test
    fun timer_sheet_selects_option_and_shows_dismiss_row() {
        var selected: SleepTimerOption? = null
        composeRule.setContent {
            OneFrameTheme {
                var active by remember { mutableStateOf<SleepTimerOption?>(null) }
                SleepTimerSheetContent(
                    activeOption = active,
                    onSelect = {
                        active = it
                        selected = it
                    },
                )
            }
        }
        composeRule.onNode(hasText("关闭定时") and hasClickAction()).assertDoesNotExist()
        val row = composeRule.onNode(hasText("15 分钟后停止") and isSelectable())
        row.assertIsNotSelected()
        row.performClick()
        assertEquals(SleepTimerOption.FIFTEEN, selected)
        row.assertIsSelected()
        composeRule.onNode(hasText("关闭定时") and hasClickAction()).assertIsDisplayed()

        composeRule.onNode(hasText("关闭定时") and hasClickAction()).performClick()
        assertEquals(null, selected)
        composeRule.onNode(hasText("关闭定时") and hasClickAction()).assertDoesNotExist()
        row.assertIsNotSelected()
    }

    @Test
    fun queue_sheet_shows_progress_highlights_current_and_selects_item() {
        val items = listOf(
            queueItem(1L, "第一集", 60_000L),
            queueItem(2L, "第二集", 90_000L),
            queueItem(3L, "第三集", 120_000L),
        )
        var selectedIndex = -1
        var chosenMode: RepeatMode? = null
        composeRule.setContent {
            OneFrameTheme {
                var mode by remember { mutableStateOf(RepeatMode.OFF) }
                QueueSheetContent(
                    items = items,
                    currentMediaId = 2L,
                    repeatMode = mode,
                    onRepeatModeChange = {
                        mode = it
                        chosenMode = it
                    },
                    onSelectIndex = { selectedIndex = it },
                )
            }
        }
        composeRule.onNodeWithText("播放队列").assertIsDisplayed()
        composeRule.onNodeWithText("同目录同类型 · 共 3 个").assertIsDisplayed()
        composeRule.onNodeWithText("正在播放").assertIsDisplayed()
        composeRule.onNodeWithText("01:30").assertIsDisplayed()

        composeRule.onNode(hasText("列表循环") and isSelectable()).performClick()
        assertEquals(RepeatMode.ALL, chosenMode)
        composeRule.onNode(hasText("列表循环") and isSelectable()).assertIsSelected()
        composeRule.onNode(hasText("单曲循环") and isSelectable()).assertIsNotSelected()

        composeRule.onNode(hasText("第二集") and hasClickAction()).performClick()
        assertEquals(1, selectedIndex)
    }

    private fun queueItem(id: Long, title: String, durationMs: Long): MediaItemEntity =
        MediaItemEntity(
            id = id,
            folderId = 1L,
            uri = "file:///test/$id.mp3",
            title = title,
            fileName = "$title.mp3",
            mediaType = MediaType.AUDIO,
            durationMs = durationMs,
            sizeBytes = 1024L,
            relativePath = "$title.mp3",
            parentPath = "",
            addedAt = 0L,
        )
}
