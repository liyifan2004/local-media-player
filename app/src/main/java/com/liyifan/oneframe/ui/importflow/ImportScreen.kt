/*
[INPUT]: 依赖 Compose Material3、图标、foundation（lazy、layout、verticalScroll）、activity-result、ui.focus（FocusRequester、focusRequester、focusRestorer）、semantics（contentDescription、paneTitle、semantics、stateDescription）、lifecycle-runtime-compose；依赖 ui.res.stringResource 与 R.string 导入页资源；依赖同包 ImportViewModel（ImportUiState、pendingNotice）、ImportNotice、MediaPermissions、ImportComponents、ImportSearchBar（ImportSearchInput）、ImportSearchResults（FolderSearchResults）；依赖 ui.findActivity、ui.theme；依赖 ui.components（AppTopBar、AppPrimaryButton、AppSecondaryButton、AppTextButton、AppAlertDialog、AlertDialogInitialFocus、BreadcrumbBar、SectionHeader、EmptyState、DelayedLoadingIndicator、AppSnackbarHost、rememberInitialScreenFocusRequester、initialFocusGroup）；依赖 domain.MediaFolderTree、FolderTreeSearchPolicy、ImportedFolderMarkerPolicy、ImportSummary
[OUTPUT]: 导出 ImportRoute 与 ImportScreen 可组合函数（内部含 importErrorMessageText 与 formatImportNotice）
[POS]: ui/importflow 的导入页面主体。ImportRoute 处理媒体权限：视频或音频任一授权可进入并展示限制访问横幅，权限级别（无/部分/完整）变化触发重扫，永久拒绝状态持久化到 SharedPreferences，拒绝后展示可见说明并提供「暂不授权，返回媒体库」，永久拒绝时主按钮切换为打开系统设置；pendingNotice 先消费再展示；ImportContent 顶栏返回仅负责层级返回并以 paneTitle 标注页面，关闭搜索后焦点回到搜索按钮，刷新按钮在扫描中禁用并播报扫描状态；底栏展示已选文件夹名并提供可逐项移除的已选清单弹窗；导入中禁用勾选/进入目录/搜索；扫描失败空态使用错误图标与主按钮重试。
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppTextButton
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

private const val IMPORT_PERMISSION_PREFS = "import_permission_state"
private const val KEY_PERMANENTLY_DENIED = "permanently_denied"

@Composable
fun ImportRoute(
    viewModel: ImportViewModel,
    onBack: () -> Unit,
    onImported: (ImportSummary) -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val permissionPrefs = remember(context) {
        context.applicationContext.getSharedPreferences(IMPORT_PERMISSION_PREFS, Context.MODE_PRIVATE)
    }
    var hasPermission by remember { mutableStateOf(MediaPermissions.hasPermission(context)) }
    var limitedAccess by remember { mutableStateOf(MediaPermissions.hasLimitedAccess(context)) }
    var permanentlyDenied by rememberSaveable {
        mutableStateOf(permissionPrefs.getBoolean(KEY_PERMANENTLY_DENIED, false))
    }
    var deniedOnce by rememberSaveable { mutableStateOf(false) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        val granted = MediaPermissions.hasPermission(context)
        hasPermission = granted
        limitedAccess = MediaPermissions.hasLimitedAccess(context)
        if (granted) {
            deniedOnce = false
            permanentlyDenied = false
            permissionPrefs.edit().putBoolean(KEY_PERMANENTLY_DENIED, false).apply()
        } else {
            deniedOnce = true
            val activity = context.findActivity()
            val permanent = activity != null &&
                MediaPermissions.requiredPermissions().none { permission ->
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
                }
            permanentlyDenied = permanent
            if (permanent) {
                permissionPrefs.edit().putBoolean(KEY_PERMANENTLY_DENIED, true).apply()
            }
        }
    }

    LifecycleResumeEffect(Unit) {
        val granted = MediaPermissions.hasPermission(context)
        hasPermission = granted
        limitedAccess = MediaPermissions.hasLimitedAccess(context)
        if (granted) {
            deniedOnce = false
            if (permanentlyDenied) {
                permanentlyDenied = false
                permissionPrefs.edit().putBoolean(KEY_PERMANENTLY_DENIED, false).apply()
            }
        } else if (!permanentlyDenied && deniedOnce) {
            val activity = context.findActivity()
            if (activity != null && MediaPermissions.requiredPermissions().none { permission ->
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
                }
            ) {
                permanentlyDenied = true
                permissionPrefs.edit().putBoolean(KEY_PERMANENTLY_DENIED, true).apply()
            }
        }
        onPauseOrDispose { }
    }

    val permissionLevel = when {
        hasPermission && !limitedAccess -> 2
        hasPermission -> 1
        else -> 0
    }
    LaunchedEffect(permissionLevel) {
        if (hasPermission) {
            viewModel.loadCandidates()
        }
    }

    LaunchedEffect(uiState.currentPath) {
        searchExpanded = false
    }

    LaunchedEffect(uiState.pendingNotice, context) {
        val notice = uiState.pendingNotice ?: return@LaunchedEffect
        val message = formatImportNotice(context, notice)
        viewModel.consumeNotice()
        snackbarHostState.showSnackbar(message)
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
            deniedOnce = deniedOnce,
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
    deniedOnce: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val initialFocusRequester = rememberInitialScreenFocusRequester(isReady = true)
    val pageTitle = stringResource(R.string.import_title)
    Scaffold(
        modifier = Modifier.semantics { paneTitle = pageTitle },
        containerColor = appColors.background,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AppTopBar(title = pageTitle, onBack = onBack)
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
                        if (permanentlyDenied) {
                            AppStatusMessage(
                                text = stringResource(R.string.import_permission_denied_message),
                                severity = AppMessageSeverity.ERROR,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                            AppPrimaryButton(
                                text = stringResource(R.string.import_open_system_settings),
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(initialFocusRequester),
                            )
                        } else {
                            if (deniedOnce) {
                                AppStatusMessage(
                                    text = stringResource(R.string.import_permission_denied_soft_message),
                                    severity = AppMessageSeverity.WARNING,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                            }
                            AppPrimaryButton(
                                text = stringResource(R.string.import_allow_media_access),
                                onClick = onRequestPermission,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(initialFocusRequester),
                            )
                        }
                        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                        AppSecondaryButton(
                            text = stringResource(R.string.import_permission_skip),
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth(),
                        )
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
    val selectedFolderEntries = remember(root, selectedPaths) {
        val tree = root
        if (tree == null) {
            emptyList()
        } else {
            selectedPaths.mapNotNull { path ->
                MediaFolderTree.findNode(tree, path)?.let { node -> path to node.name }
            }
        }
    }
    var showSelectedFoldersDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(selectedFolderEntries.isEmpty()) {
        if (selectedFolderEntries.isEmpty()) showSelectedFoldersDialog = false
    }
    val searchButtonFocusRequester = remember { FocusRequester() }
    var wasSearchExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(searchExpanded) {
        if (wasSearchExpanded && !searchExpanded && hasMedia) {
            runCatching { searchButtonFocusRequester.requestFocus() }
        }
        wasSearchExpanded = searchExpanded
    }
    val importTitle = stringResource(R.string.import_title)

    Scaffold(
        modifier = Modifier.semantics { paneTitle = importTitle },
        containerColor = appColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AppTopBar(
                title = importTitle,
                onBack = {
                    if (uiState.currentPath.isEmpty()) onBack() else onNavigateUp()
                },
                backContentDescription = if (uiState.currentPath.isEmpty()) {
                    stringResource(R.string.import_back_to_library)
                } else {
                    stringResource(R.string.import_back_to_parent)
                },
                actions = {
                    if (hasMedia) {
                        IconButton(
                            onClick = { if (searchExpanded) onCloseSearch() else onOpenSearch() },
                            modifier = Modifier.focusRequester(searchButtonFocusRequester),
                        ) {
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
                    val scanningLabel = stringResource(R.string.import_scanning)
                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isImporting && !uiState.isLoading,
                        modifier = Modifier.semantics {
                            if (uiState.isLoading) stateDescription = scanningLabel
                        },
                    ) {
                        Icon(
                            imageVector = AppIcons.Refresh,
                            contentDescription = if (uiState.isLoading) scanningLabel else stringResource(R.string.import_rescan),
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
                        selectedFolderNames = selectedFolderEntries.map { it.second },
                        onShowSelections = { showSelectedFoldersDialog = true },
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
                        icon = AppIcons.ErrorOutline,
                        title = stringResource(R.string.import_scan_failed_title),
                        description = errorMessageText.orEmpty(),
                        iconTint = appColors.error,
                        iconContainer = appColors.error.copy(alpha = 0.12f),
                        action = {
                            AppPrimaryButton(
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
                            enabled = !uiState.isImporting,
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
                            enabled = !uiState.isImporting,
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
                                    enabled = !uiState.isImporting,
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
                                            enabled = !uiState.isImporting,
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
    if (showSelectedFoldersDialog) {
        val closeLabel = stringResource(R.string.import_close)
        AppAlertDialog(
            onDismissRequest = { showSelectedFoldersDialog = false },
            initialFocus = AlertDialogInitialFocus.DISMISS,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(
                        R.string.import_selected_folders_dialog_title,
                        selectedFolderEntries.size,
                    ),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    selectedFolderEntries.forEach { (path, name) ->
                        val removeDescription = stringResource(
                            R.string.import_selected_folder_remove_description,
                            name,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = appColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            AppTextButton(
                                onClick = { onToggleSelection(path) },
                                enabled = !uiState.isImporting,
                                modifier = Modifier
                                    .heightIn(min = Spacing.s48)
                                    .semantics { contentDescription = removeDescription },
                            ) {
                                Text(
                                    text = stringResource(R.string.import_selected_folder_remove),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (uiState.isImporting) appColors.textTertiary else appColors.accent,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                AppTextButton(
                    onClick = { showSelectedFoldersDialog = false },
                    modifier = Modifier.heightIn(min = Spacing.s48),
                ) {
                    Text(
                        text = closeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = appColors.accent,
                    )
                }
            },
        )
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
    is ImportNotice.DroppedSelections -> context.getString(
        R.string.import_restore_dropped_format,
        notice.count,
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
