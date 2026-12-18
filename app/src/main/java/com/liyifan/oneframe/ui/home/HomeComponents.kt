/*
[INPUT]: 依赖 Compose Material3、图标、foundation（Brush）、ui.platform.LocalDensity、ui.res.stringResource/pluralStringResource 与 R.string/R.plurals 首页字符串资源；依赖同包 ContinueCardState、FolderSummary；依赖 ui.components（AppPrimaryButton、AppSecondaryButton、EmptyState、MediaThumbnail、PlaybackProgressBar、AppSpinner、AppSpinnerDefaults、AppDropdownMenu、AppDropdownMenuItem）、ui.formatDuration、ui.theme（appColors、overlayAccent、thumbnailPlaceholderIcon、Spacing、AppSpacing、AppLayout、AppComponentTokens、MediaOverlayTokens、AppIconSize、tabular）、data（MediaItemEntity、progressFraction）、domain（MediaType、MediaScanProgress、FolderAliasPolicy、ImportedFolderOrganizationPolicy、ScreenLayoutPolicy、ScreenWidthClass）；焦点控件复用 ui.components 的 AppFocusIconButton、AppTextButton、AppClickableSurface
[OUTPUT]: 导出 internal 可组合 ContinueHeroCard（主操作支持外部焦点 modifier，宽屏经 BoxWithConstraints 按可用宽与 16:9 取大显式定高并限宽）、FolderTile（含重新扫描/取消扫描、重命名与移除菜单及扫描中/其他扫描中状态，根文件夹隐藏重命名入口，显示名支持本地化根名与未命名回退，标题按 titleMedium 两行行高预留最小高度与页脚按 footerMinHeight 预留行高使同行卡片等高，页脚计数经 folderTileFooterMaxLines 在字体倍率 ≥1.3× 允许两行、常规字号单行省略，无描边纯 surface 底色 large 16dp 圆角，整卡焦点修饰 cardModifier 与外层 modifier 分离，菜单操作经 onMenuActionTrigger 透出触发 requester）、FolderCoverMosaic（全音频显示单一居中大音符图标与 surfaceElevated 底色，全视频显示单一封面或单一占位图标，混合类型保留 2x2 拼图，内部 MediaThumbnail 关闭描边避免卡片双线）、FolderCoverLayout 枚举与 folderCoverLayoutFor 纯规则、FolderGroupHeader（标题行尾紧凑「合并」文字按钮，无障碍描述保留目标文件夹与仅调整分组说明）、EmptyHome（接收外部焦点 modifier 与可选播放网络媒体入口，宽度上限 AppLayout.dialogMaxWidth）、WIDE_HERO_ASPECT_RATIO、shouldUseWideHeroLayout、wideHeroMinHeight、heroProgressStacksVertically 与 folderTileFooterMaxLines 纯规则
[POS]: ui/home 的独立展示卡片层。ContinueHeroCard 续播进度复用 MediaItemEntity.progressFraction()，标题行移除装饰圆点、缩略图不叠双层描边、标题允许两行，顶部信息行仅保留「继续观看/接下来观看」标签（百分比只在底部进度块展示一次）与行尾目录按钮固定 48dp，内容区左右 16dp、上下 12dp，内容列经 fillMaxHeight 纵向撑满并以 SpaceBetween 分布，进度行常规字号单行省略、字体倍率 ≥1.3× 改为上下两行等宽数字，主按钮与下一个按钮置入 FlowRow 并以 heightIn 撑高、按钮文案允许两行、水平内边距统一 20dp 且图标与文案间距 8dp，下一个按钮取 OverlayPillScrim 底色，主按钮接收 primaryActionModifier 供初始焦点直达，横竖屏高度由调用方传入 isLandscape，宽度 ≥840dp 时经 wideLayout 在 BoxWithConstraints 中以可用宽与 AppLayout.bannerMaxWidth 限制并按 maxOf(w / 16:9, wideHeroMinHeight(fontScale)) 显式定高（不再用 heightIn 与 aspectRatio 组合），大字号下按钮不被裁切；FolderTile 封面 16:9（单文件夹宽屏 2.8:1）、标题 titleMedium、路径 bodySmall textTertiary、页脚 bodySmall tabular textSecondary（最大行数由 folderTileFooterMaxLines 按字体倍率决定、最小高度 footerMinHeight 使同行卡片等高），卡片无描边、Surface 底色与 shapes.large，扫描中菜单项变为「取消扫描」并回调 onCancelRescan，卡片页脚按可选 scanProgress 以复数资源显示已扫描数量（缺省回退通用扫描文案），其他文件夹扫描中显示占用原因；卡片元信息去「·」拼接并使用复数资源；文件夹操作描述带文件夹名，根目录空路径展示本地化根名，标题与分组标题允许两行；扫描指示使用 AppSpinner；EmptyHome 提供导入与播放网络媒体两个动作并限制说明区最大宽度，多按钮时动作容器与主次按钮全宽等宽、单按钮保持紧凑居中；FolderTile 更多按钮以 28dp 遮罩圆承载 16dp 图标，与菜单作为整卡 AppClickableSurface 的同级顶部叠加节点保持 48dp 热区与独立读屏焦点，菜单关闭后焦点归还触发按钮；FolderGroupHeader 无外框无底色，以留白与 titleSmall 标题层级分组，标题带 heading 语义，合并按钮固定在标题行尾右侧并以短文案显示完整合并目标描述，文字继承 AppTextButton 样式不显式覆盖字号字重；叠加文字/轨道色复用 MediaOverlayTokens。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.ui.components.AppClickableSurface
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.liyifan.oneframe.ui.components.AppDropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.progressFraction
import com.liyifan.oneframe.domain.MediaScanProgress
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.FolderAliasPolicy
import com.liyifan.oneframe.domain.ImportedFolderOrganizationPolicy
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.ScreenWidthClass
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSpinner
import com.liyifan.oneframe.ui.components.AppSpinnerDefaults
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.PlaybackProgressBar
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppLayout
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.overlayAccent
import com.liyifan.oneframe.ui.theme.thumbnailPlaceholderIcon
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.theme.AppHomeLayout

/** 宽屏（≥840dp）Hero 采用横幅限宽与 16:9 比例，避免封面被压成贴边细条。 */
internal const val WIDE_HERO_ASPECT_RATIO: Float = 16f / 9f

/** 字体倍率 ≥ ScreenLayoutPolicy.GRID_LARGE_FONT_SCALE（1.3×）时页脚计数允许两行，避免大字号下计数被截断。 */
internal fun folderTileFooterMaxLines(fontScale: Float): Int =
    if (fontScale >= ScreenLayoutPolicy.GRID_LARGE_FONT_SCALE) 2 else 1

internal fun shouldUseWideHeroLayout(windowWidthDp: Float): Boolean =
    ScreenLayoutPolicy.widthClass(windowWidthDp) == ScreenWidthClass.EXPANDED

/** 宽屏 Hero 最小高度随字体倍率抬高，避免 16:9 固定高度裁切大字号按钮与文案。 */
internal fun wideHeroMinHeight(fontScale: Float): Dp =
    AppHomeLayout.heroMinHeightPortrait * fontScale.coerceAtLeast(1f)

/** 字体倍率 ≥ ScreenLayoutPolicy.GRID_LARGE_FONT_SCALE（1.3×）时 Hero 进度信息改为上下两行避免截断。 */
internal fun heroProgressStacksVertically(fontScale: Float): Boolean =
    fontScale >= ScreenLayoutPolicy.GRID_LARGE_FONT_SCALE

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ContinueHeroCard(
    card: ContinueCardState,
    onPlayItem: (Long) -> Unit,
    onOpenDirectory: () -> Unit = {},
    modifier: Modifier = Modifier,
    isLandscape: Boolean = false,
    wideLayout: Boolean = false,
    primaryActionModifier: Modifier = Modifier,
) {
    val primary = card.primaryItem
    val lastPlayed = card.lastPlayedItem
    val progress = lastPlayed.progressFraction()
    val remainingMs = (lastPlayed.durationMs - lastPlayed.positionMs).coerceAtLeast(0L)
    val shape = MaterialTheme.shapes.large
    val primaryLabel = stringResource(
        if (card.isResume) R.string.home_continue_play else R.string.home_play_next,
    )
    val heroLabel = stringResource(
        if (card.isResume) R.string.home_continue_watching else R.string.home_up_next,
    )
    val watchedProgress = stringResource(
        R.string.home_watched_progress_format,
        formatDuration(lastPlayed.positionMs),
        formatDuration(lastPlayed.durationMs),
    )
    val remainingLabel = stringResource(
        R.string.home_remaining_format,
        formatDuration(remainingMs),
    )
    val nextUpDescription = stringResource(
        R.string.home_next_up_description_format,
        lastPlayed.title,
    )
    val nextLabel = stringResource(R.string.home_action_next)
    val openFolderLabel = stringResource(
        R.string.home_open_containing_folder_format,
        primary.title,
    )
    val fontScale = LocalDensity.current.fontScale
    val stackProgressText = heroProgressStacksVertically(fontScale)

    val heroContainerModifier = if (wideLayout) {
        modifier
            .widthIn(max = AppLayout.bannerMaxWidth)
            .fillMaxWidth()
    } else {
        modifier.fillMaxWidth()
    }
    BoxWithConstraints(modifier = heroContainerModifier) {
        val heroModifier = if (wideLayout) {
            val heroHeight = maxOf(
                maxWidth / WIDE_HERO_ASPECT_RATIO,
                wideHeroMinHeight(fontScale),
            )
            Modifier
                .widthIn(max = AppLayout.bannerMaxWidth)
                .fillMaxWidth()
                .height(heroHeight)
        } else {
            Modifier
                .fillMaxWidth()
                .heightIn(
                    min = if (isLandscape) {
                        AppHomeLayout.heroMinHeightLandscape
                    } else {
                        AppHomeLayout.heroMinHeightPortrait
                    },
                )
        }
        Box(
            modifier = heroModifier.clip(shape),
        ) {
            MediaThumbnail(
                uri = primary.uri,
                mediaType = primary.mediaType,
                modifier = Modifier.matchParentSize(),
                shape = shape,
                iconSize = AppIconSize.s48,
                showBorder = false,
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = MediaOverlayTokens.HeroScrimStops
                                .map { (position, alpha) -> position to Color.Black.copy(alpha = alpha) }
                                .toTypedArray(),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = Spacing.s16, vertical = Spacing.s12),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = heroLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MediaOverlayTokens.OverlayTextPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(Spacing.s4))
                    AppFocusIconButton(
                        onClick = onOpenDirectory,
                        modifier = Modifier
                            .size(AppComponentTokens.IconButtonSize)
                            .semantics {
                                contentDescription = openFolderLabel
                            },
                    ) {
                        Icon(
                            imageVector = AppIcons.FolderOpen,
                            contentDescription = null,
                            tint = MediaOverlayTokens.OverlayTextPrimary,
                            modifier = Modifier.size(AppIconSize.s24),
                        )
                    }
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = primary.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MediaOverlayTokens.OverlayTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(AppSpacing.tightGap))
                    if (card.isResume) {
                        if (stackProgressText) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
                            ) {
                                Text(
                                    text = watchedProgress,
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MediaOverlayTokens.OverlayTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = remainingLabel,
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MediaOverlayTokens.OverlayTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = watchedProgress,
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MediaOverlayTokens.OverlayTextPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.width(Spacing.s4))
                                Text(
                                    text = remainingLabel,
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MediaOverlayTokens.OverlayTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.height(AppSpacing.inlineGap))
                        PlaybackProgressBar(progress = progress.coerceAtLeast(0.02f))
                    } else {
                        Text(
                            text = nextUpDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MediaOverlayTokens.OverlayTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                    ) {
                        HeroPrimaryButton(
                            text = primaryLabel,
                            onClick = { onPlayItem(primary.id) },
                            leadingIcon = AppIcons.PlayArrow,
                            modifier = primaryActionModifier,
                        )
                        card.nextItem?.let { next ->
                            AppClickableSurface(
                                onClick = { onPlayItem(next.id) },
                                shape = MaterialTheme.shapes.small,
                                color = MediaOverlayTokens.OverlayPillScrim,
                                contentColor = MediaOverlayTokens.OverlayTextPrimary,
                                focusCornerRadius = AppComponentTokens.ButtonCornerRadius,
                                modifier = Modifier.heightIn(min = AppComponentTokens.ButtonHeight),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = Spacing.s20, vertical = Spacing.s8),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = AppIcons.SkipNext,
                                        contentDescription = null,
                                        modifier = Modifier.size(AppIconSize.s18),
                                    )
                                    Spacer(Modifier.width(Spacing.s8))
                                    Text(
                                        text = nextLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPrimaryButton(
    text: String,
    onClick: () -> Unit,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
) {
    AppClickableSurface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = MediaOverlayTokens.OverlayPrimaryBackground,
        contentColor = MediaOverlayTokens.OverlayPrimaryContent,
        focusCornerRadius = AppComponentTokens.ButtonCornerRadius,
        modifier = modifier.heightIn(min = AppComponentTokens.ButtonHeight),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s20, vertical = Spacing.s8),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MediaOverlayTokens.OverlayPrimaryContent,
                modifier = Modifier.size(AppIconSize.s18),
            )
            Spacer(Modifier.width(Spacing.s8))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MediaOverlayTokens.OverlayPrimaryContent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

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

    Box(modifier = modifier.fillMaxWidth()) {
        AppClickableSurface(
            onClick = onClick,
            shape = MaterialTheme.shapes.large,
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
                        modifier = Modifier.heightIn(min = Spacing.s48),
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
                        modifier = Modifier.heightIn(min = Spacing.s48),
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
                        modifier = Modifier.heightIn(min = Spacing.s48),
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
