/*
[INPUT]: 依赖 Compose foundation（horizontalScroll/rememberScrollState/布局/selectableGroup）、Material3（MaterialTheme）、ui.res.stringResource 与 R.string 的 history_* 字符串资源；依赖 ui.components（ChoiceChip、TagFilterChip）、ui.theme（AppSpacing、Spacing）、domain（HistoryFilter、TagSummary）
[OUTPUT]: 导出内部可组合 HistoryFilterChips 与 historyFilterLabel
[POS]: ui/history 的筛选控件层。HistoryFilterChips 渲染横向滚动的共享 TagFilterChip 标签下拉入口（固定行首）与类型单选芯片（全部/视频/音频/收藏/未播完，内层 selectableGroup 单选组、48dp 最小触达）；共享标签芯片角色、操作提示、标签计数与焦点归还统一由 ui.components 提供；无标签且未选中标签时隐藏入口；只接受状态与回调，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.HistoryFilter
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.TagFilterChip
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppSpacing

@Composable
internal fun historyFilterLabel(filter: HistoryFilter): String = stringResource(
    when (filter) {
        HistoryFilter.ALL -> R.string.history_filter_all
        HistoryFilter.VIDEO -> R.string.history_filter_video
        HistoryFilter.AUDIO -> R.string.history_filter_audio
        HistoryFilter.FAVORITE -> R.string.history_filter_favorite
        HistoryFilter.UNFINISHED -> R.string.history_filter_unfinished
    },
)

@Composable
internal fun HistoryFilterChips(
    selected: HistoryFilter,
    tags: List<TagSummary>,
    selectedTagId: Long?,
    onSelect: (HistoryFilter) -> Unit,
    onTagFilterChange: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tags.isNotEmpty() || selectedTagId != null) {
            TagFilterChip(
                tags = tags,
                selectedTagId = selectedTagId,
                onTagFilterChange = onTagFilterChange,
            )
        }
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HistoryFilter.entries.forEach { filter ->
                ChoiceChip(
                    text = historyFilterLabel(filter),
                    selected = filter == selected,
                    onClick = { onSelect(filter) },
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                    shape = MaterialTheme.shapes.small,
                )
            }
        }
    }
}
