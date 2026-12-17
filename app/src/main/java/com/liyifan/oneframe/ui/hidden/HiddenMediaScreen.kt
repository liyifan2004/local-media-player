/*
[INPUT]: 依赖 Compose Material3（Scaffold、SnackbarHostState、MaterialTheme、Text）、foundation LazyColumn/布局、ui.focus.focusRestorer、lifecycle-runtime-compose collectAsStateWithLifecycle、rememberCoroutineScope、ui.res.stringResource、LocalContext、R.string.hidden_* 与 home_cancel 资源；依赖 ui.settings.LocalMediaRepository、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTopBar、AppTextButton、DelayedLoadingIndicator、EmptyState、MediaThumbnail、rememberInitialScreenFocusRequester、initialFocusGroup）、ui.theme、ui.formatDuration、domain.MediaType
[OUTPUT]: 导出 HiddenMediaRoute 与 HiddenMediaScreen 可组合函数
[POS]: ui/hidden 的唯一页面。隐藏管理页观察 MediaRepository.observeHiddenItems，首帧加载中展示 DelayedLoadingIndicator，加载完成展示列表或空态；单条取消隐藏与「全部恢复」共享忙碌保护，全部恢复经确认弹窗后执行并在部分未恢复时提示数量，单条「取消隐藏」按钮使用 heightIn 最小 48dp；页面以 paneTitle 标注；由 AppNavHost 的 hidden 路由挂载，从设置页「隐藏的媒体」入口进入；TV/键盘输入下空态聚焦顶栏返回按钮、列表挂 focusRestorer 并聚焦首个取消隐藏按钮。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.hidden

import com.liyifan.oneframe.ui.components.AppTextButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.DelayedLoadingIndicator
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.MediaThumbnail
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import com.liyifan.oneframe.ui.formatDuration
import com.liyifan.oneframe.ui.settings.LocalMediaRepository
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Composable
fun HiddenMediaRoute(onBack: () -> Unit) {
    val repository = LocalMediaRepository.current
    val itemsFlow = remember(repository) {
        repository?.observeHiddenItems() ?: flowOf(emptyList())
    }
    val items by itemsFlow.collectAsStateWithLifecycle(initialValue = null)
    val currentItems = items.orEmpty()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var operationBusy by remember { mutableStateOf(false) }
    var showUnhideAllConfirm by remember { mutableStateOf(false) }
    HiddenMediaScreen(
        items = currentItems,
        isLoading = items == null,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onUnhide = { item ->
            if (!operationBusy) {
                operationBusy = true
                scope.launch {
                    try {
                        val hidden = repository?.setHidden(item.id, hidden = false) == true
                        val message = if (hidden) {
                            context.getString(R.string.hidden_unhide_success, item.title)
                        } else {
                            context.getString(R.string.hidden_unhide_failed)
                        }
                        snackbarHostState.showSnackbar(message)
                    } finally {
                        operationBusy = false
                    }
                }
            }
        },
        onUnhideAll = {
            if (currentItems.isNotEmpty()) showUnhideAllConfirm = true
        },
    )
    if (showUnhideAllConfirm) {
        val ids = currentItems.map { it.id }
        AppAlertDialog(
            onDismissRequest = { showUnhideAllConfirm = false },
            initialFocus = AlertDialogInitialFocus.DISMISS,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.hidden_unhide_all_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.hidden_unhide_all_confirm_message,
                        ids.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                AppTextButton(
                    onClick = {
                        showUnhideAllConfirm = false
                        if (!operationBusy && ids.isNotEmpty()) {
                            operationBusy = true
                            scope.launch {
                                try {
                                    val affected = repository?.setHiddenBatch(ids, hidden = false) ?: 0
                                    val notRestored = ids.size - affected
                                    val message = when {
                                        affected > 0 && notRestored > 0 -> context.getString(
                                            R.string.hidden_unhide_all_partial_format,
                                            affected,
                                            notRestored,
                                        )
                                        affected > 0 -> context.getString(
                                            R.string.hidden_unhide_all_success,
                                            affected,
                                        )
                                        else -> context.getString(R.string.hidden_unhide_all_failed)
                                    }
                                    snackbarHostState.showSnackbar(message)
                                } finally {
                                    operationBusy = false
                                }
                            }
                        }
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
) {
    val initialFocusKey = when {
        isLoading -> "loading"
        items.isEmpty() -> "empty"
        else -> "list"
    }
    val initialFocusRequester = rememberInitialScreenFocusRequester(
        isReady = !isLoading,
        key = initialFocusKey,
    )
    val pageTitle = stringResource(R.string.hidden_title)
    Scaffold(
        modifier = Modifier.semantics { paneTitle = pageTitle },
        containerColor = appColors.background,
        topBar = {
            AppTopBar(
                title = pageTitle,
                onBack = onBack,
                modifier = if (initialFocusKey == "empty") {
                    Modifier.initialFocusGroup(initialFocusRequester)
                } else {
                    Modifier
                },
                actions = {
                    if (items.isNotEmpty()) {
                        AppTextButton(onClick = onUnhideAll) {
                            Text(
                                text = stringResource(R.string.hidden_unhide_all),
                                style = MaterialTheme.typography.labelLarge,
                                color = appColors.accent,
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
    ) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                DelayedLoadingIndicator()
            }
        } else if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = AppSpacing.screenHorizontal),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    icon = AppIcons.VisibilityOff,
                    title = stringResource(R.string.hidden_empty_title),
                    description = stringResource(R.string.hidden_empty_description),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .focusRestorer()
                    .then(
                        if (initialFocusKey == "list") {
                            Modifier.initialFocusGroup(initialFocusRequester)
                        } else {
                            Modifier
                        },
                    ),
                contentPadding = PaddingValues(
                    start = AppSpacing.screenHorizontal,
                    end = AppSpacing.screenHorizontal,
                    top = AppSpacing.screenTop,
                    bottom = AppSpacing.screenBottom,
                ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
            ) {
                items(items, key = { it.id }) { item ->
                    HiddenMediaRow(item = item, onUnhide = { onUnhide(item) })
                }
            }
        }
    }
}

@Composable
private fun HiddenMediaRow(
    item: MediaItemEntity,
    onUnhide: () -> Unit,
) {
    val unhideDescription = stringResource(R.string.hidden_unhide_content_description, item.title)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaThumbnail(
                uri = item.uri,
                mediaType = item.mediaType,
                modifier = Modifier.size(width = 84.dp, height = 48.dp),
                shape = MaterialTheme.shapes.small,
            )
            Spacer(Modifier.width(AppSpacing.inlineGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AppSpacing.tightGap))
                Text(
                    text = if (item.durationMs > 0L) {
                        formatDuration(item.durationMs)
                    } else {
                        item.relativePath
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(AppSpacing.inlineGap))
            AppTextButton(
                onClick = onUnhide,
                modifier = Modifier
                    .heightIn(min = Spacing.s48)
                    .semantics { contentDescription = unhideDescription },
            ) {
                Text(
                    text = stringResource(R.string.hidden_unhide),
                    style = MaterialTheme.typography.labelLarge,
                    color = appColors.accent,
                )
            }
        }
    }
}
