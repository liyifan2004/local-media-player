/*
[INPUT]: 依赖 Compose UI Test（createComposeRule、onRoot）、Robolectric（AndroidJUnit4、@Config、@GraphicsMode、ApplicationProvider）、Roborazzi（captureRoboImage、RoborazziOptions）、OneFrameTheme、AppThemeId、ThumbnailStore、LocalThumbnailStore、HomeScreen/HomeUiState/ContinueCardState/FolderSummary、FolderGridContent/FolderUiState、SettingsOverviewPreviewContent、AudioPlayerLayout/PlayerCenterControls/PlayerBottomControls/TopBarOverlay 与 testing.makeMediaItem
[OUTPUT]: 导出 GoldenScreenshotTest（浅色 Zinc 主题下宽度 400/600/840dp × 字体倍率 1.0/1.5 覆盖首页、目录网格、设置概览与音频播放页的 24 张 golden 截图）
[POS]: test/ui/screenshots 的 Roborazzi 截图回归测试。仅在 recordRoborazzi/verifyRoborazzi/compareRoborazzi 任务下执行，普通 testDebugUnitTest 经 RuleChain 前置假设直接跳过；golden 输出到 app/src/test/screenshots，文件名固定携带屏幕名、宽度与字体倍率。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.screenshots

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dropbox.differ.SimpleImageComparator
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.ThumbnailStore
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.FolderDirectoryNode
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.testing.makeMediaItem
import com.liyifan.oneframe.ui.components.LocalThumbnailStore
import com.liyifan.oneframe.ui.folder.FolderGridContent
import com.liyifan.oneframe.ui.folder.FolderUiState
import com.liyifan.oneframe.ui.home.ContinueCardState
import com.liyifan.oneframe.ui.home.FolderSummary
import com.liyifan.oneframe.ui.home.HomeScreen
import com.liyifan.oneframe.ui.home.HomeUiState
import com.liyifan.oneframe.ui.player.AudioPlayerLayout
import com.liyifan.oneframe.ui.player.PlayerBottomControls
import com.liyifan.oneframe.ui.player.PlayerCenterControls
import com.liyifan.oneframe.ui.player.TopBarOverlay
import com.liyifan.oneframe.ui.settings.SettingsOverviewPreviewContent
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import com.liyifan.oneframe.ui.theme.appColors
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class GoldenScreenshotTest {
    private val composeRule = createComposeRule()

    private val roborazziTaskGate = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                val enabled = ROBORAZZI_TASK_PROPERTIES.any { property ->
                    System.getProperty(property) == "true"
                }
                assumeTrue(
                    "Golden 截图仅在 Roborazzi record/verify/compare 任务下执行",
                    enabled,
                )
                base.evaluate()
            }
        }
    }

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(roborazziTaskGate).around(composeRule)

    // maxDistance 容忍跨平台 Skia 光栅化的 1–2 级通道差异，像素差异阈值仍为 0（任一超距像素即失败）。
    private val roborazziOptions = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(
            imageComparator = SimpleImageComparator(maxDistance = 0.02F),
        ),
    )

    @Test
    @Config(qualifiers = "zh-rCN-w400dp-h800dp-xhdpi")
    fun capture_matrix_at_width_400dp() {
        captureScreenMatrix(widthDp = 400)
    }

    @Test
    @Config(qualifiers = "zh-rCN-w600dp-h900dp-xhdpi")
    fun capture_matrix_at_width_600dp() {
        captureScreenMatrix(widthDp = 600)
    }

    @Test
    @Config(qualifiers = "zh-rCN-w840dp-h1000dp-xhdpi")
    fun capture_matrix_at_width_840dp() {
        captureScreenMatrix(widthDp = 840)
    }

    private fun captureScreenMatrix(widthDp: Int) {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val thumbnailStore = ThumbnailStore(context)
        val homeState = sampleHomeState()
        val folderState = sampleFolderState()
        val audioItem = sampleAudioItem()
        var currentScreen by mutableStateOf(GoldenScreen.HOME)
        var currentFontScale by mutableFloatStateOf(1f)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalThumbnailStore provides thumbnailStore) {
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = baseDensity.density,
                        fontScale = currentFontScale,
                    ),
                ) {
                    OneFrameTheme(
                        themeId = AppThemeId.ZINC_LIGHT,
                        followSystemTheme = false,
                        fontScale = 1f,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(appColors.background),
                        ) {
                            key(currentScreen, currentFontScale) {
                                when (currentScreen) {
                                    GoldenScreen.HOME -> HomeSample(homeState)
                                    GoldenScreen.FOLDER -> FolderSample(folderState)
                                    GoldenScreen.SETTINGS -> SettingsOverviewPreviewContent(
                                        themeId = AppThemeId.ZINC_LIGHT,
                                    )
                                    GoldenScreen.AUDIO -> AudioPlayerSample(audioItem)
                                }
                            }
                        }
                    }
                }
            }
        }

        GoldenScreen.entries.forEach { screen ->
            FONT_SCALES.forEach { (fontLabel, fontScale) ->
                composeRule.runOnUiThread {
                    currentScreen = screen
                    currentFontScale = fontScale
                }
                composeRule.waitForIdle()
                val fileName = "${screen.filePrefix}_w${widthDp}dp_font$fontLabel.png"
                composeRule.onRoot().captureRoboImage(
                    filePath = fileName,
                    roborazziOptions = roborazziOptions,
                )
            }
        }
    }

    @Composable
    private fun HomeSample(state: HomeUiState.Ready) {
        HomeScreen(
            uiState = state,
            scanningFolderId = null,
            onImportClick = {},
            onSettingsClick = {},
            onSearchClick = {},
            onHistoryClick = {},
            onFavoritesClick = {},
            onFolderClick = { _, _ -> },
            onPlayItem = {},
            onRescanFolderRequest = {},
            onCancelRescan = {},
            onExpandFolderRequest = {},
            onMergeGroupRequest = {},
            onRenameFolderRequest = {},
            onDeleteFolderRequest = {},
            onClearRecentRequest = {},
            onNetworkMediaClick = {},
            onRetryLoad = {},
        )
    }

    @Composable
    private fun FolderSample(state: FolderUiState) {
        FolderGridContent(
            uiState = state,
            onOpenDirectory = {},
            onItemClick = {},
            onToggleFavorite = {},
            onToggleSelection = {},
            onClearFilters = {},
            onClearSearch = {},
            initialScroll = null,
            onSaveScroll = { _, _, _, _ -> },
        )
    }

    @Composable
    private fun AudioPlayerSample(item: MediaItemEntity) {
        val applicationContext = LocalContext.current.applicationContext
        // 播放布局经 LocalContext.findActivity 决定是否订阅 WindowInfoTracker 折叠姿态流；
        // 截图回归不需要 Activity 级窗口信息流，提供应用上下文避免 Robolectric 拆除后残留异步收集。
        CompositionLocalProvider(LocalContext provides applicationContext) {
            AudioPlayerSampleContent(item)
        }
    }

    @Composable
    private fun AudioPlayerSampleContent(item: MediaItemEntity) {
        Box(modifier = Modifier.fillMaxSize()) {
            AudioPlayerLayout(
                item = item,
                artworkSizeDp = 196,
                isLandscape = false,
                controlsShown = true,
                centerControls = { _ ->
                    PlayerCenterControls(
                        isPlaying = true,
                        hasPrevious = true,
                        hasNext = true,
                        stepMs = 10_000L,
                        onPrevious = {},
                        onRewind = {},
                        onTogglePlayPause = {},
                        onForward = {},
                        onNext = {},
                        controlBackground = appColors.surfaceElevated,
                        foreground = appColors.textPrimary,
                    )
                },
                bottomControls = {
                    PlayerBottomControls(
                        displayedPositionMs = 82_000L,
                        bufferedPositionMs = 140_000L,
                        durationMs = 210_000L,
                        speed = 1.0f,
                        volumeLevel = 1.0f,
                        timerLabel = null,
                        isScrubbing = false,
                        onScrubStart = {},
                        onScrub = {},
                        onScrubEnd = {},
                        onSpeedClick = {},
                        onVolumeClick = {},
                        onTimerClick = {},
                        onLockClick = {},
                        darkOverlay = false,
                    )
                },
            )
            Box(modifier = Modifier.align(Alignment.TopCenter)) {
                TopBarOverlay(
                    item = item,
                    withScrim = false,
                    showTitle = true,
                    onBack = {},
                )
            }
        }
    }

    private fun sampleHomeState(): HomeUiState.Ready {
        val continueItem = makeMediaItem(
            id = 1L,
            folderId = 1L,
            title = "深潜第一集",
            fileName = "深潜第一集.mp4",
            mediaType = MediaType.VIDEO,
            relativePath = "第 1 季/深潜第一集.mp4",
            parentPath = "第 1 季",
            durationMs = 2_700_000L,
            sizeBytes = 64_000_000L,
            positionMs = 754_000L,
            lastPlayedAt = 1_700_000_500_000L,
        )
        val nextItem = continueItem.copy(
            id = 2L,
            title = "深潜第二集",
            fileName = "深潜第二集.mp4",
            relativePath = "第 1 季/深潜第二集.mp4",
            positionMs = 0L,
            lastPlayedAt = null,
        )
        val recentAudio = makeMediaItem(
            id = 3L,
            folderId = 2L,
            title = "雨夜爵士现场 · 第三乐章",
            fileName = "雨夜爵士现场.mp3",
            mediaType = MediaType.AUDIO,
            relativePath = "音乐现场/雨夜爵士现场.mp3",
            parentPath = "音乐现场",
            durationMs = 1_542_000L,
            sizeBytes = 8_000_000L,
            positionMs = 600_000L,
            lastPlayedAt = 1_700_000_400_000L,
        )
        val recentVideo = makeMediaItem(
            id = 4L,
            folderId = 1L,
            title = "海边日落 4K 延时摄影",
            fileName = "海边日落 4K 延时摄影.mp4",
            mediaType = MediaType.VIDEO,
            relativePath = "电影收藏/海边日落 4K 延时摄影.mp4",
            parentPath = "电影收藏",
            durationMs = 270_000L,
            sizeBytes = 96_000_000L,
            positionMs = 0L,
            lastPlayedAt = 1_700_000_300_000L,
        )
        val folders = listOf(
            FolderSummary(
                folder = ImportedFolderEntity(
                    id = 1L,
                    name = "电影收藏",
                    sourcePath = "Movies",
                    importedAt = 1_700_000_000_000L,
                ),
                videoCount = 24,
                audioCount = 0,
                subfolderCount = 3,
                totalSizeBytes = 12_000_000_000L,
                coverItems = emptyList(),
            ),
            FolderSummary(
                folder = ImportedFolderEntity(
                    id = 2L,
                    name = "音乐现场",
                    sourcePath = "Music",
                    importedAt = 1_700_000_100_000L,
                ),
                videoCount = 0,
                audioCount = 18,
                subfolderCount = 2,
                totalSizeBytes = 2_400_000_000L,
                coverItems = emptyList(),
            ),
            FolderSummary(
                folder = ImportedFolderEntity(
                    id = 3L,
                    name = "纪录片",
                    sourcePath = "Documentaries",
                    importedAt = 1_700_000_200_000L,
                ),
                videoCount = 9,
                audioCount = 0,
                subfolderCount = 1,
                totalSizeBytes = 8_600_000_000L,
                coverItems = emptyList(),
            ),
        )
        return HomeUiState.Ready(
            folders = folders,
            continueCard = ContinueCardState(
                primaryItem = continueItem,
                nextItem = nextItem,
                isResume = true,
                lastPlayedItem = continueItem,
            ),
            recentlyPlayed = listOf(continueItem, nextItem, recentAudio, recentVideo),
            favorites = listOf(recentAudio, recentVideo),
            totalMediaCount = 51,
        )
    }

    private fun sampleFolderState(): FolderUiState {
        val folder = ImportedFolderEntity(
            id = 1L,
            name = "示例文件夹",
            sourcePath = "Movies/Sample",
            importedAt = 1L,
        )
        val items = listOf(
            sampleFolderItem(1L, "晨间片段", MediaType.VIDEO, "晨间片段.mp4", positionMs = 60_000L),
            sampleFolderItem(2L, "夜间配乐", MediaType.AUDIO, "夜间配乐.mp3", isFavorite = true),
            sampleFolderItem(3L, "胶片记录", MediaType.VIDEO, "胶片记录.mkv"),
            sampleFolderItem(4L, "旅行声音", MediaType.AUDIO, "旅行声音.flac", isFavorite = true),
        )
        return FolderUiState(
            isLoading = false,
            folder = folder,
            subfolders = listOf(
                FolderDirectoryNode(
                    path = "第一季",
                    name = "第一季",
                    mediaCount = 6,
                    subfolderCount = 1,
                ),
            ),
            items = items,
            allItems = items,
            totalMediaCount = items.size,
            mediaInDirectoryCount = items.size,
        )
    }

    private fun sampleFolderItem(
        id: Long,
        title: String,
        mediaType: MediaType,
        fileName: String,
        positionMs: Long = 0L,
        isFavorite: Boolean = false,
    ): MediaItemEntity = makeMediaItem(
        id = id,
        folderId = 1L,
        title = title,
        fileName = fileName,
        mediaType = mediaType,
        relativePath = fileName,
        parentPath = "",
        addedAt = 100L + id,
        durationMs = 180_000L + id * 15_000L,
        sizeBytes = 4_000_000L + id * 1_000_000L,
        positionMs = positionMs,
        isFavorite = isFavorite,
        uri = "content://sample/$id",
    )

    private fun sampleAudioItem(): MediaItemEntity = makeMediaItem(
        id = 2L,
        folderId = 1L,
        title = "夜间配乐",
        fileName = "夜间配乐.mp3",
        mediaType = MediaType.AUDIO,
        relativePath = "夜间配乐.mp3",
        parentPath = "",
        addedAt = 102L,
        durationMs = 210_000L,
        sizeBytes = 6_000_000L,
        positionMs = 82_000L,
        uri = "content://sample/2",
    )

    private enum class GoldenScreen(val filePrefix: String) {
        HOME("home"),
        FOLDER("folder_grid"),
        SETTINGS("settings_overview"),
        AUDIO("player_audio"),
    }

    private companion object {
        val FONT_SCALES: List<Pair<String, Float>> = listOf(
            "1.0" to 1.0f,
            "1.5" to 1.5f,
        )
        val ROBORAZZI_TASK_PROPERTIES: List<String> = listOf(
            "roborazzi.test.record",
            "roborazzi.test.verify",
            "roborazzi.test.compare",
        )
    }
}
