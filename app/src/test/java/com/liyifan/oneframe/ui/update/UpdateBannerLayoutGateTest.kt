/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner；依赖主源码 update.UpdateUiState、update.shouldAnnounceUpdateStatusInCard 与 ui/update/UpdatePrompt.kt、ui/components/AppWindowInsets.kt、AppTopBar.kt、AppTopBarMetrics.kt 源码
[OUTPUT]: 导出 UpdateBannerLayoutGateTest（全局横幅与设置卡单源 liveRegion 判定、横幅定位在顶栏下方（hasSubtitle = false）与 AppTopBar/AppWindowInsets 共用 AppTopBarMetrics.computeAppTopBarExpandedHeight 源码门禁，2 个用例）
[POS]: test/ui/update 的更新提示布局与无障碍门禁。防止横幅与设置卡同时播报同一状态，并锁定横幅偏移避开顶栏返回/搜索/导入且与顶栏高度同源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.update.UpdateUiState
import com.liyifan.oneframe.update.shouldAnnounceUpdateStatusInCard
import java.io.File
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
    fun banner_is_offset_below_top_bar_and_card_live_region_is_gated() {
        val update = codeOf("ui/update/UpdatePrompt.kt")
        assertTrue(
            "全局横幅必须位于状态栏安全区与顶栏高度偏移之后",
            update.contains(".windowInsetsPadding(appTopSafeInsets())") &&
                update.contains(".padding(top = appTopBarHeight(hasSubtitle = false))"),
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
