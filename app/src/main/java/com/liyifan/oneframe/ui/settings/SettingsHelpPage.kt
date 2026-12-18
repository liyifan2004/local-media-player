/*
[INPUT]: 依赖 Compose foundation.lazy.LazyListScope、ui.Modifier、ui.focus（focusRequester、onFocusChanged）与同包 SettingsHelpSection、SettingsPageFocus、SettingsPage
[OUTPUT]: 导出 LazyListScope.settingsHelpItems 帮助页 Lazy 列表渲染函数
[POS]: ui/settings 的帮助页渲染层。声明单个帮助卡 Lazy item，把二级页焦点状态监听与焦点请求器接到 SettingsHelpSection 首个可聚焦说明条目，带卡片不包外层 SettingsCard。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged

internal fun LazyListScope.settingsHelpItems(focus: SettingsPageFocus) {
    item(key = "help-card", contentType = "settings-card") {
        SettingsHelpSection(
            firstEntryModifier = Modifier
                .onFocusChanged {
                    focus.subPageFocusStates[SettingsPage.HELP] = it.hasFocus
                }
                .then(Modifier.focusRequester(focus.subPageFocusRequester)),
        )
    }
}
