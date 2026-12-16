/*
[INPUT]: 依赖 Compose foundation（BorderStroke、selectable、selectableGroup、verticalScroll、rememberScrollState、布局、LazyColumn）、Material3（AlertDialog、Icon、IconButton、MaterialTheme、OutlinedTextField、OutlinedTextFieldDefaults、RadioButton、Scaffold、SnackbarHost、SnackbarHostState、Surface、Text、TextButton）、图标（Edit、DeleteOutline、Merge、Sell）、semantics（liveRegion、Role）、lifecycle-runtime-compose；依赖同包 TagsViewModel；依赖 ui.components（AppTopBar、AppPrimaryButton、EmptyState）、ui.theme、domain（TagPolicy、TagSummary）
[OUTPUT]: 导出 TagsRoute 可组合函数；文件内私有 TagsScreen、TagRow、EditTagDialog、MergeTagDialog、DeleteTagDialog 与 tagFieldColors
[POS]: ui/tags 的标签管理页入口与界面。TagsRoute 收集标签列表、忙碌态与消息并展示 Snackbar；TagsScreen 组装顶栏、新建输入与按钮（带内联校验错误）、空态或标签列表（每行媒体数、48dp 编辑与删除按钮），并承接重命名、合并与删除确认弹窗；编辑弹窗提供 48dp「合并到其他标签…」入口，合并弹窗列出排除来源自身的目标标签单选列表（48dp 触达、RadioButton 语义）并说明合并行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.tags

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun TagsRoute(
    viewModel: TagsViewModel,
    onBack: () -> Unit,
) {
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.consumeMessage()
    }

    TagsScreen(
        tags = tags,
        busy = busy,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onCreateTag = viewModel::createTag,
        onRenameTag = viewModel::renameTag,
        onDeleteTag = viewModel::deleteTag,
        onMergeTags = viewModel::mergeTags,
    )
}

@Composable
private fun TagsScreen(
    tags: List<TagSummary>,
    busy: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onCreateTag: (String, (String?) -> Unit) -> Unit,
    onRenameTag: (Long, String, (String?) -> Unit) -> Unit,
    onDeleteTag: (Long) -> Unit,
    onMergeTags: (Long, Long, String, (String?) -> Unit) -> Unit,
) {
    var newTagName by rememberSaveable { mutableStateOf("") }
    var createError by remember { mutableStateOf<String?>(null) }
    var editingTag by remember { mutableStateOf<TagSummary?>(null) }
    var mergingTag by remember { mutableStateOf<TagSummary?>(null) }
    var deletingTag by remember { mutableStateOf<TagSummary?>(null) }
    val focusManager = LocalFocusManager.current

    Scaffold(
        containerColor = appColors.background,
        topBar = {
            AppTopBar(
                title = "标签管理",
                subtitle = if (tags.isEmpty()) null else "共 ${tags.size} 个标签",
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = AppSpacing.screenHorizontal),
        ) {
            Spacer(Modifier.height(AppSpacing.screenTop))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = {
                        newTagName = it
                        createError = null
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    enabled = !busy,
                    placeholder = {
                        Text(
                            text = "输入新标签名称",
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textTertiary,
                        )
                    },
                    isError = createError != null,
                    shape = MaterialTheme.shapes.small,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = tagFieldColors(),
                )
                AppPrimaryButton(
                    text = "新建",
                    onClick = {
                        onCreateTag(newTagName) { error ->
                            if (error == null) {
                                newTagName = ""
                                createError = null
                                focusManager.clearFocus()
                            } else {
                                createError = error
                            }
                        }
                    },
                    loading = busy,
                    enabled = !busy,
                )
            }
            if (createError != null) {
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = createError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (tags.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.Sell,
                        title = "还没有标签",
                        description = "在上方输入名称创建标签，之后可在目录多选中为媒体添加或移除标签。",
                    )
                }
            } else {
                Spacer(Modifier.height(Spacing.s16))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = AppSpacing.screenBottom),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                ) {
                    items(items = tags, key = { tag -> tag.id }) { tag ->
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

@Composable
private fun TagRow(
    tag: TagSummary,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(
                start = Spacing.s16,
                end = Spacing.s4,
                top = Spacing.s8,
                bottom = Spacing.s8,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tag.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(AppSpacing.tightGap))
                Text(
                    text = "${tag.mediaCount} 个媒体",
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
            IconButton(onClick = onEdit, enabled = enabled) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "编辑标签 ${tag.name}",
                    tint = if (enabled) appColors.textSecondary else appColors.textTertiary,
                )
            }
            IconButton(onClick = onDelete, enabled = enabled) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "删除标签 ${tag.name}",
                    tint = if (enabled) appColors.error else appColors.textTertiary,
                )
            }
        }
    }
}

@Composable
private fun EditTagDialog(
    tag: TagSummary,
    busy: Boolean,
    onDismiss: () -> Unit,
    onRename: (Long, String, (String?) -> Unit) -> Unit,
    onMerge: () -> Unit,
) {
    var name by remember(tag.id) { mutableStateOf(tag.name) }
    var error by remember(tag.id) { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = "编辑标签",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !busy,
                    placeholder = {
                        Text(
                            text = "标签名称",
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textTertiary,
                        )
                    },
                    isError = error != null,
                    shape = MaterialTheme.shapes.small,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = tagFieldColors(),
                )
                if (error != null) {
                    Spacer(Modifier.height(Spacing.s4))
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                Spacer(Modifier.height(Spacing.s8))
                TextButton(
                    onClick = onMerge,
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Merge,
                        contentDescription = null,
                        tint = if (busy) appColors.textTertiary else appColors.accent,
                    )
                    Spacer(Modifier.width(Spacing.s8))
                    Text(
                        text = "合并到其他标签…",
                        color = if (busy) appColors.textTertiary else appColors.accent,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onRename(tag.id, name) { resultError ->
                        if (resultError == null) onDismiss() else error = resultError
                    }
                },
                enabled = !busy,
            ) {
                Text(
                    text = "保存",
                    color = if (busy) appColors.textTertiary else appColors.accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text("取消", color = appColors.textSecondary)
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
    onMerge: (Long, Long, String, (String?) -> Unit) -> Unit,
) {
    val targets = remember(tags, sourceTag.id) { TagPolicy.mergeTargets(tags, sourceTag.id) }
    var selectedTargetId by rememberSaveable(sourceTag.id) { mutableStateOf<Long?>(null) }
    var error by remember(sourceTag.id) { mutableStateOf<String?>(null) }
    val selectedTarget = targets.firstOrNull { target -> target.id == selectedTargetId }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = "合并标签",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        text = {
            Column {
                Text(
                    text = TagPolicy.mergeDescription(sourceTag.name),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Spacer(Modifier.height(Spacing.s12))
                if (targets.isEmpty()) {
                    Text(
                        text = "没有可合并的目标标签",
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textTertiary,
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = Spacing.s176)
                            .verticalScroll(rememberScrollState())
                            .selectableGroup(),
                    ) {
                        targets.forEach { target ->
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
                                        text = "${target.mediaCount} 个媒体",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = appColors.textTertiary,
                                    )
                                }
                            }
                        }
                    }
                }
                if (error != null) {
                    Spacer(Modifier.height(Spacing.s4))
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val target = selectedTarget ?: return@TextButton
                    onMerge(sourceTag.id, target.id, target.name) { resultError ->
                        if (resultError == null) onDismiss() else error = resultError
                    }
                },
                enabled = !busy && selectedTarget != null,
            ) {
                Text(
                    text = if (busy) "合并中…" else "合并",
                    color = if (!busy && selectedTarget != null) {
                        appColors.accent
                    } else {
                        appColors.textTertiary
                    },
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text("取消", color = appColors.textSecondary)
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
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = "删除标签？",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        text = {
            Text(
                text = "会从所有媒体上移除「${tag.name}」标签，不会删除媒体。",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !busy) {
                Text("删除", color = appColors.error, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text("取消", color = appColors.textSecondary)
            }
        },
    )
}

@Composable
private fun tagFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = appColors.textPrimary,
    unfocusedTextColor = appColors.textPrimary,
    errorTextColor = appColors.textPrimary,
    focusedContainerColor = appColors.surfaceElevated,
    unfocusedContainerColor = appColors.surfaceElevated,
    errorContainerColor = appColors.surfaceElevated,
    focusedBorderColor = appColors.accent,
    unfocusedBorderColor = appColors.borderSubtle,
    errorBorderColor = appColors.error,
    cursorColor = appColors.accent,
    errorCursorColor = appColors.error,
    focusedPlaceholderColor = appColors.textTertiary,
    unfocusedPlaceholderColor = appColors.textTertiary,
)
