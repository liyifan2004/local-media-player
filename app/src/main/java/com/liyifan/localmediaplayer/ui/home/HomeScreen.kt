/*
[INPUT]: 依赖 Compose Material3、图标、foundation、lifecycle-runtime-compose；依赖同包 HomeViewModel、HomeUiState；依赖 ui.components.MediaThumbnail、ui.formatDuration、data.MediaItemEntity、domain.MediaType
[OUTPUT]: 导出 HomeRoute 与 HomeScreen 可组合函数
[POS]: ui/home 的首页。媒体库头部 + 主视觉继续观看卡片（缩略图背景、进度、继续/下一个）+ 最近播放横向轨道 + 双列文件夹封面拼图网格；空态引导导入，移除前确认。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.home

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.localmediaplayer.data.MediaItemEntity
import com.liyifan.localmediaplayer.ui.components.MediaThumbnail
import com.liyifan.localmediaplayer.ui.formatDuration
import com.liyifan.localmediaplayer.ui.theme.AppAccent
import com.liyifan.localmediaplayer.ui.theme.AppAccentBlue
import com.liyifan.localmediaplayer.ui.theme.AppAccentGradient
import com.liyifan.localmediaplayer.ui.theme.AppAccentMint
import com.liyifan.localmediaplayer.ui.theme.AppAccentViolet
import com.liyifan.localmediaplayer.ui.theme.AppBackground
import com.liyifan.localmediaplayer.ui.theme.AppError
import com.liyifan.localmediaplayer.ui.theme.AppGlass
import com.liyifan.localmediaplayer.ui.theme.AppGlassBorder
import com.liyifan.localmediaplayer.ui.theme.AppGlassStrong
import com.liyifan.localmediaplayer.ui.theme.AppHeroGradient
import com.liyifan.localmediaplayer.ui.theme.AppSurface
import com.liyifan.localmediaplayer.ui.theme.AppSurfaceHigh
import com.liyifan.localmediaplayer.ui.theme.AppTextPrimary
import com.liyifan.localmediaplayer.ui.theme.AppTextSecondary
import com.liyifan.localmediaplayer.ui.theme.AppTextTertiary
import kotlin.math.roundToInt

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    importResultMessage: String?,
    onImportResultMessageShown: () -> Unit,
    onImportClick: () -> Unit,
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
            titleContentColor = AppTextPrimary,
            textContentColor = AppTextSecondary,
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
                    Text("移除", color = AppError, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("取消", color = AppTextSecondary)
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
    onFolderClick: (Long) -> Unit,
    onPlayItem: (Long) -> Unit,
    onDeleteFolderRequest: (FolderSummary) -> Unit,
) {
    Scaffold(
        containerColor = AppBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Brush.linearGradient(AppHeroGradient)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "LOCAL LIBRARY",
                                style = MaterialTheme.typography.labelSmall,
                                color = AppAccent,
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "媒体库",
                                style = MaterialTheme.typography.headlineSmall,
                                color = AppTextPrimary,
                            )
                        }
                    }
                },
                actions = {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, AppGlassBorder),
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        IconButton(onClick = onImportClick, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "导入文件夹",
                                tint = AppAccent,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppBackground,
                    titleContentColor = AppTextPrimary,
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
                    CircularProgressIndicator(color = AppAccent)
                }
            }

            is HomeUiState.Ready -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 32.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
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
                                    modifier = Modifier.padding(top = 4.dp),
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
                .height(18.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(AppAccentGradient)),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = AppTextPrimary,
            fontWeight = FontWeight.Bold,
        )
        if (subtitle != null) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AppTextTertiary,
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
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(224.dp)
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
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            AppAccentBlue.copy(alpha = 0.28f),
                            Color.Transparent,
                            AppAccentViolet.copy(alpha = 0.28f),
                        ),
                    ),
                ),
        )
        Box(modifier = Modifier.matchParentSize().border(1.dp, AppGlassBorder, shape))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = Color.Black.copy(alpha = 0.38f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, AppGlassBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (card.isResume) AppAccent else AppAccentMint),
                        )
                        Spacer(modifier = Modifier.width(7.dp))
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
                Spacer(modifier = Modifier.height(6.dp))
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
                    Spacer(modifier = Modifier.height(9.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceAtLeast(0.02f))
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(listOf(AppAccent, AppAccentViolet)),
                                ),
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
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .clickable { onPlayItem(primary.id) }
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = AppBackground,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (card.isResume) "继续播放" else "播放下一个",
                                style = MaterialTheme.typography.labelLarge,
                                color = AppBackground,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    card.nextItem?.let { next ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppGlass,
                            border = BorderStroke(1.dp, AppGlassStrong),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onPlayItem(next.id) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(42.dp)
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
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
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
            .width(174.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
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
                shape = RoundedCornerShape(7.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 7.dp, bottom = 9.dp),
            ) {
                Text(
                    text = formatDuration(item.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.25f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .background(AppAccent),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = AppTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = when {
                item.positionMs > 0L -> "已看到 ${formatDuration(item.positionMs)}"
                else -> "已看完 · ${item.fileName}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = AppTextTertiary,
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
    val shape = RoundedCornerShape(22.dp)
    val footerText = buildList {
        if (summary.videoCount > 0) add("视频 ${summary.videoCount}")
        if (summary.audioCount > 0) add("音频 ${summary.audioCount}")
        if (summary.subfolderCount > 0) add("文件夹 ${summary.subfolderCount}")
    }.joinToString("  ·  ")

    Card(
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = AppSurface),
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
                            .background(Brush.linearGradient(AppHeroGradient)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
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
                    border = BorderStroke(1.dp, AppGlassBorder),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "${summary.videoCount + summary.audioCount} 个媒体",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.46f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    IconButton(onClick = onDeleteRequest, modifier = Modifier.size(30.dp)) {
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
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                ) {
                    Text(
                        text = summary.folder.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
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
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = footerText,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(AppSurfaceHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "进入文件夹",
                        tint = AppAccent,
                        modifier = Modifier.size(18.dp),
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
                        iconSize = 22.dp,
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
            .padding(top = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            Box(
                modifier = Modifier.size(128.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(128.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(AppAccent.copy(alpha = 0.3f), Color.Transparent),
                            ),
                            CircleShape,
                        ),
                )
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(AppHeroGradient)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(42.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "从你的文件夹开始",
                style = MaterialTheme.typography.headlineSmall,
                color = AppTextPrimary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "挑选本机的视频或音频文件夹，原样保留子文件夹层级，像专属流媒体库一样浏览和播放。",
                style = MaterialTheme.typography.bodyMedium,
                color = AppTextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(26.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(AppAccentGradient))
                    .clickable(onClick = onImportClick)
                    .padding(horizontal = 24.dp, vertical = 13.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = AppBackground,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "导入文件夹",
                        style = MaterialTheme.typography.labelLarge,
                        color = AppBackground,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
