/*
[INPUT]: 依赖 Compose foundation（布局、clickable、verticalScroll、键盘选项/动作）、Material3（Icon、OutlinedTextField、Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppFocusIconButton、AppTextButton）、图标（AppIcons.Star/StarBorder/DeleteOutline）、runtime、focus、semantics、ui.platform.LocalContext、ui.res.stringResource 与 R.string.home_network_* 首页字符串资源；依赖 domain（NetworkMediaPolicy、NetworkUrlError、MediaType）；依赖 ui.theme（appColors、Spacing）；依赖同包 NetworkMediaHistoryPolicy、SharedPreferencesNetworkMediaHistoryStore；焦点控件复用 ui.components 的 AppFocusIconButton、AppTextButton
[OUTPUT]: 导出 internal 可组合 NetworkMediaDialog、internal networkUrlErrorMessage、internal networkUrlErrorMessageRes
[POS]: ui/home 的网络媒体入口弹窗。标题回退经字符串资源 media_fallback_network 本地化。输入 HTTPS 媒体直链，实时按 NetworkMediaPolicy 校验并内联展示资源化错误；合法提交或点击历史条目时先置顶写入最近记录并持久化，再经回调返回链接并关闭；输入框下方展示收藏置顶、最近倒序的可滚动记录列表，提供 48dp 直接播放行、收藏星标、删除与仅清空非收藏的「清空最近」；弹窗经 AppAlertDialog（NONE 保留输入框焦点）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.contentDescription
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
import com.liyifan.oneframe.ui.components.AppStatusMessage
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

@Composable
internal fun NetworkMediaDialog(
    onPlay: (String) -> Unit,
    onDismiss: () -> Unit,
) {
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
            persistHistory(
                NetworkMediaHistoryPolicy.updateRecent(
                    entries,
                    entry,
                    fallbackTitle = networkFallbackTitle,
                ),
            )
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
        runCatching { focusRequester.requestFocus() }
    }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.NONE,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.home_network_dialog_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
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
                                onClick = {
                                    persistHistory(
                                        NetworkMediaHistoryPolicy.clearRecentKeepFavorites(entries),
                                    )
                                },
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = Spacing.s176)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        entries.forEach { entry ->
                            NetworkMediaHistoryRow(
                                entry = entry,
                                onPlay = { playUrl(entry.url, entry.title, entry.mediaType) },
                                onToggleFavorite = {
                                    persistHistory(
                                        NetworkMediaHistoryPolicy.toggleFavorite(
                                            entries,
                                            entry.url,
                                            fallbackTitle = networkFallbackTitle,
                                        ),
                                    )
                                },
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
        },
        confirmButton = {
            AppTextButton(
                onClick = submit,
                enabled = canPlay,
                modifier = Modifier.heightIn(min = Spacing.s48),
            ) {
                Text(
                    text = stringResource(R.string.home_play_action),
                    color = if (canPlay) appColors.accent else appColors.textTertiary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Spacing.s48),
            ) {
                Text(
                    text = stringResource(R.string.home_cancel),
                    color = appColors.textSecondary,
                )
            }
        },
    )
}

@Composable
private fun NetworkMediaHistoryRow(
    entry: NetworkMediaEntry,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemove: () -> Unit,
) {
    val fallbackTitle = stringResource(R.string.media_fallback_network)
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
                .clickable(onClick = onPlay)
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
