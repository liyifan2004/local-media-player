/*
[INPUT]: 依赖 Compose foundation（ExperimentalLayoutApi、combinedClickable、border、interaction.MutableInteractionSource、Arrangement、FlowRow、布局）、Material3（Text、MaterialTheme）、runtime（mutableStateOf/remember）、semantics（Role/selected）、ui.res.stringResource 与 R.string.folder_* 资源、ui.components（AppMediaCard、MediaTagChips、WatchStatusBadge、interactivePointerIcon、rememberTelevisionDevice、rememberTelevisionOrKeyboardInput）与 ui.components.tv（TvMediaCard、shouldUseTvComponents）、ui.theme（AppSpacing/Spacing/appColors/AppComponentTokens/rememberAppFocusIndicationForShape/tvFocusScale）、data.MediaItemEntity 与 progressFraction、domain.TagSummary；依赖同包 FolderMediaActionsMenu、SelectionMarker、MediaMoreActionsButton、FavoriteToggleButton、MediaMetaText
[OUTPUT]: 导出 internal MediaGridTile（目录媒体网格卡，经共享 AppMediaCard 渲染缩略图、时长角标、续播进度条、高亮标题与相对路径/元信息槽；TV 设备经 ui.components.tv.TvMediaCard 承载同一内容与底部操作行）
[POS]: ui/folder 的媒体网格卡视觉层。整卡 combinedClickable 声明 Role.Button 并经独立 MutableInteractionSource 与 rememberAppFocusIndicationForShape(shapes.medium) 接入共享焦点环，外层经 tvFocusScale 在 TV/键盘输入下按实际焦点态放大 1.05×（触屏保持 1.0）并经 interactivePointerIcon 显示桌面手型指针，TV 设备经 shouldUseTvComponents(rememberTelevisionDevice()) 分流到 ui/components/tv/TvMediaCard（保留点击/长按标签、选中语义与收藏/更多操作行），手机/平板保持 combinedClickable + AppMediaCard 路径；仅 TV/键盘输入（rememberTelevisionOrKeyboardInput）且非多选态在底部显示收藏星标按钮（FavoriteToggleButton 随 isFavorite 切换实心/描边，位置不随收藏状态改变）与可见 48dp 更多操作按钮，相邻按钮间距 AppSpacing.controlGap 8dp，与列表行尾操作顺序一致（星标在左、更多在右），触屏不显示底部操作行，长按与按钮菜单经共享 FolderMediaActionsMenu 统一 AppDropdownMenuItem 并在关闭后归还实际触发节点，重命名回调、编辑标签回调与移除确认回调透出实际挂载的 requester 供弹层关闭归还，隐藏动作经 onHide 直接触发；外层不做圆角裁切，缩略图经 AppMediaCard 按 shapes.medium 16dp 圆角裁切且常态无边框，仅选中态叠加 accent 边框与选中标记；缩略图、时长角标、续播进度条、高亮标题与相对路径/元信息槽委托共享 AppMediaCard 渲染，观看状态徽标或选中标记经缩略图左上叠加槽挂载，标题下方以单个 FlowRow 短信息块把类型元信息与非多选态标签芯片就近成组展示，TV/键盘非多选态底部预留 48dp 操作行高度；不持有业务状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.progressFraction
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.AppMediaCard
import com.liyifan.oneframe.ui.components.MediaTagChips
import com.liyifan.oneframe.ui.components.WatchStatusBadge
import com.liyifan.oneframe.ui.components.interactivePointerIcon
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.tv.TvMediaCard
import com.liyifan.oneframe.ui.components.tv.shouldUseTvComponents
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tvFocusScale

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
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
    onEditTags: ((FocusRequester) -> Unit)? = null,
    onRequestRename: ((FocusRequester) -> Unit)? = null,
    onHide: (() -> Unit)? = null,
    onRequestRemove: ((FocusRequester) -> Unit)? = null,
) {
    val keyboardOrTvInput = rememberTelevisionOrKeyboardInput()
    val progress = item.progressFraction()
    val shape = MaterialTheme.shapes.medium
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
    val useTvComponents = shouldUseTvComponents(rememberTelevisionDevice())
    Box(modifier = Modifier.fillMaxWidth()) {
        if (useTvComponents) {
            TvMediaCard(
                title = item.title,
                uri = item.uri,
                mediaType = item.mediaType,
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                cardModifier = Modifier.focusRequester(rowMenuTriggerRequester),
                onLongClick = {
                    if (isSelectionMode) {
                        onLongClick()
                    } else {
                        menuOpenedFromButton = false
                        menuExpanded = true
                    }
                },
                onClickLabel = clickLabel,
                onLongClickLabel = longClickLabel,
                selected = if (isSelectionMode) isSelected else null,
                durationMs = item.durationMs,
                progressFraction = progress,
                highlightQuery = highlightQuery,
                thumbnailOverlay = {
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
                },
                subtitle = if (searchSubpath.isNotBlank()) {
                    {
                        Text(
                            text = searchSubpath,
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    null
                },
                meta = {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
                    ) {
                        MediaMetaText(item = item)
                        if (!isSelectionMode) {
                            MediaTagChips(tags = tags, onEditTags = null)
                        }
                    }
                },
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(focusScale)
                    .interactivePointerIcon()
                    .then(
                        if (isSelected) {
                            Modifier.border(AppComponentTokens.SelectionBorderWidth, appColors.accent, shape)
                        } else {
                            Modifier
                        },
                    )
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
                    .semantics { if (isSelectionMode) selected = isSelected },
            ) {
                AppMediaCard(
                    title = item.title,
                    uri = item.uri,
                    mediaType = item.mediaType,
                    durationMs = item.durationMs,
                    progressFraction = progress,
                    highlightQuery = highlightQuery,
                    thumbnailAspectRatio = 16f / 10f,
                    shape = shape,
                    thumbnailShape = shape,
                    titleStyle = MaterialTheme.typography.titleMedium,
                    thumbnailOverlay = {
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
                    },
                    subtitle = if (searchSubpath.isNotBlank()) {
                        {
                            Text(
                                text = searchSubpath,
                                style = MaterialTheme.typography.bodySmall,
                                color = appColors.textTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        null
                    },
                    meta = {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                            verticalArrangement = Arrangement.spacedBy(Spacing.s4),
                        ) {
                            MediaMetaText(item = item)
                            if (!isSelectionMode) {
                                MediaTagChips(tags = tags, onEditTags = null)
                            }
                        }
                    },
                )
                if (!isSelectionMode && keyboardOrTvInput) {
                    Spacer(Modifier.height(AppComponentTokens.TouchTarget))
                }
            }
        }
        if (!isSelectionMode && keyboardOrTvInput) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = Spacing.s4),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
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
