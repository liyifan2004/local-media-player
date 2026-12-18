/*
[INPUT]: 依赖 Compose foundation（combinedClickable、border、clip、布局）、Material3（Text）、runtime（mutableStateOf/remember）、semantics（Role/selected）、ui.res.stringResource 与 R.string.folder_* 资源、ui.components（DurationBadge、HighlightedText、MediaTagChips、MediaThumbnail、PlaybackProgressBar、WatchStatusBadge）、ui.theme（AppSpacing/Spacing/appColors/MediaOverlayTokens/AppComponentTokens）、data.MediaItemEntity、domain.TagSummary；依赖同包 FolderMediaActionsMenu、SelectionMarker、MediaMoreActionsButton、FavoriteToggleButton、MediaMetaText
[OUTPUT]: 导出 internal MediaGridTile（目录媒体网格卡）
[POS]: ui/folder 的媒体网格卡视觉层。整卡 combinedClickable 声明 Role.Button，非多选态提供可见 48dp 更多操作按钮与长按快捷菜单，菜单经共享 FolderMediaActionsMenu 统一 AppDropdownMenuItem 并在关闭后归还实际触发节点，重命名回调与移除确认回调透出实际挂载的 requester 供弹窗关闭归还，隐藏动作经 onHide 直接触发；选中态叠加边框与选中标记；缩略图无描边、时长角标、续播进度条、类型元信息、标签芯片仅展示与搜索高亮两行标题；不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.HighlightedText
import com.liyifan.oneframe.ui.components.MediaTagChips
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.components.WatchStatusBadge
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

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
    onHide: (() -> Unit)? = null,
    onRequestRemove: ((FocusRequester) -> Unit)? = null,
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
