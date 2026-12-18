/*
/*
[INPUT]: 依赖 Compose Material3（Scaffold、MaterialTheme、SnackbarHostState、Text、Icon）、foundation LazyColumn/布局/键盘动作与选项、ui.focus（FocusRequester、focusRequester、focusRestorer、onFocusChanged）、lifecycle-runtime-compose（collectAsStateWithLifecycle、viewModel）、ui.platform（LocalContext、LocalDensity、LocalFocusManager、LocalSoftwareKeyboardController、LocalLayoutDirection）、ui.res.stringResource/pluralStringResource、R.string.hidden_* 与 home_cancel 资源；依赖同包 HiddenMediaViewModel/HiddenMediaUiState/HiddenMediaMessage；依赖 ui.settings.LocalMediaRepository、ui.components（AlertDialogInitialFocus、AppAlertDialog、AppTopBar、AppTextButton、AppFocusIconButton、AppOutlinedTextField、DelayedLoadingIndicator、EmptyState、MediaListRow、MediaRowStackPolicy、initialFocusGroup、AppPrimaryButton、AppSecondaryButton、AppSnackbarHost、shouldStartInitialScreenFocus、requestFocusBestEffort、moveFocusOrClear、releaseFocusOnBack）、ui.theme、data.progressFraction、domain（ScreenLayoutPolicy）。[INPUT]: 依赖 Compose Material3（Scaffold、MaterialTheme、SnackbarHostState、SnackbarDuration、SnackbarResult、Text、Icon）、foundation LazyColumn/布局/键盘动作与选项、ui.focus（FocusRequester、focusRequester、focusRestorer、onFocusChanged）、lifecycle-runtime-compose（collectAsStateWithLifecycle、viewModel）、ui.platform（LocalContext、LocalDensity、LocalFocusManager、LocalSoftwareKeyboardController、LocalLayoutDirection）、ui.res.stringResource/pluralStringResource、R.string.hidden_* 与 home_cancel 资源；依赖同包 HiddenMediaViewModel/HiddenMediaUiState/HiddenMediaMessage；依赖 ui.settings.LocalMediaRepository、ui.components（AlertDialogInitialFocus、AppAlertDialog、AppTopBar、AppTextButton、AppFocusIconButton、AppOutlinedTextField、DelayedLoadingIndicator、EmptyState、MediaListRow、MediaRowStackPolicy、initialFocusGroup、AppPrimaryButton、AppSecondaryButton、AppSnackbarHost、shouldStartInitialScreenFocus、requestFocusBestEffort、moveFocusOrClear、releaseFocusOnBack）、ui.theme、domain（ScreenLayoutPolicy）
[OUTPUT]: 导出 HiddenMediaRoute、internal HiddenMediaScreen（内部 HiddenMediaRow 经共享 MediaListRow 渲染，尾部为取消隐藏按钮）与 internal 纯函数 filterHiddenMediaItems（按标题/相对路径过滤隐藏媒体）
[POS]: ui/hidden 的唯一页面。错误态与空态全屏容器可滚动，底部/IME 安全区由 Scaffold safeDrawing 内边距单次提供（不叠加 imePadding）。HiddenMediaRoute 用 HiddenMediaViewModel 持有加载/取消隐藏/全部恢复与错误处理，消息先消费再展示；HiddenMediaScreen 按加载/错误/空态/列表渲染，非空列表顶部固定 HiddenMediaSearchField（复用 AppOutlinedTextField 样式、清除按钮 48dp、IME 搜索动作、TV/键盘 Back 释放焦点、清除/TV 键盘提交回焦经 requestFocusBestEffort + moveFocusOrClear 兜底），按标题或相对路径大小写不敏感过滤并显示结果空态（EmptyState 播报与清除搜索动作，可滚动适配 200% 字号/窄屏，清除后 TV/键盘回焦搜索框），搜索词经 rememberSaveable 保留且 LazyListState 提升保持筛选前后内容态；错误态提供重试，取消隐藏按钮在操作中禁用，紧凑标志由页面容器经 MediaRowStackPolicy 计算传入，行进度比例复用 MediaItemEntity.progressFraction() 并经共享 MediaListRow 渲染无描边缩略图、标题、相对路径副标题与尾部取消隐藏按钮（紧凑时按钮移至正文下方），宽屏列表按 ScreenLayoutPolicy.contentMaxWidthDp 限宽居中，全部恢复确认弹窗可见性经 rememberSaveable 保留且标题带 heading 语义、关闭归还顶栏入口焦点，消息以 collectLatest 替换当前 Snackbar；页面以 paneTitle 标注、列表挂 focusRestorer 与 contentType，并通过 contentPadding 叠加 Scaffold 内边距与起止横向安全区使内容可滚到系统栏后；由 AppNavHost 的 hidden 路由挂载，从设置页「隐藏的媒体」入口进入；空态提供通用返回上一页操作（回调实际返回上一页，文案与导航一致）；错误态 EmptyState 使用默认中性图标样式；TV/键盘输入下首次进入空态聚焦返回操作、列表聚焦首个取消隐藏按钮或搜索无结果时的清除按钮，首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式、以 onFocusChanged 实际焦点状态判定并仅成功才记录 lastRequestedKey 使失败后同 key 可补焦，LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式，返回页面保留焦点记忆且页面无焦点时回落请求初始焦点；数量文案使用复数资源。HiddenMediaRoute 用 HiddenMediaViewModel 持有加载/取消隐藏/全部恢复/撤销重新隐藏与错误处理，带 undoable 的恢复成功 Snackbar 提供「撤销」动作调用 viewModel.undoUnhide（复用 Channel 一次性消息机制与 collectLatest 替换当前 Snackbar）；HiddenMediaScreen 按加载/错误/空态/列表渲染，非空列表顶部固定 HiddenMediaSearchField（复用 AppOutlinedTextField 样式、清除按钮 48dp、IME 搜索动作、TV/键盘 Back 释放焦点、清除/TV 键盘提交回焦经 requestFocusBestEffort + moveFocusOrClear 兜底），按标题或相对路径大小写不敏感过滤并显示结果空态（EmptyState 播报与清除搜索动作，可滚动适配 200% 字号/窄屏，清除后 TV/键盘回焦搜索框），搜索词经 rememberSaveable 保留且 LazyListState 提升保持筛选前后内容态；错误态提供重试，取消隐藏按钮在操作中禁用，紧凑标志由页面容器经 MediaRowStackPolicy 计算传入，行经共享 MediaListRow 渲染无描边缩略图、标题、相对路径副标题与尾部取消隐藏按钮（紧凑时按钮移至正文下方），宽屏列表按 ScreenLayoutPolicy.contentMaxWidthDp 限宽居中，全部恢复确认弹窗可见性经 rememberSaveable 保留且标题带 heading 语义、关闭归还顶栏入口焦点，消息以 collectLatest 替换当前 Snackbar；页面以 paneTitle 标注、列表挂 focusRestorer 与 contentType，并通过 contentPadding 叠加 Scaffold 内边距与起止横向安全区使内容可滚到系统栏后；由 AppNavHost 的 hidden 路由挂载，从设置页「隐藏的媒体」入口进入；空态说明隐藏来源（目录多选/单条更多菜单、搜索、历史、收藏）并指出条目「取消隐藏」与顶栏「全部恢复」恢复入口，同时提供通用返回上一页操作（回调实际返回上一页，文案与导航一致）；错误态 EmptyState 使用默认中性图标样式；TV/键盘输入下首次进入空态聚焦返回操作、列表聚焦首个取消隐藏按钮或搜索无结果时的清除按钮，首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式、以 onFocusChanged 实际焦点状态判定并仅成功才记录 lastRequestedKey 使失败后同 key 可补焦，LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式，返回页面保留焦点记忆且页面无焦点时回落请求初始焦点；数量文案使用复数资源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
[OUTPUT]: 导出 HiddenMediaRoute、internal HiddenMediaScreen（内部 HiddenMediaRow 经共享 MediaListRow 渲染，尾部为取消隐藏按钮）与 internal 纯函数 filterHiddenMediaItems（按标题/相对路径过滤隐藏媒体）
<<<<<<< HEAD
[POS]: ui/hidden 的唯一页面。错误态与空态全屏容器可滚动，底部/IME 安全区由 Scaffold safeDrawing 内边距单次提供（不叠加 imePadding）。HiddenMediaRoute 用 HiddenMediaViewModel 持有加载/取消隐藏/全部恢复与错误处理，消息先消费再展示；HiddenMediaScreen 按加载/错误/空态/列表渲染，非空列表顶部固定 HiddenMediaSearchField（复用 AppOutlinedTextField 样式、清除按钮 48dp、IME 搜索动作、TV/键盘 Back 释放焦点、清除/TV 键盘提交回焦经 requestFocusBestEffort + moveFocusOrClear 兜底），按标题或相对路径大小写不敏感过滤并显示结果空态（EmptyState 播报与清除搜索动作，可滚动适配 200% 字号/窄屏，清除后 TV/键盘回焦搜索框），搜索词经 rememberSaveable 保留且 LazyListState 提升保持筛选前后内容态；错误态提供重试，取消隐藏按钮在操作中禁用，紧凑标志由页面容器经 MediaRowStackPolicy 计算传入，行进度比例复用 MediaItemEntity.progressFraction() 并经共享 MediaListRow 渲染无描边缩略图、标题、相对路径副标题与尾部取消隐藏按钮（紧凑时按钮移至正文下方），宽屏列表按 ScreenLayoutPolicy.contentMaxWidthDp 限宽居中，全部恢复确认弹窗可见性经 rememberSaveable 保留且标题带 heading 语义、关闭归还顶栏入口焦点，消息以 collectLatest 替换当前 Snackbar；页面以 paneTitle 标注、列表挂 focusRestorer 与 contentType，并通过 contentPadding 叠加 Scaffold 内边距与起止横向安全区使内容可滚到系统栏后；由 AppNavHost 的 hidden 路由挂载，从设置页「隐藏的媒体」入口进入；空态提供通用返回上一页操作（回调实际返回上一页，文案与导航一致）；错误态 EmptyState 使用默认中性图标样式；TV/键盘输入下首次进入空态聚焦返回操作、列表聚焦首个取消隐藏按钮或搜索无结果时的清除按钮，首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式、以 onFocusChanged 实际焦点状态判定并仅成功才记录 lastRequestedKey 使失败后同 key 可补焦，LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式，返回页面保留焦点记忆且页面无焦点时回落请求初始焦点；数量文案使用复数资源。
||||||| parent of 45a1e99 (fix(ui): 补齐设置搜索、关于许可全文与隐藏撤销)
[POS]: ui/hidden 的唯一页面。错误态与空态全屏容器可滚动，底部/IME 安全区由 Scaffold safeDrawing 内边距单次提供（不叠加 imePadding）。HiddenMediaRoute 用 HiddenMediaViewModel 持有加载/取消隐藏/全部恢复与错误处理，消息先消费再展示；HiddenMediaScreen 按加载/错误/空态/列表渲染，非空列表顶部固定 HiddenMediaSearchField（复用 AppOutlinedTextField 样式、清除按钮 48dp、IME 搜索动作、TV/键盘 Back 释放焦点、清除/TV 键盘提交回焦经 requestFocusBestEffort + moveFocusOrClear 兜底），按标题或相对路径大小写不敏感过滤并显示结果空态（EmptyState 播报与清除搜索动作，可滚动适配 200% 字号/窄屏，清除后 TV/键盘回焦搜索框），搜索词经 rememberSaveable 保留且 LazyListState 提升保持筛选前后内容态；错误态提供重试，取消隐藏按钮在操作中禁用，紧凑标志由页面容器经 MediaRowStackPolicy 计算传入，行经共享 MediaListRow 渲染无描边缩略图、标题、相对路径副标题与尾部取消隐藏按钮（紧凑时按钮移至正文下方），宽屏列表按 ScreenLayoutPolicy.contentMaxWidthDp 限宽居中，全部恢复确认弹窗可见性经 rememberSaveable 保留且标题带 heading 语义、关闭归还顶栏入口焦点，消息以 collectLatest 替换当前 Snackbar；页面以 paneTitle 标注、列表挂 focusRestorer 与 contentType，并通过 contentPadding 叠加 Scaffold 内边距与起止横向安全区使内容可滚到系统栏后；由 AppNavHost 的 hidden 路由挂载，从设置页「隐藏的媒体」入口进入；空态提供通用返回上一页操作（回调实际返回上一页，文案与导航一致）；错误态 EmptyState 使用默认中性图标样式；TV/键盘输入下首次进入空态聚焦返回操作、列表聚焦首个取消隐藏按钮或搜索无结果时的清除按钮，首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式、以 onFocusChanged 实际焦点状态判定并仅成功才记录 lastRequestedKey 使失败后同 key 可补焦，LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式，返回页面保留焦点记忆且页面无焦点时回落请求初始焦点；数量文案使用复数资源。
=======
[POS]: ui/hidden 的唯一页面。错误态与空态全屏容器可滚动，底部/IME 安全区由 Scaffold safeDrawing 内边距单次提供（不叠加 imePadding）。HiddenMediaRoute 用 HiddenMediaViewModel 持有加载/取消隐藏/全部恢复/撤销重新隐藏与错误处理，带 undoable 的恢复成功 Snackbar 提供「撤销」动作调用 viewModel.undoUnhide（复用 Channel 一次性消息机制与 collectLatest 替换当前 Snackbar）；HiddenMediaScreen 按加载/错误/空态/列表渲染，非空列表顶部固定 HiddenMediaSearchField（复用 AppOutlinedTextField 样式、清除按钮 48dp、IME 搜索动作、TV/键盘 Back 释放焦点、清除/TV 键盘提交回焦经 requestFocusBestEffort + moveFocusOrClear 兜底），按标题或相对路径大小写不敏感过滤并显示结果空态（EmptyState 播报与清除搜索动作，可滚动适配 200% 字号/窄屏，清除后 TV/键盘回焦搜索框），搜索词经 rememberSaveable 保留且 LazyListState 提升保持筛选前后内容态；错误态提供重试，取消隐藏按钮在操作中禁用，紧凑标志由页面容器经 MediaRowStackPolicy 计算传入，行经共享 MediaListRow 渲染无描边缩略图、标题、相对路径副标题与尾部取消隐藏按钮（紧凑时按钮移至正文下方），宽屏列表按 ScreenLayoutPolicy.contentMaxWidthDp 限宽居中，全部恢复确认弹窗可见性经 rememberSaveable 保留且标题带 heading 语义、关闭归还顶栏入口焦点，消息以 collectLatest 替换当前 Snackbar；页面以 paneTitle 标注、列表挂 focusRestorer 与 contentType，并通过 contentPadding 叠加 Scaffold 内边距与起止横向安全区使内容可滚到系统栏后；由 AppNavHost 的 hidden 路由挂载，从设置页「隐藏的媒体」入口进入；空态说明隐藏来源（目录多选/单条更多菜单、搜索、历史、收藏）并指出条目「取消隐藏」与顶栏「全部恢复」恢复入口，同时提供通用返回上一页操作（回调实际返回上一页，文案与导航一致）；错误态 EmptyState 使用默认中性图标样式；TV/键盘输入下首次进入空态聚焦返回操作、列表聚焦首个取消隐藏按钮或搜索无结果时的清除按钮，首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式、以 onFocusChanged 实际焦点状态判定并仅成功才记录 lastRequestedKey 使失败后同 key 可补焦，LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式，返回页面保留焦点记忆且页面无焦点时回落请求初始焦点；数量文案使用复数资源。
>>>>>>> 45a1e99 (fix(ui): 补齐设置搜索、关于许可全文与隐藏撤销)
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.hidden

import androidx.compose.ui.focus.FocusRequester

import androidx.compose.runtime.withFrameNanos

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.progressFraction
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppOutlinedTextField
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaListRow
import com.liyifan.oneframe.ui.components.MediaRowStackPolicy
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.moveFocusOrClear
import com.liyifan.oneframe.ui.components.releaseFocusOnBack
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.requestFocusBestEffort
import com.liyifan.oneframe.ui.components.requestFocusVerified
import com.liyifan.oneframe.ui.settings.LocalMediaRepository
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.components.shouldStartInitialScreenFocus
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import java.util.Locale
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** 按标题或相对路径过滤隐藏媒体；空白查询返回原列表，匹配忽略大小写与首尾空白。 */
internal fun filterHiddenMediaItems(
    items: List<MediaItemEntity>,
    query: String,
): List<MediaItemEntity> {
    val normalized = query.trim().lowercase(Locale.ROOT)
    if (normalized.isEmpty()) return items
    return items.filter { item ->
        item.title.lowercase(Locale.ROOT).contains(normalized) ||
            item.relativePath.lowercase(Locale.ROOT).contains(normalized)
    }
}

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

    val undoLabel = stringResource(R.string.hidden_undo)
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
            if (message.undoable) {
                val result = snackbarHostState.showSnackbar(
                    message = text,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.undoUnhide()
                }
            } else {
                snackbarHostState.showSnackbar(text)
            }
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
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val filteredItems = remember(items, searchQuery) {
        filterHiddenMediaItems(items, searchQuery)
    }
    val searchFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusScope = rememberCoroutineScope()
    val requestSearchFocus: () -> Unit = {
        searchFocusScope.launch {
            if (!searchFocusRequester.requestFocusBestEffort()) {
                focusManager.moveFocusOrClear()
            }
        }
    }
    val clearSearchFromEmptyState: () -> Unit = {
        searchQuery = ""
        if (televisionOrKeyboardInput) {
            requestSearchFocus()
        } else {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }
    LifecycleResumeEffect(initialFocusKey) {
        if (currentTelevisionOrKeyboardInput && !currentIsLoading && !currentRootHasFocus) {
            resumeFocusScope.launch {
                withFrameNanos { }
                if (!currentRootHasFocus) {
                    currentInitialFocusRequester.requestFocusVerified(
                        focusManager = focusManager,
                        hasFocus = { rootHasFocus },
                        tag = "HiddenMediaScreen",
                    )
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
                                text = stringResource(R.string.hidden_back),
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
                    val safeStart = padding.calculateStartPadding(layoutDirection)
                    val safeEnd = padding.calculateEndPadding(layoutDirection)
                    val contentWidthDp = if (maxContentWidth != null) {
                        minOf(maxWidth.value, maxContentWidth.toFloat())
                    } else {
                        maxWidth.value
                    }
                    val availableRowWidthDp = (
                        contentWidthDp -
                            safeStart.value -
                            safeEnd.value -
                            AppSpacing.screenHorizontal.value * 2f
                        ).coerceAtLeast(0f)
                    val stackActions = MediaRowStackPolicy.shouldStackActions(
                        availableWidthDp = availableRowWidthDp,
                        fontScale = LocalDensity.current.fontScale,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .then(
                                if (maxContentWidth != null) {
                                    Modifier.widthIn(max = maxContentWidth.dp)
                                } else {
                                    Modifier.fillMaxSize()
                                },
                            )
                            .padding(top = padding.calculateTopPadding()),
                    ) {
                        HiddenMediaSearchField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            focusRequester = searchFocusRequester,
                            modifier = Modifier.padding(
                                start = safeStart + AppSpacing.screenHorizontal,
                                end = safeEnd + AppSpacing.screenHorizontal,
                                top = AppSpacing.screenTop,
                                bottom = Spacing.s8,
                            ),
                        )
                        if (filteredItems.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(
                                        start = safeStart + AppSpacing.screenHorizontal,
                                        end = safeEnd + AppSpacing.screenHorizontal,
                                        bottom = AppSpacing.screenBottom + padding.calculateBottomPadding(),
                                    )
                                    .then(
                                        if (initialFocusKey == "list") {
                                            Modifier.initialFocusGroup(initialFocusRequester)
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                EmptyState(
                                    icon = AppIcons.SearchOff,
                                    title = stringResource(R.string.hidden_search_empty_title),
                                    description = stringResource(
                                        R.string.hidden_search_empty_description_format,
                                        searchQuery.trim(),
                                    ),
                                    action = {
                                        AppPrimaryButton(
                                            text = stringResource(R.string.hidden_clear_search),
                                            onClick = clearSearchFromEmptyState,
                                        )
                                    },
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .focusRestorer()
                                    .then(
                                        if (initialFocusKey == "list") {
                                            Modifier.initialFocusGroup(initialFocusRequester)
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentPadding = PaddingValues(
                                    start = safeStart + AppSpacing.screenHorizontal,
                                    end = safeEnd + AppSpacing.screenHorizontal,
                                    top = Spacing.s8,
                                    bottom = AppSpacing.screenBottom + padding.calculateBottomPadding(),
                                ),
                                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
                            ) {
                                items(
                                    items = filteredItems,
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
        val focused = requester.requestFocusVerified(
            focusManager = focusManager,
            hasFocus = hasFocus,
            tag = "HiddenMediaScreen",
        )
        if (focused) lastRequestedKey = targetKey
    }
    return requester
}

@Composable
private fun HiddenMediaSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    val focusScope = rememberCoroutineScope()
    val requestInputFocus: () -> Unit = {
        focusScope.launch {
            if (!focusRequester.requestFocusBestEffort()) {
                focusManager.moveFocusOrClear()
            }
        }
    }
    AppOutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .releaseFocusOnBack(
                enabled = televisionOrKeyboardInput,
                focusManager = focusManager,
                keyboardController = keyboardController,
            )
            .focusRequester(focusRequester),
        label = stringResource(R.string.hidden_search_label),
        placeholder = stringResource(R.string.hidden_search_placeholder),
        leadingIcon = AppIcons.Search,
        trailingIcon = {
            if (query.isNotEmpty()) {
                AppFocusIconButton(
                    onClick = {
                        onQueryChange("")
                        requestInputFocus()
                        if (!televisionOrKeyboardInput) keyboardController?.show()
                    },
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = stringResource(R.string.hidden_search_clear),
                        tint = appColors.textSecondary,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                keyboardController?.hide()
                if (!televisionOrKeyboardInput) {
                    focusManager.clearFocus()
                } else {
                    requestInputFocus()
                }
            },
        ),
    )
}

@Composable
private fun HiddenMediaRow(
    item: MediaItemEntity,
    enabled: Boolean,
    onUnhide: () -> Unit,
    stackActions: Boolean,
) {
    val unhideDescription = stringResource(R.string.hidden_unhide_content_description, item.title)
    val durationMs = item.durationMs
    val progress = item.progressFraction()
    MediaListRow(
        title = item.title,
        uri = item.uri,
        mediaType = item.mediaType,
        durationMs = durationMs,
        progressFraction = progress,
        stackActions = stackActions,
        subtitle = {
            Text(
                text = item.relativePath,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailing = {
            HiddenMediaUnhideButton(
                enabled = enabled,
                description = unhideDescription,
                onUnhide = onUnhide,
            )
        },
    )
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
