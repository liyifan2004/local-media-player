/*
[INPUT]: 依赖 Compose Material3、图标、foundation、动画、activity-result、lifecycle-runtime-compose；依赖同包 ImportViewModel、MediaPermissions；依赖 ui.findActivity、ui.formatDuration、ui.theme 颜色；依赖 domain.MediaFolderTree、ImportFolderTreeNode、ImportSummary、MediaCandidate
[OUTPUT]: 导出 ImportRoute 与 ImportScreen 可组合函数
[POS]: ui/importflow 的导入页面。先处理媒体读取权限（兼容 Android 14 部分授权），再以系统文件夹层级浏览：面包屑跳转、当前文件夹整夹选择卡、子文件夹勾选整夹导入、直属媒体预览；底部已选汇总与渐变确认按钮。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.importflow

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
import androidx.compose.ui.graphics.SolidColor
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
import com.liyifan.localmediaplayer.ui.theme.AppAccent
import com.liyifan.localmediaplayer.ui.theme.AppAccentGradient
import com.liyifan.localmediaplayer.ui.theme.AppAccentWarm
import com.liyifan.localmediaplayer.ui.theme.AppBackground
import com.liyifan.localmediaplayer.ui.theme.AppGlassBorder
import com.liyifan.localmediaplayer.ui.theme.AppHeroGradient
import com.liyifan.localmediaplayer.ui.theme.AppSurface
import com.liyifan.localmediaplayer.ui.theme.AppSurfaceElevated
import com.liyifan.localmediaplayer.ui.theme.AppSurfaceHigh
import com.liyifan.localmediaplayer.ui.theme.AppTextPrimary
import com.liyifan.localmediaplayer.ui.theme.AppTextSecondary
import com.liyifan.localmediaplayer.ui.theme.AppTextTertiary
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
private fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val background: Brush = if (enabled) {
        Brush.horizontalGradient(AppAccentGradient)
    } else {
        SolidColor(AppSurfaceHigh)
    }
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = AppBackground,
                    strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) AppBackground else AppTextTertiary,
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
        containerColor = AppBackground,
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
                    containerColor = AppBackground,
                    titleContentColor = AppTextPrimary,
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(Brush.linearGradient(AppHeroGradient)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(42.dp),
                    )
                }
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = "需要读取本机媒体",
                    style = MaterialTheme.typography.headlineSmall,
                    color = AppTextPrimary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "用于列出本机的视频和音频文件夹，由你选择要导入的文件夹。应用不会上传任何文件。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTextSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(26.dp))
                GradientButton(
                    text = "允许访问媒体",
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (permanentlyDenied) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "权限已被拒绝，请到系统设置中为本应用开启媒体权限。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AppGlassBorder),
                    ) {
                        Text("打开系统设置", color = AppTextPrimary)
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
        containerColor = AppBackground,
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
                            color = AppTextTertiary,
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
                        border = BorderStroke(1.dp, AppGlassBorder),
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        IconButton(onClick = onRefresh, enabled = !uiState.isImporting, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "重新扫描",
                                tint = AppAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppBackground,
                    titleContentColor = AppTextPrimary,
                ),
            )
        },
        bottomBar = {
            if (hasMedia) {
                Surface(color = AppSurface) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        uiState.errorMessage?.let { message ->
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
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
                                    color = AppTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (folderCount > 0) {
                                        "共 ${uiState.selectedMediaCount} 个媒体文件 · 保留原有层级"
                                    } else {
                                        "可勾选子文件夹，也可勾选当前文件夹整夹导入"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppTextSecondary,
                                )
                            }
                            if (folderCount > 0) {
                                Surface(
                                    color = AppAccent.copy(alpha = 0.14f),
                                    shape = CircleShape,
                                ) {
                                    Text(
                                        text = "$folderCount",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AppAccent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        GradientButton(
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
                        CircularProgressIndicator(color = AppAccent)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "正在扫描本机媒体…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppTextSecondary,
                        )
                    }
                }
            }

            root == null && uiState.errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(14.dp)) {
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
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(30.dp))
                                .background(Brush.linearGradient(AppHeroGradient)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                        Text(
                            text = "没有找到音视频文件",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppTextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "把视频或音频放到手机的 Movies、Music、Download 等文件夹后，点右上角重新扫描。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppTextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        OutlinedButton(
                            onClick = onRefresh,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AppGlassBorder),
                        ) {
                            Text("重新扫描", color = AppTextPrimary)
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
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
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
        color = AppSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AppGlassBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = AppAccentWarm,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "当前仅能读取你允许的部分视频。如需导入更多视频，请开启全部访问权限。",
                style = MaterialTheme.typography.bodySmall,
                color = AppTextSecondary,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onOpenSettings) {
                Text("去设置", color = AppAccent)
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
        color = AppSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AppGlassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = AppAccent,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(16.dp),
            )
            crumbs.forEachIndexed { index, crumb ->
                val isCurrent = index == crumbs.lastIndex
                Text(
                    text = crumb.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = if (isCurrent) AppAccent else AppTextSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isCurrent) AppAccent.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable(enabled = !isCurrent) { onOpenDirectory(crumb.path) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                if (!isCurrent) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = AppTextTertiary,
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
        targetValue = if (checked) AppAccent.copy(alpha = 0.12f) else AppSurface,
        label = "current-folder-bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) AppAccent.copy(alpha = 0.55f) else AppGlassBorder,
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
                .padding(start = 4.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { if (enabled) onToggleSelection() },
                enabled = enabled,
                colors = CheckboxDefaults.colors(
                    checkedColor = AppAccent,
                    uncheckedColor = AppTextSecondary,
                ),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "当前文件夹 · ${node.name}",
                    style = MaterialTheme.typography.titleSmall,
                    color = AppTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        coveredByAncestor -> "已包含在上级所选文件夹中"
                        directlySelected -> "将导入此文件夹及全部子文件夹"
                        else -> "勾选后导入此文件夹及全部子文件夹"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (directlySelected) AppAccent else AppTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${node.recursiveMediaCount}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (checked) AppAccent else AppTextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "个媒体",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppTextTertiary,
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
        targetValue = if (checked) AppAccent.copy(alpha = 0.10f) else AppSurface,
        label = "folder-row-bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) AppAccent.copy(alpha = 0.45f) else AppGlassBorder,
        label = "folder-row-border",
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { if (checkboxEnabled) onToggleSelection() },
                enabled = checkboxEnabled,
                colors = CheckboxDefaults.colors(
                    checkedColor = AppAccent,
                    uncheckedColor = AppTextSecondary,
                ),
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onEnter)
                    .padding(vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFF3A2A12)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = AppAccentWarm,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = node.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = AppTextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append("${node.recursiveMediaCount} 个媒体文件")
                            if (node.children.isNotEmpty()) {
                                append(" · ${node.children.size} 个子文件夹")
                            }
                            if (coveredByAncestor) append(" · 已包含在上级中")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "进入文件夹",
                    tint = AppTextTertiary,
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
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AppSurfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (candidate.mediaType == MediaType.VIDEO) {
                    Icons.Rounded.Movie
                } else {
                    Icons.Rounded.MusicNote
                },
                contentDescription = if (candidate.mediaType == MediaType.VIDEO) "视频" else "音频",
                tint = AppTextSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = candidate.title,
            style = MaterialTheme.typography.bodyMedium,
            color = AppTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = formatDuration(candidate.durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = AppTextTertiary,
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
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(AppAccentGradient)),
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = AppTextPrimary,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = AppTextTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
