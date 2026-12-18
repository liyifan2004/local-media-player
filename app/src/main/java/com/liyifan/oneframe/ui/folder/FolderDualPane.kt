/*
[INPUT]: 依赖 Compose foundation（background、focusGroup、selectableGroup、LazyColumn/items、rememberLazyListState、PaddingValues 与布局）、Material3（Icon/Text/MaterialTheme）、ui.res.stringResource/pluralStringResource 与 R.string/R.plurals 的 folder_* 资源、ui.platform.LocalLayoutDirection、ui.semantics/Role（经 SubfolderListRow）与 DrawScope.scale；依赖同包 FolderUiState、FolderUiActions、SubfolderListRow、FolderGridContent、FolderListContent 与 ui.components（AppClickableSurface、BreadcrumbBar、SectionHeader）、ui.theme（AppComponentTokens、AppIconSize、AppIcons、AppSpacing、Spacing、appColors）、domain.Breadcrumb 与 data.MediaItemEntity
[OUTPUT]: 导出 internal FolderDualPane（展开宽度列表-详情双窗格容器，左栏 FolderSubfolderPane 复用 SubfolderListRow 与面包屑/返回上级，右栏复用 FolderGridContent/FolderListContent 渲染详情媒体集合）与 internal FolderSubfolderPane；文件内私有 FolderBackToParentRow 与双窗格左栏宽度常量
[POS]: ui/folder 的展开宽度列表-详情双窗格布局层，仅由 FolderScreen 在 shouldUseFolderDualPane(widthClass) 为真时挂载。左栏为当前目录子文件夹单选列表（BreadcrumbBar + 返回上级行 + SubfolderListRow selectable/Role.Tab 48dp 触达与共享焦点环，focusGroup 与 selectableGroup 提供可聚焦区与列表选中语义），点击只经 onSelectSubfolder 更新详情选中而不导航；右栏经 FolderUiState.copy(subfolders = emptyList(), items = visibleItems) 复用现有网格/列表媒体渲染与全部操作回调，接收筛选 header，首项不因选中变化抢焦点；两栏 focusGroup 配合既有方向键焦点遍历可在大屏 TV/键盘下到达，不引入第二套焦点方案。不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.Breadcrumb
import com.liyifan.oneframe.ui.components.AppClickableSurface
import com.liyifan.oneframe.ui.components.BreadcrumbBar
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

private val FolderDualPaneListWidth = Spacing.s176 + Spacing.s104

@Composable
internal fun FolderDualPane(
    uiState: FolderUiState,
    visibleItems: List<MediaItemEntity>,
    crumbs: List<Breadcrumb>,
    detailHeader: (@Composable () -> Unit)?,
    actions: FolderUiActions,
    scrollKey: String,
    initialScroll: List<Int>?,
    onSaveScroll: (String, Int, Int) -> Unit,
    innerPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val detailState = remember(uiState, visibleItems) {
        uiState.copy(
            subfolders = emptyList(),
            items = visibleItems,
        )
    }
    Row(modifier = modifier) {
        FolderSubfolderPane(
            uiState = uiState,
            crumbs = crumbs,
            onNavigate = actions.onOpenDirectory,
            onNavigateUp = actions.onNavigateUp,
            onSelectSubfolder = actions.onSelectDetailSubfolder,
            innerPadding = innerPadding,
            modifier = Modifier
                .width(FolderDualPaneListWidth)
                .fillMaxHeight(),
        )
        Box(
            modifier = Modifier
                .width(AppComponentTokens.ProgressSeparatorWidth)
                .fillMaxHeight()
                .background(appColors.borderSubtle),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .focusGroup(),
        ) {
            if (uiState.gridMode) {
                FolderGridContent(
                    uiState = detailState,
                    onOpenDirectory = actions.onOpenDirectory,
                    onItemClick = actions.onItemClick,
                    onToggleFavorite = actions.onToggleFavorite,
                    onEditMediaTags = actions.onEditMediaTags,
                    onRequestRenameItem = actions.onRequestRenameItem,
                    onHideItem = actions.onHideItem,
                    onRequestRemoveItem = actions.onRequestRemoveItem,
                    onToggleSelection = actions.onToggleSelection,
                    onClearFilters = actions.onClearFilters,
                    onClearSearch = actions.onClearSearch,
                    initialScroll = initialScroll,
                    onSaveScroll = onSaveScroll,
                    modifier = Modifier.fillMaxSize(),
                    scrollKey = scrollKey,
                    innerPadding = innerPadding,
                    header = detailHeader,
                )
            } else {
                FolderListContent(
                    uiState = detailState,
                    onOpenDirectory = actions.onOpenDirectory,
                    onItemClick = actions.onItemClick,
                    onToggleFavorite = actions.onToggleFavorite,
                    onEditMediaTags = actions.onEditMediaTags,
                    onRequestRenameItem = actions.onRequestRenameItem,
                    onHideItem = actions.onHideItem,
                    onRequestRemoveItem = actions.onRequestRemoveItem,
                    onToggleSelection = actions.onToggleSelection,
                    onClearFilters = actions.onClearFilters,
                    onClearSearch = actions.onClearSearch,
                    initialScroll = initialScroll,
                    onSaveScroll = onSaveScroll,
                    modifier = Modifier.fillMaxSize(),
                    scrollKey = scrollKey,
                    innerPadding = innerPadding,
                    header = detailHeader,
                )
            }
        }
    }
}

@Composable
internal fun FolderSubfolderPane(
    uiState: FolderUiState,
    crumbs: List<Breadcrumb>,
    onNavigate: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onSelectSubfolder: (String) -> Unit,
    innerPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val layoutDirection = LocalLayoutDirection.current
    val safeStart = innerPadding.calculateStartPadding(layoutDirection)
    LazyColumn(
        state = listState,
        modifier = modifier
            .focusGroup()
            .selectableGroup(),
        contentPadding = PaddingValues(
            start = safeStart + AppSpacing.screenHorizontal,
            end = Spacing.s12,
            top = AppSpacing.screenTop + innerPadding.calculateTopPadding(),
            bottom = AppSpacing.screenBottom + innerPadding.calculateBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        item(key = "dual-breadcrumbs", contentType = "breadcrumbs") {
            BreadcrumbBar(
                crumbs = crumbs,
                onNavigate = onNavigate,
                modifier = Modifier.padding(bottom = Spacing.s4),
            )
        }
        if (uiState.currentPath.isNotEmpty()) {
            item(key = "dual-back-parent", contentType = "back") {
                FolderBackToParentRow(onClick = onNavigateUp)
            }
        }
        if (uiState.subfolders.isNotEmpty()) {
            item(key = "dual-subfolder-header", contentType = "section-header") {
                SectionHeader(
                    title = stringResource(R.string.folder_section_folders),
                    meta = pluralStringResource(
                        R.plurals.folder_count_format,
                        uiState.subfolders.size,
                        uiState.subfolders.size,
                    ),
                    modifier = Modifier.padding(top = Spacing.s4),
                )
            }
            items(
                items = uiState.subfolders,
                key = { "dual-dir-${it.path}" },
                contentType = { "folder" },
            ) { subfolder ->
                SubfolderListRow(
                    subfolder = subfolder,
                    enabled = !uiState.selectionMode,
                    selected = subfolder.path == uiState.detailSubfolderPath,
                    onClick = { onSelectSubfolder(subfolder.path) },
                )
            }
        }
    }
}

@Composable
private fun FolderBackToParentRow(onClick: () -> Unit) {
    val label = stringResource(R.string.folder_back_to_parent)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    AppClickableSurface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        onClickLabel = label,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppComponentTokens.TouchTarget)
                .padding(horizontal = Spacing.s8, vertical = Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.ArrowBack,
                contentDescription = null,
                tint = appColors.textSecondary,
                modifier = Modifier
                    .size(AppIconSize.s22)
                    .scale(scaleX = if (isRtl) -1f else 1f, scaleY = 1f),
            )
            Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
