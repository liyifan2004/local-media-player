/*
[INPUT]: 依赖 Compose Material3（MaterialTheme、Text）、foundation（布局）、runtime（Composable、getValue、remember）、ui.text.style.TextOverflow、ui.res.stringResource/pluralStringResource 与 R.string/R.plurals 的 settings_* 资源、semantics（mergeDescendants、semantics）、lifecycle-runtime-compose（collectAsStateWithLifecycle）；依赖 kotlinx.coroutines.flow（Flow、flowOf、map）；依赖 data（MediaRepository）、domain（FolderStats、LibraryStats）、ui.theme（AppSpacing、appColors、tabular）与同包 SettingLabel、formatCacheSize
[OUTPUT]: 导出 LibraryStatsUiState、rememberLibraryStatsState 与 LibraryStatsSection 可组合函数
[POS]: ui/settings 的只读媒体库统计区块。rememberLibraryStatsState 直接观察 MediaRepository.observeLibraryStats() 的 SQL 聚合流（COUNT/SUM/GROUP BY），不加载全量媒体条目到内存；LibraryStatsSection 经复数资源与占位符格式资源渲染四项总览（媒体总数用 settings_stats_count_format、已导入文件夹数用专用 settings_stats_folders_count_format 仅输出数值单位「N 个 / N」避免与标签重复，视频/音频数量经 settings_stats_video_audio_value_format 占位符而非硬编码分隔符拼接）、最多前 3 个文件夹排行与加载/空态（占位文案带单一 polite liveRegion），统计项直接以文本列排版（数值与文件夹名均允许两行避免大字号省略号截断）而不在 SettingsCard 内嵌套第二层 Surface；LocalMediaRepository 为 null 时返回 null，由 SettingsLibraryPage 隐藏卡片。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.FolderStats
import com.liyifan.oneframe.domain.LibraryStats
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal data class LibraryStatsUiState(
    val loading: Boolean = true,
    val stats: LibraryStats? = null,
)

/** 观察 SQL 聚合统计流；未注入媒体库仓库时返回 null 表示隐藏卡片。 */
@Composable
internal fun rememberLibraryStatsState(mediaRepository: MediaRepository?): LibraryStatsUiState? {
    val statsFlow: Flow<LibraryStats?> = remember(mediaRepository) {
        mediaRepository?.observeLibraryStats()?.map<LibraryStats, LibraryStats?> { it } ?: flowOf(null)
    }
    val stats by statsFlow.collectAsStateWithLifecycle(initialValue = null)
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
                value = pluralStringResource(
                    R.plurals.settings_stats_count_format,
                    stats.totalCount,
                    stats.totalCount,
                ),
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
                value = stringResource(
                    R.string.settings_stats_video_audio_value_format,
                    stats.videoCount,
                    stats.audioCount,
                ),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(R.string.settings_stats_imported_folders_label),
                value = pluralStringResource(
                    R.plurals.settings_stats_folders_count_format,
                    stats.folderCount,
                    stats.folderCount,
                ),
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
            text = pluralStringResource(
                R.plurals.settings_stats_other_folders_format,
                hiddenCount,
                hiddenCount,
            ),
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
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = pluralStringResource(
                R.plurals.settings_stats_folder_meta_format,
                folder.itemCount,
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
    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .padding(vertical = Spacing.s4),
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
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatsPlaceholder(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = appColors.textSecondary,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
