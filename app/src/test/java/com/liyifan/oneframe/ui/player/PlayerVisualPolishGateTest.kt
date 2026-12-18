/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.player（PLAYER_TOOL_GRID_COLUMNS、playerToolGridRows、playerToolGridRowsByGroup、portraitArtworkRequestDp、portraitArtworkMedallionSizeDp）与 ui.theme.AppSpacing；读取主源码 ui/player 的 PlayerSettingsSheet、PlayerControls、PlayerAudioLayout
[OUTPUT]: 导出 PlayerVisualPolishGateTest（媒体工具等宽网格与功能成组排布纯规则、320dp/200% 字号门禁、无边框 tonal 工具按钮与可访问名称/onClickLabel/stateDescription 保留、音量 >100% 中性色提示、竖屏音频居中与封面尺寸上限，4 个用例）
[POS]: test/ui/player 的播放页视觉复验结构门禁。锁定媒体工具 2 列等宽网格、功能成组不拆行与末行等宽占位、工具按钮采用无边框 surfaceElevated tonal 文本按钮（不以描边堆叠框线）、音量增益不再引入琥珀第二强调色、竖屏音频留白均衡与封面体量收敛。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.ui.theme.AppSpacing
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerVisualPolishGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(relativePath: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码：$relativePath", file.isFile)
        return KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Test
    fun mediaToolsUseEqualWidthTwoColumnRowsWithTrailingPlaceholder() {
        assertEquals(2, PLAYER_TOOL_GRID_COLUMNS)
        assertTrue(playerToolGridRows(emptyList<Int>()).isEmpty())
        val rows = playerToolGridRows(listOf(1, 2, 3, 4, 5, 6, 7))
        assertEquals(listOf(2, 2, 2, 1), rows.map { it.size })
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), rows.flatten())

        val groupedRows = playerToolGridRowsByGroup(
            listOf(
                listOf(1, 2),
                listOf(3),
                listOf(4, 5),
                emptyList<Int>(),
            ),
        )
        assertEquals(listOf(2, 1, 2), groupedRows.map { it.size })
        assertEquals(listOf(1, 2, 3, 4, 5), groupedRows.flatten())
        assertTrue(playerToolGridRowsByGroup(emptyList<List<Int>>()).isEmpty())

        val settings = source("ui/player/PlayerSettingsSheet.kt")
        assertTrue(
            "媒体工具区必须经 playerToolGridRowsByGroup 按功能成组切行并保留末行等宽占位",
            settings.contains("playerToolGridRowsByGroup(toolGroups)") &&
                settings.contains("repeat(PLAYER_TOOL_GRID_COLUMNS - rowTools.size)"),
        )
        assertTrue(
            "逐帧、画面/录屏、分享各自同组成对，外链单独成组",
            settings.contains("val frameStepActions: List<PlayerToolAction>") &&
                settings.contains("val captureAndRecordActions: List<PlayerToolAction>") &&
                settings.contains("val shareActions: List<PlayerToolAction>") &&
                settings.contains("val externalActions: List<PlayerToolAction>") &&
                settings.indexOf("frameStepActions,") in 0 until settings.indexOf("captureAndRecordActions,") &&
                settings.indexOf("captureAndRecordActions,") in 0 until settings.indexOf("shareActions,") &&
                settings.indexOf("shareActions,") in 0 until settings.indexOf("externalActions,"),
        )
        assertTrue(
            "每行等宽 Row 使用 weight(1f) 与末行等宽 Spacer 占位",
            settings.contains(".height(IntrinsicSize.Max)") &&
                settings.contains(".weight(1f)") &&
                settings.contains("Spacer(Modifier.weight(1f))"),
        )
        assertFalse(
            "媒体工具区不得退回宽度参差的 FlowRow",
            settings.contains("FlowRow("),
        )
        val contentWidthDp = 320f - AppSpacing.sheetHorizontal.value * 2f
        val columnWidthDp = (contentWidthDp - AppSpacing.controlGap.value) / PLAYER_TOOL_GRID_COLUMNS
        assertEquals(136f, columnWidthDp, 0.01f)
    }

    @Test
    fun mediaToolChipKeepsAccessibilityAndGrowsForLargeFontLabels() {
        val settings = source("ui/player/PlayerSettingsSheet.kt")
        val chip = settings.substringAfter("private fun PlayerToolChip")
            .substringBefore("private fun SettingsTimerRow")
        assertTrue(
            "工具按钮必须复用 AppTooltip 与无边框 tonal AppTextButton 并保持 48dp 最小高度",
            chip.contains("AppTooltip(label = label)") &&
                chip.contains("AppTextButton(") &&
                chip.contains("ButtonDefaults.textButtonColors(") &&
                chip.contains("containerColor = appColors.surfaceElevated") &&
                chip.contains("contentColor = appColors.textPrimary") &&
                chip.contains("disabledContainerColor = appColors.surface") &&
                chip.contains("disabledContentColor = appColors.textTertiary") &&
                chip.contains("heightIn(min = AppComponentTokens.ChipMinHeight)"),
        )
        assertFalse(
            "工具按钮不得继续堆叠描边 AppSecondaryButton 或 border 描边",
            chip.contains("AppSecondaryButton(") || chip.contains("BorderStroke"),
        )
        assertTrue(
            "工具芯片必须暴露 onClickLabel 与可选 stateDescription",
            chip.contains("onClick(label = label)") &&
                chip.contains("this.stateDescription = stateDescription"),
        )
        assertFalse(
            "工具标签不得限制单行或固定高度，320dp/200% 字号下应自动换行并由 heightIn 撑高",
            chip.contains("maxLines = 1") ||
                chip.contains("softWrap = false") ||
                chip.contains("Modifier.height(AppComponentTokens.ChipMinHeight)"),
        )
    }

    @Test
    fun volumeBoostUsesNeutralTextColorsInsteadOfWarningAccent() {
        val controls = source("ui/player/PlayerControls.kt")
        val volumeButton = controls
            .substringAfter("private fun PlayerVolumeUtilityButton(")
            .substringBefore("private fun PlayerSpeedUtilityButton(")
        assertTrue(
            "音量 >100% 仅以中性 primaryText 图标与正文提示",
            volumeButton.contains("active = level > 1f") &&
                volumeButton.contains("activeTint = primaryText") &&
                volumeButton.contains("normalText = primaryText"),
        )
        assertFalse(
            "音量增益按钮不得再使用 warning 或 overlayWarning 作为第二强调色",
            volumeButton.contains("warning") || controls.contains("overlayWarning"),
        )
    }

    @Test
    fun portraitAudioCentersContentAndCapsArtworkSize() {
        assertEquals(256, portraitArtworkRequestDp(1000f, 24f, 196))
        assertEquals(256, portraitArtworkRequestDp(411f, 24f, 196))
        assertEquals(107, portraitArtworkMedallionSizeDp(256))

        val audio = source("ui/player/PlayerAudioLayout.kt")
        val portrait = audio.substringAfter("private fun PortraitAudioLayout")
        assertTrue(
            "竖屏音频内容列在加权内容区内垂直居中，使顶部与控制组上方留白均衡",
            portrait.contains("verticalArrangement = Arrangement.Center"),
        )
        assertFalse(
            "竖屏音频内容列不得底部对齐堆积顶部空白",
            portrait.contains("Arrangement.Bottom"),
        )
        assertTrue(
            "竖屏音频封面请求上限收敛为 256dp 且继续受预算收缩",
            audio.contains("PORTRAIT_AUDIO_MAX_ARTWORK_DP: Int = 256") &&
                portrait.contains("resolvePortraitAudioContentBudget("),
        )
    }
}
