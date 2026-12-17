/*
[INPUT]: 依赖 Compose foundation（clickable/layout）、Material3（Icon/MaterialTheme/Text）、图标（Star/StarBorder）、ui.res.stringResource 与 R.string 搜索结果资源、同包 SearchResultItem、data.MediaItemEntity、domain（MediaType、MediaSearchPolicy）、ui.components（DurationBadge/HighlightedText/MediaThumbnail/PlaybackProgressBar）、ui.theme（MediaOverlayTokens.ProgressTrack、appColors/AppSpacing/Spacing/tabular/AppIconSize）；焦点控件复用 ui.components 的 AppFocusIconButton
[OUTPUT]: 导出内部 SearchResultList 搜索结果列表、shouldStackSearchRowActions 纯规则；文件内私有 SearchResultRow（已收藏标题旁显示星标）
[POS]: ui/search 的搜索结果列表渲染层。SearchResultList 接收当前查询词、bottomInset 进入 contentPadding 使列表可滚到系统栏后并传给 SearchResultRow，标题、文件名提示与位置标签经只改颜色的 ColorHighlightedText 高亮命中片段且不覆盖小字号字重；根目录按结构化 isRootLocation 映射字符串资源而非比较本地化文案；仅文件名命中且与标题不同时在标题下高亮展示文件名；行内保留缩略图、时长角标、续播进度条与类型元信息（总时长只保留角标，进度文字仅由观看状态徽标承担），已收藏条目标题旁显示与历史页一致的 Star 星标与「已收藏」描述，主体行点击声明 Role.Button，尾部单一 48dp 更多操作菜单（AppDropdownMenuItem）收纳收藏与隐藏，标题与位置允许两行；行宽低于约 308dp 或字体倍率 ≥1.3 时操作按钮移至正文下方保证文字列可读（紧凑标志由 SearchResultList 容器经 shouldStackSearchRowActions 计算传入，行内不再 BoxWithConstraints），观看状态与标签芯片使用 FlowRow 换行，不持有业务状态；无障碍标签与元信息文案取自字符串资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.search
import androidx.compose.ui.unit.Dp

import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.liyifan.oneframe.ui.components.AppDropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.MediaTagChips
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.components.WatchStatusBadge
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.theme.AppList
import com.liyifan.oneframe.ui.theme.AppComponentTokens

/** 行宽不足或大字号时把行尾操作按钮移至正文下方；由列表容器计算一次，避免每行子组合。 */
internal fun shouldStackSearchRowActions(availableWidthDp: Float, fontScale: Float): Boolean =
    availableWidthDp < CompactRowWidthThreshold.value || fontScale >= LargeFontScaleThreshold

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun SearchResultList(
    items: List<SearchResultItem>,
    query: String,
    onPlayItem: (Long) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onHideItem: (MediaItemEntity) -> Unit,
    bottomInset: Dp = Spacing.none,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val availableWidthDp = (
            maxWidth.value - AppSpacing.screenHorizontal.value * 2f
            ).coerceAtLeast(0f)
        val stackActions = shouldStackSearchRowActions(
            availableWidthDp = availableWidthDp,
            fontScale = LocalDensity.current.fontScale,
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .focusRestorer(),
            contentPadding = PaddingValues(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                top = Spacing.s4,
                bottom = AppSpacing.screenBottom + bottomInset,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.s4),
        ) {
            items(
                items = items,
                key = { it.item.id },
                contentType = { "search-result" },
            ) { result ->
                SearchResultRow(
                    result = result,
                    query = query,
                    onClick = { onPlayItem(result.item.id) },
                    onToggleFavorite = { onToggleFavorite(result.item) },
                    onHide = { onHideItem(result.item) },
                    stackActions = stackActions,
                )
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    result: SearchResultItem,
    query: String,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onHide: () -> Unit,
    stackActions: Boolean,
) {
    val item = result.item
    var menuExpanded by remember { mutableStateOf(false) }
    val menuTriggerRequester = remember { FocusRequester() }
    val actionsLabel = stringResource(R.string.search_row_actions_format, item.title)
    val favoriteLabel = stringResource(
        if (item.isFavorite) {
            R.string.search_favorite_remove
        } else {
            R.string.search_favorite_add
        },
    )
    val hideLabel = stringResource(R.string.search_hide_media)
    val actionsMenu: @Composable () -> Unit = {
        Box {
            AppFocusIconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier
                    .size(AppComponentTokens.IconButtonSize)
                    .focusRequester(menuTriggerRequester),
            ) {
                Icon(
                    imageVector = AppIcons.MoreVert,
                    contentDescription = actionsLabel,
                    tint = appColors.textTertiary,
                    modifier = Modifier.size(AppIconSize.s24),
                )
            }
            AppDropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                returnFocusRequester = menuTriggerRequester,
            ) {
                AppDropdownMenuItem(
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                    text = {
                        Text(
                            text = favoriteLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textPrimary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (item.isFavorite) AppIcons.Star else AppIcons.StarBorder,
                            contentDescription = null,
                            tint = if (item.isFavorite) appColors.accent else appColors.textSecondary,
                            modifier = Modifier.size(AppIconSize.s20),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleFavorite()
                    },
                )
                AppDropdownMenuItem(
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                    text = {
                        Text(
                            text = hideLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textPrimary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.VisibilityOff,
                            contentDescription = null,
                            tint = appColors.textSecondary,
                            modifier = Modifier.size(AppIconSize.s20),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onHide()
                    },
                )
            }
        }
    }
    Box(modifier = Modifier.fillMaxWidth()) {
        if (stackActions) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SearchResultRowMain(
                    result = result,
                    query = query,
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    actionsMenu()
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchResultRowMain(
                    result = result,
                    query = query,
                    onClick = onClick,
                    modifier = Modifier.weight(1f),
                )
                actionsMenu()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchResultRowMain(
    result: SearchResultItem,
    query: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = result.item
    val durationMs = item.durationMs
    val hasProgress = item.positionMs > 0L && durationMs > 0L
    val progress = if (durationMs > 0L) {
        (item.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val typeLabel = if (item.mediaType == MediaType.VIDEO) {
        stringResource(R.string.search_filter_video)
    } else {
        stringResource(R.string.search_filter_audio)
    }
    val metaText = stringResource(R.string.search_result_meta_type, typeLabel)
    val locationText = if (result.isRootLocation) {
        stringResource(R.string.search_location_root)
    } else {
        result.locationLabel
    }
    val showFileNameHint = remember(item.title, item.fileName, query) {
        item.fileName.isNotBlank() &&
            item.fileName != item.title &&
            MediaSearchPolicy.matchRanges(item.title, query).isEmpty() &&
            MediaSearchPolicy.matchRanges(item.fileName, query).isNotEmpty()
    }
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(
                onClickLabel = stringResource(R.string.search_play_action),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(
                horizontal = AppList.rowPaddingHorizontal,
                vertical = AppList.rowPaddingVertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
            )
            if (durationMs > 0L) {
                DurationBadge(
                    durationMs = durationMs,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s4),
                )
            }
            if (hasProgress) {
                PlaybackProgressBar(
                    progress = progress,
                    trackColor = MediaOverlayTokens.ProgressTrack,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorHighlightedText(
                    text = item.title,
                    query = query,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    highlightColor = appColors.accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (item.isFavorite) {
                    Spacer(Modifier.width(Spacing.s4))
                    Icon(
                        imageVector = AppIcons.Star,
                        contentDescription = stringResource(R.string.search_favorite_indicator),
                        tint = appColors.accent,
                        modifier = Modifier.size(AppIconSize.s16),
                    )
                }
            }
            if (showFileNameHint) {
                Spacer(Modifier.height(Spacing.s4))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.search_result_filename_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textTertiary,
                    )
                    Spacer(Modifier.width(Spacing.s4))
                    ColorHighlightedText(
                        text = item.fileName,
                        query = query,
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textSecondary,
                        highlightColor = appColors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(Spacing.s4))
            ColorHighlightedText(
                text = locationText,
                query = query,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                highlightColor = appColors.accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = metaText,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = if (hasProgress) appColors.textSecondary else appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
            ) {
                WatchStatusBadge(
                    positionMs = item.positionMs,
                    durationMs = durationMs,
                    lastPlayedAt = item.lastPlayedAt,
                )
                MediaTagChips(tags = result.tags, onEditTags = null)
            }
        }
    }
}

/** 仅用颜色高亮命中片段，不改变小字号字重，避免 12sp 文本因 SemiBold 产生中文粘连。 */
@Composable
private fun ColorHighlightedText(
    text: String,
    query: String,
    style: TextStyle,
    color: Color,
    highlightColor: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val ranges = remember(text, query) { MediaSearchPolicy.matchRanges(text, query) }
    val semanticsModifier = modifier.semantics { this.text = AnnotatedString(text) }
    if (ranges.isEmpty()) {
        Text(
            text = text,
            modifier = semanticsModifier,
            color = color,
            maxLines = maxLines,
            overflow = overflow,
            style = style,
        )
        return
    }
    val highlightedText = remember(text, ranges, highlightColor) {
        buildAnnotatedString {
            var cursor = 0
            for (range in ranges) {
                if (range.start > cursor) append(text.substring(cursor, range.start))
                withStyle(SpanStyle(color = highlightColor)) {
                    append(text.substring(range.start, range.end))
                }
                cursor = range.end
            }
            if (cursor < text.length) append(text.substring(cursor))
        }
    }
    Text(
        text = highlightedText,
        modifier = semanticsModifier,
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        style = style,
    )
}

/** 行宽低于约 308dp 或大字号时，尾部操作按钮移至正文下方，保证 360dp 普通字号单行展示。 */
private val CompactRowWidthThreshold: Dp = Spacing.s176 + Spacing.s128 + Spacing.s4
private const val LargeFontScaleThreshold = 1.3f
