/*
[INPUT]: 依赖 Compose Material3、图标、foundation、lifecycle-runtime-compose；依赖同包 HomeViewModel、HomeUiState；依赖 ui.components（AppTopBar、AppPrimaryButton、SectionHeader、EmptyState、MediaThumbnail、DurationBadge、PlaybackProgressBar、DelayedLoadingIndicator）、ui.formatDuration、ui.theme、data.MediaItemEntity、domain（ScreenLayoutPolicy、HomeLibraryPolicy、HomeSection）
[OUTPUT]: 导出 HomeRoute 与 HomeScreen 可组合函数
[POS]: ui/home 的首页。统一顶栏（搜索、设置与导入图标入口，带发丝分隔线）+ 主视觉继续观看卡片（缩略图背景、中性黑色遮罩、进度条、继续/下一个）+ 最近播放横向轨道（标题右侧「查看全部」与清空文本按钮、清空确认弹窗）+ 我的收藏横向轨道（标题计数、目录与类型元信息）+ 按宽度自适应列数的文件夹封面拼图卡片（surface + borderSubtle 描边、更多菜单移除）；区块顺序与空态由 HomeLibraryPolicy 决定，空态引导导入，移除前确认。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.HomeLibraryPolicy
import com.liyifan.oneframe.domain.HomeSection
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.DurationBadge
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import kotlin.math.roundToInt

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    importResultMessage: String?,
    onImportResultMessageShown: () -> Unit,
    onImportClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSearchClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onFolderClick: (Long) -> Unit,
    onPlayItem: (Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDelete by remember { mutableStateOf<FolderSummary?>(null) }
    var showClearRecentDialog by remember { mutableStateOf(false) }

    LaunchedEffect(importResultMessage) {
        if (importResultMessage != null) {
            snackbarHostState.showSnackbar(importResultMessage)
            onImportResultMessageShown()
        }
    }

    HomeScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onImportClick = onImportClick,
        onSettingsClick = onSettingsClick,
        onSearchClick = onSearchClick,
        onHistoryClick = onHistoryClick,
        onFolderClick = onFolderClick,
        onPlayItem = onPlayItem,
        onDeleteFolderRequest = { pendingDelete = it },
        onClearRecentRequest = { showClearRecentDialog = true },
    )

    if (showClearRecentDialog) {
        AlertDialog(
            onDismissRequest = { showClearRecentDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = "清空最近播放记录？",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = "进度仍会保留，只清除最近播放列表。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearRecentlyPlayed()
                        showClearRecentDialog = false
                    },
                ) {
                    Text("清空", color = appColors.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearRecentDialog = false }) {
                    Text("取消", color = appColors.textSecondary)
                }
            },
        )
    }

    pendingDelete?.let { summary ->
        val mediaCount = summary.videoCount + summary.audioCount
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = "移除导入的文件夹",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = "将从媒体库移除「${summary.folder.name}」及其中的 $mediaCount 个媒体条目与播放进度。原文件不会被删除。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteFolder(summary.folder.id)
                        pendingDelete = null
                    },
                ) {
                    Text("移除", color = appColors.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("取消", color = appColors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun HomeScreen(
    uiState: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onImportClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSearchClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onFolderClick: (Long) -> Unit,
    onPlayItem: (Long) -> Unit,
    onDeleteFolderRequest: (FolderSummary) -> Unit,
    onClearRecentRequest: () -> Unit,
) {
    Scaffold(
        containerColor = appColors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = "媒体库",
                actions = {
                    IconButton(
                        onClick = onSearchClick,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "搜索媒体",
                            tint = appColors.textSecondary,
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "设置",
                            tint = appColors.textSecondary,
                        )
                    }
                    IconButton(onClick = onImportClick) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "导入文件夹",
                            tint = appColors.accent,
                        )
                    }
                },
            )
        },
    ) { padding ->
        when (val state = uiState) {
            HomeUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    DelayedLoadingIndicator()
                }
            }

            is HomeUiState.Ready -> {
                val sections = HomeLibraryPolicy.visibleSections(
                    hasContinueCard = state.continueCard != null,
                    recentlyPlayedCount = state.recentlyPlayed.size,
                    favoriteCount = state.favorites.size,
                    folderCount = state.folders.size,
                )
                if (sections.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyHome(onImportClick = onImportClick)
                    }
                } else {
                    val configuration = LocalConfiguration.current
                    val homeColumns = ScreenLayoutPolicy.gridColumns(
                        configuration.screenWidthDp.toFloat(),
                        180f,
                    )
                    val folderNames = remember(state.folders) {
                        state.folders.associate { it.folder.id to it.folder.name }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(homeColumns),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentPadding = PaddingValues(
                            start = AppSpacing.screenHorizontal,
                            end = AppSpacing.screenHorizontal,
                            top = AppSpacing.screenTop,
                            bottom = AppSpacing.screenBottom,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                    ) {
                        sections.forEach { section ->
                            when (section) {
                                HomeSection.CONTINUE_HERO -> {
                                    state.continueCard?.let { card ->
                                        item(
                                            key = "continue-hero",
                                            span = { GridItemSpan(maxLineSpan) },
                                        ) {
                                            ContinueHeroCard(card = card, onPlayItem = onPlayItem)
                                        }
                                    }
                                }

                                HomeSection.RECENTLY_PLAYED -> {
                                    item(
                                        key = "recent-rail",
                                        span = { GridItemSpan(maxLineSpan) },
                                    ) {
                                        RecentRail(
                                            items = state.recentlyPlayed,
                                            onPlayItem = onPlayItem,
                                            onHistoryClick = onHistoryClick,
                                            onClearRequest = onClearRecentRequest,
                                        )
                                    }
                                }

                                HomeSection.FAVORITES -> {
                                    item(
                                        key = "favorites-rail",
                                        span = { GridItemSpan(maxLineSpan) },
                                    ) {
                                        FavoritesRail(
                                            items = state.favorites,
                                            folderNames = folderNames,
                                            onPlayItem = onPlayItem,
                                        )
                                    }
                                }

                                HomeSection.FOLDERS -> {
                                    val singleFolder = state.folders.size == 1
                                    item(
                                        key = "folders-header",
                                        span = { GridItemSpan(maxLineSpan) },
                                    ) {
                                        SectionHeader(
                                            title = "已导入文件夹",
                                            meta = "${state.folders.size} 个文件夹 · ${state.totalMediaCount} 个媒体文件",
                                            modifier = Modifier.padding(top = Spacing.s8),
                                        )
                                    }
                                    items(
                                        items = state.folders,
                                        key = { it.folder.id },
                                        span = {
                                            GridItemSpan(
                                                if (singleFolder) maxLineSpan else 1,
                                            )
                                        },
                                    ) { summary ->
                                        FolderTile(
                                            summary = summary,
                                            wide = singleFolder,
                                            onClick = { onFolderClick(summary.folder.id) },
                                            onDeleteRequest = { onDeleteFolderRequest(summary) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueHeroCard(
    card: ContinueCardState,
    onPlayItem: (Long) -> Unit,
) {
    val primary = card.primaryItem
    val lastPlayed = card.lastPlayedItem
    val progress = if (lastPlayed.durationMs > 0L) {
        (lastPlayed.positionMs.toFloat() / lastPlayed.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remainingMs = (lastPlayed.durationMs - lastPlayed.positionMs).coerceAtLeast(0L)
    val shape = MaterialTheme.shapes.large
    val configuration = LocalConfiguration.current
    val isLandscape = ScreenLayoutPolicy.isLandscape(
        configuration.screenWidthDp.toFloat(),
        configuration.screenHeightDp.toFloat(),
    )
    val primaryLabel = if (card.isResume) "继续播放" else "播放下一个"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isLandscape) 176.dp else 216.dp)
            .clip(shape)
            .clickable(onClickLabel = primaryLabel) { onPlayItem(primary.id) },
    ) {
        MediaThumbnail(
            uri = primary.uri,
            mediaType = primary.mediaType,
            modifier = Modifier.matchParentSize(),
            shape = shape,
            iconSize = 48.dp,
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 0.52f),
                            0.3f to Color.Black.copy(alpha = 0.16f),
                            0.58f to Color.Black.copy(alpha = 0.36f),
                            1f to Color.Black.copy(alpha = 0.9f),
                        ),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Spacing.s16),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(appColors.accent),
                )
                Spacer(Modifier.width(AppSpacing.inlineGap))
                Text(
                    text = if (card.isResume) "继续观看" else "接下来观看",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
                Spacer(Modifier.weight(1f))
                if (card.isResume) {
                    Text(
                        text = "已看 ${(progress * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            }
            Column {
                Text(
                    text = primary.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AppSpacing.tightGap))
                if (card.isResume) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "已看 ${formatDuration(lastPlayed.positionMs)} / ${formatDuration(lastPlayed.durationMs)}",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = Color.White.copy(alpha = 0.86f),
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "还剩 ${formatDuration(remainingMs)}",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = Color.White.copy(alpha = 0.86f),
                        )
                    }
                    Spacer(Modifier.height(AppSpacing.inlineGap))
                    PlaybackProgressBar(progress = progress.coerceAtLeast(0.02f))
                } else {
                    Text(
                        text = "上次「${lastPlayed.title}」已看完，接着看同目录的下一个",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                ) {
                    AppPrimaryButton(
                        text = primaryLabel,
                        onClick = { onPlayItem(primary.id) },
                        leadingIcon = Icons.Rounded.PlayArrow,
                    )
                    card.nextItem?.let { next ->
                        Surface(
                            onClick = { onPlayItem(next.id) },
                            shape = MaterialTheme.shapes.small,
                            color = Color.Black.copy(alpha = 0.45f),
                            contentColor = Color.White,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.s16),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(Spacing.s4))
                                Text(
                                    text = "下一个",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentRail(
    items: List<MediaItemEntity>,
    onPlayItem: (Long) -> Unit,
    onHistoryClick: () -> Unit,
    onClearRequest: () -> Unit,
) {
    Column {
        SectionHeader(
            title = "最近播放",
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                ) {
                    TextButton(
                        onClick = onHistoryClick,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = "查看全部",
                            style = MaterialTheme.typography.labelLarge,
                            color = appColors.textSecondary,
                        )
                    }
                    if (items.isNotEmpty()) {
                        TextButton(
                            onClick = onClearRequest,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "清空",
                                style = MaterialTheme.typography.labelLarge,
                                color = appColors.textSecondary,
                            )
                        }
                    }
                }
            },
        )
        Spacer(Modifier.height(Spacing.s4))
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalBleed(AppSpacing.screenHorizontal),
            contentPadding = PaddingValues(horizontal = AppSpacing.screenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        ) {
            items(count = items.size, key = { index -> items[index].id }) { index ->
                val item = items[index]
                RecentCard(item = item, onClick = { onPlayItem(item.id) })
            }
        }
    }
}

@Composable
private fun FavoritesRail(
    items: List<MediaItemEntity>,
    folderNames: Map<Long, String>,
    onPlayItem: (Long) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeader(
                title = "我的收藏",
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${items.size} 个",
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.height(Spacing.s4))
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalBleed(AppSpacing.screenHorizontal),
            contentPadding = PaddingValues(horizontal = AppSpacing.screenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        ) {
            items(count = items.size, key = { index -> items[index].id }) { index ->
                val item = items[index]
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
private fun FavoriteCard(
    item: MediaItemEntity,
    folderName: String,
    onClick: () -> Unit,
) {
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val metaLabel = HomeLibraryPolicy.favoriteMetaLabel(
        folderName = folderName,
        parentPath = item.parentPath,
        mediaType = item.mediaType,
    )
    Column(
        modifier = Modifier
            .width(168.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = "播放", onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.small),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = MaterialTheme.shapes.small,
                iconSize = 24.dp,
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
                    trackColor = Color.Black.copy(alpha = 0.4f),
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall.tabular(),
            color = appColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = metaLabel,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = appColors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RecentCard(
    item: MediaItemEntity,
    onClick: () -> Unit,
) {
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Column(
        modifier = Modifier
            .width(168.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.small),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = MaterialTheme.shapes.small,
                iconSize = 24.dp,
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
                    trackColor = Color.Black.copy(alpha = 0.4f),
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = if (item.positionMs > 0L) {
                "已看到 ${formatDuration(item.positionMs)}"
            } else {
                "已看完"
            },
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = appColors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FolderTile(
    summary: FolderSummary,
    wide: Boolean,
    onClick: () -> Unit,
    onDeleteRequest: () -> Unit,
) {
    val footerText = buildList {
        if (summary.videoCount > 0) add("视频 ${summary.videoCount}")
        if (summary.audioCount > 0) add("音频 ${summary.audioCount}")
        if (summary.subfolderCount > 0) add("文件夹 ${summary.subfolderCount}")
    }.joinToString(" · ")
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (wide) 2.2f else 1.5f),
            ) {
                if (summary.coverItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(appColors.surfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = appColors.accent,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                } else {
                    FolderCoverMosaic(items = summary.coverItems)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(Spacing.s4),
                ) {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.52f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "文件夹操作",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = appColors.surfaceElevated,
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "从媒体库移除",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = appColors.error,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = appColors.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteRequest()
                            },
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(
                    start = Spacing.s12,
                    end = Spacing.s12,
                    top = Spacing.s12,
                    bottom = Spacing.s12,
                ),
            ) {
                Text(
                    text = summary.folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = appColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = when {
                        summary.folder.sourcePath.isEmpty() -> "内部存储根目录"
                        summary.folder.sourcePath == summary.folder.name -> "内部存储"
                        else -> summary.folder.sourcePath
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AppSpacing.inlineGap))
                Text(
                    text = footerText,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FolderCoverMosaic(items: List<MediaItemEntity>) {
    val rows = items.take(4).chunked(2)
    Column(modifier = Modifier.fillMaxSize()) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                rowItems.forEach { item ->
                    MediaThumbnail(
                        uri = item.uri,
                        mediaType = item.mediaType,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = RectangleShape,
                        iconSize = 24.dp,
                    )
                }
                repeat(2 - rowItems.size) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(appColors.surfaceElevated),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHome(onImportClick: () -> Unit) {
    EmptyState(
        icon = Icons.Rounded.FolderOpen,
        title = "还没有导入媒体",
        description = "选择本机的视频或音频文件夹，保留原有层级，按你的方式浏览和播放。",
        action = {
            AppPrimaryButton(
                text = "导入文件夹",
                onClick = onImportClick,
                leadingIcon = Icons.Rounded.Add,
            )
        },
    )
}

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
