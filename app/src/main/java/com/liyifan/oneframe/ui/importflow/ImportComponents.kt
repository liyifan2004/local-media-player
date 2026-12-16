/*
[INPUT]: 依赖 Compose Material3、图标、foundation、foundation.selection.toggleable、动画；依赖 ui.formatDuration、ui.theme；依赖 domain.MediaFolderTree、ImportFolderTreeNode、MediaCandidate、MediaType、ImportedFolderMarkerPolicy、ImportedFolderStatus、ImportSelectionPreviewPolicy
[OUTPUT]: 提供内部可组合函数 ImportBottomBar（展示已选文件夹数、媒体数与预计占用大小）、LimitedAccessBanner、GroupedRowContainer、CurrentFolderCard、FolderNodeRow、DirectMediaRow；提供内部纯函数 folderSelectionStateDescription 供单元测试
[POS]: ui/importflow 的导入页行组件与底部汇总栏。ImportScreen 的 LazyColumn 与底栏调用这些组件，自身不持有页面状态，仅通过参数接收节点、选中集合、已导入标记状态与回调；已导入标记以 labelSmall 辅助文字显示在文件夹行内，勾选状态不受影响。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.domain.ImportFolderTreeNode
import com.liyifan.oneframe.domain.ImportSelectionPreviewPolicy
import com.liyifan.oneframe.domain.ImportedFolderMarkerPolicy
import com.liyifan.oneframe.domain.ImportedFolderStatus
import com.liyifan.oneframe.domain.MediaCandidate
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

@Composable
internal fun ImportBottomBar(
    folderCount: Int,
    mediaCount: Int,
    totalSizeBytes: Long,
    isImporting: Boolean,
    errorMessage: String?,
    onImportClick: () -> Unit,
) {
    Surface(color = appColors.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AppSpacing.screenHorizontal, vertical = Spacing.s12),
        ) {
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.error,
                )
                Spacer(Modifier.height(AppSpacing.inlineGap))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "已选 $folderCount 个文件夹",
                        style = MaterialTheme.typography.titleSmall,
                        color = appColors.textPrimary,
                    )
                    Spacer(Modifier.height(Spacing.s4))
                    Text(
                        text = "共 $mediaCount 个媒体文件 · 保留原有层级",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = appColors.textSecondary,
                    )
                    Spacer(Modifier.height(Spacing.s4))
                    Text(
                        text = "预计占用 ${ImportSelectionPreviewPolicy.formatSelectionSize(totalSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = appColors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            AppPrimaryButton(
                text = if (isImporting) "正在导入…" else "导入到媒体库",
                onClick = onImportClick,
                enabled = folderCount > 0 && !isImporting,
                loading = isImporting,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun LimitedAccessBanner(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = appColors.surfaceElevated,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = Spacing.s12, end = Spacing.s4, top = Spacing.s4, bottom = Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = appColors.warning,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(AppSpacing.inlineGap))
            Text(
                text = "当前仅能读取你允许的部分视频。如需导入更多视频，请开启全部访问权限。",
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onOpenSettings) {
                Text("去设置", color = appColors.accent)
            }
        }
    }
}

private val GroupedCornerRadius = 12.dp

internal fun folderSelectionStateDescription(selected: Boolean, coveredByAncestor: Boolean): String =
    when {
        coveredByAncestor -> "已包含在上级文件夹中"
        selected -> "已选中"
        else -> "未选中"
    }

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

@Composable
internal fun GroupedRowContainer(
    isFirst: Boolean,
    isLast: Boolean,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = Spacing.s8,
                end = Spacing.s8,
                top = if (isFirst) AppSpacing.cardGap else 0.dp,
            ),
    ) {
        Surface(
            color = appColors.surface,
            shape = groupedRowShape(isFirst, isLast),
            border = BorderStroke(1.dp, appColors.borderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            content()
        }
        if (!isLast) {
            HorizontalDivider(
                color = appColors.borderSubtle,
                modifier = Modifier.padding(start = Spacing.s56),
            )
        }
    }
}

@Composable
private fun ImportedFolderMarkerLabel(
    status: ImportedFolderStatus,
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = ImportedFolderMarkerPolicy.label(status) ?: return
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = when {
            checked -> appColors.onAccentContainer.copy(alpha = 0.86f)
            status == ImportedFolderStatus.EXACT -> appColors.accent
            else -> appColors.textTertiary
        },
        maxLines = 1,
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
) {
    val normalizedPath = MediaFolderTree.normalizePath(currentPath)
    val directlySelected = normalizedPath in selectedPaths
    val coveredByAncestor = MediaFolderTree.isCoveredBySelectedAncestor(normalizedPath, selectedPaths)
    val checked = directlySelected || coveredByAncestor
    val enabled = !coveredByAncestor
    val backgroundColor by animateColorAsState(
        targetValue = if (checked) appColors.accentContainer else appColors.surface,
        label = "current-folder-bg",
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = backgroundColor,
        border = BorderStroke(1.dp, if (checked) appColors.accent.copy(alpha = 0.5f) else appColors.borderSubtle),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = { onToggleSelection() },
                )
                .semantics {
                    stateDescription = folderSelectionStateDescription(directlySelected, coveredByAncestor)
                }
                .padding(start = Spacing.s4, end = Spacing.s16, top = Spacing.s8, bottom = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                colors = CheckboxDefaults.colors(
                    checkedColor = appColors.accent,
                    checkmarkColor = appColors.onAccent,
                    uncheckedColor = appColors.textSecondary,
                    disabledCheckedColor = appColors.accent,
                    disabledUncheckedColor = appColors.textTertiary,
                ),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "当前文件夹 · ${node.name}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (checked) appColors.onAccentContainer else appColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = when {
                        coveredByAncestor -> "已包含在上级所选文件夹中"
                        directlySelected -> "将导入此文件夹及全部子文件夹"
                        else -> "勾选后导入此文件夹及全部子文件夹"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (checked) appColors.onAccentContainer.copy(alpha = 0.86f) else appColors.textSecondary,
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
                    text = "个媒体",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (checked) appColors.onAccentContainer.copy(alpha = 0.8f) else appColors.textTertiary,
                )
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
) {
    val checked = selected || coveredByAncestor
    val checkboxEnabled = !coveredByAncestor
    val backgroundColor by animateColorAsState(
        targetValue = if (checked) appColors.accentContainer else appColors.surface,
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
                .size(48.dp)
                .toggleable(
                    value = checked,
                    enabled = checkboxEnabled,
                    role = Role.Checkbox,
                    onValueChange = { onToggleSelection() },
                )
                .semantics {
                    stateDescription = folderSelectionStateDescription(selected, coveredByAncestor)
                },
            contentAlignment = Alignment.Center,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                enabled = checkboxEnabled,
                colors = CheckboxDefaults.colors(
                    checkedColor = appColors.accent,
                    checkmarkColor = appColors.onAccent,
                    uncheckedColor = appColors.textSecondary,
                    disabledCheckedColor = appColors.accent,
                    disabledUncheckedColor = appColors.textTertiary,
                ),
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(
                    onClickLabel = "进入文件夹",
                    role = Role.Button,
                    onClick = onEnter,
                )
                .padding(vertical = Spacing.s12, horizontal = Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(
                        if (checked) appColors.accent.copy(alpha = 0.16f) else appColors.surfaceElevated,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = appColors.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (checked) appColors.onAccentContainer else appColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = buildString {
                        append("${node.recursiveMediaCount} 个媒体文件")
                        if (node.children.isNotEmpty()) {
                            append(" · ${node.children.size} 个子文件夹")
                        }
                        if (coveredByAncestor) append(" · 已包含在上级中")
                    },
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = if (checked) appColors.onAccentContainer.copy(alpha = 0.86f) else appColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (importedStatus != ImportedFolderStatus.NONE) {
                    Spacer(Modifier.height(Spacing.s4))
                    ImportedFolderMarkerLabel(status = importedStatus, checked = checked)
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = if (checked) appColors.onAccentContainer else appColors.textTertiary,
                modifier = Modifier.size(20.dp),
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
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(appColors.surfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (candidate.mediaType == MediaType.VIDEO) {
                    Icons.Rounded.Movie
                } else {
                    Icons.Rounded.MusicNote
                },
                contentDescription = if (candidate.mediaType == MediaType.VIDEO) "视频" else "音频",
                tint = appColors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Text(
            text = candidate.title,
            style = MaterialTheme.typography.bodyMedium,
            color = appColors.textPrimary,
            maxLines = 1,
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
