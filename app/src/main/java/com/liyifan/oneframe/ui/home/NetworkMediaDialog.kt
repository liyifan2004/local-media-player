/*
[INPUT]: 依赖 Compose foundation（布局、clickable、verticalScroll、imePadding、键盘选项/动作）、Material3（BottomSheetDefaults、ModalBottomSheet、rememberModalBottomSheetState、Icon、OutlinedTextField、OutlinedTextFieldDefaults、Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppFocusIconButton、AppTextButton、AppPrimaryButton、appSheetWindowInsets、AppStatusMessage）、图标（AppIcons.Edit/Star/StarBorder/DeleteOutline）、runtime（含 withFrameNanos）、focus、semantics、ui.platform.LocalContext、ui.res.stringResource 与 R.string.home_network_* 资源；依赖 domain（NetworkMediaPolicy、NetworkUrlError、MediaType）、ui.theme（appColors、AppSpacing、Spacing）、同包 NetworkMediaHistoryPolicy/SharedPreferencesNetworkMediaHistoryStore
[OUTPUT]: 导出 internal 可组合 NetworkMediaDialog、internal networkUrlErrorMessage、internal networkUrlErrorMessageRes
[POS]: ui/home 的网络媒体入口底部弹层。主表单与历史列表使用 ModalBottomSheet（IME 避让 + 正文整体滚动，历史列表用外层 Column 滚动而不嵌套限高），标题回退经字符串资源本地化；输入框校验错误以 error 语义关联字段，仅无历史时自动聚焦；历史播放行带 Role.Button 与播放 onClickLabel，支持编辑链接/标题、收藏/删除与清空最近确认；列表显示 10/20 条上限说明，收藏或保存达到上限时内联/Toast 提示；清空确认与编辑弹窗经 AppAlertDialog。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.NetworkMediaPolicy
import com.liyifan.oneframe.domain.NetworkUrlError
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.components.appSheetWindowInsets
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder

@Composable
internal fun networkUrlErrorMessage(error: NetworkUrlError): String =
    stringResource(networkUrlErrorMessageRes(error))

@StringRes
internal fun networkUrlErrorMessageRes(error: NetworkUrlError): Int = when (error) {
    NetworkUrlError.EMPTY -> R.string.home_network_error_empty
    NetworkUrlError.TOO_LONG -> R.string.home_network_error_too_long
    NetworkUrlError.INVALID_FORMAT -> R.string.home_network_error_invalid_format
    NetworkUrlError.INSECURE_SCHEME -> R.string.home_network_error_insecure_scheme
    NetworkUrlError.UNSUPPORTED_SCHEME -> R.string.home_network_error_unsupported_scheme
    NetworkUrlError.MISSING_HOST -> R.string.home_network_error_missing_host
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NetworkMediaDialog(
    onPlay: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var url by rememberSaveable { mutableStateOf("") }
    val trimmed = url.trim()
    val validation = if (trimmed.isEmpty()) null else NetworkMediaPolicy.validateNetworkUrl(url)
    val errorMessage = validation?.let { networkUrlErrorMessage(it) }
    val canPlay = trimmed.isNotEmpty() && validation == null
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val networkFallbackTitle = stringResource(R.string.media_fallback_network)
    val historyStore = remember(context) {
        SharedPreferencesNetworkMediaHistoryStore(context.applicationContext)
    }
    var entries by remember(historyStore, networkFallbackTitle) {
        mutableStateOf(
            NetworkMediaHistoryPolicy.sortEntries(
                historyStore.load(),
                fallbackTitle = networkFallbackTitle,
            ),
        )
    }
    var limitNotice by remember { mutableStateOf<String?>(null) }
    var showClearRecentConfirm by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<NetworkMediaEntry?>(null) }
    val favoriteLimitNotice = stringResource(R.string.home_network_favorite_limit_reached)
    val notSavedNotice = stringResource(R.string.home_network_not_saved_limit)
    val persistHistory: (List<NetworkMediaEntry>) -> Unit = { updated ->
        entries = updated
        runCatching { historyStore.save(updated) }
    }
    val playUrl: (String, String?, MediaType?) -> Unit = { targetUrl, existingTitle, existingType ->
        val checked = NetworkMediaPolicy.validateNetworkUrl(targetUrl)
        if (checked == null) {
            val normalized = targetUrl.trim()
            val now = System.currentTimeMillis()
            val entry = NetworkMediaEntry(
                url = normalized,
                title = existingTitle?.takeIf { it.isNotBlank() }
                    ?: NetworkMediaPolicy.titleFromUrl(normalized, networkFallbackTitle),
                mediaType = existingType ?: NetworkMediaPolicy.mediaTypeFromUrl(normalized),
                lastUsedAt = now,
            )
            val updatedEntries = NetworkMediaHistoryPolicy.updateRecent(
                entries,
                entry,
                fallbackTitle = networkFallbackTitle,
            )
            persistHistory(updatedEntries)
            val normalizedKey = NetworkMediaHistoryPolicy.urlKey(normalized)
            val saved = updatedEntries.any { item ->
                NetworkMediaHistoryPolicy.urlKey(item.url) == normalizedKey
            }
            if (!saved) {
                Toast.makeText(context, notSavedNotice, Toast.LENGTH_LONG).show()
            }
            onPlay(normalized)
            onDismiss()
        }
    }
    val submit = {
        val checked = NetworkMediaPolicy.validateNetworkUrl(url)
        if (checked == null) {
            playUrl(url.trim(), null, null)
        }
    }
    val hasRecent = entries.any { !it.isFavorite }

    LaunchedEffect(Unit) {
        if (entries.isEmpty()) {
            withFrameNanos { }
            if (runCatching { focusRequester.requestFocus() }.isFailure) {
                withFrameNanos { }
                runCatching { focusRequester.requestFocus() }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = appColors.surface,
        shape = MaterialTheme.shapes.extraLarge,
        dragHandle = { BottomSheetDefaults.DragHandle(color = appColors.controlBorder) },
        contentWindowInsets = { appSheetWindowInsets() },
    ) {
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
            )
            Spacer(Modifier.height(AppSpacing.sheetTitleGap))
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .semantics {
                        if (errorMessage != null) error(errorMessage)
                    },
                singleLine = true,
                isError = errorMessage != null,
                label = {
                    Text(
                        text = stringResource(R.string.home_network_url_accessibility),
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textTertiary,
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(R.string.home_network_dialog_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = appColors.textTertiary,
                    )
                },
                shape = MaterialTheme.shapes.small,
                textStyle = MaterialTheme.typography.bodyMedium,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (canPlay) {
                            submit()
                            focusManager.clearFocus()
                        }
                    },
                ),
                colors = OutlinedTextFieldDefaults.colors(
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
                    focusedPlaceholderColor = appColors.textTertiary,
                    unfocusedPlaceholderColor = appColors.textTertiary,
                ),
            )
            if (errorMessage != null) {
                AppStatusMessage(
                    text = errorMessage,
                    severity = AppMessageSeverity.ERROR,
                    modifier = Modifier.padding(top = Spacing.s4),
                )
            }
            Spacer(Modifier.height(Spacing.s8))
            Text(
                text = stringResource(R.string.home_network_dialog_helper),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
            Spacer(Modifier.height(Spacing.s12))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppTextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = Spacing.s48),
                ) {
                    Text(
                        text = stringResource(R.string.home_cancel),
                        style = MaterialTheme.typography.labelLarge,
                        color = appColors.textSecondary,
                    )
                }
                Spacer(Modifier.width(Spacing.s8))
                AppPrimaryButton(
                    text = stringResource(R.string.home_play_action),
                    onClick = submit,
                    enabled = canPlay,
                )
            }
            Spacer(Modifier.height(Spacing.s12))
            if (entries.isEmpty()) {
                Text(
                    text = stringResource(R.string.home_network_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.home_network_history_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = appColors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (hasRecent) {
                        AppTextButton(
                            onClick = { showClearRecentConfirm = true },
                            modifier = Modifier.heightIn(min = Spacing.s48),
                        ) {
                            Text(
                                text = stringResource(R.string.home_network_clear_recent),
                                style = MaterialTheme.typography.labelMedium,
                                color = appColors.textSecondary,
                            )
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
                Column(modifier = Modifier.fillMaxWidth()) {
                    entries.forEach { entry ->
                        NetworkMediaHistoryRow(
                            entry = entry,
                            onPlay = { playUrl(entry.url, entry.title, entry.mediaType) },
                            onToggleFavorite = {
                                val entryKey = NetworkMediaHistoryPolicy.urlKey(entry.url)
                                val wasFavorite = entries.firstOrNull {
                                    NetworkMediaHistoryPolicy.urlKey(it.url) == entryKey
                                }?.isFavorite == true
                                val updated = NetworkMediaHistoryPolicy.toggleFavorite(
                                    entries,
                                    entry.url,
                                    fallbackTitle = networkFallbackTitle,
                                )
                                persistHistory(updated)
                                val nowFavorite = updated.any {
                                    NetworkMediaHistoryPolicy.urlKey(it.url) == entryKey &&
                                        it.isFavorite
                                }
                                limitNotice = if (!wasFavorite && !nowFavorite) {
                                    favoriteLimitNotice
                                } else {
                                    null
                                }
                            },
                            onEdit = { editingEntry = entry },
                            onRemove = {
                                persistHistory(
                                    NetworkMediaHistoryPolicy.removeEntry(entries, entry.url),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
    if (showClearRecentConfirm) {
        AppAlertDialog(
            onDismissRequest = { showClearRecentConfirm = false },
            initialFocus = AlertDialogInitialFocus.DISMISS,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.home_network_clear_recent_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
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
                        limitNotice = null
                        persistHistory(
                            NetworkMediaHistoryPolicy.clearRecentKeepFavorites(entries),
                        )
                    },
                    modifier = Modifier.heightIn(min = Spacing.s48),
                ) {
                    Text(
                        text = stringResource(R.string.home_network_clear_recent),
                        style = MaterialTheme.typography.labelLarge,
                        color = appColors.accent,
                    )
                }
            },
            dismissButton = {
                AppTextButton(
                    onClick = { showClearRecentConfirm = false },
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
    editingEntry?.let { original ->
        var editUrl by rememberSaveable(original.url) { mutableStateOf(original.url) }
        var editTitle by rememberSaveable(original.url) { mutableStateOf(original.title) }
        var editError by remember(original.url) { mutableStateOf<String?>(null) }
        val editUrlValidation = NetworkMediaPolicy.validateNetworkUrl(editUrl)
        val editUrlError = editUrlValidation?.let { networkUrlErrorMessage(it) }
        val canSaveEdit = editUrl.isNotBlank() && editUrlValidation == null
        val editFieldColors = OutlinedTextFieldDefaults.colors(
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
            focusedPlaceholderColor = appColors.textTertiary,
            unfocusedPlaceholderColor = appColors.textTertiary,
        )
        AppAlertDialog(
            onDismissRequest = { editingEntry = null },
            initialFocus = AlertDialogInitialFocus.NONE,
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = appColors.surfaceElevated,
            titleContentColor = appColors.textPrimary,
            textContentColor = appColors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.home_network_edit_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = {
                            editTitle = it
                            editError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = {
                            Text(
                                text = stringResource(R.string.home_network_edit_title_label),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        shape = MaterialTheme.shapes.small,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        colors = editFieldColors,
                    )
                    Spacer(Modifier.height(Spacing.s8))
                    OutlinedTextField(
                        value = editUrl,
                        onValueChange = {
                            editUrl = it
                            editError = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                val message = editError ?: editUrlError
                                if (message != null) error(message)
                            },
                        singleLine = true,
                        isError = editUrlError != null || editError != null,
                        label = {
                            Text(
                                text = stringResource(R.string.home_network_edit_url_label),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        shape = MaterialTheme.shapes.small,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                        colors = editFieldColors,
                    )
                    val shownError = editError ?: editUrlError
                    if (shownError != null) {
                        AppStatusMessage(
                            text = shownError,
                            severity = AppMessageSeverity.ERROR,
                            modifier = Modifier.padding(top = Spacing.s4),
                        )
                    }
                }
            },
            confirmButton = {
                AppTextButton(
                    onClick = {
                        val updated = NetworkMediaHistoryPolicy.updateEntry(
                            entries = entries,
                            originalUrl = original.url,
                            newUrl = editUrl,
                            newTitle = editTitle,
                            fallbackTitle = networkFallbackTitle,
                        )
                        if (updated == null) {
                            editError = context.getString(R.string.home_network_edit_invalid)
                        } else {
                            persistHistory(updated)
                            limitNotice = null
                            editingEntry = null
                        }
                    },
                    enabled = canSaveEdit,
                    modifier = Modifier.heightIn(min = Spacing.s48),
                ) {
                    Text(
                        text = stringResource(R.string.home_rename_save),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (canSaveEdit) appColors.accent else appColors.textTertiary,
                    )
                }
            },
            dismissButton = {
                AppTextButton(
                    onClick = { editingEntry = null },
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

@Composable
private fun NetworkMediaHistoryRow(
    entry: NetworkMediaEntry,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    val fallbackTitle = stringResource(R.string.media_fallback_network)
    val playLabel = stringResource(R.string.home_play_action)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.s48),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = Spacing.s48)
                .clickable(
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
                    fontWeight = if (entry.isFavorite) FontWeight.SemiBold else FontWeight.Normal,
                )
                Spacer(Modifier.width(Spacing.s4))
                Text(
                    text = entry.title.ifBlank {
                        NetworkMediaPolicy.titleFromUrl(entry.url, fallbackTitle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = appColors.textPrimary,
                    fontWeight = if (entry.isFavorite) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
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
        AppFocusIconButton(
            onClick = onEdit,
            modifier = Modifier.size(Spacing.s48),
        ) {
            Icon(
                imageVector = AppIcons.Edit,
                contentDescription = stringResource(R.string.home_network_edit_entry),
                tint = appColors.textSecondary,
            )
        }
        AppFocusIconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(Spacing.s48),
        ) {
            Icon(
                imageVector = if (entry.isFavorite) AppIcons.Star else AppIcons.StarBorder,
                contentDescription = stringResource(
                    if (entry.isFavorite) R.string.home_network_unfavorite else R.string.home_network_favorite,
                ),
                tint = if (entry.isFavorite) appColors.accent else appColors.textSecondary,
            )
        }
        AppFocusIconButton(
            onClick = onRemove,
            modifier = Modifier.size(Spacing.s48),
        ) {
            Icon(
                imageVector = AppIcons.DeleteOutline,
                contentDescription = stringResource(R.string.home_network_remove_entry),
                tint = appColors.textSecondary,
            )
        }
    }
}
