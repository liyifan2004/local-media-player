/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner、androidx.compose.ui.graphics.Color 与 ui.theme.MediaOverlayTokens；读取 ui/theme/Color.kt 与 app/src 下全部 Kotlin 源码
[OUTPUT]: 导出 MediaOverlayTokensGateTest（MediaOverlayTokens 每个 token 在 Color.kt 外至少被引用一次（AbLoopHighlight 等播放器并行接入 token 显式登记豁免）、AbLoopHighlight 35% 白属性、次级文字/次级图标与全部深色遮罩 token 的透明度顺序及最坏合成底对比度门禁，2 个用例）
[POS]: test/ui/theme 的媒体遮罩 token 门禁。防止 Color.kt 声明后无人引用的孤立 token，并锁定遮罩文字 ≥4.5:1、次级图标 ≥3:1 的对比度下限。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.ui.graphics.Color
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaOverlayTokensGateTest {
    // 播放器 A-B 区间高亮由并行分支在 PlayerControls 接入，合入前允许暂时仅声明未引用。
    private val pendingPlayerIntegrationTokens = setOf("AbLoopHighlight")

    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }
    private val srcDir: File by lazy { mainJavaDir.parentFile.parentFile }

    @Test
    fun every_media_overlay_token_is_referenced_outside_color_kt() {
        val colorFile = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/theme/Color.kt" }
        val source = colorFile.readText(Charsets.UTF_8)
        val objectStart = source.indexOf("object MediaOverlayTokens {")
        assertTrue("Color.kt 必须声明 MediaOverlayTokens", objectStart >= 0)
        val objectEnd = source.indexOf("\n}", objectStart)
        assertTrue("MediaOverlayTokens 定义必须闭合", objectEnd > objectStart)
        val body = source.substring(objectStart, objectEnd)
        val tokens = Regex("""\b(?:val|const val)\s+(\w+)\s*(?::[^=\n]+)?=""")
            .findAll(body)
            .map { it.groupValues[1] }
            .toList()
        assertTrue("MediaOverlayTokens 应声明多个 token，实际 ${tokens.size}", tokens.size >= 20)

        val candidateSources = srcDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.absolutePath != colorFile.absolutePath }
            .map { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }
            .toList()
        val orphans = tokens.filter { token ->
            if (token in pendingPlayerIntegrationTokens) return@filter false
            val reference = Regex("""\bMediaOverlayTokens\.${Regex.escape(token)}\b""")
            candidateSources.none { reference.containsMatchIn(it) }
        }
        assertTrue(
            "MediaOverlayTokens 存在在 Color.kt 之外零引用的孤立 token：${orphans.joinToString()}" ,
            orphans.isEmpty(),
        )
    }

    @Test
    fun overlay_tokens_meet_contrast_floor() {
        val bottomBarWorstBackdrop = blackScrimOver(Color.White, 0.80f)

        assertTrue(MediaOverlayTokens.OverlayTextPrimary.alpha >= 0.99f)
        assertTrue(MediaOverlayTokens.OverlayTextMuted.alpha in 0.60f..0.70f)
        assertTrue(MediaOverlayTokens.OverlayTextEmphasized.alpha > MediaOverlayTokens.OverlayTextSecondary.alpha)
        assertTrue(MediaOverlayTokens.OverlayIconSecondary.alpha >= 0.85f)
        assertTrue(MediaOverlayTokens.OverlayPillScrim.alpha >= 0.76f)
        assertTrue(MediaOverlayTokens.ControlOverlayDim.alpha in 0.25f..0.35f)
        assertTrue(MediaOverlayTokens.IncognitoBadgeScrim.alpha >= 0.66f)
        assertTrue(MediaOverlayTokens.LockOverlayScrim.alpha >= 0.80f)
        assertTrue(MediaOverlayTokens.StateViewScrim.alpha >= 0.68f)
        assertTrue(MediaOverlayTokens.StateViewScrimDense.alpha > MediaOverlayTokens.StateViewScrim.alpha)
        assertTrue(MediaOverlayTokens.AbLoopHighlight.alpha in 0.30f..0.40f)
        assertTrue(
            "AbLoopHighlight 必须是纯白半透明高亮",
            MediaOverlayTokens.AbLoopHighlight.red == 1f &&
                MediaOverlayTokens.AbLoopHighlight.green == 1f &&
                MediaOverlayTokens.AbLoopHighlight.blue == 1f,
        )

        val secondaryComposite = alphaOver(MediaOverlayTokens.OverlayTextSecondary, bottomBarWorstBackdrop)
        val mutedComposite = alphaOver(MediaOverlayTokens.OverlayTextMuted, bottomBarWorstBackdrop)
        val emphasizedComposite = alphaOver(MediaOverlayTokens.OverlayTextEmphasized, bottomBarWorstBackdrop)
        assertTrue(
            "OverlayTextSecondary 在最低 80% 黑底栏遮罩 + 纯白画面合成底上对比度必须 ≥4.5:1",
            contrast(secondaryComposite, bottomBarWorstBackdrop) >= 4.5,
        )
        assertTrue(
            "OverlayTextMuted 在最低 80% 黑底栏遮罩 + 纯白画面合成底上对比度必须 ≥4.5:1",
            contrast(mutedComposite, bottomBarWorstBackdrop) >= 4.5,
        )
        assertTrue(
            "OverlayTextEmphasized 在最低 80% 黑底栏遮罩 + 纯白画面合成底上对比度必须 ≥4.5:1",
            contrast(emphasizedComposite, bottomBarWorstBackdrop) >= 4.5,
        )

        val secondaryBackdrop = blackScrimOver(Color.White, 0.64f)
        val iconComposite = alphaOver(MediaOverlayTokens.OverlayIconSecondary, secondaryBackdrop)
        assertTrue(
            "OverlayIconSecondary 在 64% 黑遮罩 + 纯白画面合成底上对比度必须 ≥3:1",
            contrast(iconComposite, secondaryBackdrop) >= 3.0,
        )

        val darkScrims = listOf(
            "BadgeScrim" to MediaOverlayTokens.BadgeScrim,
            "LockUnlockButtonScrim" to MediaOverlayTokens.LockUnlockButtonScrim,
            "LockHintScrim" to MediaOverlayTokens.LockHintScrim,
            "LockBadgeScrim" to MediaOverlayTokens.LockBadgeScrim,
            "OverlayPillScrim" to MediaOverlayTokens.OverlayPillScrim,
            "IncognitoBadgeScrim" to MediaOverlayTokens.IncognitoBadgeScrim,
            "LockOverlayScrim" to MediaOverlayTokens.LockOverlayScrim,
            "StateViewScrim" to MediaOverlayTokens.StateViewScrim,
            "StateViewScrimDense" to MediaOverlayTokens.StateViewScrimDense,
        )
        darkScrims.forEach { (name, scrim) ->
            val backdrop = blackScrimOver(Color.White, scrim.alpha)
            assertTrue(
                "$name 上 OverlayTextPrimary 对比度必须 ≥4.5:1",
                contrast(MediaOverlayTokens.OverlayTextPrimary, backdrop) >= 4.5,
            )
        }
        assertTrue(
            "ControlOverlayDim 必须是纯黑半透明弱化遮罩",
            MediaOverlayTokens.ControlOverlayDim.red == 0f &&
                MediaOverlayTokens.ControlOverlayDim.green == 0f &&
                MediaOverlayTokens.ControlOverlayDim.blue == 0f &&
                MediaOverlayTokens.ControlOverlayDim.alpha < 1f,
        )
    }

    private fun alphaOver(foreground: Color, background: Color): Color {
        val alpha = foreground.alpha
        return Color(
            red = foreground.red * alpha + background.red * (1f - alpha),
            green = foreground.green * alpha + background.green * (1f - alpha),
            blue = foreground.blue * alpha + background.blue * (1f - alpha),
            alpha = 1f,
        )
    }

    private fun blackScrimOver(base: Color, alpha: Float): Color = alphaOver(
        Color(red = 0f, green = 0f, blue = 0f, alpha = alpha),
        base,
    )

    private fun relativeLuminance(color: Color): Double {
        fun channel(value: Float): Double {
            val linear = value.toDouble()
            return if (linear <= 0.04045) linear / 12.92 else ((linear + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrast(first: Color, second: Color): Double {
        val firstLuminance = relativeLuminance(first)
        val secondLuminance = relativeLuminance(second)
        return (maxOf(firstLuminance, secondLuminance) + 0.05) /
            (minOf(firstLuminance, secondLuminance) + 0.05)
    }
}
