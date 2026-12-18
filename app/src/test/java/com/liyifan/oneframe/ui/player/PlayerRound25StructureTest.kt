/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner、主源码 ui.player 纯规则 SubtitleSafeAreaPolicy、resolveTabletopCenterControlsPlacement、resolveTabletopAudioContentBudget；读取 ui/player/PlayerScreenLayout.kt、PlayerAudioLayout.kt 与中英 strings_player.xml
[OUTPUT]: 导出 PlayerRound25StructureTest（tabletop 字幕安全区排除下区底栏、tabletop 中心控制组按实测底栏高度夹取与过矮隐藏、tabletop 音频上区按两行标题/目录行/两段歌词实际高度预算与滚动兜底，以及对应布局接线与静音 HUD 文案资源门禁）
[POS]: test/ui/player 的第二十五轮验收结构门禁与纯规则。锁定折叠屏分区字幕/控制组布局与大字号音频上区防裁切行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerRound25StructureTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(relativePath: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码：$relativePath", file.isFile)
        return KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    private fun resolveResDir(): File {
        val candidates = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: throw AssertionError("找不到 res 目录：${workingDir.absolutePath}")
    }

    @Test
    fun tabletopSubtitleSafeAreaExcludesBottomControlsInLowerPane() {
        val hiddenBase = SubtitleSafeAreaPolicy.bottomPaddingFraction(
            positionFraction = 0.08f,
            controlsVisible = false,
            sheetVisible = false,
            controlsHeightFraction = 0f,
            resizeMode = 0,
            videoAspectRatio = 16f / 9f,
            viewAspectRatio = 16f / 9f,
        )
        assertEquals(0.08f, hiddenBase, 0.0001f)
        val tabletopWithControls = SubtitleSafeAreaPolicy.bottomPaddingFraction(
            positionFraction = 0.08f,
            controlsVisible = true,
            sheetVisible = false,
            controlsHeightFraction = 0.5f,
            resizeMode = 0,
            videoAspectRatio = 16f / 9f,
            viewAspectRatio = 16f / 9f,
            controlsOverlapVideo = false,
        )
        assertEquals(
            "tabletop 控制层显示与隐藏时字幕底部安全区一致，不因下方分区底栏放大",
            hiddenBase,
            tabletopWithControls,
            0.0001f,
        )
        val overlapping = SubtitleSafeAreaPolicy.bottomPaddingFraction(
            positionFraction = 0.08f,
            controlsVisible = true,
            sheetVisible = false,
            controlsHeightFraction = 0.5f,
            resizeMode = 0,
            videoAspectRatio = 16f / 9f,
            viewAspectRatio = 16f / 9f,
        )
        assertTrue("非 tabletop 仍按实测底栏高度抬高字幕安全区", overlapping > tabletopWithControls)
        val tabletopSheet = SubtitleSafeAreaPolicy.bottomPaddingFraction(
            positionFraction = 0.08f,
            controlsVisible = true,
            sheetVisible = true,
            controlsHeightFraction = 0.5f,
            resizeMode = 0,
            videoAspectRatio = 16f / 9f,
            viewAspectRatio = 16f / 9f,
            controlsOverlapVideo = false,
        )
        assertEquals(
            "tabletop 弹层可见时不得使用下方分区底栏高度，只保留默认弹层避让",
            0.08f + 0.16f,
            tabletopSheet,
            0.0001f,
        )

        val layout = source("ui/player/PlayerScreenLayout.kt")
        assertTrue(
            "tabletop 视频表面必须向字幕安全区传递控制栏不遮挡顶区",
            layout.contains("controlsOverlapVideo = topPaneHeight == null") &&
                layout.contains("controlsOverlapVideo: Boolean = true") &&
                layout.contains("this.controlsOverlapVideo = controlsOverlapVideo") &&
                layout.contains("controlsOverlapVideo = controlsOverlapVideo,"),
        )
    }

    @Test
    fun tabletopCenterControlsPlacementReservesMeasuredBarHeightAndHidesWhenTooShort() {
        val tall = resolveTabletopCenterControlsPlacement(
            bottomPaneHeightDp = 500f,
            measuredBottomBarHeightDp = 240f,
            fallbackBottomBarHeightDp = 148f,
            controlsHeightDp = 72f,
            minGapDp = 8f,
        )
        assertTrue("高下区中心控制组可见", tall.visible)
        assertEquals("实测底栏 + 净距优先于固定预留", 248f, tall.bottomPaddingDp, 0.0001f)
        assertTrue(tall.bottomPaddingDp >= 240f + 8f)
        assertTrue(tall.bottomPaddingDp + 72f + 8f <= 500f)

        val fallback = resolveTabletopCenterControlsPlacement(
            bottomPaneHeightDp = 500f,
            measuredBottomBarHeightDp = 80f,
            fallbackBottomBarHeightDp = 148f,
            controlsHeightDp = 72f,
            minGapDp = 8f,
        )
        assertTrue(fallback.visible)
        assertEquals(148f, fallback.bottomPaddingDp, 0.0001f)
        val unmeasured = resolveTabletopCenterControlsPlacement(
            bottomPaneHeightDp = 500f,
            measuredBottomBarHeightDp = null,
            fallbackBottomBarHeightDp = 148f,
            controlsHeightDp = 72f,
            minGapDp = 8f,
        )
        assertTrue(unmeasured.visible)
        assertEquals(148f, unmeasured.bottomPaddingDp, 0.0001f)

        val clamped = resolveTabletopCenterControlsPlacement(
            bottomPaneHeightDp = 200f,
            measuredBottomBarHeightDp = 100f,
            fallbackBottomBarHeightDp = 148f,
            controlsHeightDp = 72f,
            minGapDp = 8f,
        )
        assertTrue("尚可容纳时保留上下净距", clamped.visible)
        assertEquals(120f, clamped.bottomPaddingDp, 0.0001f)
        assertTrue(clamped.bottomPaddingDp >= 100f + 8f)
        assertEquals(200f, clamped.bottomPaddingDp + 72f + 8f, 0.0001f)

        val hiddenByTallBar = resolveTabletopCenterControlsPlacement(
            bottomPaneHeightDp = 300f,
            measuredBottomBarHeightDp = 240f,
            fallbackBottomBarHeightDp = 148f,
            controlsHeightDp = 72f,
            minGapDp = 8f,
        )
        assertFalse("底栏增高后下区过矮必须隐藏中心控制组而非压到底栏", hiddenByTallBar.visible)
        assertEquals(0f, hiddenByTallBar.bottomPaddingDp, 0.0001f)

        val hiddenByShortPane = resolveTabletopCenterControlsPlacement(
            bottomPaneHeightDp = 120f,
            measuredBottomBarHeightDp = 80f,
            fallbackBottomBarHeightDp = 148f,
            controlsHeightDp = 72f,
            minGapDp = 8f,
        )
        assertFalse("下区过矮时隐藏中心控制组", hiddenByShortPane.visible)

        val layout = source("ui/player/PlayerScreenLayout.kt")
        assertTrue(
            "布局必须经纯规则将实测底栏高度纳入 tabletop 中心控制组夹取",
            layout.contains("val tabletopControlsPlacement: (Float) -> TabletopCenterControlsPlacement") &&
                layout.contains("resolveTabletopCenterControlsPlacement(") &&
                layout.contains("bottomPaneHeightDp = foldPosture.bottomPaneHeight.value") &&
                layout.contains("measuredBottomBarHeightDp = measuredBottomBarHeightDp") &&
                layout.contains("AppPlayerLayout.primaryButtonSize.value") &&
                layout.contains("visible = centerControlsVisible && tabletopCenterControlsFit") &&
                layout.contains("tabletopCenterControlsFit ="),
        )
        val offsetIndex = layout.indexOf(".offset {")
        val placementIndex = layout.indexOf("tabletopControlsPlacement(measuredBottomBarHeightDp).bottomPaddingDp")
        assertTrue(
            "下区偏移必须仍在 offset lambda 布局期读取实测高度",
            offsetIndex >= 0 && placementIndex > offsetIndex,
        )
    }

    @Test
    fun tabletopAudioBudgetUsesActualTitleDirectoryAndLyricsHeights() {
        val tall = resolveTabletopAudioContentBudget(
            artworkSizeDp = 196,
            fontScale = 1f,
            availableHeightDp = 600f,
            hasLyrics = true,
            hasDirectory = true,
        )
        assertEquals(196, tall.artworkSizeDp)
        assertEquals(2, tall.lyricsMaxLines)
        assertFalse(tall.needsScroll)

        val largeFontSmallPane = resolveTabletopAudioContentBudget(
            artworkSizeDp = 196,
            fontScale = 1.4f,
            availableHeightDp = 350f,
            hasLyrics = true,
            hasDirectory = true,
        )
        assertEquals("大字号下优先把歌词从两行降为一行", 1, largeFontSmallPane.lyricsMaxLines)
        assertTrue(largeFontSmallPane.artworkSizeDp in 72..140)
        assertFalse("1.4× 字号在常规上区不触发滚动", largeFontSmallPane.needsScroll)

        val doubleFont = resolveTabletopAudioContentBudget(
            artworkSizeDp = 196,
            fontScale = 2.0f,
            availableHeightDp = 400f,
            hasLyrics = true,
            hasDirectory = true,
        )
        assertEquals(1, doubleFont.lyricsMaxLines)
        assertTrue(doubleFont.artworkSizeDp in 72..98)
        assertFalse(doubleFont.needsScroll)

        val overflow = resolveTabletopAudioContentBudget(
            artworkSizeDp = 196,
            fontScale = 2.0f,
            availableHeightDp = 280f,
            hasLyrics = true,
            hasDirectory = true,
        )
        assertEquals("仍保留当前歌词一行", 1, overflow.lyricsMaxLines)
        assertEquals(72, overflow.artworkSizeDp)
        assertTrue("预算仍不足时交由垂直滚动兜底", overflow.needsScroll)

        val noLyrics = resolveTabletopAudioContentBudget(
            artworkSizeDp = 196,
            fontScale = 1.4f,
            availableHeightDp = 350f,
            hasLyrics = false,
            hasDirectory = true,
        )
        assertEquals(0, noLyrics.lyricsMaxLines)
        assertFalse(noLyrics.needsScroll)

        val noDirectory = resolveTabletopAudioContentBudget(
            artworkSizeDp = 196,
            fontScale = 1.4f,
            availableHeightDp = 350f,
            hasLyrics = true,
            hasDirectory = false,
        )
        assertTrue("无目录行时预算释放给封面与歌词", noDirectory.artworkSizeDp >= largeFontSmallPane.artworkSizeDp)

        val invalidHeight = resolveTabletopAudioContentBudget(
            artworkSizeDp = 196,
            fontScale = 1f,
            availableHeightDp = 0f,
            hasLyrics = true,
            hasDirectory = true,
        )
        assertEquals(196, invalidHeight.artworkSizeDp)
        assertEquals(2, invalidHeight.lyricsMaxLines)
        assertFalse(invalidHeight.needsScroll)

        val layout = source("ui/player/PlayerAudioLayout.kt")
        val tabletop = layout.substringAfter("private fun TabletopAudioLayout")
            .substringBefore("private fun PortraitAudioLayout")
        assertTrue(
            "tabletop 音频上区必须按两行标题、目录行与两段歌词实际高度预算",
            tabletop.contains("resolveTabletopAudioContentBudget(") &&
                tabletop.contains("hasDirectory = item.displayDirectory().isNotEmpty()") &&
                !tabletop.contains("resolvePortraitAudioContentBudget("),
        )
        assertTrue(
            "预算不足时上区内容可垂直滚动且 0 行歌词不渲染歌词块",
            tabletop.contains("verticalScroll(scrollState)") &&
                tabletop.contains("heightIn(min = maxHeight)") &&
                tabletop.contains("contentBudget.needsScroll") &&
                tabletop.contains("contentBudget.lyricsMaxLines > 0") &&
                tabletop.contains("maxLines = contentBudget.lyricsMaxLines"),
        )
        val portrait = layout.substringAfter("private fun PortraitAudioLayout")
            .substringBefore("private fun AudioArtwork")
        assertTrue(
            "非折叠与非半折音频路径保持原样",
            portrait.contains("resolvePortraitAudioContentBudget(") &&
                !portrait.contains("verticalScroll") &&
                !portrait.contains("resolveTabletopAudioContentBudget("),
        )
        val audioAdapter = layout.substringAfter("fun AudioPlayerLayout")
            .substringBefore("private fun TabletopAudioLayout")
        assertTrue(
            "横屏音频路径继续使用既有横屏预算",
            audioAdapter.contains("resolveLandscapeAudioContentBudget("),
        )
    }

    @Test
    fun mutedHudLabelExistsInBothLocales() {
        val resDir = resolveResDir()
        val zh = File(resDir, "values/strings_player.xml").readText(Charsets.UTF_8)
        val en = File(resDir, "values-en/strings_player.xml").readText(Charsets.UTF_8)
        assertTrue("中文静音 HUD 文案资源缺失", zh.contains("name=\"player_hud_muted\""))
        assertTrue("英文静音 HUD 文案资源缺失", en.contains("name=\"player_hud_muted\""))
    }
}
