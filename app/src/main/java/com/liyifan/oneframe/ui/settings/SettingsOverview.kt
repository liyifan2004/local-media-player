/*
[INPUT]: 依赖 R.string 的 settings_overview_group_* 分组标题资源；依赖同包 SettingsPage 枚举；依赖 java.util.Locale 归一化搜索词
[OUTPUT]: 导出 SettingsOverviewGroup 枚举、SettingsOverviewGroupSpec 数据类、SettingsOverviewSearchEntry 数据类、settingsOverviewGroups(includeUpdates) 分组纯规则、filterSettingsOverviewGroups(groups, entries, query) 搜索过滤纯规则与 overviewGroupTitleRes(group) 映射函数
[POS]: ui/settings 的设置概览分组与搜索过滤纯规则。按任务频率将设置入口分为观看/播放、媒体库、其他三组；软件更新仅在更新管理器可用时进入媒体库组；filterSettingsOverviewGroups 按当前语言标题与摘要裁剪入口并隐藏空分组。不依赖 Compose。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.R
import java.util.Locale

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

/** 设置概览单个入口的当前语言可搜索文本。 */
internal data class SettingsOverviewSearchEntry(
    val page: SettingsPage,
    val title: String,
    val summary: String,
)

/** 按标题或摘要过滤概览分组；空白查询返回原分组，匹配忽略首尾空白与大小写，空分组隐藏。 */
internal fun filterSettingsOverviewGroups(
    groups: List<SettingsOverviewGroupSpec>,
    entries: List<SettingsOverviewSearchEntry>,
    query: String,
): List<SettingsOverviewGroupSpec> {
    val normalized = query.trim().lowercase(Locale.ROOT)
    if (normalized.isEmpty()) return groups
    val matchedPages = entries.asSequence()
        .filter { entry ->
            entry.title.lowercase(Locale.ROOT).contains(normalized) ||
                entry.summary.lowercase(Locale.ROOT).contains(normalized)
        }
        .map { it.page }
        .toSet()
    return groups.mapNotNull { spec ->
        val pages = spec.pages.filter { it in matchedPages }
        if (pages.isEmpty()) null else spec.copy(pages = pages)
    }
}
