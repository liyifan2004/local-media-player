/*
[INPUT]: 依赖 Compose foundation（clickable、toggleable、布局、FlowRow、clip）、Material3（Icon、MaterialTheme、Surface、Text、HorizontalDivider）、runtime（Composable、remember、mutableStateOf）、ui.res.stringResource、ui.semantics（semantics、stateDescription）、R.string.player_settings_* 与 player_* 资源；依赖 data.MediaItemEntity、domain（AbRepeatState、MediaType）、ui.components（AppTooltip、rememberTelevisionDevice）、ui.theme（AppIcons、AppIconSize、AppComponentTokens、AppSpacing、Spacing、appColors）与同包 AbRepeatSection、MediaInfoSection、PlayerResizeModes、PlayerTechInfoState、isExternalMediaId
[OUTPUT]: 导出 PlayerSettingsSheetContent（可选 positionMsProvider/durationMsProvider/timerLabelProvider 延迟读取）与 PlayerSettingsRow（播放器内“设置”弹层内容：画面比例/亮度/定时/音轨字幕/队列/标签/打开目录/全局设置、媒体工具与可折叠媒体信息，仅在设置开启时显示 A-B 循环；位置/时长与定时文案经叶子组件读取）
[POS]: ui/player 的播放器进阶设置弹层。PlayerSheetsHost 在点击播放页右上角设置图标时挂载；屏幕主界面只保留音量/倍速/锁定/小窗核心按钮，其余进阶功能与低频操作统一收纳到此弹层；全部带名称与长按说明；工具芯片最小高度引用 AppComponentTokens.ChipMinHeight（48dp）；TV 设备隐藏录制屏幕、分享时间点、分享文件与用其他应用打开入口；外部临时媒体在画面卡片下显示不写入媒体库的说明；媒体信息标题行是唯一可操作节点，使用 toggleable 与 stateDescription 表达展开/收起状态，标题优先显示 item.title。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.ui.components.AppTooltip
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.AppList

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerSettingsSheetContent(
    item: MediaItemEntity,
    isVideo: Boolean,
    positionMs: Long,
    durationMs: Long,
    resizeLabel: String,
    brightnessValue: Float,
    timerLabel: String?,
    abRepeatEnabled: Boolean,
    abRepeatState: AbRepeatState,
    techInfo: PlayerTechInfoState = PlayerTechInfoState(),
    onCycleResize: () -> Unit = {},
    onBrightnessClick: () -> Unit = {},
    onTimerClick: () -> Unit = {},
    onTracksClick: () -> Unit = {},
    onQueueClick: () -> Unit = {},
    onTagsClick: (() -> Unit)? = null,
    onOpenDirectory: (() -> Unit)? = null,
    onOpenGlobalSettings: (() -> Unit)? = null,
    onSetAbA: () -> Unit = {},
    onSetAbB: () -> Unit = {},
    onClearAb: () -> Unit = {},
    isRecording: Boolean = false,
    onToggleScreenRecording: (() -> Unit)? = null,
    isCapturing: Boolean = false,
    onCaptureFrame: (() -> Unit)? = null,
    onStepFrame: ((Int) -> Unit)? = null,
    onSharePlaybackPosition: (() -> Unit)? = null,
    onShareMediaFile: (() -> Unit)? = null,
    onOpenMediaExternally: (() -> Unit)? = null,
    positionMsProvider: (() -> Long)? = null,
    durationMsProvider: (() -> Long)? = null,
    timerLabelProvider: (() -> String?)? = null,
) {
    val livePositionMs: () -> Long = positionMsProvider ?: { positionMs }
    val liveDurationMs: () -> Long = durationMsProvider ?: { durationMs }
    val liveTimerLabel: () -> String? = timerLabelProvider ?: { timerLabel }
    val televisionUi = rememberTelevisionDevice()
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
            text = stringResource(R.string.player_settings_title),
            style = MaterialTheme.typography.titleLarge,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))

        SettingsSectionLabel(stringResource(R.string.player_settings_section_picture))
        SettingsCard {
            PlayerSettingsRow(
                icon = AppIcons.AspectRatio,
                title = stringResource(R.string.player_settings_resize),
                value = resizeLabel,
                hint = stringResource(R.string.player_settings_resize_hint),
                onClick = onCycleResize,
            )
            SettingsDivider()
            PlayerSettingsRow(
                icon = AppIcons.WbSunny,
                title = stringResource(R.string.player_settings_brightness),
                value = formatBrightnessPercent(brightnessValue),
                hint = stringResource(R.string.player_settings_brightness_hint),
                onClick = onBrightnessClick,
            )
            SettingsDivider()
            SettingsTimerRow(
                timerLabel = liveTimerLabel,
                onClick = onTimerClick,
            )
            SettingsDivider()
            PlayerSettingsRow(
                icon = AppIcons.Subtitles,
                title = stringResource(R.string.player_settings_tracks),
                hint = stringResource(R.string.player_settings_tracks_hint),
                onClick = onTracksClick,
            )
            SettingsDivider()
            PlayerSettingsRow(
                icon = AppIcons.QueueMusic,
                title = stringResource(R.string.player_settings_queue),
                hint = stringResource(R.string.player_settings_queue_hint),
                onClick = onQueueClick,
            )
            if (onTagsClick != null) {
                SettingsDivider()
                PlayerSettingsRow(
                    icon = AppIcons.Sell,
                    title = stringResource(R.string.player_settings_tags),
                    value = stringResource(R.string.player_settings_tags_value),
                    hint = stringResource(R.string.player_settings_tags_hint),
                    onClick = onTagsClick,
                )
            }
            if (onOpenDirectory != null) {
                SettingsDivider()
                PlayerSettingsRow(
                    icon = AppIcons.FolderOpen,
                    title = stringResource(R.string.player_settings_open_directory),
                    hint = stringResource(R.string.player_settings_open_directory_hint),
                    onClick = onOpenDirectory,
                )
            }
        }
        if (isExternalMediaId(item.id)) {
            Spacer(Modifier.height(Spacing.s8))
            Text(
                text = stringResource(R.string.player_settings_temp_media_note),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }

        val showCapture = isVideo && onCaptureFrame != null
        val showFrameStep = isVideo && onStepFrame != null
        val showScreenRecording = !televisionUi && onToggleScreenRecording != null
        val showSharePosition = !televisionUi && onSharePlaybackPosition != null
        val showShareFile = !televisionUi && onShareMediaFile != null
        val showOpenExternal = !televisionUi && onOpenMediaExternally != null
        val hasTools = showCapture || showFrameStep || showScreenRecording ||
            showSharePosition || showShareFile || showOpenExternal
        if (hasTools) {
            Spacer(Modifier.height(AppSpacing.sectionGap))
            SettingsSectionLabel(stringResource(R.string.player_settings_section_tools))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            ) {
                if (showCapture) {
                    PlayerToolChip(
                        icon = AppIcons.PhotoCamera,
                        label = stringResource(
                            if (isCapturing) R.string.player_capture_saving else R.string.player_settings_capture,
                        ),
                        enabled = !isCapturing,
                        onClick = { onCaptureFrame?.invoke() },
                    )
                }
                if (showFrameStep) {
                    PlayerToolChip(
                        icon = AppIcons.ArrowBack,
                        label = stringResource(R.string.player_settings_frame_previous),
                        onClick = { onStepFrame?.invoke(-1) },
                    )
                    PlayerToolChip(
                        icon = AppIcons.ArrowForward,
                        label = stringResource(R.string.player_settings_frame_next),
                        onClick = { onStepFrame?.invoke(1) },
                    )
                }
                if (showScreenRecording) {
                    PlayerToolChip(
                        icon = if (isRecording) AppIcons.StopCircle else AppIcons.Videocam,
                        label = stringResource(
                            if (isRecording) R.string.player_settings_stop_record else R.string.player_settings_record,
                        ),
                        onClick = { onToggleScreenRecording?.invoke() },
                    )
                }
                if (showSharePosition) {
                    PlayerToolChip(
                        icon = AppIcons.Share,
                        label = stringResource(R.string.player_settings_share_position),
                        onClick = { onSharePlaybackPosition?.invoke() },
                    )
                }
                if (showShareFile) {
                    PlayerToolChip(
                        icon = AppIcons.Share,
                        label = stringResource(R.string.player_settings_share_file),
                        onClick = { onShareMediaFile?.invoke() },
                    )
                }
                if (showOpenExternal) {
                    PlayerToolChip(
                        icon = AppIcons.OpenInNew,
                        label = stringResource(R.string.player_settings_open_external),
                        onClick = { onOpenMediaExternally?.invoke() },
                    )
                }
            }
        }

        Spacer(Modifier.height(AppSpacing.sectionGap))
        SettingsSectionLabel(stringResource(R.string.player_settings_section_info))
        SettingsCard {
            var infoExpanded by remember { mutableStateOf(false) }
            val infoStateDescription = stringResource(
                if (infoExpanded) {
                    R.string.player_settings_media_info_expanded
                } else {
                    R.string.player_settings_media_info_collapsed
                },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .toggleable(
                        value = infoExpanded,
                        role = Role.Button,
                        onValueChange = { infoExpanded = it },
                    )
                    .semantics { stateDescription = infoStateDescription }
                    .padding(vertical = Spacing.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.title.ifBlank { item.fileName },
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = AppIcons.Info,
                    contentDescription = null,
                    tint = appColors.textSecondary,
                    modifier = Modifier.size(AppIconSize.s20),
                )
            }
            if (infoExpanded) {
                HorizontalDivider(color = appColors.borderSubtle)
                Spacer(Modifier.height(Spacing.s8))
                SettingsMediaInfoSection(
                    item = item,
                    positionMs = livePositionMs,
                    durationMs = liveDurationMs,
                    techInfo = techInfo,
                )
            }
        }

        if (abRepeatEnabled) {
            Spacer(Modifier.height(AppSpacing.sectionGap))
            SettingsCard {
                SettingsAbRepeatSection(
                    state = abRepeatState,
                    positionMs = livePositionMs,
                    durationMs = liveDurationMs,
                    onSetA = onSetAbA,
                    onSetB = onSetAbB,
                    onClearAb = onClearAb,
                )
            }
        }

        if (onOpenGlobalSettings != null) {
            Spacer(Modifier.height(AppSpacing.sectionGap))
            SettingsCard {
                PlayerSettingsRow(
                    icon = AppIcons.Settings,
                    title = stringResource(R.string.player_settings_global),
                    hint = stringResource(R.string.player_settings_global_hint),
                    onClick = onOpenGlobalSettings,
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = appColors.textSecondary,
        modifier = Modifier.padding(bottom = Spacing.s8),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = appColors.surfaceElevated,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s4)) {
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = appColors.borderSubtle)
}

@Composable
private fun PlayerSettingsRow(
    icon: ImageVector,
    title: String,
    hint: String,
    onClick: () -> Unit,
    value: String? = null,
) {
    AppTooltip(label = title, description = hint) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppList.rowMinHeight)
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier.size(AppIconSize.s20),
            )
            Spacer(Modifier.width(AppSpacing.inlineGap))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (!value.isNullOrBlank()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = appColors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(Spacing.s4))
            }
            val isRtl = androidx.compose.ui.platform.LocalLayoutDirection.current ==
                androidx.compose.ui.unit.LayoutDirection.Rtl
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = appColors.textTertiary,
                modifier = Modifier
                    .size(AppIconSize.s18)
                    .scale(scaleX = if (isRtl) -1f else 1f, scaleY = 1f),
            )
        }
    }
}

@Composable
private fun PlayerToolChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    AppTooltip(label = label) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = MaterialTheme.shapes.small,
            color = appColors.surfaceElevated,
            contentColor = if (enabled) appColors.textPrimary else appColors.textTertiary,
            border = BorderStroke(1.dp, appColors.controlBorder),
            modifier = Modifier.heightIn(min = AppComponentTokens.ChipMinHeight),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(AppIconSize.s18),
                )
                Spacer(Modifier.width(Spacing.s4))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun SettingsTimerRow(
    timerLabel: () -> String?,
    onClick: () -> Unit,
) {
    val label = timerLabel()
    PlayerSettingsRow(
        icon = AppIcons.Timer,
        title = stringResource(R.string.player_settings_timer),
        value = label ?: stringResource(R.string.player_settings_mode_off),
        hint = stringResource(R.string.player_settings_timer_hint),
        onClick = onClick,
    )
}

@Composable
private fun SettingsMediaInfoSection(
    item: MediaItemEntity,
    positionMs: () -> Long,
    durationMs: () -> Long,
    techInfo: PlayerTechInfoState,
) {
    val currentPositionMs = positionMs()
    val totalDurationMs = durationMs()
    MediaInfoSection(
        item = item,
        positionMs = currentPositionMs,
        durationMs = totalDurationMs,
        techInfo = techInfo,
        showTitle = false,
        showActions = false,
    )
}

@Composable
private fun SettingsAbRepeatSection(
    state: AbRepeatState,
    positionMs: () -> Long,
    durationMs: () -> Long,
    onSetA: () -> Unit,
    onSetB: () -> Unit,
    onClearAb: () -> Unit,
) {
    val currentPositionMs = positionMs()
    val totalDurationMs = durationMs()
    AbRepeatSection(
        state = state,
        currentPositionMs = currentPositionMs,
        durationMs = totalDurationMs,
        onSetA = onSetA,
        onSetB = onSetB,
        onClearAb = onClearAb,
    )
}
