/*
[INPUT]: 依赖 Compose（Composable、foundation clickable/Arrangement/Column/ExperimentalLayoutApi/FlowRow/Row/Spacer/fillMaxWidth/height/heightIn/padding/size/width）、Material3（Icon、MaterialTheme、Text）、图标 AutoMirrored ArrowBack/ArrowForward/OpenInNew、PhotoCamera/Share/StopCircle/Videocam、语义（Role、contentDescription、heading、semantics、stateDescription）、ui.res.stringResource、同包 seekPressRepeat 长按连续触发、data.MediaItemEntity、domain（MediaInfoPolicy、MediaType、TrackFormatSelection）、ui.formatPlaybackTime、ui.theme（AppSpacing、Spacing、appColors、tabular）、R.string.player_* 与 player_channel_* 资源
[OUTPUT]: 导出 internal 可组合 MediaInfoSection（含 onStepFrame 逐帧步进回调，默认 null）与文件内私有 MediaInfoRow、ScreenRecordingAction、CaptureFrameAction、FrameStepAction、SharePositionAction、ShareFileAction、OpenExternallyAction
[POS]: ui/player 当前媒体信息区：标题行「媒体信息」带 heading 语义（不再用 paneTitle 标记子区块），FlowRow 操作区包含录制屏幕（视频时显示）、保存当前画面、逐帧步进（长按连续）、分享时间点、文件分享/链接分享与外部打开/浏览器打开（按 URI scheme 经 PlayerMediaSharePolicy 选择文案）；显示文件名/类型/时长/大小/相对路径/播放进度与本地化的画面/声音技术信息；可嵌入 PlayerSettingsSheetContent 折叠区（showTitle/showActions=false）。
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FileNameEllipsisPolicy
import com.liyifan.oneframe.domain.MediaInfoPolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.TrackFormatSelection
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.theme.AppComponentTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MediaInfoSection(
    item: MediaItemEntity,
    positionMs: Long,
    durationMs: Long,
    techInfo: PlayerTechInfoState = PlayerTechInfoState(),
    isRecording: Boolean = false,
    onToggleScreenRecording: (() -> Unit)? = null,
    isCapturing: Boolean = false,
    onCaptureFrame: (() -> Unit)? = null,
    onStepFrame: ((Int) -> Unit)? = null,
    onSharePlaybackPosition: (() -> Unit)? = null,
    onShareMediaFile: (() -> Unit)? = null,
    onOpenMediaExternally: (() -> Unit)? = null,
    showTitle: Boolean = true,
    showActions: Boolean = true,
) {
    val unknownLabel = stringResource(R.string.player_media_info_unknown)
    val networkMedia = PlayerMediaSharePolicy.isNetworkMediaUri(item.uri)
    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (showTitle || showActions) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showTitle) {
            Text(
                text = stringResource(R.string.player_media_info_title),
                style = MaterialTheme.typography.titleMedium,
                color = appColors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            }
            Spacer(Modifier.weight(1f))
            if (showActions) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
            ) {
                if (onToggleScreenRecording != null) {
                    ScreenRecordingAction(
                        isRecording = isRecording,
                        onClick = onToggleScreenRecording,
                    )
                }
                if (item.mediaType == MediaType.VIDEO && onCaptureFrame != null) {
                    CaptureFrameAction(
                        isCapturing = isCapturing,
                        onClick = onCaptureFrame,
                    )
                }
                if (item.mediaType == MediaType.VIDEO && onStepFrame != null) {
                    FrameStepAction(forward = false, onClick = { onStepFrame(-1) })
                    FrameStepAction(forward = true, onClick = { onStepFrame(1) })
                }
                if (onSharePlaybackPosition != null) {
                    SharePositionAction(onClick = onSharePlaybackPosition)
                }
                if (onShareMediaFile != null) {
                    ShareFileAction(networkMedia = networkMedia, onClick = onShareMediaFile)
                }
                if (onOpenMediaExternally != null) {
                    OpenExternallyAction(networkMedia = networkMedia, onClick = onOpenMediaExternally)
                }
            }
            }
        }
        }
        Spacer(Modifier.height(AppSpacing.tightGap))
        MediaInfoRow(
            label = stringResource(R.string.player_media_info_file_name),
            value = FileNameEllipsisPolicy.ellipsizeMiddle(item.fileName),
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
                value = FileNameEllipsisPolicy.ellipsizeMiddle(item.relativePath, maxCodePoints = 56),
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
        val videoTechLine = techInfo.video?.let {
            MediaInfoPolicy.formatVideoTechLine(it.width, it.height, it.mimeType, it.bitrateBps)
        }
        val audioTechLine = localizedAudioTechLine(techInfo.audio)
        if (item.mediaType == MediaType.VIDEO) {
            if (videoTechLine != null || techInfo.tracksLoaded) {
                MediaInfoRow(
                    label = stringResource(R.string.player_media_info_video),
                    value = videoTechLine?.let { localizeUnknown(it, unknownLabel) }
                        ?: unknownLabel,
                )
            }
            if (audioTechLine != null || techInfo.tracksLoaded) {
                MediaInfoRow(
                    label = stringResource(R.string.player_media_info_audio),
                    value = audioTechLine?.let { localizeUnknown(it, unknownLabel) }
                        ?: unknownLabel,
                )
            }
        } else if (audioTechLine != null || techInfo.tracksLoaded) {
            MediaInfoRow(
                label = stringResource(R.string.player_media_info_audio),
                value = audioTechLine?.let { localizeUnknown(it, unknownLabel) }
                    ?: unknownLabel,
            )
        }
    }
}

@Composable
private fun ScreenRecordingAction(
    isRecording: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(
        if (isRecording) R.string.player_stop_record_screen else R.string.player_record_screen,
    )
    val stateText = stringResource(
        if (isRecording) {
            R.string.player_record_screen_state_recording
        } else {
            R.string.player_record_screen_state_idle
        },
    )
    val tint = if (isRecording) appColors.error else appColors.accent
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            )
            .heightIn(min = AppComponentTokens.TouchTarget)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = stateText
            }
            .padding(horizontal = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isRecording) AppIcons.StopCircle else AppIcons.Videocam,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(AppIconSize.s20),
        )
        Spacer(Modifier.width(Spacing.s4))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = tint,
        )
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
            .heightIn(min = AppComponentTokens.TouchTarget)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = stateText
            }
            .padding(horizontal = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.PhotoCamera,
            contentDescription = null,
            tint = if (isCapturing) appColors.textTertiary else appColors.accent,
            modifier = Modifier.size(AppIconSize.s20),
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
private fun FrameStepAction(
    forward: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(
        if (forward) R.string.player_frame_next else R.string.player_frame_previous,
    )
    val stateText = stringResource(
        if (forward) R.string.player_frame_next_state else R.string.player_frame_previous_state,
    )
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .seekPressRepeat(onClickLabel = label, onClick = onClick)
            .heightIn(min = AppComponentTokens.TouchTarget)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = stateText
            }
            .padding(horizontal = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (forward) {
                AppIcons.ArrowForward
            } else {
                AppIcons.ArrowBack
            },
            contentDescription = null,
            tint = appColors.accent,
            modifier = Modifier.size(AppIconSize.s20),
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
            .heightIn(min = AppComponentTokens.TouchTarget)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = stateText
            }
            .padding(horizontal = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.Share,
            contentDescription = null,
            tint = appColors.accent,
            modifier = Modifier.size(AppIconSize.s20),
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
private fun ShareFileAction(networkMedia: Boolean, onClick: () -> Unit) {
    val label = stringResource(
        if (networkMedia) R.string.player_share_link else R.string.player_share_file,
    )
    val actionLabel = if (networkMedia) {
        label
    } else {
        stringResource(R.string.player_share_media_file)
    }
    val stateText = stringResource(
        if (networkMedia) R.string.player_share_link_state else R.string.player_share_file_state,
    )
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(
                role = Role.Button,
                onClickLabel = actionLabel,
                onClick = onClick,
            )
            .heightIn(min = AppComponentTokens.TouchTarget)
            .semantics(mergeDescendants = true) {
                contentDescription = actionLabel
                stateDescription = stateText
            }
            .padding(horizontal = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.Share,
            contentDescription = null,
            tint = appColors.accent,
            modifier = Modifier.size(AppIconSize.s20),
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
private fun OpenExternallyAction(networkMedia: Boolean, onClick: () -> Unit) {
    val label = stringResource(
        if (networkMedia) R.string.player_open_in_browser else R.string.player_open_externally,
    )
    val stateText = stringResource(
        if (networkMedia) {
            R.string.player_open_in_browser_state
        } else {
            R.string.player_open_externally_state
        },
    )
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            )
            .heightIn(min = AppComponentTokens.TouchTarget)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = stateText
            }
            .padding(horizontal = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.OpenInNew,
            contentDescription = null,
            tint = appColors.accent,
            modifier = Modifier.size(AppIconSize.s20),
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
            modifier = Modifier.width(Spacing.s72),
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
private fun localizedAudioTechLine(audio: TrackFormatSelection?): String? {
    if (audio == null) return null
    val channelLabel = if (audio.channelCount > 0) {
        localizedChannelLabel(audio.channelCount)
    } else {
        null
    }
    val parts = buildList {
        audio.mimeType?.takeIf { it.isNotBlank() }?.let { add(MediaInfoPolicy.codecLabel(it)) }
        if (channelLabel != null) add(channelLabel)
        if (audio.sampleRateHz > 0) add(MediaInfoPolicy.formatSampleRate(audio.sampleRateHz))
        if (audio.bitrateBps > 0L) add(MediaInfoPolicy.formatBitrate(audio.bitrateBps))
    }
    return parts.joinToString(" · ").ifEmpty { MediaInfoPolicy.UNKNOWN_LABEL }
}

@Composable
private fun localizedChannelLabel(channelCount: Int): String = when {
    channelCount <= 0 -> MediaInfoPolicy.UNKNOWN_LABEL
    channelCount == 1 -> stringResource(R.string.player_channel_mono)
    channelCount == 2 -> stringResource(R.string.player_channel_stereo)
    else -> stringResource(R.string.player_channel_count, channelCount)
}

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
