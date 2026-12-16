/*
[INPUT]: 依赖 Compose Material3、图标、foundation、foundation.selection.toggleable、动画、activity-result、lifecycle-runtime-compose；依赖同包 ImportViewModel、MediaPermissions；依赖 ui.findActivity、ui.formatDuration、ui.theme；依赖 ui.components（AppTopBar、AppPrimaryButton、AppSecondaryButton、BreadcrumbBar、SectionHeader、EmptyState、DelayedLoadingIndicator）；依赖 domain.MediaFolderTree、ImportFolderTreeNode、ImportSummary、MediaCandidate
[OUTPUT]: 导出 ImportRoute 与 ImportScreen 可组合函数；导出内部纯函数 folderSelectionStateDescription 供单元测试
[POS]: ui/importflow 的导入页面。先处理媒体读取权限（兼容 Android 14 部分授权），再以系统文件夹层级浏览：紧凑面包屑、当前文件夹整夹选择卡、外层 LazyColumn 虚拟化的子文件夹行（整行 Checkbox 切换 + 内容区按钮进入）与直属媒体行分组；有选中项时才出现底部汇总与确认按钮。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.domain.ImportFolderTreeNode
import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.MediaCandidate
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.BreadcrumbBar
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.findActivity
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

@Composable
fun ImportRoute(
    viewModel: ImportViewModel,
    onBack: () -> Unit,
    onImported: (ImportSummary) -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var hasPermission by remember { mutableStateOf(MediaPermissions.hasPermission(context)) }
    var limitedAccess by remember { mutableStateOf(MediaPermissions.hasLimitedVisualAccess(context)) }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        val granted = MediaPermissions.hasPermission(context)
        hasPermission = granted
        limitedAccess = MediaPermissions.hasLimitedVisualAccess(context)
        if (granted) {
            permanentlyDenied = false
        } else {
            val activity = context.findActivity()
            permanentlyDenied = activity != null &&
                MediaPermissions.requiredPermissions().none { permission ->
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
                }
        }
    }

    LifecycleResumeEffect(Unit) {
        hasPermission = MediaPermissions.hasPermission(context)
        limitedAccess = MediaPermissions.hasLimitedVisualAccess(context)
        onPauseOrDispose { }
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            viewModel.loadCandidates()
        }
    }

    BackHandler(enabled = hasPermission && uiState.currentPath.isNotEmpty()) {
        viewModel.navigateUp()
    }

    if (!hasPermission) {
        PermissionContent(
            permanentlyDenied = permanentlyDenied,
            onBack = onBack,
            onRequestPermission = {
                permissionLauncher.launch(MediaPermissions.requiredPermissions())
            },
            onOpenSettings = { context.openAppSettings() },
        )
    } else {
        ImportContent(
            uiState = uiState,
            limitedAccess = limitedAccess,
            onBack = onBack,
            onNavigateUp = { if (!viewModel.navigateUp()) onBack() },
            onRefresh = { viewModel.loadCandidates() },
            onOpenSettings = { context.openAppSettings() },
            onEnterDirectory = viewModel::enterDirectory,
            onToggleSelection = viewModel::toggleSelection,
            onImportClick = { viewModel.importSelected(onImported) },
        )
    }
}

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
    )
    startActivity(intent)
}

@Composable
private fun PermissionContent(
    permanentlyDenied: Boolean,
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Scaffold(
        containerColor = appColors.background,
        topBar = {
            AppTopBar(title = "导入文件夹", onBack = onBack)
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            EmptyState(
                icon = Icons.Rounded.Lock,
                title = "需要读取本机媒体",
                description = "用于列出本机的视频和音频文件夹，由你选择要导入的文件夹。应用不会上传任何文件。",
                modifier = Modifier.widthIn(max = 420.dp),
                action = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AppPrimaryButton(
                            text = "允许访问媒体",
                            onClick = onRequestPermission,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (permanentlyDenied) {
                            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                            Text(
                                text = "权限已被拒绝，请到系统设置中为本应用开启媒体权限。",
                                style = MaterialTheme.typography.bodySmall,
                                color = appColors.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                            AppSecondaryButton(
                                text = "打开系统设置",
                                onClick = onOpenSettings,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun ImportContent(
    uiState: ImportUiState,
    limitedAccess: Boolean,
    onBack: () -> Unit,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnterDirectory: (String) -> Unit,
    onToggleSelection: (String) -> Unit,
    onImportClick: () -> Unit,
) {
    val root = uiState.root
    val hasMedia = root != null && root.recursiveMediaCount > 0
    val selectedPaths = remember(uiState.selectedPaths) {
        MediaFolderTree.normalizeSelection(uiState.selectedPaths)
    }
    val folderCount = uiState.selectedFolderCount

    Scaffold(
        containerColor = appColors.background,
        topBar = {
            AppTopBar(
                title = "导入文件夹",
                onBack = { if (uiState.currentPath.isEmpty()) onBack() else onNavigateUp() },
                backContentDescription = if (uiState.currentPath.isEmpty()) "返回媒体库" else "返回上一级",
                actions = {
                    IconButton(onClick = onRefresh, enabled = !uiState.isImporting) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "重新扫描",
                            tint = appColors.textSecondary,
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (hasMedia && folderCount > 0) {
                ImportBottomBar(
                    folderCount = folderCount,
                    mediaCount = uiState.selectedMediaCount,
                    isImporting = uiState.isImporting,
                    errorMessage = uiState.errorMessage,
                    onImportClick = onImportClick,
                )
            }
        },
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        DelayedLoadingIndicator()
                        Spacer(Modifier.height(AppSpacing.blockGap))
                        Text(
                            text = "正在扫描本机媒体…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textSecondary,
                        )
                    }
                }
            }

            root == null && uiState.errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.Info,
                        title = "扫描失败",
                        description = uiState.errorMessage,
                        iconTint = appColors.error,
                        iconContainer = appColors.error.copy(alpha = 0.12f),
                        action = {
                            AppSecondaryButton(text = "重试", onClick = onRefresh)
                        },
                    )
                }
            }

            root == null || !hasMedia -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.FolderOpen,
                        title = "没有找到音视频文件",
                        description = "把视频或音频放到手机的 Movies、Music、Download 等文件夹后，重新扫描。",
                        action = {
                            AppSecondaryButton(text = "重新扫描", onClick = onRefresh)
                        },
                    )
                }
            }

            else -> {
                val currentNode = uiState.currentNode ?: root
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(
                        start = AppSpacing.screenHorizontal - Spacing.s8,
                        end = AppSpacing.screenHorizontal - Spacing.s8,
                        top = AppSpacing.screenTop,
                        bottom = AppSpacing.cardPadding,
                    ),
                ) {
                    var hasPrecedingSection = false
                    fun sectionTopSpacing(): Modifier =
                        if (hasPrecedingSection) Modifier.padding(top = AppSpacing.cardGap) else Modifier

                    if (limitedAccess) {
                        item(key = "limited-banner") {
                            LimitedAccessBanner(
                                onOpenSettings = onOpenSettings,
                                modifier = Modifier.padding(horizontal = Spacing.s8),
                            )
                        }
                        hasPrecedingSection = true
                    }
                    if (uiState.currentPath.isNotEmpty()) {
                        val topSpacing = sectionTopSpacing()
                        item(key = "breadcrumb") {
                            BreadcrumbBar(
                                crumbs = MediaFolderTree.breadcrumbs(uiState.currentPath),
                                onNavigate = onEnterDirectory,
                                modifier = topSpacing,
                            )
                        }
                        hasPrecedingSection = true
                    }
                    val currentFolderSpacing = sectionTopSpacing()
                    item(key = "current-folder") {
                        CurrentFolderCard(
                            node = currentNode,
                            currentPath = uiState.currentPath,
                            selectedPaths = selectedPaths,
                            onToggleSelection = { onToggleSelection(uiState.currentPath) },
                            modifier = currentFolderSpacing.padding(horizontal = Spacing.s8),
                        )
                    }
                    hasPrecedingSection = true
                    if (currentNode.children.isNotEmpty()) {
                        val headerSpacing = sectionTopSpacing()
                        item(key = "children-header") {
                            SectionHeader(
                                title = "子文件夹",
                                meta = "${currentNode.children.size} 个 · 勾选整夹导入",
                                modifier = headerSpacing.padding(horizontal = Spacing.s8),
                            )
                        }
                        itemsIndexed(
                            items = currentNode.children,
                            key = { _, child -> "dir:" + child.path },
                        ) { index, child ->
                            GroupedRowContainer(
                                isFirst = index == 0,
                                isLast = index == currentNode.children.lastIndex,
                            ) {
                                FolderNodeRow(
                                    node = child,
                                    selected = child.path in selectedPaths,
                                    coveredByAncestor = MediaFolderTree.isCoveredBySelectedAncestor(
                                        child.path,
                                        selectedPaths,
                                    ),
                                    onEnter = { onEnterDirectory(child.path) },
                                    onToggleSelection = { onToggleSelection(child.path) },
                                )
                            }
                        }
                        hasPrecedingSection = true
                    }
                    if (currentNode.directMedia.isNotEmpty()) {
                        val headerSpacing = sectionTopSpacing()
                        item(key = "media-header") {
                            SectionHeader(
                                title = "当前文件夹的媒体",
                                meta = "${currentNode.directMedia.size} 个",
                                modifier = headerSpacing.padding(horizontal = Spacing.s8),
                            )
                        }
                        itemsIndexed(
                            items = currentNode.directMedia,
                            key = { _, media -> "media:" + media.uri },
                        ) { index, media ->
                            GroupedRowContainer(
                                isFirst = index == 0,
                                isLast = index == currentNode.directMedia.lastIndex,
                            ) {
                                DirectMediaRow(candidate = media)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportBottomBar(
    folderCount: Int,
    mediaCount: Int,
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
                        style = MaterialTheme.typography.bodySmall,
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
private fun LimitedAccessBanner(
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
private fun GroupedRowContainer(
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
private fun CurrentFolderCard(
    node: ImportFolderTreeNode,
    currentPath: String,
    selectedPaths: Set<String>,
    onToggleSelection: () -> Unit,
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
private fun FolderNodeRow(
    node: ImportFolderTreeNode,
    selected: Boolean,
    coveredByAncestor: Boolean,
    onEnter: () -> Unit,
    onToggleSelection: () -> Unit,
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
private fun DirectMediaRow(candidate: MediaCandidate) {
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
