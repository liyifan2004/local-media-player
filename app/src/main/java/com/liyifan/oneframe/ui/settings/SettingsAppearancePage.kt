/*
[INPUT]: 依赖 foundation.layout.Box、foundation.lazy.LazyListScope、ui.Modifier 与同包 SettingsScreenState、SettingsActions、SettingsPageFocus、settingsPageFocusTarget、SettingsPage、SettingsCard、AppearanceModeSection、AppearanceMode、appearanceModeFor、appearanceModeTargetThemeId、ThemeGrid、FontScaleSection、AppIconStyleSection；依赖 domain.StartupThemePolicy
[OUTPUT]: 导出 LazyListScope.settingsAppearanceItems 外观页 Lazy 列表渲染函数
[POS]: ui/settings 的外观页渲染层。按主题模式卡、与当前明暗一致的主题预览网格、字体倍率与应用图标样式顺序声明 Lazy item；主题模式选择经本地 onAppearanceModeSelect 汇入 actions 的跟随系统开关与当前主题浅深配对主题写入（appearanceModeTargetThemeId(mode, settings.themeId)），点击主题卡直接选择该主题并在跟随系统时先关闭跟随，不持有页面状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import com.liyifan.oneframe.domain.StartupThemePolicy

internal fun LazyListScope.settingsAppearanceItems(
    state: SettingsScreenState,
    actions: SettingsActions,
    focus: SettingsPageFocus,
) {
    val settings = state.settings
    val onAppearanceModeSelect: (AppearanceMode) -> Unit = { mode ->
        when (mode) {
            AppearanceMode.SYSTEM -> {
                if (!settings.followSystemTheme) {
                    actions.onFollowSystemThemeChange(true)
                }
            }
            AppearanceMode.LIGHT, AppearanceMode.DARK -> {
                val wasFollowing = settings.followSystemTheme
                if (wasFollowing) {
                    actions.onFollowSystemThemeChange(false)
                }
                val targetTheme = appearanceModeTargetThemeId(mode, settings.themeId)
                if (targetTheme != null && (wasFollowing || settings.themeId != targetTheme)) {
                    actions.onThemeSelect(targetTheme)
                }
            }
        }
    }
    item(key = "appearance-mode-card", contentType = "settings-options-card") {
        Box(
            modifier = Modifier.settingsPageFocusTarget(SettingsPage.APPEARANCE, focus),
        ) {
            SettingsCard {
                AppearanceModeSection(
                    selectedMode = appearanceModeFor(
                        themeId = settings.themeId,
                        followSystemTheme = settings.followSystemTheme,
                    ),
                    onModeSelect = onAppearanceModeSelect,
                )
            }
        }
    }
    item(key = "theme-grid", contentType = "settings-theme-grid") {
        val effectiveTheme = StartupThemePolicy.resolve(
            storedThemeKey = settings.themeId.storageKey,
            followSystemTheme = settings.followSystemTheme,
            systemDark = state.systemDark,
        )
        SettingsCard {
            ThemeGrid(
                effectiveTheme = effectiveTheme,
                onThemeSelect = { chosen ->
                    if (settings.followSystemTheme) {
                        actions.onFollowSystemThemeChange(false)
                    }
                    if (settings.themeId != chosen || settings.followSystemTheme) {
                        actions.onThemeSelect(chosen)
                    }
                },
            )
        }
    }
    item(key = "font-scale", contentType = "settings-options-card") {
        SettingsCard {
            FontScaleSection(
                selectedScale = settings.fontScale,
                onFontScaleSelect = actions.onFontScaleSelect,
            )
        }
    }
    item(key = "app-icon", contentType = "settings-options-card") {
        SettingsCard {
            AppIconStyleSection(
                selectedStyle = settings.appIconStyle,
                onSelect = actions.onAppIconStyleSelect,
                applying = state.appIconApplying,
            )
        }
    }
}
