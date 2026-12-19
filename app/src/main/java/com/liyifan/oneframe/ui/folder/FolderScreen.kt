/*
[INPUT]: 依赖 Compose Material3（Scaffold/Surface/IconButton/Text）、图标、foundation（layout、padding）、runtime（SideEffect、DisposableEffect）、lifecycle-runtime-compose、saveable、ui.focus（FocusRequester、focusRequester、onFocusChanged）、ui.layout.onGloballyPositioned、ui.platform（LocalContext、LocalDensity）、ui.res.stringResource/pluralStringResource 与 R.string/R.plurals 的 folder_* 字符串资源；依赖同包状态、控制器、消息（toAppUndoSnackbarMessage）、控件、内容、搜索栏、弹窗、FolderDualPane、shouldUseFolderDualPane 与播放列表导入导出；依赖 ui.components（AppTopBar、AppPrimaryButton、BreadcrumbBar、DelayedLoadingIndicator、EmptyState、initialFocusGroup、AppSortMenu、AppPlayQueueMenu、AppPlayQueueMenuItem、AppUndoSnackbarHost、showAppUndoSnackbar、rememberAppWindowSize）、ui.navigation.AppTopBarObstruction、ui.player.PlaybackQueueHandoff、ui.theme、data、domain；焦点控件复用 AppFocusIconButton、AppTextButton
[OUTPUT]: 导出 FolderRoute（含 onOpenHidden 前往隐藏媒体页回调）、internal FolderScreen（含仅在点击展开时置位的 searchAutoFocus 与处理回调，支持外部注入 searchButtonFocusRequester 作为关闭弹窗的持久锚点）与 internal FolderUiActions（收敛目录页全部交互回调含 onOpenHidden）与 internal shouldCollapseFolderSearch；internal FolderScrollMemory（按不含布局后缀的记忆键保存布局形态、索引、偏移与首个可见媒体 id 锚点）；文件内私有 buildBreadcrumbs、空目录 @Preview 与展开宽度双窗格 @Preview
[POS]: ui/folder 的目录浏览页顶层编排。顶栏标题取当前目录名、副标题计数取当前目录子树可见媒体数，空目录态在顶部保留完整面包屑并可滚动、仅当前目录无子目录无可见媒体且非搜索态时展示（隐藏/移除唯一直接媒体后停留当前目录且子目录仍正常展示）；加载失败/不存在/空目录全屏空态可垂直滚动并把 Scaffold safeDrawing 内边距（顶部、起止横向与底部/IME）放进滚动内容内边距，加载态居中保留 Scaffold 内边距，空目录面包屑保留顶部与横向安全区，内容可滚到系统栏后且不叠加 imePadding；根路径顶栏返回描述与不存在/根目录空态返回按钮使用通用返回上一页文案（folder_back），加载失败错误态使用 EmptyState 默认中性图标样式。搜索展开状态与上次路径均经 rememberSaveable 保留，仅 currentPath 实际变化时收起搜索；输入与展开状态在旋转与返回后保持，searchAutoFocus 仅用户点击搜索图标展开时置位并在处理/关闭/收起/进入多选后清除，旋转恢复与已有搜索词不自动聚焦弹键盘。持有消息收集（collectLatest 避免串行阻塞，经 FolderMessage.toAppUndoSnackbarMessage 映射后调用共享 showAppUndoSnackbar 展示，Scaffold snackbarHost 复用共享 AppUndoSnackbarHost）、标签/标题弹层与确认弹窗状态，并承载单条媒体移除确认弹窗（按媒体 id 经 rememberSaveable 保留、归还实际行菜单触发 requester，旋转后回退搜索按钮持久锚点，确认调用 removeMedia）；系统返回经 AppNavigationBackHandler 仅在存在弹层/多选/搜索/子目录时启用并消费完整进度后按待确认导入→标题编辑→标签弹层→多选→搜索→上级目录优先级处理，顶栏返回与系统返回都直接返回上级目录；顶栏副标题以复数资源传入当前目录子树可见媒体数，等宽数字由统一 AppTopBar 承接；页面以 paneTitle 播报，Scaffold 使用 WindowInsets.safeDrawing 并由内边距/consumeWindowInsets 避让显示开孔，关闭搜索后仅在 TV/键盘输入下把焦点还给搜索按钮；顶栏搜索与视图切换图标按钮提供 tooltip 悬停/焦点提示，顶栏仅保留共享 AppPlayQueueMenu 播放队列与搜索，队列菜单仅在 folder 非空且非加载中/加载失败/不存在时展示（正常空目录保留导入入口），排序、视图切换、筛选入口 FolderFilterToggle 与进入多选文本按钮并排成单行工具栏（Row 间距 AppSpacing.controlGap，筛选入口在可筛选时显示，进入多选取 textSecondary 中性色，48dp 触达与焦点环不变），排序复用共享 AppSortMenu（footer 承载文件夹按名称排序说明）并由其提供当前排序字段与方向 stateDescription；搜索展开或多选操作栏显示时经 onGloballyPositioned 测量实际追加高度换算 dp（多选栏扣除固定第二操作行基线）并经 SideEffect 写入 ui.navigation.AppTopBarObstruction.extraHeightDp 供更新横幅避让，关闭或离开页面重置 0；空目录态仅当当前目录直属 hiddenCount 大于 0 时展示隐藏说明与「前往隐藏的媒体」主按钮（onOpenHidden），否则保留原文件移走/空目录说明与返回动作，筛选面板展开时 FilterChipsRow（showToggle=false）出现在工具栏下方且展开状态 rememberSaveable 保留，面包屑与筛选摘要移入内容列表首项随列表滚动避免横屏与 IME 下顶栏过高挤压结果区（双窗格 dualPaneHeader 仍内联 ActiveFiltersSummaryRow 与 FilterChipsRow）；多选总时长在操作栏以等宽数字显示，进入多选时保留搜索上下文并聚焦操作栏，取消全选只清空选择保持多选，退出时按 searchFocused 聚焦搜索按钮或内容首项并播报，根路径标题与面包屑使用本地化 R.string.home_internal_storage 而非入库旧语言名；标签弹层关闭后经 rememberFocusReturnOnDismiss 归还焦点（选择模式归还操作栏标签触发 requester，单条行菜单入口归还菜单关闭的实际触发 requester，旋转后回退持久搜索按钮锚点），请求失败才兜底 moveFocusOrClear，不再在关闭时无条件移焦；单条重命名弹窗关闭归还至实际挂载的行菜单触发 requester 而批量重命名归还操作栏 requester；移除/标记已播完/标记未看确认弹窗状态经 rememberSaveable 旋转保留且选择清空时复位关闭并归还触发控件焦点；旋转后单条重命名、单条标签或单条移除触发 requester 丢失时由按选择模式切换的持久搜索按钮锚点承接归还焦点；单条菜单直出隐藏（onHideItem 调用 hideMedia）与移除确认（onRequestRemoveItem），无需先进入多选；多选切换焦点仅在 selectionMode 实际变化时请求（返回播放页不重抢首项焦点）；排序菜单关闭后焦点归还触发按钮；顶栏附加行经 windowInsetsPadding 消费横向安全区并整体铺 appColors.background 不透明底；单条点击播放前把当前可见媒体 uiState.items 顺序写入 PlaybackQueueHandoff（不在可见列表时清空）；业务 key 变化重新请求首项焦点（首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式，以 rootHasFocus 实际焦点状态判定、失败时先重试再 moveFocus 回退，仅聚焦成功才写入 lastRequestedKey 使失败后同 key 仍可补焦），LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式、返回页面无焦点时回落请求；内容区不按 scrollKey 重建列表，滚动记忆 key 含搜索词并按 key 持续保存、仅 scrollKey 实际变化时滚动恢复（配置重建由 LazyState Saver 保留；键末段区分 dual/single，记忆按不含后缀的键保存布局形态与首个可见媒体 id 锚点，布局切换时按锚点定位而不复用另一形态的索引），列表经 consumeWindowInsets 消费 Scaffold 内边距并接收 innerPadding 作为 contentPadding 叠加起止横向安全区与底部安全区使内容可滚到系统栏后；展开宽度（rememberAppWindowSize 经 shouldUseFolderDualPane 判定 ScreenWidthClass.EXPANDED ≥840dp）且当前目录有子文件夹、非搜索态时在正常内容分支渲染 FolderDualPane 子文件夹导航双窗格：左栏面包屑/返回上级/子文件夹列表复用导航语义点击调用 openDirectory 进入该目录，右栏复用网格或列表渲染 uiState.items 与 dualPaneHeader 筛选行（与单栏同一数据源，不混合子文件夹媒体），多选、队列、导出与播放交接统一使用 uiState.items；无子文件夹的纯媒体目录与搜索态收起左栏直接走原整页网格/列表路径，紧凑与中等宽度路径零改动；支持单条媒体长按菜单触发重命名/编辑标签/隐藏/移除；FolderScreen 通过 FolderUiActions 与 snackbarHost 槽位保持无状态可预览；TV/键盘下按错误态/空态动作与内容首项请求初始焦点，业务 key 变化与返回无焦点时均回落请求。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.Breadcrumb
import com.liyifan.oneframe.domain.FolderDirectoryNode
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.domain.MediaSelectionPolicy
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.MediaTypeFilter
import com.liyifan.oneframe.domain.PlaybackFilter
import com.liyifan.oneframe.domain.QueuePlaybackPolicy
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppNavigationBackHandler
import com.liyifan.oneframe.ui.components.AppPlayQueueMenu
import com.liyifan.oneframe.ui.components.AppPlayQueueMenuItem
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSortMenu
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.AppUndoSnackbarHost
import com.liyifan.oneframe.ui.components.BreadcrumbBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.moveFocusOrClear
import com.liyifan.oneframe.ui.components.rememberAppWindowSize
import com.liyifan.oneframe.ui.components.rememberFocusReturnOnDismiss
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.requestFocusBestEffort
import com.liyifan.oneframe.ui.components.requestFocusVerified
import com.liyifan.oneframe.ui.components.shouldStartInitialScreenFocus
import com.liyifan.oneframe.ui.components.showAppUndoSnackbar
import com.liyifan.oneframe.ui.navigation.AppTopBarObstruction
import com.liyifan.oneframe.ui.player.PlaybackQueueHandoff
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppList
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun FolderRoute(
    viewModel: FolderViewModel,
    onBack: () -> Unit,
    onItemClick: (Long) -> Unit,
    onOpenHidden: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tagState by viewModel.tagState.collectAsStateWithLifecycle()
    val titleEditState by viewModel.titleEditState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchAutoFocus by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val undoActionLabel = stringResource(R.string.folder_undo)
    val tagActionFocusRequester = remember { FocusRequester() }

    LaunchedEffect(viewModel, undoActionLabel, context) {
        viewModel.messages.collectLatest { message ->
            showAppUndoSnackbar(
                snackbarHostState = snackbarHostState,
                message = message.toAppUndoSnackbarMessage(
                    context = context,
                    undoLabel = undoActionLabel,
                    onUndo = {
                        when (message.undoAction) {
                            FolderUndoAction.REMOVAL -> viewModel.undoLastRemoval()
                            FolderUndoAction.HIDE -> viewModel.undoLastHide()
                        }
                    },
                ),
            )
        }
    }
    var lastSearchPath by rememberSaveable { mutableStateOf(uiState.currentPath) }
    LaunchedEffect(uiState.currentPath) {
        if (!shouldCollapseFolderSearch(lastSearchPath, uiState.currentPath)) return@LaunchedEffect
        lastSearchPath = uiState.currentPath
        searchAutoFocus = false
        searchExpanded = false
    }

    val playlistImport = rememberFolderPlaylistImport(
        libraryItems = { uiState.allItems },
        onPlayQueue = { mediaIds ->
            val firstId = mediaIds.firstOrNull()
            if (firstId != null) {
                PlaybackQueueHandoff.set(mediaIds, initialMediaId = firstId)
                onItemClick(firstId)
            }
        },
        onMessage = viewModel::postInfoMessage,
        resetKey = uiState.folder?.id to uiState.currentPath,
    )

    val canHandleBack = playlistImport.pendingImport != null ||
        titleEditState.visible ||
        tagState.visible ||
        uiState.selectionMode ||
        (uiState.folder != null && (searchExpanded || uiState.isSearchActive)) ||
        (uiState.folder != null && uiState.currentPath.isNotEmpty())
    AppNavigationBackHandler(enabled = canHandleBack) {
        if (playlistImport.pendingImport != null) {
            playlistImport.onDismissPendingImport()
        } else if (titleEditState.visible) {
            viewModel.dismissTitleEditor()
        } else if (tagState.visible) {
            viewModel.dismissTagDialog()
        } else if (uiState.selectionMode) {
            viewModel.exitSelection()
        } else if (uiState.folder != null && (searchExpanded || uiState.isSearchActive)) {
            if (uiState.searchQuery.isNotEmpty()) {
                viewModel.clearSearch()
            } else {
                searchAutoFocus = false
                searchExpanded = false
            }
        } else if (!viewModel.navigateUp()) {
            onBack()
        }
    }

    val startVisiblePlayback: (shuffle: Boolean) -> Unit = { shuffle ->
        val order = QueuePlaybackPolicy.buildPlayOrder(
            mediaIds = uiState.items.map { item -> item.id },
            shuffle = shuffle,
        )
        val firstId = order.firstOrNull()
        if (firstId != null) {
            PlaybackQueueHandoff.set(order)
            onItemClick(firstId)
        }
    }
    val rootFolderLabel = stringResource(R.string.home_internal_storage)
    val playlistExport = rememberFolderPlaylistExport(onMessage = viewModel::postInfoMessage)
    val exportVisiblePlaylist: () -> Unit = {
        val sourceFolderName = uiState.folder?.let { folder ->
            if (MediaFolderTree.normalizePath(folder.sourcePath).isEmpty()) {
                rootFolderLabel
            } else {
                folder.name
            }
        }
        playlistExport.onExportRequested(
            playlistSourceName(sourceFolderName, uiState.currentPath),
            uiState.items.map { item ->
                M3uEntry(title = item.title, uri = item.uri, durationMs = item.durationMs)
            },
        )
    }
    val selectionBarRenameFocusRequester = remember { FocusRequester() }
    val searchButtonAnchorRequester = remember { FocusRequester() }
    val selectionRenameFocusRequester = if (uiState.selectionMode) {
        selectionBarRenameFocusRequester
    } else {
        searchButtonAnchorRequester
    }
    val queueMenuFocusRequester = remember { FocusRequester() }
    var singleItemRenameTriggerRequester by remember { mutableStateOf<FocusRequester?>(null) }
    var singleItemRemoveId by rememberSaveable { mutableStateOf<Long?>(null) }
    var singleItemRemoveTriggerRequester by remember { mutableStateOf<FocusRequester?>(null) }
    var singleItemTagTriggerRequester by remember { mutableStateOf<FocusRequester?>(null) }
    val tagReturnFocusRequester = if (uiState.selectionMode) {
        tagActionFocusRequester
    } else {
        singleItemTagTriggerRequester ?: selectionRenameFocusRequester
    }
    rememberFocusReturnOnDismiss(
        visible = tagState.visible,
        restoreRequester = tagReturnFocusRequester,
    )
    FolderScreen(
        uiState = uiState,
        searchExpanded = searchExpanded,
        searchAutoFocus = searchAutoFocus,
        onSearchAutoFocusHandled = { searchAutoFocus = false },
        titleRenameFocusRequester = selectionRenameFocusRequester,
        queueMenuFocusRequester = queueMenuFocusRequester,
        searchButtonFocusRequester = searchButtonAnchorRequester,
        actions = FolderUiActions(
            onToggleViewMode = { viewModel.setGridMode(!uiState.gridMode) },
            onOpenSearch = {
                searchAutoFocus = true
                searchExpanded = true
            },
            onCloseSearch = {
                searchAutoFocus = false
                viewModel.clearSearch()
                searchExpanded = false
            },
            onSearchQueryChange = viewModel::setSearchQuery,
            onToggleSearchRecursive = viewModel::toggleSearchRecursive,
            onClearSearch = viewModel::clearSearch,
            onSortFieldChange = viewModel::setSortField,
            onSortDirectionChange = viewModel::setSortDirection,
            onPlaybackFilterChange = viewModel::setPlaybackFilter,
            onMediaTypeFilterChange = viewModel::setMediaTypeFilter,
            onOnlyFavoritesChange = viewModel::setOnlyFavorites,
            onTagFilterChange = viewModel::setTagFilter,
            onToggleFavorite = viewModel::toggleFavorite,
            onEditMediaTags = { mediaId, triggerRequester ->
                singleItemTagTriggerRequester = triggerRequester
                viewModel.openTagDialogForMedia(mediaId)
            },
            onClearFilters = viewModel::clearFilters,
            onNavigateUp = { if (!viewModel.navigateUp()) onBack() },
            onOpenDirectory = viewModel::openDirectory,
            onItemClick = { mediaId ->
                val visibleIds = uiState.items.map { item -> item.id }
                if (visibleIds.isNotEmpty() && mediaId in visibleIds) {
                    PlaybackQueueHandoff.set(visibleIds, initialMediaId = mediaId)
                } else {
                    PlaybackQueueHandoff.clear()
                }
                onItemClick(mediaId)
            },
            onPlayAll = { startVisiblePlayback(false) },
            onShuffleAll = { startVisiblePlayback(true) },
            onExportPlaylist = exportVisiblePlaylist,
            isExportingPlaylist = playlistExport.isExporting,
            onImportPlaylist = playlistImport.onImportRequested,
            isImportingPlaylist = playlistImport.isImporting,
            onEnterSelection = {
                searchAutoFocus = false
                viewModel.enterSelectionMode()
            },
            onToggleSelection = viewModel::toggleSelection,
            onSelectAll = viewModel::selectAll,
            onDeselectAll = viewModel::deselectAll,
            onClearSelection = viewModel::exitSelection,
            onSetSelectedFavorite = viewModel::setSelectedFavorite,
            onRequestRenameTitle = {
                singleItemRenameTriggerRequester = null
                viewModel.openTitleEditor()
            },
            onRequestRenameItem = { mediaId, triggerRequester ->
                singleItemRenameTriggerRequester = triggerRequester
                viewModel.openTitleEditorForMedia(mediaId)
            },
            onHideItem = viewModel::hideMedia,
            onRequestRemoveItem = { mediaId, triggerRequester ->
                singleItemRemoveTriggerRequester = triggerRequester
                singleItemRemoveId = mediaId
            },
            onRequestTags = {
                singleItemTagTriggerRequester = null
                viewModel.openTagDialog()
            },
            onMarkSelectedWatched = viewModel::markSelectedWatched,
            onMarkSelectedUnwatched = viewModel::resetSelectedWatched,
            onHideSelected = viewModel::hideSelectedMedia,
            onRemoveSelected = viewModel::removeSelectedMedia,
            onBack = onBack,
            onRetryLoad = viewModel::retryLoad,
            onOpenHidden = onOpenHidden,
        ),
        snackbarHost = { AppUndoSnackbarHost(hostState = snackbarHostState) },
        tagActionFocusRequester = tagActionFocusRequester,
    )
    if (tagState.visible) {
        FolderTagDialog(
            state = tagState,
            onDismiss = viewModel::dismissTagDialog,
            onToggleTag = viewModel::toggleTagForSelected,
            onCreateTag = viewModel::createTagForSelected,
            returnFocusRequester = tagReturnFocusRequester,
        )
    }
    if (titleEditState.visible) {
        RenameMediaDialog(
            state = titleEditState,
            onConfirm = viewModel::renameMediaTitle,
            onInputChange = viewModel::clearTitleEditError,
            onDismiss = viewModel::dismissTitleEditor,
            returnFocusRequester = singleItemRenameTriggerRequester ?: selectionRenameFocusRequester,
        )
    }
    val singleRemoveTarget = singleItemRemoveId?.let { id ->
        uiState.items.firstOrNull { item -> item.id == id }
            ?: uiState.allItems.firstOrNull { item -> item.id == id }
    }
    LaunchedEffect(uiState.isLoading, singleItemRemoveId, singleRemoveTarget?.id) {
        if (!uiState.isLoading && singleItemRemoveId != null && singleRemoveTarget == null) {
            singleItemRemoveId = null
        }
    }
    if (singleRemoveTarget != null) {
        RemoveSelectedMediaDialog(
            selectedCount = 1,
            mediaTitle = singleRemoveTarget.title,
            onConfirm = {
                val mediaId = singleRemoveTarget.id
                singleItemRemoveId = null
                viewModel.removeMedia(mediaId)
            },
            onDismiss = { singleItemRemoveId = null },
            returnFocusRequester = singleItemRemoveTriggerRequester ?: selectionRenameFocusRequester,
        )
    }
    playlistImport.pendingImport?.let { pending ->
        PlaylistImportConfirmDialog(
            pending = pending,
            onConfirm = playlistImport.onConfirmPendingImport,
            onDismiss = playlistImport.onDismissPendingImport,
            returnFocusRequester = queueMenuFocusRequester,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FolderScreen(
    uiState: FolderUiState,
    searchExpanded: Boolean,
    actions: FolderUiActions,
    snackbarHost: @Composable () -> Unit = {},
    tagActionFocusRequester: FocusRequester? = null,
    searchAutoFocus: Boolean = false,
    onSearchAutoFocusHandled: () -> Unit = {},
    titleRenameFocusRequester: FocusRequester? = null,
    queueMenuFocusRequester: FocusRequester? = null,
    searchButtonFocusRequester: FocusRequester? = null,
) {
    val onToggleViewMode = actions.onToggleViewMode
    val onOpenSearch = actions.onOpenSearch
    val onCloseSearch = actions.onCloseSearch
    val onSearchQueryChange = actions.onSearchQueryChange
    val onToggleSearchRecursive = actions.onToggleSearchRecursive
    val onClearSearch = actions.onClearSearch
    val onSortFieldChange = actions.onSortFieldChange
    val onSortDirectionChange = actions.onSortDirectionChange
    val onPlaybackFilterChange = actions.onPlaybackFilterChange
    val onMediaTypeFilterChange = actions.onMediaTypeFilterChange
    val onOnlyFavoritesChange = actions.onOnlyFavoritesChange
    val onTagFilterChange = actions.onTagFilterChange
    val onToggleFavorite = actions.onToggleFavorite
    val onEditMediaTags = actions.onEditMediaTags
    val onClearFilters = actions.onClearFilters
    val onNavigateUp = actions.onNavigateUp
    val onOpenDirectory = actions.onOpenDirectory
    val onItemClick = actions.onItemClick
    val onPlayAll = actions.onPlayAll
    val onShuffleAll = actions.onShuffleAll
    val onExportPlaylist = actions.onExportPlaylist
    val isExportingPlaylist = actions.isExportingPlaylist
    val onImportPlaylist = actions.onImportPlaylist
    val isImportingPlaylist = actions.isImportingPlaylist
    val onEnterSelection = actions.onEnterSelection
    val onToggleSelection = actions.onToggleSelection
    val onSelectAll = actions.onSelectAll
    val onDeselectAll = actions.onDeselectAll
    val onClearSelection = actions.onClearSelection
    val onSetSelectedFavorite = actions.onSetSelectedFavorite
    val onRequestRenameTitle = actions.onRequestRenameTitle
    val onRequestRenameItem = actions.onRequestRenameItem
    val onHideItem = actions.onHideItem
    val onRequestRemoveItem = actions.onRequestRemoveItem
    val onRequestTags = actions.onRequestTags
    val onMarkSelectedWatched = actions.onMarkSelectedWatched
    val onMarkSelectedUnwatched = actions.onMarkSelectedUnwatched
    val onHideSelected = actions.onHideSelected
    val onRemoveSelected = actions.onRemoveSelected
    val onBack = actions.onBack
    val onOpenHidden = actions.onOpenHidden
    val folder = uiState.folder
    val windowSize = rememberAppWindowSize()
    val dualPane = shouldUseFolderDualPane(windowSize.widthClass) &&
        uiState.subfolders.isNotEmpty() &&
        !uiState.isSearchActive &&
        !searchExpanded
    val notFoundShown = !uiState.isLoading && !uiState.loadFailed && (uiState.notFound || folder == null)
    val emptyDirectoryShown = !uiState.isLoading &&
        folder != null &&
        !uiState.notFound &&
        isFolderDirectoryEmpty(
            subfolderCount = uiState.subfolders.size,
            itemCount = uiState.items.size,
            directMediaCount = uiState.mediaInDirectoryCount,
            searchActive = uiState.isSearchActive,
        )
    val searchFocused = searchExpanded || uiState.isSearchActive
    val density = LocalDensity.current
    var searchBlockHeightDp by remember { mutableStateOf(0f) }
    var selectionActionBarHeightDp by remember { mutableStateOf(0f) }
    val standardFolderActionRowHeightDp = AppList.rowMinHeight.value
    val topBarExtraHeightDp = when {
        uiState.selectionMode -> (selectionActionBarHeightDp - standardFolderActionRowHeightDp)
            .coerceAtLeast(0f)
        searchExpanded && folder != null -> searchBlockHeightDp
        else -> 0f
    }
    SideEffect { AppTopBarObstruction.extraHeightDp = topBarExtraHeightDp }
    DisposableEffect(Unit) {
        onDispose { AppTopBarObstruction.extraHeightDp = 0f }
    }
    val initialFocusKey: String? = when {
        uiState.isLoading -> null
        uiState.loadFailed -> "load-failed"
        notFoundShown -> "not-found"
        emptyDirectoryShown && !searchFocused -> {
            if (uiState.currentPath.isEmpty()) "empty-root" else "empty-nested"
        }
        searchFocused -> null
        else -> "content:${uiState.currentPath}"
    }
    var rootHasFocus by remember { mutableStateOf(false) }
    val initialFocusRequester = rememberFirstEntryFocusRequester(
        isReady = initialFocusKey != null,
        key = initialFocusKey,
        hasFocus = { rootHasFocus },
    )
    val contentFocusModifier = if (initialFocusKey?.startsWith("content") == true) {
        Modifier.initialFocusGroup(initialFocusRequester)
    } else {
        Modifier
    }
    val rootFolderLabel = stringResource(R.string.home_internal_storage)
    val folderTitleFallback = stringResource(R.string.folder_title_fallback)
    val displayFolderName = when {
        folder == null -> folderTitleFallback
        MediaFolderTree.normalizePath(folder.sourcePath).isEmpty() -> rootFolderLabel
        else -> folder.name
    }
    val crumbs = remember(displayFolderName, uiState.currentPath) {
        buildBreadcrumbs(displayFolderName, uiState.currentPath)
    }
    val directoryTitle = folderDirectoryTitle(displayFolderName, uiState.currentPath)
    val directoryMediaCount = folderDirectoryMediaCount(uiState.allItems, uiState.currentPath)
    val selectionTargets = remember(uiState.items) {
        uiState.items.map { it.toSelectionTarget() }
    }
    val selectionSummary = remember(selectionTargets, uiState.selectedIds) {
        MediaSelectionPolicy.summary(uiState.selectedIds, selectionTargets)
    }
    val desiredFavorite = remember(selectionTargets, uiState.selectedIds) {
        MediaSelectionPolicy.desiredFavorite(uiState.selectedIds, selectionTargets)
    }
    val selectedMediaIds = remember(selectionTargets, uiState.selectedIds) {
        MediaSelectionPolicy.selectedMediaIds(uiState.selectedIds, selectionTargets)
    }
    val scrollMemory = rememberSaveable(
        saver = FolderScrollMemory.Saver,
    ) { FolderScrollMemory() }
    val layoutTag = if (dualPane) "dual" else "single"
    val scrollKey = buildString {
        append(if (uiState.gridMode) "grid" else "list")
        append(':').append(uiState.currentPath)
        append(':').append(uiState.sortField.name)
        append(':').append(uiState.sortDirection.name)
        append(':').append(uiState.playbackFilter.name)
        append(':').append(uiState.mediaTypeFilter.name)
        append(':').append(uiState.onlyFavorites)
        append(':').append(uiState.selectedTagId?.toString() ?: "all-tags")
        append(':').append(if (uiState.isSearchActive) "search" else "browse")
        append(':').append(uiState.searchRecursive)
        append(':').append(uiState.searchQuery)
        append(':').append(layoutTag)
    }
    val memoryKey = scrollKey.dropLast(layoutTag.length + 1)
    val scrollRestore = resolveFolderScrollRestore(scrollMemory[memoryKey], layoutTag)
    val initialScroll = scrollRestore.initialScroll
    val anchorMediaId = scrollRestore.anchorMediaId
    var showRemoveDialog by rememberSaveable { mutableStateOf(false) }
    var showMarkUnwatchedDialog by rememberSaveable { mutableStateOf(false) }
    var showMarkWatchedDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(selectedMediaIds.isEmpty()) {
        if (selectedMediaIds.isEmpty()) {
            showMarkUnwatchedDialog = false
            showMarkWatchedDialog = false
            showRemoveDialog = false
        }
    }
    val fallbackSearchButtonFocusRequester = remember { FocusRequester() }
    val effectiveSearchButtonFocusRequester =
        searchButtonFocusRequester ?: fallbackSearchButtonFocusRequester
    val selectionMoreFocusRequester = remember { FocusRequester() }
    val selectionRemoveFocusRequester = remember { FocusRequester() }
    val localTitleRenameFocusRequester = remember { FocusRequester() }
    val localQueueMenuFocusRequester = remember { FocusRequester() }
    val selectionRenameFocusRequester =
        titleRenameFocusRequester ?: localTitleRenameFocusRequester
    val effectiveQueueMenuFocusRequester =
        queueMenuFocusRequester ?: localQueueMenuFocusRequester
    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    val currentTelevisionOrKeyboardInput by rememberUpdatedState(televisionOrKeyboardInput)
    val currentRootHasFocus by rememberUpdatedState(rootHasFocus)
    val currentInitialFocusRequester by rememberUpdatedState(initialFocusRequester)
    val currentInitialFocusKey by rememberUpdatedState(initialFocusKey)
    val focusManager = LocalFocusManager.current
    val resumeFocusScope = rememberCoroutineScope()
    LifecycleResumeEffect(initialFocusKey) {
        if (currentTelevisionOrKeyboardInput && currentInitialFocusKey != null && !currentRootHasFocus) {
            resumeFocusScope.launch {
                withFrameNanos { }
                if (!currentRootHasFocus) {
                    currentInitialFocusRequester.requestFocusVerified(
                        focusManager = focusManager,
                        hasFocus = { rootHasFocus },
                        tag = "FolderScreen",
                    )
                }
            }
        }
        onPauseOrDispose { }
    }
    var wasSearchExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(searchExpanded) {
        if (televisionOrKeyboardInput && wasSearchExpanded && !searchExpanded && folder != null) {
            if (!effectiveSearchButtonFocusRequester.requestFocusBestEffort()) {
                focusManager.moveFocusOrClear()
            }
        }
        wasSearchExpanded = searchExpanded
    }
    val selectionBarFocusRequester = remember { FocusRequester() }
    var previousSelectionMode by rememberSaveable { mutableStateOf(uiState.selectionMode) }
    LaunchedEffect(uiState.selectionMode) {
        if (previousSelectionMode == uiState.selectionMode) return@LaunchedEffect
        previousSelectionMode = uiState.selectionMode
        if (!televisionOrKeyboardInput) return@LaunchedEffect
        withFrameNanos { }
        val requester = when {
            uiState.selectionMode -> selectionBarFocusRequester
            searchFocused -> effectiveSearchButtonFocusRequester
            else -> initialFocusRequester
        }
        requester.requestFocusVerified(
            focusManager = focusManager,
            hasFocus = { rootHasFocus },
            tag = "FolderScreen",
        )
    }
    val paneTitleText = directoryTitle
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    val listHeader: (@Composable () -> Unit)? = if (uiState.selectionMode || folder == null) {
        null
    } else {
        {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (uiState.currentPath.isNotEmpty()) {
                    BreadcrumbBar(
                        crumbs = crumbs,
                        onNavigate = onOpenDirectory,
                        modifier = Modifier.padding(bottom = Spacing.s4),
                    )
                }
                if (uiState.hasActiveFilters) {
                    ActiveFiltersSummaryRow(
                        playbackFilter = uiState.playbackFilter,
                        mediaTypeFilter = uiState.mediaTypeFilter,
                        onlyFavorites = uiState.onlyFavorites,
                        tags = uiState.tags,
                        selectedTagId = uiState.selectedTagId,
                        onClearFilters = onClearFilters,
                    )
                }
            }
        }
    }
    val dualPaneHeader: (@Composable () -> Unit)? = if (uiState.selectionMode || folder == null) {
        null
    } else {
        {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (uiState.hasActiveFilters) {
                    ActiveFiltersSummaryRow(
                        playbackFilter = uiState.playbackFilter,
                        mediaTypeFilter = uiState.mediaTypeFilter,
                        onlyFavorites = uiState.onlyFavorites,
                        tags = uiState.tags,
                        selectedTagId = uiState.selectedTagId,
                        onClearFilters = onClearFilters,
                    )
                }
                if (
                    uiState.isSearchActive ||
                    uiState.mediaInDirectoryCount > 0 ||
                    uiState.tagFilterActive
                ) {
                    FilterChipsRow(
                        playbackFilter = uiState.playbackFilter,
                        mediaTypeFilter = uiState.mediaTypeFilter,
                        onlyFavorites = uiState.onlyFavorites,
                        tags = uiState.tags,
                        selectedTagId = uiState.selectedTagId,
                        onPlaybackFilterChange = onPlaybackFilterChange,
                        onMediaTypeFilterChange = onMediaTypeFilterChange,
                        onOnlyFavoritesChange = onOnlyFavoritesChange,
                        onTagFilterChange = onTagFilterChange,
                    )
                }
            }
        }
    }
    Scaffold(
        modifier = Modifier
            .semantics { paneTitle = paneTitleText }
            .onFocusChanged { rootHasFocus = it.hasFocus },
        containerColor = appColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column(
                modifier = Modifier
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                    )
                    .background(appColors.background),
            ) {
                if (uiState.selectionMode) {
                    val selectedTitle = pluralStringResource(
                        R.plurals.folder_selected_count_title,
                        uiState.selectedIds.size,
                        uiState.selectedIds.size,
                    )
                    AppTopBar(
                        title = selectedTitle,
                        onBack = onClearSelection,
                        backContentDescription = stringResource(R.string.folder_exit_selection),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coordinates ->
                                val heightDp = with(density) {
                                    coordinates.size.height.toDp().value
                                }
                                if (selectionActionBarHeightDp != heightDp) {
                                    selectionActionBarHeightDp = heightDp
                                }
                            },
                    ) {
                        SelectionActionBar(
                            summary = selectionSummary,
                            desiredFavorite = desiredFavorite,
                            onToggleSelectAll = {
                                if (selectionSummary.allSelected) onDeselectAll() else onSelectAll()
                            },
                            onSetFavorite = onSetSelectedFavorite,
                            onRequestRename = onRequestRenameTitle,
                            onRequestTags = onRequestTags,
                            onRequestMarkWatched = {
                                if (selectedMediaIds.isNotEmpty()) showMarkWatchedDialog = true
                            },
                            onRequestMarkUnwatched = {
                                if (selectedMediaIds.isNotEmpty()) showMarkUnwatchedDialog = true
                            },
                            onRequestHide = onHideSelected,
                            onRequestRemove = {
                                if (selectedMediaIds.isNotEmpty()) showRemoveDialog = true
                            },
                            selectAllFocusRequester = selectionBarFocusRequester,
                            tagsFocusRequester = tagActionFocusRequester,
                            moreActionsFocusRequester = selectionMoreFocusRequester,
                            removeFocusRequester = selectionRemoveFocusRequester,
                            renameFocusRequester = selectionRenameFocusRequester,
                        )
                    }
                } else {
                    val topBarTitle = directoryTitle
                    val topBarSubtitle = if (folder != null) {
                        pluralStringResource(
                            R.plurals.folder_media_total_format,
                            directoryMediaCount,
                            directoryMediaCount,
                        )
                    } else {
                        null
                    }
                    val backDescription = if (uiState.currentPath.isEmpty()) {
                        stringResource(R.string.folder_back)
                    } else {
                        stringResource(R.string.folder_back_to_parent)
                    }
                    AppTopBar(
                        title = topBarTitle,
                        subtitle = topBarSubtitle,
                        onBack = onNavigateUp,
                        backContentDescription = backDescription,
                        actions = {
                            val showQueueMenu = folder != null &&
                                !uiState.isLoading &&
                                !uiState.loadFailed &&
                                !uiState.notFound
                            if (showQueueMenu) {
                                val visibleMediaCount = uiState.items.size
                                val hasVisibleMedia = visibleMediaCount > 0
                                val queueStateDescription = pluralStringResource(
                                    R.plurals.folder_play_queue_state_description,
                                    visibleMediaCount,
                                    visibleMediaCount,
                                )
                                val playAllStateDescription = pluralStringResource(
                                    R.plurals.folder_play_all_state_description,
                                    visibleMediaCount,
                                    visibleMediaCount,
                                )
                                val shuffleAllStateDescription = pluralStringResource(
                                    R.plurals.folder_shuffle_all_state_description,
                                    visibleMediaCount,
                                    visibleMediaCount,
                                )
                                val exportStateDescription = if (isExportingPlaylist) {
                                    stringResource(R.string.folder_export_playlist_state_exporting)
                                } else {
                                    pluralStringResource(
                                        R.plurals.folder_export_playlist_state_description,
                                        visibleMediaCount,
                                        visibleMediaCount,
                                    )
                                }
                                val importStateDescription = if (isImportingPlaylist) {
                                    stringResource(R.string.folder_import_playlist_state_importing)
                                } else {
                                    stringResource(R.string.folder_import_playlist_state_description)
                                }
                                AppPlayQueueMenu(
                                    triggerIcon = AppIcons.PlaylistPlay,
                                    triggerContentDescription = stringResource(
                                        R.string.folder_play_queue_content_description,
                                    ),
                                    triggerStateDescription = queueStateDescription,
                                    groups = listOf(
                                        listOf(
                                            AppPlayQueueMenuItem(
                                                label = stringResource(R.string.folder_play_all),
                                                icon = AppIcons.PlaylistPlay,
                                                stateDescription = playAllStateDescription,
                                                enabled = hasVisibleMedia,
                                                onClick = onPlayAll,
                                            ),
                                            AppPlayQueueMenuItem(
                                                label = stringResource(R.string.folder_shuffle_all),
                                                icon = AppIcons.Shuffle,
                                                stateDescription = shuffleAllStateDescription,
                                                enabled = hasVisibleMedia,
                                                onClick = onShuffleAll,
                                            ),
                                            AppPlayQueueMenuItem(
                                                label = pluralStringResource(
                                                    R.plurals.folder_export_playlist_format,
                                                    visibleMediaCount,
                                                    visibleMediaCount,
                                                ),
                                                icon = AppIcons.FileDownload,
                                                stateDescription = exportStateDescription,
                                                enabled = hasVisibleMedia && !isExportingPlaylist,
                                                onClick = onExportPlaylist,
                                            ),
                                            AppPlayQueueMenuItem(
                                                label = stringResource(R.string.folder_import_playlist),
                                                icon = AppIcons.FileUpload,
                                                stateDescription = importStateDescription,
                                                enabled = !isImportingPlaylist,
                                                onClick = onImportPlaylist,
                                            ),
                                        ),
                                    ),
                                    triggerFocusRequester = effectiveQueueMenuFocusRequester,
                                )
                            }
                            if (folder != null) {
                                val folderSearchLabel = stringResource(
                                    if (searchExpanded) {
                                        R.string.folder_close_search
                                    } else {
                                        R.string.folder_search_content_description
                                    },
                                )
                                AppFocusIconButton(
                                    onClick = {
                                        if (searchExpanded) onCloseSearch() else onOpenSearch()
                                    },
                                    modifier = Modifier.focusRequester(effectiveSearchButtonFocusRequester),
                                    tooltip = folderSearchLabel,
                                ) {
                                    Icon(
                                        imageVector = if (searchExpanded) {
                                            AppIcons.Close
                                        } else {
                                            AppIcons.Search
                                        },
                                        contentDescription = if (searchExpanded) {
                                            stringResource(R.string.folder_close_search)
                                        } else {
                                            stringResource(R.string.folder_search_content_description)
                                        },
                                        tint = if (searchExpanded) {
                                            appColors.accent
                                        } else {
                                            appColors.textSecondary
                                        },
                                    )
                                }
                            }
                        },
                    )
                    if (folder != null) {
                        val showFilterEntry = !uiState.selectionMode &&
                            (uiState.isSearchActive || uiState.mediaInDirectoryCount > 0 || uiState.tagFilterActive)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = AppSpacing.screenHorizontal,
                                    end = AppSpacing.screenHorizontal,
                                    bottom = Spacing.s4,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                        ) {
                            AppSortMenu(
                                sortField = uiState.sortField,
                                sortDirection = uiState.sortDirection,
                                onSortFieldChange = onSortFieldChange,
                                onSortDirectionChange = onSortDirectionChange,
                                footer = {
                                    Text(
                                        text = stringResource(R.string.folder_sort_folder_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = appColors.textTertiary,
                                        modifier = Modifier.padding(
                                            horizontal = Spacing.s16,
                                            vertical = Spacing.s8,
                                        ),
                                    )
                                },
                            )
                            val viewModeLabel = stringResource(
                                if (uiState.gridMode) {
                                    R.string.folder_switch_to_list
                                } else {
                                    R.string.folder_switch_to_grid
                                },
                            )
                            AppFocusIconButton(
                                onClick = onToggleViewMode,
                                tooltip = viewModeLabel,
                            ) {
                                Icon(
                                    imageVector = if (uiState.gridMode) AppIcons.ViewAgenda else AppIcons.GridView,
                                    contentDescription = viewModeLabel,
                                    tint = appColors.textSecondary,
                                )
                            }
                            if (showFilterEntry) {
                                FolderFilterToggle(
                                    activeFilterCount = activeFolderFilterCount(
                                        playbackFilter = uiState.playbackFilter,
                                        mediaTypeFilter = uiState.mediaTypeFilter,
                                        onlyFavorites = uiState.onlyFavorites,
                                        selectedTagId = uiState.selectedTagId,
                                    ),
                                    expanded = filtersExpanded,
                                    onClick = { filtersExpanded = !filtersExpanded },
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            if (uiState.items.isNotEmpty()) {
                                val enterSelectionState = stringResource(
                                    R.string.folder_enter_selection_state,
                                )
                                AppTextButton(
                                    onClick = onEnterSelection,
                                    modifier = Modifier
                                        .heightIn(min = AppComponentTokens.TouchTarget)
                                        .semantics { stateDescription = enterSelectionState },
                                ) {
                                    Text(
                                        text = stringResource(R.string.folder_enter_selection),
                                        color = appColors.textSecondary,
                                    )
                                }
                            }
                        }
                        if (showFilterEntry && filtersExpanded) {
                            FilterChipsRow(
                                playbackFilter = uiState.playbackFilter,
                                mediaTypeFilter = uiState.mediaTypeFilter,
                                onlyFavorites = uiState.onlyFavorites,
                                tags = uiState.tags,
                                selectedTagId = uiState.selectedTagId,
                                onPlaybackFilterChange = onPlaybackFilterChange,
                                onMediaTypeFilterChange = onMediaTypeFilterChange,
                                onOnlyFavoritesChange = onOnlyFavoritesChange,
                                onTagFilterChange = onTagFilterChange,
                                expanded = true,
                                onExpandedChange = { filtersExpanded = it },
                                showToggle = false,
                                modifier = Modifier.padding(horizontal = AppSpacing.screenHorizontal),
                            )
                        }
                    }
                    if (folder != null && searchExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coordinates ->
                                    val heightDp = with(density) {
                                        coordinates.size.height.toDp().value
                                    }
                                    if (searchBlockHeightDp != heightDp) {
                                        searchBlockHeightDp = heightDp
                                    }
                                },
                        ) {
                            FolderSearchInput(
                                query = uiState.searchQuery,
                                onQueryChange = onSearchQueryChange,
                                onClearQuery = onClearSearch,
                                autoFocus = searchAutoFocus,
                                onAutoFocusHandled = onSearchAutoFocusHandled,
                            )
                            if (uiState.isSearchActive) {
                                FolderSearchOptionsRow(
                                    recursive = uiState.searchRecursive,
                                    resultCount = uiState.items.size,
                                    onToggleRecursive = onToggleSearchRecursive,
                                )
                            }
                        }
                    }
                }
            }
        },
        snackbarHost = snackbarHost,
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val safeStart = padding.calculateStartPadding(layoutDirection)
        val safeEnd = padding.calculateEndPadding(layoutDirection)
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    DelayedLoadingIndicator()
                }
            }

            uiState.loadFailed -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = safeStart + AppSpacing.screenHorizontal,
                            end = safeEnd + AppSpacing.screenHorizontal,
                            top = padding.calculateTopPadding(),
                            bottom = padding.calculateBottomPadding() + AppSpacing.screenBottom,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = AppIcons.ErrorOutline,
                        title = stringResource(R.string.folder_load_failed_title),
                        description = stringResource(R.string.folder_load_failed_description),
                        action = {
                            AppPrimaryButton(
                                text = stringResource(R.string.folder_retry),
                                onClick = actions.onRetryLoad,
                                modifier = Modifier.focusRequester(initialFocusRequester),
                            )
                        },
                    )
                }
            }

            uiState.notFound || folder == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = safeStart,
                            end = safeEnd,
                            top = padding.calculateTopPadding(),
                            bottom = padding.calculateBottomPadding() + AppSpacing.screenBottom,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = AppIcons.FolderOpen,
                        title = stringResource(R.string.folder_not_found_title),
                        description = stringResource(R.string.folder_not_found_description),
                        action = {
                            AppPrimaryButton(
                                text = stringResource(R.string.folder_back),
                                onClick = onBack,
                                modifier = Modifier.focusRequester(initialFocusRequester),
                            )
                        },
                    )
                }
            }

            emptyDirectoryShown -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = padding.calculateTopPadding())
                        .consumeWindowInsets(padding),
                ) {
                    if (uiState.currentPath.isNotEmpty()) {
                        BreadcrumbBar(
                            crumbs = crumbs,
                            onNavigate = onOpenDirectory,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = safeStart + AppSpacing.screenHorizontal,
                                    end = safeEnd + AppSpacing.screenHorizontal,
                                    top = Spacing.s8,
                                    bottom = Spacing.s4,
                                ),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = safeStart,
                                end = safeEnd,
                                bottom = padding.calculateBottomPadding() + AppSpacing.screenBottom,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val emptyDescription = if (uiState.currentPath.isEmpty()) {
                            stringResource(R.string.folder_empty_description_root)
                        } else {
                            stringResource(R.string.folder_empty_description_nested)
                        }
                        val hiddenCount = uiState.hiddenCount
                        if (hiddenCount > 0) {
                            EmptyState(
                                icon = AppIcons.VisibilityOff,
                                title = stringResource(R.string.folder_hidden_empty_title),
                                description = pluralStringResource(
                                    R.plurals.folder_hidden_empty_description,
                                    hiddenCount,
                                    hiddenCount,
                                ),
                                action = {
                                    AppPrimaryButton(
                                        text = stringResource(R.string.folder_hidden_empty_open_hidden),
                                        onClick = onOpenHidden,
                                        modifier = Modifier.focusRequester(initialFocusRequester),
                                    )
                                },
                            )
                        } else {
                            EmptyState(
                                icon = AppIcons.FolderOpen,
                                title = stringResource(R.string.folder_empty_title),
                                description = emptyDescription,
                                action = {
                                    if (uiState.currentPath.isNotEmpty()) {
                                        AppPrimaryButton(
                                            text = stringResource(R.string.folder_back_to_parent),
                                            onClick = onNavigateUp,
                                            modifier = Modifier.focusRequester(initialFocusRequester),
                                        )
                                    } else {
                                        AppPrimaryButton(
                                            text = stringResource(R.string.folder_back),
                                            onClick = onBack,
                                            modifier = Modifier.focusRequester(initialFocusRequester),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }

            else -> {
                val saveScroll: (String, Int, Int, Long?) -> Unit = { _, index, offset, anchor ->
                    scrollMemory.put(memoryKey, layoutTag, index, offset, anchor)
                }
                if (dualPane) {
                    FolderDualPane(
                        uiState = uiState,
                        crumbs = crumbs,
                        header = dualPaneHeader,
                        actions = actions,
                        scrollKey = scrollKey,
                        initialScroll = initialScroll,
                        anchorMediaId = anchorMediaId,
                        onSaveScroll = saveScroll,
                        innerPadding = padding,
                        modifier = Modifier
                            .fillMaxSize()
                            .consumeWindowInsets(padding)
                            .then(contentFocusModifier),
                    )
                } else if (uiState.gridMode) {
                    FolderGridContent(
                        uiState = uiState,
                        onOpenDirectory = onOpenDirectory,
                        onItemClick = onItemClick,
                        onToggleFavorite = onToggleFavorite,
                        onEditMediaTags = onEditMediaTags,
                        onRequestRenameItem = onRequestRenameItem,
                        onHideItem = onHideItem,
                        onRequestRemoveItem = onRequestRemoveItem,
                        onToggleSelection = onToggleSelection,
                        onClearFilters = onClearFilters,
                        onClearSearch = onClearSearch,
                        initialScroll = initialScroll,
                        anchorMediaId = anchorMediaId,
                        onSaveScroll = saveScroll,
                        scrollKey = scrollKey,
                        innerPadding = padding,
                        header = listHeader,
                        modifier = Modifier
                            .fillMaxSize()
                            .consumeWindowInsets(padding)
                            .then(contentFocusModifier),
                    )
                } else {
                    FolderListContent(
                        uiState = uiState,
                        onOpenDirectory = onOpenDirectory,
                        onItemClick = onItemClick,
                        onToggleFavorite = onToggleFavorite,
                        onEditMediaTags = onEditMediaTags,
                        onRequestRenameItem = onRequestRenameItem,
                        onHideItem = onHideItem,
                        onRequestRemoveItem = onRequestRemoveItem,
                        onToggleSelection = onToggleSelection,
                        onClearFilters = onClearFilters,
                        onClearSearch = onClearSearch,
                        initialScroll = initialScroll,
                        anchorMediaId = anchorMediaId,
                        onSaveScroll = saveScroll,
                        scrollKey = scrollKey,
                        innerPadding = padding,
                        header = listHeader,
                        contentAlignment = Alignment.TopStart,
                        modifier = Modifier
                            .fillMaxSize()
                            .consumeWindowInsets(padding)
                            .then(contentFocusModifier),
                    )
                }
            }
        }
    }
    if (showRemoveDialog && selectedMediaIds.isNotEmpty()) {
        RemoveSelectedMediaDialog(
            selectedCount = selectedMediaIds.size,
            onConfirm = {
                showRemoveDialog = false
                onRemoveSelected()
            },
            onDismiss = { showRemoveDialog = false },
            returnFocusRequester = selectionRemoveFocusRequester,
        )
    }
    if (showMarkWatchedDialog && selectedMediaIds.isNotEmpty()) {
        MarkWatchedConfirmDialog(
            selectedCount = selectedMediaIds.size,
            onConfirm = {
                showMarkWatchedDialog = false
                onMarkSelectedWatched()
            },
            onDismiss = { showMarkWatchedDialog = false },
            returnFocusRequester = selectionMoreFocusRequester,
        )
    }
    if (showMarkUnwatchedDialog && selectedMediaIds.isNotEmpty()) {
        MarkUnwatchedConfirmDialog(
            selectedCount = selectedMediaIds.size,
            onConfirm = {
                showMarkUnwatchedDialog = false
                onMarkSelectedUnwatched()
            },
            onDismiss = { showMarkUnwatchedDialog = false },
            returnFocusRequester = selectionMoreFocusRequester,
        )
    }
}

/** 目录页全部交互回调的收敛容器；FolderScreen 只读取状态与 actions，便于预览与无状态测试。 */
internal data class FolderUiActions(
    val onToggleViewMode: () -> Unit,
    val onOpenSearch: () -> Unit,
    val onCloseSearch: () -> Unit,
    val onSearchQueryChange: (String) -> Unit,
    val onToggleSearchRecursive: () -> Unit,
    val onClearSearch: () -> Unit,
    val onSortFieldChange: (MediaSortField) -> Unit,
    val onSortDirectionChange: (SortDirection) -> Unit,
    val onPlaybackFilterChange: (PlaybackFilter) -> Unit,
    val onMediaTypeFilterChange: (MediaTypeFilter) -> Unit,
    val onOnlyFavoritesChange: (Boolean) -> Unit,
    val onTagFilterChange: (Long?) -> Unit,
    val onToggleFavorite: (MediaItemEntity) -> Unit,
    val onEditMediaTags: (Long, FocusRequester) -> Unit,
    val onClearFilters: () -> Unit,
    val onNavigateUp: () -> Unit,
    val onOpenDirectory: (String) -> Unit,
    val onItemClick: (Long) -> Unit,
    val onPlayAll: () -> Unit,
    val onShuffleAll: () -> Unit,
    val onExportPlaylist: () -> Unit,
    val isExportingPlaylist: Boolean,
    val onImportPlaylist: () -> Unit,
    val isImportingPlaylist: Boolean,
    val onEnterSelection: () -> Unit,
    val onToggleSelection: (Long) -> Unit,
    val onSelectAll: () -> Unit,
    val onDeselectAll: () -> Unit,
    val onClearSelection: () -> Unit,
    val onSetSelectedFavorite: (Boolean) -> Unit,
    val onRequestRenameTitle: () -> Unit,
    val onRequestRenameItem: (Long, FocusRequester) -> Unit,
    val onRequestTags: () -> Unit,
    val onMarkSelectedWatched: () -> Unit,
    val onMarkSelectedUnwatched: () -> Unit,
    val onHideSelected: () -> Unit,
    val onRemoveSelected: () -> Unit,
    val onBack: () -> Unit,
    val onRetryLoad: () -> Unit = {},
    val onHideItem: (Long) -> Unit = {},
    val onRequestRemoveItem: (Long, FocusRequester) -> Unit = { _, _ -> },
    val onOpenHidden: () -> Unit = {},
)

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun FolderScreenEmptyPreview() {
    OneFrameTheme(themeId = AppThemeId.ZINC_LIGHT) {
        FolderScreen(
            uiState = FolderUiState(
                isLoading = false,
                folder = ImportedFolderEntity(
                    id = 1L,
                    name = "Movies",
                    sourcePath = "/storage/emulated/0/Movies",
                    importedAt = 0L,
                ),
                totalMediaCount = 0,
                mediaInDirectoryCount = 0,
            ),
            searchExpanded = false,
            actions = folderPreviewActions(),
        )
    }
}

@Preview(showBackground = true, widthDp = 1280, heightDp = 800)
@Composable
private fun FolderScreenDualPanePreview() {
    OneFrameTheme(themeId = AppThemeId.ZINC_LIGHT) {
        val currentItems = listOf(
            MediaItemEntity(
                id = 1L,
                folderId = 1L,
                uri = "content://media/1",
                title = "Alpha",
                fileName = "alpha.mp4",
                mediaType = MediaType.VIDEO,
                durationMs = 60_000L,
                sizeBytes = 1_000L,
                relativePath = "alpha.mp4",
                parentPath = "",
                addedAt = 1L,
            ),
        )
        FolderScreen(
            uiState = FolderUiState(
                isLoading = false,
                folder = ImportedFolderEntity(
                    id = 1L,
                    name = "Movies",
                    sourcePath = "/storage/emulated/0/Movies",
                    importedAt = 0L,
                ),
                subfolders = listOf(
                    FolderDirectoryNode(
                        path = "Season",
                        name = "Season",
                        mediaCount = 1,
                        subfolderCount = 0,
                    ),
                    FolderDirectoryNode(
                        path = "Extras",
                        name = "Extras",
                        mediaCount = 2,
                        subfolderCount = 0,
                    ),
                ),
                items = currentItems,
                totalMediaCount = 1,
                mediaInDirectoryCount = 1,
            ),
            searchExpanded = false,
            actions = folderPreviewActions(),
        )
    }
}

private fun folderPreviewActions(): FolderUiActions = FolderUiActions(
    onToggleViewMode = {},
    onOpenSearch = {},
    onCloseSearch = {},
    onSearchQueryChange = {},
    onToggleSearchRecursive = {},
    onClearSearch = {},
    onSortFieldChange = {},
    onSortDirectionChange = {},
    onPlaybackFilterChange = {},
    onMediaTypeFilterChange = {},
    onOnlyFavoritesChange = {},
    onTagFilterChange = {},
    onToggleFavorite = {},
    onEditMediaTags = { _, _ -> },
    onClearFilters = {},
    onNavigateUp = {},
    onOpenDirectory = {},
    onItemClick = {},
    onPlayAll = {},
    onShuffleAll = {},
    onExportPlaylist = {},
    isExportingPlaylist = false,
    onImportPlaylist = {},
    isImportingPlaylist = false,
    onEnterSelection = {},
    onToggleSelection = {},
    onSelectAll = {},
    onDeselectAll = {},
    onClearSelection = {},
    onSetSelectedFavorite = {},
    onRequestRenameTitle = {},
    onRequestRenameItem = { _, _ -> },
    onRequestTags = {},
    onMarkSelectedWatched = {},
    onMarkSelectedUnwatched = {},
    onHideSelected = {},
    onRemoveSelected = {},
    onHideItem = {},
    onRequestRemoveItem = { _, _ -> },
    onBack = {},
)

/** 业务 key（如 currentPath）变化时重新请求首项焦点；同一 key 返回页面时保留焦点记忆。 */
@Composable
private fun rememberFirstEntryFocusRequester(
    isReady: Boolean,
    key: String? = null,
    hasFocus: () -> Boolean,
): FocusRequester {
    val enabled = rememberTelevisionOrKeyboardInput()
    val currentEnabled by rememberUpdatedState(enabled)
    val focusManager = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    var lastRequestedKey by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(isReady, key) {
        val targetKey = key ?: return@LaunchedEffect
        if (!shouldStartInitialScreenFocus(isReady, currentEnabled, lastRequestedKey, targetKey)) {
            return@LaunchedEffect
        }
        val focused = requester.requestFocusVerified(
            focusManager = focusManager,
            hasFocus = hasFocus,
            tag = "FolderScreen",
        )
        if (focused) lastRequestedKey = targetKey
    }
    return requester
}

/** 仅当目录路径实际变化时收起搜索栏；配置重建与从播放页返回保持搜索展开与输入。 */
internal fun shouldCollapseFolderSearch(previousPath: String, currentPath: String): Boolean = previousPath != currentPath

private fun buildBreadcrumbs(rootLabel: String, currentPath: String): List<Breadcrumb> {
    val result = mutableListOf(Breadcrumb(path = "", label = rootLabel))
    var prefix = ""
    for (segment in currentPath.split('/').filter { it.isNotEmpty() }) {
        prefix = if (prefix.isEmpty()) segment else "$prefix/$segment"
        result += Breadcrumb(path = prefix, label = segment)
    }
    return result
}

/** 记忆每个「视图+目录路径」的滚动位置：布局形态、惰性索引与偏移，以及首个可见媒体 id 锚点。 */
internal class FolderScrollMemory(initial: Map<String, List<Any>> = emptyMap()) {
    private val entries: MutableMap<String, FolderScrollEntry> = LinkedHashMap()

    init {
        initial.forEach { (key, raw) ->
            decode(raw)?.let { entries[key] = it }
        }
    }

    operator fun get(key: String): FolderScrollEntry? = entries[key]

    fun put(key: String, layout: String, index: Int, offset: Int, anchorMediaId: Long?) {
        entries[key] = FolderScrollEntry(layout, index, offset, anchorMediaId)
    }

    fun snapshot(): Map<String, List<Any>> = entries.mapValues { (_, entry) -> encode(entry) }

    companion object {
        private const val NO_ANCHOR = Long.MIN_VALUE

        val Saver: Saver<FolderScrollMemory, Map<String, List<Any>>> = Saver(
            save = { it.snapshot() },
            restore = { FolderScrollMemory(it) },
        )

        private fun encode(entry: FolderScrollEntry): List<Any> = listOf(entry.layout, entry.index, entry.offset, entry.anchorMediaId ?: NO_ANCHOR)

        private fun decode(raw: List<Any>): FolderScrollEntry? {
            val layout = raw.getOrNull(0) as? String ?: return null
            val index = raw.getOrNull(1) as? Int ?: return null
            val offset = raw.getOrNull(2) as? Int ?: return null
            val anchor = (raw.getOrNull(3) as? Long)?.takeIf { it != NO_ANCHOR }
            return FolderScrollEntry(layout, index, offset, anchor)
        }
    }
}
