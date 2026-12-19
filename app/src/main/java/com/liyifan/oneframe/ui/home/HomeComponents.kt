/*
[INPUT]: 依赖 Compose Material3、图标、foundation（Brush）、ui.platform.LocalDensity、ui.res.stringResource/pluralStringResource 与 R.string/R.plurals 首页字符串资源；依赖同包 FolderSummary 与 HomeHeroCard.ContinueHeroCard；依赖 ui.components（AppPrimaryButton、AppSecondaryButton、EmptyState、MediaThumbnail、PlaybackProgressBar、AppSpinner、AppSpinnerDefaults、AppDropdownMenu、AppDropdownMenuItem、AppFocusIconButton、AppTextButton、AppClickableSurface、rememberTelevisionDevice）与 ui.components.tv（TvFolderCard、shouldUseTvComponents）、ui.formatDuration、ui.theme（appColors、thumbnailPlaceholderIcon、AppSpacing、AppLayout、AppComponentTokens、MediaOverlayTokens、AppIconSize、tabular）、data（MediaItemEntity、progressFraction）、domain（MediaType、MediaScanProgress、FolderAliasPolicy、ImportedFolderOrganizationPolicy、ScreenLayoutPolicy、ScreenWidthClass）
[OUTPUT]: 导出 internal 可组合 FolderTile、FolderCoverMosaic、FolderGroupHeader、EmptyHome、FolderCoverLayout 枚举与 folderCoverLayoutFor、folderTileFooterMaxLines、WIDE_HERO_ASPECT_RATIO、shouldUseWideHeroLayout、wideHeroMinHeight、heroProgressStacksVertically 纯规则
[POS]: ui/home 的文件夹卡片与首页空态展示层。FolderTile 以无描边 Surface 底色与 large 圆角展示 16:9（宽屏 2.8:1）封面、两行标题、路径与按字体倍率决定行数的页脚，由 FolderCoverMosaic 按 folderCoverLayoutFor 渲染单格或 2x2 拼图，更多菜单作为整卡同级叠加节点并归还触发焦点；TV 设备经 shouldUseTvComponents(rememberTelevisionDevice()) 将该卡分流到 ui/components/tv/TvFolderCard 并保留打开文件夹标签与同一更多菜单，手机/平板保持 AppClickableSurface 路径；FolderGroupHeader 以留白与 titleSmall 标题分级并在行尾放紧凑合并按钮；EmptyHome 提供导入与播放网络媒体两个动作并限宽。续播 Hero 卡片 ContinueHeroCard 位于 HomeHeroCard.kt。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.FolderAliasPolicy
import com.liyifan.oneframe.domain.ImportedFolderOrganizationPolicy
import com.liyifan.oneframe.domain.MediaScanProgress
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.ScreenWidthClass
import com.liyifan.oneframe.ui.components.AppClickableSurface
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.components.AppDropdownMenuItem
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppSpinner
import com.liyifan.oneframe.ui.components.AppSpinnerDefaults
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.components.tv.TvFolderCard
import com.liyifan.oneframe.ui.components.tv.shouldUseTvComponents
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppHomeLayout
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppLayout
import com.liyifan.oneframe.ui.theme.AppSize
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.theme.thumbnailPlaceholderIcon

/** 宽屏（≥840dp）Hero 采用横幅限宽与 16:9 比例，避免封面被压成贴边细条。 */
internal const val WIDE_HERO_ASPECT_RATIO: Float = 16f / 9f

/** 字体倍率 ≥ ScreenLayoutPolicy.GRID_LARGE_FONT_SCALE（1.3×）时页脚计数允许两行，避免大字号下计数被截断。 */
internal fun folderTileFooterMaxLines(fontScale: Float): Int = if (fontScale >= ScreenLayoutPolicy.GRID_LARGE_FONT_SCALE) 2 else 1

internal fun shouldUseWideHeroLayout(windowWidthDp: Float): Boolean = ScreenLayoutPolicy.widthClass(windowWidthDp) == ScreenWidthClass.EXPANDED

/** 宽屏 Hero 最小高度随字体倍率抬高，避免 16:9 固定高度裁切大字号按钮与文案。 */
internal fun wideHeroMinHeight(fontScale: Float): Dp = AppHomeLayout.heroMinHeightPortrait * fontScale.coerceAtLeast(1f)

/** 字体倍率 ≥ ScreenLayoutPolicy.GRID_LARGE_FONT_SCALE（1.3×）时 Hero 进度信息改为上下两行避免截断。 */
internal fun heroProgressStacksVertically(fontScale: Float): Boolean = fontScale >= ScreenLayoutPolicy.GRID_LARGE_FONT_SCALE

@Composable
internal fun FolderTile(
    summary: FolderSummary,
    wide: Boolean,
    isScanning: Boolean,
    rescanEnabled: Boolean,
    onClick: () -> Unit,
    onRescanRequest: () -> Unit,
    onCancelRescan: () -> Unit = {},
    scanProgress: MediaScanProgress? = null,
    onRenameRequest: () -> Unit,
    onDeleteRequest: () -> Unit,
    onExpandRequest: (() -> Unit)? = null,
    onMergeToParentRequest: (() -> Unit)? = null,
    onMenuActionTrigger: (FocusRequester) -> Unit = {},
    modifier: Modifier = Modifier,
    cardModifier: Modifier = Modifier,
) {
    val unnamedFolderFallback = stringResource(R.string.settings_stats_unnamed_folder)
    val rootFolderName = stringResource(R.string.home_internal_storage)
    val displayName = if (FolderAliasPolicy.isRootFolder(summary.folder.sourcePath)) {
        rootFolderName
    } else {
        FolderAliasPolicy.displayName(
            summary.folder.name,
            summary.folder.sourcePath,
            unnamedFolderFallback,
        )
    }
    val density = LocalDensity.current
    val titleLineHeight = with(density) {
        MaterialTheme.typography.titleMedium.lineHeight.toDp()
    }
    val titleMinHeight = titleLineHeight + titleLineHeight
    val footerMaxLines = folderTileFooterMaxLines(density.fontScale)
    val footerLineHeight = with(density) {
        MaterialTheme.typography.bodySmall.lineHeight.toDp()
    }
    val footerMinHeight = maxOf(AppSpinnerDefaults.SmallSize, footerLineHeight * footerMaxLines)
    val canRename = !FolderAliasPolicy.isRootFolder(summary.folder.sourcePath)
    val videoLabel = pluralStringResource(
        R.plurals.home_footer_video_count_format,
        summary.videoCount,
        summary.videoCount,
    )
    val audioLabel = pluralStringResource(
        R.plurals.home_footer_audio_count_format,
        summary.audioCount,
        summary.audioCount,
    )
    val folderLabel = pluralStringResource(
        R.plurals.home_footer_folder_count_format,
        summary.subfolderCount,
        summary.subfolderCount,
    )
    val metaSeparator = stringResource(R.string.home_meta_separator)
    val footerText = buildList {
        if (summary.videoCount > 0) add(videoLabel)
        if (summary.audioCount > 0) add(audioLabel)
        if (summary.subfolderCount > 0) add(folderLabel)
    }.joinToString(metaSeparator)
    val folderActionsLabel = stringResource(R.string.home_folder_actions_format, displayName)
    val scanningLabel = stringResource(R.string.home_scanning)
    val scanningProgressLabel = if (scanProgress != null) {
        pluralStringResource(
            R.plurals.home_rescan_progress_format,
            scanProgress.scannedCount,
            scanProgress.scannedCount,
        )
    } else {
        scanningLabel
    }
    val rescanLabel = stringResource(R.string.home_rescan_update)
    val rescanBusyLabel = stringResource(R.string.home_rescan_busy)
    val cancelRescanLabel = stringResource(R.string.home_cancel_rescan)
    val renameLabel = stringResource(R.string.home_rename)
    val removeLabel = stringResource(R.string.home_remove_from_library)
    val internalStorageRootLabel = stringResource(R.string.home_internal_storage_root)
    val internalStorageLabel = stringResource(R.string.home_internal_storage)
    var menuExpanded by remember { mutableStateOf(false) }
    val menuTriggerRequester = remember { FocusRequester() }
    val useTvComponents = shouldUseTvComponents(rememberTelevisionDevice())

    Box(modifier = modifier.fillMaxWidth()) {
        if (useTvComponents) {
            TvFolderCard(
                title = displayName,
                subtitle = when {
                    summary.folder.sourcePath.isEmpty() -> internalStorageRootLabel
                    summary.folder.sourcePath == summary.folder.name -> internalStorageLabel
                    else -> summary.folder.sourcePath
                },
                onClick = onClick,
                onClickLabel = stringResource(R.string.folder_action_open_folder),
                modifier = Modifier.fillMaxWidth(),
                cardModifier = cardModifier,
                titleMinHeight = titleMinHeight,
                coverAspectRatio = if (wide) 2.8f else 16f / 9f,
                cover = {
                    if (summary.coverItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(appColors.surfaceElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.FolderOpen,
                                contentDescription = null,
                                tint = appColors.textSecondary,
                                modifier = Modifier.size(AppIconSize.s32),
                            )
                        }
                    } else {
                        FolderCoverMosaic(items = summary.coverItems)
                    }
                },
                footer = {
                    if (isScanning) {
                        Row(
                            modifier = Modifier.heightIn(min = footerMinHeight),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppSpinner(
                                size = AppSpinnerDefaults.SmallSize,
                                strokeWidth = AppSpinnerDefaults.SmallStroke,
                            )
                            Spacer(Modifier.width(AppSpacing.inlineGap))
                            Text(
                                text = scanningProgressLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = appColors.accent,
                                maxLines = footerMaxLines,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Text(
                            text = footerText,
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = appColors.textSecondary,
                            maxLines = footerMaxLines,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.heightIn(min = footerMinHeight),
                        )
                    }
                },
            )
        } else {
            AppClickableSurface(
                onClick = onClick,
                shape = MaterialTheme.shapes.medium,
                color = appColors.surface,
                modifier = cardModifier.fillMaxWidth(),
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(if (wide) 2.8f else 16f / 9f),
                    ) {
                        if (summary.coverItems.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(appColors.surfaceElevated),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = AppIcons.FolderOpen,
                                    contentDescription = null,
                                    tint = appColors.textSecondary,
                                    modifier = Modifier.size(AppIconSize.s32),
                                )
                            }
                        } else {
                            FolderCoverMosaic(items = summary.coverItems)
                        }
                    }
                    Column(
                        modifier = Modifier.padding(
                            start = Spacing.s12,
                            end = Spacing.s12,
                            top = Spacing.s12,
                            bottom = Spacing.s12,
                        ),
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = appColors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.heightIn(min = titleMinHeight),
                        )
                        Spacer(Modifier.height(Spacing.s4))
                        Text(
                            text = when {
                                summary.folder.sourcePath.isEmpty() -> internalStorageRootLabel
                                summary.folder.sourcePath == summary.folder.name -> internalStorageLabel
                                else -> summary.folder.sourcePath
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(Spacing.s8))
                        if (isScanning) {
                            Row(
                                modifier = Modifier.heightIn(min = footerMinHeight),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppSpinner(
                                    size = AppSpinnerDefaults.SmallSize,
                                    strokeWidth = AppSpinnerDefaults.SmallStroke,
                                )
                                Spacer(Modifier.width(AppSpacing.inlineGap))
                                Text(
                                    text = scanningProgressLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = appColors.accent,
                                    maxLines = footerMaxLines,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Text(
                                text = footerText,
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = appColors.textSecondary,
                                maxLines = footerMaxLines,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.heightIn(min = footerMinHeight),
                            )
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(Spacing.s8),
        ) {
            AppFocusIconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier
                    .size(AppComponentTokens.IconButtonSize)
                    .focusRequester(menuTriggerRequester),
            ) {
                Box(
                    modifier = Modifier
                        .size(AppIconSize.s28)
                        .clip(CircleShape)
                        .background(MediaOverlayTokens.BadgeScrim),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.MoreVert,
                        contentDescription = folderActionsLabel,
                        tint = MediaOverlayTokens.OverlayTextPrimary,
                        modifier = Modifier.size(AppIconSize.s16),
                    )
                }
            }
            AppDropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                returnFocusRequester = menuTriggerRequester,
            ) {
                AppDropdownMenuItem(
                    enabled = isScanning || rescanEnabled,
                    text = {
                        Text(
                            text = when {
                                isScanning -> cancelRescanLabel
                                !rescanEnabled -> rescanBusyLabel
                                else -> rescanLabel
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (!isScanning && !rescanEnabled) {
                                appColors.textTertiary
                            } else {
                                appColors.textPrimary
                            },
                        )
                    },
                    leadingIcon = {
                        if (isScanning) {
                            AppSpinner(
                                size = AppSpinnerDefaults.SmallSize,
                                strokeWidth = AppSpinnerDefaults.SmallStroke,
                            )
                        } else {
                            Icon(
                                imageVector = AppIcons.Refresh,
                                contentDescription = null,
                                tint = if (rescanEnabled) {
                                    appColors.textSecondary
                                } else {
                                    appColors.textTertiary
                                },
                                modifier = Modifier.size(AppIconSize.s20),
                            )
                        }
                    },
                    onClick = {
                        menuExpanded = false
                        if (isScanning) onCancelRescan() else onRescanRequest()
                    },
                )
                if (summary.subfolderCount > 0 && onExpandRequest != null) {
                    AppDropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.home_folder_action_expand_subfolders),
                                style = MaterialTheme.typography.bodyMedium,
                                color = appColors.textPrimary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = AppIcons.FolderOpen,
                                contentDescription = null,
                                tint = appColors.textSecondary,
                                modifier = Modifier.size(AppIconSize.s20),
                            )
                        },
                        modifier = Modifier.heightIn(min = AppSize.TouchTarget),
                        onClick = {
                            menuExpanded = false
                            onMenuActionTrigger(menuTriggerRequester)
                            onExpandRequest()
                        },
                    )
                }
                if (onMergeToParentRequest != null) {
                    val mergeTargetName = ImportedFolderOrganizationPolicy.mergeTargetName(
                        ImportedFolderOrganizationPolicy.parentGroupKey(
                            summary.folder.sourcePath,
                        ),
                        rootFolderName,
                    )
                    AppDropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(
                                    R.string.home_merge_to_parent_format,
                                    mergeTargetName,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = appColors.textPrimary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = AppIcons.Merge,
                                contentDescription = null,
                                tint = appColors.textSecondary,
                                modifier = Modifier.size(AppIconSize.s20),
                            )
                        },
                        modifier = Modifier.heightIn(min = AppSize.TouchTarget),
                        onClick = {
                            menuExpanded = false
                            onMenuActionTrigger(menuTriggerRequester)
                            onMergeToParentRequest()
                        },
                    )
                }
                if (canRename) {
                    AppDropdownMenuItem(
                        text = {
                            Text(
                                text = renameLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = appColors.textPrimary,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = AppIcons.Edit,
                                contentDescription = null,
                                tint = appColors.textSecondary,
                                modifier = Modifier.size(AppIconSize.s20),
                            )
                        },
                        modifier = Modifier.heightIn(min = AppSize.TouchTarget),
                        onClick = {
                            menuExpanded = false
                            onMenuActionTrigger(menuTriggerRequester)
                            onRenameRequest()
                        },
                    )
                }
                AppDropdownMenuItem(
                    text = {
                        Text(
                            text = removeLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.error,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.DeleteOutline,
                            contentDescription = null,
                            tint = appColors.error,
                            modifier = Modifier.size(AppIconSize.s20),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onMenuActionTrigger(menuTriggerRequester)
                        onDeleteRequest()
                    },
                )
            }
        }
    }
}

@Composable
internal fun FolderGroupHeader(
    title: String,
    folderCount: Int,
    mergeTargetName: String,
    onMergeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.tightGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.FolderOpen,
            contentDescription = null,
            tint = appColors.textSecondary,
            modifier = Modifier.size(AppIconSize.s18),
        )
        Spacer(Modifier.width(AppSpacing.inlineGap))
        Text(
            text = pluralStringResource(
                R.plurals.home_folder_group_title_format,
                folderCount,
                title,
                folderCount,
            ),
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(Spacing.s4))
        val mergeDescription = stringResource(R.string.home_merge_to_parent_format, mergeTargetName)
        AppTextButton(
            onClick = onMergeClick,
            modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
        ) {
            Text(
                text = stringResource(R.string.home_merge_short),
                color = appColors.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { contentDescription = mergeDescription },
            )
        }
    }
}

internal enum class FolderCoverLayout {
    SINGLE_AUDIO,
    SINGLE_VIDEO,
    MOSAIC,
}

/** 封面排布纯规则：单一内容类型显示单格，音频+视频混合才拼 2x2 拼图。 */
internal fun folderCoverLayoutFor(items: List<MediaItemEntity>): FolderCoverLayout {
    val hasAudio = items.any { item -> item.mediaType == MediaType.AUDIO }
    val hasVideo = items.any { item -> item.mediaType == MediaType.VIDEO }
    return when {
        hasAudio && hasVideo -> FolderCoverLayout.MOSAIC
        hasVideo -> FolderCoverLayout.SINGLE_VIDEO
        else -> FolderCoverLayout.SINGLE_AUDIO
    }
}

@Composable
internal fun FolderCoverMosaic(items: List<MediaItemEntity>) {
    when (folderCoverLayoutFor(items)) {
        FolderCoverLayout.SINGLE_AUDIO -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(appColors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.MusicNote,
                    contentDescription = null,
                    tint = appColors.thumbnailPlaceholderIcon,
                    modifier = Modifier.size(AppIconSize.s48),
                )
            }
        }
        FolderCoverLayout.SINGLE_VIDEO -> {
            items.firstOrNull()?.let { item ->
                MediaThumbnail(
                    uri = item.uri,
                    mediaType = item.mediaType,
                    modifier = Modifier.fillMaxSize(),
                    shape = RectangleShape,
                    iconSize = AppIconSize.s48,
                    showBorder = false,
                )
            }
        }
        FolderCoverLayout.MOSAIC -> {
            val rows = items.take(4).chunked(2)
            Column(modifier = Modifier.fillMaxSize()) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        rowItems.forEach { item ->
                            MediaThumbnail(
                                uri = item.uri,
                                mediaType = item.mediaType,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                shape = RectangleShape,
                                iconSize = AppIconSize.s24,
                                showBorder = false,
                            )
                        }
                        repeat(2 - rowItems.size) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(appColors.surfaceElevated),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EmptyHome(
    onImportClick: () -> Unit,
    onNetworkMediaClick: (() -> Unit)? = null,
    actionModifier: Modifier = Modifier,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            icon = AppIcons.FolderOpen,
            title = stringResource(R.string.home_empty_title),
            description = stringResource(R.string.home_empty_description),
            modifier = Modifier.widthIn(max = AppLayout.dialogMaxWidth),
            action = {
                val hasSecondaryAction = onNetworkMediaClick != null
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppPrimaryButton(
                        text = stringResource(R.string.home_import_folder),
                        onClick = onImportClick,
                        leadingIcon = AppIcons.Add,
                        modifier = if (hasSecondaryAction) {
                            actionModifier.fillMaxWidth()
                        } else {
                            actionModifier
                        },
                    )
                    if (onNetworkMediaClick != null) {
                        Spacer(Modifier.height(AppSpacing.controlGap))
                        AppSecondaryButton(
                            text = stringResource(R.string.home_network_media),
                            onClick = onNetworkMediaClick,
                            leadingIcon = AppIcons.Link,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
        )
    }
}
