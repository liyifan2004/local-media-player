/*
[INPUT]: 依赖 Compose foundation（BorderStroke、布局、键盘选项/动作）、Material3（Icon、IconButton、MaterialTheme、OutlinedTextField、OutlinedTextFieldDefaults、Surface、Text、TextFieldColors）、图标（Close、Search、SearchOff、Edit、DeleteOutline）、focus、platform（LocalFocusManager、LocalSoftwareKeyboardController）、semantics、ui.res.stringResource 与 R.string 的 tags_* 字符串资源、ui.components（AppPrimaryButton、EmptyState）、ui.theme（AppSpacing、Spacing、appColors）、domain（TagPolicy、TagSummary）；焦点控件复用 ui.components 的 AppFocusIconButton
[OUTPUT]: 导出内部 TagRow（标签行）、TagsSearchField（带持久可见标签与可访问名称的标签搜索输入框）、TagsSearchEmptyState（无匹配空态）与 tagFieldColors（标签输入框配色，含 focused/unfocused/error label 配色）
[POS]: ui/tags 的展示组件层。TagsScreen 渲染标签搜索框、无匹配搜索空态与标签卡片行，仅接收状态与回调；搜索框用持久 label「搜索标签」与占位提示「输入标签名称」提供可访问名称；全部可见文案经 tags_* 中英资源渲染；tagFieldColors 同时供新建输入框与编辑弹窗复用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.tags

import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.EmptyState
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder

@Composable
internal fun TagsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        label = {
            Text(
                text = stringResource(R.string.tags_search_placeholder),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        placeholder = {
            Text(
                text = stringResource(R.string.tags_search_placeholder_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.textTertiary,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = AppIcons.Search,
                contentDescription = null,
                tint = appColors.textTertiary,
                modifier = Modifier.size(AppIconSize.s20),
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                AppFocusIconButton(onClick = onClearQuery) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = stringResource(R.string.tags_clear_search),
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
                focusManager.clearFocus()
                keyboardController?.hide()
            },
        ),
        colors = tagFieldColors(),
    )
}

@Composable
internal fun TagsSearchEmptyState(
    query: String,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            icon = AppIcons.SearchOff,
            title = stringResource(R.string.tags_search_empty_title),
            description = stringResource(
                R.string.tags_search_empty_description_format,
                TagPolicy.normalizeName(query),
            ),
            action = {
                AppPrimaryButton(
                    text = stringResource(R.string.tags_clear_search),
                    onClick = onClearSearch,
                )
            },
        )
    }
}

@Composable
internal fun TagRow(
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
                    text = stringResource(R.string.tags_media_count_format, tag.mediaCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
            AppFocusIconButton(onClick = onEdit, enabled = enabled) {
                Icon(
                    imageVector = AppIcons.Edit,
                    contentDescription = stringResource(
                        R.string.tags_edit_content_description_format,
                        tag.name,
                    ),
                    tint = if (enabled) appColors.textSecondary else appColors.textTertiary,
                )
            }
            AppFocusIconButton(onClick = onDelete, enabled = enabled) {
                Icon(
                    imageVector = AppIcons.DeleteOutline,
                    contentDescription = stringResource(
                        R.string.tags_delete_content_description_format,
                        tag.name,
                    ),
                    tint = if (enabled) appColors.error else appColors.textTertiary,
                )
            }
        }
    }
}

@Composable
internal fun tagFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = appColors.textPrimary,
    unfocusedTextColor = appColors.textPrimary,
    errorTextColor = appColors.textPrimary,
    focusedContainerColor = appColors.surfaceElevated,
    unfocusedContainerColor = appColors.surfaceElevated,
    errorContainerColor = appColors.surfaceElevated,
    focusedBorderColor = appColors.accent,
    unfocusedBorderColor = appColors.controlBorder,
    errorBorderColor = appColors.error,
    cursorColor = appColors.accent,
    errorCursorColor = appColors.error,
    focusedLabelColor = appColors.textSecondary,
    unfocusedLabelColor = appColors.textTertiary,
    errorLabelColor = appColors.error,
    focusedPlaceholderColor = appColors.textTertiary,
    unfocusedPlaceholderColor = appColors.textTertiary,
)
