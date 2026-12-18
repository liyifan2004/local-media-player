/*
[INPUT]: 依赖 Compose foundation（combinedClickable/clickable/border/background/形状、heightIn、interaction.MutableInteractionSource）、Material3（Icon/Text）、图标（FolderOpen/ChevronRight）、LocalLayoutDirection 判断 RTL、semantics（Role/selected）、ui.res.stringResource/pluralStringResource 与 R.string/plurals 的 folder_* 资源；依赖 ui.platform.LocalDensity、ui.components（AppClickableSurface、DurationBadge、HighlightedText、MediaRowStackPolicy、MediaTagChips、MediaThumbnail、PlaybackProgressBar、WatchStatusBadge、interactivePointerIcon）、ui.theme（含 tabular、rememberAppFocusIndicationForShape 与 tvFocusScale）、data.MediaItemEntity、domain（FolderDirectoryNode、MediaType、MediaSortField、FolderListMetaPolicy、ImportSelectionPreviewPolicy、MediaWatchStatusPolicy）、同包 FolderMediaActionsMenu/SelectionMarker/MediaMoreActionsButton/FavoriteToggleButton
[OUTPUT]: 导出内部 SubfolderGridTile、SubfolderListRow、MediaListRow（含可选 sortField 与 stackActions 参数）、shouldStackFolderMediaRowActions（委托 MediaRowStackPolicy）；文件内私有 MediaListRowBody、subfolderMetaText、folderListMetaText、mediaMetaText；导出 internal MediaMetaText（可选 sortMetaText）
[POS]: ui/folder 的条目视觉层（网格媒体卡在 FolderMediaGridTile.kt，操作菜单与按钮原子在 FolderMediaItemMenu.kt）。子文件夹网格卡无描边、surface 底色与 shapes.large 16dp 圆角，图标置于 surfaceElevated 圆角瓦片，标题 titleMedium 按两行行高预留最小高度并支持 enabled 禁用（多选态不可点击/聚焦，禁用时仅切换 textTertiary 文本色而不叠加手写透明度），计数文本大字号（字体倍率 ≥1.3）经 shouldWrapSubfolderMetaText 允许两行并按 bodySmall 两行行高预留 minHeight 保持同行等高，列表行带 Role.Button 与打开文件夹 onClickLabel，主点击目标经独立 MutableInteractionSource 与 rememberAppFocusIndicationForShape(shapes.medium) 接入共享焦点环；媒体列表行 combinedClickable 声明 Role.Button 并同样经共享焦点环绘制聚焦态，非多选态的操作行固定显示收藏星标按钮（FavoriteToggleButton 随 isFavorite 切换实心/描边，位于整行 combinedClickable 之外的同级节点，可访问名称带媒体标题）与 48dp 更多操作按钮，相邻操作间距 AppSpacing.controlGap 8dp，二者位置不随收藏状态改变，行主体尾部固定预留两个 48dp 操作位；长按与按钮菜单经共享 FolderMediaActionsMenu 统一 AppDropdownMenuItem 并在关闭后把焦点归还触发节点，重命名回调、编辑标签回调与移除确认回调透出实际挂载的触发 requester 供弹层关闭归还，隐藏动作经 onHide 直接触发；列表「添加于」经 formatFolderAddedDate 渲染与历史页一致的本地化日期；列表行与缩略图统一 shapes.small 圆角（与共享 MediaListRow/搜索/收藏/历史一致，网格卡保持 shapes.large），列表行承载无描边缩略图、时长角标、续播进度条（复用 MediaOverlayTokens.ProgressTrack）、类型元信息（时长只保留角标、进度文字仅由 WatchStatusBadge 承担）、标签芯片仅作展示不嵌套可点击节点，标题经 HighlightedText 高亮并允许两行；类型与仅非名称排序时经 folderListMetaText 生成的排序依据合入 MediaMetaText 单个单行等宽文本（folder_list_meta_combined_format 连接，不可拆分换行），该文本与观看状态徽标、标签芯片共用同一个 FlowRow 短信息块，FlowRow 只负责徽标与标签换行，名称排序不重复显示相对路径；列表行紧凑标志由列表容器经 shouldStackFolderMediaRowActions（委托 MediaRowStackPolicy，低于 308dp 或字体倍率 ≥1.3）计算传入，行内不逐行使用 BoxWithConstraints；递归搜索命中子目录媒体时在标题下展示其相对目录路径。子文件夹列表行与媒体列表行外层经 tvFocusScale 在 TV/键盘输入下按实际焦点态放大 1.05×（触屏保持 1.0）并经 interactivePointerIcon 显示桌面手型指针；SubfolderListRow 的 ChevronRight 在 RTL 下用 scaleX 水平镜像。仅负责展示与手势回调，不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FolderDirectoryNode
import com.liyifan.oneframe.domain.FolderListMetaPolicy
import com.liyifan.oneframe.domain.ImportSelectionPreviewPolicy
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.MediaWatchStatusPolicy
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.AppClickableSurface
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.HighlightedText
import com.liyifan.oneframe.ui.components.MediaRowStackPolicy
import com.liyifan.oneframe.ui.components.MediaTagChips
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.components.WatchStatusBadge
import com.liyifan.oneframe.ui.components.interactivePointerIcon
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppList
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.theme.tvFocusScale

@Composable
internal fun SubfolderGridTile(
    subfolder: FolderDirectoryNode,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val titleLineHeight = with(LocalDensity.current) {
        MaterialTheme.typography.titleMedium.lineHeight.toDp()
    }
    val titleMinHeight = titleLineHeight + titleLineHeight
    val fontScale = LocalDensity.current.fontScale
    val wrapMetaText = shouldWrapSubfolderMetaText(fontScale)
    val metaLineHeight = with(LocalDensity.current) {
        MaterialTheme.typography.bodySmall.lineHeight.toDp()
    }
    val metaMinHeight = if (wrapMetaText) metaLineHeight + metaLineHeight else Spacing.none
    AppClickableSurface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        color = appColors.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.s12)) {
            Box(
                modifier = Modifier
                    .size(AppIconSize.s40)
                    .clip(MaterialTheme.shapes.small)
                    .background(appColors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.FolderOpen,
                    contentDescription = null,
                    tint = if (enabled) appColors.textSecondary else appColors.textTertiary,
                    modifier = Modifier.size(AppIconSize.s22),
                )
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Text(
                text = subfolder.name,
                style = MaterialTheme.typography.titleMedium,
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
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = appColors.textTertiary,
                maxLines = if (wrapMetaText) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (wrapMetaText) {
                    Modifier.heightIn(min = metaMinHeight)
                } else {
                    Modifier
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
    val shape = MaterialTheme.shapes.medium
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = shape,
        drawPressOverlay = true,
    )
    val focusScale = Modifier.tvFocusScale(interactionSource)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(focusScale)
            .interactivePointerIcon()
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = focusIndication,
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
    onEditTags: ((FocusRequester) -> Unit)? = null,
    onRequestRename: ((FocusRequester) -> Unit)? = null,
    onHide: (() -> Unit)? = null,
    onRequestRemove: ((FocusRequester) -> Unit)? = null,
    stackActions: Boolean = false,
) {
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val sortMetaText = folderListMetaText(
        sortField = sortField,
        sizeBytes = item.sizeBytes,
        addedAtMs = item.addedAt,
        positionMs = item.positionMs,
        durationMs = item.durationMs,
        lastPlayedAt = item.lastPlayedAt,
    )
    val shape = MaterialTheme.shapes.small
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = shape,
        drawPressOverlay = true,
    )
    val focusScale = Modifier.tvFocusScale(interactionSource)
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
        .then(focusScale)
        .interactivePointerIcon()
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
            interactionSource = interactionSource,
            indication = focusIndication,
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
                            AppSpacing.controlGap,
                            Alignment.End,
                        ),
                    ) {
                        FavoriteToggleButton(
                            title = item.title,
                            isFavorite = item.isFavorite,
                            onClick = onToggleFavorite,
                        )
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
                        sortMetaText = sortMetaText,
                        tags = tags,
                    )
                    if (!isSelectionMode) {
                        Spacer(
                            Modifier.width(
                                AppComponentTokens.TouchTarget + AppComponentTokens.TouchTarget,
                            ),
                        )
                    }
                }
                if (!isSelectionMode) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FavoriteToggleButton(
                            title = item.title,
                            isFavorite = item.isFavorite,
                            onClick = onToggleFavorite,
                        )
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
        val renameMenuItemClick: (() -> Unit)? = if (onRequestRename != null) {
            { onRequestRename(menuReturnRequester) }
        } else {
            null
        }
        FolderMediaActionsMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            item = item,
            returnFocusRequester = menuReturnRequester,
            onRename = renameMenuItemClick,
            onEditTags = onEditTags,
            onToggleFavorite = onToggleFavorite,
            onEnterSelection = onLongClick,
            onHide = onHide,
            onRequestRemove = onRequestRemove,
        )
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
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            verticalArrangement = Arrangement.spacedBy(Spacing.s4),
        ) {
            MediaMetaText(item = item, sortMetaText = sortMetaText)
            WatchStatusBadge(
                positionMs = item.positionMs,
                durationMs = item.durationMs,
                lastPlayedAt = item.lastPlayedAt,
            )
            if (!isSelectionMode) {
                MediaTagChips(tags = tags, onEditTags = null)
            }
        }
    }
}

/** 行宽不足或大字号时把行尾操作移至正文下方；委托共享 MediaRowStackPolicy，由列表容器统一计算后传入。 */
internal fun shouldStackFolderMediaRowActions(availableWidthDp: Float, fontScale: Float): Boolean =
    MediaRowStackPolicy.shouldStackActions(availableWidthDp, fontScale)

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
internal fun MediaMetaText(
    item: MediaItemEntity,
    sortMetaText: String = "",
) {
    val baseMetaText = mediaMetaText(item)
    val combinedText = if (sortMetaText.isNotBlank() && sortMetaText != baseMetaText) {
        stringResource(R.string.folder_list_meta_combined_format, baseMetaText, sortMetaText)
    } else {
        baseMetaText
    }
    Text(
        text = combinedText,
        style = MaterialTheme.typography.bodySmall.tabular(),
        color = appColors.textTertiary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
