/*
[INPUT]: 依赖 Compose Material3（SnackbarDuration/SnackbarResult）、图标、foundation（含 background、navigationBarsPadding、height、selectableGroup、WindowInsets）、lifecycle-runtime-compose、ui.platform.LocalContext/LocalResources、pluralStringResource/stringResource 与 R.string/R.plurals 首页资源；依赖同包 HomeViewModel、HomeUiState、HomeMessage、HomeComponents、HomeRails、HomeDialogs、NetworkMediaDialog、HomeNavigationBarItem、HomeNavigationRail；依赖 ui.player（ExternalMediaHandoff、ExternalMediaRequest、launchAppInitiatedExternalActivity、markAppInitiatedExternalIntent）、ui.focus、ui.components（AppTopBar、AppFocusIconButton、AppDropdownMenu、AppSnackbarHost、HomeSkeletonPlaceholder、rememberInitialScreenFocusRequester、initialFocusGroup、rememberTelevisionDevice）、ui.theme、domain
[OUTPUT]: 导出 HomeRoute 与 internal HomeScreen（snackbarHost 槽位、scanProgress 扫描进度、folderDialogFallbackFocusRequester 参数）与 internal resolveImportedTargetFolder 纯规则；HomeRoute 接收 onFavoritesClick 跳转收藏聚合页、onOpenNetworkMedia 导航到播放页与 importResultSourcePaths 用于「打开」导入结果
[POS]: ui/home 的首页入口与骨架。HomeRoute 收集状态并连接清空/移除/重命名/整理弹窗（合并确认媒体数汇总 FolderSummary.mediaCount 以包含隐藏条目，旋转后触发 requester 丢失时回退到顶栏导入按钮持久锚点）、网络媒体底部弹层（关闭归还触发按钮焦点，onPlay 回传完整 NetworkMediaEntry 经 playbackFor 保留保存标题/媒体类型并仅缺失回退推导）与 Snackbar；导入结果保留 sourcePaths（含空字符串内部存储根路径）直至 uiState Ready 包含目标文件夹后消费展示，并提供「打开」动作直达目录，目标解析经 resolveImportedTargetFolder 纯规则；扫描与清空最近消息先消费再展示，新消息展示前先 dismiss 当前 Snackbar 并取消旧展示协程避免排队错配，可撤销消息提供「撤销」动作并按 HomeMessage.undoAction 分派清空最近播放撤销或按 undoFolderId 定向调用 undoRemovedFolder(folderId)，缺权限消息提供「去设置」动作并经 markAppInitiatedExternalIntent 与 launchAppInitiatedExternalActivity(suppressPause = false) 打开系统设置（单向启动不抑制后台暂停）；HomeRoute 在 RESUMED 期间监听后台导入任务终态并以一次性消息提示完成或失败；HomeRoute 将 rescanState.scanProgress 透传为 HomeScreen 的 scanProgress 并仅传给正在扫描的文件夹卡；HomeScreen 以 BoxWithConstraints 读取窗口宽度计算导航形态（≥600dp 使用 NavigationRail 与底部栏隐藏），Rail 在 Loading/Error/Ready 全部状态与内容并列，列数按扣除 Rail 后的内容约束宽度与 LocalDensity.current.fontScale 经 ScreenLayoutPolicy.gridColumns 计算（大字号降列），顶栏搜索与手机溢出更多图标按钮提供 tooltip 悬停/焦点提示，顶栏在所有宽度常驻 accent「导入文件夹」图标，宽屏同时常驻网络媒体图标，手机溢出菜单只收网络媒体入口避免重复，宽屏（≥840dp）Hero 经 shouldUseWideHeroLayout 限制到 AppLayout.bannerMaxWidth 并按 16:9 比例显示居中；手机底部导航栏以 surface 底色 + navigationBarsPadding 承接安全区并带 1dp borderSubtle 顶部分隔线，自定义 Row 以 heightIn(min = AppSize.NavigationBarMinHeight) 保持 64dp 最小高度并随大字号自然撑高、selectableGroup 分组，四项复用 HomeNavigationBarItem（非 Material3，经 selectable(indication = focusIndication) 绘制焦点环与 16% accent + 12% onAccent 按压覆盖层且无 ripple），使用 home_nav_* 短标签（labelSmall，常规单行不换行、字体倍率 ≥1.3× 经 navigationLabelMaxLines/navigationLabelSoftWrap 允许两行不裁切）与 AppIconSize.s22 图标，选中项共用 accent 胶囊指示器、onAccent 图标与 textPrimary 文字，未选项 textSecondary；加载态经 HomeSkeletonPlaceholder 传入按 ScreenLayoutPolicy.gridColumns 计算的列数，占位卡片与 FolderTile 同构避免加载完成跳动；弹窗待处理对象按文件夹 id 与路径经 rememberSaveable 保存并在关闭后归还触发控件焦点，最近清空与文件夹弹窗均接入持久焦点 requester；更多操作菜单关闭后焦点归还触发按钮，Scaffold 显式 contentWindowInsets = WindowInsets.safeDrawing 避让显示开孔，内容列表通过 contentPadding 消费 Scaffold 内边距可滚到系统栏后（展开宽度 Rail 自行消费 start 安全区，内容区不重复叠加 start 安全区），支持 Loading/Error/Ready 三态、错误重试（错误态使用 EmptyState 默认中性图标样式）、错误态与空态容器可滚动，底部/IME 安全区由 Scaffold safeDrawing 内边距单次提供（不叠加 imePadding）、grid contentType、paneTitle 与单一加载骨架 liveRegion（外层不重复播报），首页按状态 key 变化（loading/error/empty/区块）请求初始焦点（按 HomeLibraryPolicy.visibleSections 首个可见区块定位，首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式，以 onFocusChanged 实际焦点状态判定并按需重试、失败 moveFocus(Next) 回退，仅聚焦成功才写入 lastRequestedKey 使失败后同 key 仍可补焦且成功后同一 key 只请求一次，LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式、返回不覆盖焦点记忆且页面无焦点时回落请求初始焦点），空态提供导入与播放网络媒体入口；侧栏 HomeNavigationRail 与底部 Row 均声明 selectableGroup，导航项分别由 HomeNavigationRailItem/HomeNavigationBarItem 经共享 MutableInteractionSource + rememberAppFocusIndicationForShape(shapes.small, drawPressOverlay = true) 的 selectable(role = Role.Tab) 绘制焦点环、按压覆盖层与选中语义，列表 contentPadding 叠加 Scaffold 横向安全区、onAccent 图标经共享 requestFocusVerified 。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.FolderAliasPolicy
import com.liyifan.oneframe.domain.HomeLibraryPolicy
import com.liyifan.oneframe.domain.HomeSection
import com.liyifan.oneframe.domain.ImportedFolderOrganizationPolicy
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.domain.MediaScanProgress
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AppDropdownMenu
import com.liyifan.oneframe.ui.components.AppDropdownMenuItem
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.HomeSkeletonPlaceholder
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.rememberFocusReturnOnDismiss
import com.liyifan.oneframe.ui.components.rememberTelevisionDevice
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.requestFocusVerified
import com.liyifan.oneframe.ui.components.shouldStartInitialScreenFocus
import com.liyifan.oneframe.ui.importflow.formatImportNotice
import com.liyifan.oneframe.ui.importflow.importTaskStateNotice
import com.liyifan.oneframe.ui.player.ExternalMediaHandoff
import com.liyifan.oneframe.ui.player.ExternalMediaRequest
import com.liyifan.oneframe.ui.player.launchAppInitiatedExternalActivity
import com.liyifan.oneframe.ui.player.markAppInitiatedExternalIntent
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppSize
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    importResultMessage: String?,
    importResultSourcePaths: List<String> = emptyList(),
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
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingRenameId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingExpandId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingMergePath by rememberSaveable { mutableStateOf<String?>(null) }
    var showClearRecentDialog by rememberSaveable { mutableStateOf(false) }
    var showNetworkMediaDialog by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarScope = rememberCoroutineScope()
    val importNoticeScope = rememberCoroutineScope()
    val latestUiState by rememberUpdatedState(uiState)
    val rootFolderLabel = stringResource(R.string.home_internal_storage)
    val unnamedFolderFallback = stringResource(R.string.settings_stats_unnamed_folder)
    val networkMediaTriggerRequester = remember { FocusRequester() }
    val clearRecentTriggerRequester = remember { FocusRequester() }
    val folderDialogFallbackFocusRequester = remember { FocusRequester() }
    var folderDialogTriggerRequester by remember { mutableStateOf<FocusRequester?>(null) }
    rememberFocusReturnOnDismiss(
        visible = showNetworkMediaDialog,
        restoreRequester = networkMediaTriggerRequester,
    )
    LifecycleResumeEffect(viewModel, context) {
        val job = importNoticeScope.launch {
            viewModel.importTaskState.collect { state ->
                val notice = importTaskStateNotice(state) ?: return@collect
                if (!viewModel.consumeImportTaskState(state)) return@collect
                val text = formatImportNotice(context, notice)
                viewModel.showHomeMessage(HomeMessage(rawText = text))
            }
        }
        onPauseOrDispose { job.cancel() }
    }

    val importOpenLabel = stringResource(R.string.home_import_result_open_action)
    val readyFolders = (uiState as? HomeUiState.Ready)?.folders
    LaunchedEffect(importResultMessage, importResultSourcePaths, readyFolders) {
        val message = importResultMessage ?: return@LaunchedEffect
        val ready = latestUiState as? HomeUiState.Ready ?: return@LaunchedEffect
        val targetFolder = resolveImportedTargetFolder(
            readyFolders = ready.folders,
            sourcePaths = importResultSourcePaths,
        )?.folder
        if (importResultSourcePaths.isNotEmpty() && targetFolder == null) {
            return@LaunchedEffect
        }
        onImportResultMessageShown()
        snackbarScope.launch {
            val result = if (targetFolder != null) {
                snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = importOpenLabel,
                    duration = SnackbarDuration.Long,
                )
            } else {
                snackbarHostState.showSnackbar(message)
                SnackbarResult.Dismissed
            }
            if (result == SnackbarResult.ActionPerformed && targetFolder != null) {
                onFolderClick(targetFolder.id, "")
            }
        }
    }

    val undoLabel = stringResource(R.string.home_undo)
    val settingsActionLabel = stringResource(R.string.home_rescan_permission_settings_action)
    val snackbarJobHolder = remember { HomeSnackbarJobHolder() }
    LaunchedEffect(rescanState.message, context, undoLabel, settingsActionLabel) {
        val message = rescanState.message ?: return@LaunchedEffect
        val text = message.resolveText(context)
        val undoable = message.undoable
        val openSettings = message.openSettingsAction
        viewModel.consumeRescanMessage()
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarJobHolder.job?.cancel()
        snackbarJobHolder.job = snackbarScope.launch {
            when {
                undoable -> {
                    val result = snackbarHostState.showSnackbar(
                        message = text,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        when (message.undoAction) {
                            HomeUndoAction.CLEAR_RECENT -> viewModel.undoClearRecentlyPlayed()
                            HomeUndoAction.RESTORE_FOLDER -> message.undoFolderId?.let { folderId ->
                                viewModel.undoRemovedFolder(folderId)
                            }
                        }
                    }
                }
                openSettings -> {
                    val result = snackbarHostState.showSnackbar(
                        message = text,
                        actionLabel = settingsActionLabel,
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        context.openAppSettings()
                    }
                }
                else -> snackbarHostState.showSnackbar(text)
            }
        }
    }

    HomeScreen(
        uiState = uiState,
        scanningFolderId = rescanState.scanningFolderId,
        scanProgress = rescanState.scanProgress,
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
        onImportClick = onImportClick,
        onSettingsClick = onSettingsClick,
        onSearchClick = onSearchClick,
        onHistoryClick = onHistoryClick,
        onFavoritesClick = onFavoritesClick,
        onFolderClick = onFolderClick,
        onPlayItem = onPlayItem,
        onRescanFolderRequest = { viewModel.rescanFolder(it) },
        onCancelRescan = viewModel::cancelRescan,
        onExpandFolderRequest = { pendingExpandId = it.folder.id },
        onMergeGroupRequest = { pendingMergePath = it },
        onRenameFolderRequest = { pendingRenameId = it.folder.id },
        onDeleteFolderRequest = { pendingDeleteId = it.folder.id },
        onClearRecentRequest = { showClearRecentDialog = true },
        onNetworkMediaClick = { showNetworkMediaDialog = true },
        onRetryLoad = viewModel::retryLoad,
        networkMediaTriggerRequester = networkMediaTriggerRequester,
        clearRecentFocusRequester = clearRecentTriggerRequester,
        folderDialogFallbackFocusRequester = folderDialogFallbackFocusRequester,
        onFolderDialogTrigger = { requester -> folderDialogTriggerRequester = requester },
    )

    NetworkMediaDialog(
        visible = showNetworkMediaDialog,
        onPlay = { entry ->
            val playback = NetworkMediaHistoryPolicy.playbackFor(
                entry,
                fallbackTitle = resources.getString(R.string.media_fallback_network),
            )
            ExternalMediaHandoff.set(
                ExternalMediaRequest(
                    uri = playback.url,
                    title = playback.title,
                    mediaType = playback.mediaType,
                ),
            )
            onOpenNetworkMedia()
        },
        onDismiss = { showNetworkMediaDialog = false },
    )

    if (showClearRecentDialog) {
        ClearRecentDialog(
            onConfirm = {
                viewModel.clearRecentlyPlayed()
                showClearRecentDialog = false
            },
            onDismiss = { showClearRecentDialog = false },
            returnFocusRequester = clearRecentTriggerRequester,
        )
    }

    val readyFolderSummaries = readyFolders.orEmpty()
    val pendingDelete = pendingDeleteId?.let { id ->
        readyFolderSummaries.firstOrNull { summary -> summary.folder.id == id }
    }
    val pendingRename = pendingRenameId?.let { id ->
        readyFolderSummaries.firstOrNull { summary -> summary.folder.id == id }
    }
    val pendingExpand = pendingExpandId?.let { id ->
        readyFolderSummaries.firstOrNull { summary -> summary.folder.id == id }
    }
    pendingDelete?.let { summary ->
        DeleteFolderDialog(
            summary = summary,
            onConfirm = {
                viewModel.deleteFolder(summary.folder.id)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null },
            returnFocusRequester = folderDialogTriggerRequester ?: folderDialogFallbackFocusRequester,
        )
    }

    pendingRename?.let { summary ->
        RenameFolderDialog(
            summary = summary,
            busy = renamingFolderId == summary.folder.id,
            onConfirm = { newName, onResult ->
                viewModel.renameFolder(summary.folder.id, newName, onResult)
            },
            onDismiss = { pendingRenameId = null },
            returnFocusRequester = folderDialogTriggerRequester ?: folderDialogFallbackFocusRequester,
        )
    }

    pendingExpand?.let { summary ->
        val displayName = if (MediaFolderTree.normalizePath(summary.folder.sourcePath).isEmpty()) {
            rootFolderLabel
        } else {
            FolderAliasPolicy.displayName(
                summary.folder.name,
                summary.folder.sourcePath,
                unnamedFolderFallback,
            )
        }
        FolderOrganizeConfirmDialog(
            title = stringResource(R.string.home_expand_confirm_title),
            message = stringResource(R.string.home_expand_confirm_message, displayName),
            confirmLabel = stringResource(R.string.home_expand_confirm_action),
            onConfirm = {
                viewModel.expandFolderIntoChildren(summary.folder.id)
                pendingExpandId = null
            },
            onDismiss = { pendingExpandId = null },
            returnFocusRequester = folderDialogTriggerRequester ?: folderDialogFallbackFocusRequester,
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
                ?: ImportedFolderOrganizationPolicy.mergeTargetName(parentPath, rootFolderLabel)
            val mediaCount = folders.sumOf { it.mediaCount }
            FolderOrganizeConfirmDialog(
                title = stringResource(R.string.home_merge_confirm_title, targetName),
                message = pluralStringResource(
                    R.plurals.home_merge_confirm_message,
                    folders.size,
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
                returnFocusRequester = folderDialogTriggerRequester ?: folderDialogFallbackFocusRequester,
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun HomeScreen(
    uiState: HomeUiState,
    scanningFolderId: Long?,
    scanProgress: MediaScanProgress? = null,
    snackbarHost: @Composable () -> Unit = {},
    onImportClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSearchClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onFolderClick: (folderId: Long, path: String) -> Unit,
    onPlayItem: (Long) -> Unit,
    onRescanFolderRequest: (Long) -> Unit,
    onCancelRescan: () -> Unit,
    onExpandFolderRequest: (FolderSummary) -> Unit,
    onMergeGroupRequest: (String) -> Unit,
    onRenameFolderRequest: (FolderSummary) -> Unit,
    onDeleteFolderRequest: (FolderSummary) -> Unit,
    onClearRecentRequest: () -> Unit,
    onNetworkMediaClick: () -> Unit,
    onRetryLoad: () -> Unit = {},
    networkMediaTriggerRequester: FocusRequester? = null,
    clearRecentFocusRequester: FocusRequester? = null,
    folderDialogFallbackFocusRequester: FocusRequester? = null,
    onFolderDialogTrigger: (FocusRequester) -> Unit = {},
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthDp = maxWidth.value
        val isLandscape = maxWidth > maxHeight
        val wideHero = shouldUseWideHeroLayout(widthDp)
        val televisionDevice = rememberTelevisionDevice()
        val expandedLayout = ScreenLayoutPolicy.widthClass(widthDp) !=
            com.liyifan.oneframe.domain.ScreenWidthClass.COMPACT
        val readyState = uiState as? HomeUiState.Ready
        val readySections = readyState?.let { state ->
            HomeLibraryPolicy.visibleSections(
                hasContinueCard = state.continueCard != null,
                recentlyPlayedCount = state.recentlyPlayed.size,
                favoriteCount = state.favorites.size,
                folderCount = state.folders.size,
            )
        }
        val firstVisibleSection = readySections?.firstOrNull()
        val initialFocusKey = when {
            uiState is HomeUiState.Error -> "error"
            readyState == null -> "loading"
            firstVisibleSection == null -> "empty"
            else -> when (firstVisibleSection) {
                HomeSection.CONTINUE_HERO -> "hero"
                HomeSection.RECENTLY_PLAYED -> "recent"
                HomeSection.FAVORITES -> "favorites"
                HomeSection.FOLDERS -> "folders"
            }
        }
        var rootHasFocus by remember { mutableStateOf(false) }
        val initialFocusRequester = rememberFirstEntryFocusRequester(
            isReady = readyState != null || uiState is HomeUiState.Error,
            key = initialFocusKey,
            hasFocus = { rootHasFocus },
        )
        val currentRootHasFocus by rememberUpdatedState(rootHasFocus)
        val currentInitialFocusRequester by rememberUpdatedState(initialFocusRequester)
        val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
        val currentTelevisionOrKeyboardInput by rememberUpdatedState(televisionOrKeyboardInput)
        val resumeFocusScope = rememberCoroutineScope()
        val resumeFocusManager = LocalFocusManager.current
        LifecycleResumeEffect(initialFocusKey) {
            if (currentTelevisionOrKeyboardInput && !currentRootHasFocus) {
                resumeFocusScope.launch {
                    withFrameNanos { }
                    if (!currentRootHasFocus) {
                        currentInitialFocusRequester.requestFocusVerified(
                            focusManager = resumeFocusManager,
                            hasFocus = { currentRootHasFocus },
                            tag = "HomeResumeFocus",
                        )
                    }
                }
            }
            onPauseOrDispose { }
        }
        var moreExpanded by remember { mutableStateOf(false) }
        val moreMenuTriggerRequester = remember { FocusRequester() }
        val homeTitle = stringResource(R.string.home_title)
        val importAction = HomeHeaderAction(
            icon = AppIcons.Add,
            label = stringResource(R.string.home_import_folder),
            onClick = onImportClick,
            emphasized = true,
        )
        val networkAction = HomeHeaderAction(
            icon = AppIcons.Link,
            label = stringResource(R.string.home_network_media),
            onClick = onNetworkMediaClick,
            modifier = if (networkMediaTriggerRequester != null) {
                Modifier.focusRequester(networkMediaTriggerRequester)
            } else {
                Modifier
            },
        )
        val headerActions = listOf(importAction, networkAction)
        val secondaryHeaderActions = headerActions.filterNot { action -> action.emphasized }

        Scaffold(
            modifier = Modifier
                .semantics { paneTitle = homeTitle }
                .onFocusChanged { rootHasFocus = it.hasFocus },
            containerColor = appColors.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = snackbarHost,
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.home_title),
                    actions = {
                        if (!expandedLayout) {
                            AppFocusIconButton(
                                onClick = onSearchClick,
                                modifier = Modifier.size(AppComponentTokens.IconButtonSize),
                                tooltip = stringResource(R.string.home_search_media),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Search,
                                    contentDescription = stringResource(R.string.home_search_media),
                                    tint = appColors.textSecondary,
                                )
                            }
                        }
                        AppFocusIconButton(
                            onClick = importAction.onClick,
                            modifier = Modifier
                                .size(AppComponentTokens.IconButtonSize)
                                .then(
                                    if (folderDialogFallbackFocusRequester != null) {
                                        Modifier.focusRequester(folderDialogFallbackFocusRequester)
                                    } else {
                                        Modifier
                                    },
                                ),
                            tooltip = importAction.label,
                        ) {
                            Icon(
                                imageVector = importAction.icon,
                                contentDescription = importAction.label,
                                tint = appColors.accent,
                            )
                        }
                        if (expandedLayout) {
                            secondaryHeaderActions.forEach { action ->
                                AppFocusIconButton(
                                    onClick = action.onClick,
                                    modifier = Modifier
                                        .size(AppComponentTokens.IconButtonSize)
                                        .then(action.modifier),
                                    tooltip = action.label,
                                ) {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = action.label,
                                        tint = appColors.textSecondary,
                                    )
                                }
                            }
                        } else {
                            val compactMenuTriggerRequester = networkMediaTriggerRequester ?: moreMenuTriggerRequester
                            Box {
                                AppFocusIconButton(
                                    onClick = { moreExpanded = true },
                                    modifier = Modifier
                                        .size(AppComponentTokens.IconButtonSize)
                                        .focusRequester(compactMenuTriggerRequester),
                                    tooltip = stringResource(R.string.home_more_actions),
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
                                    returnFocusRequester = compactMenuTriggerRequester,
                                ) {
                                    secondaryHeaderActions.forEach { action ->
                                        AppDropdownMenuItem(
                                            text = { Text(action.label) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = action.icon,
                                                    contentDescription = null,
                                                    tint = appColors.textSecondary,
                                                    modifier = Modifier.size(AppIconSize.s20),
                                                )
                                            },
                                            onClick = {
                                                moreExpanded = false
                                                action.onClick()
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    },
                )
            },
            bottomBar = {
                if (!expandedLayout) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(appColors.surface)
                            .navigationBarsPadding(),
                    ) {
                        HorizontalDivider(
                            thickness = AppComponentTokens.CardBorderWidth,
                            color = appColors.borderSubtle,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = AppSize.NavigationBarMinHeight)
                                .selectableGroup(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HomeNavigationBarItem(
                                selected = true,
                                onClick = {},
                                icon = AppIcons.FolderOpen,
                                label = stringResource(R.string.home_nav_library),
                                modifier = Modifier.weight(1f),
                            )
                            HomeNavigationBarItem(
                                selected = false,
                                onClick = onHistoryClick,
                                icon = AppIcons.History,
                                label = stringResource(R.string.home_nav_history),
                                modifier = Modifier.weight(1f),
                            )
                            HomeNavigationBarItem(
                                selected = false,
                                onClick = onFavoritesClick,
                                icon = AppIcons.Star,
                                label = stringResource(R.string.home_nav_favorites),
                                modifier = Modifier.weight(1f),
                            )
                            HomeNavigationBarItem(
                                selected = false,
                                onClick = onSettingsClick,
                                icon = AppIcons.Settings,
                                label = stringResource(R.string.home_nav_settings),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Row(modifier = Modifier.fillMaxSize()) {
                val layoutDirection = LocalLayoutDirection.current
                val safeStart = padding.calculateStartPadding(layoutDirection)
                val safeEnd = padding.calculateEndPadding(layoutDirection)
                val contentStart = if (expandedLayout) Spacing.none else safeStart
                val contentInsets = PaddingValues(
                    start = contentStart,
                    end = safeEnd,
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding(),
                )
                if (expandedLayout) {
                    HomeNavigationRail(
                        onSearchClick = onSearchClick,
                        onHistoryClick = onHistoryClick,
                        onFavoritesClick = onFavoritesClick,
                        onSettingsClick = onSettingsClick,
                        modifier = Modifier.padding(
                            start = safeStart,
                            top = padding.calculateTopPadding(),
                            bottom = padding.calculateBottomPadding(),
                        ),
                    )
                }
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    val contentWidthDp = maxWidth.value
                    when (val state = uiState) {
                        HomeUiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(contentInsets),
                            ) {
                                HomeSkeletonPlaceholder(
                                    modifier = Modifier.fillMaxSize(),
                                    columns = ScreenLayoutPolicy.gridColumns(
                                        contentWidthDp,
                                        if (televisionDevice) 280f else 180f,
                                        fontScale = LocalDensity.current.fontScale,
                                    ),
                                )
                            }
                        }

                        HomeUiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(contentInsets)
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = AppSpacing.screenHorizontal)
                                    .padding(bottom = AppSpacing.screenBottom),
                                contentAlignment = Alignment.Center,
                            ) {
                                EmptyState(
                                    icon = AppIcons.ErrorOutline,
                                    title = stringResource(R.string.home_load_failed_title),
                                    description = stringResource(R.string.home_load_failed_description),
                                    action = {
                                        AppPrimaryButton(
                                            text = stringResource(R.string.home_retry),
                                            onClick = onRetryLoad,
                                            modifier = Modifier.focusRequester(initialFocusRequester),
                                        )
                                    },
                                )
                            }
                        }

                        is HomeUiState.Ready -> {
                            val sections = readySections.orEmpty()
                            if (sections.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(contentInsets)
                                        .verticalScroll(rememberScrollState())
                                        .padding(bottom = AppSpacing.screenBottom),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    EmptyHome(
                                        onImportClick = onImportClick,
                                        onNetworkMediaClick = onNetworkMediaClick,
                                        actionModifier = Modifier.focusRequester(initialFocusRequester),
                                    )
                                }
                            } else {
                                val homeColumns = ScreenLayoutPolicy.gridColumns(
                                    contentWidthDp,
                                    if (televisionDevice) 280f else 180f,
                                    fontScale = LocalDensity.current.fontScale,
                                )
                                val unnamedFolderFallback = stringResource(R.string.settings_stats_unnamed_folder)
                                val rootFolderName = stringResource(R.string.home_internal_storage)
                                val folderNames = remember(state.folders, unnamedFolderFallback, rootFolderName) {
                                    state.folders.associate { summary ->
                                        summary.folder.id to if (
                                            MediaFolderTree.normalizePath(summary.folder.sourcePath).isEmpty()
                                        ) {
                                            rootFolderName
                                        } else {
                                            FolderAliasPolicy.displayName(
                                                summary.folder.name,
                                                summary.folder.sourcePath,
                                                unnamedFolderFallback,
                                            )
                                        }
                                    }
                                }
                                val firstFolderId = (state.folderGroups.firstOrNull()?.folders ?: state.folders)
                                    .firstOrNull()
                                    ?.folder
                                    ?.id
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(homeColumns),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .focusRestorer(),
                                    contentPadding = PaddingValues(
                                        start = contentStart + AppSpacing.screenHorizontal,
                                        end = safeEnd + AppSpacing.screenHorizontal,
                                        top = AppSpacing.screenTop + padding.calculateTopPadding(),
                                        bottom = AppSpacing.screenBottom + padding.calculateBottomPadding(),
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                                ) {
                                    sections.forEach { section ->
                                        when (section) {
                                            HomeSection.CONTINUE_HERO -> {
                                                state.continueCard?.let { card ->
                                                    item(
                                                        key = "continue-hero",
                                                        span = { GridItemSpan(maxLineSpan) },
                                                        contentType = "hero",
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            contentAlignment = Alignment.TopCenter,
                                                        ) {
                                                            ContinueHeroCard(
                                                                card = card,
                                                                onPlayItem = onPlayItem,
                                                                isLandscape = isLandscape,
                                                                wideLayout = wideHero,
                                                                onOpenDirectory = {
                                                                    onFolderClick(
                                                                        card.primaryItem.folderId,
                                                                        card.primaryItem.parentPath,
                                                                    )
                                                                },
                                                                primaryActionModifier = if (initialFocusKey == "hero") {
                                                                    Modifier.focusRequester(initialFocusRequester)
                                                                } else {
                                                                    Modifier
                                                                },
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            HomeSection.RECENTLY_PLAYED -> {
                                                item(
                                                    key = "recent-rail",
                                                    span = { GridItemSpan(maxLineSpan) },
                                                    contentType = "recent-rail",
                                                ) {
                                                    val rail: @Composable () -> Unit = {
                                                        RecentRail(
                                                            items = state.recentlyPlayed,
                                                            onPlayItem = onPlayItem,
                                                            onHistoryClick = onHistoryClick,
                                                            onClearRequest = onClearRecentRequest,
                                                            clearFocusRequester = clearRecentFocusRequester,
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
                                                    contentType = "favorites-rail",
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
                                                    contentType = "folders-header",
                                                ) {
                                                    SectionHeader(
                                                        title = stringResource(R.string.home_folders_section_title),
                                                        meta = pluralStringResource(
                                                            R.plurals.home_folders_meta_folders_format,
                                                            state.folders.size,
                                                            state.folders.size,
                                                        ) + stringResource(R.string.home_meta_separator) +
                                                            pluralStringResource(
                                                                R.plurals.home_folders_meta_media_format,
                                                                state.totalMediaCount,
                                                                state.totalMediaCount,
                                                            ),
                                                        modifier = Modifier.padding(top = AppSpacing.controlGap),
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
                                                            contentType = "folder-group-header",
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
                                                        contentType = { "folder-tile" },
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
                                                            scanProgress = if (scanningFolderId == summary.folder.id) {
                                                                scanProgress
                                                            } else {
                                                                null
                                                            },
                                                            onClick = { onFolderClick(summary.folder.id, "") },
                                                            onRescanRequest = {
                                                                onRescanFolderRequest(summary.folder.id)
                                                            },
                                                            onCancelRescan = onCancelRescan,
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
                                                            onMenuActionTrigger = onFolderDialogTrigger,
                                                            cardModifier = if (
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
    }
}

/**
 * 解析导入结果「打开」动作的目标文件夹：归一化来源路径并保留空字符串以匹配内部存储根目录；
 * 来源列表为空时返回 null，非空但未找到目标由调用方等待 Ready 列表更新。
 */
internal fun resolveImportedTargetFolder(
    readyFolders: List<FolderSummary>,
    sourcePaths: List<String>,
): FolderSummary? {
    if (sourcePaths.isEmpty()) return null
    val normalizedKeys = sourcePaths.map { path -> MediaFolderTree.normalizePath(path) }.toSet()
    return readyFolders.firstOrNull { summary ->
        MediaFolderTree.normalizePath(summary.folder.sourcePath) in normalizedKeys
    }
}

/** 非快照的 Snackbar 展示协程持有器：新消息到达时取消旧展示，不触发 Compose 重组。 */
private class HomeSnackbarJobHolder {
    var job: Job? = null
}

private fun Context.openAppSettings() {
    val intent = markAppInitiatedExternalIntent(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ),
    )
    launchAppInitiatedExternalActivity(suppressPause = false) { startActivity(intent) }
}

private data class HomeHeaderAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val modifier: Modifier = Modifier,
    val emphasized: Boolean = false,
)

/** 仅在页面首次就绪时请求一次初始焦点；返回页面时保留焦点记忆，不覆盖焦点恢复。 */
@Composable
private fun rememberFirstEntryFocusRequester(
    isReady: Boolean,
    key: Any? = Unit,
    hasFocus: () -> Boolean,
): FocusRequester {
    val enabled = rememberTelevisionOrKeyboardInput()
    val currentEnabled by rememberUpdatedState(enabled)
    val focusManager = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    var lastRequestedKey by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(isReady, key) {
        val targetKey = key?.toString() ?: return@LaunchedEffect
        if (!shouldStartInitialScreenFocus(isReady, currentEnabled, lastRequestedKey, targetKey)) {
            return@LaunchedEffect
        }
        val focused = requester.requestFocusVerified(
            focusManager = focusManager,
            hasFocus = hasFocus,
            tag = "HomeInitialFocus",
        )
        if (focused) lastRequestedKey = targetKey
    }
    return requester
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun HomeScreenEmptyPreview() {
    OneFrameTheme(themeId = AppThemeId.ZINC_LIGHT) {
        HomeScreen(
            uiState = HomeUiState.Ready(
                folders = emptyList(),
                continueCard = null,
                recentlyPlayed = emptyList(),
                favorites = emptyList(),
                totalMediaCount = 0,
            ),
            scanningFolderId = null,
            onImportClick = {},
            onSettingsClick = {},
            onSearchClick = {},
            onHistoryClick = {},
            onFavoritesClick = {},
            onFolderClick = { _, _ -> },
            onPlayItem = {},
            onRescanFolderRequest = {},
            onCancelRescan = {},
            onExpandFolderRequest = {},
            onMergeGroupRequest = {},
            onRenameFolderRequest = {},
            onDeleteFolderRequest = {},
            onClearRecentRequest = {},
            onNetworkMediaClick = {},
            onRetryLoad = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun HomeScreenErrorPreview() {
    OneFrameTheme(themeId = AppThemeId.ZINC_LIGHT) {
        HomeScreen(
            uiState = HomeUiState.Error,
            scanningFolderId = null,
            onImportClick = {},
            onSettingsClick = {},
            onSearchClick = {},
            onHistoryClick = {},
            onFavoritesClick = {},
            onFolderClick = { _, _ -> },
            onPlayItem = {},
            onRescanFolderRequest = {},
            onCancelRescan = {},
            onExpandFolderRequest = {},
            onMergeGroupRequest = {},
            onRenameFolderRequest = {},
            onDeleteFolderRequest = {},
            onClearRecentRequest = {},
            onNetworkMediaClick = {},
            onRetryLoad = {},
        )
    }
}
