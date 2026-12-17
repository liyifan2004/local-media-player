/*
[INPUT]: 依赖 Compose Material3、图标（含 Rounded.Link）、foundation、lifecycle-runtime-compose、ui.platform.LocalContext、ui.res.stringResource 与 R.string.home_* 首页字符串资源；依赖同包 HomeViewModel、HomeUiState、HomeMessage、HomeMessage.resolveText、HomeComponents（ContinueHeroCard、FolderTile、EmptyHome）、HomeRails（RecentRail、FavoritesRail）、HomeDialogs（ClearRecentDialog、DeleteFolderDialog、RenameFolderDialog）、NetworkMediaDialog；依赖 ui.player（ExternalMediaHandoff、ExternalMediaRequest）、ui.focus.focusRequester、ui.focus.focusRestorer、ui.components（AppTopBar、SectionHeader、HomeSkeletonPlaceholder、rememberInitialScreenFocusRequester、initialFocusGroup）、ui.theme、domain（FolderAliasPolicy、ScreenLayoutPolicy、HomeLibraryPolicy、HomeSection、NetworkMediaPolicy）；焦点控件复用 ui.components 的 AppFocusIconButton
[OUTPUT]: 导出 HomeRoute；文件内私有可组合 HomeScreen；HomeRoute 接收 onFavoritesClick 跳转收藏聚合页与 onOpenNetworkMedia 导航到播放页
[POS]: ui/home 的首页入口与骨架。HomeRoute 收集状态与重新扫描状态并连接清空/移除确认弹窗、重命名文件夹弹窗、网络媒体输入弹窗及导入/扫描/重命名结果 Snackbar，重新扫描结果 HomeMessage 经 LocalContext 按当前语言解析后展示；网络媒体弹窗提交后调用 NetworkMediaPolicy 生成标题与类型、写入 ExternalMediaHandoff 并触发 onOpenNetworkMedia；HomeScreen 组装统一顶栏（含网络媒体入口）、延迟加载指示器、HomeLibraryPolicy.visibleSections 驱动的 挂 focusRestorer 的 LazyVerticalGrid 区块顺序与空态，全部可见文案取自字符串资源 res/values/strings_home.xml（values-en 提供英文翻译），把收藏轨道「查看全部」回调传入 FavoritesRail，并向文件夹卡传入扫描中 folderId、重新扫描回调与重命名请求回调；文件夹名经 FolderAliasPolicy.displayName 展示；TV/键盘输入下就绪后按空态/继续观看/首个文件夹/首条轨道分别请求确定性初始焦点，触屏手机不主动请求。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.FolderAliasPolicy
import com.liyifan.oneframe.domain.HomeLibraryPolicy
import com.liyifan.oneframe.domain.HomeSection
import com.liyifan.oneframe.domain.ImportedFolderOrganizationPolicy
import com.liyifan.oneframe.domain.NetworkMediaPolicy
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.HomeSkeletonPlaceholder
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import com.liyifan.oneframe.ui.player.ExternalMediaHandoff
import com.liyifan.oneframe.ui.player.ExternalMediaRequest
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    importResultMessage: String?,
    onImportResultMessageShown: () -> Unit,
    onImportClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSearchClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onFolderClick: (folderId: Long, path: String) -> Unit,
    onPlayItem: (Long) -> Unit,
    onOpenNetworkMedia: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rescanState by viewModel.rescanState.collectAsStateWithLifecycle()
    val renamingFolderId by viewModel.renamingFolderId.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDelete by remember { mutableStateOf<FolderSummary?>(null) }
    var pendingRename by remember { mutableStateOf<FolderSummary?>(null) }
    var showClearRecentDialog by remember { mutableStateOf(false) }
    var showNetworkMediaDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(importResultMessage) {
        if (importResultMessage != null) {
            snackbarHostState.showSnackbar(importResultMessage)
            onImportResultMessageShown()
        }
    }

    LaunchedEffect(rescanState.message, context) {
        val message = rescanState.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message.resolveText(context))
        viewModel.consumeRescanMessage()
    }

    HomeScreen(
        uiState = uiState,
        scanningFolderId = rescanState.scanningFolderId,
        snackbarHostState = snackbarHostState,
        onImportClick = onImportClick,
        onSettingsClick = onSettingsClick,
        onSearchClick = onSearchClick,
        onHistoryClick = onHistoryClick,
        onFavoritesClick = onFavoritesClick,
        onFolderClick = onFolderClick,
        onPlayItem = onPlayItem,
        onRescanFolderRequest = { viewModel.rescanFolder(it) },
        onExpandFolderRequest = { viewModel.expandFolderIntoChildren(it) },
        onMergeGroupRequest = { viewModel.mergeFoldersIntoParent(it) },
        onRenameFolderRequest = { pendingRename = it },
        onDeleteFolderRequest = { pendingDelete = it },
        onClearRecentRequest = { showClearRecentDialog = true },
        onNetworkMediaClick = { showNetworkMediaDialog = true },
    )

    if (showNetworkMediaDialog) {
        NetworkMediaDialog(
            onPlay = { rawUrl ->
                ExternalMediaHandoff.set(
                    ExternalMediaRequest(
                        uri = rawUrl.trim(),
                        title = NetworkMediaPolicy.titleFromUrl(
                            rawUrl,
                            context.getString(R.string.media_fallback_network),
                        ),
                        mediaType = NetworkMediaPolicy.mediaTypeFromUrl(rawUrl),
                    ),
                )
                onOpenNetworkMedia()
            },
            onDismiss = { showNetworkMediaDialog = false },
        )
    }

    if (showClearRecentDialog) {
        ClearRecentDialog(
            onConfirm = {
                viewModel.clearRecentlyPlayed()
                showClearRecentDialog = false
            },
            onDismiss = { showClearRecentDialog = false },
        )
    }

    pendingDelete?.let { summary ->
        DeleteFolderDialog(
            summary = summary,
            onConfirm = {
                viewModel.deleteFolder(summary.folder.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

    pendingRename?.let { summary ->
        RenameFolderDialog(
            summary = summary,
            busy = renamingFolderId == summary.folder.id,
            onConfirm = { newName, onResult ->
                viewModel.renameFolder(summary.folder.id, newName, onResult)
            },
            onDismiss = { pendingRename = null },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun HomeScreen(
    uiState: HomeUiState,
    scanningFolderId: Long?,
    snackbarHostState: SnackbarHostState,
    onImportClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSearchClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onFolderClick: (folderId: Long, path: String) -> Unit,
    onPlayItem: (Long) -> Unit,
    onRescanFolderRequest: (Long) -> Unit,
    onExpandFolderRequest: (Long) -> Unit,
    onMergeGroupRequest: (String) -> Unit,
    onRenameFolderRequest: (FolderSummary) -> Unit,
    onDeleteFolderRequest: (FolderSummary) -> Unit,
    onClearRecentRequest: () -> Unit,
    onNetworkMediaClick: () -> Unit,
) {
    val configuration = LocalConfiguration.current
    val expandedLayout = ScreenLayoutPolicy.widthClass(
        configuration.screenWidthDp.toFloat(),
    ) == com.liyifan.oneframe.domain.ScreenWidthClass.EXPANDED
    val readyState = uiState as? HomeUiState.Ready
    val readySections = readyState?.let { state ->
        HomeLibraryPolicy.visibleSections(
            hasContinueCard = state.continueCard != null,
            recentlyPlayedCount = state.recentlyPlayed.size,
            favoriteCount = state.favorites.size,
            folderCount = state.folders.size,
        )
    }
    val initialFocusKey = when {
        readyState == null -> "loading"
        readySections.isNullOrEmpty() -> "empty"
        readyState.continueCard != null -> "hero"
        readyState.folders.isNotEmpty() -> "folders"
        readyState.recentlyPlayed.isNotEmpty() -> "recent"
        else -> "favorites"
    }
    val initialFocusRequester = rememberInitialScreenFocusRequester(
        isReady = readyState != null,
        key = initialFocusKey,
    )
    var moreExpanded by remember { mutableStateOf(false) }
    Scaffold(
        containerColor = appColors.background,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.home_title),
                actions = {
                    if (!expandedLayout) {
                        AppFocusIconButton(
                            onClick = onSearchClick,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = AppIcons.Search,
                                contentDescription = stringResource(R.string.home_search_media),
                                tint = appColors.textSecondary,
                            )
                        }
                    }
                    if (expandedLayout) {
                        AppFocusIconButton(
                            onClick = onNetworkMediaClick,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = AppIcons.Link,
                                contentDescription = stringResource(R.string.home_network_media),
                                tint = appColors.textSecondary,
                            )
                        }
                    } else {
                        Box {
                            AppFocusIconButton(
                                onClick = { moreExpanded = true },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = AppIcons.MoreVert,
                                    contentDescription = stringResource(R.string.home_more_actions),
                                    tint = appColors.textSecondary,
                                )
                            }
                            AppDropdownMenu(
                                expanded = moreExpanded,
                                onDismissRequest = { moreExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.home_import_folder)) },
                                    onClick = {
                                        moreExpanded = false
                                        onImportClick()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.home_network_media)) },
                                    onClick = {
                                        moreExpanded = false
                                        onNetworkMediaClick()
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!expandedLayout) {
                NavigationBar(containerColor = appColors.surface) {
                    NavigationBarItem(
                        selected = true,
                        onClick = {},
                        icon = { Icon(AppIcons.FolderOpen, contentDescription = null) },
                        label = { Text(stringResource(R.string.home_title)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = appColors.accent,
                            selectedTextColor = appColors.accent,
                            indicatorColor = appColors.accentContainer,
                            unselectedIconColor = appColors.textSecondary,
                            unselectedTextColor = appColors.textSecondary,
                        ),
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = onHistoryClick,
                        icon = { Icon(AppIcons.History, contentDescription = null) },
                        label = { Text(stringResource(R.string.history_title)) },
                        colors = NavigationBarItemDefaults.colors(
                            unselectedIconColor = appColors.textSecondary,
                            unselectedTextColor = appColors.textSecondary,
                        ),
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = onFavoritesClick,
                        icon = { Icon(AppIcons.Star, contentDescription = null) },
                        label = { Text(stringResource(R.string.home_favorites)) },
                        colors = NavigationBarItemDefaults.colors(
                            unselectedIconColor = appColors.textSecondary,
                            unselectedTextColor = appColors.textSecondary,
                        ),
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = onSettingsClick,
                        icon = { Icon(AppIcons.Settings, contentDescription = null) },
                        label = { Text(stringResource(R.string.home_settings)) },
                        colors = NavigationBarItemDefaults.colors(
                            unselectedIconColor = appColors.textSecondary,
                            unselectedTextColor = appColors.textSecondary,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        when (val state = uiState) {
            HomeUiState.Loading -> {
                HomeSkeletonPlaceholder(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                )
            }

            is HomeUiState.Ready -> {
                val sections = readySections.orEmpty()
                if (sections.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                    ) {
                        if (expandedLayout) {
                            HomeNavigationRail(
                                onSearchClick = onSearchClick,
                                onHistoryClick = onHistoryClick,
                                onFavoritesClick = onFavoritesClick,
                                onSettingsClick = onSettingsClick,
                                onImportClick = onImportClick,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            EmptyHome(
                                onImportClick = onImportClick,
                                actionModifier = Modifier.focusRequester(initialFocusRequester),
                            )
                        }
                    }
                } else {
                    val homeColumns = ScreenLayoutPolicy.gridColumns(
                        configuration.screenWidthDp.toFloat(),
                        180f,
                    )
                    val expanded = expandedLayout
                    val folderNames = remember(state.folders) {
                        state.folders.associate { summary ->
                            summary.folder.id to FolderAliasPolicy.displayName(
                                summary.folder.name,
                                summary.folder.sourcePath,
                            )
                        }
                    }
                    val firstFolderId = (state.folderGroups.firstOrNull()?.folders ?: state.folders)
                        .firstOrNull()
                        ?.folder
                        ?.id
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                    ) {
                        if (expanded) {
                            HomeNavigationRail(
                                onSearchClick = onSearchClick,
                                onHistoryClick = onHistoryClick,
                                onFavoritesClick = onFavoritesClick,
                                onSettingsClick = onSettingsClick,
                                onImportClick = onImportClick,
                            )
                        }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(homeColumns),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .focusRestorer(),
                        contentPadding = PaddingValues(
                            start = AppSpacing.screenHorizontal,
                            end = AppSpacing.screenHorizontal,
                            top = AppSpacing.screenTop,
                            bottom = AppSpacing.screenBottom,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s8),
                    ) {
                        sections.forEach { section ->
                            when (section) {
                                HomeSection.CONTINUE_HERO -> {
                                    state.continueCard?.let { card ->
                                        item(
                                            key = "continue-hero",
                                            span = { GridItemSpan(maxLineSpan) },
                                        ) {
                                            ContinueHeroCard(
                                                card = card,
                                                onPlayItem = onPlayItem,
                                                onOpenDirectory = {
                                                    onFolderClick(
                                                        card.primaryItem.folderId,
                                                        card.primaryItem.parentPath,
                                                    )
                                                },
                                                modifier = if (initialFocusKey == "hero") {
                                                    Modifier.focusRequester(initialFocusRequester)
                                                } else {
                                                    Modifier
                                                },
                                            )
                                        }
                                    }
                                }

                                HomeSection.RECENTLY_PLAYED -> {
                                    item(
                                        key = "recent-rail",
                                        span = { GridItemSpan(maxLineSpan) },
                                    ) {
                                        val rail: @Composable () -> Unit = {
                                            RecentRail(
                                                items = state.recentlyPlayed,
                                                onPlayItem = onPlayItem,
                                                onHistoryClick = onHistoryClick,
                                                onClearRequest = onClearRecentRequest,
                                            )
                                        }
                                        if (initialFocusKey == "recent") {
                                            Box(modifier = Modifier.initialFocusGroup(initialFocusRequester)) {
                                                rail()
                                            }
                                        } else {
                                            rail()
                                        }
                                    }
                                }

                                HomeSection.FAVORITES -> {
                                    item(
                                        key = "favorites-rail",
                                        span = { GridItemSpan(maxLineSpan) },
                                    ) {
                                        val rail: @Composable () -> Unit = {
                                            FavoritesRail(
                                                items = state.favorites,
                                                folderNames = folderNames,
                                                onPlayItem = onPlayItem,
                                                onFavoritesClick = onFavoritesClick,
                                            )
                                        }
                                        if (initialFocusKey == "favorites") {
                                            Box(modifier = Modifier.initialFocusGroup(initialFocusRequester)) {
                                                rail()
                                            }
                                        } else {
                                            rail()
                                        }
                                    }
                                }

                                HomeSection.FOLDERS -> {
                                    val singleFolder = state.folders.size == 1
                                    item(
                                        key = "folders-header",
                                        span = { GridItemSpan(maxLineSpan) },
                                    ) {
                                        SectionHeader(
                                            title = stringResource(R.string.home_folders_section_title),
                                            meta = stringResource(
                                                R.string.home_folders_meta_format,
                                                state.folders.size,
                                                state.totalMediaCount,
                                            ),
                                        )
                                    }
                                    val groups = if (state.folderGroups.isNotEmpty()) {
                                        state.folderGroups
                                    } else {
                                        listOf(
                                            FolderGroupSummary(
                                                parentPath = "",
                                                title = "",
                                                folders = state.folders,
                                            ),
                                        )
                                    }
                                    groups.forEach { group ->
                                        if (group.folders.size > 1) {
                                            item(
                                                key = "folder-group-${group.parentPath}",
                                                span = { GridItemSpan(maxLineSpan) },
                                            ) {
                                                FolderGroupHeader(
                                                    title = group.title,
                                                    folderCount = group.folders.size,
                                                    mergeTargetName = group.title,
                                                    onMergeClick = {
                                                        onMergeGroupRequest(group.parentPath)
                                                    },
                                                    modifier = Modifier.padding(top = AppSpacing.controlGap),
                                                )
                                            }
                                        }
                                        items(
                                            items = group.folders,
                                            key = { it.folder.id },
                                            span = {
                                                GridItemSpan(
                                                    if (singleFolder) maxLineSpan else 1,
                                                )
                                            },
                                        ) { summary ->
                                            val parentPath =
                                                ImportedFolderOrganizationPolicy.parentGroupKey(
                                                    summary.folder.sourcePath,
                                                )
                                            FolderTile(
                                                summary = summary,
                                                wide = singleFolder,
                                                isScanning = scanningFolderId == summary.folder.id,
                                                rescanEnabled = scanningFolderId == null,
                                                onClick = { onFolderClick(summary.folder.id, "") },
                                                onRescanRequest = {
                                                    onRescanFolderRequest(summary.folder.id)
                                                },
                                                onRenameRequest = { onRenameFolderRequest(summary) },
                                                onDeleteRequest = { onDeleteFolderRequest(summary) },
                                                onExpandRequest = {
                                                    onExpandFolderRequest(summary.folder.id)
                                                },
                                                onMergeToParentRequest = if (parentPath.isNotEmpty()) {
                                                    { onMergeGroupRequest(parentPath) }
                                                } else {
                                                    null
                                                },
                                                modifier = if (
                                                    initialFocusKey == "folders" &&
                                                    summary.folder.id == firstFolderId
                                                ) {
                                                    Modifier.focusRequester(initialFocusRequester)
                                                } else {
                                                    Modifier
                                                },
                                            )
                                        }
                                    }
                                }                            }
                        }
                    }
                    }
                }
            }
        }
    }
}
