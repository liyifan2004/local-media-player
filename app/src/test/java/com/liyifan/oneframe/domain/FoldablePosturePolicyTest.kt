/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 domain.FoldablePosturePolicy 及 ui/player/PlayerFoldLayout.kt、PlayerScreenLayout.kt、PlayerAudioLayout.kt
[OUTPUT]: 导出 FoldablePosturePolicyTest（tabletop 分区纯规则：非折叠/平坦/竖直返回不避让、半折水平返回上下分区与铰链带、零厚度折痕仍分区、越界与反向边界夹取、边缘铰链回退不避让、首个匹配特征生效，以及 FoldingFeature 读取与播放/音频页接线门禁）
[POS]: test/domain 的折叠屏姿态纯规则与接线门禁。锁定仅 HALF_OPENED 水平铰链启用 tabletop 上下分区且操作页面读取 WindowLayoutInfo。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FoldablePosturePolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String = if (path == "ui/player/PlayerScreenLayout.kt") {
        KotlinSourceScanner.playerScreenLayoutSource(mainJavaDir)
    } else {
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }
    }

    private fun horizontal(
        state: FoldDisplayState,
        startPx: Int,
        endPx: Int,
    ) = FoldDisplayFeature(
        state = state,
        orientation = FoldDisplayOrientation.HORIZONTAL,
        boundsStartPx = startPx,
        boundsEndPx = endPx,
    )

    @Test
    fun non_foldable_flat_and_vertical_states_keep_existing_layout() {
        assertFalse(
            "无折叠特征必须保持不避让",
            FoldablePosturePolicy.resolveTabletopPartition(emptyList(), 800).avoidHinge,
        )
        assertFalse(
            "平坦态必须保持不避让",
            FoldablePosturePolicy.resolveTabletopPartition(
                listOf(horizontal(FoldDisplayState.FLAT, 400, 400)),
                800,
            ).avoidHinge,
        )
        assertFalse(
            "竖直铰链（书本态）必须保持不避让",
            FoldablePosturePolicy.resolveTabletopPartition(
                listOf(
                    FoldDisplayFeature(
                        state = FoldDisplayState.HALF_OPENED,
                        orientation = FoldDisplayOrientation.VERTICAL,
                        boundsStartPx = 400,
                        boundsEndPx = 420,
                    ),
                ),
                800,
            ).avoidHinge,
        )
        assertFalse(
            "非法窗口高度必须回退不避让",
            FoldablePosturePolicy.resolveTabletopPartition(
                listOf(horizontal(FoldDisplayState.HALF_OPENED, 400, 420)),
                0,
            ).avoidHinge,
        )
    }

    @Test
    fun half_opened_horizontal_hinge_splits_top_and_bottom_panes() {
        val partition = FoldablePosturePolicy.resolveTabletopPartition(
            listOf(horizontal(FoldDisplayState.HALF_OPENED, 380, 420)),
            800,
        )
        assertTrue("半折水平铰链必须启用 tabletop 分区", partition.avoidHinge)
        assertEquals(380, partition.topPaneHeightPx)
        assertEquals(380, partition.hingeTopPx)
        assertEquals(420, partition.hingeBottomPx)
        assertEquals(380, partition.bottomPaneHeightPx)
    }

    @Test
    fun zero_thickness_crease_and_out_of_range_bounds_are_clamped() {
        val crease = FoldablePosturePolicy.resolveTabletopPartition(
            listOf(horizontal(FoldDisplayState.HALF_OPENED, 400, 400)),
            800,
        )
        assertTrue("零厚度折痕仍需上下分区", crease.avoidHinge)
        assertEquals(400, crease.topPaneHeightPx)
        assertEquals(0, crease.hingeBottomPx - crease.hingeTopPx)
        assertEquals(400, crease.bottomPaneHeightPx)

        val clamped = FoldablePosturePolicy.resolveTabletopPartition(
            listOf(horizontal(FoldDisplayState.HALF_OPENED, -50, 900)),
            800,
        )
        assertFalse("铰链带覆盖整窗时无法形成上下分区应回退不避让", clamped.avoidHinge)

        val reversed = FoldablePosturePolicy.resolveTabletopPartition(
            listOf(horizontal(FoldDisplayState.HALF_OPENED, 500, 300)),
            800,
        )
        assertTrue("反向边界应夹取为零厚度折痕而非抛出", reversed.avoidHinge)
        assertEquals(500, reversed.topPaneHeightPx)
        assertEquals(500, reversed.hingeBottomPx)
    }

    @Test
    fun hinge_at_window_edge_falls_back_and_first_tabletop_feature_wins() {
        assertFalse(
            "铰链贴顶无法形成顶区时回退不避让",
            FoldablePosturePolicy.resolveTabletopPartition(
                listOf(horizontal(FoldDisplayState.HALF_OPENED, 0, 20)),
                800,
            ).avoidHinge,
        )
        assertFalse(
            "铰链贴底无法形成底区时回退不避让",
            FoldablePosturePolicy.resolveTabletopPartition(
                listOf(horizontal(FoldDisplayState.HALF_OPENED, 780, 800)),
                800,
            ).avoidHinge,
        )
        val features = listOf(
            horizontal(FoldDisplayState.FLAT, 100, 100),
            horizontal(FoldDisplayState.HALF_OPENED, 360, 380),
            horizontal(FoldDisplayState.HALF_OPENED, 500, 520),
        )
        val partition = FoldablePosturePolicy.resolveTabletopPartition(features, 800)
        assertTrue(partition.avoidHinge)
        assertEquals(360, partition.hingeTopPx)
        assertEquals(380, partition.hingeBottomPx)
    }

    @Test
    fun fold_wiring_reads_folding_feature_and_feeds_player_and_audio_layouts() {
        val foldLayout = codeOf("ui/player/PlayerFoldLayout.kt")
        assertTrue(
            "折叠姿态读取层必须经 WindowInfoTracker 收集 WindowLayoutInfo 的 FoldingFeature",
            foldLayout.contains("WindowInfoTracker.getOrCreate(context)") &&
                foldLayout.contains("windowLayoutInfo(activity)") &&
                foldLayout.contains("filterIsInstance<FoldingFeature>()") &&
                foldLayout.contains("FoldingFeature.State.HALF_OPENED") &&
                foldLayout.contains("FoldingFeature.Orientation.HORIZONTAL") &&
                foldLayout.contains("FoldablePosturePolicy.resolveTabletopPartition("),
        )
        val screenLayout = codeOf("ui/player/PlayerScreenLayout.kt")
        assertTrue(
            "播放页必须读取折叠姿态并在 tabletop 时上下分区视频与控制区",
            screenLayout.contains("val foldPosture = rememberPlayerFoldPosture()") &&
                screenLayout.contains("if (foldPosture.isTabletop)") &&
                screenLayout.contains("isLandscape && !foldPosture.isTabletop") &&
                screenLayout.contains("topPaneHeight = if (foldPosture.isTabletop) foldPosture.topPaneHeight else null"),
        )
        val audioLayout = codeOf("ui/player/PlayerAudioLayout.kt")
        assertTrue(
            "音频页必须读取折叠姿态并在 tabletop 时改用上下分区布局",
            audioLayout.contains("val foldPosture = rememberPlayerFoldPosture()") &&
                audioLayout.contains("if (foldPosture.isTabletop)") &&
                audioLayout.contains("TabletopAudioLayout("),
        )
        val catalogFile = listOf(
            File(workingDir, "gradle/libs.versions.toml"),
            File(workingDir, "../gradle/libs.versions.toml"),
            File(workingDir.parentFile, "gradle/libs.versions.toml"),
        ).firstOrNull { it.isFile }
        val catalog = catalogFile?.readText(Charsets.UTF_8).orEmpty()
        assertTrue(
            "版本目录必须声明 androidx.window 依赖",
            catalog.contains("androidx.window") &&
                Regex("""^window = "[0-9][^"]*"""", RegexOption.MULTILINE).containsMatchIn(catalog),
        )
        val appGradleFile = listOf(
            File(workingDir, "app/build.gradle.kts"),
            File(workingDir, "build.gradle.kts"),
            File(workingDir.parentFile, "app/build.gradle.kts"),
        ).firstOrNull { it.isFile }
        val appGradle = appGradleFile?.readText(Charsets.UTF_8).orEmpty()
        assertTrue(
            "应用模块必须引入 androidx.window 依赖",
            appGradle.contains("implementation(libs.androidx.window)"),
        )
    }
}
