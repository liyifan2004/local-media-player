/*
[INPUT]: 依赖 Compose（Composable、foundation clickable/Arrangement/Column/ExperimentalLayoutApi/FlowRow/Row/Spacer/fillMaxWidth/height/heightIn/padding/size/width）、Material3（Icon、MaterialTheme、Text）、图标 OpenInNew/PhotoCamera/Share、语义（Role、contentDescription、paneTitle、semantics、stateDescription）、ui.res.stringResource、data.MediaItemEntity、domain（MediaInfoPolicy、MediaType）、ui.formatPlaybackTime、ui.theme（AppSpacing、Spacing、appColors、tabular）、R.string.player_* 资源
[OUTPUT]: 导出 internal 可组合 MediaInfoSection 与文件内私有 MediaInfoRow、CaptureFrameAction、SharePositionAction、ShareFileAction、OpenExternallyAction
[POS]: ui/player 队列弹层的当前媒体信息区：标题行 FlowRow 操作区（视频时「保存当前画面」、始终「分享播放时间点」「分享文件」「用其他应用打开」48dp 按钮，含 contentDescription/stateDescription），以及文件名/类型/时长/大小/相对路径/播放进度与经 MediaInfoPolicy 格式化的画面/声音技术信息行；标签、操作按钮、无障碍文案与时长详述均取自字符串资源，未知占位按资源本地化；由 QueueSheetContent 在存在当前项时调用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.MediaInfoPolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MediaInfoSection(
    item: MediaItemEntity,
    positionMs: Long,
    durationMs: Long,
    techInfo: PlayerTechInfoState = PlayerTechInfoState(),
    isCapturing: Boolean = false,
    onCaptureFrame: (() -> Unit)? = null,
    onSharePlaybackPosition: (() -> Unit)? = null,
    onShareMediaFile: (() -> Unit)? = null,
    onOpenMediaExternally: (() -> Unit)? = null,
) {
    val paneTitleText = stringResource(R.string.player_media_info_pane_title)
    val unknownLabel = stringResource(R.string.player_media_info_unknown)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { paneTitle = paneTitleText },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.player_media_info_title),
                style = MaterialTheme.typography.titleMedium,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.weight(1f))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
            ) {
                if (item.mediaType == MediaType.VIDEO && onCaptureFrame != null) {
                    CaptureFrameAction(
                        isCapturing = isCapturing,
                        onClick = onCaptureFrame,
                    )
                }
                if (onSharePlaybackPosition != null) {
                    SharePositionAction(onClick = onSharePlaybackPosition)
                }
                if (onShareMediaFile != null) {
                    ShareFileAction(onClick = onShareMediaFile)
                }
                if (onOpenMediaExternally != null) {
                    OpenExternallyAction(onClick = onOpenMediaExternally)
                }
            }
        }
        Spacer(Modifier.height(AppSpacing.tightGap))
        MediaInfoRow(
            label = stringResource(R.string.player_media_info_file_name),
            value = item.fileName,
        )
        MediaInfoRow(
            label = stringResource(R.string.player_media_info_type),
            value = if (item.mediaType == MediaType.VIDEO) {
                stringResource(R.string.player_media_info_type_video)
            } else {
                stringResource(R.string.player_media_info_type_audio)
            },
        )
        MediaInfoRow(
            label = stringResource(R.string.player_media_info_duration),
            value = formatDurationVerboseLocalized(
                if (durationMs > 0L) durationMs else item.durationMs
            ),
        )
        MediaInfoRow(
            label = stringResource(R.string.player_media_info_size),
            value = localizeUnknown(
                MediaInfoPolicy.formatFileSize(item.sizeBytes),
                unknownLabel,
            ),
        )
        if (item.relativePath.isNotBlank()) {
            MediaInfoRow(
                label = stringResource(R.string.player_media_info_relative_path),
                value = item.relativePath,
            )
        }
        MediaInfoRow(
            label = stringResource(R.string.player_media_info_progress),
            value = if (positionMs > 0L) {
                "${formatPlaybackTime(positionMs)} / ${formatPlaybackTime(if (durationMs > 0L) durationMs else item.durationMs)}"
            } else {
                stringResource(R.string.player_media_info_not_started)
            },
        )
        val techSummary = MediaInfoPolicy.formatTrackSummary(
            video = techInfo.video,
            audio = techInfo.audio,
        )
        if (item.mediaType == MediaType.VIDEO) {
            if (techSummary.videoLine != null || techInfo.tracksLoaded) {
                MediaInfoRow(
                    label = stringResource(R.string.player_media_info_video),
                    value = techSummary.videoLine?.let { localizeUnknown(it, unknownLabel) }
                        ?: unknownLabel,
                )
            }
            if (techSummary.audioLine != null || techInfo.tracksLoaded) {
                MediaInfoRow(
                    label = stringResource(R.string.player_media_info_audio),
                    value = techSummary.audioLine?.let { localizeUnknown(it, unknownLabel) }
                        ?: unknownLabel,
                )
            }
        } else if (techSummary.audioLine != null || techInfo.tracksLoaded) {
            MediaInfoRow(
                label = stringResource(R.string.player_media_info_audio),
                value = techSummary.audioLine?.let { localizeUnknown(it, unknownLabel) }
                    ?: unknownLabel,
            )
        }
    }
}

@Composable
private fun CaptureFrameAction(
    isCapturing: Boolean,
    onClick: () -> Unit,
) {
    val saveFrameLabel = stringResource(R.string.player_capture_save_frame)
    val label = if (isCapturing) {
        stringResource(R.string.player_capture_saving)
    } else {
        saveFrameLabel
    }
    val stateText = if (isCapturing) {
        stringResource(R.string.player_capture_state_saving)
    } else {
        stringResource(R.string.player_capture_state_ready)
    }
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(
                enabled = !isCapturing,
                role = Role.Button,
                onClickLabel = saveFrameLabel,
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = stateText
            }
            .padding(horizontal = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.PhotoCamera,
            contentDescription = null,
            tint = if (isCapturing) appColors.textTertiary else appColors.accent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(Spacing.s4))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (isCapturing) appColors.textTertiary else appColors.accent,
        )
    }
}

@Composable
private fun SharePositionAction(onClick: () -> Unit) {
    val label = stringResource(R.string.player_share_position)
    val stateText = stringResource(R.string.player_share_position_state)
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = stateText
            }
            .padding(horizontal = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = null,
            tint = appColors.accent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(Spacing.s4))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = appColors.accent,
        )
    }
}

@Composable
private fun ShareFileAction(onClick: () -> Unit) {
    val label = stringResource(R.string.player_share_file)
    val actionLabel = stringResource(R.string.player_share_media_file)
    val stateText = stringResource(R.string.player_share_file_state)
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(
                role = Role.Button,
                onClickLabel = actionLabel,
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = actionLabel
                stateDescription = stateText
            }
            .padding(horizontal = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = null,
            tint = appColors.accent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(Spacing.s4))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = appColors.accent,
        )
    }
}

@Composable
private fun OpenExternallyAction(onClick: () -> Unit) {
    val label = stringResource(R.string.player_open_externally)
    val stateText = stringResource(R.string.player_open_externally_state)
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = stateText
            }
            .padding(horizontal = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = appColors.accent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(Spacing.s4))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = appColors.accent,
        )
    }
}

@Composable
private fun MediaInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.s4)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = appColors.textTertiary,
            modifier = Modifier.width(72.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = appColors.textSecondary,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun localizeUnknown(value: String, unknownLabel: String): String =
    if (value == MediaInfoPolicy.UNKNOWN_LABEL) unknownLabel else value

@Composable
private fun formatDurationVerboseLocalized(durationMs: Long): String {
    if (durationMs <= 0L) return stringResource(R.string.player_media_info_unknown)
    val hours = durationMs / 3_600_000L
    val minutes = (durationMs % 3_600_000L) / 60_000L
    val seconds = (durationMs % 60_000L) / 1_000L
    val parts = mutableListOf<String>()
    if (hours > 0L) parts += stringResource(R.string.player_duration_hours, hours.toInt())
    if (minutes > 0L) parts += stringResource(R.string.player_duration_minutes, minutes.toInt())
    if (seconds > 0L || parts.isEmpty()) {
        parts += stringResource(R.string.player_duration_seconds, seconds.toInt())
    }
    return parts.joinToString(" ")
}
