/*
[INPUT]: 依赖 Compose Material3（含 SnackbarDuration/SnackbarResult）、图标、foundation（lazy、layout、verticalScroll）、activity-result、activity.compose（AppNavigationBackHandler）、ui.focus、semantics、lifecycle-runtime-compose、android.content.pm.PackageManager；依赖 pluralStringResource/stringResource 与 R.string/R.plurals 导入页资源；依赖同包 ImportViewModel/ImportUiState/ImportNotice/MediaPermissions/ImportComponents/ImportSearchBar/ImportSearchResults/importedFolderStatus/normalizeImportedFolderPaths；依赖 ui.findActivity、ui.theme、ui.player（markAppInitiatedExternalIntent/launchAppInitiatedExternalActivity）、util.AppLog、ui.components（AppTopBar、AppPrimaryButton、AppSecondaryButton、AppTextButton、AppFocusIconButton、AppAlertDialog、AlertDialogInitialFocus、BreadcrumbBar、SectionHeader、EmptyState、DelayedLoadingIndicator、AppSnackbarHost、rememberInitialScreenFocusRequester、initialFocusGroup、requestFocusBestEffort、moveFocusOrClear）；依赖 domain.MediaFolderTree、FolderTreeSearchPolicy、ImportSummary、ScreenLayoutPolicy、MediaScanProgress、MediaScanStage
[OUTPUT]: 导出 ImportRoute 与纯规则 importBackAction/ImportBackAction、PermissionRequestOutcome 与 permissionRequestOutcome（权限申请前后快照判定重扫/无变化/拒绝/永久拒绝）、PermissionSnapshot 与 encodePermissionSnapshot/decodePermissionSnapshot（权限快照可保存字符串编解码）；文件内私有 AppInitiatedRequestMultiplePermissionsContract、PermissionContent、ImportContent、importErrorMessageText 与 scanProgressText（按阶段与已读取数量格式化扫描进度文案）；导入结果格式化委托同包 ImportMessages
[POS]: ui/importflow 的导入页面主体。ImportRoute 处理媒体权限、限制访问横幅与无媒体空态的「选择更多视频 / 去设置」入口（主浏览与搜索态均传入），系统返回经 AppNavigationBackHandler 与 importBackAction 优先关闭搜索（清空搜索词并收起搜索框），搜索未展开时才返回上一级目录；权限永久拒绝说明与已有目录树扫描失败状态条经 ImportNeutralStatusMessage 中性 textSecondary 呈现（不使用 error 红），仅权限软拒绝保留 WARNING；搜索框仅在用户点击展开时置位 searchAutoFocus（rememberSaveable）后自动聚焦一次，处理后立即清除使旋转恢复与输入模式切换不重触发；系统设置单向跳转经 AppInitiatedRequestMultiplePermissionsContract/markAppInitiatedExternalIntent 与 launchAppInitiatedExternalActivity(suppressPause = false) 守卫仅抑制自动画中画不抑制后台暂停，结果型媒体权限请求保留默认 suppressPause = true 避免误暂停；权限页与全屏空态/错误态容器可垂直滚动并把 Scaffold safeDrawing 内边距（顶部、起止横向与底部/IME）放进滚动内容内边距，加载态居中保留 Scaffold 内边距，内容可滚到系统栏后（不再叠加 imePadding；底栏保留独立 imePadding 避让键盘），扫描失败错误条左右统一 16dp 栅格（safeStart/End + groupedInset + rowContentInset），扫描失败空态使用 EmptyState 默认中性图标样式，全屏无媒体/扫描失败/扫描取消空态的唯一救援动作统一 AppPrimaryButton（单按钮紧凑、受限访问等多动作并存才以 AppPrimaryButton 主救援搭配全宽等宽 AppSecondaryButton 次动作，组件最小高度 48dp），扫描态在加载指示下方按 uiState.scanProgress 展示视频/音频阶段与累计已读取数量（可空时回退通用扫描文案，取消按钮与首焦保持不变），权限申请前把各必需权限授权快照编码为字符串经 rememberSaveable 保存（权限弹窗期间旋转或进程重建后仍能还原上一快照），选择器返回解码恢复并经 permissionRequestOutcome 判定：当前或此前受限访问一律强制 loadCandidates(force=true) 重扫（覆盖 Android 14 部分授权再次选择更多视频后快照不变），真正无变化且非受限访问才显示可选择更多视频或去设置的 Snackbar 提示（直达系统设置），拒绝与永久拒绝更新对应状态与持久化标记（永久拒绝标记经 ImportViewModel 在 IO 异步加载，组合期安全默认 false 不读 SharedPreferences）；前台恢复检测到权限变化时强制重扫，pendingNotice 先消费再展示，并在导入时由 ViewModel 暴露 completedImportResult 终态，当前组合消费后携带来源路径回传首页用于「打开」动作（配置重建后仍生效）；PermissionContent/ImportContent 经 snackbarHost 槽位注入 Snackbar，PermissionContent Scaffold 声明 contentWindowInsets = WindowInsets.safeDrawing 并 consumeWindowInsets 避让显示开孔；两页首焦统一经共享 rememberInitialScreenFocusRequester（仅以 isReady/key 为键、同一 key 只请求一次），业务 key（currentPath）变化时重新请求首项焦点并滚到列表首项，LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式、返回页面无焦点时经 requestFocusBestEffort + moveFocusOrClear 回落请求；ImportContent 顶栏返回仅层级返回、paneTitle、顶栏刷新强制重扫、首次取消扫描展示中性取消态与重新扫描主按钮、已有目录树扫描失败在内容区常驻错误与重试、面包屑与搜索根名本地化、关闭搜索焦点归还仅 TV/键盘触发并经 requestFocusBestEffort + moveFocusOrClear 兜底、扫描中禁用刷新并播报，扫描态取消扫描按钮挂 focusRequester 承接首次扫描期间 TV/键盘初始焦点（key「loading-cancel」），扫描结束切到内容首项或取消/空/错误态主按钮，纯导入无目录树态不抢占焦点，首次扫描取消后展示中性取消态与重新扫描主按钮，已有目录树扫描失败时在内容区常驻错误与重试入口，顶栏刷新强制重新扫描，切换目录保留搜索词与展开状态并暂时隐藏结果，面包屑与搜索结果显示本地化根名，搜索关闭后的焦点归还仅 TV/键盘触发，键盘搜索提交后重新显示结果；已选文件夹清单弹窗行与移除读屏描述使用相对根路径（分隔符取自 import_folder_path_separator 资源，如 Movies / 2024）并允许两行省略，底栏预览保留短名；已导入标记按预归一化路径集合 O(路径段数) 判定；底栏显示已选摘要与可移除清单并接入导入按钮焦点；列表项区分 contentType；导入结果与通知文案经 ImportMessages 按复数资源格式化；文件尾经 OneFrameTheme 组合真实 PermissionContent 与 ImportContent，附权限引导/加载/扫描失败/无媒体 4 个页面级 @Preview。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.FolderTreeSearchPolicy
import com.liyifan.oneframe.domain.ImportFolderTreeNode
import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.ImportedFolderStatus
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.domain.MediaScanProgress
import com.liyifan.oneframe.domain.MediaScanStage
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppNavigationBackHandler
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.BreadcrumbBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.moveFocusOrClear
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.requestFocusBestEffort
import com.liyifan.oneframe.ui.findActivity
import com.liyifan.oneframe.ui.player.launchAppInitiatedExternalActivity
import com.liyifan.oneframe.ui.player.markAppInitiatedExternalIntent
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppLayout
import com.liyifan.oneframe.ui.theme.AppSize
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.launch

@Composable
fun ImportRoute(
    viewModel: ImportViewModel,
    onBack: () -> Unit,
    onImported: (ImportSummary, List<String>) -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    var hasPermission by remember { mutableStateOf(MediaPermissions.hasPermission(context)) }
    var limitedAccess by remember { mutableStateOf(MediaPermissions.hasLimitedAccess(context)) }
    val permanentlyDenied by viewModel.permanentlyDenied.collectAsStateWithLifecycle()
    var deniedOnce by rememberSaveable { mutableStateOf(false) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchAutoFocus by rememberSaveable { mutableStateOf(false) }
    var lastPermissionRequestSnapshotRaw by rememberSaveable { mutableStateOf<String?>(null) }
    val permissionNoChangeMessage = stringResource(R.string.import_permission_no_change_message)
    val permissionSettingsAction = stringResource(R.string.import_go_to_settings)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = AppInitiatedRequestMultiplePermissionsContract,
    ) {
        val current = readPermissionSnapshot(context)
        val previous = decodePermissionSnapshot(lastPermissionRequestSnapshotRaw)
        lastPermissionRequestSnapshotRaw = null
        hasPermission = current.granted
        limitedAccess = current.limited
        val permanent = !current.granted &&
            context.findActivity()?.let { activity ->
                MediaPermissions.requiredPermissions().none { permission ->
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
                }
            } ?: false
        when (
            permissionRequestOutcome(
                previousGranted = previous?.granted ?: false,
                previousLimited = previous?.limited ?: false,
                previousPermissionStates = previous?.permissionStates ?: emptyList(),
                currentGranted = current.granted,
                currentLimited = current.limited,
                currentPermissionStates = current.permissionStates,
                permanentlyDenied = permanent,
            )
        ) {
            PermissionRequestOutcome.RESCAN -> {
                deniedOnce = false
                viewModel.setPermanentlyDenied(false)
                // 部分授权（limitedAccess 仍为 true）时权限快照可能完全不变，统一强制重扫以纳入本次新授权的媒体。
                viewModel.loadCandidates(force = true)
            }
            PermissionRequestOutcome.NO_CHANGE -> {
                deniedOnce = false
                viewModel.setPermanentlyDenied(false)
                snackbarScope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = permissionNoChangeMessage,
                        actionLabel = permissionSettingsAction,
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        context.openAppSettings()
                    }
                }
            }
            PermissionRequestOutcome.DENIED -> {
                deniedOnce = true
            }
            PermissionRequestOutcome.PERMANENTLY_DENIED -> {
                deniedOnce = true
                viewModel.setPermanentlyDenied(true)
            }
        }
    }

    LifecycleResumeEffect(Unit) {
        val granted = MediaPermissions.hasPermission(context)
        val limited = MediaPermissions.hasLimitedAccess(context)
        val permissionChanged = granted != hasPermission || limited != limitedAccess
        hasPermission = granted
        limitedAccess = limited
        if (granted) {
            deniedOnce = false
            if (permanentlyDenied) {
                viewModel.setPermanentlyDenied(false)
            }
            if (permissionChanged) {
                viewModel.loadCandidates(force = true)
            }
        } else if (!permanentlyDenied && deniedOnce) {
            val activity = context.findActivity()
            if (activity != null &&
                MediaPermissions.requiredPermissions().none { permission ->
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
                }
            ) {
                viewModel.setPermanentlyDenied(true)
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

    LaunchedEffect(uiState.pendingNotice, context) {
        val notice = uiState.pendingNotice ?: return@LaunchedEffect
        val message = formatImportNotice(context, notice)
        viewModel.consumeNotice()
        snackbarScope.launch { snackbarHostState.showSnackbar(message) }
    }

    val currentOnImported by rememberUpdatedState(onImported)
    LaunchedEffect(uiState.completedImportResult) {
        val completion = uiState.completedImportResult ?: return@LaunchedEffect
        currentOnImported(completion.summary, completion.sourcePaths)
        viewModel.consumeCompletedImportResult()
    }

    AppNavigationBackHandler(
        enabled = hasPermission &&
            (
                searchExpanded ||
                    uiState.searchQuery.isNotEmpty() ||
                    uiState.currentPath.isNotEmpty()
                ),
    ) {
        when (importBackAction(searchExpanded, uiState.searchQuery, uiState.currentPath)) {
            ImportBackAction.CLOSE_SEARCH -> {
                if (uiState.searchQuery.isNotEmpty()) viewModel.clearSearch()
                searchExpanded = false
                searchAutoFocus = false
            }
            ImportBackAction.NAVIGATE_UP -> viewModel.navigateUp()
            ImportBackAction.LEAVE -> onBack()
        }
    }
    val enterDirectory: (String) -> Unit = { path ->
        viewModel.enterDirectory(path)
        searchExpanded = false
        searchAutoFocus = false
    }

    val requestMediaPermissions = {
        lastPermissionRequestSnapshotRaw = encodePermissionSnapshot(readPermissionSnapshot(context))
        val launched = launchAppInitiatedExternalActivity {
            permissionLauncher.launch(MediaPermissions.requiredPermissions())
        }
        if (!launched) {
            lastPermissionRequestSnapshotRaw = null
            AppLog.w(TAG, "启动媒体权限请求失败")
        }
    }
    if (!hasPermission) {
        PermissionContent(
            permanentlyDenied = permanentlyDenied,
            deniedOnce = deniedOnce,
            snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
            onBack = onBack,
            onRequestPermission = requestMediaPermissions,
            onOpenSettings = { context.openAppSettings() },
        )
    } else {
        ImportContent(
            uiState = uiState,
            limitedAccess = limitedAccess,
            searchExpanded = searchExpanded,
            searchAutoFocus = searchAutoFocus,
            snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
            onBack = onBack,
            onNavigateUp = { if (!viewModel.navigateUp()) onBack() },
            onRefresh = { viewModel.loadCandidates(force = true) },
            onCancelScan = viewModel::cancelScan,
            onOpenSettings = { context.openAppSettings() },
            onRequestMoreAccess = requestMediaPermissions,
            onOpenSearch = {
                searchExpanded = true
                searchAutoFocus = true
            },
            onCloseSearch = {
                viewModel.clearSearch()
                searchExpanded = false
                searchAutoFocus = false
            },
            onSearchAutoFocusHandled = { searchAutoFocus = false },
            onSearchQueryChange = viewModel::setSearchQuery,
            onClearSearch = viewModel::clearSearch,
            onSubmitSearch = viewModel::showSearchResults,
            onEnterDirectory = enterDirectory,
            onToggleSelection = viewModel::toggleSelection,
            onImportClick = viewModel::importSelected,
        )
    }
}

private const val TAG = "ImportScreen"

/** 媒体权限系统弹窗 Intent 叠加 NO_USER_ACTION，配合 launchAppInitiatedExternalActivity 避免误暂停后台播放。 */
private object AppInitiatedRequestMultiplePermissionsContract :
    ActivityResultContract<Array<String>, Map<String, Boolean>>() {
    private val delegate = ActivityResultContracts.RequestMultiplePermissions()

    override fun createIntent(context: Context, input: Array<String>): Intent = markAppInitiatedExternalIntent(delegate.createIntent(context, input))

    override fun parseResult(resultCode: Int, intent: Intent?): Map<String, Boolean> = delegate.parseResult(resultCode, intent)

    override fun getSynchronousResult(
        context: Context,
        input: Array<String>,
    ): ActivityResultContract.SynchronousResult<Map<String, Boolean>>? = delegate.getSynchronousResult(context, input)
}

private fun Context.openAppSettings() {
    val intent = markAppInitiatedExternalIntent(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ),
    )
    val launched = launchAppInitiatedExternalActivity(suppressPause = false) { startActivity(intent) }
    if (!launched) AppLog.w(TAG, "打开应用设置页失败")
}

@Composable
private fun PermissionContent(
    permanentlyDenied: Boolean,
    deniedOnce: Boolean,
    snackbarHost: @Composable () -> Unit,
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val initialFocusRequester = rememberInitialScreenFocusRequester(
        isReady = true,
        key = "permission",
    )
    val pageTitle = stringResource(R.string.import_title)
    Scaffold(
        modifier = Modifier
            .semantics { paneTitle = pageTitle },
        containerColor = appColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = snackbarHost,
        topBar = {
            AppTopBar(title = pageTitle, onBack = onBack)
        },
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val safeStart = padding.calculateStartPadding(layoutDirection)
        val safeEnd = padding.calculateEndPadding(layoutDirection)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = safeStart,
                    end = safeEnd,
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding(),
                )
                .padding(bottom = AppLayout.screenBottom),
            contentAlignment = Alignment.Center,
        ) {
            EmptyState(
                icon = AppIcons.Lock,
                title = stringResource(R.string.import_permission_title),
                description = stringResource(R.string.import_permission_description),
                modifier = Modifier.widthIn(max = AppLayout.singleColumnMaxWidth),
                action = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (permanentlyDenied) {
                            ImportNeutralStatusMessage(
                                text = stringResource(R.string.import_permission_denied_message),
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

@Composable
private fun scanProgressText(progress: MediaScanProgress): String {
    val resId = when (progress.stage) {
        MediaScanStage.VIDEO -> R.plurals.import_scanning_video_progress
        MediaScanStage.AUDIO -> R.plurals.import_scanning_audio_progress
    }
    return pluralStringResource(resId, progress.scannedCount, progress.scannedCount)
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ImportContent(
    uiState: ImportUiState,
    limitedAccess: Boolean,
    searchExpanded: Boolean,
    searchAutoFocus: Boolean,
    snackbarHost: @Composable () -> Unit,
    onSearchAutoFocusHandled: () -> Unit,
    onBack: () -> Unit,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestMoreAccess: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSubmitSearch: () -> Unit,
    onEnterDirectory: (String) -> Unit,
    onToggleSelection: (String) -> Unit,
    onImportClick: () -> Unit,
) {
    val root = uiState.root
    val scanProgress = uiState.scanProgress
    val hasMedia = root != null && root.recursiveMediaCount > 0
    val searchActive = uiState.isSearchResultsShown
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
    val normalizedImportedPaths = remember(uiState.importedSourcePaths) {
        normalizeImportedFolderPaths(uiState.importedSourcePaths)
    }
    val importedStatusForPath: (String) -> ImportedFolderStatus = { path ->
        importedFolderStatus(path, normalizedImportedPaths)
    }
    val rootName = stringResource(R.string.home_internal_storage)
    val folderPathSeparator = stringResource(R.string.import_folder_path_separator)
    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    val importingWithoutTree = !uiState.isLoading && uiState.isImporting && root == null
    val initialFocusKey: String? = when {
        uiState.isLoading -> "loading-cancel"
        importingWithoutTree -> null
        root == null && uiState.errorMessage != null -> "error"
        root == null && uiState.scanCancelled -> "cancelled"
        root == null || !hasMedia -> "empty"
        searchExpanded || searchActive -> null
        else -> "content:${uiState.currentPath}"
    }
    var rootHasFocus by remember { mutableStateOf(false) }
    val initialFocusRequester = rememberInitialScreenFocusRequester(
        isReady = initialFocusKey != null,
        key = initialFocusKey,
    )
    val currentRootHasFocus by rememberUpdatedState(rootHasFocus)
    val currentInitialFocusRequester by rememberUpdatedState(initialFocusRequester)
    val currentTelevisionOrKeyboardInput by rememberUpdatedState(televisionOrKeyboardInput)
    val focusManager = LocalFocusManager.current
    val resumeFocusScope = rememberCoroutineScope()
    val contentListState = rememberLazyListState()
    var previousScrollPath by rememberSaveable { mutableStateOf(uiState.currentPath) }
    LaunchedEffect(uiState.currentPath) {
        if (!shouldResetImportScroll(previousScrollPath, uiState.currentPath)) return@LaunchedEffect
        previousScrollPath = uiState.currentPath
        contentListState.scrollToItem(0)
    }
    LifecycleResumeEffect(initialFocusKey) {
        if (currentTelevisionOrKeyboardInput && initialFocusKey != null && !currentRootHasFocus) {
            resumeFocusScope.launch {
                withFrameNanos { }
                if (!currentRootHasFocus) {
                    if (!currentInitialFocusRequester.requestFocusBestEffort()) {
                        focusManager.moveFocusOrClear()
                    }
                }
            }
        }
        onPauseOrDispose { }
    }
    val selectedFolderEntries = remember(root, selectedPaths, rootName, folderPathSeparator) {
        val tree = root
        if (tree == null) {
            emptyList()
        } else {
            selectedPaths.mapNotNull { path ->
                MediaFolderTree.findNode(tree, path)?.let { node ->
                    SelectedFolderEntry(
                        path = path,
                        name = node.name,
                        relativePath = selectedFolderRelativeLabel(rootName, path, folderPathSeparator),
                    )
                }
            }
        }
    }
    var showSelectedFoldersDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(selectedFolderEntries.isEmpty()) {
        if (selectedFolderEntries.isEmpty()) showSelectedFoldersDialog = false
    }
    val searchButtonFocusRequester = remember { FocusRequester() }
    val importButtonFocusRequester = remember { FocusRequester() }
    val selectionsButtonFocusRequester = remember { FocusRequester() }
    var wasSearchExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(searchExpanded) {
        if (televisionOrKeyboardInput && wasSearchExpanded && !searchExpanded && hasMedia) {
            if (!searchButtonFocusRequester.requestFocusBestEffort()) {
                focusManager.moveFocusOrClear()
            }
        }
        wasSearchExpanded = searchExpanded
    }
    val importTitle = stringResource(R.string.import_title)

    Scaffold(
        modifier = Modifier
            .semantics { paneTitle = importTitle }
            .onFocusChanged { rootHasFocus = it.hasFocus },
        containerColor = appColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = snackbarHost,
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
                        AppFocusIconButton(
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
                    val refreshEnabled = !uiState.isImporting && !uiState.isLoading
                    AppFocusIconButton(
                        onClick = onRefresh,
                        enabled = refreshEnabled,
                    ) {
                        Icon(
                            imageVector = AppIcons.Refresh,
                            contentDescription = if (uiState.isLoading) scanningLabel else stringResource(R.string.import_rescan),
                            tint = if (refreshEnabled) appColors.textSecondary else appColors.textTertiary,
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (hasMedia && folderCount > 0 && !uiState.isLoading) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                        )
                        .imePadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    val maxContentWidth = ScreenLayoutPolicy.contentMaxWidthDp(maxWidth.value)
                    Box(
                        modifier = Modifier
                            .then(
                                if (maxContentWidth != null) {
                                    Modifier.widthIn(max = maxContentWidth.dp)
                                } else {
                                    Modifier
                                },
                            )
                            .fillMaxWidth(),
                    ) {
                        ImportBottomBar(
                            folderCount = folderCount,
                            mediaCount = uiState.selectedMediaCount,
                            totalSizeBytes = uiState.selectedTotalSizeBytes,
                            isImporting = uiState.isImporting,
                            errorMessage = if (errorMessage is ImportError.ImportFailed) errorMessageText else null,
                            onImportClick = onImportClick,
                            selectedFolderNames = selectedFolderEntries.map { it.name },
                            onShowSelections = { showSelectedFoldersDialog = true },
                            importButtonModifier = Modifier.focusRequester(importButtonFocusRequester),
                            selectionsButtonModifier = Modifier.focusRequester(selectionsButtonFocusRequester),
                        )
                    }
                }
            }
        },
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val safeStart = padding.calculateStartPadding(layoutDirection)
        val safeEnd = padding.calculateEndPadding(layoutDirection)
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
                        val loadingLabel = when {
                            importingWithoutTree -> stringResource(R.string.import_importing)
                            scanProgress != null -> scanProgressText(scanProgress)
                            else -> stringResource(R.string.import_scanning)
                        }
                        Text(
                            text = loadingLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textSecondary,
                        )
                        if (uiState.isLoading) {
                            Spacer(Modifier.height(AppSpacing.blockGap))
                            AppSecondaryButton(
                                text = stringResource(R.string.import_cancel_scan),
                                onClick = onCancelScan,
                                modifier = Modifier.focusRequester(initialFocusRequester),
                            )
                        }
                    }
                }
            }

            root == null && uiState.errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = safeStart,
                            end = safeEnd,
                            top = padding.calculateTopPadding(),
                            bottom = padding.calculateBottomPadding(),
                        )
                        .padding(bottom = AppLayout.screenBottom),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = AppIcons.ErrorOutline,
                        title = stringResource(R.string.import_scan_failed_title),
                        description = errorMessageText.orEmpty(),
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

            root == null && uiState.scanCancelled -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = safeStart,
                            end = safeEnd,
                            top = padding.calculateTopPadding(),
                            bottom = padding.calculateBottomPadding(),
                        )
                        .padding(bottom = AppLayout.screenBottom),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = AppIcons.SearchOff,
                        title = stringResource(R.string.import_scan_cancelled_title),
                        description = stringResource(R.string.import_scan_cancelled_description),
                        action = {
                            AppPrimaryButton(
                                text = stringResource(R.string.import_rescan),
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
                        .consumeWindowInsets(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = safeStart,
                            end = safeEnd,
                            top = padding.calculateTopPadding(),
                            bottom = padding.calculateBottomPadding(),
                        )
                        .padding(bottom = AppLayout.screenBottom),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = AppIcons.FolderOpen,
                        title = stringResource(R.string.import_no_media_title),
                        description = stringResource(
                            if (limitedAccess) {
                                R.string.import_no_media_limited_description
                            } else {
                                R.string.import_no_media_description
                            },
                        ),
                        action = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                if (limitedAccess) {
                                    AppPrimaryButton(
                                        text = stringResource(R.string.import_select_more_videos),
                                        onClick = onRequestMoreAccess,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(initialFocusRequester),
                                    )
                                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                                    AppSecondaryButton(
                                        text = stringResource(R.string.import_go_to_settings),
                                        onClick = onOpenSettings,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                                    AppSecondaryButton(
                                        text = stringResource(R.string.import_rescan),
                                        onClick = onRefresh,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    AppPrimaryButton(
                                        text = stringResource(R.string.import_rescan),
                                        onClick = onRefresh,
                                        modifier = Modifier.focusRequester(initialFocusRequester),
                                    )
                                }
                            }
                        },
                    )
                }
            }

            else -> {
                val currentNode = uiState.currentNode ?: root
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = padding.calculateTopPadding())
                        .consumeWindowInsets(padding),
                ) {
                    if (errorMessage is ImportError.ScanFailed) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = safeStart + AppLayout.groupedInset + AppLayout.rowContentInset,
                                    end = safeEnd + AppLayout.groupedInset + AppLayout.rowContentInset,
                                    top = Spacing.s8,
                                    bottom = Spacing.s8,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                        ) {
                            ImportNeutralStatusMessage(
                                text = errorMessageText.orEmpty(),
                                modifier = Modifier.weight(1f),
                            )
                            AppTextButton(
                                onClick = onRefresh,
                                modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                            ) {
                                Text(
                                    text = stringResource(R.string.import_retry),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = appColors.accent,
                                )
                            }
                        }
                    }
                    if (searchExpanded || searchActive) {
                        ImportSearchInput(
                            query = uiState.searchQuery,
                            onQueryChange = onSearchQueryChange,
                            onClearQuery = onClearSearch,
                            onSubmitSearch = onSubmitSearch,
                            enabled = !uiState.isImporting,
                            autoFocus = searchAutoFocus,
                            onAutoFocusHandled = onSearchAutoFocusHandled,
                            modifier = Modifier.padding(start = safeStart, end = safeEnd),
                        )
                    }
                    if (searchActive) {
                        val searchRows = remember(root, uiState.searchQuery) {
                            FolderTreeSearchPolicy.visibleRows(root, uiState.searchQuery)
                        }
                        FolderSearchResults(
                            rows = searchRows,
                            rootLabel = rootName,
                            selectedPaths = selectedPaths,
                            importedSourcePaths = uiState.importedSourcePaths,
                            limitedAccess = limitedAccess,
                            onOpenSettings = onOpenSettings,
                            onRequestMoreAccess = onRequestMoreAccess,
                            onEnterDirectory = onEnterDirectory,
                            onToggleSelection = onToggleSelection,
                            onClearSearch = onClearSearch,
                            enabled = !uiState.isImporting,
                            bottomInset = padding.calculateBottomPadding(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(start = safeStart, end = safeEnd),
                        )
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            val maxContentWidth = ScreenLayoutPolicy.contentMaxWidthDp(maxWidth.value)
                            LazyColumn(
                                state = contentListState,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .then(
                                        if (maxContentWidth != null) {
                                            Modifier
                                                .widthIn(max = maxContentWidth.dp)
                                                .fillMaxWidth()
                                        } else {
                                            Modifier.fillMaxSize()
                                        },
                                    )
                                    .focusRestorer()
                                    .then(
                                        if (initialFocusKey?.startsWith("content") == true) {
                                            Modifier.initialFocusGroup(initialFocusRequester)
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentPadding = PaddingValues(
                                    start = safeStart + AppLayout.groupedInset,
                                    end = safeEnd + AppLayout.groupedInset,
                                    top = AppSpacing.screenTop,
                                    bottom = AppLayout.screenBottom + padding.calculateBottomPadding(),
                                ),
                            ) {
                                var hasPrecedingSection = false
                                fun sectionTopSpacing(): Modifier = if (hasPrecedingSection) Modifier.padding(top = AppSpacing.cardGap) else Modifier

                                if (limitedAccess) {
                                    item(key = "limited-banner") {
                                        LimitedAccessBanner(
                                            onOpenSettings = onOpenSettings,
                                            onRequestMoreAccess = onRequestMoreAccess,
                                            modifier = Modifier.padding(horizontal = AppLayout.rowContentInset),
                                        )
                                    }
                                    hasPrecedingSection = true
                                }
                                if (uiState.currentPath.isNotEmpty()) {
                                    val topSpacing = sectionTopSpacing()
                                    item(key = "breadcrumb") {
                                        BreadcrumbBar(
                                            crumbs = MediaFolderTree.breadcrumbs(
                                                path = uiState.currentPath,
                                                rootLabel = rootName,
                                            ),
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
                                            meta = pluralStringResource(
                                                R.plurals.import_subfolders_meta_format,
                                                currentNode.children.size,
                                                currentNode.children.size,
                                            ),
                                            modifier = headerSpacing.padding(horizontal = AppLayout.rowContentInset),
                                        )
                                    }
                                    itemsIndexed(
                                        items = currentNode.children,
                                        key = { _, child -> "dir:" + child.path },
                                        contentType = { _, _ -> "folder-row" },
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
                                            meta = pluralStringResource(
                                                R.plurals.import_section_media_meta_format,
                                                currentNode.directMedia.size,
                                                currentNode.directMedia.size,
                                            ),
                                            modifier = headerSpacing.padding(horizontal = AppLayout.rowContentInset),
                                        )
                                    }
                                    itemsIndexed(
                                        items = currentNode.directMedia,
                                        key = { _, media -> "media:" + media.uri },
                                        contentType = { _, _ -> "media-row" },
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
    if (showSelectedFoldersDialog) {
        val closeLabel = stringResource(R.string.import_close)
        AppAlertDialog(
            onDismissRequest = { showSelectedFoldersDialog = false },
            initialFocus = AlertDialogInitialFocus.DISMISS,
            returnFocusRequester = selectionsButtonFocusRequester,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = pluralStringResource(
                        R.plurals.import_selected_folders_dialog_title,
                        selectedFolderEntries.size,
                        selectedFolderEntries.size,
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = AppLayout.dialogMaxHeight)
                        .verticalScroll(rememberScrollState()),
                ) {
                    selectedFolderEntries.forEach { entry ->
                        val removeDescription = stringResource(
                            R.string.import_selected_folder_remove_description,
                            entry.relativePath,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = entry.relativePath,
                                style = MaterialTheme.typography.bodyMedium,
                                color = appColors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            AppTextButton(
                                onClick = { onToggleSelection(entry.path) },
                                enabled = !uiState.isImporting,
                                modifier = Modifier
                                    .heightIn(min = AppSize.TouchTarget)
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
                    modifier = Modifier.heightIn(min = AppSize.TouchTarget),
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

/** 仅当当前路径相对记住的路径实际变化时把导入列表滚到首项；配置重建保留 LazyListState 位置。 */
internal fun shouldResetImportScroll(previousPath: String, currentPath: String): Boolean = previousPath != currentPath

/** 导入页系统返回动作：搜索态（展开或仍有搜索词）先关闭搜索，搜索未展开才返回上一级目录。 */
internal enum class ImportBackAction {
    CLOSE_SEARCH,
    NAVIGATE_UP,
    LEAVE,
}

internal fun importBackAction(
    searchExpanded: Boolean,
    searchQuery: String,
    currentPath: String,
): ImportBackAction = when {
    searchExpanded || searchQuery.isNotBlank() -> ImportBackAction.CLOSE_SEARCH
    currentPath.isNotEmpty() -> ImportBackAction.NAVIGATE_UP
    else -> ImportBackAction.LEAVE
}

/** 权限申请前后的授权快照：总授权、受限访问与各必需权限授权状态。 */
internal data class PermissionSnapshot(
    val granted: Boolean,
    val limited: Boolean,
    val permissionStates: List<Boolean>,
)

/** 把权限快照编码为可经 rememberSaveable 保存的短字符串：前两位为 granted/limited，后续按位记录各权限状态。 */
internal fun encodePermissionSnapshot(snapshot: PermissionSnapshot): String = buildString {
    append(if (snapshot.granted) '1' else '0')
    append(if (snapshot.limited) '1' else '0')
    if (snapshot.permissionStates.isNotEmpty()) {
        append('|')
        append(snapshot.permissionStates.joinToString(",") { state -> if (state) "1" else "0" })
    }
}

/** 解码权限快照字符串；空值或格式非法返回 null，供权限回调安全回退。 */
internal fun decodePermissionSnapshot(raw: String?): PermissionSnapshot? {
    val value = raw ?: return null
    val parts = value.split('|', limit = 2)
    val flags = parts[0]
    if (flags.length != 2 || flags.any { it != '0' && it != '1' }) return null
    val states = if (parts.size == 2 && parts[1].isNotEmpty()) {
        val tokens = parts[1].split(',')
        if (tokens.any { it != "0" && it != "1" }) return null
        tokens.map { token -> token == "1" }
    } else {
        emptyList()
    }
    return PermissionSnapshot(
        granted = flags[0] == '1',
        limited = flags[1] == '1',
        permissionStates = states,
    )
}

private fun readPermissionSnapshot(context: Context): PermissionSnapshot {
    val states = MediaPermissions.requiredPermissions().map { permission ->
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }
    return PermissionSnapshot(
        granted = MediaPermissions.hasPermission(context),
        limited = MediaPermissions.hasLimitedAccess(context),
        permissionStates = states,
    )
}

internal enum class PermissionRequestOutcome {
    RESCAN,
    NO_CHANGE,
    DENIED,
    PERMANENTLY_DENIED,
}

/**
 * 权限申请结果判定：拒绝时按永久拒绝标记区分；授权状态下只要当前或此前处于受限访问就一律重扫
 * （Android 14 部分授权再次选择更多视频时布尔快照可能完全不变），否则仅快照实际变化才重扫，
 * 真正无权限变化且非受限访问返回 NO_CHANGE 供页面提示可选择更多视频或去设置。
 */
internal fun permissionRequestOutcome(
    previousGranted: Boolean,
    previousLimited: Boolean,
    previousPermissionStates: List<Boolean>,
    currentGranted: Boolean,
    currentLimited: Boolean,
    currentPermissionStates: List<Boolean>,
    permanentlyDenied: Boolean,
): PermissionRequestOutcome = when {
    !currentGranted -> if (permanentlyDenied) {
        PermissionRequestOutcome.PERMANENTLY_DENIED
    } else {
        PermissionRequestOutcome.DENIED
    }
    currentLimited ||
        previousLimited ||
        currentGranted != previousGranted ||
        currentLimited != previousLimited ||
        currentPermissionStates != previousPermissionStates -> PermissionRequestOutcome.RESCAN
    else -> PermissionRequestOutcome.NO_CHANGE
}

private data class SelectedFolderEntry(
    val path: String,
    val name: String,
    val relativePath: String,
)

@Composable
private fun importErrorMessageText(error: ImportError): String = when (error) {
    is ImportError.ScanFailed -> stringResource(R.string.import_error_scan_failed_format)
    is ImportError.ImportFailed -> stringResource(R.string.import_error_import_failed_format)
}

@Composable
private fun ImportContentPreview(
    uiState: ImportUiState,
    fontScale: Float = 1f,
) {
    OneFrameTheme(themeId = AppThemeId.ZINC_LIGHT, fontScale = fontScale) {
        ImportContent(
            uiState = uiState,
            limitedAccess = false,
            searchExpanded = false,
            searchAutoFocus = false,
            snackbarHost = {},
            onSearchAutoFocusHandled = {},
            onBack = {},
            onNavigateUp = {},
            onRefresh = {},
            onCancelScan = {},
            onOpenSettings = {},
            onRequestMoreAccess = {},
            onOpenSearch = {},
            onCloseSearch = {},
            onSearchQueryChange = {},
            onClearSearch = {},
            onSubmitSearch = {},
            onEnterDirectory = {},
            onToggleSelection = {},
            onImportClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ImportScreenPermissionPreview() {
    OneFrameTheme(themeId = AppThemeId.ZINC_LIGHT) {
        PermissionContent(
            permanentlyDenied = false,
            deniedOnce = false,
            snackbarHost = {},
            onBack = {},
            onRequestPermission = {},
            onOpenSettings = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ImportScreenLoadingPreview() {
    ImportContentPreview(ImportUiState(isLoading = true))
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ImportScreenErrorPreview() {
    ImportContentPreview(
        ImportUiState(
            root = null,
            errorMessage = ImportError.ScanFailed(detail = null),
        ),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun ImportScreenEmptyPreview() {
    ImportContentPreview(
        ImportUiState(
            root = ImportFolderTreeNode(
                path = "",
                name = "内部存储",
                directMedia = emptyList(),
                children = emptyList(),
                recursiveMediaCount = 0,
            ),
        ),
    )
}
