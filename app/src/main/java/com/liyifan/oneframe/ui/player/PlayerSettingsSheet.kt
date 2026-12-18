/*
[INPUT]: 依赖 Compose foundation（clickable、布局、IntrinsicSize、clip）、Material3（ButtonDefaults、Icon、MaterialTheme、Text、HorizontalDivider）、runtime（Composable、getValue、mutableStateOf、remember、setValue、saveable.rememberSaveable）、ui.res.stringResource、ui.semantics（heading、onClick、semantics、stateDescription）、R.string.player_settings_* 与 player_* 资源；依赖 data.MediaItemEntity、domain（AbRepeatState、MediaType）、ui.components（AppDropdownMenu、AppDropdownMenuItem、AppTextButton、AppTooltip、rememberTelevisionDevice）、ui.focus（FocusRequester、focusRequester）、ui.settings.SettingsCard、ui.theme（AppIcons、AppIconSize、AppComponentTokens、AppSpacing、Spacing、appColors、tabular）与同包 AbRepeatSection、MediaInfoSection、PlayerResizeModes、PlayerTechInfoState、isExternalMediaId
[OUTPUT]: 导出 PlayerSettingsSheetContent（可选 positionMsProvider/durationMsProvider/timerLabelProvider 延迟读取；画面比例经 resizeIndex 与 onSelectResize 驱动下拉选择）、PlayerSettingsRow、共享分区标题 PlayerSheetSectionTitle、PLAYER_TOOL_GRID_COLUMNS 与纯规则 playerToolGridRows/playerToolGridRowsByGroup
[POS]: ui/player 的播放器进阶设置弹层。PlayerSettingsSheetHost 在点击设置图标时挂载；主画面仅保留音量/倍速/锁定/小窗核心按钮；复用全局 SettingsCard（轻量包装注入紧凑内边距）与 AppTextButton 无边框 tonal 工具按钮（surfaceElevated 底色、textPrimary 内容色、48dp 高度），删除私有卡片与描边按钮分叉；媒体工具区按功能成组（逐帧上一帧/下一帧、保存画面/录制屏幕、分享时间点/分享文件成对，外链单独成组）经 playerToolGridRowsByGroup 与 playerToolGridRows 切成每行 2 列等宽网格（IntrinsicSize.Max + weight(1f) + fillMaxHeight），末行不足以等宽 Spacer 占位保持列宽一致，320dp 窄屏与 200% 字号下标签自动换行由 heightIn 撑高不截断；工具芯片保留可见文字名称、onClickLabel、录制 stateDescription 与 AppTooltip；普通设置入口行图标统一用 textSecondary，accent 仅留给激活/选中态；标题与各分区标签带 heading 语义并经共享 PlayerSheetSectionTitle 统一字号；画面比例行仅视频媒体显示（经 shouldShowPlayerResizeSetting），音频媒体隐藏该行与分隔线；视频时该行为同页下拉选择器：点击行展开 AppDropdownMenu 列出适应屏幕/铺满裁剪/拉伸填充并用 Check（accent 着色 + 「已选中」描述）与 accent 文本标记当前项，行尾箭头旋转为下拉语义，关闭后经 returnFocusRequester 归还触发焦点，显示当前值并通过 onSelectResize 直接选择下标；底部安全区由宿主 ModalBottomSheet 的 appSheetWindowInsets 统一提供，内容不再叠加 navigationBarsPadding；TV 设备与音频媒体隐藏录制屏幕，TV 还隐藏分享时间点/文件与用其他应用打开；网络直链经 PlayerMediaSharePolicy 将工具文案切为「分享链接 / 在浏览器中打开」；外部临时媒体显示不写入媒体库说明；媒体信息标题行与设置入口行点击经 rememberAppFocusIndicationForShape 按 small 形状推导焦点环，以 onClickLabel(player_settings_media_info_toggle) 与 stateDescription 表达展开/收起操作和状态，媒体信息展开状态经 rememberSaveable 旋转保留；设置值文案（定时倒计时、亮度百分比、倍速与尺寸数值）统一使用 tabular() 等宽数字、限宽权重并可换行两行避免挤压标题，中英文宽度稳定。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AbRepeatState
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.components.AppDropdownMenuItem
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppTooltip
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.settings.SettingsCard
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.theme.AppList

internal const val PLAYER_TOOL_GRID_COLUMNS: Int = 2

/** 将工具操作按固定 2 列等宽网格切分为行；末行不足一列时由调用方以等宽空位补齐。 */
internal fun <T> playerToolGridRows(items: List<T>): List<List<T>> =
    if (items.isEmpty()) emptyList() else items.chunked(PLAYER_TOOL_GRID_COLUMNS)

/** 将已按功能分组的工具操作逐组排布为等宽网格行；同组保持相邻，组内不足两列由调用方补齐空位。 */
internal fun <T> playerToolGridRowsByGroup(groups: List<List<T>>): List<List<T>> =
    groups.filter { it.isNotEmpty() }.flatMap { group -> playerToolGridRows(group) }

private data class PlayerToolAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val stateDescription: String? = null,
)

@Composable
fun PlayerSettingsSheetContent(
    item: MediaItemEntity,
    isVideo: Boolean,
    positionMs: Long,
    durationMs: Long,
    brightnessValue: Float,
    timerLabel: String?,
    abRepeatEnabled: Boolean,
    abRepeatState: AbRepeatState,
    techInfo: PlayerTechInfoState = PlayerTechInfoState(),
    resizeIndex: Int = 0,
    onSelectResize: (Int) -> Unit = {},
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
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(AppSpacing.sectionGap))

        PlayerSheetSectionTitle(
            text = stringResource(R.string.player_settings_section_picture),
            modifier = Modifier.padding(bottom = Spacing.s8),
        )
        PlayerSettingsCard {
            if (shouldShowPlayerResizeSetting(isVideo)) {
                PlayerResizeSettingsRow(
                    currentIndex = resizeIndex,
                    onSelect = onSelectResize,
                )
                SettingsDivider()
            }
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
        val showScreenRecording = isVideo && !televisionUi && onToggleScreenRecording != null
        val showSharePosition = !televisionUi && onSharePlaybackPosition != null
        val showShareFile = !televisionUi && onShareMediaFile != null
        val showOpenExternal = !televisionUi && onOpenMediaExternally != null
        val networkMedia = PlayerMediaSharePolicy.isNetworkMediaUri(item.uri)
        val shareMediaLabel = stringResource(
            if (networkMedia) R.string.player_share_link else R.string.player_share_file,
        )
        val openExternalLabel = stringResource(
            if (networkMedia) {
                R.string.player_open_in_browser
            } else {
                R.string.player_open_externally
            },
        )
        val hasTools = showCapture || showFrameStep || showScreenRecording ||
            showSharePosition || showShareFile || showOpenExternal
        if (hasTools) {
            Spacer(Modifier.height(AppSpacing.sectionGap))
            PlayerSheetSectionTitle(
                text = stringResource(R.string.player_settings_section_tools),
                modifier = Modifier.padding(bottom = Spacing.s8),
            )
            val captureLabel = stringResource(
                if (isCapturing) R.string.player_capture_saving else R.string.player_settings_capture,
            )
            val recordLabel = stringResource(
                if (isRecording) R.string.player_settings_stop_record else R.string.player_settings_record,
            )
            val recordingStateDescription = if (isRecording) {
                stringResource(R.string.player_record_screen_state_recording)
            } else {
                null
            }
            val framePreviousLabel = stringResource(R.string.player_settings_frame_previous)
            val frameNextLabel = stringResource(R.string.player_settings_frame_next)
            val sharePositionLabel = stringResource(R.string.player_settings_share_position)
            // 按功能成组：逐帧上一帧/下一帧、保存画面/录制屏幕、分享时间点/分享文件各自成对，外链单独成组。
            val frameStepActions: List<PlayerToolAction> = if (showFrameStep) {
                listOf(
                    PlayerToolAction(
                        icon = AppIcons.ArrowBack,
                        label = framePreviousLabel,
                        onClick = { onStepFrame?.invoke(-1) },
                    ),
                    PlayerToolAction(
                        icon = AppIcons.ArrowForward,
                        label = frameNextLabel,
                        onClick = { onStepFrame?.invoke(1) },
                    ),
                )
            } else {
                emptyList<PlayerToolAction>()
            }
            val captureAndRecordActions: List<PlayerToolAction> = buildList {
                if (showCapture) {
                    add(
                        PlayerToolAction(
                            icon = AppIcons.PhotoCamera,
                            label = captureLabel,
                            enabled = !isCapturing,
                            onClick = { onCaptureFrame?.invoke() },
                        ),
                    )
                }
                if (showScreenRecording) {
                    add(
                        PlayerToolAction(
                            icon = if (isRecording) AppIcons.StopCircle else AppIcons.Videocam,
                            label = recordLabel,
                            stateDescription = recordingStateDescription,
                            onClick = { onToggleScreenRecording?.invoke() },
                        ),
                    )
                }
            }
            val shareActions: List<PlayerToolAction> = buildList {
                if (showSharePosition) {
                    add(
                        PlayerToolAction(
                            icon = AppIcons.Share,
                            label = sharePositionLabel,
                            onClick = { onSharePlaybackPosition?.invoke() },
                        ),
                    )
                }
                if (showShareFile) {
                    add(
                        PlayerToolAction(
                            icon = AppIcons.Share,
                            label = shareMediaLabel,
                            onClick = { onShareMediaFile?.invoke() },
                        ),
                    )
                }
            }
            val externalActions: List<PlayerToolAction> = if (showOpenExternal) {
                listOf(
                    PlayerToolAction(
                        icon = AppIcons.OpenInNew,
                        label = openExternalLabel,
                        onClick = { onOpenMediaExternally?.invoke() },
                    ),
                )
            } else {
                emptyList<PlayerToolAction>()
            }
            val toolGroups: List<List<PlayerToolAction>> = listOf(
                frameStepActions,
                captureAndRecordActions,
                shareActions,
                externalActions,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            ) {
                playerToolGridRowsByGroup(toolGroups).forEach { rowTools ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                    ) {
                        rowTools.forEach { tool ->
                            PlayerToolChip(
                                icon = tool.icon,
                                label = tool.label,
                                enabled = tool.enabled,
                                stateDescription = tool.stateDescription,
                                onClick = tool.onClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                        repeat(PLAYER_TOOL_GRID_COLUMNS - rowTools.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(AppSpacing.sectionGap))
        PlayerSheetSectionTitle(
            text = stringResource(R.string.player_settings_section_info),
            modifier = Modifier.padding(bottom = Spacing.s8),
        )
        PlayerSettingsCard {
            var infoExpanded by rememberSaveable { mutableStateOf(false) }
            val infoStateDescription = stringResource(
                if (infoExpanded) {
                    R.string.player_settings_media_info_expanded
                } else {
                    R.string.player_settings_media_info_collapsed
                },
            )
            val mediaInfoToggleLabel = stringResource(R.string.player_settings_media_info_toggle)
            val infoRowShape = MaterialTheme.shapes.small
            val infoRowInteractionSource = remember { MutableInteractionSource() }
            val infoRowFocusIndication = rememberAppFocusIndicationForShape(infoRowShape)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .clip(infoRowShape)
                    .clickable(
                        interactionSource = infoRowInteractionSource,
                        indication = infoRowFocusIndication,
                        role = Role.Button,
                        onClickLabel = mediaInfoToggleLabel,
                        onClick = { infoExpanded = !infoExpanded },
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
            PlayerSettingsCard {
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
            PlayerSettingsCard {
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
internal fun PlayerSheetSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = appColors.textSecondary,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
private fun PlayerSettingsCard(content: @Composable () -> Unit) {
    SettingsCard(
        contentPadding = PaddingValues(horizontal = Spacing.s12, vertical = Spacing.s4),
        content = content,
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = appColors.borderSubtle)
}

@Composable
private fun PlayerResizeSettingsRow(
    currentIndex: Int,
    onSelect: (Int) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val triggerFocusRequester = remember { FocusRequester() }
    val rowShape = MaterialTheme.shapes.small
    val rowInteractionSource = remember { MutableInteractionSource() }
    val rowFocusIndication = rememberAppFocusIndicationForShape(rowShape)
    val title = stringResource(R.string.player_settings_resize)
    val hint = stringResource(R.string.player_settings_resize_hint)
    val options = PlayerResizeModes.map { stringResource(it.second) }
    val selectedIndex = currentIndex.coerceIn(0, options.lastIndex)
    val currentLabel = options[selectedIndex]
    Box(modifier = Modifier.fillMaxWidth()) {
        AppTooltip(label = title, description = hint) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppList.rowMinHeight)
                    .focusRequester(triggerFocusRequester)
                    .clip(rowShape)
                    .clickable(
                        interactionSource = rowInteractionSource,
                        indication = rowFocusIndication,
                        role = Role.Button,
                        onClickLabel = title,
                        onClick = { menuExpanded = true },
                    )
                    .padding(vertical = Spacing.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.AspectRatio,
                    contentDescription = null,
                    tint = appColors.textSecondary,
                    modifier = Modifier.size(AppIconSize.s20),
                )
                Spacer(Modifier.width(AppSpacing.inlineGap))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = currentLabel,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = appColors.textTertiary,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(0.45f, fill = false),
                )
                Spacer(Modifier.width(Spacing.s4))
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = appColors.textTertiary,
                    modifier = Modifier
                        .size(AppIconSize.s18)
                        .graphicsLayer { rotationZ = if (menuExpanded) -90f else 90f },
                )
            }
        }
        AppDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            returnFocusRequester = triggerFocusRequester,
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                AppDropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selected) appColors.accent else appColors.textPrimary,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onSelect(index)
                    },
                    leadingIcon = {
                        if (selected) {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = stringResource(R.string.components_filter_selected),
                                tint = appColors.accent,
                                modifier = Modifier.size(AppIconSize.s18),
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun PlayerSettingsRow(
    icon: ImageVector,
    title: String,
    hint: String,
    onClick: () -> Unit,
    value: String? = null,
) {
    val rowShape = MaterialTheme.shapes.small
    val rowInteractionSource = remember { MutableInteractionSource() }
    val rowFocusIndication = rememberAppFocusIndicationForShape(rowShape)
    AppTooltip(label = title, description = hint) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppList.rowMinHeight)
                .clip(rowShape)
                .clickable(
                    interactionSource = rowInteractionSource,
                    indication = rowFocusIndication,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(vertical = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = appColors.textSecondary,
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
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = appColors.textTertiary,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(0.45f, fill = false),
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
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    stateDescription: String? = null,
) {
    val performClick = onClick
    Box(
        modifier = modifier
            .heightIn(min = AppComponentTokens.ChipMinHeight),
    ) {
        AppTooltip(label = label) {
            AppTextButton(
                onClick = onClick,
                enabled = enabled,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.textButtonColors(
                    containerColor = appColors.surfaceElevated,
                    contentColor = appColors.textPrimary,
                    disabledContainerColor = appColors.surface,
                    disabledContentColor = appColors.textTertiary,
                ),
                contentPadding = PaddingValues(horizontal = Spacing.s12, vertical = Spacing.s8),
                modifier = Modifier
                    .fillMaxSize()
                    .semantics {
                        if (enabled) {
                            onClick(label = label) {
                                performClick()
                                true
                            }
                        }
                        if (stateDescription != null) {
                            this.stateDescription = stateDescription
                        }
                    },
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(AppIconSize.s18),
                )
                Spacer(Modifier.width(Spacing.s8))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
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
