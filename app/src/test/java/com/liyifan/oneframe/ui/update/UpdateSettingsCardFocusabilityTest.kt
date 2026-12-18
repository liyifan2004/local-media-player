/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner 与主源码 update.UpdateUiState、ui.update.updateSettingsCardHasFocusableAction
[OUTPUT]: 导出 UpdateSettingsCardFocusabilityTest（更新卡可聚焦操作纯规则状态矩阵、UpdateSettingsCard 焦点状态行/恢复重聚焦与离线模式关闭入口源码门禁，3 个用例）
[POS]: test/ui/update 的焦点门禁。锁定更新卡检查中禁用态仍有可聚焦状态行，离线模式提供「去关闭离线模式」可聚焦入口，下载中取消自动下载与就绪忽略取消忽略均为可聚焦操作，恢复可聚焦时重新请求焦点，并供关于页判定回退目标。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.update.UpdateUiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UpdateSettingsCardFocusabilityTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    @Test
    fun focusable_action_matrix_matches_card_branches() {
        val idle = UpdateUiState(currentVersionName = "1.0.0")
        assertTrue("空闲态检查更新按钮可聚焦", updateSettingsCardHasFocusableAction(idle))
        assertTrue(
            "离线模式提供去关闭离线模式的可聚焦入口",
            updateSettingsCardHasFocusableAction(idle.copy(offlineMode = true)),
        )
        assertTrue(
            "离线模式叠加可用版本或错误仍提供关闭离线模式入口",
            updateSettingsCardHasFocusableAction(
                idle.copy(offlineMode = true, availableVersionName = "1.1.0", errorMessage = "failed"),
            ),
        )
        assertFalse("检查中无可用操作", updateSettingsCardHasFocusableAction(idle.copy(checking = true)))
        assertTrue(
            "下载中提供取消自动下载入口",
            updateSettingsCardHasFocusableAction(
                idle.copy(availableVersionName = "1.1.0", downloading = true),
            ),
        )
        assertTrue(
            "离线模式下载中仍提供关闭离线模式入口",
            updateSettingsCardHasFocusableAction(
                idle.copy(availableVersionName = "1.1.0", downloading = true, offlineMode = true),
            ),
        )
        assertTrue(
            "等待 Wi-Fi 提供移动数据下载与取消入口",
            updateSettingsCardHasFocusableAction(idle.copy(availableVersionName = "1.1.0", waitingForWifi = true)),
        )
        assertTrue(
            "等待 Wi-Fi 叠加离线模式时提供关闭离线模式入口",
            updateSettingsCardHasFocusableAction(
                idle.copy(availableVersionName = "1.1.0", waitingForWifi = true, offlineMode = true),
            ),
        )
        assertTrue(
            "就绪版本始终提供立即更新按钮",
            updateSettingsCardHasFocusableAction(idle.copy(readyVersionName = "1.1.0")),
        )
        assertTrue(
            "可重试错误提供重试下载按钮",
            updateSettingsCardHasFocusableAction(
                idle.copy(availableVersionName = "1.1.0", errorMessage = "failed"),
            ),
        )
        assertTrue(
            "已取消待重新下载提供重新下载按钮",
            updateSettingsCardHasFocusableAction(idle.copy(availableVersionName = "1.1.0")),
        )
        assertTrue(
            "已忽略版本提供取消忽略并检查按钮",
            updateSettingsCardHasFocusableAction(
                idle.copy(availableVersionName = "1.1.0", skippedVersion = "1.1.0"),
            ),
        )
        assertTrue(
            "就绪版本被忽略仍提供取消忽略入口",
            updateSettingsCardHasFocusableAction(
                idle.copy(
                    availableVersionName = "1.1.0",
                    readyVersionName = "1.1.0",
                    skippedVersion = "1.1.0",
                ),
            ),
        )
    }

    @Test
    fun update_card_keeps_focusable_status_row_and_refocuses_on_recovery() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/update/UpdatePrompt.kt"
        }.readText(Charsets.UTF_8)
        val code = KotlinSourceScanner.maskNonCode(source)
        assertTrue(
            "更新卡必须提供禁用态可聚焦状态行开关",
            code.contains("statusFocusableWhenDisabled: Boolean = true"),
        )
        assertTrue(
            "状态行在无操作且允许时以共享 InteractionSource 绘制焦点环并可聚焦",
            code.contains("MutableInteractionSource()") &&
                code.contains("appFocusRing(interactionSource = statusFocusInteractionSource)") &&
                code.contains("focusable(interactionSource = statusFocusInteractionSource)") &&
                code.contains("focusRequester(statusFocusRequester)"),
        )
        assertTrue(
            "操作与禁用状态切换且卡内仍有焦点时必须重新请求对应焦点目标",
            code.contains("val actionFocusRequester = remember { FocusRequester() }") &&
                code.contains("val statusFocusRequester = remember { FocusRequester() }") &&
                code.contains("LaunchedEffect(actionFocusable)") &&
                code.contains("val target = if (actionFocusable) actionFocusRequester else statusFocusRequester") &&
                code.contains("target.requestFocus()") &&
                code.contains("previousActionFocusable"),
        )
        assertTrue(
            "操作区必须以 initialFocusGroup 承接恢复后的焦点请求",
            code.contains("initialFocusGroup(actionFocusRequester)"),
        )
        assertTrue(
            "更新卡外层以 onFocusChanged 记录实际焦点状态",
            code.contains("onFocusChanged { focusState ->") &&
                code.contains("cardHasFocus = true"),
        )
    }

    @Test
    fun offline_card_explains_impact_and_turns_off_offline_mode() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/update/UpdatePrompt.kt"
        }.readText(Charsets.UTF_8)
        val code = KotlinSourceScanner.maskNonCode(source)
        assertTrue(
            "离线分支必须说明离线模式影响并渲染关闭入口",
            code.contains("} else if (state.offlineMode) {") &&
                source.contains("R.string.update_offline_mode_effect") &&
                source.contains("R.string.update_disable_offline_mode"),
        )
        assertTrue(
            "关闭入口必须同步设置仓库与 UpdateManager 关闭离线模式",
            code.contains("val settingsRepository = LocalAppSettingsRepository.current") &&
                code.contains("settingsRepository.setOfflineMode(false)") &&
                code.contains("updateManager.setOfflineMode(false)"),
        )
        val zh = listOf(
            File(workingDir, "src/main/res/values/strings_update.xml"),
            File(workingDir, "app/src/main/res/values/strings_update.xml"),
        ).first { it.isFile }.readText(Charsets.UTF_8)
        val en = listOf(
            File(workingDir, "src/main/res/values-en/strings_update.xml"),
            File(workingDir, "app/src/main/res/values-en/strings_update.xml"),
        ).first { it.isFile }.readText(Charsets.UTF_8)
        assertTrue("中文缺少关闭离线模式按钮文案", zh.contains("去关闭离线模式"))
        assertTrue("英文缺少关闭离线模式按钮文案", en.contains("Turn off offline mode"))
        assertTrue("中文缺少离线影响说明", zh.contains("update_offline_mode_effect"))
        assertTrue("英文缺少离线影响说明", en.contains("update_offline_mode_effect"))
    }
}
