/*
[INPUT]: 依赖 Compose foundation（布局、clickable、MutableInteractionSource、verticalScroll、imePadding、键盘选项/动作）、Material3（BottomSheetDefaults、ModalBottomSheet、rememberModalBottomSheetState、SnackbarHostState、Icon、Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppOutlinedTextField、AppFocusIconButton、AppTextButton、AppPrimaryButton、appSheetWindowInsets、AppStatusMessage、AppSnackbarHost、requestFocusBestEffort、moveFocusOrClear）、图标（AppIcons.Edit/Star/StarBorder/DeleteOutline）、runtime（含 withFrameNanos、DisposableEffect、SideEffect）、focus（FocusManager、FocusRequester）、draw.clip、semantics、ui.platform.LocalContext/LocalResources、ui.res.stringResource 与 R.string.home_network_* 资源；依赖 domain（NetworkMediaPolicy、NetworkUrlError、MediaType）、ui.theme（appColors、AppSpacing、Spacing、rememberAppFocusIndicationForShape）、同包 NetworkMediaHistoryPolicy/SharedPreferencesNetworkMediaHistoryStore/persistNetworkMediaHistorySuspending 与 kotlinx.coroutines（Dispatchers.IO、withContext、Mutex、withLock、launch、CoroutineStart、Job、ensureActive）
[OUTPUT]: 导出 internal 可组合 NetworkMediaDialog（onPlay 回传完整 NetworkMediaEntry，撤销删除基于当前列表按原索引插回；主链接失焦错误经 polite liveRegion 播报；编辑弹窗 IME 完成键保存并收起键盘；主表单与历史行播放带 submitting 防重与弹层关闭取消）、internal networkUrlErrorMessage、internal networkUrlErrorMessageRes 与 internal shouldAutoFocusNetworkMediaInput
[POS]: ui/home 的网络媒体入口底部弹层。以 visible + rendered 宿主模式在显式关闭时先 sheetState.hide() 再移出组合，主表单与历史列表使用 ModalBottomSheet（IME 避让 + 正文整体滚动，历史列表用外层 Column 滚动而不嵌套限高），拖拽条取 appColors.controlBorder，主标题/历史标题/编辑与清空确认标题带 heading 语义；标题回退经字符串资源本地化；主输入框与编辑弹窗输入框统一走 AppOutlinedTextField，校验与服务端错误统一经 errorMessage 错误槽展示与关联语义，存在错误时输入框声明 polite liveRegion 播报失焦校验失败原因；主表单与编辑弹窗链接校验错误均延迟到输入框失焦或提交/保存尝试后才展示，输入过程清除且暂不报错，保存按钮始终按实时校验禁用；编辑弹窗链接输入框 IME 完成键绑定保存（合法校验后经 persistNetworkMediaHistorySuspending 在挂起协程写盘，成功关闭并收起键盘，写盘失败回滚条目、以内联错误提示并回焦链接输入框，校验失败标记展示错误并聚焦回链接输入框）；historyStore 经 SharedPreferencesNetworkMediaHistoryStore 的懒获取 SharedPreferences 句柄在组合期不解析磁盘 XML，历史加载与所有写盘均在 IO 线程执行，写盘操作经 rememberCoroutineScope 启动并由 Mutex 串行化，挂起结果回到主线程后检查写盘结果、失败时回滚 entries 并经 Snackbar（编辑弹窗为内联错误、主表单播放为 Toast）提示，不静默吞掉；操作按钮 FlowRow 仅以 spacedBy 控制间距并随行对齐，不叠加额外 Spacer 与起始内边距；历史行编辑/收藏/删除三个 48dp 图标操作按钮使用 AppSpacing.controlGap 8dp 间距；LocalFocusManager.current 均在 ModalBottomSheet 内容 lambda 与编辑 AppAlertDialog 内容 lambda 内读取并经 DialogFocusManagerHolder 透传异步回焦，使 clearFocus/moveFocus 操作弹层窗口焦点树；聚焦统一经 requestFocusBestEffort + moveFocusOrClear 判定与兜底；清除最近确认弹窗与编辑目标经 rememberSaveable 保存 URL 并随旋转恢复，仅在弹窗首次打开时决定聚焦（TV/键盘输入始终聚焦主输入框，触屏仅首次打开且当时确无历史才聚焦；删除条目不会重复抢焦点）；编辑弹窗打开聚焦首个输入框、保存失败回焦链接输入框，内容可滚动并 imePadding 避让键盘；主表单与历史行播放共用 submitting 状态（防双击重复派发，Play 按钮 loading 禁用并显示进行中），提交协程以 LAZY Job 持有并在弹层 dismissed、visible 变 false 或组合销毁时取消，写盘完成与 onPlay 前经 ensureActive 校验确保关闭后不再跳转且保留写盘失败回滚与 Toast/内联错误提示；历史播放行经共享 MutableInteractionSource + rememberAppFocusIndicationForShape(shapes.medium) 绘制焦点环并带 Role.Button 与播放 onClickLabel 及 48dp 热区，编辑/收藏/删除按钮可访问名称带当前条目标题，支持编辑链接/标题、收藏、带撤销 Snackbar 的删除（按原索引插回当前列表，已存在忽略）与使用 appColors.error 危险色的清空最近确认；收藏行删除入口文案为「删除收藏」并保留原行为；主输入框再次播放已保存 URL 时复用原标题与媒体类型（仅新条目推导）；列表显示 10/20 条上限说明，收藏或保存达到上限时内联/Toast 提示；清空确认与编辑弹窗经 AppAlertDialog；弹层底部叠加 SnackbarHost 展示删除撤销与写盘失败提示；AppTextButton 内文案继承共享 labelLarge 样式不显式覆盖字号字重。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.NetworkMediaPolicy
import com.liyifan.oneframe.domain.NetworkUrlError
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppOutlinedTextField
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.appSheetWindowInsets
import com.liyifan.oneframe.ui.components.moveFocusOrClear
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.requestFocusBestEffort
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppSize
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.AppThreshold
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** 仅在弹窗首次打开时判定是否自动聚焦主输入框：TV/键盘始终聚焦，触屏仅首次打开且确无历史时聚焦。 */
internal fun shouldAutoFocusNetworkMediaInput(
    televisionOrKeyboardInput: Boolean,
    entriesEmptyAtOpen: Boolean,
): Boolean = televisionOrKeyboardInput || entriesEmptyAtOpen

/** 行宽低于阈值或大字号时把网络媒体行的编辑/收藏/删除按钮移至信息下方。 */
internal fun shouldStackNetworkMediaRowActions(availableWidthDp: Float, fontScale: Float): Boolean = availableWidthDp < CompactNetworkRowWidthThreshold.value || fontScale >= LargeFontScaleThreshold

private val CompactNetworkRowWidthThreshold: Dp = AppThreshold.CompactRowWidth
private const val LargeFontScaleThreshold = 1.3f

@Composable
internal fun networkUrlErrorMessage(error: NetworkUrlError): String = stringResource(networkUrlErrorMessageRes(error))

@StringRes
internal fun networkUrlErrorMessageRes(error: NetworkUrlError): Int = when (error) {
    NetworkUrlError.EMPTY -> R.string.home_network_error_empty
    NetworkUrlError.TOO_LONG -> R.string.home_network_error_too_long
    NetworkUrlError.INVALID_FORMAT -> R.string.home_network_error_invalid_format
    NetworkUrlError.INSECURE_SCHEME -> R.string.home_network_error_insecure_scheme
    NetworkUrlError.UNSUPPORTED_SCHEME -> R.string.home_network_error_unsupported_scheme
    NetworkUrlError.MISSING_HOST -> R.string.home_network_error_missing_host
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun NetworkMediaDialog(
    onPlay: (NetworkMediaEntry) -> Unit,
    onDismiss: () -> Unit,
    visible: Boolean = true,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rendered by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var playJob by remember { mutableStateOf<Job?>(null) }
    DisposableEffect(Unit) {
        onDispose { playJob?.cancel() }
    }
    LaunchedEffect(visible) {
        if (visible) {
            rendered = true
        } else {
            playJob?.cancel()
            playJob = null
            submitting = false
            if (rendered) {
                runCatching { sheetState.hide() }
                rendered = false
            }
        }
    }
    var url by rememberSaveable { mutableStateOf("") }
    var showUrlError by rememberSaveable { mutableStateOf(false) }
    var urlTouched by remember { mutableStateOf(false) }
    val validation = NetworkMediaPolicy.validateNetworkUrl(url)
    val errorMessage = if (showUrlError) validation?.let { networkUrlErrorMessage(it) } else null
    val focusRequester = remember { FocusRequester() }
    val focusScope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current
    val networkFallbackTitle = stringResource(R.string.media_fallback_network)
    val historyStore = remember(context) {
        SharedPreferencesNetworkMediaHistoryStore(context.applicationContext)
    }
    var entries by remember(historyStore, networkFallbackTitle) {
        mutableStateOf(emptyList<NetworkMediaEntry>())
    }
    var entriesLoaded by remember(historyStore, networkFallbackTitle) { mutableStateOf(false) }
    var limitNotice by rememberSaveable { mutableStateOf<String?>(null) }
    var showClearRecentConfirm by rememberSaveable { mutableStateOf(false) }
    var editingEntryUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var editingTriggerRequester by remember { mutableStateOf<FocusRequester?>(null) }
    val clearRecentTriggerRequester = remember { FocusRequester() }
    val editingEntry = editingEntryUrl?.let { url ->
        entries.firstOrNull { entry -> NetworkMediaHistoryPolicy.urlKey(entry.url) == NetworkMediaHistoryPolicy.urlKey(url) }
    }
    val favoriteLimitNotice = stringResource(R.string.home_network_favorite_limit_reached)
    val notSavedNotice = stringResource(R.string.home_network_not_saved_limit)
    val saveFailedNotice = stringResource(R.string.home_network_save_failed)
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val historyPersistMutex = remember { Mutex() }
    val showSaveFailedNotice: () -> Unit = {
        snackbarScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(saveFailedNotice)
        }
    }
    val persistHistory: suspend (List<NetworkMediaEntry>, Boolean) -> NetworkMediaHistoryPersistResult = { updated, notifyFailure ->
        val result = persistNetworkMediaHistorySuspending(entries, updated) { candidate ->
            historyStore.save(candidate)
        }
        entries = result.entries
        if (!result.saved) {
            if (notifyFailure) {
                showSaveFailedNotice()
            }
        }
        result
    }
    val removedNoticeFormat = stringResource(R.string.home_network_entry_removed_format)
    val undoLabel = stringResource(R.string.home_network_undo)
    val removeEntry: (NetworkMediaEntry) -> Unit = { entry ->
        snackbarScope.launch {
            val snapshot = historyPersistMutex.withLock {
                val removal = NetworkMediaHistoryPolicy.removalSnapshot(entries, entry.url)
                if (removal == null) {
                    null
                } else {
                    val removedEntries = NetworkMediaHistoryPolicy.removeEntry(entries, entry.url)
                    if (persistHistory(removedEntries, true).saved) {
                        limitNotice = null
                        removal
                    } else {
                        null
                    }
                }
            }
            if (snapshot != null) {
                val displayName = entry.title.ifBlank {
                    NetworkMediaPolicy.titleFromUrl(entry.url, networkFallbackTitle)
                }
                val message = removedNoticeFormat.format(displayName)
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    historyPersistMutex.withLock {
                        persistHistory(
                            NetworkMediaHistoryPolicy.restoreRemoval(snapshot, entries),
                            true,
                        )
                    }
                }
            }
        }
    }
    val playUrl: (String, String?, MediaType?) -> Unit = { targetUrl, existingTitle, existingType ->
        val checked = NetworkMediaPolicy.validateNetworkUrl(targetUrl)
        if (checked == null && !submitting) {
            submitting = true
            val normalized = targetUrl.trim()
            val now = System.currentTimeMillis()
            val entry = NetworkMediaEntry(
                url = normalized,
                title = existingTitle?.takeIf { it.isNotBlank() }
                    ?: NetworkMediaPolicy.titleFromUrl(normalized, networkFallbackTitle),
                mediaType = existingType ?: NetworkMediaPolicy.mediaTypeFromUrl(normalized),
                lastUsedAt = now,
            )
            val normalizedKey = NetworkMediaHistoryPolicy.urlKey(normalized)
            val job = snackbarScope.launch(start = CoroutineStart.LAZY) {
                try {
                    var savedInList = false
                    val persistResult = historyPersistMutex.withLock {
                        val updatedEntries = NetworkMediaHistoryPolicy.updateRecent(
                            entries,
                            entry,
                            fallbackTitle = networkFallbackTitle,
                        )
                        savedInList = updatedEntries.any { item ->
                            NetworkMediaHistoryPolicy.urlKey(item.url) == normalizedKey
                        }
                        persistHistory(updatedEntries, false)
                    }
                    ensureActive()
                    if (!persistResult.saved) {
                        Toast.makeText(context, saveFailedNotice, Toast.LENGTH_LONG).show()
                    } else if (!savedInList) {
                        Toast.makeText(context, notSavedNotice, Toast.LENGTH_LONG).show()
                    }
                    ensureActive()
                    onPlay(entry)
                    onDismiss()
                } finally {
                    if (playJob === coroutineContext[Job]) {
                        playJob = null
                        submitting = false
                    }
                }
            }
            playJob = job
            job.start()
        }
    }
    val hasRecent = entries.any { !it.isFavorite }

    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    val entriesEmptyAtOpen = remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(rendered) {
        if (!rendered) {
            entriesEmptyAtOpen.value = null
            entries = emptyList()
            entriesLoaded = false
            url = ""
            showUrlError = false
            urlTouched = false
            limitNotice = null
            showClearRecentConfirm = false
            editingEntryUrl = null
            editingTriggerRequester = null
            submitting = false
            playJob?.cancel()
            playJob = null
            snackbarHostState.currentSnackbarData?.dismiss()
            return@LaunchedEffect
        }
        showUrlError = false
        urlTouched = false
        val loaded = withContext(Dispatchers.IO) {
            NetworkMediaHistoryPolicy.sortEntries(
                historyStore.load(),
                fallbackTitle = networkFallbackTitle,
            )
        }
        entries = loaded
        if (entriesEmptyAtOpen.value == null) {
            entriesEmptyAtOpen.value = loaded.isEmpty()
        }
        entriesLoaded = true
    }

    if (!rendered) return

    ModalBottomSheet(
        onDismissRequest = {
            playJob?.cancel()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = appColors.surface,
        shape = MaterialTheme.shapes.extraLarge,
        dragHandle = { BottomSheetDefaults.DragHandle(color = appColors.controlBorder) },
        contentWindowInsets = { appSheetWindowInsets() },
    ) {
        val focusManager = LocalFocusManager.current
        val requestFocusOrFallback: (FocusRequester) -> Unit = { requester ->
            focusScope.launch {
                if (!requester.requestFocusBestEffort()) {
                    focusManager.moveFocusOrClear()
                }
            }
        }
        val submit = {
            if (entriesLoaded && !submitting) {
                val checked = NetworkMediaPolicy.validateNetworkUrl(url)
                if (checked == null) {
                    showUrlError = false
                    val normalized = url.trim()
                    val saved = NetworkMediaHistoryPolicy.savedMetadataFor(entries, normalized)
                    playUrl(normalized, saved?.title, saved?.mediaType)
                } else {
                    showUrlError = true
                    requestFocusOrFallback(focusRequester)
                }
            }
        }
        LaunchedEffect(entriesLoaded) {
            if (!entriesLoaded) return@LaunchedEffect
            val initialEmpty = entriesEmptyAtOpen.value ?: return@LaunchedEffect
            if (!shouldAutoFocusNetworkMediaInput(televisionOrKeyboardInput, initialEmpty)) {
                return@LaunchedEffect
            }
            withFrameNanos { }
            if (!focusRequester.requestFocusBestEffort()) {
                focusManager.moveFocusOrClear()
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpacing.sheetHorizontal)
                    .padding(bottom = AppSpacing.sheetBottom),
            ) {
                Text(
                    text = stringResource(R.string.home_network_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = appColors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(AppSpacing.sheetTitleGap))
                AppOutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        showUrlError = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (errorMessage != null) {
                                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                            } else {
                                Modifier
                            },
                        )
                        .onFocusChanged { state ->
                            if (state.isFocused) {
                                urlTouched = true
                            } else if (urlTouched) {
                                showUrlError = true
                            }
                        }
                        .focusRequester(focusRequester),
                    singleLine = true,
                    isError = errorMessage != null,
                    errorMessage = errorMessage,
                    label = stringResource(R.string.home_network_url_accessibility),
                    placeholder = stringResource(R.string.home_network_dialog_placeholder),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (NetworkMediaPolicy.validateNetworkUrl(url) == null) {
                                if (entriesLoaded && !submitting) {
                                    submit()
                                    focusManager.clearFocus()
                                }
                            } else {
                                showUrlError = true
                                requestFocusOrFallback(focusRequester)
                            }
                        },
                    ),
                )
                Spacer(Modifier.height(Spacing.s8))
                Text(
                    text = stringResource(R.string.home_network_dialog_helper),
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
                Spacer(Modifier.height(Spacing.s12))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s8, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s8),
                ) {
                    AppTextButton(
                        onClick = {
                            playJob?.cancel()
                            onDismiss()
                        },
                        modifier = Modifier.heightIn(min = AppSize.TouchTarget),
                    ) {
                        Text(
                            text = stringResource(R.string.home_cancel),
                            color = appColors.textSecondary,
                        )
                    }
                    AppPrimaryButton(
                        text = stringResource(R.string.home_play_action),
                        onClick = submit,
                        enabled = entriesLoaded && !submitting,
                        loading = submitting,
                    )
                }
                Spacer(Modifier.height(Spacing.s12))
                when {
                    !entriesLoaded -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = AppSize.LoadingStateMinHeight),
                            contentAlignment = Alignment.Center,
                        ) {
                            DelayedLoadingIndicator()
                        }
                    }
                    entries.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.home_network_empty_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.textTertiary,
                        )
                    }
                    else -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.home_network_history_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = appColors.textPrimary,
                                modifier = Modifier.semantics { heading() },
                            )
                            if (hasRecent) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    AppTextButton(
                                        onClick = { showClearRecentConfirm = true },
                                        modifier = Modifier
                                            .heightIn(min = AppSize.TouchTarget)
                                            .focusRequester(clearRecentTriggerRequester),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.home_network_clear_recent),
                                            color = appColors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.home_network_history_limit_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.textTertiary,
                            modifier = Modifier.padding(bottom = Spacing.s4),
                        )
                        if (limitNotice != null) {
                            AppStatusMessage(
                                text = limitNotice.orEmpty(),
                                severity = AppMessageSeverity.WARNING,
                                modifier = Modifier.padding(bottom = Spacing.s4),
                            )
                        }
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val stackActions = shouldStackNetworkMediaRowActions(
                                availableWidthDp = maxWidth.value,
                                fontScale = LocalDensity.current.fontScale,
                            )
                            Column(modifier = Modifier.fillMaxWidth()) {
                                entries.forEach { entry ->
                                    NetworkMediaHistoryRow(
                                        entry = entry,
                                        stackActions = stackActions,
                                        playEnabled = !submitting,
                                        onPlay = { playUrl(entry.url, entry.title, entry.mediaType) },
                                        onToggleFavorite = {
                                            snackbarScope.launch {
                                                historyPersistMutex.withLock {
                                                    val entryKey = NetworkMediaHistoryPolicy.urlKey(entry.url)
                                                    val wasFavorite = entries.firstOrNull {
                                                        NetworkMediaHistoryPolicy.urlKey(it.url) == entryKey
                                                    }?.isFavorite == true
                                                    val updated = NetworkMediaHistoryPolicy.toggleFavorite(
                                                        entries,
                                                        entry.url,
                                                        fallbackTitle = networkFallbackTitle,
                                                    )
                                                    if (persistHistory(updated, true).saved) {
                                                        val nowFavorite = updated.any {
                                                            NetworkMediaHistoryPolicy.urlKey(it.url) == entryKey &&
                                                                it.isFavorite
                                                        }
                                                        limitNotice = if (!wasFavorite && !nowFavorite) {
                                                            favoriteLimitNotice
                                                        } else {
                                                            null
                                                        }
                                                    } else {
                                                        limitNotice = null
                                                    }
                                                }
                                            }
                                        },
                                        onEdit = { requester ->
                                            editingTriggerRequester = requester
                                            editingEntryUrl = entry.url
                                        },
                                        onRemove = { removeEntry(entry) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            AppSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = AppSpacing.screenHorizontal, vertical = Spacing.s12),
            )
        }
    }
    if (showClearRecentConfirm) {
        AppAlertDialog(
            onDismissRequest = { showClearRecentConfirm = false },
            initialFocus = AlertDialogInitialFocus.DISMISS,
            returnFocusRequester = clearRecentTriggerRequester,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.home_network_clear_recent_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.home_network_clear_recent_confirm_message),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                AppTextButton(
                    onClick = {
                        showClearRecentConfirm = false
                        snackbarScope.launch {
                            historyPersistMutex.withLock {
                                val cleared = NetworkMediaHistoryPolicy.clearRecentKeepFavorites(entries)
                                if (persistHistory(cleared, true).saved) limitNotice = null
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = AppSize.TouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.home_network_clear_recent),
                        color = appColors.error,
                    )
                }
            },
            dismissButton = {
                AppTextButton(
                    onClick = { showClearRecentConfirm = false },
                    modifier = Modifier.heightIn(min = AppSize.TouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.home_cancel),
                        color = appColors.textSecondary,
                    )
                }
            },
        )
    }
    editingEntry?.let { original ->
        var editUrl by rememberSaveable(original.url) { mutableStateOf(original.url) }
        var editTitle by rememberSaveable(original.url) { mutableStateOf(original.title) }
        var editError by rememberSaveable(original.url) { mutableStateOf<String?>(null) }
        var showEditUrlError by rememberSaveable(original.url) { mutableStateOf(false) }
        var editUrlTouched by remember(original.url) { mutableStateOf(false) }
        val editTitleFocusRequester = remember(original.url) { FocusRequester() }
        val editUrlFocusRequester = remember(original.url) { FocusRequester() }
        val editFocusManagerHolder = remember(original.url) { DialogFocusManagerHolder() }
        val requestFocusOrFallback: (FocusRequester) -> Unit = { requester ->
            val focusManager = editFocusManagerHolder.focusManager
            focusScope.launch {
                if (!requester.requestFocusBestEffort() && focusManager != null) {
                    focusManager.moveFocusOrClear()
                }
            }
        }
        val editUrlValidation = NetworkMediaPolicy.validateNetworkUrl(editUrl)
        val editUrlError = if (showEditUrlError) {
            editUrlValidation?.let { networkUrlErrorMessage(it) }
        } else {
            null
        }
        val canSaveEdit = editUrl.isNotBlank() && editUrlValidation == null
        val editKeyboardController = LocalSoftwareKeyboardController.current
        val submitEdit: () -> Unit = {
            if (!canSaveEdit) {
                showEditUrlError = true
                requestFocusOrFallback(editUrlFocusRequester)
            } else {
                val targetUrl = editUrl
                val targetTitle = editTitle
                snackbarScope.launch {
                    var editInvalid = false
                    var editSaved = false
                    var editFailed = false
                    historyPersistMutex.withLock {
                        val updated = NetworkMediaHistoryPolicy.updateEntry(
                            entries = entries,
                            originalUrl = original.url,
                            newUrl = targetUrl,
                            newTitle = targetTitle,
                            fallbackTitle = networkFallbackTitle,
                        )
                        if (updated == null) {
                            editInvalid = true
                        } else {
                            val result = persistHistory(updated, false)
                            if (result.saved) {
                                editSaved = true
                            } else {
                                editFailed = true
                            }
                        }
                    }
                    if (editingEntryUrl != original.url) return@launch
                    when {
                        editInvalid -> {
                            editError = resources.getString(R.string.home_network_edit_invalid)
                            requestFocusOrFallback(editUrlFocusRequester)
                        }
                        editSaved -> {
                            limitNotice = null
                            editingEntryUrl = null
                            editKeyboardController?.hide()
                        }
                        editFailed -> {
                            editError = saveFailedNotice
                            requestFocusOrFallback(editUrlFocusRequester)
                        }
                    }
                }
            }
        }
        AppAlertDialog(
            onDismissRequest = { editingEntryUrl = null },
            initialFocus = AlertDialogInitialFocus.NONE,
            returnFocusRequester = editingTriggerRequester,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.home_network_edit_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            },
            text = {
                val focusManager = LocalFocusManager.current
                SideEffect { editFocusManagerHolder.focusManager = focusManager }
                LaunchedEffect(original.url) {
                    withFrameNanos { }
                    if (!editTitleFocusRequester.requestFocusBestEffort()) {
                        focusManager.moveFocusOrClear()
                    }
                }
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                ) {
                    AppOutlinedTextField(
                        value = editTitle,
                        onValueChange = {
                            editTitle = it
                            editError = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(editTitleFocusRequester),
                        singleLine = true,
                        label = stringResource(R.string.home_network_edit_title_label),
                        textStyle = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(Spacing.s8))
                    AppOutlinedTextField(
                        value = editUrl,
                        onValueChange = {
                            editUrl = it
                            editError = null
                            showEditUrlError = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (editUrlError != null || editError != null) {
                                    Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                                } else {
                                    Modifier
                                },
                            )
                            .onFocusChanged { state ->
                                if (state.isFocused) {
                                    editUrlTouched = true
                                } else if (editUrlTouched) {
                                    showEditUrlError = true
                                }
                            }
                            .focusRequester(editUrlFocusRequester),
                        singleLine = true,
                        isError = editUrlError != null || editError != null,
                        errorMessage = editError ?: editUrlError,
                        label = stringResource(R.string.home_network_edit_url_label),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitEdit() }),
                    )
                }
            },
            confirmButton = {
                AppTextButton(
                    onClick = submitEdit,
                    enabled = canSaveEdit,
                    modifier = Modifier.heightIn(min = AppSize.TouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.home_rename_save),
                        color = if (canSaveEdit) appColors.accent else appColors.textTertiary,
                    )
                }
            },
            dismissButton = {
                AppTextButton(
                    onClick = { editingEntryUrl = null },
                    modifier = Modifier.heightIn(min = AppSize.TouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.home_cancel),
                        color = appColors.textSecondary,
                    )
                }
            },
        )
    }
}

@Composable
private fun NetworkMediaHistoryRow(
    entry: NetworkMediaEntry,
    stackActions: Boolean,
    playEnabled: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: (FocusRequester) -> Unit,
    onRemove: () -> Unit,
) {
    val fallbackTitle = stringResource(R.string.media_fallback_network)
    val playLabel = stringResource(R.string.home_play_action)
    val displayTitle = entry.title.ifBlank {
        NetworkMediaPolicy.titleFromUrl(entry.url, fallbackTitle)
    }
    val editTriggerRequester = remember { FocusRequester() }
    if (stackActions) {
        Column(modifier = Modifier.fillMaxWidth()) {
            NetworkMediaHistoryInfo(
                entry = entry,
                displayTitle = displayTitle,
                playLabel = playLabel,
                playEnabled = playEnabled,
                onPlay = onPlay,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NetworkMediaHistoryActions(
                    entry = entry,
                    displayTitle = displayTitle,
                    editTriggerRequester = editTriggerRequester,
                    onEdit = { onEdit(editTriggerRequester) },
                    onToggleFavorite = onToggleFavorite,
                    onRemove = onRemove,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppSize.TouchTarget),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NetworkMediaHistoryInfo(
                entry = entry,
                displayTitle = displayTitle,
                playLabel = playLabel,
                playEnabled = playEnabled,
                onPlay = onPlay,
                modifier = Modifier.weight(1f),
            )
            NetworkMediaHistoryActions(
                entry = entry,
                displayTitle = displayTitle,
                editTriggerRequester = editTriggerRequester,
                onEdit = { onEdit(editTriggerRequester) },
                onToggleFavorite = onToggleFavorite,
                onRemove = onRemove,
            )
        }
    }
}

@Composable
private fun NetworkMediaHistoryInfo(
    entry: NetworkMediaEntry,
    displayTitle: String,
    playLabel: String,
    playEnabled: Boolean,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(MaterialTheme.shapes.medium)
    Column(
        modifier = modifier
            .heightIn(min = AppSize.TouchTarget)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = focusIndication,
                enabled = playEnabled,
                onClickLabel = playLabel,
                role = Role.Button,
                onClick = onPlay,
            )
            .padding(vertical = Spacing.s4),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(
                    if (entry.isFavorite) R.string.home_network_favorite else R.string.home_network_recent,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = if (entry.isFavorite) appColors.accent else appColors.textTertiary,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.width(Spacing.s4))
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.textPrimary,
                fontWeight = if (entry.isFavorite) FontWeight.Medium else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = entry.url,
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NetworkMediaHistoryActions(
    entry: NetworkMediaEntry,
    displayTitle: String,
    editTriggerRequester: FocusRequester,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppFocusIconButton(
            onClick = onEdit,
            modifier = Modifier
                .size(AppSize.TouchTarget)
                .focusRequester(editTriggerRequester),
        ) {
            Icon(
                imageVector = AppIcons.Edit,
                contentDescription = stringResource(
                    R.string.home_network_edit_entry_format,
                    displayTitle,
                ),
                tint = appColors.textSecondary,
            )
        }
        AppFocusIconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(AppSize.TouchTarget),
        ) {
            Icon(
                imageVector = if (entry.isFavorite) AppIcons.Star else AppIcons.StarBorder,
                contentDescription = stringResource(
                    if (entry.isFavorite) {
                        R.string.home_network_unfavorite_entry_format
                    } else {
                        R.string.home_network_favorite_entry_format
                    },
                    displayTitle,
                ),
                tint = if (entry.isFavorite) appColors.accent else appColors.textSecondary,
            )
        }
        AppFocusIconButton(
            onClick = onRemove,
            modifier = Modifier.size(AppSize.TouchTarget),
        ) {
            Icon(
                imageVector = AppIcons.DeleteOutline,
                contentDescription = stringResource(
                    if (entry.isFavorite) {
                        R.string.home_network_remove_favorite_entry_format
                    } else {
                        R.string.home_network_remove_entry_format
                    },
                    displayTitle,
                ),
                tint = appColors.textSecondary,
            )
        }
    }
}

/** 持有编辑弹窗窗口自身的 LocalFocusManager，供弹窗内与异步回调定位焦点树。 */
private class DialogFocusManagerHolder {
    var focusManager: FocusManager? = null
}
