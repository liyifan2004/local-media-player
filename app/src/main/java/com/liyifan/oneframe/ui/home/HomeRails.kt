/*
[INPUT]: 依赖 Compose Material3、foundation（含 clickable 与 MutableInteractionSource）、pluralStringResource/stringResource 与 R.string/R.plurals 首页资源、ui.components（DurationBadge、MediaThumbnail、PlaybackProgressBar、SectionHeader、interactivePointerIcon）、ui.formatDuration、ui.theme（含 rememberAppFocusIndicationForShape 与 tvFocusScale）、ui.focus（FocusRequester、focusRequester、focusRestorer）、data（MediaItemEntity、progressFraction）、domain；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 internal 可组合 RecentRail、FavoriteCard、RecentCard 与 internal 可组合 FavoritesRail（带「查看全部」入口回调）；文件内私有可组合 homeFavoriteLocationLabel
[POS]: ui/home 的横向轨道层。FavoriteCard 与 RecentCard 进度比例复用 MediaItemEntity.progressFraction()；最近播放与收藏轨道标题统一复用 SectionHeader（titleMedium + heading 语义），最近播放「查看全部」与常规次级色「清空」（清空按钮在常规字号 trailing 与字号倍率 ≥1.3 堆叠两条分支均透传 clearFocusRequester，仅在非空时挂 Modifier.focusRequester 供清空确认弹窗关闭后归还焦点；危险错误色仅用于确认弹窗内确认按钮）在常规字号下作为 trailing、字号倍率 ≥1.3 时操作移至标题下方，按钮单行不压缩并保留 48dp 热区；收藏卡片在续播时展示已播放位置文本（总时长只保留时长角标，避免重复），FavoriteCard 与 RecentCard 共享 MutableInteractionSource + rememberAppFocusIndicationForShape(shapes.medium) 焦点环并保留 Role.Button 与 onClickLabel，外层经 tvFocusScale 在 TV/键盘输入下按实际焦点态放大 1.05×（触屏保持 1.0）并经 interactivePointerIcon 显示桌面手型指针，封面与卡片统一 shapes.medium 圆角且标题与封面间距 8dp；两条 LazyRow 使用 items(list) 重载、挂 focusRestorer 并区分 contentType；缩略图不叠双层描边且图标尺寸取 AppIconSize，进度轨道取 MediaOverlayTokens.ProgressTrack；全部可见文案取自字符串/复数资源；AppTextButton 内文案继承共享 labelLarge 样式不显式覆盖字号字重。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.ui.components.AppTextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.progressFraction
import com.liyifan.oneframe.domain.HomeLibraryPolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.MediaWatchStatus
import com.liyifan.oneframe.domain.MediaWatchStatusPolicy
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.interactivePointerIcon
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.theme.tvFocusScale
import com.liyifan.oneframe.ui.theme.AppComponentTokens

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun RecentRail(
    items: List<MediaItemEntity>,
    onPlayItem: (Long) -> Unit,
    onHistoryClick: () -> Unit,
    onClearRequest: () -> Unit,
    clearFocusRequester: FocusRequester? = null,
) {
    val stackHeaderActions = LocalDensity.current.fontScale >= LargeRecentHeaderFontScaleThreshold
    Column {
        if (stackHeaderActions) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(
                    title = stringResource(R.string.home_recently_played),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    RecentRailActions(
                        hasItems = items.isNotEmpty(),
                        onHistoryClick = onHistoryClick,
                        onClearRequest = onClearRequest,
                        clearFocusRequester = clearFocusRequester,
                    )
                }
            }
        } else {
            SectionHeader(
                title = stringResource(R.string.home_recently_played),
                trailing = {
                    RecentRailActions(
                        hasItems = items.isNotEmpty(),
                        onHistoryClick = onHistoryClick,
                        onClearRequest = onClearRequest,
                        clearFocusRequester = clearFocusRequester,
                    )
                },
            )
        }
        Spacer(Modifier.height(Spacing.s4))
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalBleed(AppSpacing.screenHorizontal)
                .focusRestorer(),
            contentPadding = PaddingValues(horizontal = AppSpacing.screenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        ) {
            items(
                items = items,
                key = { item -> item.id },
                contentType = { "recent-card" },
            ) { item ->
                RecentCard(item = item, onClick = { onPlayItem(item.id) })
            }
        }
    }
}

@Composable
private fun RecentRailActions(
    hasItems: Boolean,
    onHistoryClick: () -> Unit,
    onClearRequest: () -> Unit,
    clearFocusRequester: FocusRequester? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
    ) {
        AppTextButton(
            onClick = onHistoryClick,
            modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
        ) {
            Text(
                text = stringResource(R.string.home_view_all),
                color = appColors.textSecondary,
                maxLines = 1,
                softWrap = false,
            )
        }
        if (hasItems) {
            AppTextButton(
                onClick = onClearRequest,
                modifier = Modifier
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .then(
                        if (clearFocusRequester != null) {
                            Modifier.focusRequester(clearFocusRequester)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                Text(
                    text = stringResource(R.string.home_clear),
                    color = appColors.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun FavoritesRail(
    items: List<MediaItemEntity>,
    folderNames: Map<Long, String>,
    onPlayItem: (Long) -> Unit,
    onFavoritesClick: () -> Unit,
) {
    Column {
        SectionHeader(
            title = stringResource(R.string.home_favorites),
            meta = pluralStringResource(
                R.plurals.home_favorites_count_format,
                items.size,
                items.size,
            ),
            trailing = {
                AppTextButton(
                    onClick = onFavoritesClick,
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.home_view_all),
                        color = appColors.textSecondary,
                    )
                }
            },
        )
        Spacer(Modifier.height(Spacing.s4))
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalBleed(AppSpacing.screenHorizontal)
                .focusRestorer(),
            contentPadding = PaddingValues(horizontal = AppSpacing.screenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        ) {
            items(
                items = items,
                key = { item -> item.id },
                contentType = { "favorite-card" },
            ) { item ->
                FavoriteCard(
                    item = item,
                    folderName = folderNames[item.folderId].orEmpty(),
                    onClick = { onPlayItem(item.id) },
                )
            }
        }
    }
}

@Composable
internal fun FavoriteCard(
    item: MediaItemEntity,
    folderName: String,
    onClick: () -> Unit,
) {
    val progress = item.progressFraction()
    val locationLabel = homeFavoriteLocationLabel(
        folderName = folderName,
        parentPath = item.parentPath,
    )
    val typeLabel = stringResource(
        if (item.mediaType == MediaType.VIDEO) {
            R.string.home_favorite_type_video
        } else {
            R.string.home_favorite_type_audio
        },
    )
    val metaLabel = stringResource(
        R.string.home_favorite_meta_format,
        locationLabel,
        typeLabel,
    )
    val cardWidth = ScreenLayoutPolicy.recentCardWidthDp(LocalDensity.current.fontScale)
    val playLabel = stringResource(R.string.home_play_action)
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(MaterialTheme.shapes.medium)
    val focusScale = Modifier.tvFocusScale(interactionSource)
    Column(
        modifier = Modifier
            .width(cardWidth.dp)
            .then(focusScale)
            .interactivePointerIcon()
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = focusIndication,
                onClickLabel = playLabel,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.medium),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = MaterialTheme.shapes.medium,
                iconSize = com.liyifan.oneframe.ui.theme.AppIconSize.s24,
                showBorder = false,
            )
            if (item.durationMs > 0L) {
                DurationBadge(
                    durationMs = item.durationMs,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s8),
                )
            }
            if (progress > 0f) {
                PlaybackProgressBar(
                    progress = progress,
                    trackColor = MediaOverlayTokens.ProgressTrack,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Spacer(Modifier.height(Spacing.s8))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall.tabular(),
            color = appColors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = metaLabel,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = appColors.textTertiary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (progress > 0f && item.durationMs > 0L) {
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = stringResource(
                    R.string.home_recent_watched_format,
                    formatDuration(item.positionMs),
                ),
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = appColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun RecentCard(
    item: MediaItemEntity,
    onClick: () -> Unit,
) {
    val progress = item.progressFraction()
    val watchStatus = MediaWatchStatusPolicy.status(
        positionMs = item.positionMs,
        durationMs = item.durationMs,
        lastPlayedAt = item.lastPlayedAt,
    )
    val progressLabel = if (watchStatus == MediaWatchStatus.IN_PROGRESS) {
        stringResource(
            R.string.home_recent_watched_format,
            formatDuration(item.positionMs),
        )
    } else {
        stringResource(R.string.home_recent_finished)
    }
    val cardWidth = ScreenLayoutPolicy.recentCardWidthDp(LocalDensity.current.fontScale)
    val playLabel = stringResource(R.string.home_play_action)
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(MaterialTheme.shapes.medium)
    val focusScale = Modifier.tvFocusScale(interactionSource)
    Column(
        modifier = Modifier
            .width(cardWidth.dp)
            .then(focusScale)
            .interactivePointerIcon()
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = focusIndication,
                onClickLabel = playLabel,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.medium),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = MaterialTheme.shapes.medium,
                iconSize = com.liyifan.oneframe.ui.theme.AppIconSize.s24,
                showBorder = false,
            )
            if (item.durationMs > 0L) {
                DurationBadge(
                    durationMs = item.durationMs,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s8),
                )
            }
            if (progress > 0f) {
                PlaybackProgressBar(
                    progress = progress,
                    trackColor = MediaOverlayTokens.ProgressTrack,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Spacer(Modifier.height(Spacing.s8))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = progressLabel,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = appColors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun homeFavoriteLocationLabel(folderName: String, parentPath: String): String {
    val folder = folderName.trim()
    val path = parentPath.trim().trim('/', '\\')
    return if (folder.isEmpty() && path.isEmpty()) {
        stringResource(R.string.home_favorite_location_library)
    } else {
        HomeLibraryPolicy.favoriteLocationLabel(folderName, parentPath)
    }
}

private const val LargeRecentHeaderFontScaleThreshold = 1.3f

/** 让横向列表突破父级 16dp 栅格内边距，贴到屏幕边缘裁切；列表自身用 contentPadding 保持首尾对齐。 */
private fun Modifier.horizontalBleed(bleed: Dp): Modifier = layout { measurable, constraints ->
    val extra = bleed.roundToPx() * 2
    val width = constraints.maxWidth
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = width + extra,
            maxWidth = width + extra,
        ),
    )
    layout(width, placeable.height) {
        placeable.place(-extra / 2, 0)
    }
}
