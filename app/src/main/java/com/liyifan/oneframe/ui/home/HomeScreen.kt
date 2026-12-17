/*
[INPUT]: 依赖 Compose Material3、图标、foundation、lifecycle-runtime-compose、ui.platform.LocalContext、ui.res.stringResource 与 R.string.home_* 首页字符串资源；依赖同包 HomeViewModel、HomeUiState、HomeMessage、HomeComponents（ContinueHeroCard、FolderTile、EmptyHome）、HomeRails（RecentRail、FavoritesRail）、HomeDialogs（ClearRecentDialog、DeleteFolderDialog、RenameFolderDialog、FolderOrganizeConfirmDialog）、NetworkMediaDialog；依赖 ui.player（ExternalMediaHandoff、ExternalMediaRequest）、ui.focus、ui.components（AppTopBar、AppTextButton、AppIconButton、SectionHeader、HomeSkeletonPlaceholder、rememberInitialScreenFocusRequester、initialFocusGroup）、ui.theme、domain（FolderAliasPolicy、ScreenLayoutPolicy、HomeLibraryPolicy、HomeSection、NetworkMediaPolicy、ImportedFolderOrganizationPolicy）
[OUTPUT]: 导出 HomeRoute；文件内私有可组合 HomeScreen；HomeRoute 接收 onFavoritesClick 跳转收藏聚合页与 onOpenNetworkMedia 导航到播放页
[POS]: ui/home 的首页入口与骨架。HomeRoute 收集状态并连接清空/移除/重命名/整理（展开与合并确认）弹窗、网络媒体弹窗与 Snackbar；导入结果与扫描消息先消费再展示，避免重组重播；HomeScreen 以 paneTitle 标注页面，加载骨架挂 loading 描述与 polite liveRegion，expanded 宽度显示带文字的「播放网络媒体」操作，空态提供导入与播放网络媒体两个入口，TV/键盘下按空态/继续观看/首个文件夹/首条轨道请求初始焦点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.ui.theme.AppIconSize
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
    var pendingExpand by remember { mutableStateOf<FolderSummary?>(null) }
    var pendingMergePath by remember { mutableStateOf<String?>(null) }
    var showClearRecentDialog by remember { mutableStateOf(false) }
    var showNetworkMediaDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(importResultMessage) {
        val message = importResultMessage ?: return@LaunchedEffect
        onImportResultMessageShown()
        snackbarHostState.showSnackbar(message)
    }

    LaunchedEffect(rescanState.message, context) {
        val message = rescanState.message ?: return@LaunchedEffect
        val text = message.resolveText(context)
        viewModel.consumeRescanMessage()
        snackbarHostState.showSnackbar(text)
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
        onExpandFolderRequest = { pendingExpand = it },
        onMergeGroupRequest = { pendingMergePath = it },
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

    pendingExpand?.let { summary ->
        val displayName = FolderAliasPolicy.displayName(
            summary.folder.name,
            summary.folder.sourcePath,
        )
        FolderOrganizeConfirmDialog(
            title = stringResource(R.string.home_expand_confirm_title),
            message = stringResource(R.string.home_expand_confirm_message, displayName),
            confirmLabel = stringResource(R.string.home_expand_confirm_action),
            onConfirm = {
                viewModel.expandFolderIntoChildren(summary.folder.id)
                pendingExpand = null
            },
            onDismiss = { pendingExpand = null },
        )
    }

    pendingMergePath?.let { parentPath ->
        val readyState = uiState as? HomeUiState.Ready
        val group = readyState?.folderGroups?.firstOrNull { it.parentPath == parentPath }
        val folders = group?.folders ?: readyState?.folders
            ?.filter { ImportedFolderOrganizationPolicy.parentGroupKey(it.folder.sourcePath) == parentPath }
            .orEmpty()
        if (folders.isNotEmpty()) {
            val targetName = group?.title
                ?: ImportedFolderOrganizationPolicy.mergeTargetName(parentPath)
            val mediaCount = folders.sumOf { it.videoCount + it.audioCount }
            FolderOrganizeConfirmDialog(
                title = stringResource(R.string.home_merge_confirm_title, targetName),
                message = stringResource(
                    R.string.home_merge_confirm_message,
                    folders.size,
                    mediaCount,
                    targetName,
                ),
                confirmLabel = stringResource(R.string.home_merge_confirm_action),
                onConfirm = {
                    viewModel.mergeFoldersIntoParent(parentPath)
                    pendingMergePath = null
                },
                onDismiss = { pendingMergePath = null },
            )
        }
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
    onExpandFolderRequest: (FolderSummary) -> Unit,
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
    val homeTitle = stringResource(R.string.home_title)
    Scaffold(
        modifier = Modifier.semantics { paneTitle = homeTitle },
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
                        AppTextButton(
                            onClick = onNetworkMediaClick,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(
                                imageVector = AppIcons.Link,
                                contentDescription = null,
                                tint = appColors.textSecondary,
                                modifier = Modifier.size(AppIconSize.s18),
                            )
                            Spacer(Modifier.width(Spacing.s4))
                            Text(
                                text = stringResource(R.string.home_network_media),
                                style = MaterialTheme.typography.labelLarge,
                                color = appColors.textSecondary,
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
                val loadingDescription = stringResource(R.string.components_loading)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .semantics {
                            contentDescription = loadingDescription
                            liveRegion = LiveRegionMode.Polite
                        },
                ) {
                    HomeSkeletonPlaceholder(modifier = Modifier.fillMaxSize())
                }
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
                                onNetworkMediaClick = onNetworkMediaClick,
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
                                                    onExpandFolderRequest(summary)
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
