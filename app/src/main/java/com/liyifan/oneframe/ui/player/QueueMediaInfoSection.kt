/*
[INPUT]: 依赖 Compose（Composable、foundation clickable/Arrangement/Column/ExperimentalLayoutApi/FlowRow/Row/Spacer/fillMaxWidth/height/heightIn/padding/size/width）、Material3（Icon、MaterialTheme、Text）、图标 OpenInNew/PhotoCamera/Share、语义（Role、contentDescription、paneTitle、semantics、stateDescription）、data.MediaItemEntity、domain（MediaInfoPolicy、MediaType）、ui.formatPlaybackTime、ui.theme（AppSpacing、Spacing、appColors、tabular）
[OUTPUT]: 导出 internal 可组合 MediaInfoSection 与文件内私有 MediaInfoRow、CaptureFrameAction、SharePositionAction、ShareFileAction、OpenExternallyAction
[POS]: ui/player 队列弹层的当前媒体信息区：标题行 FlowRow 操作区（视频时「保存当前画面」、始终「分享播放时间点」「分享文件」「用其他应用打开」48dp 按钮，含 contentDescription/stateDescription），以及文件名/类型/时长/大小/相对路径/播放进度与经 MediaInfoPolicy 格式化的画面/声音技术信息行；由 QueueSheetContent 在存在当前项时调用。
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { paneTitle = "当前媒体信息" },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "媒体信息",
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
        MediaInfoRow(label = "文件名", value = item.fileName)
        MediaInfoRow(
            label = "类型",
            value = if (item.mediaType == MediaType.VIDEO) "视频" else "音频",
        )
        MediaInfoRow(
            label = "时长",
            value = MediaInfoPolicy.formatDurationVerbose(
                if (durationMs > 0L) durationMs else item.durationMs
            ),
        )
        MediaInfoRow(label = "大小", value = MediaInfoPolicy.formatFileSize(item.sizeBytes))
        if (item.relativePath.isNotBlank()) {
            MediaInfoRow(label = "相对路径", value = item.relativePath)
        }
        MediaInfoRow(
            label = "播放进度",
            value = if (positionMs > 0L) {
                "${formatPlaybackTime(positionMs)} / ${formatPlaybackTime(if (durationMs > 0L) durationMs else item.durationMs)}"
            } else {
                "未开始"
            },
        )
        val techSummary = MediaInfoPolicy.formatTrackSummary(
            video = techInfo.video,
            audio = techInfo.audio,
        )
        if (item.mediaType == MediaType.VIDEO) {
            if (techSummary.videoLine != null || techInfo.tracksLoaded) {
                MediaInfoRow(
                    label = "画面",
                    value = techSummary.videoLine ?: MediaInfoPolicy.UNKNOWN_LABEL,
                )
            }
            if (techSummary.audioLine != null || techInfo.tracksLoaded) {
                MediaInfoRow(
                    label = "声音",
                    value = techSummary.audioLine ?: MediaInfoPolicy.UNKNOWN_LABEL,
                )
            }
        } else if (techSummary.audioLine != null || techInfo.tracksLoaded) {
            MediaInfoRow(
                label = "声音",
                value = techSummary.audioLine ?: MediaInfoPolicy.UNKNOWN_LABEL,
            )
        }
    }
}

@Composable
private fun CaptureFrameAction(
    isCapturing: Boolean,
    onClick: () -> Unit,
) {
    val label = if (isCapturing) "保存中…" else "保存当前画面"
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(
                enabled = !isCapturing,
                role = Role.Button,
                onClickLabel = "保存当前画面",
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = if (isCapturing) "正在保存截图" else "可保存截图"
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
    val label = "分享播放时间点"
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
                stateDescription = "分享当前播放时间点与进度"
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
    val label = "分享文件"
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(
                role = Role.Button,
                onClickLabel = "分享媒体文件",
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "分享媒体文件"
                stateDescription = "通过其他应用分享当前媒体文件"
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
    val label = "用其他应用打开"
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
                stateDescription = "使用其他应用打开当前媒体"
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
