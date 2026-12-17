/*
[INPUT]: 依赖 Compose foundation（combinedClickable/clickable/border/background/形状、heightIn）、Material3（Icon/Text）、图标（FolderOpen/ChevronRight/Star/StarBorder/Check）、LocalLayoutDirection 判断 RTL、semantics（Role/selected）、ui.res.stringResource 与 R.string 的 folder_* 资源；依赖 ui.platform.LocalDensity、ui.components（AppDropdownMenu、MediaThumbnail、DurationBadge、PlaybackProgressBar、HighlightedText、AppFocusIconButton、AppClickableSurface）、ui.theme（含 tabular）、data.MediaItemEntity、domain（FolderDirectoryNode、MediaType、MediaSortField、FolderListMetaPolicy、ImportSelectionPreviewPolicy）
[OUTPUT]: 导出内部 SubfolderGridTile、MediaGridTile、SubfolderListRow、MediaListRow（含可选 sortField 与 stackActions 参数）、shouldStackFolderMediaRowActions 纯规则；文件内私有 SelectionMarker、FavoriteToggleButton、MediaMetaText、mediaMetaText、folderListMetaText
[POS]: ui/folder 的条目视觉层。子文件夹网格卡标题按 titleSmall 两行行高预留最小高度并支持 enabled 禁用（多选态不可点击/聚焦，禁用时仅切换 textTertiary 文本色而不叠加手写透明度），列表行带 Role.Button 与打开文件夹 onClickLabel，媒体卡/列表行 combinedClickable 声明 Role.Button；非多选态提供可见 48dp 更多操作按钮且保留长按快捷方式，菜单统一 AppDropdownMenuItem 并在关闭后把焦点归还触发节点，重命名回调透出实际挂载的触发 requester 供弹窗关闭归还；列表「添加于」经 formatFolderAddedDate 渲染与历史页一致的本地化日期；媒体网格卡与列表行承载无描边缩略图、时长角标、续播进度条（复用 MediaOverlayTokens.ProgressTrack）、类型元信息（时长只保留角标、进度文字仅由 WatchStatusBadge 承担）、仅在已收藏时显示收藏星标（网格卡底部操作行与更多按钮作为整卡 combinedClickable 的同级叠加节点，避免遮挡左上角观看状态徽标与嵌套点击热区）、长按打开操作菜单（重命名标题/编辑标签/收藏切换/进入多选，非多选态）与选中视觉，标题经 HighlightedText 高亮并允许两行；标签芯片仅作展示不嵌套可点击节点，收藏星标按钮在已收藏时移出整卡 combinedClickable 作为同级叠加控件，避免嵌套点击热区，其可访问名称带媒体标题；列表行在行宽低于约 308dp 或字体倍率 ≥1.3 时把尾部操作移至正文下方（标志由列表容器经 shouldStackFolderMediaRowActions 计算传入，行内不再 BoxWithConstraints；RowScope 共享 MediaListRowBody），观看状态徽标与标签芯片使用 FlowRow 自动换行避免标签被挤没；列表行仅在非名称排序时经 folderListMetaText 追加排序依据小字，名称排序不重复显示相对路径；观看状态徽标与进度元信息按 MediaWatchStatusPolicy 与 lastPlayedAt 判定；递归搜索命中子目录媒体时在标题下展示其相对目录路径。SubfolderListRow 的 ChevronRight 在 RTL 下用 scaleX 水平镜像。仅负责展示与手势回调，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.ui.components.AppClickableSurface
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import com.liyifan.oneframe.ui.components.AppDropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FolderDirectoryNode
import com.liyifan.oneframe.domain.FolderListMetaPolicy
import com.liyifan.oneframe.domain.ImportSelectionPreviewPolicy
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaWatchStatusPolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.MediaTagChips
import com.liyifan.oneframe.ui.components.WatchStatusBadge
import com.liyifan.oneframe.ui.components.HighlightedText
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.theme.AppList
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.AppComponentTokens

@Composable
internal fun SubfolderGridTile(
    subfolder: FolderDirectoryNode,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val titleLineHeight = with(LocalDensity.current) {
        MaterialTheme.typography.titleSmall.lineHeight.toDp()
    }
    val titleMinHeight = titleLineHeight + titleLineHeight
    AppClickableSurface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(AppComponentTokens.CardBorderWidth, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.s12)) {
            Icon(
                imageVector = AppIcons.FolderOpen,
                contentDescription = null,
                tint = if (enabled) appColors.textSecondary else appColors.textTertiary,
                modifier = Modifier.size(AppIconSize.s28),
            )
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Text(
                text = subfolder.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) appColors.textPrimary else appColors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = titleMinHeight),
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = subfolderMetaText(
                    mediaCountText = pluralStringResource(
                        R.plurals.folder_subfolder_grid_media_count_format,
                        subfolder.mediaCount,
                        subfolder.mediaCount,
                    ),
                    subfolderCount = subfolder.subfolderCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MediaGridTile(
    item: MediaItemEntity,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    highlightQuery: String = "",
    searchSubpath: String = "",
    tags: List<TagSummary> = emptyList(),
    onEditTags: (() -> Unit)? = null,
    onRequestRename: ((FocusRequester) -> Unit)? = null,
) {
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val shape = MaterialTheme.shapes.small
    val clickLabel = stringResource(
        if (isSelectionMode) R.string.folder_action_select else R.string.folder_action_play,
    )
    val longClickLabel = stringResource(
        if (!isSelectionMode) R.string.folder_more_actions else R.string.folder_action_select,
    )
    var menuExpanded by remember { mutableStateOf(false) }
    var menuOpenedFromButton by remember { mutableStateOf(false) }
    val rowMenuTriggerRequester = remember { FocusRequester() }
    val moreButtonRequester = remember { FocusRequester() }
    Box(modifier = Modifier.fillMaxWidth()) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (isSelected) {
                    Modifier.border(AppComponentTokens.SelectionBorderWidth, appColors.accent, shape)
                } else {
                    Modifier
                },
            )
            .focusRequester(rowMenuTriggerRequester)
            .combinedClickable(
                onClickLabel = clickLabel,
                onLongClickLabel = longClickLabel,
                role = Role.Button,
                onLongClick = {
                    if (isSelectionMode) {
                        onLongClick()
                    } else {
                        menuOpenedFromButton = false
                        menuExpanded = true
                    }
                },
                onClick = onClick,
            )
            .semantics { if (isSelectionMode) selected = isSelected },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(shape),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = shape,
                showBorder = false,
            )
            if (isSelectionMode) {
                SelectionMarker(
                    isSelected = isSelected,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Spacing.s4),
                )
            } else {
                WatchStatusBadge(
                    positionMs = item.positionMs,
                    durationMs = item.durationMs,
                    lastPlayedAt = item.lastPlayedAt,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Spacing.s4),
                )
            }
            if (item.durationMs > 0L) {
                DurationBadge(
                    durationMs = item.durationMs,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s8),
                )
            }
            if (item.positionMs > 0L && item.durationMs > 0L) {
                PlaybackProgressBar(
                    progress = progress,
                    trackColor = MediaOverlayTokens.ProgressTrack,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        HighlightedText(
            text = item.title,
            query = highlightQuery,
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            highlightColor = appColors.accent,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (searchSubpath.isNotBlank()) {
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = searchSubpath,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(Spacing.s4))
        MediaMetaText(item = item)
        if (!isSelectionMode) {
            Spacer(Modifier.height(Spacing.s4))
            MediaTagChips(tags = tags, onEditTags = null)
            Spacer(Modifier.height(AppComponentTokens.TouchTarget))
        }
    }
    if (!isSelectionMode) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (item.isFavorite) {
                FavoriteToggleButton(
                    title = item.title,
                    isFavorite = item.isFavorite,
                    onClick = onToggleFavorite,
                )
            }
            MediaMoreActionsButton(
                title = item.title,
                onClick = {
                    menuOpenedFromButton = true
                    menuExpanded = true
                },
                focusRequester = moreButtonRequester,
            )
        }
    }
    val menuReturnRequester = if (menuOpenedFromButton) {
        moreButtonRequester
    } else {
        rowMenuTriggerRequester
    }
    AppDropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { menuExpanded = false },
        returnFocusRequester = menuReturnRequester,
    ) {
        if (onRequestRename != null) {
            AppDropdownMenuItem(
                text = { Text(stringResource(R.string.folder_rename_title_content_description)) },
                onClick = {
                    menuExpanded = false
                    onRequestRename(menuReturnRequester)
                },
            )
        }
        if (onEditTags != null) {
            AppDropdownMenuItem(
                text = { Text(stringResource(R.string.folder_tags_content_description)) },
                onClick = {
                    menuExpanded = false
                    onEditTags()
                },
            )
        }
        AppDropdownMenuItem(
            text = {
                Text(
                    stringResource(
                        if (item.isFavorite) R.string.folder_favorite_remove else R.string.folder_favorite_add,
                    ),
                )
            },
            onClick = {
                menuExpanded = false
                onToggleFavorite()
            },
        )
        AppDropdownMenuItem(
            text = { Text(stringResource(R.string.folder_action_enter_selection)) },
            onClick = {
                menuExpanded = false
                onLongClick()
            },
        )
    }
    }
}

@Composable
internal fun SubfolderListRow(
    subfolder: FolderDirectoryNode,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(
                enabled = enabled,
                onClickLabel = stringResource(R.string.folder_action_open_folder),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = Spacing.s8, vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.FolderOpen,
            contentDescription = null,
            tint = if (enabled) appColors.textSecondary else appColors.textTertiary,
            modifier = Modifier.size(AppIconSize.s22),
        )
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = subfolder.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) appColors.textPrimary else appColors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = subfolderMetaText(
                    mediaCountText = pluralStringResource(
                        R.plurals.folder_subfolder_list_media_count_format,
                        subfolder.mediaCount,
                        subfolder.mediaCount,
                    ),
                    subfolderCount = subfolder.subfolderCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = appColors.textTertiary,
            modifier = Modifier
                .size(AppIconSize.s20)
                .scale(scaleX = if (isRtl) -1f else 1f, scaleY = 1f),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun MediaListRow(
    item: MediaItemEntity,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    highlightQuery: String = "",
    searchSubpath: String = "",
    sortField: MediaSortField = MediaSortField.NAME,
    tags: List<TagSummary> = emptyList(),
    onEditTags: (() -> Unit)? = null,
    onRequestRename: ((FocusRequester) -> Unit)? = null,
    stackActions: Boolean = false,
) {
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val baseMetaText = mediaMetaText(item)
    val sortMetaText = folderListMetaText(
        sortField = sortField,
        sizeBytes = item.sizeBytes,
        addedAtMs = item.addedAt,
        positionMs = item.positionMs,
        durationMs = item.durationMs,
        lastPlayedAt = item.lastPlayedAt,
    )
    val shape = MaterialTheme.shapes.small
    val clickLabel = stringResource(
        if (isSelectionMode) R.string.folder_action_select else R.string.folder_action_play,
    )
    val longClickLabel = stringResource(
        if (!isSelectionMode) R.string.folder_more_actions else R.string.folder_action_select,
    )
    var menuExpanded by remember { mutableStateOf(false) }
    var menuOpenedFromButton by remember { mutableStateOf(false) }
    val rowMenuTriggerRequester = remember { FocusRequester() }
    val moreButtonRequester = remember { FocusRequester() }
    val surfaceModifier = Modifier
        .fillMaxWidth()
        .clip(shape)
        .background(if (isSelected) appColors.accentContainer else Color.Transparent, shape)
        .then(
            if (isSelected) {
                Modifier.border(AppComponentTokens.SelectionBorderWidthCompact, appColors.accent, shape)
            } else {
                Modifier
            },
        )
    val interactionModifier = Modifier
        .focusRequester(rowMenuTriggerRequester)
        .combinedClickable(
            onClickLabel = clickLabel,
            onLongClickLabel = longClickLabel,
            role = Role.Button,
            onLongClick = {
                if (isSelectionMode) {
                    onLongClick()
                } else {
                    menuOpenedFromButton = false
                    menuExpanded = true
                }
            },
            onClick = onClick,
        )
        .semantics { if (isSelectionMode) selected = isSelected }
    val rowPadding = Modifier.padding(
        horizontal = AppList.rowPaddingHorizontal,
        vertical = AppList.rowPaddingVertical,
    )
    Box(modifier = Modifier.fillMaxWidth()) {
        if (stackActions) {
            Column(modifier = surfaceModifier) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(interactionModifier)
                        .then(rowPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MediaListRowBody(
                        item = item,
                        isSelectionMode = isSelectionMode,
                        isSelected = isSelected,
                        progress = progress,
                        highlightQuery = highlightQuery,
                        searchSubpath = searchSubpath,
                        baseMetaText = baseMetaText,
                        sortMetaText = sortMetaText,
                        tags = tags,
                    )
                }
                if (!isSelectionMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = AppList.rowPaddingHorizontal,
                                end = AppList.rowPaddingHorizontal,
                                bottom = Spacing.s4,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(
                            Spacing.s4,
                            Alignment.End,
                        ),
                    ) {
                        if (item.isFavorite) {
                            FavoriteToggleButton(
                                title = item.title,
                                isFavorite = item.isFavorite,
                                onClick = onToggleFavorite,
                            )
                        }
                        MediaMoreActionsButton(
                            title = item.title,
                            onClick = {
                                menuOpenedFromButton = true
                                menuExpanded = true
                            },
                            focusRequester = moreButtonRequester,
                        )
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = surfaceModifier
                        .then(interactionModifier)
                        .then(rowPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MediaListRowBody(
                        item = item,
                        isSelectionMode = isSelectionMode,
                        isSelected = isSelected,
                        progress = progress,
                        highlightQuery = highlightQuery,
                        searchSubpath = searchSubpath,
                        baseMetaText = baseMetaText,
                        sortMetaText = sortMetaText,
                        tags = tags,
                    )
                    if (!isSelectionMode) {
                        Spacer(
                            Modifier.width(
                                if (item.isFavorite) {
                                    AppComponentTokens.TouchTarget + AppComponentTokens.TouchTarget
                                } else {
                                    AppComponentTokens.TouchTarget
                                },
                            ),
                        )
                    }
                }
                if (!isSelectionMode) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.isFavorite) {
                            FavoriteToggleButton(
                                title = item.title,
                                isFavorite = item.isFavorite,
                                onClick = onToggleFavorite,
                            )
                        }
                        MediaMoreActionsButton(
                            title = item.title,
                            onClick = {
                                menuOpenedFromButton = true
                                menuExpanded = true
                            },
                            focusRequester = moreButtonRequester,
                        )
                    }
                }
            }
        }
        val menuReturnRequester = if (menuOpenedFromButton) {
            moreButtonRequester
        } else {
            rowMenuTriggerRequester
        }
        AppDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            returnFocusRequester = menuReturnRequester,
        ) {
            if (onRequestRename != null) {
                AppDropdownMenuItem(
                    text = { Text(stringResource(R.string.folder_rename_title_content_description)) },
                    onClick = {
                        menuExpanded = false
                        onRequestRename(menuReturnRequester)
                    },
                )
            }
            if (onEditTags != null) {
                AppDropdownMenuItem(
                    text = { Text(stringResource(R.string.folder_tags_content_description)) },
                    onClick = {
                        menuExpanded = false
                        onEditTags()
                    },
                )
            }
            AppDropdownMenuItem(
                text = {
                    Text(
                        stringResource(
                            if (item.isFavorite) R.string.folder_favorite_remove else R.string.folder_favorite_add,
                        ),
                    )
                },
                onClick = {
                    menuExpanded = false
                    onToggleFavorite()
                },
            )
            AppDropdownMenuItem(
                text = { Text(stringResource(R.string.folder_action_enter_selection)) },
                onClick = {
                    menuExpanded = false
                    onLongClick()
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RowScope.MediaListRowBody(
    item: MediaItemEntity,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    progress: Float,
    highlightQuery: String,
    searchSubpath: String,
    baseMetaText: String,
    sortMetaText: String,
    tags: List<TagSummary>,
) {
    if (isSelectionMode) {
        SelectionMarker(
            isSelected = isSelected,
            modifier = Modifier.padding(end = Spacing.s8),
        )
    }
    Box(
        modifier = Modifier
            .width(AppList.mediaThumbWidth)
            .height(AppList.mediaThumbHeight)
            .clip(MaterialTheme.shapes.small),
    ) {
        MediaThumbnail(
            uri = item.uri,
            mediaType = item.mediaType,
            modifier = Modifier.matchParentSize(),
            shape = MaterialTheme.shapes.small,
            iconSize = AppIconSize.s24,
            showBorder = false,
        )
        if (item.durationMs > 0L) {
            DurationBadge(
                durationMs = item.durationMs,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(Spacing.s4),
            )
        }
        if (item.positionMs > 0L && item.durationMs > 0L) {
            PlaybackProgressBar(
                progress = progress,
                trackColor = MediaOverlayTokens.ProgressTrack,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
    Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
    Column(modifier = Modifier.weight(1f)) {
        HighlightedText(
            text = item.title,
            query = highlightQuery,
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            highlightColor = appColors.accent,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (searchSubpath.isNotBlank()) {
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = searchSubpath,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(Spacing.s4))
        MediaMetaText(item = item)
        Spacer(Modifier.height(Spacing.s4))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            verticalArrangement = Arrangement.spacedBy(Spacing.s4),
        ) {
            WatchStatusBadge(
                positionMs = item.positionMs,
                durationMs = item.durationMs,
                lastPlayedAt = item.lastPlayedAt,
            )
            if (!isSelectionMode) {
                MediaTagChips(tags = tags, onEditTags = null)
            }
        }
        if (sortMetaText.isNotBlank() && sortMetaText != baseMetaText) {
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = sortMetaText,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val CompactRowWidthThreshold: Dp = Spacing.s176 + Spacing.s128 + Spacing.s4
private const val LargeFontScaleThreshold = 1.3f

/** 行宽不足或大字号时把行尾操作移至正文下方；由列表容器统一计算后传入，避免每行子组合。 */
internal fun shouldStackFolderMediaRowActions(availableWidthDp: Float, fontScale: Float): Boolean =
    availableWidthDp < CompactRowWidthThreshold.value || fontScale >= LargeFontScaleThreshold

@Composable
private fun SelectionMarker(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(AppComponentTokens.CheckboxSize)
            .clip(CircleShape)
            .background(
                if (isSelected) appColors.accent else appColors.surface.copy(alpha = 0.9f),
            )
            .border(
                width = AppComponentTokens.CheckboxBorderWidth,
                color = if (isSelected) appColors.accent else appColors.textSecondary,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                tint = appColors.onAccent,
                modifier = Modifier.size(AppIconSize.s16),
            )
        }
    }
}

@Composable
private fun MediaMoreActionsButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val description = stringResource(R.string.folder_more_actions_title_format, title)
    AppFocusIconButton(
        onClick = onClick,
        modifier = if (focusRequester != null) {
            modifier.focusRequester(focusRequester)
        } else {
            modifier
        },
    ) {
        Icon(
            imageVector = AppIcons.MoreVert,
            contentDescription = description,
            tint = appColors.textSecondary,
        )
    }
}

@Composable
private fun FavoriteToggleButton(
    title: String,
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val favoriteDescription = stringResource(
        if (isFavorite) {
            R.string.folder_favorite_remove_title_format
        } else {
            R.string.folder_favorite_add_title_format
        },
        title,
    )
    AppFocusIconButton(
        onClick = onClick,
        modifier = modifier.semantics { selected = isFavorite },
    ) {
        Icon(
            imageVector = if (isFavorite) AppIcons.Star else AppIcons.StarBorder,
            contentDescription = favoriteDescription,
            tint = if (isFavorite) appColors.accent else appColors.textTertiary,
        )
    }
}

@Composable
private fun subfolderMetaText(
    mediaCountText: String,
    subfolderCount: Int,
): String = if (subfolderCount > 0) {
    mediaCountText + pluralStringResource(
        R.plurals.folder_subfolder_children_suffix,
        subfolderCount,
        subfolderCount,
    )
} else {
    mediaCountText
}

@Composable
private fun folderListMetaText(
    sortField: MediaSortField,
    sizeBytes: Long,
    addedAtMs: Long,
    positionMs: Long,
    durationMs: Long,
    lastPlayedAt: Long?,
): String = when (sortField) {
    MediaSortField.NAME -> ""

    MediaSortField.ADDED_AT -> if (addedAtMs <= 0L) {
        stringResource(R.string.folder_list_meta_added_unknown)
    } else {
        val fullDateFormat = stringResource(R.string.folder_list_meta_full_date_format)
        val unknownDate = stringResource(R.string.folder_list_meta_added_unknown)
        stringResource(
            R.string.folder_list_meta_added_format,
            formatFolderAddedDate(
                epochMs = addedAtMs,
                fullDateFormat = fullDateFormat,
                unknownText = unknownDate,
            ),
        )
    }

    MediaSortField.DURATION -> ""

    MediaSortField.SIZE -> stringResource(
        R.string.folder_list_meta_size_format,
        ImportSelectionPreviewPolicy.formatSelectionSize(sizeBytes),
    )

    MediaSortField.PROGRESS -> when {
        durationMs <= 0L -> ""
        MediaWatchStatusPolicy.isWatched(positionMs, durationMs, lastPlayedAt) ->
            stringResource(R.string.folder_list_meta_watched)
        positionMs <= 0L -> stringResource(R.string.folder_list_meta_unwatched)
        else -> {
            val percent = FolderListMetaPolicy.progressPercent(positionMs, durationMs, lastPlayedAt)
            if (percent == null) {
                ""
            } else {
                stringResource(R.string.folder_list_meta_progress_format, percent)
            }
        }
    }
}

@Composable
private fun mediaMetaText(item: MediaItemEntity): String = stringResource(
    if (item.mediaType == MediaType.VIDEO) {
        R.string.folder_media_type_video
    } else {
        R.string.folder_media_type_audio
    },
)

@Composable
private fun MediaMetaText(item: MediaItemEntity) {
    Text(
        text = mediaMetaText(item),
        style = MaterialTheme.typography.bodySmall,
        color = appColors.textTertiary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
