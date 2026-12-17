/*
[INPUT]: 依赖 Compose foundation（selectable、selectableGroup、verticalScroll、rememberScrollState、BoxWithConstraints、布局 WindowInsets/safeDrawing/consumeWindowInsets、LazyColumn、KeyboardActions/KeyboardOptions）、Material3（Icon、MaterialTheme、OutlinedTextField、RadioButton、Scaffold、SnackbarHost、SnackbarHostState、SnackbarDuration、SnackbarResult、Text）、ui.focus（FocusRequester、focusRestorer、focusRequester）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppOutlinedTextField、AppTextButton）、LocalLayoutDirection 与 PaddingValues 起止内边距扩展、imePadding、图标（Merge、Sell）、semantics（liveRegion、Role、error、paneTitle、semantics）、ui.theme.appRadioButtonColors、lifecycle-runtime-compose、ui.res.stringResource 与 R.string 的 tags_* 字符串资源；依赖同包 TagsViewModel、TagsUiState、TagsError、TagsMessage、tagsErrorMessage、tagsMessageText、TagRow、TagsSearchField、TagsSearchEmptyState、tagFieldColors；依赖 ui.components（AppTopBar、AppPrimaryButton、EmptyState、rememberInitialScreenFocusRequester、initialFocusGroup）、ui.theme、domain（ScreenLayoutPolicy、TagPolicy、TagSummary）；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 TagsRoute 可组合函数；文件内私有 TagsScreen、EditTagDialog、MergeTagDialog 与 DeleteTagDialog
[POS]: ui/tags 的标签管理页入口与界面。TagsRoute 收集 TagsUiState、忙碌态与 TagsMessage 并先复制消费消息再在独立作用域展示 Snackbar；TagsScreen 以 WindowInsets.safeDrawing 消费系统栏与 IME 内边距并按 ScreenLayoutPolicy 宽屏限宽居中，组装顶栏（副标题复数标签数）、新建输入（AppOutlinedTextField、持久 label、IME 完成键提交、实时校验与字数计数、errorMessage 显式传入创建错误、错误以 semantics.error 关联并在写库失败时聚焦输入框，创建成功焦点回到输入框）与按钮、标签搜索框与复数命中数提示、空态（首次进入仍优先聚焦新建输入框而非禁用创建按钮）或无匹配空态（liveRegion）或标签列表；Scaffold 设置页面 paneTitle；重命名弹窗（滚动 + imePadding）打开时自动聚焦并全选标签名，失败后将 semantics.error 关联输入框并回焦输入框；合并弹窗列出目标标签单选列表（AppOutlinedTextField 搜索过滤、imePadding）并说明合并行为，合并成功 Snackbar 提供「撤销」经 undoMerge 恢复来源标签与关联；删除弹窗默认聚焦取消；TV/键盘输入下首次进入聚焦新建输入框，搜索清除/提交后焦点保留在搜索输入框；弹窗标题带 heading 且不重复 liveRegion；全部 Compose 文案经中英字符串资源渲染。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.tags

import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding

import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppOutlinedTextField
import com.liyifan.oneframe.ui.components.AppTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.appRadioButtonColors
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import kotlinx.coroutines.launch

@Composable
fun TagsRoute(
    viewModel: TagsViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val messageText = when (val current = message) {
        null -> null
        else -> tagsMessageText(current)
    }
    val undoLabel = stringResource(R.string.tags_undo)
    val snackbarScope = rememberCoroutineScope()
    LaunchedEffect(message) {
        val current = message ?: return@LaunchedEffect
        val text = messageText ?: return@LaunchedEffect
        viewModel.consumeMessage()
        snackbarScope.launch {
            val undoRequested = if (current is TagsMessage.Merged) {
                val result = snackbarHostState.showSnackbar(
                    message = text,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Long,
                )
                result == SnackbarResult.ActionPerformed
            } else {
                snackbarHostState.showSnackbar(text)
                false
            }
            if (undoRequested) viewModel.undoMerge()
        }
    }

    TagsScreen(
        tags = uiState.tags,
        visibleTags = uiState.visibleTags,
        searchQuery = uiState.searchQuery,
        isSearchActive = uiState.isSearchActive,
        busy = busy,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSearchQueryChange = viewModel::setSearchQuery,
        onClearSearch = viewModel::clearSearch,
        onCreateTag = viewModel::createTag,
        onRenameTag = viewModel::renameTag,
        onDeleteTag = viewModel::deleteTag,
        onMergeTags = viewModel::mergeTags,
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TagsScreen(
    tags: List<TagSummary>,
    visibleTags: List<TagSummary>,
    searchQuery: String,
    isSearchActive: Boolean,
    busy: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onCreateTag: (String, (TagsError?) -> Unit) -> Unit,
    onRenameTag: (Long, String, (TagsError?) -> Unit) -> Unit,
    onDeleteTag: (Long) -> Unit,
    onMergeTags: (Long, Long, String, (TagsError?) -> Unit) -> Unit,
) {
    var newTagName by rememberSaveable { mutableStateOf("") }
    var createError by remember { mutableStateOf<TagsError?>(null) }
    var editingTag by remember { mutableStateOf<TagSummary?>(null) }
    var mergingTag by remember { mutableStateOf<TagSummary?>(null) }
    var deletingTag by remember { mutableStateOf<TagSummary?>(null) }
    val initialFocusKey = if (tags.isEmpty()) "empty" else "list"
    val initialFocusRequester = rememberFirstEntryFocusRequester(
        isReady = true,
        key = initialFocusKey,
    )
    val liveValidationError = if (newTagName.isBlank()) {
        null
    } else {
        TagPolicy.validateName(newTagName)?.toTagsError()
    }
    val displayedError = createError ?: liveValidationError
    val createErrorText = when (val error = displayedError) {
        null -> null
        else -> tagsErrorMessage(error)
    }
    val newTagFocusRequester = remember { FocusRequester() }
    val submitNewTag: () -> Unit = {
        if (!busy && newTagName.isNotBlank() && liveValidationError == null) {
            onCreateTag(newTagName) { error ->
                if (error == null) {
                    newTagName = ""
                    createError = null
                    runCatching { newTagFocusRequester.requestFocus() }
                } else {
                    createError = error
                    runCatching { newTagFocusRequester.requestFocus() }
                }
            }
        }
    }
    val screenTitle = stringResource(R.string.tags_title)

    Scaffold(
        modifier = Modifier.semantics { paneTitle = screenTitle },
        containerColor = appColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            AppTopBar(
                title = screenTitle,
                subtitle = if (tags.isEmpty()) {
                    null
                } else {
                    pluralStringResource(
                        R.plurals.tags_count_subtitle_format,
                        tags.size,
                        tags.size,
                    )
                },
                onBack = onBack,
            )
        },
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val bottomInset = padding.calculateBottomPadding()
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val maxContentWidth = ScreenLayoutPolicy.contentMaxWidthDp(maxWidth.value)
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(top = padding.calculateTopPadding())
                    .then(
                        if (maxContentWidth != null) {
                            Modifier.widthIn(max = maxContentWidth.dp)
                        } else {
                            Modifier.fillMaxWidth()
                        },
                    )
                    .padding(
                        start = padding.calculateStartPadding(layoutDirection) + AppSpacing.screenHorizontal,
                        end = padding.calculateEndPadding(layoutDirection) + AppSpacing.screenHorizontal,
                    ),
            ) {
            Spacer(Modifier.height(AppSpacing.screenTop))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppOutlinedTextField(
                    value = newTagName,
                    onValueChange = {
                        newTagName = it
                        createError = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(newTagFocusRequester)
                        .then(
                            if (initialFocusKey == "empty") {
                                Modifier.focusRequester(initialFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                        .semantics {
                            if (createErrorText != null) error(createErrorText)
                        },
                    singleLine = true,
                    enabled = !busy,
                    label = stringResource(R.string.tags_new_label),
                    placeholder = stringResource(R.string.tags_new_placeholder),
                    supportingText = stringResource(
                        R.string.tags_name_counter_format,
                        newTagName.codePointCount(0, newTagName.length),
                        TagPolicy.MAX_NAME_CODE_POINTS,
                    ),
                    errorMessage = createErrorText,
                    isError = displayedError != null,
                    shape = MaterialTheme.shapes.small,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitNewTag() }),
                )
                AppPrimaryButton(
                    text = stringResource(R.string.tags_create),
                    onClick = submitNewTag,
                    loading = busy,
                    enabled = !busy && newTagName.isNotBlank() && liveValidationError == null,
                )
            }
            if (createErrorText != null) {
                AppStatusMessage(
                    text = createErrorText,
                    severity = AppMessageSeverity.ERROR,
                    modifier = Modifier.padding(top = Spacing.s4),
                )
            }
            if (tags.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = AppIcons.Sell,
                        title = stringResource(R.string.tags_empty_title),
                        description = stringResource(R.string.tags_empty_description),
                    )
                }
            } else {
                Spacer(Modifier.height(Spacing.s12))
                TagsSearchField(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onClearQuery = onClearSearch,
                )
                if (isSearchActive && visibleTags.isNotEmpty()) {
                    Spacer(Modifier.height(Spacing.s8))
                    Text(
                        text = pluralStringResource(
                            R.plurals.tags_search_result_count_format,
                            visibleTags.size,
                            visibleTags.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textSecondary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                Spacer(Modifier.height(Spacing.s12))
                if (visibleTags.isEmpty()) {
                    TagsSearchEmptyState(
                        query = searchQuery,
                        onClearSearch = onClearSearch,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .then(
                                if (initialFocusKey == "list") {
                                    Modifier.initialFocusGroup(initialFocusRequester)
                                } else {
                                    Modifier
                                },
                            ),
                    )
                } else {
                    LazyColumn(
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
                        contentPadding = PaddingValues(bottom = AppSpacing.screenBottom + bottomInset),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                    ) {
                        items(
                            items = visibleTags,
                            key = { tag -> tag.id },
                            contentType = { "tag-row" },
                        ) { tag ->
                            TagRow(
                                tag = tag,
                                enabled = !busy,
                                onEdit = { editingTag = tag },
                                onDelete = { deletingTag = tag },
                            )
                        }
                    }
                }
            }
        }
        }
    }

    val tagToEdit = editingTag
    if (tagToEdit != null) {
        EditTagDialog(
            tag = tagToEdit,
            busy = busy,
            onDismiss = { editingTag = null },
            onRename = onRenameTag,
            onMerge = {
                editingTag = null
                mergingTag = tagToEdit
            },
        )
    }
    val tagToMerge = mergingTag
    if (tagToMerge != null) {
        MergeTagDialog(
            tags = tags,
            sourceTag = tagToMerge,
            busy = busy,
            onDismiss = { mergingTag = null },
            onMerge = onMergeTags,
        )
    }
    val tagToDelete = deletingTag
    if (tagToDelete != null) {
        DeleteTagDialog(
            tag = tagToDelete,
            busy = busy,
            onDismiss = { deletingTag = null },
            onConfirm = {
                deletingTag = null
                onDeleteTag(tagToDelete.id)
            },
        )
    }
}


/** 仅在页面首次就绪时请求一次初始焦点；返回页面时保留焦点记忆，不覆盖焦点恢复。 */
@Composable
private fun rememberFirstEntryFocusRequester(
    isReady: Boolean,
    key: Any? = Unit,
): FocusRequester {
    val enabled = rememberTelevisionOrKeyboardInput()
    val requester = remember { FocusRequester() }
    var consumed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(enabled, isReady, key) {
        if (!enabled || !isReady || consumed) return@LaunchedEffect
        withFrameNanos { }
        if (runCatching { requester.requestFocus() }.isFailure) {
            withFrameNanos { }
            runCatching { requester.requestFocus() }
        }
        consumed = true
    }
    return requester
}

@Composable
private fun EditTagDialog(
    tag: TagSummary,
    busy: Boolean,
    onDismiss: () -> Unit,
    onRename: (Long, String, (TagsError?) -> Unit) -> Unit,
    onMerge: () -> Unit,
) {
    var name by remember(tag.id) {
        mutableStateOf(
            TextFieldValue(
                text = tag.name,
                selection = TextRange(0, tag.name.length),
            ),
        )
    }
    var editError by remember(tag.id) { mutableStateOf<TagsError?>(null) }
    val focusRequester = remember(tag.id) { FocusRequester() }
    val errorText = when (val currentError = editError) {
        null -> null
        else -> tagsErrorMessage(currentError)
    }
    LaunchedEffect(tag.id) {
        runCatching { focusRequester.requestFocus() }
    }
    AppAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        initialFocus = AlertDialogInitialFocus.NONE,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.tags_edit_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        editError = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .semantics {
                            if (errorText != null) error(errorText)
                        },
                    singleLine = true,
                    enabled = !busy,
                    label = {
                        Text(
                            text = stringResource(R.string.tags_name_placeholder),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    isError = editError != null,
                    shape = MaterialTheme.shapes.small,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = tagFieldColors(),
                )
                if (errorText != null) {
                    AppStatusMessage(
                        text = errorText,
                        severity = AppMessageSeverity.ERROR,
                        modifier = Modifier.padding(top = Spacing.s4),
                    )
                }
                Spacer(Modifier.height(Spacing.s8))
                AppTextButton(
                    onClick = onMerge,
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                ) {
                    Icon(
                        imageVector = AppIcons.Merge,
                        contentDescription = null,
                        tint = if (busy) appColors.textTertiary else appColors.accent,
                    )
                    Spacer(Modifier.width(Spacing.s8))
                    Text(
                        text = stringResource(R.string.tags_merge_entry),
                        color = if (busy) appColors.textTertiary else appColors.accent,
                    )
                }
            }
        },
        confirmButton = {
            AppTextButton(
                onClick = {
                    onRename(tag.id, name.text) { resultError ->
                        if (resultError == null) {
                            onDismiss()
                        } else {
                            editError = resultError
                            runCatching { focusRequester.requestFocus() }
                        }
                    }
                },
                enabled = !busy,
            ) {
                Text(
                    text = stringResource(R.string.tags_save),
                    color = if (busy) appColors.textTertiary else appColors.accent,
                )
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss, enabled = !busy) {
                Text(
                    stringResource(R.string.tags_cancel),
                    color = appColors.textSecondary,
                )
            }
        },
    )
}

@Composable
private fun MergeTagDialog(
    tags: List<TagSummary>,
    sourceTag: TagSummary,
    busy: Boolean,
    onDismiss: () -> Unit,
    onMerge: (Long, Long, String, (TagsError?) -> Unit) -> Unit,
) {
    val targets = remember(tags, sourceTag.id) { TagPolicy.mergeTargets(tags, sourceTag.id) }
    var selectedTargetId by rememberSaveable(sourceTag.id) { mutableStateOf<Long?>(null) }
    var error by remember(sourceTag.id) { mutableStateOf<TagsError?>(null) }
    var searchQuery by rememberSaveable(sourceTag.id) { mutableStateOf("") }
    val selectedTarget = targets.firstOrNull { target -> target.id == selectedTargetId }
    val normalizedSearch = TagPolicy.normalizeName(searchQuery)
    val visibleTargets = remember(targets, normalizedSearch) {
        if (normalizedSearch.isEmpty()) {
            targets
        } else {
            targets.filter { target -> target.name.contains(normalizedSearch, ignoreCase = true) }
        }
    }

    AppAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        initialFocus = AlertDialogInitialFocus.DISMISS,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.tags_merge_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Column(modifier = Modifier.imePadding()) {
                Text(
                    text = stringResource(
                        R.string.tags_merge_description_format,
                        sourceTag.name,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Spacer(Modifier.height(Spacing.s12))
                if (targets.isEmpty()) {
                    Text(
                        text = stringResource(R.string.tags_merge_target_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textTertiary,
                    )
                } else {
                    AppOutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !busy,
                        label = stringResource(R.string.tags_merge_search_label),
                        placeholder = stringResource(R.string.tags_merge_search_placeholder),
                        shape = MaterialTheme.shapes.small,
                        textStyle = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(Spacing.s8))
                    if (visibleTargets.isEmpty()) {
                        Text(
                            text = stringResource(R.string.tags_merge_search_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.textTertiary,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = Spacing.s176)
                            .verticalScroll(rememberScrollState())
                            .selectableGroup(),
                    ) {
                        visibleTargets.forEach { target ->
                            val selected = target.id == selectedTargetId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Spacing.s48)
                                    .selectable(
                                        selected = selected,
                                        enabled = !busy,
                                        role = Role.RadioButton,
                                        onClick = {
                                            selectedTargetId = target.id
                                            error = null
                                        },
                                    )
                                    .padding(vertical = Spacing.s4),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = null,
                                    enabled = !busy,
                                    colors = appRadioButtonColors(),
                                )
                                Spacer(Modifier.width(Spacing.s12))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = target.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (busy) appColors.textTertiary else appColors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(AppSpacing.tightGap))
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.tags_media_count_format,
                                            target.mediaCount,
                                            target.mediaCount,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = appColors.textTertiary,
                                    )
                                }
                            }
                        }
                    }
                }
                val errorText = when (val currentError = error) {
                    null -> null
                    else -> tagsErrorMessage(currentError)
                }
                if (errorText != null) {
                    AppStatusMessage(
                        text = errorText,
                        severity = AppMessageSeverity.ERROR,
                        modifier = Modifier.padding(top = Spacing.s4),
                    )
                }
            }
        },
        confirmButton = {
            AppTextButton(
                onClick = {
                    val target = selectedTarget ?: return@AppTextButton
                    onMerge(sourceTag.id, target.id, target.name) { resultError ->
                        if (resultError == null) onDismiss() else error = resultError
                    }
                },
                enabled = !busy && selectedTarget != null,
            ) {
                Text(
                    text = if (busy) {
                        stringResource(R.string.tags_merging)
                    } else {
                        stringResource(R.string.tags_merge)
                    },
                    color = if (!busy && selectedTarget != null) {
                        appColors.accent
                    } else {
                        appColors.textTertiary
                    },
                )
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss, enabled = !busy) {
                Text(
                    stringResource(R.string.tags_cancel),
                    color = appColors.textSecondary,
                )
            }
        },
    )
}

@Composable
private fun DeleteTagDialog(
    tag: TagSummary,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AppAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        initialFocus = AlertDialogInitialFocus.DISMISS,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.tags_delete_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = stringResource(
                    R.string.tags_delete_dialog_message_format,
                    tag.name,
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(onClick = onConfirm, enabled = !busy) {
                Text(
                    text = stringResource(R.string.tags_delete),
                    color = appColors.error,
                )
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss, enabled = !busy) {
                Text(
                    stringResource(R.string.tags_cancel),
                    color = appColors.textSecondary,
                )
            }
        },
    )
}
