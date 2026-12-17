/*
[INPUT]: 依赖 Compose Material3、图标、foundation.lazy、activity-result、ui.focus.focusRequester、lifecycle-runtime-compose；依赖 ui.res.stringResource 与 R.string 导入页资源（import_result_* 与 import_error_*）；依赖同包 ImportViewModel（ImportUiState 的 selectedTotalSizeBytes 与 pendingNotice）、ImportNotice、MediaPermissions、ImportComponents、ImportSearchBar（ImportSearchInput）、ImportSearchResults（FolderSearchResults）；依赖 ui.findActivity、ui.theme；依赖 ui.components（AppTopBar、AppPrimaryButton、AppSecondaryButton、BreadcrumbBar、SectionHeader、EmptyState、DelayedLoadingIndicator、AppSnackbarHost、rememberInitialScreenFocusRequester、initialFocusGroup）、ui.focus.focusRestorer；依赖 domain.MediaFolderTree、FolderTreeSearchPolicy、ImportedFolderMarkerPolicy、ImportSummary
[OUTPUT]: 导出 ImportRoute 与 ImportScreen 可组合函数（内部含 importErrorMessageText 与 formatImportNotice）
[POS]: ui/importflow 的导入页面主体。处理媒体读取权限（视频/音频分类判断，兼容 Android 14 部分授权：视频或音频任一获授权即可进入，未完整授权时展示限制提示横幅）与请求/永久拒绝/限制访问状态；授权后 Scaffold 以 WindowInsets.safeDrawing 消费系统栏与 IME 内边距，底部汇总栏外层使用 imePadding 随软键盘上移且内容区同步收缩（避免双倍留白），装配顶栏（搜索入口 + 重新扫描）、可展开搜索框、状态分支（加载/导入中无树时进度/扫描失败/无媒体/正常）、搜索态扁平结果列表或正常目录 LazyColumn，行组件由 ImportComponents.kt 与 ImportSearchResults.kt 提供；按 state.importedSourcePaths 为当前文件夹、子文件夹与搜索结果传入已导入标记状态；通过 Snackbar 展示并消费离开页面后完成的后台导入结果 pendingNotice；返回键优先清空搜索词或收起搜索面板，再逐级上移；全部页面文案取自字符串资源（values 默认中文、values-en 英文），ViewModel 的 ImportError 经 importErrorMessageText 按当前语言模板渲染原始 detail 或未知错误；TV/键盘输入下权限页与错误/空态聚焦主按钮、正常浏览聚焦内容首项（焦点组落到首个条目），搜索展开时不抢焦点，触屏手机不主动请求。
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.FolderTreeSearchPolicy
import com.liyifan.oneframe.domain.ImportedFolderMarkerPolicy
import com.liyifan.oneframe.domain.ImportedFolderStatus
import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.BreadcrumbBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import com.liyifan.oneframe.ui.findActivity
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.AppLayout

@Composable
fun ImportRoute(
    viewModel: ImportViewModel,
    onBack: () -> Unit,
    onImported: (ImportSummary) -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var hasPermission by remember { mutableStateOf(MediaPermissions.hasPermission(context)) }
    var limitedAccess by remember { mutableStateOf(MediaPermissions.hasLimitedAccess(context)) }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        val granted = MediaPermissions.hasPermission(context)
        hasPermission = granted
        limitedAccess = MediaPermissions.hasLimitedAccess(context)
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
        limitedAccess = MediaPermissions.hasLimitedAccess(context)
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

    LaunchedEffect(uiState.pendingNotice, context) {
        val notice = uiState.pendingNotice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(formatImportNotice(context, notice))
        viewModel.consumeNotice()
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
            snackbarHostState = snackbarHostState,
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
            snackbarHostState = snackbarHostState,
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
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val initialFocusRequester = rememberInitialScreenFocusRequester(isReady = true)
    Scaffold(
        containerColor = appColors.background,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AppTopBar(title = stringResource(R.string.import_title), onBack = onBack)
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            EmptyState(
                icon = AppIcons.Lock,
                title = stringResource(R.string.import_permission_title),
                description = stringResource(R.string.import_permission_description),
                modifier = Modifier.widthIn(max = 420.dp),
                action = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AppPrimaryButton(
                            text = stringResource(R.string.import_allow_media_access),
                            onClick = onRequestPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(initialFocusRequester),
                        )
                        if (permanentlyDenied) {
                            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                            AppStatusMessage(
                                text = stringResource(R.string.import_permission_denied_message),
                                severity = AppMessageSeverity.ERROR,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                            AppSecondaryButton(
                                text = stringResource(R.string.import_open_system_settings),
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

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ImportContent(
    uiState: ImportUiState,
    limitedAccess: Boolean,
    searchExpanded: Boolean,
    snackbarHostState: SnackbarHostState,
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
    val errorMessage = uiState.errorMessage
    val errorMessageText = if (errorMessage == null) {
        null
    } else {
        importErrorMessageText(errorMessage)
    }
    val importedStatusForPath: (String) -> ImportedFolderStatus = { path -> ImportedFolderMarkerPolicy.importedStatus(path, uiState.importedSourcePaths) }
    val initialFocusKey: String? = when {
        uiState.isLoading -> null
        root == null && uiState.errorMessage != null -> "error"
        root == null || !hasMedia -> "empty"
        searchExpanded || searchActive -> null
        else -> "content:${uiState.currentPath}"
    }
    val initialFocusRequester = rememberInitialScreenFocusRequester(
        isReady = initialFocusKey != null,
        key = initialFocusKey,
    )

    Scaffold(
        containerColor = appColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.import_title),
                onBack = {
                    when {
                        uiState.searchQuery.isNotEmpty() -> onClearSearch()
                        searchExpanded -> onCloseSearch()
                        uiState.currentPath.isEmpty() -> onBack()
                        else -> onNavigateUp()
                    }
                },
                backContentDescription = when {
                    uiState.searchQuery.isNotEmpty() -> stringResource(R.string.import_clear_search)
                    searchExpanded -> stringResource(R.string.import_close_search)
                    uiState.currentPath.isEmpty() -> stringResource(R.string.import_back_to_library)
                    else -> stringResource(R.string.import_back_to_parent)
                },
                actions = {
                    if (hasMedia) {
                        IconButton(onClick = { if (searchExpanded) onCloseSearch() else onOpenSearch() }) {
                            Icon(
                                imageVector = if (searchExpanded) AppIcons.Close else AppIcons.Search,
                                contentDescription = if (searchExpanded) {
                                    stringResource(R.string.import_close_search)
                                } else {
                                    stringResource(R.string.import_search_folders)
                                },
                                tint = appColors.textSecondary,
                            )
                        }
                    }
                    IconButton(onClick = onRefresh, enabled = !uiState.isImporting) {
                        Icon(
                            imageVector = AppIcons.Refresh,
                            contentDescription = stringResource(R.string.import_rescan),
                            tint = appColors.textSecondary,
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (hasMedia && folderCount > 0) {
                Box(modifier = Modifier.fillMaxWidth().imePadding()) {
                    ImportBottomBar(
                        folderCount = folderCount,
                        mediaCount = uiState.selectedMediaCount,
                        totalSizeBytes = uiState.selectedTotalSizeBytes,
                        isImporting = uiState.isImporting,
                        errorMessage = errorMessageText,
                        onImportClick = onImportClick,
                    )
                }
            }
        },
    ) { padding ->
        val importingWithoutTree = !uiState.isLoading && uiState.isImporting && root == null
        when {
            uiState.isLoading || importingWithoutTree -> {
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
                            text = stringResource(
                                if (importingWithoutTree) {
                                    R.string.import_importing
                                } else {
                                    R.string.import_scanning
                                },
                            ),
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
                        icon = AppIcons.Info,
                        title = stringResource(R.string.import_scan_failed_title),
                        description = errorMessageText.orEmpty(),
                        iconTint = appColors.error,
                        iconContainer = appColors.error.copy(alpha = 0.12f),
                        action = {
                            AppSecondaryButton(
                                text = stringResource(R.string.import_retry),
                                onClick = onRefresh,
                                modifier = Modifier.focusRequester(initialFocusRequester),
                            )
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
                        icon = AppIcons.FolderOpen,
                        title = stringResource(R.string.import_no_media_title),
                        description = stringResource(R.string.import_no_media_description),
                        action = {
                            AppSecondaryButton(
                                text = stringResource(R.string.import_rescan),
                                onClick = onRefresh,
                                modifier = Modifier.focusRequester(initialFocusRequester),
                            )
                        },
                    )
                }
            }

            else -> {
                val currentNode = uiState.currentNode ?: root
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .consumeWindowInsets(padding),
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
                                .weight(1f)
                                .focusRestorer()
                                .then(
                                    if (initialFocusKey?.startsWith("content") == true) {
                                        Modifier.initialFocusGroup(initialFocusRequester)
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentPadding = PaddingValues(
                                start = AppLayout.groupedInset,
                                end = AppLayout.groupedInset,
                                top = AppSpacing.screenTop,
                                bottom = AppLayout.screenBottom,
                            ),
                        ) {
                            var hasPrecedingSection = false
                            fun sectionTopSpacing(): Modifier =
                                if (hasPrecedingSection) Modifier.padding(top = AppSpacing.cardGap) else Modifier

                            if (limitedAccess) {
                                item(key = "limited-banner") {
                                    LimitedAccessBanner(
                                        onOpenSettings = onOpenSettings,
                                        modifier = Modifier.padding(horizontal = AppLayout.rowContentInset),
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
                                    modifier = currentFolderSpacing.padding(horizontal = AppLayout.rowContentInset),
                                )
                            }
                            hasPrecedingSection = true
                            if (currentNode.children.isNotEmpty()) {
                                val headerSpacing = sectionTopSpacing()
                                item(key = "children-header") {
                                    SectionHeader(
                                        title = stringResource(R.string.import_subfolders_title),
                                        meta = stringResource(
                                            R.string.import_subfolders_meta_format,
                                            currentNode.children.size,
                                        ),
                                        modifier = headerSpacing.padding(horizontal = AppLayout.rowContentInset),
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
                                        title = stringResource(R.string.import_direct_media_title),
                                        meta = stringResource(
                                            R.string.import_section_media_meta_format,
                                            currentNode.directMedia.size,
                                        ),
                                        modifier = headerSpacing.padding(horizontal = AppLayout.rowContentInset),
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

@Composable
private fun importErrorMessageText(error: ImportError): String = when (error) {
    is ImportError.ScanFailed -> stringResource(
        R.string.import_error_scan_failed_format,
        error.detail ?: stringResource(R.string.import_error_unknown),
    )
    is ImportError.ImportFailed -> stringResource(
        R.string.import_error_import_failed_format,
        error.detail ?: stringResource(R.string.import_error_unknown),
    )
}

private fun formatImportNotice(context: Context, notice: ImportNotice): String = when (notice) {
    is ImportNotice.Succeeded -> formatImportSummary(context, notice.summary)
    is ImportNotice.Failed -> context.getString(
        R.string.import_error_import_failed_format,
        notice.detail ?: context.getString(R.string.import_error_unknown),
    )
}

private fun formatImportSummary(context: Context, summary: ImportSummary): String {
    val folderPart = when {
        summary.foldersImported > 0 && summary.foldersReused > 0 -> context.getString(
            R.string.import_result_folders_imported_and_reused,
            summary.foldersImported,
            summary.foldersReused,
        )
        summary.foldersImported > 0 -> context.getString(
            R.string.import_result_folders_imported,
            summary.foldersImported,
        )
        summary.foldersReused > 0 -> context.getString(R.string.import_result_folders_reused)
        else -> return context.getString(R.string.import_result_no_media)
    }
    val filePart = when {
        summary.filesImported > 0 && summary.filesSkipped > 0 -> context.getString(
            R.string.import_result_file_imported_and_skipped,
            summary.filesImported,
            summary.filesSkipped,
        )
        summary.filesImported > 0 -> context.getString(
            R.string.import_result_file_imported,
            summary.filesImported,
        )
        summary.filesSkipped > 0 -> context.getString(
            R.string.import_result_file_skipped,
            summary.filesSkipped,
        )
        else -> return folderPart
    }
    return folderPart + context.getString(R.string.import_result_separator) + filePart
}
