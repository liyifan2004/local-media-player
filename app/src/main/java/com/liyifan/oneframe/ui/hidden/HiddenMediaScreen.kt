/*
[INPUT]: 依赖 Compose Material3（Scaffold、MaterialTheme、Text）、foundation LazyColumn/布局、ui.focus.focusRestorer、lifecycle-runtime-compose（collectAsStateWithLifecycle、viewModel）、ui.platform.LocalContext、ui.res.stringResource、R.string.hidden_* 与 home_cancel 资源；依赖同包 HiddenMediaViewModel/HiddenMediaUiState/HiddenMediaMessage；依赖 ui.settings.LocalMediaRepository、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppCardContainer、AppTopBar、AppTextButton、DelayedLoadingIndicator、EmptyState、MediaThumbnail、rememberInitialScreenFocusRequester、initialFocusGroup、AppPrimaryButton、AppSnackbarHost、shouldStartInitialScreenFocus）、ui.theme、ui.formatDuration、domain（MediaType、ScreenLayoutPolicy）
[OUTPUT]: 导出 HiddenMediaRoute、HiddenMediaScreen 与 internal shouldStackHiddenRowActions 纯规则
[POS]: ui/hidden 的唯一页面。错误态与空态全屏容器可滚动，底部/IME 安全区由 Scaffold safeDrawing 内边距单次提供（不叠加 imePadding）。HiddenMediaRoute 用 HiddenMediaViewModel 持有加载/取消隐藏/全部恢复与错误处理，消息先消费再展示；HiddenMediaScreen 按加载/错误/空态/列表渲染，错误态提供重试，取消隐藏按钮在操作中禁用，窄宽（低于约 308dp）或字体倍率 ≥1.3 时操作移至正文下方并保留缩略图（紧凑标志由页面容器经 shouldStackHiddenRowActions 计算传入，行内不再 BoxWithConstraints），行采用无卡片平铺行（AppList 112×63 缩略图与行内边距，与搜索/历史/收藏一致），宽屏列表按 ScreenLayoutPolicy.contentMaxWidthDp 限宽居中，全部恢复确认弹窗可见性经 rememberSaveable 保留且标题带 heading 语义、关闭归还顶栏入口焦点，消息以 collectLatest 替换当前 Snackbar；页面以 paneTitle 标注、列表挂 focusRestorer 与 contentType，并通过 contentPadding 叠加 Scaffold 内边距与起止横向安全区使内容可滚到系统栏后；由 AppNavHost 的 hidden 路由挂载，从设置页「隐藏的媒体」入口进入；空态提供返回设置操作（由设置页入口进入，回调实际返回设置页，文案与导航一致）；TV/键盘输入下首次进入空态聚焦返回操作、列表聚焦首个取消隐藏按钮，首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式、同一 key 只请求一次，以 onFocusChanged 实际焦点状态判定成功，LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式，返回页面保留焦点记忆且页面无焦点时回落请求初始焦点；数量文案使用复数资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.hidden

import androidx.compose.ui.focus.FocusRequester

import androidx.compose.runtime.withFrameNanos

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppCardContainer
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.settings.LocalMediaRepository
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.components.shouldStartInitialScreenFocus
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.liyifan.oneframe.ui.theme.AppList

@Composable
fun HiddenMediaRoute(onBack: () -> Unit) {
    val repository = LocalMediaRepository.current
    val viewModel: HiddenMediaViewModel = viewModel(
        factory = HiddenMediaViewModel.factory(repository),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showUnhideAllConfirm by rememberSaveable { mutableStateOf(false) }
    val unhideAllTriggerRequester = remember { FocusRequester() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collectLatest { message ->
            val quantity = message.quantity
            val text = when {
                quantity != null -> context.resources.getQuantityString(
                    message.resId,
                    quantity,
                    *message.args.toTypedArray(),
                )
                message.args.isEmpty() -> context.getString(message.resId)
                else -> context.getString(message.resId, *message.args.toTypedArray())
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(text)
        }
    }

    val errorMessage = when (uiState.error) {
        HiddenMediaError.LOAD_FAILED -> stringResource(R.string.hidden_load_failed)
        null -> null
    }
    HiddenMediaScreen(
        items = uiState.items,
        isLoading = uiState.isLoading,
        errorMessage = errorMessage,
        operationBusy = uiState.operationBusy,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRetry = viewModel::retryLoad,
        onUnhide = viewModel::unhide,
        onUnhideAll = {
            if (uiState.items.isNotEmpty() && !uiState.operationBusy) {
                showUnhideAllConfirm = true
            }
        },
        unhideAllFocusRequester = unhideAllTriggerRequester,
    )
    if (showUnhideAllConfirm) {
        val ids = uiState.items.map { it.id }
        AppAlertDialog(
            onDismissRequest = { showUnhideAllConfirm = false },
            initialFocus = AlertDialogInitialFocus.DISMISS,
            returnFocusRequester = unhideAllTriggerRequester,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.hidden_unhide_all_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = {
                Text(
                    text = pluralStringResource(
                        R.plurals.hidden_unhide_all_confirm_message,
                        ids.size,
                        ids.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                AppTextButton(
                    onClick = {
                        showUnhideAllConfirm = false
                        viewModel.unhideAll()
                    },
                    modifier = Modifier.heightIn(min = Spacing.s48),
                ) {
                    Text(
                        text = stringResource(R.string.hidden_unhide_all_confirm),
                        style = MaterialTheme.typography.labelLarge,
                        color = appColors.accent,
                    )
                }
            },
            dismissButton = {
                AppTextButton(
                    onClick = { showUnhideAllConfirm = false },
                    modifier = Modifier.heightIn(min = Spacing.s48),
                ) {
                    Text(
                        text = stringResource(R.string.home_cancel),
                        style = MaterialTheme.typography.labelLarge,
                        color = appColors.textSecondary,
                    )
                }
            },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun HiddenMediaScreen(
    items: List<MediaItemEntity>,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onUnhide: (MediaItemEntity) -> Unit,
    onUnhideAll: () -> Unit = {},
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    operationBusy: Boolean = false,
    unhideAllFocusRequester: FocusRequester? = null,
) {
    val initialFocusKey = when {
        isLoading -> "loading"
        errorMessage != null -> "error"
        items.isEmpty() -> "empty"
        else -> "list"
    }
    var rootHasFocus by remember { mutableStateOf(false) }
    val initialFocusRequester = rememberFirstEntryFocusRequester(
        isReady = !isLoading,
        key = initialFocusKey,
        hasFocus = { rootHasFocus },
    )
    val currentRootHasFocus by rememberUpdatedState(rootHasFocus)
    val currentInitialFocusRequester by rememberUpdatedState(initialFocusRequester)
    val currentIsLoading by rememberUpdatedState(isLoading)
    val resumeFocusScope = rememberCoroutineScope()
    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    val currentTelevisionOrKeyboardInput by rememberUpdatedState(televisionOrKeyboardInput)
    LifecycleResumeEffect(initialFocusKey) {
        if (currentTelevisionOrKeyboardInput && !currentIsLoading && !currentRootHasFocus) {
            resumeFocusScope.launch {
                withFrameNanos { }
                if (!currentRootHasFocus) {
                    runCatching { currentInitialFocusRequester.requestFocus() }
                }
            }
        }
        onPauseOrDispose { }
    }
    val pageTitle = stringResource(R.string.hidden_title)
    Scaffold(
        modifier = Modifier
            .semantics { paneTitle = pageTitle }
            .onFocusChanged { rootHasFocus = it.hasFocus },
        containerColor = appColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            AppTopBar(
                title = pageTitle,
                onBack = onBack,

                actions = {
                    if (items.isNotEmpty()) {
                        AppTextButton(
                            onClick = onUnhideAll,
                            enabled = !operationBusy,
                            modifier = Modifier
                                .heightIn(min = Spacing.s48)
                                .then(
                                    if (unhideAllFocusRequester != null) {
                                        Modifier.focusRequester(unhideAllFocusRequester)
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            Text(
                                text = stringResource(R.string.hidden_unhide_all),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (operationBusy) appColors.textTertiary else appColors.accent,
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
    ) { padding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    DelayedLoadingIndicator()
                }
            }

            errorMessage != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = AppSpacing.screenHorizontal)
                        .padding(bottom = AppSpacing.screenBottom),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = AppIcons.ErrorOutline,
                        title = stringResource(R.string.hidden_load_failed_title),
                        description = errorMessage.orEmpty(),
                        iconTint = appColors.error,
                        iconContainer = MaterialTheme.colorScheme.errorContainer,
                        action = {
                            AppPrimaryButton(
                                text = stringResource(R.string.hidden_retry),
                                onClick = onRetry,
                                modifier = Modifier.focusRequester(initialFocusRequester),
                            )
                        },
                    )
                }
            }

            items.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = AppSpacing.screenHorizontal)
                        .padding(bottom = AppSpacing.screenBottom),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = AppIcons.VisibilityOff,
                        title = stringResource(R.string.hidden_empty_title),
                        description = stringResource(R.string.hidden_empty_description),
                        action = {
                            AppSecondaryButton(
                                text = stringResource(R.string.hidden_back_to_settings),
                                onClick = onBack,
                                modifier = Modifier.focusRequester(initialFocusRequester),
                            )
                        },
                    )
                }
            }

            else -> {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val maxContentWidth = ScreenLayoutPolicy.contentMaxWidthDp(maxWidth.value)
                    val layoutDirection = LocalLayoutDirection.current
                    val contentWidthDp = if (maxContentWidth != null) {
                        minOf(maxWidth.value, maxContentWidth.toFloat())
                    } else {
                        maxWidth.value
                    }
                    val availableRowWidthDp = (
                        contentWidthDp -
                            padding.calculateStartPadding(layoutDirection).value -
                            padding.calculateEndPadding(layoutDirection).value -
                            AppSpacing.screenHorizontal.value * 2f
                        ).coerceAtLeast(0f)
                    val stackActions = shouldStackHiddenRowActions(
                        availableWidthDp = availableRowWidthDp,
                        fontScale = LocalDensity.current.fontScale,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .then(
                                if (maxContentWidth != null) {
                                    Modifier.widthIn(max = maxContentWidth.dp)
                                } else {
                                    Modifier.fillMaxSize()
                                },
                            ),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .focusRestorer()
                                .then(
                                    if (initialFocusKey == "list") {
                                        Modifier.initialFocusGroup(initialFocusRequester)
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentPadding = PaddingValues(
                                start = padding.calculateStartPadding(layoutDirection) +
                                    AppSpacing.screenHorizontal,
                                end = padding.calculateEndPadding(layoutDirection) +
                                    AppSpacing.screenHorizontal,
                                top = AppSpacing.screenTop + padding.calculateTopPadding(),
                                bottom = AppSpacing.screenBottom + padding.calculateBottomPadding(),
                            ),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                        ) {
                            items(
                                items = items,
                                key = { it.id },
                                contentType = { "hidden-row" },
                            ) { item ->
                                HiddenMediaRow(
                                    item = item,
                                    enabled = !operationBusy,
                                    onUnhide = { onUnhide(item) },
                                    stackActions = stackActions,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


/** 状态 key 变化时重新请求焦点；仅请求成功才记录 key，失败经 moveFocus(Next) 兜底，返回页面保留焦点记忆。 */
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
        lastRequestedKey = targetKey
        withFrameNanos { }
        runCatching { requester.requestFocus() }
        withFrameNanos { }
        var focused = hasFocus()
        if (!focused) {
            withFrameNanos { }
            runCatching { requester.requestFocus() }
            withFrameNanos { }
            focused = hasFocus()
        }
        if (!focused) {
            focused = runCatching { focusManager.moveFocus(FocusDirection.Next) }.getOrDefault(false)
        }
    }
    return requester
}

@Composable
private fun HiddenMediaRow(
    item: MediaItemEntity,
    enabled: Boolean,
    onUnhide: () -> Unit,
    stackActions: Boolean,
) {
    val unhideDescription = stringResource(R.string.hidden_unhide_content_description, item.title)
    Box(modifier = Modifier.fillMaxWidth()) {
        if (stackActions) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = AppList.rowPaddingHorizontal,
                        vertical = AppList.rowPaddingVertical,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HiddenMediaRowInfo(item = item)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = AppList.rowPaddingHorizontal,
                            end = AppList.rowPaddingHorizontal,
                            bottom = Spacing.s8,
                        ),
                    horizontalArrangement = Arrangement.End,
                ) {
                    HiddenMediaUnhideButton(
                        enabled = enabled,
                        description = unhideDescription,
                        onUnhide = onUnhide,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(
                    horizontal = AppList.rowPaddingHorizontal,
                    vertical = AppList.rowPaddingVertical,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HiddenMediaRowInfo(item = item)
                Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
                HiddenMediaUnhideButton(
                    enabled = enabled,
                    description = unhideDescription,
                    onUnhide = onUnhide,
                )
            }
        }
    }
}

@Composable
private fun RowScope.HiddenMediaRowInfo(item: MediaItemEntity) {
    MediaThumbnail(
        uri = item.uri,
        mediaType = item.mediaType,
        modifier = Modifier
            .width(AppList.mediaThumbWidth)
            .height(AppList.mediaThumbHeight),
        shape = MaterialTheme.shapes.small,
        showBorder = false,
    )
    Spacer(Modifier.width(AppSpacing.inlineGap))
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = if (item.durationMs > 0L) {
                formatDuration(item.durationMs)
            } else {
                item.relativePath
            },
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = appColors.textTertiary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HiddenMediaUnhideButton(
    enabled: Boolean,
    description: String,
    onUnhide: () -> Unit,
) {
    AppTextButton(
        onClick = onUnhide,
        enabled = enabled,
        modifier = Modifier
            .heightIn(min = Spacing.s48)
            .semantics { contentDescription = description },
    ) {
        Text(
            text = stringResource(R.string.hidden_unhide),
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) appColors.accent else appColors.textTertiary,
        )
    }
}

/** 行宽低于约 308dp 或大字号时把取消隐藏按钮移至正文下方；由页面容器计算一次，避免每行子组合。 */
internal fun shouldStackHiddenRowActions(availableWidthDp: Float, fontScale: Float): Boolean =
    availableWidthDp < CompactRowWidthThreshold.value || fontScale >= LargeFontScaleThreshold

private val CompactRowWidthThreshold: Dp = Spacing.s176 + Spacing.s128 + Spacing.s4
private const val LargeFontScaleThreshold = 1.3f

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun HiddenMediaScreenEmptyPreview() {
    OneFrameTheme(themeId = AppThemeId.ZINC_LIGHT) {
        HiddenMediaScreen(
            items = emptyList(),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onUnhide = {},
        )
    }
}
