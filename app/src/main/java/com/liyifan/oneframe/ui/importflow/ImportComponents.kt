/*
[INPUT]: 依赖 Compose Material3、图标、foundation（含 FlowRow、LocalIndication）、foundation.selection.toggleable、动画、LocalLayoutDirection 与 LayoutDirection 判断 RTL、ui.res.stringResource 与 R.string 导入页资源；依赖 ui.formatDuration、ui.theme（含 MotionEasing、rememberAppFocusIndicationForShape、tabular）；依赖 domain.MediaFolderTree、ImportFolderTreeNode、MediaCandidate、MediaType、ImportedFolderStatus、ImportSelectionPreviewPolicy
[OUTPUT]: 提供内部可组合函数 ImportBottomBar（展示已选文件夹数、媒体数、预计占用大小、已选文件夹名预览与查看/移除入口，可接收导入按钮修饰符用于焦点接线）、LimitedAccessBanner、GroupedRowContainer、CurrentFolderCard、FolderNodeRow、DirectMediaRow；提供内部纯函数 folderSelectionStateDescription、importedFolderStatus（O(路径段数) 预归一化已导入判定）与 selectedFolderRelativeLabel（相对根路径如 Movies / 2024）供单元测试
[POS]: ui/importflow 的导入页行组件与底部汇总栏。ImportScreen 的 LazyColumn 与底栏调用这些组件；底部栏展示已选文件夹名预览（文件夹计数使用等宽数字）并可打开清单，导入按钮可接收焦点修饰符；GroupedRowContainer 以 drawWithContent 绘制整组单一外框与单一缩进分隔线，FolderNodeRow 复选框与进入区插入 8dp 间距，DirectMediaRow 位于统一外框内；文件夹/媒体行使用内联图标（无着色方块瓦片），复选框仅以 toggleable 选中态与可访问名称表达（不重复 stateDescription）；LimitedAccessBanner 文案独占一行、双动作按钮经 FlowRow 移至文案下方自动换行以适配窄屏与 200% 字号，同时提供「选择更多视频」与「去设置」动作；CurrentFolderCard 与 FolderNodeRow 标题/元信息允许两行不强制单行省略、支持 enabled，复选框统一走 appCheckboxColors，选中描边取 SelectionBorderWidth；CurrentFolderCard 与 FolderNodeRow 选中背景动画使用 MotionDuration.Fast + MotionEasing.Emphasized，焦点环经 rememberAppFocusIndicationForShape 按 shapes.medium 圆角对齐形状；importedFolderStatus 以预归一化集合按路径段 O(段数) 判定；计数与复数资源取自 plurals（含已选文件夹名预览复数后缀），文件夹行 ChevronRight 在 RTL 下镜像。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.ImportFolderTreeNode
import com.liyifan.oneframe.domain.ImportSelectionPreviewPolicy
import com.liyifan.oneframe.domain.ImportedFolderMarkerPolicy
import com.liyifan.oneframe.domain.ImportedFolderStatus
import com.liyifan.oneframe.domain.MediaCandidate
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.appCheckboxColors

@Composable
internal fun ImportBottomBar(
    folderCount: Int,
    mediaCount: Int,
    totalSizeBytes: Long,
    isImporting: Boolean,
    errorMessage: String?,
    onImportClick: () -> Unit,
    selectedFolderNames: List<String> = emptyList(),
    onShowSelections: (() -> Unit)? = null,
    importButtonModifier: Modifier = Modifier,
    selectionsButtonModifier: Modifier = Modifier,
) {
    Surface(color = appColors.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AppSpacing.screenHorizontal, vertical = Spacing.s12),
        ) {
            if (errorMessage != null) {
                AppStatusMessage(
                    text = errorMessage,
                    severity = AppMessageSeverity.ERROR,
                )
                Spacer(Modifier.height(AppSpacing.inlineGap))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.import_selected_folders_format,
                            folderCount,
                            folderCount,
                        ),
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        color = appColors.textPrimary,
                    )
                    Spacer(Modifier.height(Spacing.s4))
                    Text(
                        text = pluralStringResource(
                            R.plurals.import_selected_media_format,
                            mediaCount,
                            mediaCount,
                        ),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = appColors.textSecondary,
                    )
                    Spacer(Modifier.height(Spacing.s4))
                    Text(
                        text = stringResource(
                            R.string.import_estimated_size_format,
                            ImportSelectionPreviewPolicy.formatSelectionSize(totalSizeBytes),
                        ),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = appColors.textSecondary,
                    )
                    if (selectedFolderNames.isNotEmpty()) {
                        Spacer(Modifier.height(Spacing.s4))
                        val separator = stringResource(R.string.import_names_separator)
                        val preview = if (selectedFolderNames.size > 2) {
                            pluralStringResource(
                                R.plurals.import_selected_names_more_format,
                                selectedFolderNames.size,
                                selectedFolderNames.take(2).joinToString(separator),
                                selectedFolderNames.size,
                            )
                        } else {
                            selectedFolderNames.joinToString(separator)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(
                                    R.string.import_selected_names_preview_format,
                                    preview,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = appColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (onShowSelections != null) {
                                AppTextButton(
                                    onClick = onShowSelections,
                                    modifier = Modifier
                                        .heightIn(min = Spacing.s48)
                                        .then(selectionsButtonModifier),
                                ) {
                                    Text(
                                        text = stringResource(R.string.import_selected_folders_manage),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = appColors.accent,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            AppPrimaryButton(
                text = if (isImporting) {
                    stringResource(R.string.import_importing)
                } else {
                    stringResource(R.string.import_import_to_library)
                },
                onClick = onImportClick,
                enabled = folderCount > 0 && !isImporting,
                loading = isImporting,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(importButtonModifier),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LimitedAccessBanner(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onRequestMoreAccess: (() -> Unit)? = null,
) {
    Surface(
        color = appColors.surfaceElevated,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(AppComponentTokens.CardBorderWidth, appColors.borderSubtle),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s4),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.WarningAmber,
                    contentDescription = null,
                    tint = appColors.warning,
                    modifier = Modifier.size(AppIconSize.s20),
                )
                Spacer(Modifier.width(AppSpacing.inlineGap))
                Text(
                    text = stringResource(R.string.import_limited_access_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s8, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
            ) {
                onRequestMoreAccess?.let { requestMoreAccess ->
                    AppTextButton(
                        onClick = requestMoreAccess,
                        modifier = Modifier.heightIn(min = Spacing.s48),
                    ) {
                        Text(
                            text = stringResource(R.string.import_select_more_videos),
                            style = MaterialTheme.typography.labelMedium,
                            color = appColors.accent,
                        )
                    }
                }
                AppTextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.heightIn(min = Spacing.s48),
                ) {
                    Text(
                        text = stringResource(R.string.import_go_to_settings),
                        style = MaterialTheme.typography.labelMedium,
                        color = appColors.accent,
                    )
                }
            }
        }
    }
}

private val GroupedCornerRadius = AppComponentTokens.GroupedCardCornerRadius

/**
 * 判定文件夹相对已归一化已导入路径集合的标记状态。
 * 先按归一化路径精确匹配，再沿父路径逐段检查祖先是否已导入，避免每行重新归一化整个集合。
 */
internal fun importedFolderStatus(
    nodePath: String,
    normalizedImportedPaths: Set<String>,
): ImportedFolderStatus {
    val normalizedNode = MediaFolderTree.normalizePath(nodePath)
    if (normalizedNode in normalizedImportedPaths) return ImportedFolderStatus.EXACT
    var prefix = normalizedNode
    while (prefix.isNotEmpty()) {
        val slash = prefix.lastIndexOf('/')
        prefix = if (slash < 0) "" else prefix.substring(0, slash)
        if (prefix in normalizedImportedPaths) return ImportedFolderStatus.ANCESTOR_IMPORTED
    }
    return ImportedFolderStatus.NONE
}

internal fun normalizeImportedFolderPaths(importedSourcePaths: Set<String>): Set<String> =
    ImportedFolderMarkerPolicy.normalizeImportedPaths(importedSourcePaths)

/** 已选文件夹在清单弹窗与移除读屏描述中的相对根路径，例如 Movies/2024 -> Movies / 2024。 */
internal fun selectedFolderRelativeLabel(rootName: String, path: String): String {
    val normalized = MediaFolderTree.normalizePath(path)
    return if (normalized.isEmpty()) rootName else normalized.split('/').joinToString(" / ")
}

internal fun folderSelectionStateDescription(
    selected: Boolean,
    coveredByAncestor: Boolean,
    coveredByAncestorDescription: String = "已包含在上级文件夹中",
    selectedDescription: String = "已选中",
    unselectedDescription: String = "未选中",
): String =
    when {
        coveredByAncestor -> coveredByAncestorDescription
        selected -> selectedDescription
        else -> unselectedDescription
    }

@Composable
private fun folderSelectionStateDescriptionText(
    selected: Boolean,
    coveredByAncestor: Boolean,
): String = folderSelectionStateDescription(
    selected = selected,
    coveredByAncestor = coveredByAncestor,
    coveredByAncestorDescription = stringResource(R.string.import_state_covered_by_ancestor),
    selectedDescription = stringResource(R.string.import_state_selected),
    unselectedDescription = stringResource(R.string.import_state_unselected),
)

private fun groupedRowShape(isFirst: Boolean, isLast: Boolean): Shape =
    when {
        isFirst && isLast -> RoundedCornerShape(GroupedCornerRadius)
        isFirst -> RoundedCornerShape(
            topStart = GroupedCornerRadius,
            topEnd = GroupedCornerRadius,
        )
        isLast -> RoundedCornerShape(
            bottomStart = GroupedCornerRadius,
            bottomEnd = GroupedCornerRadius,
        )
        else -> RectangleShape
    }

/**
 * 分组行容器：整组仅绘制一条外框（首行含顶部圆角、末行含底部圆角、中间行只画左右边线），
 * 行间只保留单一缩进分隔线，消除逐行完整描边与额外分割线叠加造成的双线/三线。
 */
@Composable
internal fun GroupedRowContainer(
    isFirst: Boolean,
    isLast: Boolean,
    content: @Composable () -> Unit,
) {
    val borderColor = appColors.borderSubtle
    val dividerColor = appColors.borderSubtle
    val density = LocalDensity.current
    val borderWidthPx = with(density) { AppComponentTokens.CardBorderWidth.toPx() }
    val cornerRadiusPx = with(density) { GroupedCornerRadius.toPx() }
    val dividerStartPx = with(density) { Spacing.s56.toPx() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = Spacing.s8,
                end = Spacing.s8,
                top = if (isFirst) AppSpacing.cardGap else Spacing.none,
            ),
    ) {
        Surface(
            color = appColors.surface,
            shape = groupedRowShape(isFirst, isLast),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        drawContent()
                        val stroke = Stroke(width = borderWidthPx)
                        val inset = borderWidthPx / 2f
                        val left = inset
                        val right = size.width - inset
                        val top = inset
                        val bottom = size.height - inset
                        val radius = cornerRadiusPx.coerceAtMost(minOf(size.width, size.height) / 2f)
                        when {
                            isFirst && isLast -> drawRoundRect(
                                color = borderColor,
                                topLeft = androidx.compose.ui.geometry.Offset(left, top),
                                size = androidx.compose.ui.geometry.Size(
                                    (right - left).coerceAtLeast(0f),
                                    (bottom - top).coerceAtLeast(0f),
                                ),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius),
                                style = stroke,
                            )

                            isFirst -> {
                                val path = Path().apply {
                                    moveTo(left, size.height)
                                    lineTo(left, top + radius)
                                    arcTo(
                                        rect = Rect(left, top, left + radius * 2f, top + radius * 2f),
                                        startAngleDegrees = 180f,
                                        sweepAngleDegrees = 90f,
                                        forceMoveTo = false,
                                    )
                                    lineTo(right - radius, top)
                                    arcTo(
                                        rect = Rect(right - radius * 2f, top, right, top + radius * 2f),
                                        startAngleDegrees = 270f,
                                        sweepAngleDegrees = 90f,
                                        forceMoveTo = false,
                                    )
                                    lineTo(right, size.height)
                                }
                                drawPath(path = path, color = borderColor, style = stroke)
                            }

                            isLast -> {
                                val path = Path().apply {
                                    moveTo(left, 0f)
                                    lineTo(left, bottom - radius)
                                    arcTo(
                                        rect = Rect(left, bottom - radius * 2f, left + radius * 2f, bottom),
                                        startAngleDegrees = 180f,
                                        sweepAngleDegrees = -90f,
                                        forceMoveTo = false,
                                    )
                                    lineTo(right - radius, bottom)
                                    arcTo(
                                        rect = Rect(right - radius * 2f, bottom - radius * 2f, right, bottom),
                                        startAngleDegrees = 90f,
                                        sweepAngleDegrees = -90f,
                                        forceMoveTo = false,
                                    )
                                    lineTo(right, 0f)
                                }
                                drawPath(path = path, color = borderColor, style = stroke)
                            }

                            else -> {
                                drawLine(
                                    color = borderColor,
                                    start = androidx.compose.ui.geometry.Offset(left, 0f),
                                    end = androidx.compose.ui.geometry.Offset(left, size.height),
                                    strokeWidth = borderWidthPx,
                                )
                                drawLine(
                                    color = borderColor,
                                    start = androidx.compose.ui.geometry.Offset(right, 0f),
                                    end = androidx.compose.ui.geometry.Offset(right, size.height),
                                    strokeWidth = borderWidthPx,
                                )
                            }
                        }
                        if (!isLast) {
                            val startX = dividerStartPx.coerceIn(left, right)
                            drawLine(
                                color = dividerColor,
                                start = androidx.compose.ui.geometry.Offset(startX, bottom),
                                end = androidx.compose.ui.geometry.Offset(right, bottom),
                                strokeWidth = borderWidthPx,
                            )
                        }
                    },
            ) {
                content()
            }
        }
    }
}

@Composable
private fun ImportedFolderMarkerLabel(
    status: ImportedFolderStatus,
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = when (status) {
        ImportedFolderStatus.NONE -> return
        ImportedFolderStatus.EXACT -> stringResource(R.string.import_marker_imported)
        ImportedFolderStatus.ANCESTOR_IMPORTED -> stringResource(R.string.import_marker_ancestor_imported)
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = when {
            checked -> appColors.onAccentContainer
            status == ImportedFolderStatus.EXACT -> appColors.accent
            else -> appColors.textTertiary
        },
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
internal fun CurrentFolderCard(
    node: ImportFolderTreeNode,
    currentPath: String,
    selectedPaths: Set<String>,
    onToggleSelection: () -> Unit,
    importedStatus: ImportedFolderStatus = ImportedFolderStatus.NONE,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val normalizedPath = MediaFolderTree.normalizePath(currentPath)
    val directlySelected = normalizedPath in selectedPaths
    val coveredByAncestor = MediaFolderTree.isCoveredBySelectedAncestor(normalizedPath, selectedPaths)
    val checked = directlySelected || coveredByAncestor
    val selectionEnabled = enabled && !coveredByAncestor
    val folderStatusText = when {
        coveredByAncestor -> stringResource(R.string.import_current_folder_covered)
        directlySelected -> stringResource(R.string.import_current_folder_selected)
        else -> stringResource(R.string.import_current_folder_unselected)
    }
    val cardShape = MaterialTheme.shapes.medium
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = cardShape,
        drawPressOverlay = true,
    )
    val backgroundColor by animateColorAsState(
        targetValue = if (checked) appColors.accentContainer else appColors.surface,
        animationSpec = tween(MotionDuration.Fast, easing = MotionEasing.Emphasized),
        label = "current-folder-bg",
    )

    CompositionLocalProvider(LocalIndication provides focusIndication) {
        Surface(
            shape = cardShape,
            color = backgroundColor,
            border = BorderStroke(
                if (checked) AppComponentTokens.SelectionBorderWidth else AppComponentTokens.CardBorderWidth,
                if (checked) appColors.accent else appColors.borderSubtle,
            ),
            modifier = modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = checked,
                        enabled = selectionEnabled,
                        role = Role.Checkbox,
                        onValueChange = { onToggleSelection() },
                    )
                    .padding(start = Spacing.s4, end = Spacing.s16, top = Spacing.s8, bottom = Spacing.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = null,
                    enabled = selectionEnabled,
                    colors = appCheckboxColors(),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.import_current_folder_format, node.name),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (checked) appColors.onAccentContainer else appColors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(Spacing.s4))
                    Text(
                        text = folderStatusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (checked) appColors.onAccentContainer else appColors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (importedStatus != ImportedFolderStatus.NONE) {
                        Spacer(Modifier.height(Spacing.s4))
                        ImportedFolderMarkerLabel(status = importedStatus, checked = checked)
                    }
                }
                Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${node.recursiveMediaCount}",
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = if (checked) appColors.onAccentContainer else appColors.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.import_media_unit),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (checked) appColors.onAccentContainer else appColors.textTertiary,
                    )
                }
            }
        }
    }
}

@Composable
internal fun FolderNodeRow(
    node: ImportFolderTreeNode,
    selected: Boolean,
    coveredByAncestor: Boolean,
    onEnter: () -> Unit,
    onToggleSelection: () -> Unit,
    importedStatus: ImportedFolderStatus = ImportedFolderStatus.NONE,
    enabled: Boolean = true,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val checked = selected || coveredByAncestor
    val checkboxEnabled = enabled && !coveredByAncestor
    val selectDescription = stringResource(R.string.import_folder_select_content_description, node.name)
    val mediaText = pluralStringResource(
        R.plurals.import_folder_meta_media_format,
        node.recursiveMediaCount,
        node.recursiveMediaCount,
    )
    val childrenSuffix = if (node.children.isNotEmpty()) {
        pluralStringResource(
            R.plurals.import_folder_meta_children_suffix,
            node.children.size,
            node.children.size,
        )
    } else {
        ""
    }
    val coveredSuffix = if (coveredByAncestor) {
        stringResource(R.string.import_folder_meta_covered_suffix)
    } else {
        ""
    }
    val folderMetaText = mediaText + childrenSuffix + coveredSuffix
    val backgroundColor by animateColorAsState(
        targetValue = if (checked) appColors.accentContainer else appColors.surface,
        animationSpec = tween(MotionDuration.Fast, easing = MotionEasing.Emphasized),
        label = "folder-row-bg",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(AppComponentTokens.TouchTarget)
                .toggleable(
                    value = checked,
                    enabled = checkboxEnabled,
                    role = Role.Checkbox,
                    onValueChange = { onToggleSelection() },
                )
                .semantics {
                    contentDescription = selectDescription
                },
            contentAlignment = Alignment.Center,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                enabled = checkboxEnabled,
                colors = appCheckboxColors(),
            )
        }
        Spacer(Modifier.width(Spacing.s8))
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(
                    enabled = enabled,
                    onClickLabel = stringResource(R.string.import_enter_folder_action),
                    role = Role.Button,
                    onClick = onEnter,
                )
                .padding(vertical = Spacing.s12, horizontal = Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.FolderOpen,
                contentDescription = null,
                tint = if (checked) appColors.accent else appColors.textSecondary,
                modifier = Modifier.size(AppIconSize.s22),
            )
            Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (checked) appColors.onAccentContainer else appColors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = folderMetaText,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = if (checked) appColors.onAccentContainer else appColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (importedStatus != ImportedFolderStatus.NONE) {
                    Spacer(Modifier.height(Spacing.s4))
                    ImportedFolderMarkerLabel(status = importedStatus, checked = checked)
                }
            }
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = if (checked) appColors.onAccentContainer else appColors.textTertiary,
                modifier = Modifier
                    .size(AppIconSize.s20)
                    .scale(scaleX = if (isRtl) -1f else 1f, scaleY = 1f),
            )
            Spacer(Modifier.width(Spacing.s12))
        }
    }
}

@Composable
internal fun DirectMediaRow(candidate: MediaCandidate) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (candidate.mediaType == MediaType.VIDEO) {
                AppIcons.Movie
            } else {
                AppIcons.MusicNote
            },
            contentDescription = if (candidate.mediaType == MediaType.VIDEO) {
                stringResource(R.string.import_media_type_video)
            } else {
                stringResource(R.string.import_media_type_audio)
            },
            tint = appColors.textSecondary,
            modifier = Modifier.size(AppIconSize.s18),
        )
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Text(
            text = candidate.title,
            style = MaterialTheme.typography.bodyMedium,
            color = appColors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (candidate.durationMs > 0L) {
            Spacer(Modifier.width(AppSpacing.inlineGap))
            Text(
                text = formatDuration(candidate.durationMs),
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = appColors.textTertiary,
            )
        }
    }
}
