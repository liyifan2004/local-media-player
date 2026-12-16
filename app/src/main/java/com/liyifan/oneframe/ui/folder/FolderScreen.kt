/*
[INPUT]: 依赖 Compose Material3、图标、foundation、lifecycle-runtime-compose、saveable；依赖同包 FolderViewModel、FolderUiState；依赖 ui.components（AppTopBar、AppPrimaryButton、AppSecondaryButton、BreadcrumbBar、SectionHeader、EmptyState、MediaThumbnail、DurationBadge、PlaybackProgressBar、DelayedLoadingIndicator）、ui.formatDuration、ui.theme、data.MediaItemEntity、domain（Breadcrumb、FolderDirectoryNode、MediaType、ScreenLayoutPolicy）
[OUTPUT]: 导出 FolderRoute 与 FolderScreen 可组合函数
[POS]: ui/folder 的目录浏览页。顶层标题显示导入文件夹名与媒体总数，进入子目录后在顶栏下方显示紧凑面包屑；子文件夹与媒体卡片支持网格（列数按屏宽自适应）/列表双视图切换，媒体卡片显示续播进度；每个目录与视图的滚动位置独立记忆，进入子目录从顶部开始、返回上级恢复原位。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.Breadcrumb
import com.liyifan.oneframe.domain.FolderDirectoryNode
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.BreadcrumbBar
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
    val crumbs = remember(folder?.name, uiState.currentPath) {
        buildBreadcrumbs(folder?.name.orEmpty(), uiState.currentPath)
    }
    val scrollMemory = rememberSaveable(
        saver = FolderScrollMemory.Saver,
    ) { FolderScrollMemory() }
    val scrollKey = "${if (gridMode) "grid" else "list"}:${uiState.currentPath}"
    Scaffold(
        containerColor = appColors.background,
        topBar = {
            Column {
                AppTopBar(
                    title = folder?.name ?: "目录",
                    subtitle = folder?.let { "共 ${uiState.totalMediaCount} 个媒体文件" },
                    onBack = onNavigateUp,
                    backContentDescription = if (uiState.currentPath.isEmpty()) "返回媒体库" else "返回上一级",
                    actions = {
                        IconButton(onClick = onToggleViewMode) {
                            Icon(
                                imageVector = if (gridMode) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                contentDescription = if (gridMode) "切换为列表视图" else "切换为网格视图",
                                tint = appColors.textSecondary,
                            )
                        }
                    },
                )
                if (folder != null && uiState.currentPath.isNotEmpty()) {
                    BreadcrumbBar(
                        crumbs = crumbs,
                        onNavigate = onOpenDirectory,
                        modifier = Modifier.padding(
                            start = AppSpacing.screenHorizontal - Spacing.s8,
                            end = AppSpacing.screenHorizontal,
                            bottom = Spacing.s4,
                        ),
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
                    DelayedLoadingIndicator()
                }
            }

            uiState.notFound || folder == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.FolderOpen,
                        title = "文件夹已不在媒体库中",
                        description = "它可能已被移除，返回媒体库重新导入或选择其他文件夹。",
                        action = {
                            AppPrimaryButton(text = "返回媒体库", onClick = onBack)
                        },
                    )
                }
            }

            uiState.subfolders.isEmpty() && uiState.items.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.FolderOpen,
                        title = "这里没有媒体文件",
                        description = if (uiState.currentPath.isEmpty()) {
                            "这个文件夹中没有可播放的视频或音频。"
                        } else {
                            "这个文件夹及其子文件夹中没有可播放的媒体文件。"
                        },
                        action = if (uiState.currentPath.isNotEmpty()) {
                            {
                                AppSecondaryButton(text = "返回上一级", onClick = onNavigateUp)
                            }
                        } else {
                            null
                        },
                    )
                }
            }

            else -> {
                key(scrollKey) {
                    val initialScroll = scrollMemory[scrollKey]
                    val saveScroll: (Int, Int) -> Unit = { index, offset ->
                        scrollMemory.put(scrollKey, index, offset)
                    }
                    if (gridMode) {
                        FolderGridContent(
                            uiState = uiState,
                            onOpenDirectory = onOpenDirectory,
                            onItemClick = onItemClick,
                            initialScroll = initialScroll,
                            onSaveScroll = saveScroll,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding),
                        )
                    } else {
                        FolderListContent(
                            uiState = uiState,
                            onOpenDirectory = onOpenDirectory,
                            onItemClick = onItemClick,
                            initialScroll = initialScroll,
                            onSaveScroll = saveScroll,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding),
                        )
                    }
                }
            }
        }
    }
}

private fun buildBreadcrumbs(rootLabel: String, currentPath: String): List<Breadcrumb> {
    val result = mutableListOf(Breadcrumb(path = "", label = rootLabel))
    var prefix = ""
    for (segment in currentPath.split('/').filter { it.isNotEmpty() }) {
        prefix = if (prefix.isEmpty()) segment else "$prefix/$segment"
        result += Breadcrumb(path = prefix, label = segment)
    }
    return result
}

@Composable
private fun FolderGridContent(
    uiState: FolderUiState,
    onOpenDirectory: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    initialScroll: List<Int>?,
    onSaveScroll: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val folderColumns = ScreenLayoutPolicy.gridColumns(
        configuration.screenWidthDp.toFloat(),
        180f,
    )
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = initialScroll?.getOrNull(0) ?: 0,
        initialFirstVisibleItemScrollOffset = initialScroll?.getOrNull(1) ?: 0,
    )
    val currentGridState by rememberUpdatedState(gridState)
    val currentOnSaveScroll by rememberUpdatedState(onSaveScroll)
    DisposableEffect(Unit) {
        onDispose {
            currentOnSaveScroll(
                currentGridState.firstVisibleItemIndex,
                currentGridState.firstVisibleItemScrollOffset,
            )
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(folderColumns),
        state = gridState,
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
                SectionHeader(title = "文件夹", meta = "${uiState.subfolders.size} 个")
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
                SectionHeader(
                    title = if (uiState.subfolders.isNotEmpty()) "此处的媒体" else "媒体",
                    meta = "${uiState.items.size} 个",
                    modifier = Modifier.padding(top = Spacing.s4),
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
    initialScroll: List<Int>?,
    onSaveScroll: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialScroll?.getOrNull(0) ?: 0,
        initialFirstVisibleItemScrollOffset = initialScroll?.getOrNull(1) ?: 0,
    )
    val currentListState by rememberUpdatedState(listState)
    val currentOnSaveScroll by rememberUpdatedState(onSaveScroll)
    DisposableEffect(Unit) {
        onDispose {
            currentOnSaveScroll(
                currentListState.firstVisibleItemIndex,
                currentListState.firstVisibleItemScrollOffset,
            )
        }
    }
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(
            start = AppSpacing.screenHorizontal,
            end = AppSpacing.screenHorizontal,
            top = AppSpacing.screenTop,
            bottom = AppSpacing.screenBottom,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        if (uiState.subfolders.isNotEmpty()) {
            item(key = "subfolders-header") {
                SectionHeader(title = "文件夹", meta = "${uiState.subfolders.size} 个")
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
                SectionHeader(
                    title = if (uiState.subfolders.isNotEmpty()) "此处的媒体" else "媒体",
                    meta = "${uiState.items.size} 个",
                    modifier = Modifier.padding(top = Spacing.s8),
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
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.s12)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(appColors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = appColors.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Text(
                text = subfolder.name,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = buildString {
                    append("${subfolder.mediaCount} 个媒体")
                    if (subfolder.subfolderCount > 0) {
                        append(" · ${subfolder.subfolderCount} 个子文件夹")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MediaGridTile(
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
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(MaterialTheme.shapes.small),
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = MaterialTheme.shapes.small,
            )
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
        Spacer(Modifier.height(Spacing.s4))
        MediaMetaText(item = item, progressTextColor = appColors.textSecondary)
    }
}

@Composable
private fun SubfolderListRow(
    subfolder: FolderDirectoryNode,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.s8, vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(MaterialTheme.shapes.small)
                .background(appColors.surfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = subfolder.name,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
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
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = appColors.textTertiary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun MediaListRow(
    item: MediaItemEntity,
    onClick: () -> Unit,
) {
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.s8, vertical = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(112.dp)
                .height(63.dp)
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
                        .padding(Spacing.s4),
                )
            }
            if (item.positionMs > 0L && item.durationMs > 0L) {
                PlaybackProgressBar(
                    progress = progress,
                    trackColor = Color.Black.copy(alpha = 0.4f),
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            MediaMetaText(item = item, progressTextColor = appColors.textSecondary)
        }
    }
}

@Composable
private fun MediaMetaText(
    item: MediaItemEntity,
    progressTextColor: Color,
) {
    val hasProgress = item.positionMs > 0L && item.durationMs > 0L
    Text(
        text = if (hasProgress) {
            "已看到 ${formatDuration(item.positionMs)} / ${formatDuration(item.durationMs)}"
        } else {
            "${if (item.mediaType == MediaType.VIDEO) "视频" else "音频"} · ${formatDuration(item.durationMs)}"
        },
        style = MaterialTheme.typography.bodySmall.tabular(),
        color = if (hasProgress) progressTextColor else appColors.textTertiary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** 记忆每个「视图+目录路径」的滚动位置；onDispose 时写回，返回上级目录时恢复。 */
private class FolderScrollMemory(initial: Map<String, List<Int>> = emptyMap()) {
    private val offsets: MutableMap<String, List<Int>> = LinkedHashMap(initial)

    operator fun get(key: String): List<Int>? = offsets[key]

    fun put(key: String, index: Int, offset: Int) {
        offsets[key] = listOf(index, offset)
    }

    fun snapshot(): Map<String, List<Int>> = offsets.toMap()

    companion object {
        val Saver: Saver<FolderScrollMemory, Map<String, List<Int>>> = Saver(
            save = { it.snapshot() },
            restore = { FolderScrollMemory(it) },
        )
    }
}
