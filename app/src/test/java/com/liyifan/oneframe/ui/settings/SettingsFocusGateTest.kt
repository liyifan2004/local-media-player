/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/settings/SettingsScreen.kt、SettingsComponents.kt、ui/about/AboutScreen.kt 及页面源码
[OUTPUT]: 导出 SettingsFocusGateTest（设置二级页实际焦点状态判定、更新卡恢复重聚焦、关于页更新卡不可聚焦回退 GitHub 按钮、应用图标 IO 切换与加载态、页面禁止 requestFocus isSuccess 判断的源码门禁，4 个用例）
[POS]: test/ui/settings 的第九轮焦点与平台线程门禁。锁定焦点成功判定改用 onFocusChanged/FocusState，设置页更新禁用态有聚焦入口，关于页按更新卡可聚焦性选择首焦目标，应用图标切换不在主线程做 PackageManager IPC。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsFocusGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawCodeOf(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    private fun codeOf(path: String): String = KotlinSourceScanner.maskNonCode(rawCodeOf(path))

    @Test
    fun settings_subpages_use_real_focus_state_and_retry_update_card_recovery() {
        val screen = codeOf("ui/settings/SettingsScreen.kt")
        assertTrue(
            "二级页焦点目标必须经 onFocusChanged 记录实际焦点状态",
            screen.contains("mutableStateMapOf<SettingsPage, Boolean>()") &&
                screen.contains("onFocusChanged { subPageFocusStates[currentPage] = it.hasFocus }"),
        )
        assertTrue(
            "子页焦点成功必须以实际焦点状态判断并保留 lastFocusedSubPage/moveFocus 兜底",
            screen.contains("var focused = subPageFocusStates[page] == true") &&
                screen.contains("subPageFocusManager.moveFocus(FocusDirection.Next)") &&
                screen.contains("if (focused) lastFocusedSubPage = page"),
        )
        assertTrue(
            "更新卡从禁用态恢复可聚焦时必须重新请求焦点",
            screen.contains("val recoveredUpdateCard = page == SettingsPage.UPDATES") &&
                screen.contains("previousUpdateCardActionFocusable") &&
                screen.contains("lastFocusedSubPage == page && !recoveredUpdateCard"),
        )
        assertFalse(
            "设置页不得再用 requestFocus().isSuccess 判断聚焦成功",
            screen.contains("requestFocus() }.isSuccess"),
        )
    }

    @Test
    fun about_falls_back_to_github_button_when_update_card_is_not_focusable() {
        val about = codeOf("ui/about/AboutScreen.kt")
        assertTrue(
            "关于页必须按更新状态判定更新卡可聚焦性",
            about.contains("rememberUpdateUiState(updateManager)") &&
                about.contains("updateSettingsCardHasFocusableAction(updateState)"),
        )
        assertTrue(
            "关于页更新卡禁用态不保留焦点节点并仅在可聚焦时挂初始焦点组",
            about.contains("statusFocusableWhenDisabled = false") &&
                about.contains("if (updateCardFocusable)") &&
                about.contains("Modifier.initialFocusGroup(initialFocusRequester)"),
        )
        assertTrue(
            "更新卡不可聚焦时 GitHub 按钮承接初始焦点",
            about.contains("githubButtonHasFocus") &&
                about.contains("Modifier.focusRequester(initialFocusRequester)") &&
                about.contains("updateCardFocusKey"),
        )
        assertTrue(
            "关于页首焦点以 onFocusChanged 实际焦点状态判定，失败 moveFocus 兜底",
            about.contains("onFocusChanged { updateCardHasFocus = it.hasFocus }") &&
                about.contains("onFocusChanged { githubButtonHasFocus = it.hasFocus }") &&
                about.contains("var focused = hasFocus()") &&
                about.contains("focusManager.moveFocus(FocusDirection.Next)"),
        )
        assertFalse("关于页不得继续用 requestFocus().isSuccess 判断成功", about.contains("requestFocus() }.isSuccess"))
        assertFalse("关于页不得继续使用一次性 consumed 标志", about.contains("var consumed"))
    }

    @Test
    fun owned_pages_do_not_decide_focus_success_with_run_catching_is_success() {
        val ownedDirectories = listOf(
            "ui/about/",
            "ui/favorites/",
            "ui/folder/",
            "ui/hidden/",
            "ui/history/",
            "ui/home/",
            "ui/importflow/",
            "ui/search/",
            "ui/settings/",
            "ui/tags/",
            "ui/update/",
        )
        val pattern = Regex("""requestFocus\(\)\s*\}\s*\.isSuccess""")
        val violations = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .filter { file ->
                val path = KotlinSourceScanner.relativePath(file, mainJavaDir)
                ownedDirectories.any { path.startsWith(it) }
            }
            .flatMap { file ->
                val path = KotlinSourceScanner.relativePath(file, mainJavaDir)
                val content = KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
                pattern.findAll(content).map { match ->
                    "$path:${KotlinSourceScanner.lineOf(file.readText(Charsets.UTF_8), match.range.first)}"
                }.toList()
            }
        assertTrue(
            "requestFocus 返回 Unit，禁止以 runCatching.isSuccess 判断聚焦成功：\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun app_icon_switch_runs_package_manager_ipc_on_io_and_keeps_loading_and_failure_feedback() {
        val screen = codeOf("ui/settings/SettingsScreen.kt")
        assertTrue(
            "应用图标切换必须在 IO 线程执行 AppIconManager.apply",
            screen.contains("withContext(Dispatchers.IO)") &&
                screen.contains("AppIconManager.apply(context.applicationContext, requested)"),
        )
        assertFalse(
            "不得在主线程直接调用 AppIconManager.apply",
            screen.contains("when (AppIconManager.apply(context, requested))"),
        )
        assertTrue(
            "切换期间保持加载态并在回主线程后更新或回滚样式",
            screen.contains("var appIconApplying by remember { mutableStateOf(false) }") &&
                screen.contains("appIconApplying = true") &&
                screen.contains("appIconApplying = false") &&
                screen.contains("lastAppliedIconStyle = requested") &&
                screen.contains("repository.setAppIconStyle(lastAppliedIconStyle)"),
        )
        assertTrue(
            "切换失败必须回主线程显示 Snackbar 提示",
            screen.contains("snackbarHostState.showSnackbar(appIconFailedMessage)"),
        )
        assertTrue(
            "设置页必须把加载态传给应用图标样式区",
            screen.contains("applying = appIconApplying"),
        )
        val components = codeOf("ui/settings/SettingsComponents.kt")
        assertTrue(
            "AppIconStyleSection 必须支持 applying 加载态、禁用卡片并显示加载指示",
            components.contains("applying: Boolean = false") &&
                components.contains("AppSpinner(") &&
                components.contains("clearAndSetSemantics") &&
                components.contains("enabled = !applying") &&
                components.contains("enabled = enabled"),
        )
    }
}
