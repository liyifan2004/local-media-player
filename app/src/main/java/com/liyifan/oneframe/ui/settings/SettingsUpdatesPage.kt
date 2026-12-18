/*
[INPUT]: 依赖 Compose foundation 布局（Box）、foundation.lazy.LazyListScope、ui.Modifier、ui.update.UpdateSettingsCard 与同包 SettingsScreenState、SettingsPageFocus、settingsPageFocusTarget、SettingsPage
[OUTPUT]: 导出 LazyListScope.settingsUpdatesItems 软件更新页 Lazy 列表渲染函数
[POS]: ui/settings 的软件更新页渲染层。仅在 UpdateManager 注入时声明带二级页焦点目标的更新卡 Lazy item，未注入更新管理器时页面为空。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import com.liyifan.oneframe.ui.update.UpdateSettingsCard

internal fun LazyListScope.settingsUpdatesItems(
    state: SettingsScreenState,
    focus: SettingsPageFocus,
) {
    val updateManager = state.updateManager ?: return
    item(key = "update-card", contentType = "settings-card") {
        Box(
            modifier = Modifier.settingsPageFocusTarget(SettingsPage.UPDATES, focus),
        ) {
            UpdateSettingsCard(updateManager)
        }
    }
}
