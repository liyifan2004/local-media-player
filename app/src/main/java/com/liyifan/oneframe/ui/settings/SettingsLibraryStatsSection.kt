/*
[INPUT]: 依赖 Compose Material3（MaterialTheme、Surface、Text）、foundation（BorderStroke、布局）、runtime（Composable、getValue、remember）、ui.text.style.TextOverflow、semantics（mergeDescendants、semantics）、lifecycle-runtime-compose（collectAsStateWithLifecycle）；依赖 kotlinx.coroutines.flow（Flow、flowOf）；依赖 data（MediaRepository、ImportedFolderEntity、MediaItemEntity）、domain（FolderInput、FolderStats、LibraryStats、LibraryStatsPolicy、MediaInput）、ui.theme（AppSpacing、appColors、tabular）与同包 SettingLabel、formatCacheSize
[OUTPUT]: 导出 LibraryStatsUiState、rememberLibraryStatsState 与 LibraryStatsSection 可组合函数
[POS]: ui/settings 的只读媒体库统计区块。rememberLibraryStatsState 观察文件夹与全部媒体条目并映射为 domain 统计；LibraryStatsSection 渲染四项总览、最多前 3 个文件夹排行与加载/空态；LocalMediaRepository 为 null 时返回 null，由 SettingsScreen 隐藏卡片。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.FolderInput
import com.liyifan.oneframe.domain.FolderStats
import com.liyifan.oneframe.domain.LibraryStats
import com.liyifan.oneframe.domain.LibraryStatsPolicy
import com.liyifan.oneframe.domain.MediaInput
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal data class LibraryStatsUiState(
    val loading: Boolean = true,
    val stats: LibraryStats? = null,
)

/** 观察文件夹与全部媒体条目并派生统计；未注入媒体库仓库时返回 null 表示隐藏卡片。 */
@Composable
internal fun rememberLibraryStatsState(mediaRepository: MediaRepository?): LibraryStatsUiState? {
    val foldersFlow: Flow<List<ImportedFolderEntity>?> = remember(mediaRepository) {
        if (mediaRepository == null) flowOf(null) else mediaRepository.observeFolders()
    }
    val itemsFlow: Flow<List<MediaItemEntity>?> = remember(mediaRepository) {
        if (mediaRepository == null) flowOf(null) else mediaRepository.observeAllItems()
    }
    val folders by foldersFlow.collectAsStateWithLifecycle(initialValue = null)
    val items by itemsFlow.collectAsStateWithLifecycle(initialValue = null)
    val stats = remember(mediaRepository, folders, items) {
        val folderList = folders ?: return@remember null
        val itemList = items ?: return@remember null
        LibraryStatsPolicy.compute(
            folders = folderList.map { folder -> FolderInput(id = folder.id, name = folder.name) },
            items = itemList.map { item ->
                MediaInput(
                    folderId = item.folderId,
                    mediaType = item.mediaType,
                    sizeBytes = item.sizeBytes,
                )
            },
        )
    }
    if (mediaRepository == null) return null
    return LibraryStatsUiState(loading = stats == null, stats = stats)
}

@Composable
internal fun LibraryStatsSection(state: LibraryStatsUiState) {
    Column {
        SettingLabel(
            title = "媒体库统计",
            subtitle = "只读总览：当前媒体库的条目数量、文件占用与已导入文件夹",
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        val stats = state.stats
        when {
            stats == null && state.loading -> StatsPlaceholder("正在统计…")
            stats == null -> StatsPlaceholder("暂时无法统计媒体库")
            else -> LibraryStatsContent(stats = stats)
        }
    }
}

@Composable
private fun LibraryStatsContent(stats: LibraryStats) {
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
            StatTile(
                label = "媒体总数",
                value = "${stats.totalCount} 个",
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "总占用",
                value = formatCacheSize(stats.totalSizeBytes),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(AppSpacing.controlGap))
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
            StatTile(
                label = "视频 / 音频",
                value = "${stats.videoCount} / ${stats.audioCount}",
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "已导入文件夹",
                value = "${stats.folderCount} 个",
                modifier = Modifier.weight(1f),
            )
        }
        if (stats.totalCount == 0) {
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Text(
                text = if (stats.folderCount == 0) {
                    "媒体库还是空的，尚未导入任何文件夹"
                } else {
                    "媒体库还是空的，已导入的文件夹暂无媒体"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.textSecondary,
            )
        } else if (stats.folderCount > 0) {
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            FolderRanking(stats = stats)
        }
    }
}

@Composable
private fun FolderRanking(stats: LibraryStats) {
    val topFolders = stats.topFolders()
    val hiddenCount = (stats.folderCount - topFolders.size).coerceAtLeast(0)
    Text(
        text = "占用最多的文件夹",
        style = MaterialTheme.typography.labelLarge,
        color = appColors.textSecondary,
    )
    Spacer(Modifier.height(AppSpacing.controlGap))
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
        topFolders.forEach { folder ->
            FolderStatsRow(folder = folder)
        }
    }
    if (hiddenCount > 0) {
        Spacer(Modifier.height(AppSpacing.controlGap))
        Text(
            text = "其他 $hiddenCount 个文件夹",
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = appColors.textTertiary,
        )
    }
}

@Composable
private fun FolderStatsRow(folder: FolderStats) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Text(
            text = folder.folderName.ifBlank { "未命名文件夹" },
            style = MaterialTheme.typography.bodyMedium,
            color = appColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = "${folder.itemCount} 个媒体 · ${formatCacheSize(folder.totalSizeBytes)}",
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = appColors.textTertiary,
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = appColors.surfaceElevated,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = AppSpacing.cardPaddingCompact,
                vertical = AppSpacing.cardPaddingCompact,
            ),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = appColors.textTertiary,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatsPlaceholder(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = appColors.textSecondary,
    )
}
