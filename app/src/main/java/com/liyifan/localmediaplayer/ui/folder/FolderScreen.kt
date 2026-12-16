/*
[INPUT]: 依赖 Compose Material3、图标、foundation、lifecycle-runtime-compose；依赖同包 FolderViewModel、FolderUiState；依赖 ui.components.MediaThumbnail、ui.formatDuration、ui.theme 颜色、data.MediaItemEntity、domain.FolderDirectoryNode、MediaType
[OUTPUT]: 导出 FolderRoute 与 FolderScreen 可组合函数
[POS]: ui/folder 的目录浏览页。面包屑显示相对导入文件夹的路径并可点击任意层级跳转；子文件夹卡片与带缩略图的媒体卡片支持网格（列数按屏宽自适应）/列表双视图切换，媒体卡片显示续播进度。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.folder

import com.liyifan.localmediaplayer.ui.theme.AppSpacing
import com.liyifan.localmediaplayer.ui.theme.Spacing
import com.liyifan.localmediaplayer.ui.theme.appColors

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.localmediaplayer.data.MediaItemEntity
import com.liyifan.localmediaplayer.domain.FolderDirectoryNode
import com.liyifan.localmediaplayer.domain.MediaType
import com.liyifan.localmediaplayer.domain.ScreenLayoutPolicy
import com.liyifan.localmediaplayer.ui.components.MediaThumbnail
import com.liyifan.localmediaplayer.ui.formatDuration
import kotlinx.coroutines.delay

@Composable
fun FolderRoute(
    viewModel: FolderViewModel,
    onBack: () -> Unit,
    onItemClick: (Long) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var gridMode by rememberSaveable { mutableStateOf(true) }

    BackHandler {
        if (!viewModel.navigateUp()) onBack()
    }

    FolderScreen(
        uiState = uiState,
        gridMode = gridMode,
        onToggleViewMode = { gridMode = !gridMode },
        onNavigateUp = { if (!viewModel.navigateUp()) onBack() },
        onOpenDirectory = viewModel::openDirectory,
        onItemClick = onItemClick,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderScreen(
    uiState: FolderUiState,
    gridMode: Boolean,
    onToggleViewMode: () -> Unit,
    onNavigateUp: () -> Unit,
    onOpenDirectory: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val folder = uiState.folder
    Scaffold(
        containerColor = appColors.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = folder?.name ?: "目录",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (folder != null) {
                                Text(
                                    text = "共 ${uiState.totalMediaCount} 个媒体文件",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = appColors.textTertiary,
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateUp) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (uiState.currentPath.isEmpty()) "返回媒体库" else "返回上一级",
                            )
                        }
                    },
                    actions = {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, appColors.glassBorder),
                            modifier = Modifier.padding(end = Spacing.s8),
                        ) {
                            IconButton(onClick = onToggleViewMode, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = if (gridMode) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                    contentDescription = if (gridMode) "切换为列表视图" else "切换为网格视图",
                                    tint = appColors.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = appColors.background,
                        titleContentColor = appColors.textPrimary,
                    ),
                )
                if (folder != null) {
                    BreadcrumbBar(
                        rootLabel = folder.name,
                        currentPath = uiState.currentPath,
                        onOpenDirectory = onOpenDirectory,
                    )
                }
            }
        },
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = appColors.accent)
                }
            }

            uiState.notFound || folder == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = Spacing.s32),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "这个文件夹已不在媒体库中",
                            style = MaterialTheme.typography.titleMedium,
                            color = appColors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(Spacing.s16))
                        Button(onClick = onBack, shape = RoundedCornerShape(16.dp)) {
                            Text("返回媒体库")
                        }
                    }
                }
            }

            uiState.subfolders.isEmpty() && uiState.items.isEmpty() -> {
                EmptyDirectory(
                    currentPath = uiState.currentPath,
                    onNavigateUp = onNavigateUp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                )
            }

            else -> {
                if (gridMode) {
                    FolderGridContent(
                        uiState = uiState,
                        onOpenDirectory = onOpenDirectory,
                        onItemClick = onItemClick,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                    )
                } else {
                    FolderListContent(
                        uiState = uiState,
                        onOpenDirectory = onOpenDirectory,
                        onItemClick = onItemClick,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyDirectory(
    currentPath: String,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(horizontal = Spacing.s32),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(32.dp))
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
            Spacer(Modifier.height(Spacing.s24))
            Text(
                text = "这个文件夹里没有媒体文件",
                style = MaterialTheme.typography.titleMedium,
                color = appColors.textPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(Spacing.s8))
            Text(
                text = "点击上方路径可以回到父级或导入文件夹根目录。",
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.textSecondary,
                textAlign = TextAlign.Center,
            )
            if (currentPath.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.s20))
                OutlinedButton(onClick = onNavigateUp, shape = RoundedCornerShape(16.dp)) {
                    Text("返回上一级")
                }
            }
        }
    }
}

@Composable
private fun BreadcrumbBar(
    rootLabel: String,
    currentPath: String,
    onOpenDirectory: (String) -> Unit,
) {
    val crumbs = remember(rootLabel, currentPath) {
        buildList {
            add("" to rootLabel)
            var prefix = ""
            for (segment in currentPath.split('/').filter { it.isNotEmpty() }) {
                prefix = if (prefix.isEmpty()) segment else "$prefix/$segment"
                add(prefix to segment)
            }
        }
    }
    val scrollState = rememberScrollState()
    LaunchedEffect(currentPath) {
        delay(60L)
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Surface(
        color = appColors.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, appColors.glassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.s16, end = Spacing.s16, bottom = Spacing.s12),
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier
                    .padding(end = Spacing.s8)
                    .size(16.dp),
            )
            crumbs.forEachIndexed { index, (path, label) ->
                val isCurrent = index == crumbs.lastIndex
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = if (isCurrent) appColors.accent else appColors.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isCurrent) appColors.accent.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable(enabled = !isCurrent) { onOpenDirectory(path) }
                        .padding(horizontal = Spacing.s8, vertical = Spacing.s4),
                )
                if (!isCurrent) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = appColors.textTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GridSectionHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Spacing.s4, top = Spacing.s8, bottom = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(CircleShape)
                .background(appColors.accent),
        )
        Spacer(Modifier.width(Spacing.s8))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(Spacing.s8))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
    }
}

@Composable
private fun FolderGridContent(
    uiState: FolderUiState,
    onOpenDirectory: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val folderColumns = ScreenLayoutPolicy.gridColumns(
        configuration.screenWidthDp.toFloat(),
        180f,
    )
    LazyVerticalGrid(
        columns = GridCells.Fixed(folderColumns),
        modifier = modifier,
        contentPadding = PaddingValues(
            start = AppSpacing.screenHorizontal,
            end = AppSpacing.screenHorizontal,
            top = AppSpacing.screenTop,
            bottom = AppSpacing.screenBottom,
        ),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
    ) {
        if (uiState.subfolders.isNotEmpty()) {
            item(
                key = "subfolders-header",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                GridSectionHeader("文件夹", "${uiState.subfolders.size} 个 · 点击进入")
            }
            items(
                items = uiState.subfolders,
                key = { "dir-${it.path}" },
            ) { subfolder ->
                SubfolderGridTile(
                    subfolder = subfolder,
                    onClick = { onOpenDirectory(subfolder.path) },
                )
            }
        }
        if (uiState.items.isNotEmpty()) {
            item(
                key = "items-header",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                GridSectionHeader(
                    title = if (uiState.subfolders.isNotEmpty()) "此处的媒体" else "视频与音频",
                    subtitle = "${uiState.items.size} 个",
                )
            }
            items(
                items = uiState.items,
                key = { it.id },
            ) { item ->
                MediaGridTile(
                    item = item,
                    onClick = { onItemClick(item.id) },
                )
            }
        }
    }
}

@Composable
private fun FolderListContent(
    uiState: FolderUiState,
    onOpenDirectory: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = AppSpacing.screenHorizontal,
            end = AppSpacing.screenHorizontal,
            top = AppSpacing.screenTop,
            bottom = AppSpacing.screenBottom,
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
    ) {
        if (uiState.subfolders.isNotEmpty()) {
            item(key = "subfolders-header") {
                GridSectionHeader("文件夹", "${uiState.subfolders.size} 个 · 点击进入")
            }
            items(
                count = uiState.subfolders.size,
                key = { index -> "dir-${uiState.subfolders[index].path}" },
            ) { index ->
                SubfolderListRow(
                    subfolder = uiState.subfolders[index],
                    onClick = { onOpenDirectory(uiState.subfolders[index].path) },
                )
            }
        }
        if (uiState.items.isNotEmpty()) {
            item(key = "items-header") {
                GridSectionHeader(
                    title = if (uiState.subfolders.isNotEmpty()) "此处的媒体" else "视频与音频",
                    subtitle = "${uiState.items.size} 个",
                )
            }
            items(
                count = uiState.items.size,
                key = { index -> uiState.items[index].id },
            ) { index ->
                val item = uiState.items[index]
                MediaListRow(item = item, onClick = { onItemClick(item.id) })
            }
        }
    }
}

@Composable
private fun SubfolderGridTile(
    subfolder: FolderDirectoryNode,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.s12)) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF3A2A12)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = appColors.accentWarm,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.height(Spacing.s12))
            Text(
                text = subfolder.name,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = "${subfolder.mediaCount} 个媒体",
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textSecondary,
                maxLines = 1,
            )
            if (subfolder.subfolderCount > 0) {
                Text(
                    text = "${subfolder.subfolderCount} 个子文件夹",
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.textTertiary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MediaGridTile(
    item: MediaItemEntity,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(16.dp)),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = RoundedCornerShape(16.dp),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f), Color.Black.copy(alpha = 0.55f)),
                        ),
                    ),
            )
            if (item.durationMs > 0L) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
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
            }
            if (item.positionMs > 0L && item.durationMs > 0L) {
                val progress = (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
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
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.s4))
        Text(
            text = if (item.positionMs > 0L) {
                "已看到 ${formatDuration(item.positionMs)} / ${formatDuration(item.durationMs)}"
            } else {
                "${if (item.mediaType == MediaType.VIDEO) "视频" else "音频"} · ${formatDuration(item.durationMs)}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (item.positionMs > 0L) appColors.accent else appColors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SubfolderListRow(
    subfolder: FolderDirectoryNode,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.surface),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF3A2A12)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = appColors.accentWarm,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(Spacing.s12))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subfolder.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = buildString {
                        append("${subfolder.mediaCount} 个媒体文件")
                        if (subfolder.subfolderCount > 0) {
                            append(" · ${subfolder.subfolderCount} 个子文件夹")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "进入文件夹",
                tint = appColors.textTertiary,
            )
        }
    }
}

@Composable
private fun MediaListRow(
    item: MediaItemEntity,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.surface),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                MediaThumbnail(
                    uri = item.uri,
                    mediaType = item.mediaType,
                    modifier = Modifier.matchParentSize(),
                    shape = RoundedCornerShape(12.dp),
                    iconSize = 24.dp,
                )
                if (item.durationMs > 0L) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.66f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = Spacing.s4, bottom = Spacing.s8),
                    ) {
                        Text(
                            text = formatDuration(item.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = Spacing.s8, vertical = Spacing.s4),
                        )
                    }
                }
                if (item.positionMs > 0L && item.durationMs > 0L) {
                    val progress = (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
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
            Spacer(Modifier.width(Spacing.s12))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = if (item.positionMs > 0L) {
                        "已看到 ${formatDuration(item.positionMs)} / ${formatDuration(item.durationMs)}"
                    } else {
                        "${if (item.mediaType == MediaType.VIDEO) "视频" else "音频"} · ${formatDuration(item.durationMs)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.positionMs > 0L) appColors.accent else appColors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(Spacing.s8))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(appColors.surfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "播放",
                    tint = appColors.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
