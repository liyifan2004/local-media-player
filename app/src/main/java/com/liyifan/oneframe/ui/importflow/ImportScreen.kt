/*
[INPUT]: 依赖 Compose Material3、图标、foundation.lazy、activity-result、lifecycle-runtime-compose；依赖同包 ImportViewModel（ImportUiState 的 selectedTotalSizeBytes）、MediaPermissions、ImportComponents、ImportSearchBar（ImportSearchInput）、ImportSearchResults（FolderSearchResults）；依赖 ui.findActivity、ui.theme；依赖 ui.components（AppTopBar、AppPrimaryButton、AppSecondaryButton、BreadcrumbBar、SectionHeader、EmptyState、DelayedLoadingIndicator）；依赖 domain.MediaFolderTree、FolderTreeSearchPolicy、ImportedFolderMarkerPolicy、ImportSummary
[OUTPUT]: 导出 ImportRoute 与 ImportScreen 可组合函数
[POS]: ui/importflow 的导入页面主体。处理媒体读取权限（兼容 Android 14 部分授权）与请求/永久拒绝/部分授权状态；授权后装配顶栏（搜索入口 + 重新扫描）、可展开搜索框、状态分支（加载/扫描失败/无媒体/正常）、搜索态扁平结果列表或正常目录 LazyColumn，行组件由 ImportComponents.kt 与 ImportSearchResults.kt 提供；按 state.importedSourcePaths 为当前文件夹、子文件夹与搜索结果传入已导入标记状态；返回键优先清空搜索词或收起搜索面板，再逐级上移。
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.domain.FolderTreeSearchPolicy
import com.liyifan.oneframe.domain.ImportedFolderMarkerPolicy
import com.liyifan.oneframe.domain.ImportedFolderStatus
import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.BreadcrumbBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.findActivity
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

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
    var searchExpanded by rememberSaveable { mutableStateOf(false) }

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

    LaunchedEffect(uiState.currentPath) {
        searchExpanded = false
    }

    BackHandler(
        enabled = hasPermission && (
            searchExpanded ||
                uiState.searchQuery.isNotEmpty() ||
                uiState.currentPath.isNotEmpty()
            ),
    ) {
        when {
            uiState.searchQuery.isNotEmpty() -> viewModel.clearSearch()
            searchExpanded -> searchExpanded = false
            else -> viewModel.navigateUp()
        }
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
            searchExpanded = searchExpanded,
            onBack = onBack,
            onNavigateUp = { if (!viewModel.navigateUp()) onBack() },
            onRefresh = { viewModel.loadCandidates() },
            onOpenSettings = { context.openAppSettings() },
            onOpenSearch = { searchExpanded = true },
            onCloseSearch = {
                viewModel.clearSearch()
                searchExpanded = false
            },
            onSearchQueryChange = viewModel::setSearchQuery,
            onClearSearch = viewModel::clearSearch,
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
    searchExpanded: Boolean,
    onBack: () -> Unit,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onEnterDirectory: (String) -> Unit,
    onToggleSelection: (String) -> Unit,
    onImportClick: () -> Unit,
) {
    val root = uiState.root
    val hasMedia = root != null && root.recursiveMediaCount > 0
    val searchActive = uiState.isSearchActive
    val selectedPaths = remember(uiState.selectedPaths) {
        MediaFolderTree.normalizeSelection(uiState.selectedPaths)
    }
    val folderCount = uiState.selectedFolderCount
    val importedStatusForPath: (String) -> ImportedFolderStatus = { path -> ImportedFolderMarkerPolicy.importedStatus(path, uiState.importedSourcePaths) }

    Scaffold(
        containerColor = appColors.background,
        topBar = {
            AppTopBar(
                title = "导入文件夹",
                onBack = {
                    when {
                        uiState.searchQuery.isNotEmpty() -> onClearSearch()
                        searchExpanded -> onCloseSearch()
                        uiState.currentPath.isEmpty() -> onBack()
                        else -> onNavigateUp()
                    }
                },
                backContentDescription = when {
                    uiState.searchQuery.isNotEmpty() -> "清除搜索"
                    searchExpanded -> "关闭搜索"
                    uiState.currentPath.isEmpty() -> "返回媒体库"
                    else -> "返回上一级"
                },
                actions = {
                    if (hasMedia) {
                        IconButton(onClick = { if (searchExpanded) onCloseSearch() else onOpenSearch() }) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = if (searchExpanded) "关闭搜索" else "搜索文件夹",
                                tint = appColors.textSecondary,
                            )
                        }
                    }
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
                    totalSizeBytes = uiState.selectedTotalSizeBytes,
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    if (searchExpanded || searchActive) {
                        ImportSearchInput(
                            query = uiState.searchQuery,
                            onQueryChange = onSearchQueryChange,
                            onClearQuery = onClearSearch,
                        )
                    }
                    if (searchActive) {
                        val searchRows = remember(root, uiState.searchQuery) {
                            FolderTreeSearchPolicy.visibleRows(root, uiState.searchQuery)
                        }
                        FolderSearchResults(
                            rows = searchRows,
                            selectedPaths = selectedPaths,
                            importedSourcePaths = uiState.importedSourcePaths,
                            limitedAccess = limitedAccess,
                            onOpenSettings = onOpenSettings,
                            onEnterDirectory = onEnterDirectory,
                            onToggleSelection = onToggleSelection,
                            onClearSearch = onClearSearch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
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
                                    importedStatus = importedStatusForPath(uiState.currentPath),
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
                                            importedStatus = importedStatusForPath(child.path),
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
    }
}
