/*
[INPUT]: 依赖 Compose foundation 布局（Box、Column、PaddingValues、fillMaxWidth）、foundation.lazy.LazyListScope、Material3.HorizontalDivider、ui.Modifier、ui.focus.focusRequester、ui.theme（Spacing、appColors）与同包 SettingsScreenState、SettingsActions、SettingsPageFocus、settingsPageFocusTarget、SettingsPage、SettingsCard、TagsEntryRow、HiddenMediaEntryRow、LibraryStatsSection、MissingMediaSection、ThumbnailCacheSection
[OUTPUT]: 导出 LazyListScope.settingsLibraryItems 媒体库页 Lazy 列表渲染函数
[POS]: ui/settings 的媒体库页渲染层。按标签/隐藏媒体入口、媒体库统计（状态非空时）、失效媒体清理（控制器非空时）与缩略图缓存管理顺序声明 Lazy item；失效媒体扫描按钮接 focus 的扫描触发 FocusRequester，回调经 SettingsActions 与各控制器写回。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

internal fun LazyListScope.settingsLibraryItems(
    state: SettingsScreenState,
    actions: SettingsActions,
    focus: SettingsPageFocus,
) {
    item(key = "tags-card", contentType = "settings-group-card") {
        Box(
            modifier = Modifier.settingsPageFocusTarget(SettingsPage.LIBRARY, focus),
        ) {
            SettingsCard(contentPadding = PaddingValues(vertical = Spacing.s4)) {
                Column {
                    TagsEntryRow(tagCount = state.tagCount, onClick = actions.onTagsClick)
                    HorizontalDivider(color = appColors.borderSubtle)
                    HiddenMediaEntryRow(hiddenCount = state.hiddenCount, onClick = actions.onHiddenClick)
                }
            }
        }
    }
    state.libraryStatsState?.let { statsState ->
        item(key = "stats-card", contentType = "settings-card") {
            SettingsCard {
                LibraryStatsSection(state = statsState)
            }
        }
    }
    state.missingMediaControls?.let { controls ->
        item(key = "missing-media-card", contentType = "settings-card") {
            SettingsCard {
                MissingMediaSection(
                    state = controls.state,
                    onScan = controls.onScan,
                    onOpenSettings = controls.onOpenSettings,
                    scanButtonModifier = Modifier.focusRequester(focus.missingScanTriggerRequester),
                )
            }
        }
    }
    item(key = "cache-card", contentType = "settings-card") {
        SettingsCard {
            ThumbnailCacheSection(
                state = state.thumbnailCacheState,
                onClear = actions.onClearThumbnailCache,
                onRetry = actions.onRetryThumbnailCache,
            )
        }
    }
}
