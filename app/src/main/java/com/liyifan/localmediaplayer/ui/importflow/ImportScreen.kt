/*
[INPUT]: 依赖 Compose Material3、图标、foundation、动画、activity-result、lifecycle-runtime-compose；依赖同包 ImportViewModel、MediaPermissions；依赖 ui.findActivity、ui.formatDuration、ui.theme 颜色；依赖 domain.MediaFolderTree、ImportFolderTreeNode、ImportSummary、MediaCandidate
[OUTPUT]: 导出 ImportRoute 与 ImportScreen 可组合函数
[POS]: ui/importflow 的导入页面。先处理媒体读取权限（兼容 Android 14 部分授权），再以系统文件夹层级浏览：面包屑跳转、当前文件夹整夹选择卡、子文件夹勾选整夹导入、直属媒体预览；底部已选汇总与渐变确认按钮。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.importflow

import com.liyifan.localmediaplayer.ui.theme.AppSpacing
import com.liyifan.localmediaplayer.ui.theme.Spacing
import com.liyifan.localmediaplayer.ui.theme.appColors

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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.localmediaplayer.domain.ImportFolderTreeNode
import com.liyifan.localmediaplayer.domain.ImportSummary
import com.liyifan.localmediaplayer.domain.MediaCandidate
import com.liyifan.localmediaplayer.domain.MediaFolderTree
import com.liyifan.localmediaplayer.domain.MediaType
import com.liyifan.localmediaplayer.ui.findActivity
import com.liyifan.localmediaplayer.ui.formatDuration
import kotlinx.coroutines.delay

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
private fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val background: Color = if (enabled) appColors.accent else appColors.surfaceHigh
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = Spacing.s20),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = appColors.onAccent,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(Spacing.s8))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) appColors.onAccent else appColors.textTertiary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
            TopAppBar(
                title = { Text("导入文件夹", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = appColors.background,
                    titleContentColor = appColors.textPrimary,
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Spacing.s32),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(appColors.accentContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = appColors.accent,
                        modifier = Modifier.size(44.dp),
                    )
                }
                Spacer(Modifier.height(Spacing.s24))
                Text(
                    text = "需要读取本机媒体",
                    style = MaterialTheme.typography.headlineSmall,
                    color = appColors.textPrimary,
                )
                Spacer(Modifier.height(Spacing.s12))
                Text(
                    text = "用于列出本机的视频和音频文件夹，由你选择要导入的文件夹。应用不会上传任何文件。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = appColors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Spacing.s28))
                PrimaryActionButton(
                    text = "允许访问媒体",
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (permanentlyDenied) {
                    Spacer(Modifier.height(Spacing.s16))
                    Text(
                        text = "权限已被拒绝，请到系统设置中为本应用开启媒体权限。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(Spacing.s12))
                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, appColors.glassBorder),
                    ) {
                        Text("打开系统设置", color = appColors.textPrimary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        containerColor = appColors.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "导入文件夹",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "选择要收进媒体库的文件夹，层级原样保留",
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.textTertiary,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { if (uiState.currentPath.isEmpty()) onBack() else onNavigateUp() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (uiState.currentPath.isEmpty()) "返回媒体库" else "返回上一级",
                        )
                    }
                },
                actions = {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, appColors.glassBorder),
                        modifier = Modifier.padding(end = Spacing.s8),
                    ) {
                        IconButton(onClick = onRefresh, enabled = !uiState.isImporting, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "重新扫描",
                                tint = appColors.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = appColors.background,
                    titleContentColor = appColors.textPrimary,
                ),
            )
        },
        bottomBar = {
            if (hasMedia) {
                Surface(color = appColors.surface) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = Spacing.s16, vertical = Spacing.s12),
                    ) {
                        uiState.errorMessage?.let { message ->
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.height(Spacing.s8))
                        }
                        val folderCount = uiState.selectedFolderCount
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (folderCount > 0) {
                                        "已选 $folderCount 个文件夹"
                                    } else {
                                        "请勾选要导入的文件夹"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = appColors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (folderCount > 0) {
                                        "共 ${uiState.selectedMediaCount} 个媒体文件 · 保留原有层级"
                                    } else {
                                        "可勾选子文件夹，也可勾选当前文件夹整夹导入"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = appColors.textSecondary,
                                )
                            }
                            if (folderCount > 0) {
                                Surface(
                                    color = appColors.accent.copy(alpha = 0.14f),
                                    shape = CircleShape,
                                ) {
                                    Text(
                                        text = "$folderCount",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = appColors.accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s4),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(Spacing.s12))
                        PrimaryActionButton(
                            text = when {
                                uiState.isImporting -> "正在导入…"
                                folderCount > 0 -> "导入到媒体库"
                                else -> "请先勾选要导入的文件夹"
                            },
                            onClick = onImportClick,
                            enabled = folderCount > 0 && !uiState.isImporting,
                            loading = uiState.isImporting,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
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
                        CircularProgressIndicator(color = appColors.accent)
                        Spacer(Modifier.height(Spacing.s16))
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
                        .padding(padding)
                        .padding(horizontal = Spacing.s32),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(Spacing.s16))
                        OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(16.dp)) {
                            Text("重试")
                        }
                    }
                }
            }

            root == null || !hasMedia -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = Spacing.s32),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(32.dp))
                                .background(appColors.accentContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = appColors.accent,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                        Spacer(Modifier.height(Spacing.s24))
                        Text(
                            text = "没有找到音视频文件",
                            style = MaterialTheme.typography.titleMedium,
                            color = appColors.textPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(Spacing.s8))
                        Text(
                            text = "把视频或音频放到手机的 Movies、Music、Download 等文件夹后，点右上角重新扫描。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(Spacing.s20))
                        OutlinedButton(
                            onClick = onRefresh,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, appColors.glassBorder),
                        ) {
                            Text("重新扫描", color = appColors.textPrimary)
                        }
                    }
                }
            }

            else -> {
                val currentNode = uiState.currentNode ?: root
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(
                        start = AppSpacing.screenHorizontal,
                        end = AppSpacing.screenHorizontal,
                        top = AppSpacing.screenTop,
                        bottom = AppSpacing.cardPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                ) {
                    if (limitedAccess) {
                        item(key = "limited-banner") {
                            LimitedAccessBanner(onOpenSettings = onOpenSettings)
                        }
                    }
                    item(key = "breadcrumb") {
                        ImportBreadcrumbBar(
                            currentPath = uiState.currentPath,
                            onOpenDirectory = onEnterDirectory,
                        )
                    }
                    item(key = "current-folder") {
                        CurrentFolderCard(
                            node = currentNode,
                            currentPath = uiState.currentPath,
                            selectedPaths = selectedPaths,
                            onToggleSelection = { onToggleSelection(uiState.currentPath) },
                        )
                    }
                    if (currentNode.children.isNotEmpty()) {
                        item(key = "children-header") {
                            ImportSectionHeader(
                                title = "子文件夹",
                                subtitle = "${currentNode.children.size} 个 · 点击进入，勾选整夹导入",
                            )
                        }
                        items(
                            items = currentNode.children,
                            key = { "dir-${it.path}" },
                        ) { child ->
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
                    if (currentNode.directMedia.isNotEmpty()) {
                        item(key = "media-header") {
                            ImportSectionHeader(
                                title = "当前文件夹的媒体",
                                subtitle = "${currentNode.directMedia.size} 个 · 导入文件夹时一并收进",
                            )
                        }
                        items(
                            items = currentNode.directMedia,
                            key = { it.uri },
                        ) { media ->
                            DirectMediaRow(candidate = media)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LimitedAccessBanner(onOpenSettings: () -> Unit) {
    Surface(
        color = appColors.surfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, appColors.glassBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.s12, end = Spacing.s4, top = Spacing.s8, bottom = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = appColors.accentWarm,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(Spacing.s8))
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

@Composable
private fun ImportBreadcrumbBar(
    currentPath: String,
    onOpenDirectory: (String) -> Unit,
) {
    val crumbs = remember(currentPath) {
        MediaFolderTree.breadcrumbs(currentPath)
    }
    val scrollState = rememberScrollState()
    LaunchedEffect(currentPath) {
        delay(60L)
        scrollState.animateScrollTo(scrollState.maxValue)
    }
    Surface(
        color = appColors.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, appColors.glassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = appColors.accent,
                modifier = Modifier
                    .padding(end = Spacing.s8)
                    .size(16.dp),
            )
            crumbs.forEachIndexed { index, crumb ->
                val isCurrent = index == crumbs.lastIndex
                Text(
                    text = crumb.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = if (isCurrent) appColors.accent else appColors.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isCurrent) appColors.accent.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable(enabled = !isCurrent) { onOpenDirectory(crumb.path) }
                        .padding(horizontal = Spacing.s8, vertical = Spacing.s4),
                )
                if (!isCurrent) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = appColors.textTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CurrentFolderCard(
    node: ImportFolderTreeNode,
    currentPath: String,
    selectedPaths: Set<String>,
    onToggleSelection: () -> Unit,
) {
    val normalizedPath = MediaFolderTree.normalizePath(currentPath)
    val directlySelected = normalizedPath in selectedPaths
    val coveredByAncestor = MediaFolderTree.isCoveredBySelectedAncestor(normalizedPath, selectedPaths)
    val checked = directlySelected || coveredByAncestor
    val enabled = !coveredByAncestor
    val backgroundColor by animateColorAsState(
        targetValue = if (checked) appColors.accent.copy(alpha = 0.12f) else appColors.surface,
        label = "current-folder-bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) appColors.accent.copy(alpha = 0.55f) else appColors.glassBorder,
        label = "current-folder-border",
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onToggleSelection)
                .padding(start = Spacing.s4, end = Spacing.s16, top = Spacing.s12, bottom = Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { if (enabled) onToggleSelection() },
                enabled = enabled,
                colors = CheckboxDefaults.colors(
                    checkedColor = appColors.accent,
                    uncheckedColor = appColors.textSecondary,
                ),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "当前文件夹 · ${node.name}",
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    fontWeight = FontWeight.Bold,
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
                    color = if (directlySelected) appColors.accent else appColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(Spacing.s12))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${node.recursiveMediaCount}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (checked) appColors.accent else appColors.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "个媒体",
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.textTertiary,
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
        targetValue = if (checked) appColors.accent.copy(alpha = 0.10f) else appColors.surface,
        label = "folder-row-bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) appColors.accent.copy(alpha = 0.45f) else appColors.glassBorder,
        label = "folder-row-border",
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = Spacing.s4, end = Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { if (checkboxEnabled) onToggleSelection() },
                enabled = checkboxEnabled,
                colors = CheckboxDefaults.colors(
                    checkedColor = appColors.accent,
                    uncheckedColor = appColors.textSecondary,
                ),
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onEnter)
                    .padding(vertical = Spacing.s12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF3A2A12)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = appColors.accentWarm,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(Spacing.s12))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = node.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = appColors.textPrimary,
                        fontWeight = FontWeight.Bold,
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
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "进入文件夹",
                    tint = appColors.textTertiary,
                )
            }
        }
    }
}

@Composable
private fun DirectMediaRow(candidate: MediaCandidate) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s8, vertical = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(12.dp))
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
        Spacer(Modifier.width(Spacing.s12))
        Text(
            text = candidate.title,
            style = MaterialTheme.typography.bodyMedium,
            color = appColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(Spacing.s8))
        Text(
            text = formatDuration(candidate.durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = appColors.textTertiary,
        )
    }
}

@Composable
private fun ImportSectionHeader(
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s4, vertical = Spacing.s4)
            .padding(top = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(CircleShape)
                .background(appColors.accent),
        )
        Spacer(Modifier.width(Spacing.s8))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(Spacing.s8))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
