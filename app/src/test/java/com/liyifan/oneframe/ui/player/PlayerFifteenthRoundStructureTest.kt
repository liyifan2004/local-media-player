/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.player.PlaybackServiceSyncGate；读取主源码 ui/player（PlayerScreenLayout、PlayerOverlays、PlayerScreenEffects、PlayerStateViews、PlayerNotificationPermission、PlayerScreenRecording）与 ui/theme/Motion.kt
[OUTPUT]: 导出 PlayerFifteenthRoundStructureTest（底栏高度非快照持有器、前台服务同步成功提交与失败重试、动效 tween 缓动 token、弹窗按钮主题色与禁用色、错误视图中性表面 token 的结构门禁与纯规则断言）
[POS]: test/ui/player 的第十五轮复验结构门禁与纯规则。锁定布局期快照回写、同步失败不重试、tween 缺缓动、内联按钮颜色绕过禁用色与错误视图暴露红色告警的回归。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlayerFifteenthRoundStructureTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(relativePath: String): String {
        if (relativePath == "ui/player/PlayerScreenLayout.kt") {
            return KotlinSourceScanner.playerScreenLayoutSource(mainJavaDir, mask = false)
        }
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码：$relativePath", file.isFile)
        return file.readText(Charsets.UTF_8)
    }

    private fun source(relativePath: String): String = KotlinSourceScanner.maskNonCode(rawSource(relativePath))

    @Test
    fun bottomControlsHeightUsesNonSnapshotHolderReadInLayoutPhase() {
        val layout = source("ui/player/PlayerScreenLayout.kt")
        assertTrue(
            "底栏实测高度必须写入非快照持有器",
            layout.contains("internal class BottomControlsHeightHolder") &&
                layout.contains("var heightPx: Int = 0") &&
                layout.contains("val bottomControlsHeight = remember { BottomControlsHeightHolder() }") &&
                layout.contains("bottomControlsHeight.heightPx = size.height"),
        )
        assertFalse(
            "底栏高度不得使用快照状态在布局期回写",
            layout.contains("var bottomControlsHeightPx by remember") ||
                layout.contains("bottomControlsHeightPx = size.height"),
        )
        val offsetIndex = layout.indexOf(".offset {")
        val holderReadIndex = layout.indexOf("bottomControlsHeight.heightPx.toDp().value")
        val helperIndex = layout.indexOf("portraitCenterControlsBottomPaddingDp(")
        assertTrue(
            "竖屏中心控制组偏移须在 offset lambda 内读取持有器高度",
            offsetIndex >= 0 &&
                holderReadIndex > offsetIndex &&
                helperIndex > holderReadIndex,
        )
        assertTrue(
            "底栏测量回调继续刷新字幕安全区高度",
            layout.contains("subtitleSafeArea.updateControlsHeight(size.height)"),
        )
    }

    @Test
    fun playbackServiceSyncCommitsOnlyAfterSuccessAndRetriesOnFailure() {
        val gate = PlaybackServiceSyncGate()
        assertTrue(
            "首次决策请求同步且不预先提交状态",
            gate.decide("1", 0, false, lifecycleStarted = true, serviceRunning = false) &&
                !gate.isSynced("1", 0, false),
        )
        assertTrue(
            "sync 失败未提交时相同输入仍可重试（ON_RESUME 代际前进）",
            gate.decide("1", 1, false, lifecycleStarted = true, serviceRunning = false) &&
                !gate.isSynced("1", 1, false),
        )
        assertTrue(
            "sync 失败未提交时开播仍可重试",
            gate.decide("1", 0, true, lifecycleStarted = true, serviceRunning = false),
        )
        gate.commit("1", 0, true)
        assertTrue("仅成功提交后 isSynced 为真", gate.isSynced("1", 0, true))
        assertFalse(
            "成功提交后相同输入不再重复同步",
            gate.decide("1", 0, true, lifecycleStarted = true, serviceRunning = false),
        )

        val effects = source("ui/player/PlayerScreenEffects.kt")
        val syncEffect = effects.substringAfter("internal fun PlaybackServiceSyncEffect")
        val syncCallIndex = syncEffect.indexOf("PlaybackService.sync(context, currentTitle)")
        val successGuardIndex = syncEffect.indexOf("if (synced)")
        val commitIndex = syncEffect.indexOf("gate.commit(")
        assertTrue(
            "PlaybackServiceSyncEffect 必须检查 sync 返回值后才提交已同步状态",
            syncCallIndex >= 0 &&
                successGuardIndex > syncCallIndex &&
                commitIndex > successGuardIndex,
        )
        assertTrue(
            "PlaybackServiceSyncEffect 在 ON_RESUME 未同步时推进前台代际重试",
            syncEffect.contains("Lifecycle.Event.ON_RESUME") &&
                syncEffect.contains("gate.isSynced(") &&
                syncEffect.contains("foregroundGeneration.value++"),
        )
    }

    @Test
    fun playerMotionTweensDeclareEasingTokens() {
        val tweenPattern = Regex("""tween\(([^)]*)\)""")
        listOf("ui/player/PlayerScreenLayout.kt", "ui/player/PlayerOverlays.kt").forEach { path ->
            val code = source(path)
            val calls = tweenPattern.findAll(code).map { it.value }.toList()
            assertTrue("$path 应包含 tween 动效", calls.isNotEmpty())
            calls.forEach { call ->
                assertTrue(
                    "$path 的 tween 缺少 MotionEasing 缓动：$call",
                    call.contains("easing = MotionEasing."),
                )
            }
        }
        val layout = source("ui/player/PlayerScreenLayout.kt")
        assertTrue(
            "播放页进入与退出分别使用 EmphasizedDecelerate / EmphasizedAccelerate",
            layout.contains("MotionEasing.EmphasizedDecelerate") &&
                layout.contains("MotionEasing.EmphasizedAccelerate"),
        )
        val overlays = source("ui/player/PlayerOverlays.kt")
        assertTrue(
            "叠加层进入与退出分别使用 EmphasizedDecelerate / EmphasizedAccelerate",
            overlays.contains("MotionEasing.EmphasizedDecelerate") &&
                overlays.contains("MotionEasing.EmphasizedAccelerate"),
        )
        val motion = source("ui/theme/Motion.kt")
        assertTrue(
            "MotionEasing 提供进入与退出缓动 token",
            motion.contains("val EmphasizedDecelerate: Easing") &&
                motion.contains("val EmphasizedAccelerate: Easing"),
        )
    }

    @Test
    fun dialogButtonsUseAppTextButtonThemeAndDisabledColors() {
        val overlays = source("ui/player/PlayerOverlays.kt")
        assertFalse("无痕关闭确认按钮不得使用内联 FontWeight", overlays.contains("FontWeight"))
        assertFalse("无痕关闭确认按钮不得手写 Text fontWeight", overlays.contains("fontWeight ="))
        assertTrue(
            "无痕关闭确认与保留按钮经 ButtonDefaults 规范配色，非破坏性确认用 textPrimary 而非 error",
            overlays.contains("ButtonDefaults.textButtonColors(") &&
                overlays.contains("contentColor = appColors.textPrimary") &&
                overlays.contains("contentColor = appColors.textSecondary") &&
                overlays.contains("disabledContentColor = appColors.textTertiary") &&
                !overlays.contains("contentColor = appColors.error"),
        )
        val timer = source("ui/player/BrightnessTimerSheets.kt")
        assertTrue(
            "关闭定时行属于非破坏性操作，使用 textPrimary 而非 error",
            timer.contains("isDismiss -> appColors.textPrimary") &&
                !timer.contains("isDismiss -> appColors.error"),
        )

        val notification = source("ui/player/PlayerNotificationPermission.kt")
        assertFalse("通知与录屏通知弹窗按钮不得使用内联 FontWeight", notification.contains("FontWeight"))
        assertFalse("通知弹窗按钮不得手写 Text fontWeight", notification.contains("fontWeight ="))
        assertTrue(
            "通知与录屏通知弹窗按钮经 ButtonDefaults 规范配色并配禁用色",
            notification.contains("ButtonDefaults.textButtonColors(") &&
                notification.contains("contentColor = appColors.error") &&
                notification.contains("disabledContentColor = appColors.textTertiary"),
        )

        val recording = source("ui/player/PlayerScreenRecording.kt")
        assertFalse("录屏版本提示弹窗按钮不得使用内联 FontWeight", recording.contains("FontWeight"))
        assertFalse("录屏版本提示弹窗按钮不得手写 Text fontWeight", recording.contains("fontWeight ="))
        assertTrue(
            "录屏版本提示弹窗取消按钮使用 ButtonDefaults 规范配色与禁用色",
            recording.contains("ButtonDefaults.textButtonColors(") &&
                recording.contains("disabledContentColor = appColors.textTertiary"),
        )
    }

    @Test
    fun errorViewsUseNeutralSurfaceTokens() {
        val stateViews = source("ui/player/PlayerStateViews.kt")
        assertFalse(
            "PlayerStateViews 不得继续使用红色 errorContainerColor",
            stateViews.contains("errorContainerColor"),
        )
        assertFalse(
            "PlayerStateViews 不得继续使用红色 onErrorContainer",
            stateViews.contains("onErrorContainer"),
        )
        assertFalse(
            "PlayerStateViews 不得绕过语义 token 直接使用 MaterialTheme.colorScheme.errorContainer",
            stateViews.contains("MaterialTheme.colorScheme.errorContainer"),
        )
        val errorOverlay = stateViews.substringAfter("fun ErrorOverlay")
            .substringBefore("fun PlayerErrorContent")
        assertTrue(
            "ErrorOverlay 错误遮罩使用中性表面容器与次级图标色",
            errorOverlay.contains("icon = AppIcons.ErrorOutline") &&
                errorOverlay.contains("iconTint = appColors.textSecondary") &&
                errorOverlay.contains("iconContainerColor = appColors.surfaceHigh"),
        )
        val errorContent = stateViews.substringAfter("fun PlayerErrorContent")
        assertTrue(
            "PlayerErrorContent 继续复用 EmptyState 默认中性样式并保留救援操作",
            errorContent.contains("EmptyState(") &&
                errorContent.contains("icon = AppIcons.ErrorOutline") &&
                errorContent.contains("action = {") &&
                !errorContent.contains("iconTint =") &&
                !errorContent.contains("iconContainer ="),
        )
    }
}
