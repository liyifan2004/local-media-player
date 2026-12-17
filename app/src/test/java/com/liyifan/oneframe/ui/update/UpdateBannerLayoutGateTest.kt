/*
[INPUT]: 依赖 JUnit 4、Compose ui.unit.dp、java.io.File、test/testing.KotlinSourceScanner；依赖主源码 update.UpdateUiState、update.shouldAnnounceUpdateStatusInCard、ui.update 的 updateBannerTopOffset/updateBannerSearchInputHeight/updateBannerFolderActionRowHeight 与 ui.navigation.Routes，以及 ui/update/UpdatePrompt.kt、ui/components/AppWindowInsets.kt、AppTopBar.kt、AppTopBarMetrics.kt 源码
[OUTPUT]: 导出 UpdateBannerLayoutGateTest（全局横幅与设置卡单源 liveRegion 判定；按 Search/Folder/带副标题/普通路由与 TV 纵向过扫描计算横幅偏移的纯规则；横幅读取 CurrentAppRoute.route 与 token 高度并共用 AppTopBarMetrics.computeAppTopBarExpandedHeight 源码门禁，4 个用例）
[POS]: test/ui/update 的更新提示布局与无障碍门禁。防止横幅与设置卡同时播报同一状态，并锁定横幅按当前路由准确避开搜索输入框、目录副标题顶栏与第二操作行、带副标题页面与 TV 纵向过扫描。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.ui.navigation.Routes
import com.liyifan.oneframe.update.UpdateUiState
import com.liyifan.oneframe.update.shouldAnnounceUpdateStatusInCard
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateBannerLayoutGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }

    @Test
    fun card_status_announces_only_when_global_banner_is_hidden() {
        val idle = UpdateUiState(currentVersionName = "1.0.0")
        assertTrue(shouldAnnounceUpdateStatusInCard(idle))

        val found = UpdateUiState(currentVersionName = "1.0.0", availableVersionName = "1.1.0")
        assertFalse(shouldAnnounceUpdateStatusInCard(found))

        val downloading = found.copy(downloading = true, downloadProgress = 0.4f)
        assertFalse(shouldAnnounceUpdateStatusInCard(downloading))

        val waitingWifi = found.copy(waitingForWifi = true)
        assertFalse(shouldAnnounceUpdateStatusInCard(waitingWifi))

        val offline = found.copy(offlineMode = true)
        assertTrue(shouldAnnounceUpdateStatusInCard(offline))

        val skipped = found.copy(skippedVersion = "1.1.0")
        assertTrue(shouldAnnounceUpdateStatusInCard(skipped))
    }

    @Test
    fun banner_offset_follows_route_chrome_and_tv_overscan() {
        val normalTopBar = 64.dp
        val subtitledTopBar = 81.dp
        val searchInput = 72.dp
        val folderActionRow = 52.dp
        val overscan = 24.dp

        assertEquals(
            "普通页面只偏移顶栏内容高度",
            normalTopBar,
            updateBannerTopOffset(null, normalTopBar, subtitledTopBar, searchInput, folderActionRow, 0.dp),
        )
        assertEquals(
            "搜索页需偏移顶栏与搜索输入框高度",
            normalTopBar + searchInput,
            updateBannerTopOffset(Routes.SEARCH, normalTopBar, subtitledTopBar, searchInput, folderActionRow, 0.dp),
        )
        assertEquals(
            "目录页需偏移副标题顶栏与第二操作行高度",
            subtitledTopBar + folderActionRow,
            updateBannerTopOffset(Routes.FOLDER, normalTopBar, subtitledTopBar, searchInput, folderActionRow, 0.dp),
        )
        assertEquals(
            "带路径参数的目录路由同样按目录结构计算",
            subtitledTopBar + folderActionRow,
            updateBannerTopOffset(
                "folder/7?path=Movies",
                normalTopBar,
                subtitledTopBar,
                searchInput,
                folderActionRow,
                0.dp,
            ),
        )
        assertEquals(
            "带副标题页面按副标题顶栏高度偏移",
            subtitledTopBar,
            updateBannerTopOffset(Routes.TAGS, normalTopBar, subtitledTopBar, searchInput, folderActionRow, 0.dp),
        )
        assertEquals(
            "TV 纵向过扫描叠加到普通页面偏移",
            normalTopBar + overscan,
            updateBannerTopOffset(Routes.HOME, normalTopBar, subtitledTopBar, searchInput, folderActionRow, overscan),
        )
        assertEquals(
            "搜索页与 TV 纵向过扫描共同叠加",
            normalTopBar + searchInput + overscan,
            updateBannerTopOffset(Routes.SEARCH, normalTopBar, subtitledTopBar, searchInput, folderActionRow, overscan),
        )
    }

    @Test
    fun banner_extra_heights_derive_from_existing_tokens() {
        assertEquals(8.dp + 56.dp + 8.dp, updateBannerSearchInputHeight(56.dp))
        assertEquals(48.dp + 4.dp, updateBannerFolderActionRowHeight(48.dp, 4.dp))
    }

    @Test
    fun banner_is_offset_below_route_chrome_and_card_live_region_is_gated() {
        val update = codeOf("ui/update/UpdatePrompt.kt")
        assertTrue(
            "全局横幅必须位于状态栏安全区与按路由计算的顶栏偏移之后",
            update.contains(".windowInsetsPadding(appTopSafeInsets())") &&
                update.contains(".padding(top = bannerTopOffset)"),
        )
        assertTrue(
            "横幅必须读取当前路由并按路由选择顶栏高度与输入框/操作行高度",
            update.contains("CurrentAppRoute.route") &&
                update.contains("appTopBarHeight(hasSubtitle = false)") &&
                update.contains("appTopBarHeight(hasSubtitle = true)") &&
                update.contains("TextFieldDefaults.MinHeight") &&
                update.contains("AppComponentTokens.IconButtonSize") &&
                update.contains("updateBannerTopOffset("),
        )
        assertTrue(
            "横幅必须叠加 TV 纵向过扫描",
            update.contains("rememberTelevisionOverscanVertical()") &&
                update.contains("overscanVertical = televisionOverscanVertical"),
        )
        assertTrue(
            "UpdateSettingsCard 必须按全局横幅可见性决定是否声明 liveRegion",
            update.contains("val announceStatus = shouldAnnounceUpdateStatusInCard(state)") &&
                update.contains("if (announceStatus)") &&
                update.contains("Modifier.semantics { liveRegion = LiveRegionMode.Polite }"),
        )
        val insets = codeOf("ui/components/AppWindowInsets.kt")
        assertTrue(
            "AppWindowInsets 必须提供 appTopBarHeight(hasSubtitle) 并经共享纯规则计算顶栏内容高度",
            insets.contains("internal fun appTopBarHeight(hasSubtitle: Boolean = false): Dp") &&
                insets.contains("TopAppBarDefaults.TopAppBarExpandedHeight") &&
                insets.contains("computeAppTopBarExpandedHeight("),
        )
        val topBar = codeOf("ui/components/AppTopBar.kt")
        assertTrue(
            "AppTopBar 必须与 appTopBarHeight 共用 computeAppTopBarExpandedHeight 并按实际副标题传入 hasSubtitle",
            topBar.contains("computeAppTopBarExpandedHeight(") &&
                topBar.contains("hasSubtitle = subtitle != null"),
        )
        val metrics = codeOf("ui/components/AppTopBarMetrics.kt")
        assertTrue(
            "AppTopBarMetrics 必须持有换行阈值与顶栏高度纯规则",
            metrics.contains("internal fun computeAppTopBarExpandedHeight(") &&
                metrics.contains("internal fun shouldWrapAppTopBarText(") &&
                metrics.contains("APP_TOP_BAR_MAX_SUBTITLE_LINES"),
        )
    }
}
