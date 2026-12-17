/*
[INPUT]: 依赖 Compose Material3 MaterialTheme、图标 AppIcons.Check、foundation verticalScroll/selectable/selectableGroup、字段布局与 semantics（Role、contentDescription、heading、semantics）、ui.res.stringResource、R.string.player_* 资源、domain.TrackChoice 与同包 PlayerSheetCommon.SheetTextAction
[OUTPUT]: 导出 TrackSelectionSheetContent（音轨与字幕弹层内容）与文件内私有 TrackOptionRow
[POS]: ui/player 弹层集合的音轨与字幕层。按音轨/字幕两节渲染 selectableGroup 单选行（外带「音轨选项」「字幕选项」组级描述）并本地乐观更新选中态，各节标题带 heading 语义；外挂字幕节展示当前标签、「已为当前媒体记住，下次打开自动恢复」提示、移除外挂字幕与选择字幕文件操作；外挂歌词节展示当前歌词标签、记住提示、移除歌词与选择/更换 .lrc 歌词文件操作；全部文案取自字符串资源，关闭字幕选项按 id 映射本地化标签。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.TrackChoice
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.AppList

@Composable
fun TrackSelectionSheetContent(
    audioChoices: List<TrackChoice>,
    subtitleChoices: List<TrackChoice>,
    onAudioSelect: (String) -> Unit,
    onSubtitleSelect: (String?) -> Unit,
    onClose: () -> Unit,
    externalSubtitleLabel: String? = null,
    onPickSubtitleFile: () -> Unit = {},
    onRemoveExternalSubtitle: () -> Unit = {},
    lyricsLabel: String? = null,
    onPickLyricsFile: () -> Unit = {},
    onRemoveLyrics: () -> Unit = {},
) {
    var optimisticAudioId by remember(audioChoices) { mutableStateOf<String?>(null) }
    var optimisticSubtitleApplied by remember(subtitleChoices) { mutableStateOf(false) }
    var optimisticSubtitleId by remember(subtitleChoices) { mutableStateOf<String?>(null) }
    val hasSubtitleTracks = subtitleChoices.any { it.id != null }
    val selectedAudioId = optimisticAudioId ?: audioChoices.firstOrNull { it.isSelected }?.id
    val selectedSubtitleId = if (optimisticSubtitleApplied) {
        optimisticSubtitleId
    } else {
        subtitleChoices.firstOrNull { it.isSelected }?.id
    }
    val subtitlesOffLabel = stringResource(R.string.player_subtitles_off)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(
                start = AppSpacing.sheetHorizontal,
                end = AppSpacing.sheetHorizontal,
                bottom = AppSpacing.sheetBottom,
            ),
    ) {
        Text(
            text = stringResource(R.string.player_tracks_and_subtitles),
            style = MaterialTheme.typography.titleLarge,
            color = appColors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = stringResource(R.string.player_tracks_source),
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.sectionGap))
        Text(
            text = stringResource(R.string.player_audio_track),
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(Spacing.s8))
        if (audioChoices.isEmpty()) {
            Text(
                text = stringResource(R.string.player_no_audio_tracks),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        } else {
            val audioGroupLabel = stringResource(R.string.player_audio_tracks_group)
            Column(
                modifier = Modifier
                    .selectableGroup()
                    .semantics { contentDescription = audioGroupLabel },
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
            ) {
                audioChoices.forEach { choice ->
                    TrackOptionRow(
                        label = choice.label,
                        selected = choice.id == selectedAudioId,
                        onClick = {
                            choice.id?.let { id ->
                                optimisticAudioId = id
                                onAudioSelect(id)
                            }
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(AppSpacing.sectionGap))
        Text(
            text = stringResource(R.string.player_subtitles),
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(Spacing.s8))
        if (!hasSubtitleTracks) {
            Text(
                text = stringResource(R.string.player_no_embedded_subtitles),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        } else {
            val subtitleGroupLabel = stringResource(R.string.player_subtitles_group)
            Column(
                modifier = Modifier
                    .selectableGroup()
                    .semantics { contentDescription = subtitleGroupLabel },
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
            ) {
                subtitleChoices.forEach { choice ->
                    TrackOptionRow(
                        label = if (choice.id == null) subtitlesOffLabel else choice.label,
                        selected = choice.id == selectedSubtitleId,
                        onClick = {
                            optimisticSubtitleApplied = true
                            optimisticSubtitleId = choice.id
                            onSubtitleSelect(choice.id)
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(AppSpacing.sectionGap))
        Text(
            text = stringResource(R.string.player_external_subtitles),
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(Spacing.s8))
        if (externalSubtitleLabel != null) {
            Text(
                text = stringResource(R.string.player_external_subtitle_remembered),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
            Spacer(Modifier.height(Spacing.s4))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppList.rowMinHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = externalSubtitleLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(Spacing.s8))
                SheetTextAction(
                    text = stringResource(R.string.player_remove_external_subtitle),
                    enabled = true,
                    onClick = onRemoveExternalSubtitle,
                )
            }
        } else {
            Text(
                text = stringResource(R.string.player_no_external_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.height(Spacing.s8))
        SheetTextAction(
            text = stringResource(R.string.player_pick_subtitle_file),
            enabled = true,
            onClick = onPickSubtitleFile,
        )
        Spacer(Modifier.height(AppSpacing.sectionGap))
        Text(
            text = stringResource(R.string.player_lyrics),
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(Spacing.s8))
        if (lyricsLabel != null) {
            Text(
                text = stringResource(R.string.player_lyrics_remembered),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
            Spacer(Modifier.height(Spacing.s4))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppList.rowMinHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = lyricsLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(Spacing.s8))
                SheetTextAction(
                    text = stringResource(R.string.player_remove_lyrics),
                    enabled = true,
                    onClick = onRemoveLyrics,
                )
            }
            Spacer(Modifier.height(Spacing.s8))
            SheetTextAction(
                text = stringResource(R.string.player_change_lyrics_file),
                enabled = true,
                onClick = onPickLyricsFile,
            )
        } else {
            Text(
                text = stringResource(R.string.player_no_lyrics),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
            Spacer(Modifier.height(Spacing.s8))
            SheetTextAction(
                text = stringResource(R.string.player_pick_lyrics_file),
                enabled = true,
                onClick = onPickLyricsFile,
            )
        }
        Spacer(Modifier.height(AppSpacing.blockGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            SheetTextAction(
                text = stringResource(R.string.player_action_done),
                enabled = true,
                onClick = onClose,
            )
        }
    }
}

@Composable
private fun TrackOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = AppList.rowMinHeight)
            .padding(vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) appColors.accent else appColors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier.size(AppIconSize.s20),
            )
        }
    }
}
