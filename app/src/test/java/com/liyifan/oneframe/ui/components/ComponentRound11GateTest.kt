/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/components、ui/settings/SettingsComponents.kt 与 ui/theme 源码
[OUTPUT]: 导出 ComponentRound11GateTest（AppAlertDialog 安全归还/弹窗内首焦兜底/标题 heading 与 AppDialogTitle、AppSnackbarHost liveRegion 与 AppTextButton 操作、ChoiceChip 禁用态、HighlightedText 无内联字重、InputDeviceFocus 输入模式不重跑首焦、AppWindowInsets TV 过扫描、SettingsComponents 禁用外观与等高与图标尺寸，7 个用例）
[POS]: test/ui/components 的第十一轮组件交互与无障碍源码门禁。锁定弹窗焦点安全、Snackbar 播报与焦点环、芯片禁用外观、高亮字重基线、输入模式翻转首焦、TV 弹层过扫描与设置图标卡外观。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComponentRound11GateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun codeOf(path: String): String {
        val file = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
        return KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Test
    fun alert_dialog_preserves_parent_focus_and_uses_dialog_focus_manager_with_heading_title() {
        val dialog = codeOf("ui/components/AppAlertDialog.kt")
        assertTrue(
            "未提供 returnFocusRequester 时不得调用 restoreFocusOrFallback/moveFocus，仅显式目标归还",
            dialog.contains("if (currentReturnFocusRequester != null)") &&
                dialog.contains("focusManager.restoreFocusOrFallback(currentReturnFocusRequester)"),
        )
        assertTrue(
            "弹窗初始焦点兜底必须使用弹窗窗口自身的 LocalFocusManager",
            dialog.contains("val focusManager = LocalFocusManager.current") &&
                dialog.contains("dialogFocusManager.moveFocusOrClear()") &&
                dialog.contains("focusManager.moveFocusOrClear()"),
        )
        assertTrue(
            "标准 title 槽必须包裹合并 heading 语义节点且不重复",
            dialog.contains("val renderedTitle: (@Composable () -> Unit)? = if (titleContent != null)") &&
                dialog.contains("title = renderedTitle") &&
                dialog.contains("Modifier.semantics(mergeDescendants = true) { heading() }"),
        )
        assertTrue(
            "必须导出自定义内容标题统一入口 AppDialogTitle",
            dialog.contains("fun AppDialogTitle(") && dialog.contains("modifier = modifier.semantics { heading() }"),
        )
    }

    @Test
    fun snackbar_host_announces_and_uses_focus_ring_action_button() {
        val snackbar = codeOf("ui/components/AppSnackbarHost.kt")
        assertTrue(
            "Snackbar 根容器必须声明合并 polite liveRegion 使 TalkBack 播报撤销/导入",
            snackbar.contains("Modifier.semantics(mergeDescendants = true)") &&
                snackbar.contains("liveRegion = LiveRegionMode.Polite"),
        )
        assertTrue(
            "Snackbar 操作按钮必须使用带焦点环的 AppTextButton 并覆写反色焦点环配色",
            snackbar.contains("AppTextButton(") &&
                snackbar.contains("LocalAppColors provides snackbarFocusColors") &&
                snackbar.contains("colorScheme.inversePrimary"),
        )
        assertFalse(
            "不得继续使用 Material3 Snackbar(snackbarData = data) 默认无焦点环按钮",
            snackbar.contains("snackbarData = data"),
        )
    }

    @Test
    fun choice_chip_exposes_enabled_state_with_distinct_disabled_colors() {
        val chip = codeOf("ui/components/ChoiceChip.kt")
        assertTrue(
            "ChoiceChip 两个重载都必须支持 enabled 参数并透传",
            Regex("""enabled: Boolean = true""").findAll(chip).count() >= 2 &&
                chip.contains("enabled = enabled"),
        )
        assertTrue(
            "禁用态必须切换中性底、borderSubtle 描边与 textTertiary 内容色",
            chip.contains("!enabled -> appColors.surface") &&
                chip.contains("!enabled -> appColors.textTertiary") &&
                chip.contains("if (enabled) appColors.controlBorder else appColors.borderSubtle") &&
                chip.contains("LocalContentColor provides contentColor"),
        )
    }

    @Test
    fun highlighted_text_no_longer_overrides_font_weight() {
        val highlighted = codeOf("ui/components/HighlightedText.kt")
        assertFalse(
            "HighlightedText 高亮片段不得再写入内联 FontWeight，避免 12sp 及以下中文粘连",
            highlighted.contains("FontWeight"),
        )
        assertTrue(
            "高亮仅保留颜色差异",
            highlighted.contains("SpanStyle(color = highlightColor)"),
        )
    }

    @Test
    fun initial_screen_focus_effect_does_not_rerun_on_input_mode_flip() {
        val focus = codeOf("ui/components/InputDeviceFocus.kt")
        assertTrue(
            "rememberInitialScreenFocusRequester 必须以 isReady/key 为键并经 rememberUpdatedState 读取 enabled",
            focus.contains("val currentEnabled by rememberUpdatedState(enabled)") &&
                focus.contains("LaunchedEffect(isReady, key)"),
        )
        assertFalse(
            "LaunchedEffect 不得再以 enabled 为键导致硬件键盘首键重跑首焦",
            focus.contains("LaunchedEffect(enabled, isReady, key)"),
        )
    }

    @Test
    fun window_insets_add_tv_overscan_to_standalone_sheets_and_unconsumed_top_insets() {
        val insets = codeOf("ui/components/AppWindowInsets.kt")
        val sheetStart = insets.indexOf("fun appSheetWindowInsets(")
        assertTrue("应找到 appSheetWindowInsets", sheetStart >= 0)
        val sheetBody = insets.substring(sheetStart)
        assertTrue(
            "appSheetWindowInsets 必须保持底部 safeDrawing 语义并叠加 TV 过扫描",
            sheetBody.contains("WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)") &&
                sheetBody.contains(".union(televisionOverscanWindowInsets())"),
        )
        assertFalse(
            "appSheetWindowInsets 不得改为复用 appTopSafeInsets 或把顶部/横向 safeDrawing 混入",
            sheetBody.contains("appTopSafeInsets") ||
                sheetBody.contains("WindowInsetsSides.Top") ||
                sheetBody.contains("WindowInsetsSides.Horizontal"),
        )
        assertTrue(
            "TV 过扫描 helper 必须读取设备判定与既有横向/纵向 token",
            insets.contains("rememberTelevisionDevice()") &&
                insets.contains("TelevisionOverscanHorizontal") &&
                insets.contains("TelevisionOverscanVertical"),
        )
        assertTrue(
            "appTopSafeInsets 必须为未被过扫描容器消费的独立窗口叠加 TV 过扫描顶部与横向边距",
            insets.contains("LocalAppOverscanInsetsConsumed") &&
                insets.contains("base.union(televisionOverscanTopInsets())"),
        )
        val navHost = codeOf("ui/navigation/AppNavHost.kt")
        assertTrue(
            "AppNavHost 必须把已由容器或播放器处理过扫描的页面标记为已消费，避免顶栏重复叠加",
            navHost.contains("CompositionLocalProvider(LocalAppOverscanInsetsConsumed provides true)"),
        )
    }

    @Test
    fun settings_components_equal_height_icon_cards_and_disabled_appearance() {
        val settings = codeOf("ui/settings/SettingsComponents.kt")
        assertTrue(
            "设置入口行 ChevronRight 必须引用 AppIconSize.s20，与其余入口图标统一",
            settings.contains(".size(AppIconSize.s20)") &&
                settings.contains("imageVector = AppIcons.ChevronRight"),
        )
        assertTrue(
            "应用图标样式卡行必须以 IntrinsicSize.Max 与 fillMaxHeight 保证同行等高",
            settings.contains(".height(IntrinsicSize.Max)") &&
                settings.contains("Modifier.weight(1f).fillMaxHeight()"),
        )
        assertTrue(
            "应用图标样式卡禁用态必须切换 borderSubtle 描边与 textTertiary 标签色",
            settings.contains("BorderStroke(AppComponentTokens.CardBorderWidth, appColors.borderSubtle)") &&
                settings.contains("val labelColor = if (enabled) appColors.textPrimary else appColors.textTertiary"),
        )
    }
}
