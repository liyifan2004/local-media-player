/*
[INPUT]: 依赖 Compose foundation（Box/Row/LazyColumn/itemsIndexed/PaddingValues）、Material3（Icon/Text/MaterialTheme）、图标（Search/FolderOpen）、语义 liveRegion、ui.res.stringResource 与 R.string 导入搜索资源；依赖 domain.FolderTreeSearchRow、ImportFolderTreeNode、MediaFolderTree、ImportedFolderMarkerPolicy；依赖同包 GroupedRowContainer、FolderNodeRow、LimitedAccessBanner；依赖 ui.components（EmptyState、AppPrimaryButton、SectionHeader）、ui.theme
[OUTPUT]: 导出内部可组合函数 FolderSearchResults（搜索结果列表与无结果空态）与 FolderSearchContextRow（祖先上下文行）
[POS]: ui/importflow 的搜索态结果渲染层。按 FolderTreeSearchPolicy.visibleRows 的扁平行渲染并保留缩进，命中行复用 FolderNodeRow 并可整体禁用；搜索结果计数与无结果空态挂 polite liveRegion，无结果空态提供主按钮清除搜索；空态与计数文案取自字符串资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.FolderTreeSearchRow
import com.liyifan.oneframe.domain.ImportFolderTreeNode
import com.liyifan.oneframe.domain.ImportedFolderMarkerPolicy
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.AppLayout

private const val MAX_SEARCH_INDENT_DEPTH = 6

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun FolderSearchResults(
    rows: List<FolderTreeSearchRow>,
    selectedPaths: Set<String>,
    importedSourcePaths: Set<String> = emptySet(),
    limitedAccess: Boolean,
    onOpenSettings: () -> Unit,
    onEnterDirectory: (String) -> Unit,
    onToggleSelection: (String) -> Unit,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (rows.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .semantics { liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center,
        ) {
            EmptyState(
                icon = AppIcons.Search,
                title = stringResource(R.string.import_search_no_results_title),
                description = stringResource(R.string.import_search_no_results_description),
                action = {
                    AppPrimaryButton(
                        text = stringResource(R.string.import_clear_search),
                        onClick = onClearSearch,
                    )
                },
            )
        }
        return
    }
    val matchedCount = remember(rows) { rows.count { it.matched } }
    LazyColumn(
        modifier = modifier.focusRestorer(),
        contentPadding = PaddingValues(
            start = AppLayout.groupedInset,
            end = AppLayout.groupedInset,
            top = AppSpacing.screenTop,
            bottom = AppLayout.screenBottom,
        ),
    ) {
        if (limitedAccess) {
            item(key = "search-limited-banner") {
                LimitedAccessBanner(
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.padding(horizontal = AppLayout.rowContentInset),
                )
            }
        }
        item(key = "search-header") {
            SectionHeader(
                title = stringResource(R.string.import_search_results_title),
                meta = stringResource(R.string.import_search_results_meta_format, matchedCount),
                modifier = Modifier
                    .padding(start = Spacing.s8, end = Spacing.s8, top = AppSpacing.screenTop)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        itemsIndexed(
            items = rows,
            key = { _, row -> "search:" + row.node.path },
        ) { index, row ->
            val indent = Spacing.s12 * minOf(row.depth, MAX_SEARCH_INDENT_DEPTH)
            Box(modifier = Modifier.padding(start = indent)) {
                GroupedRowContainer(
                    isFirst = index == 0,
                    isLast = index == rows.lastIndex,
                ) {
                    if (row.matched) {
                        FolderNodeRow(
                            node = row.node,
                            selected = row.node.path in selectedPaths,
                            coveredByAncestor = MediaFolderTree.isCoveredBySelectedAncestor(
                                row.node.path,
                                selectedPaths,
                            ),
                            onEnter = { onEnterDirectory(row.node.path) },
                            onToggleSelection = { onToggleSelection(row.node.path) },
                            importedStatus = ImportedFolderMarkerPolicy.importedStatus(
                                row.node.path,
                                importedSourcePaths,
                            ),
                            enabled = enabled,
                        )
                    } else {
                        FolderSearchContextRow(node = row.node)
                    }
                }
            }
        }
    }
}

@Composable
internal fun FolderSearchContextRow(node: ImportFolderTreeNode) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.FolderOpen,
            contentDescription = null,
            tint = appColors.textTertiary,
            modifier = Modifier.size(AppIconSize.s18),
        )
        Spacer(Modifier.width(Spacing.s8))
        Text(
            text = node.name,
            style = MaterialTheme.typography.bodyMedium,
            color = appColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
