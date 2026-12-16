/*
[INPUT]: 依赖 Compose Material3、图标、foundation、lifecycle-runtime-compose；依赖同包 HomeViewModel、HomeUiState；依赖 ui.components.MediaThumbnail、ui.formatDuration、data.MediaItemEntity、domain（MediaType、ScreenLayoutPolicy）
[OUTPUT]: 导出 HomeRoute 与 HomeScreen 可组合函数
[POS]: ui/home 的首页。媒体库头部与设置/导入入口 + 主视觉继续观看卡片（横屏降低高度、缩略图背景 + 中性黑色遮罩、进度、继续/下一个）+ 最近播放横向轨道 + 按宽度自适应列数的文件夹封面拼图网格；空态引导导入，移除前确认。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.home

import com.liyifan.localmediaplayer.ui.theme.AppSpacing
import com.liyifan.localmediaplayer.ui.theme.Spacing
import com.liyifan.localmediaplayer.domain.ScreenLayoutPolicy
import com.liyifan.localmediaplayer.ui.theme.appColors

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.localmediaplayer.data.MediaItemEntity
import com.liyifan.localmediaplayer.ui.components.MediaThumbnail
import com.liyifan.localmediaplayer.ui.formatDuration
import kotlin.math.roundToInt

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    importResultMessage: String?,
    onImportResultMessageShown: () -> Unit,
    onImportClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onFolderClick: (Long) -> Unit,
    onPlayItem: (Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDelete by remember { mutableStateOf<FolderSummary?>(null) }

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
        onFolderClick = onFolderClick,
        onPlayItem = onPlayItem,
        onDeleteFolderRequest = { pendingDelete = it },
    )

    pendingDelete?.let { summary ->
        val mediaCount = summary.videoCount + summary.audioCount
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = "移除导入的文件夹",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    uiState: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onImportClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onFolderClick: (Long) -> Unit,
    onPlayItem: (Long) -> Unit,
    onDeleteFolderRequest: (FolderSummary) -> Unit,
) {
    Scaffold(
        containerColor = appColors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(appColors.surfaceHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = appColors.accent,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.width(Spacing.s12))
                        Column {
                            Text(
                                text = "LOCAL LIBRARY",
                                style = MaterialTheme.typography.labelSmall,
                                color = appColors.accent,
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "媒体库",
                                style = MaterialTheme.typography.headlineSmall,
                                color = appColors.textPrimary,
                            )
                        }
                    }
                },
                actions = {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, appColors.glassBorder),
                    ) {
                        IconButton(onClick = onSettingsClick, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "设置",
                                tint = appColors.textSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.width(Spacing.s8))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, appColors.glassBorder),
                        modifier = Modifier.padding(end = Spacing.s8),
                    ) {
                        IconButton(onClick = onImportClick, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "导入文件夹",
                                tint = appColors.accent,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = appColors.background,
                    titleContentColor = appColors.textPrimary,
                ),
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
                    CircularProgressIndicator(color = appColors.accent)
                }
            }

            is HomeUiState.Ready -> {
                val configuration = LocalConfiguration.current
                val homeColumns = ScreenLayoutPolicy.gridColumns(
                    configuration.screenWidthDp.toFloat(),
                    180f,
                )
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
                    val isEmpty = state.continueCard == null &&
                        state.folders.isEmpty() &&
                        state.recentlyPlayed.isEmpty()
                    if (isEmpty) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyHome(onImportClick = onImportClick)
                        }
                    } else {
                        state.continueCard?.let { card ->
                            item(
                                key = "continue-hero",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                ContinueHeroCard(card = card, onPlayItem = onPlayItem)
                            }
                        }
                        if (state.recentlyPlayed.isNotEmpty()) {
                            item(
                                key = "recent-rail",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                RecentRail(items = state.recentlyPlayed, onPlayItem = onPlayItem)
                            }
                        }
                        if (state.folders.isNotEmpty()) {
                            val singleFolder = state.folders.size == 1
                            item(
                                key = "folders-header",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                SectionTitle(
                                    title = "已导入文件夹",
                                    subtitle = "${state.folders.size} 个文件夹 · ${state.totalMediaCount} 个媒体文件",
                                    modifier = Modifier.padding(top = Spacing.s4),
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

@Composable
private fun SectionTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(CircleShape)
                .background(appColors.accent),
        )
        Spacer(Modifier.width(Spacing.s12))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = appColors.textPrimary,
            fontWeight = FontWeight.Bold,
        )
        if (subtitle != null) {
            Spacer(Modifier.width(Spacing.s12))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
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
    val shape = RoundedCornerShape(28.dp)
    val configuration = LocalConfiguration.current
    val isLandscape = ScreenLayoutPolicy.isLandscape(
        configuration.screenWidthDp.toFloat(),
        configuration.screenHeightDp.toFloat(),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isLandscape) 184.dp else 224.dp)
            .clip(shape)
            .clickable { onPlayItem(primary.id) },
    ) {
        MediaThumbnail(
            uri = primary.uri,
            mediaType = primary.mediaType,
            modifier = Modifier.matchParentSize(),
            shape = shape,
            iconSize = 56.dp,
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.16f),
                            Color.Black.copy(alpha = 0.5f),
                            Color.Black.copy(alpha = 0.9f),
                        ),
                    ),
                ),
        )
        Box(modifier = Modifier.matchParentSize().border(1.dp, appColors.glassBorder, shape))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Spacing.s20),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = Color.Black.copy(alpha = 0.38f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, appColors.glassBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s4),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (card.isResume) appColors.accent else appColors.accentMint),
                        )
                        Spacer(Modifier.width(Spacing.s8))
                        Text(
                            text = if (card.isResume) "继续观看" else "接下来观看",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (card.isResume) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.35f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = "${(progress * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s4),
                        )
                    }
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
                Spacer(Modifier.height(Spacing.s8))
                if (card.isResume) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "已看到 ${formatDuration(lastPlayed.positionMs)} / ${formatDuration(lastPlayed.durationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "还剩 ${formatDuration(remainingMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                    }
                    Spacer(Modifier.height(Spacing.s8))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceAtLeast(0.02f))
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(appColors.accent),
                        )
                    }
                } else {
                    Text(
                        text = "上次「${lastPlayed.title}」已看完，接着看同目录的下一个",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(Spacing.s16))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
                ) {
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .clickable { onPlayItem(primary.id) }
                            .padding(horizontal = Spacing.s20),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = appColors.background,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(Spacing.s4))
                            Text(
                                text = if (card.isResume) "继续播放" else "播放下一个",
                                style = MaterialTheme.typography.labelLarge,
                                color = appColors.background,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    card.nextItem?.let { next ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = appColors.glass,
                            border = BorderStroke(1.dp, appColors.glassStrong),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onPlayItem(next.id) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(44.dp)
                                    .padding(horizontal = Spacing.s16),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(Spacing.s4))
                                Text(
                                    text = "下一个",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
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
) {
    Column {
        SectionTitle(title = "最近播放", subtitle = "${items.size} 条记录")
        Spacer(Modifier.height(Spacing.s12))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s12)) {
            items(count = items.size, key = { index -> items[index].id }) { index ->
                val item = items[index]
                RecentCard(item = item, onClick = { onPlayItem(item.id) })
            }
        }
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
            .width(176.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .clip(RoundedCornerShape(16.dp)),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = RoundedCornerShape(16.dp),
                iconSize = 24.dp,
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)),
                        ),
                    ),
            )
            Surface(
                color = Color.Black.copy(alpha = 0.62f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = Spacing.s8, bottom = Spacing.s8),
            ) {
                Text(
                    text = formatDuration(item.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = Spacing.s8, vertical = Spacing.s4),
                )
            }
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Color.White.copy(alpha = 0.25f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(4.dp)
                            .background(appColors.accent),
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.s8))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.s4))
        Text(
            text = when {
                item.positionMs > 0L -> "已看到 ${formatDuration(item.positionMs)}"
                else -> "已看完 · ${item.fileName}"
            },
            style = MaterialTheme.typography.bodySmall,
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
    val shape = RoundedCornerShape(24.dp)
    val footerText = buildList {
        if (summary.videoCount > 0) add("视频 ${summary.videoCount}")
        if (summary.audioCount > 0) add("音频 ${summary.audioCount}")
        if (summary.subfolderCount > 0) add("文件夹 ${summary.subfolderCount}")
    }.joinToString("  ·  ")

    Card(
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = appColors.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (wide) 1.8f else 1.38f),
            ) {
                if (summary.coverItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(appColors.surfaceHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = appColors.accent,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                } else {
                    FolderCoverMosaic(items = summary.coverItems)
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Black.copy(alpha = 0.88f),
                                ),
                            ),
                        ),
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.46f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, appColors.glassBorder),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Spacing.s12),
                ) {
                    Text(
                        text = "${summary.videoCount + summary.audioCount} 个媒体",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = Spacing.s8, vertical = Spacing.s4),
                    )
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.46f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(Spacing.s8),
                ) {
                    IconButton(onClick = onDeleteRequest, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "移除导入的文件夹",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.s12, vertical = Spacing.s12),
                ) {
                    Text(
                        text = summary.folder.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(Spacing.s4))
                    Text(
                        text = if (summary.folder.sourcePath.isEmpty()) {
                            "内部存储根目录"
                        } else {
                            summary.folder.sourcePath
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.s12, vertical = Spacing.s12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = footerText,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(Spacing.s8))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(appColors.surfaceHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "进入文件夹",
                        tint = appColors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderCoverMosaic(items: List<MediaItemEntity>) {
    val rows = items.chunked(2)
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
            }
        }
    }
}

@Composable
private fun EmptyHome(onImportClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.s48),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = Spacing.s20),
        ) {
            Box(
                modifier = Modifier.size(128.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(appColors.accentContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = appColors.accent,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }
            Spacer(Modifier.height(Spacing.s24))
            Text(
                text = "从你的文件夹开始",
                style = MaterialTheme.typography.headlineSmall,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(Spacing.s12))
            Text(
                text = "挑选本机的视频或音频文件夹，原样保留子文件夹层级，像专属流媒体库一样浏览和播放。",
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Spacing.s28))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(appColors.accent)
                    .clickable(onClick = onImportClick)
                    .padding(horizontal = Spacing.s24, vertical = Spacing.s12),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = appColors.onAccent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(Spacing.s8))
                    Text(
                        text = "导入文件夹",
                        style = MaterialTheme.typography.labelLarge,
                        color = appColors.onAccent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
