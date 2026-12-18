/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.settings.doubleTapStepColumns、DOUBLE_TAP_STEP_COLUMNS_DEFAULT 与 DOUBLE_TAP_STEP_COLUMNS_COMPACT；读取 ui/settings 下 SettingsScreen.kt、SettingsPlaybackPage.kt、SettingsGesturesPage.kt、SettingsOverviewContent.kt、SettingsComponents.kt、SettingsMissingMediaSection.kt、SettingsBackupSection.kt、SettingsLabelMappings.kt、SettingsThemeSection.kt 与 strings_settings 中英资源
[OUTPUT]: 导出 SettingsRound20GateTest（倍速生效范围与双击步长等宽分段及窄宽/大字号降列纯规则与源码门禁、字幕概览含标签摘要与中英资源门禁、单向系统设置跳转 suppressPause=false 且结果型选择器保持抑制暂停门禁，共 3 个用例）
[POS]: test/ui/settings 的第二十轮验收回归门禁。锁定设置页分段芯片等宽与自适应列数、字幕摘要信息量与本地化、系统设置单向跳转不抑制后台暂停。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SettingsRound20GateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(path: String): String = KotlinSourceScanner.kotlinSources(mainJavaDir)
        .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
        .readText(Charsets.UTF_8)

    private fun codeOf(path: String): String = KotlinSourceScanner.maskNonCode(rawSource(path))

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    private fun stringValue(xml: String, name: String): String = Regex("""<string name="$name">([^<]*)</string>""").find(xml)?.groupValues?.get(1).orEmpty()

    @Test
    fun speed_scope_and_double_tap_chips_are_equal_width_segmented_with_adaptive_columns() {
        assertEquals(4, DOUBLE_TAP_STEP_COLUMNS_DEFAULT)
        assertEquals(2, DOUBLE_TAP_STEP_COLUMNS_COMPACT)
        assertEquals(4, doubleTapStepColumns(availableWidthDp = 320f, fontScale = 1f))
        assertEquals(4, doubleTapStepColumns(availableWidthDp = 300f, fontScale = 1f))
        assertEquals(2, doubleTapStepColumns(availableWidthDp = 299f, fontScale = 1f))
        assertEquals(4, doubleTapStepColumns(availableWidthDp = 411f, fontScale = 1.29f))
        assertEquals(2, doubleTapStepColumns(availableWidthDp = 411f, fontScale = 1.3f))
        assertEquals(2, doubleTapStepColumns(availableWidthDp = 411f, fontScale = 2f))
        assertEquals(4, doubleTapStepColumns(availableWidthDp = 411f, fontScale = Float.NaN))
        assertEquals(4, doubleTapStepColumns(availableWidthDp = Float.NaN, fontScale = 1f))

        val playbackPage = rawSource("ui/settings/SettingsPlaybackPage.kt")
        val speedStart = playbackPage.indexOf("item(key = \"speed-scope-card\"")
        val speedEnd = playbackPage.indexOf("item(key = \"playback-switches-card\"", speedStart)
        assertTrue("找不到倍速生效范围卡片", speedStart >= 0 && speedEnd > speedStart)
        val speedBlock = playbackPage.substring(speedStart, speedEnd)
        assertTrue(
            "倍速生效范围必须用 BoxWithConstraints + shouldStackSpeedScopeChips 自适应等宽分段 ChoiceChip",
            speedBlock.contains("BoxWithConstraints(") &&
                speedBlock.contains("shouldStackSpeedScopeChips(") &&
                speedBlock.contains("LocalDensity.current.fontScale") &&
                !speedBlock.contains("expand =") &&
                speedBlock.contains("Modifier.fillMaxWidth()") &&
                Regex("""Modifier\s*\.weight\(1f\)""").containsMatchIn(speedBlock) &&
                speedBlock.contains("Arrangement.spacedBy(AppSpacing.controlGap)") &&
                !speedBlock.contains("FlowRow("),
        )
        val gesturesPage = rawSource("ui/settings/SettingsGesturesPage.kt")
        val doubleTapStart = gesturesPage.indexOf("val doubleTapTitle")
        val doubleTapEnd = gesturesPage.indexOf("PlayerGestureSettingsSection(", doubleTapStart)
        assertTrue("找不到双击步长选项块", doubleTapStart >= 0 && doubleTapEnd > doubleTapStart)
        val doubleTapBlock = gesturesPage.substring(doubleTapStart, doubleTapEnd)
        assertTrue(
            "双击步长必须用 BoxWithConstraints + doubleTapStepColumns 等宽分段并降列避免截断",
            doubleTapBlock.contains("BoxWithConstraints(") &&
                doubleTapBlock.contains("doubleTapStepColumns(") &&
                doubleTapBlock.contains("LocalDensity.current.fontScale") &&
                !doubleTapBlock.contains("expand =") &&
                doubleTapBlock.contains("modifier = Modifier.weight(1f)") &&
                doubleTapBlock.contains("steps.chunked(columns)") &&
                !doubleTapBlock.contains("FlowRow("),
        )
        val components = rawSource("ui/settings/SettingsComponents.kt")
        assertTrue(
            "doubleTapStepColumns 复用 shouldStackSpeedScopeChips 的字体倍率与窄宽阈值",
            components.contains("internal fun doubleTapStepColumns(") &&
                components.contains("import com.liyifan.oneframe.ui.player.shouldStackSpeedScopeChips") &&
                components.contains("if (shouldStackSpeedScopeChips(availableWidthDp, fontScale))"),
        )
        val themeSection = rawSource("ui/settings/SettingsThemeSection.kt")
        assertTrue(
            "外观三段选择继续以 Row + weight(1f) 等宽呈现且不依赖 expand 参数",
            !themeSection.contains("expand =") &&
                themeSection.contains(".weight(1f)") &&
                themeSection.contains("Row("),
        )
    }

    @Test
    fun subtitle_overview_summary_uses_labeled_localized_style_parts() {
        val zh = resource("values/strings_settings.xml")
        val en = resource("values-en/strings_settings.xml")
        assertEquals("大小%1\$s · 位置%2\$s · %3\$s", stringValue(zh, "settings_summary_subtitles_format"))
        assertEquals("Size %1\$s · Position %2\$s · %3\$s", stringValue(en, "settings_summary_subtitles_format"))
        assertEquals("无背景", stringValue(zh, "settings_subtitle_background_none_summary"))
        assertEquals("黑色描边", stringValue(zh, "settings_subtitle_background_outline_summary"))
        assertEquals("半透明背景", stringValue(zh, "settings_subtitle_background_semi_summary"))
        assertEquals("实底黑底", stringValue(zh, "settings_subtitle_background_solid_summary"))
        assertEquals("No background", stringValue(en, "settings_subtitle_background_none_summary"))
        assertEquals("Black outline", stringValue(en, "settings_subtitle_background_outline_summary"))
        assertEquals("Translucent background", stringValue(en, "settings_subtitle_background_semi_summary"))
        assertEquals("Solid black background", stringValue(en, "settings_subtitle_background_solid_summary"))
        listOf(
            "settings_subtitle_background_none_summary",
            "settings_subtitle_background_outline_summary",
            "settings_subtitle_background_semi_summary",
            "settings_subtitle_background_solid_summary",
        ).forEach { name ->
            assertTrue("中文字符串缺少 $name", zh.contains("name=\"$name\""))
            assertTrue("英文字符串缺少 $name", en.contains("name=\"$name\""))
        }
        val overviewContent = rawSource("ui/settings/SettingsOverviewContent.kt")
        val summaryStart = overviewContent.indexOf("val subtitleSize = SubtitleStylePolicy.parseSize(")
        val summaryEnd = overviewContent.indexOf("val screenSummary", summaryStart)
        assertTrue("找不到字幕摘要实现块", summaryStart >= 0 && summaryEnd > summaryStart)
        val summaryBlock = overviewContent.substring(summaryStart, summaryEnd)
        assertTrue(
            "字幕摘要按 SubtitleStylePolicy 解析字号/位置/背景并拼装带标签的中英资源模板",
            summaryBlock.contains("SubtitleStylePolicy.parseSize(settings.subtitleSize.storageKey)") &&
                summaryBlock.contains("SubtitleStylePolicy.parsePosition(settings.subtitlePosition.storageKey)") &&
                summaryBlock.contains("SubtitleStylePolicy.parseBackground(settings.subtitleBackground.storageKey)") &&
                summaryBlock.contains("R.string.settings_summary_subtitles_format") &&
                summaryBlock.contains("subtitleSizeLabelRes(subtitleSize)") &&
                summaryBlock.contains("subtitlePositionLabelRes(subtitlePosition)") &&
                summaryBlock.contains("subtitleBackgroundSummaryRes(subtitleBackground)") &&
                !summaryBlock.contains("settings_category_summary_format") &&
                !summaryBlock.contains("，标准"),
        )
        val mappings = rawSource("ui/settings/SettingsLabelMappings.kt")
        assertTrue(
            "subtitleBackgroundSummaryRes 覆盖四档字幕背景并映射到摘要专用资源",
            mappings.contains("internal fun subtitleBackgroundSummaryRes(background: SubtitleBackground): Int = when (background)") &&
                mappings.contains("SubtitleBackground.NONE -> R.string.settings_subtitle_background_none_summary") &&
                mappings.contains("SubtitleBackground.OUTLINE -> R.string.settings_subtitle_background_outline_summary") &&
                mappings.contains("SubtitleBackground.SEMI -> R.string.settings_subtitle_background_semi_summary") &&
                mappings.contains("SubtitleBackground.SOLID -> R.string.settings_subtitle_background_solid_summary"),
        )
    }

    @Test
    fun one_way_system_settings_launches_do_not_suppress_background_pause() {
        val screen = rawSource("ui/settings/SettingsScreen.kt")
        val openStart = screen.indexOf("val openNotificationSettings: () -> Unit = {")
        val openEnd = screen.indexOf("SettingsScreen(", openStart)
        assertTrue("找不到通知设置打开处理块", openStart >= 0 && openEnd > openStart)
        val openBlock = screen.substring(openStart, openEnd)
        assertEquals(
            "通知设置主入口与应用详情设置回退均为单向启动，必须传 suppressPause = false",
            2,
            Regex("""launchAppInitiatedExternalActivity\(suppressPause = false\) \{""").findAll(openBlock).count(),
        )
        assertTrue(
            "通知设置跳转保留 markAppInitiatedExternalIntent 与双回退失败清理抑制标记",
            openBlock.contains("markAppInitiatedExternalIntent(") &&
                openBlock.contains("ACTION_APP_NOTIFICATION_SETTINGS") &&
                openBlock.contains("ACTION_APPLICATION_DETAILS_SETTINGS") &&
                openBlock.contains("PipModeState.clearAppInitiatedActivityLaunch()"),
        )
        assertFalse(
            "通知设置跳转不得再使用默认 suppressPause = true 重载",
            Regex("""launchAppInitiatedExternalActivity\s*\{""").containsMatchIn(openBlock),
        )

        val missing = rawSource("ui/settings/SettingsMissingMediaSection.kt")
        val missingOpenStart = missing.indexOf("val onOpenSettings")
        val missingOpenEnd = missing.indexOf("LifecycleResumeEffect", missingOpenStart)
        assertTrue("找不到失效媒体打开设置块", missingOpenStart >= 0 && missingOpenEnd > missingOpenStart)
        val missingOpenBlock = missing.substring(missingOpenStart, missingOpenEnd)
        assertTrue(
            "失效媒体打开应用详情设置为单向启动，必须经 suppressPause = false 守卫并保留失败复位",
            missingOpenBlock.contains("markAppInitiatedExternalIntent(") &&
                missingOpenBlock.contains("launchAppInitiatedExternalActivity(suppressPause = false) {") &&
                missingOpenBlock.contains("context.startActivity(intent)") &&
                missingOpenBlock.contains("if (!launched)") &&
                !Regex("""launchAppInitiatedExternalActivity\s*\{""").containsMatchIn(missingOpenBlock),
        )

        val backupCode = codeOf("ui/settings/SettingsBackupSection.kt")
        val backupRaw = rawSource("ui/settings/SettingsBackupSection.kt")
        assertTrue(
            "备份文件选择器等结果型启动保持默认守卫（抑制短窗口后台暂停）",
            !backupRaw.contains("suppressPause = false") &&
                Regex("""launchAppInitiatedExternalActivity\s*\{""").findAll(backupCode).count() >= 4,
        )
    }
}
