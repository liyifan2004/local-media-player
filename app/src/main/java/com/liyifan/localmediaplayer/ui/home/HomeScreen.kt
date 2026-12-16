/*
[INPUT]: 依赖 Compose Material3、图标、lifecycle-runtime-compose；依赖同包 HomeViewModel、HomeUiState；依赖 ui.formatDuration、data.ImportedFolderEntity
[OUTPUT]: 导出 HomeRoute、HomeScreen 与 ContinueWatchingCard、FolderCard 相关可组合函数
[POS]: ui/home 的首页。顶部为继续观看/接下来观看卡片（一键继续、播放下一个），下方列出已导入文件夹；点击文件夹进入目录浏览，移除文件夹前弹确认框。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.localmediaplayer.ui.formatDuration
import com.liyifan.localmediaplayer.ui.theme.AppGradientAccent
import com.liyifan.localmediaplayer.ui.theme.AppGradientEnd
import com.liyifan.localmediaplayer.ui.theme.AppGradientStart
import com.liyifan.localmediaplayer.ui.theme.AppOnGradient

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
            title = { Text("移除导入的文件夹") },
            text = {
                Text(
                    "将从媒体库移除「${summary.folder.name}」及其中的 $mediaCount 个媒体条目与播放进度。原文件不会被删除。",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteFolder(summary.folder.id)
                        pendingDelete = null
                    },
                ) {
                    Text("移除")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("取消")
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
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "媒体库",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "把本机文件夹收进来，按层级播放",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onImportClick) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "导入文件夹",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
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
                    CircularProgressIndicator()
                }
            }

            is HomeUiState.Ready -> {
                if (state.folders.isEmpty() && state.continueCard == null) {
                    EmptyHome(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        onImportClick = onImportClick,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 28.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        state.continueCard?.let { card ->
                            item(key = "continue-card") {
                                ContinueWatchingCard(
                                    card = card,
                                    onPlayItem = onPlayItem,
                                )
                            }
                        }
                        if (state.folders.isNotEmpty()) {
                            item(key = "folders-header") {
                                SectionHeader(
                                    title = "已导入文件夹",
                                    subtitle = "${state.folders.size} 个文件夹 · ${state.totalMediaCount} 个媒体文件",
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            items(
                                items = state.folders,
                                key = { it.folder.id },
                            ) { summary ->
                                FolderCard(
                                    summary = summary,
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
private fun SectionHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

@Composable
private fun EmptyHome(
    modifier: Modifier = Modifier,
    onImportClick: () -> Unit,
) {
    Box(
        modifier = modifier.padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp),
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "媒体库还是空的",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "从系统文件夹中挑选你要的视频或音频文件夹，导入后会保留原有层级收纳在这里。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onImportClick) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("导入文件夹")
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(listOf(AppGradientStart, AppGradientEnd)),
            )
            .clickable { onPlayItem(primary.id) },
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (card.isResume) Icons.Rounded.PlayArrow else Icons.Rounded.SkipNext,
                        contentDescription = null,
                        tint = AppGradientAccent,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (card.isResume) "继续观看" else "接下来观看",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppGradientAccent,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = primary.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = AppOnGradient,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            if (card.isResume) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(AppGradientAccent),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "已看到 ${formatDuration(lastPlayed.positionMs)} / ${formatDuration(lastPlayed.durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppOnGradient.copy(alpha = 0.85f),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "还剩 ${formatDuration(remainingMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppOnGradient.copy(alpha = 0.85f),
                    )
                }
            } else {
                Text(
                    text = "上次「${lastPlayed.title}」已看完，接着看同目录的下一个",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppOnGradient.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onPlayItem(primary.id) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppGradientAccent,
                        contentColor = Color(0xFF062430),
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (card.isResume) "继续播放" else "播放下一个",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                card.nextItem?.let { next ->
                    OutlinedButton(
                        onClick = { onPlayItem(next.id) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppOnGradient),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("下一个")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolderCard(
    summary: FolderSummary,
    onClick: () -> Unit,
    onDeleteRequest: () -> Unit,
) {
    val folder = summary.folder
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(16.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (folder.sourcePath.isEmpty()) "内部存储根目录" else folder.sourcePath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (summary.videoCount > 0) {
                        CountChip("${summary.videoCount} 个视频")
                    }
                    if (summary.audioCount > 0) {
                        CountChip("${summary.audioCount} 个音频")
                    }
                    if (summary.subfolderCount > 0) {
                        CountChip("${summary.subfolderCount} 个子文件夹")
                    }
                }
            }
            IconButton(onClick = onDeleteRequest) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "移除导入的文件夹",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CountChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
