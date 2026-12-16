/*
[INPUT]: 依赖 Compose Material3（MaterialTheme、Surface、Text）、foundation（BorderStroke、布局）、runtime（Composable、getValue、remember）、ui.text.style.TextOverflow、ui.res.stringResource 与 R.string 的 settings_* 字符串资源、semantics（mergeDescendants、semantics）、lifecycle-runtime-compose（collectAsStateWithLifecycle）；依赖 kotlinx.coroutines.flow（Flow、flowOf）；依赖 data（MediaRepository、ImportedFolderEntity、MediaItemEntity）、domain（FolderInput、FolderStats、LibraryStats、LibraryStatsPolicy、MediaInput）、ui.theme（AppSpacing、appColors、tabular）与同包 SettingLabel、formatCacheSize
[OUTPUT]: 导出 LibraryStatsUiState、rememberLibraryStatsState 与 LibraryStatsSection 可组合函数
[POS]: ui/settings 的只读媒体库统计区块。rememberLibraryStatsState 观察文件夹与全部媒体条目并映射为 domain 统计；LibraryStatsSection 经 stringResource 渲染四项总览、最多前 3 个文件夹排行与加载/空态；LocalMediaRepository 为 null 时返回 null，由 SettingsScreen 隐藏卡片。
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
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
            title = stringResource(R.string.settings_stats_title),
            subtitle = stringResource(R.string.settings_stats_subtitle),
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        val stats = state.stats
        when {
            stats == null && state.loading -> StatsPlaceholder(stringResource(R.string.settings_stats_loading))
            stats == null -> StatsPlaceholder(stringResource(R.string.settings_stats_unavailable))
            else -> LibraryStatsContent(stats = stats)
        }
    }
}

@Composable
private fun LibraryStatsContent(stats: LibraryStats) {
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
            StatTile(
                label = stringResource(R.string.settings_stats_total_label),
                value = stringResource(R.string.settings_stats_count_format, stats.totalCount),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(R.string.settings_stats_used_label),
                value = formatCacheSize(stats.totalSizeBytes),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(AppSpacing.controlGap))
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
            StatTile(
                label = stringResource(R.string.settings_stats_video_audio_label),
                value = "${stats.videoCount} / ${stats.audioCount}",
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(R.string.settings_stats_imported_folders_label),
                value = stringResource(R.string.settings_stats_count_format, stats.folderCount),
                modifier = Modifier.weight(1f),
            )
        }
        if (stats.totalCount == 0) {
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Text(
                text = stringResource(
                    if (stats.folderCount == 0) {
                        R.string.settings_stats_empty_no_folders
                    } else {
                        R.string.settings_stats_empty_no_media
                    },
                ),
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
        text = stringResource(R.string.settings_stats_top_folders_label),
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
            text = stringResource(R.string.settings_stats_other_folders_format, hiddenCount),
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = appColors.textTertiary,
        )
    }
}

@Composable
private fun FolderStatsRow(folder: FolderStats) {
    val folderName = if (folder.folderName.isBlank()) {
        stringResource(R.string.settings_stats_unnamed_folder)
    } else {
        folder.folderName
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Text(
            text = folderName,
            style = MaterialTheme.typography.bodyMedium,
            color = appColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = stringResource(
                R.string.settings_stats_folder_meta_format,
                folder.itemCount,
                formatCacheSize(folder.totalSizeBytes),
            ),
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
