/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/history/HistoryScreen.kt、HistoryMediaItemRow.kt、HistoryRowMenu.kt 与 strings_history 中英资源
[OUTPUT]: 导出 HistoryUxRegressionTest（历史摘要与筛选移入 LazyColumn 头部、标记为已播完与重置进度均经确认弹窗且归还焦点（已播完 accent、重置 error）、日期分组标题 titleMedium 与 heading 语义及大字号条数下移独占一行、全部历史被隐藏空态（仅隐藏且已播放条目计数）与跳转隐藏媒体页、清空文本按钮移除显式 labelLarge 覆盖、清空弹窗范围/数量与 watched 语义文案、行内收藏星标与成功反馈文案、历史复用共享撤销 Snackbar 组件且无私有展示循环、错误态采用 EmptyState 默认中性样式与筛选 Column 分组独立 FlowRow 换行源码门禁，9 个用例）
[POS]: test/ui/history 的交互与无障碍回归门禁。锁定 200% 横屏头部可滚动、重置进度需确认、清空范围明确与收藏反馈可见；历史行提取至 HistoryMediaItemRow.kt 后仍保留行内星标与重置确认焦点归还；日期分组标题与区块标题层级一致；错误态采用 EmptyState 默认中性样式，筛选标签与状态经 Column 分组且 FlowRow 互不嵌套。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryUxRegressionTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun history_headers_scroll_and_reset_clear_confirmations_are_explicit() {
        val screen = source("ui/history/HistoryScreen.kt")
        val row = source("ui/history/HistoryMediaItemRow.kt")
        assertTrue(
            "统计摘要与筛选芯片必须移入 LazyColumn 头部避免 200% 横屏挤占列表",
            screen.contains("item(key = \"history-header\", contentType = \"history-header\")") &&
                screen.contains("header = headerContent"),
        )
        assertTrue(
            "清空弹窗按筛选状态复数说明可见条数与全部总数",
            screen.contains("history_clear_dialog_message_filtered") &&
                screen.contains("history_clear_dialog_message_all") &&
                screen.contains("pluralStringResource("),
        )
        assertTrue(
            "重置进度必须经确认弹窗且归还行菜单触发按钮焦点",
            row.contains("history_reset_progress_dialog_title") &&
                row.contains("returnFocusRequester = rowMenuTriggerRequester") &&
                row.contains("showResetConfirm = true") &&
                row.contains("history_reset_progress_dialog_message"),
        )
        assertTrue(
            "标记为已播完必须经确认弹窗且归还行菜单触发按钮焦点",
            row.contains("showMarkWatchedConfirm = true") &&
                row.contains("history_mark_watched_dialog_title") &&
                row.contains("history_mark_watched_dialog_message") &&
                row.contains("history_mark_watched_confirm") &&
                row.contains("returnFocusRequester = rowMenuTriggerRequester"),
        )
        assertTrue(
            "行标题在收藏时显示星标",
            row.contains("imageVector = AppIcons.Star") &&
                row.contains("R.string.history_favorite_indicator"),
        )
        assertTrue(
            "标记为已播完属于常态进度确认，确认按钮使用非危险 accent 色",
            Regex(
                """Text\(\s*text = stringResource\(R\.string\.history_mark_watched_confirm\),\s*color = appColors\.accent,?\s*\)""",
            ).containsMatchIn(row),
        )
        assertTrue(
            "重置进度移出历史属于破坏性操作，确认按钮保留 error 色",
            Regex(
                """Text\(\s*text = stringResource\(R\.string\.history_reset_progress_confirm\),\s*color = appColors\.error,?\s*\)""",
            ).containsMatchIn(row),
        )
        assertTrue(
            "清空与重置确认弹窗标题均具备 heading 语义",
            Regex("""modifier = Modifier\.semantics \{ heading\(\) \}""")
                .findAll(screen + row)
                .count() >= 2,
        )
        val menu = source("ui/history/HistoryRowMenu.kt")
        assertTrue(
            "HistoryRowMenu 支持外部传入触发按钮 FocusRequester",
            menu.contains("triggerFocusRequester: FocusRequester? = null") &&
                menu.contains("resolvedTriggerFocusRequester"),
        )
    }

    @Test
    fun history_date_header_uses_section_level_title_with_heading_semantics() {
        val header = source("ui/history/HistoryDateHeader.kt")
        assertTrue(
            "日期分组标题与区块标题层级一致，使用 titleMedium 并保留 heading 语义、日期允许两行省略",
            header.contains("style = MaterialTheme.typography.titleMedium") &&
                !header.contains("style = MaterialTheme.typography.titleSmall") &&
                header.contains("heading()") &&
                header.contains("maxLines = HISTORY_DATE_HEADER_MAX_LABEL_LINES") &&
                header.contains("HISTORY_DATE_HEADER_MAX_LABEL_LINES = 2") &&
                header.contains("TextOverflow.Ellipsis"),
        )
        assertTrue(
            "字体倍率 ≥1.3× 时条数经 Column 下移独占一行并允许两行省略，320dp 2.0× 中文完整日期可读",
            header.contains("fun shouldStackHistoryDateHeaderCount(fontScale: Float): Boolean") &&
                header.contains("fontScale >= HISTORY_DATE_HEADER_STACK_FONT_SCALE") &&
                header.contains("HISTORY_DATE_HEADER_STACK_FONT_SCALE = 1.3f") &&
                header.contains("if (stackCount) {") &&
                header.contains("Column(") &&
                header.contains("HISTORY_DATE_HEADER_MAX_COUNT_LINES = 2") &&
                header.contains("shouldStackHistoryDateHeaderCount(LocalDensity.current.fontScale)"),
        )
        assertTrue("1.0× 与 1.29× 保持同行", !shouldStackHistoryDateHeaderCount(1.0f) && !shouldStackHistoryDateHeaderCount(1.29f))
        assertTrue("1.3× 与 2.0× 下移独占一行", shouldStackHistoryDateHeaderCount(1.3f) && shouldStackHistoryDateHeaderCount(2.0f))
    }

    @Test
    fun history_hidden_empty_state_opens_hidden_media_and_has_copy() {
        val screen = source("ui/history/HistoryScreen.kt")
        val viewModel = source("ui/history/HistoryViewModel.kt")
        assertTrue(
            "全部历史对应媒体被隐藏时展示隐藏说明与前往隐藏媒体主按钮",
            screen.contains("state.hiddenCount") &&
                screen.contains("R.string.history_hidden_empty_title") &&
                screen.contains("R.plurals.history_hidden_empty_description") &&
                screen.contains("R.string.history_hidden_empty_open_hidden") &&
                screen.contains("onClick = onOpenHidden"),
        )
        assertTrue(
            "历史隐藏计数仅统计隐藏且 lastPlayedAt 大于 0 的条目，不使用全库隐藏计数",
            viewModel.contains("repository.observeHiddenItems()") &&
                viewModel.contains("(item.lastPlayedAt ?: 0L) > 0L") &&
                !viewModel.contains("observeHiddenCount"),
        )
        val nav = source("ui/navigation/AppNavHost.kt")
        assertTrue(
            "AppNavHost 为历史路由注入隐藏媒体页跳转",
            nav.contains("HistoryRoute(") &&
                nav.contains("onOpenHidden = { navController.navigate(Routes.HIDDEN) }"),
        )
        listOf("values" to "values/strings_history.xml", "values-en" to "values-en/strings_history.xml")
            .forEach { (locale, path) ->
                val xml = resource(path)
                listOf(
                    "history_hidden_empty_title",
                    "history_hidden_empty_description",
                    "history_hidden_empty_open_hidden",
                ).forEach { key ->
                    assertTrue("$locale 缺少 $key", xml.contains("\"$key\""))
                }
            }
        val zh = resource("values/strings_history.xml")
        val en = resource("values-en/strings_history.xml")
        assertTrue("中文说明隐藏媒体恢复路径", zh.contains("隐藏的媒体"))
        assertTrue("英文说明隐藏媒体恢复路径", en.contains("Hidden media"))
    }

    @Test
    fun history_clear_text_button_removes_explicit_label_large_override() {
        val exportAction = source("ui/history/HistoryExportAction.kt")
        val clearStart = exportAction.indexOf("internal fun HistoryTopBarActions(")
        assertTrue("应找到 HistoryTopBarActions", clearStart >= 0)
        val clearButton = exportAction.substring(clearStart, exportAction.indexOf("AppFocusIconButton(", clearStart))
        assertTrue(
            "清空文本按钮不再显式覆盖 labelLarge，交由 AppTextButton 统一文字样式",
            clearButton.contains("R.string.history_clear_action") &&
                !clearButton.contains("MaterialTheme.typography.labelLarge"),
        )
    }

    @Test
    fun history_reuses_shared_undo_snackbar_and_drops_private_snackbar_loop() {
        val screen = source("ui/history/HistoryScreen.kt")
        val messages = source("ui/history/HistoryMessages.kt")
        assertTrue(
            "历史页必须经共享模型映射与 showAppUndoSnackbar 展示并复用 AppUndoSnackbarHost",
            screen.contains("toAppUndoSnackbarMessage(") &&
                screen.contains("showAppUndoSnackbar(") &&
                screen.contains("AppUndoSnackbarHost(hostState = snackbarHostState)") &&
                screen.contains("viewModel.messages.collectLatest") &&
                !screen.contains("AppSnackbarHost("),
        )
        assertTrue(
            "HistoryMessages 只保留业务消息与共享模型映射，不得再直接操作 SnackbarHostState",
            messages.contains("AppUndoSnackbarMessage") &&
                messages.contains("resolveAppSnackbarText(") &&
                !messages.contains("SnackbarHostState") &&
                !messages.contains("showSnackbar(") &&
                !messages.contains("SnackbarDuration") &&
                !messages.contains("currentSnackbarData"),
        )
    }

    @Test
    fun history_error_state_uses_neutral_empty_state_style() {
        val screen = source("ui/history/HistoryScreen.kt")
        assertTrue(
            "历史错误态保留 ErrorOutline 图标",
            screen.contains("AppIcons.ErrorOutline"),
        )
        assertFalse(
            "历史错误态不得再使用红色 errorContainerColor 图标容器",
            screen.contains("errorContainerColor"),
        )
        assertFalse(
            "历史错误态不得再使用 onErrorContainer 红色图标前景",
            screen.contains("onErrorContainer"),
        )
        assertFalse(
            "历史错误态不得绕过语义 token 使用 MaterialTheme.colorScheme.errorContainer",
            screen.contains("MaterialTheme.colorScheme.errorContainer"),
        )
        assertTrue(
            "历史页保留 appColors 导入",
            screen.contains("import com.liyifan.oneframe.ui.theme.appColors"),
        )
    }

    @Test
    fun history_empty_states_use_primary_button_for_single_rescue_action() {
        val screen = source("ui/history/HistoryScreen.kt")
        assertFalse(
            "历史页单按钮空态与错误态不得使用 AppSecondaryButton",
            screen.contains("AppSecondaryButton"),
        )
        listOf(
            "history_retry",
            "history_back_to_library",
            "history_view_all",
        ).forEach { key ->
            assertTrue(
                "历史页空态救援动作 $key 必须使用 AppPrimaryButton",
                Regex("""AppPrimaryButton\(\s*text = stringResource\(R\.string\.$key\)""")
                    .containsMatchIn(screen),
            )
        }
    }

    @Test
    fun history_filter_chips_wrap_without_horizontal_scroll() {
        val controls = source("ui/history/HistoryFilterControls.kt")
        assertTrue(
            "历史筛选必须经 Column 分组并以独立全宽 FlowRow 换行且保留标签筛选与类型单选分组",
            Regex("""\bFlowRow\(""").findAll(controls).count() == 2 &&
                controls.contains("Column(") &&
                controls.contains("verticalArrangement = Arrangement.spacedBy(Spacing.s8)") &&
                Regex("""FlowRow\(""").findAll(controls).count { index ->
                    controls.substring(index.range.first).take(120).contains("fillMaxWidth()")
                } >= 2 &&
                controls.contains(".selectableGroup()") &&
                controls.contains("TagFilterChip(") &&
                controls.contains("ChoiceChip("),
        )
        assertFalse(
            "历史筛选 FlowRow 不得再嵌套 FlowRow 导致单行测量裁切",
            Regex("""FlowRow\([\s\S]{0,260}FlowRow\(""").containsMatchIn(controls),
        )
        assertTrue(
            "历史筛选 FlowRow 横向与纵向间距均为 8dp",
            Regex("""horizontalArrangement = Arrangement\.spacedBy\(AppSpacing\.controlGap\)""")
                .findAll(controls).count() >= 2 &&
                Regex("""verticalArrangement = Arrangement\.spacedBy\(Spacing\.s8\)""")
                    .findAll(controls).count() >= 2,
        )
        assertFalse(
            "历史筛选行不得保留窄条横向滑动",
            controls.contains("horizontalScroll"),
        )
    }

    @Test
    fun history_strings_cover_confirmations_feedback_and_scope_in_both_locales() {
        listOf("values" to "values/strings_history.xml", "values-en" to "values-en/strings_history.xml")
            .forEach { (locale, path) ->
                val xml = resource(path)
                listOf(
                    "history_clear_dialog_message_all",
                    "history_clear_dialog_message_filtered",
                    "history_reset_progress_dialog_title",
                    "history_reset_progress_dialog_message",
                    "history_reset_progress_confirm",
                    "history_mark_watched_dialog_title",
                    "history_mark_watched_dialog_message",
                    "history_mark_watched_confirm",
                    "history_favorite_indicator",
                    "history_message_favorited_format",
                    "history_message_unfavorited_format",
                ).forEach { key ->
                    assertTrue("$locale 缺少 $key", xml.contains("\"$key\""))
                }
            }
        val zh = resource("values/strings_history.xml")
        val en = resource("values-en/strings_history.xml")
        assertTrue("中文清空文案需澄清已播完标记会清除", zh.contains("已播完标记"))
        assertFalse("历史文案不得再使用旧术语已看完", zh.contains("已看完"))
        assertTrue("中文历史未播完进度文案使用看到而非播放中", zh.contains("<string name=\"history_progress_watched\">看到 %1${'$'}s</string>"))
        assertTrue("中文历史进度状态描述使用未播完而非播放中", zh.contains("<string name=\"history_state_in_progress\">未播完</string>"))
        assertTrue("英文历史未播完进度文案使用 Watched", en.contains("<string name=\"history_progress_watched\">Watched %1${'$'}s</string>"))
        assertTrue("英文历史进度状态描述不复用 Playing", en.contains("<string name=\"history_state_in_progress\">In progress</string>"))
        assertTrue("中文清空文案需说明未播完进度保留", zh.contains("未播完的播放进度仍会保留"))
        assertTrue("英文清空文案需说明 finished marks", en.contains("Finished marks"))
        assertFalse("旧清空文案不得再无条件声称进度保留", en.contains("Playback progress will be kept."))
    }
}
