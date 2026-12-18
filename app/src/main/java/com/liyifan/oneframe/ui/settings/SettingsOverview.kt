/*
[INPUT]: 依赖 R.string 的 settings_overview_group_* 分组标题资源；依赖同包 SettingsPage 枚举
[OUTPUT]: 导出 SettingsOverviewGroup 枚举、SettingsOverviewGroupSpec 数据类、settingsOverviewGroups(includeUpdates) 纯规则与 overviewGroupTitleRes(group) 映射函数
[POS]: ui/settings 的设置概览分组纯规则。按任务频率将十个设置入口分为观看/播放、媒体库、其他三组；软件更新仅在更新管理器可用时进入媒体库组。不依赖 Compose。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.R

internal enum class SettingsOverviewGroup {
    WATCHING,
    LIBRARY,
    OTHER,
}

internal data class SettingsOverviewGroupSpec(
    val group: SettingsOverviewGroup,
    val pages: List<SettingsPage>,
)

internal fun settingsOverviewGroups(includeUpdates: Boolean): List<SettingsOverviewGroupSpec> = listOf(
    SettingsOverviewGroupSpec(
        group = SettingsOverviewGroup.WATCHING,
        pages = listOf(
            SettingsPage.APPEARANCE,
            SettingsPage.PLAYBACK,
            SettingsPage.GESTURES,
            SettingsPage.SUBTITLES,
            SettingsPage.SCREEN,
        ),
    ),
    SettingsOverviewGroupSpec(
        group = SettingsOverviewGroup.LIBRARY,
        pages = buildList {
            add(SettingsPage.LIBRARY)
            add(SettingsPage.ADVANCED)
            if (includeUpdates) {
                add(SettingsPage.UPDATES)
            }
        },
    ),
    SettingsOverviewGroupSpec(
        group = SettingsOverviewGroup.OTHER,
        pages = listOf(
            SettingsPage.ABOUT,
            SettingsPage.HELP,
        ),
    ),
)

internal fun overviewGroupTitleRes(group: SettingsOverviewGroup): Int = when (group) {
    SettingsOverviewGroup.WATCHING -> R.string.settings_overview_group_watching
    SettingsOverviewGroup.LIBRARY -> R.string.settings_overview_group_library
    SettingsOverviewGroup.OTHER -> R.string.settings_overview_group_other
}
