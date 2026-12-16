/*
[INPUT]: 依赖 Compose Material3（Icon、MaterialTheme、Text）、foundation FlowRow/LazyColumn/itemsIndexed/clickable/verticalScroll/rememberScrollState、图标 OpenInNew/PhotoCamera/Share、ui.components.ChoiceChip、ui.formatDuration/formatPlaybackTime、data.MediaItemEntity、domain（AbRepeatPolicy、AbRepeatState、AbRepeatError、MediaInfoPolicy、MediaType、RepeatMode）与同包 PlayerSheetCommon.SheetTextAction、PlayerTechInfoState
[OUTPUT]: 导出 QueueSheetContent（播放队列弹层内容，含 shuffleEnabled/onShuffleToggle 参数）与文件内私有 AbRepeatSection、MediaInfoSection、MediaInfoRow、abRepeatErrorLabel、CaptureFrameAction、SharePositionAction、ShareFileAction、OpenExternallyAction、QueueItemRow
[POS]: ui/player 弹层集合的播放队列层。可整体纵向滚动，显示同目录同类型条目数（随机播放开启时追加「随机播放中」）、循环模式与随机播放 ChoiceChip、A-B 循环控制区（A/B 点时间、当前位置、设为 A/B 点、清除循环、B 点非法内联提示）、当前媒体信息区（操作 FlowRow 在视频时提供 48dp「保存当前画面」按钮、始终提供 48dp「分享播放时间点」「分享文件」「用其他应用打开」按钮，含 contentDescription/stateDescription；文件名/类型/时长/大小/相对路径/播放进度，以及轨道就绪后经 MediaInfoPolicy 格式化的「画面」「声音」技术信息行）与最高 240dp 的条目列表，当前项强调色高亮并标记「正在播放」；随机播放 ChoiceChip 带「随机播放」contentDescription 与开启/关闭 stateDescription。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AbRepeatError
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.domain.MediaInfoPolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.RepeatMode
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.formatPlaybackTime
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QueueSheetContent(
    items: List<MediaItemEntity>,
    currentMediaId: Long,
    repeatMode: RepeatMode,
    onRepeatModeChange: (RepeatMode) -> Unit,
    shuffleEnabled: Boolean = false,
    onShuffleToggle: () -> Unit = {},
    onSelectIndex: (Int) -> Unit,
    abRepeatState: AbRepeatState = AbRepeatPolicy.start(),
    currentPositionMs: Long = 0L,
    durationMs: Long = 0L,
    onSetA: () -> Unit = {},
    onSetB: () -> Unit = {},
    onClearAb: () -> Unit = {},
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
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(
                start = AppSpacing.sheetHorizontal,
                end = AppSpacing.sheetHorizontal,
                bottom = AppSpacing.sheetBottom,
            ),
    ) {
        Text(
            text = "播放队列",
            style = MaterialTheme.typography.titleLarge,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = if (shuffleEnabled) {
                "同目录同类型 · 共 ${items.size} 个 · 随机播放中"
            } else {
                "同目录同类型 · 共 ${items.size} 个"
            },
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        ) {
            RepeatMode.entries.forEach { mode ->
                ChoiceChip(
                    text = mode.labelZh,
                    selected = mode == repeatMode,
                    onClick = { onRepeatModeChange(mode) },
                )
            }
            ChoiceChip(
                text = "随机播放",
                selected = shuffleEnabled,
                onClick = onShuffleToggle,
                modifier = Modifier.semantics {
                    contentDescription = "随机播放"
                    stateDescription = if (shuffleEnabled) "已开启随机播放" else "未开启随机播放"
                },
            )
        }
        Spacer(Modifier.height(AppSpacing.sectionGap))
        AbRepeatSection(
            state = abRepeatState,
            currentPositionMs = currentPositionMs,
            durationMs = durationMs,
            onSetA = onSetA,
            onSetB = onSetB,
            onClearAb = onClearAb,
        )
        Spacer(Modifier.height(AppSpacing.sectionGap))
        val currentItem = items.firstOrNull { it.id == currentMediaId }
        if (currentItem != null) {
            MediaInfoSection(
                item = currentItem,
                positionMs = currentPositionMs,
                durationMs = durationMs,
                techInfo = techInfo,
                isCapturing = isCapturing,
                onCaptureFrame = onCaptureFrame,
                onSharePlaybackPosition = onSharePlaybackPosition,
                onShareMediaFile = onShareMediaFile,
                onOpenMediaExternally = onOpenMediaExternally,
            )
            Spacer(Modifier.height(AppSpacing.sectionGap))
        }
        if (items.isEmpty()) {
            Text(
                text = "当前队列为空",
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
            ) {
                itemsIndexed(items) { index, queueItem ->
                    QueueItemRow(
                        title = queueItem.title,
                        durationMs = queueItem.durationMs,
                        isCurrent = queueItem.id == currentMediaId,
                        onClick = { onSelectIndex(index) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AbRepeatSection(
    state: AbRepeatState,
    currentPositionMs: Long,
    durationMs: Long,
    onSetA: () -> Unit,
    onSetB: () -> Unit,
    onClearAb: () -> Unit,
) {
    val formatter: (Long) -> String = ::formatPlaybackTime
    val knownDuration = durationMs.takeIf { it > 0L }
    var attemptedB by remember(state.aMs) { mutableStateOf(false) }
    val pendingError = if (attemptedB && state.aMs != null && state.bMs == null) {
        AbRepeatPolicy.validateB(state, currentPositionMs, knownDuration)
    } else {
        null
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "A-B 循环",
            style = MaterialTheme.typography.titleMedium,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = "选择片段后将循环播放 A 到 B 之间内容",
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "A 点 ${AbRepeatPolicy.formatPoint(state.aMs, formatter)}",
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = if (state.aMs != null) appColors.accent else appColors.textSecondary,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "B 点 ${AbRepeatPolicy.formatPoint(state.bMs, formatter)}",
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = if (state.bMs != null) appColors.accent else appColors.textSecondary,
            )
        }
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = "当前位置 ${formatPlaybackTime(currentPositionMs)}",
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = appColors.textTertiary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
            verticalArrangement = Arrangement.spacedBy(Spacing.s4),
        ) {
            SheetTextAction(
                text = "设为 A 点",
                enabled = true,
                onClick = onSetA,
            )
            SheetTextAction(
                text = "设为 B 点",
                enabled = state.aMs != null,
                onClick = {
                    attemptedB = true
                    onSetB()
                },
            )
            SheetTextAction(
                text = "清除循环",
                enabled = state.aMs != null || state.bMs != null,
                onClick = onClearAb,
            )
        }
        if (pendingError != null) {
            Text(
                text = abRepeatErrorLabel(pendingError),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.error,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MediaInfoSection(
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

private fun abRepeatErrorLabel(error: AbRepeatError): String = when (error) {
    AbRepeatError.NO_A_POINT -> "请先设置 A 点"
    AbRepeatError.INVALID_POSITION -> "当前位置无效"
    AbRepeatError.EXCEEDS_DURATION -> "B 点超出媒体时长"
    AbRepeatError.TOO_CLOSE_TO_A -> "B 点需距 A 点至少 1 秒"
}

@Composable
private fun QueueItemRow(
    title: String,
    durationMs: Long,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(if (isCurrent) appColors.accentContainer else Color.Transparent)
            .clickable(
                role = Role.Button,
                onClickLabel = "播放此条",
                onClick = onClick,
            )
            .heightIn(min = 52.dp)
            .padding(horizontal = Spacing.s8, vertical = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isCurrent) appColors.accent else appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isCurrent) {
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = "正在播放",
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.accent,
                )
            }
        }
        Spacer(Modifier.width(Spacing.s8))
        Text(
            text = formatDuration(durationMs),
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = if (isCurrent) appColors.accent else appColors.textSecondary,
        )
    }
}
