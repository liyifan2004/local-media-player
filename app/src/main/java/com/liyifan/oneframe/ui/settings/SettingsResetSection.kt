/*
[INPUT]: 依赖 Compose Material3（MaterialTheme、SnackbarHostState、Surface、Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTextButton、AppClickableSurface）、foundation（BorderStroke、布局）、runtime（Composable、mutableStateOf、remember、rememberCoroutineScope、getValue/setValue）、ui.platform.LocalContext、ui.res.stringResource 与 R.string 的 settings_* 字符串资源、semantics（LiveRegionMode、liveRegion、semantics、stateDescription）、ui.text.font.FontWeight；依赖 kotlinx.coroutines（CancellationException、Dispatchers、launch、withContext）；依赖 data.AppSettingsRepository、ui.theme（AppComponentTokens、AppSpacing、Spacing、appColors）与同包 SettingLabel；焦点控件复用 ui.components 的 AppTextButton、AppClickableSurface
[OUTPUT]: 导出 SettingsResetUiState、SettingsResetControls、rememberSettingsResetControls、SettingsResetSection 与 SettingsResetConfirmDialog 可组合函数
[POS]: ui/settings 的恢复默认设置交互层。rememberSettingsResetControls 持有确认弹窗与进行中状态，确认后在 IO 协程调用 AppSettingsRepository.resetToDefaults，成功或失败经资源化 Snackbar 提示；SettingsResetSection 渲染常显说明与错误色描边按钮（heightIn 最小 48dp 随大字号撑高），SettingsResetConfirmDialog 提供不可撤销警告与错误色确认按钮，进行中禁用防重复。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.components.AppClickableSurface
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class SettingsResetUiState(
    val confirming: Boolean = false,
    val resetting: Boolean = false,
)

internal class SettingsResetControls(
    val state: SettingsResetUiState,
    val onRequestReset: () -> Unit,
    val onConfirmReset: () -> Unit,
    val onDismissDialog: () -> Unit,
)

@Composable
internal fun rememberSettingsResetControls(
    repository: AppSettingsRepository,
    snackbarHostState: SnackbarHostState,
): SettingsResetControls {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember(repository) { mutableStateOf(SettingsResetUiState()) }

    val onRequestReset: () -> Unit = {
        if (!state.resetting) {
            state = state.copy(confirming = true)
        }
    }

    val onConfirmReset: () -> Unit = {
        if (!state.resetting) {
            state = state.copy(resetting = true)
            scope.launch {
                val success = try {
                    withContext(Dispatchers.IO) { repository.resetToDefaults() }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    false
                }
                state = state.copy(confirming = false, resetting = false)
                val message = context.getString(
                    if (success) R.string.settings_reset_success else R.string.settings_reset_failure,
                )
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val onDismissDialog: () -> Unit = {
        if (!state.resetting) {
            state = state.copy(confirming = false)
        }
    }

    return SettingsResetControls(
        state = state,
        onRequestReset = onRequestReset,
        onConfirmReset = onConfirmReset,
        onDismissDialog = onDismissDialog,
    )
}

@Composable
internal fun SettingsResetSection(
    state: SettingsResetUiState,
    onRequestReset: () -> Unit,
) {
    Column {
        SettingLabel(
            title = stringResource(R.string.settings_reset_title),
            subtitle = stringResource(R.string.settings_reset_subtitle),
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        val resettingDescription = stringResource(R.string.settings_reset_in_progress_description)
        AppClickableSurface(
            onClick = onRequestReset,
            enabled = !state.resetting && !state.confirming,
            shape = MaterialTheme.shapes.small,
            color = appColors.surfaceElevated,
            contentColor = if (state.resetting) appColors.textTertiary else appColors.error,
            border = BorderStroke(
                1.dp,
                if (state.resetting) appColors.outline else appColors.error,
            ),
            focusCornerRadius = AppComponentTokens.ButtonCornerRadius,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics {
                    if (state.resetting) stateDescription = resettingDescription
                },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.s20, vertical = Spacing.s8),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.resetting) {
                        stringResource(R.string.settings_reset_in_progress)
                    } else {
                        stringResource(R.string.settings_reset_button)
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
internal fun SettingsResetConfirmDialog(
    resetting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val resettingDescription = stringResource(R.string.settings_reset_in_progress_description)
    AppAlertDialog(
        onDismissRequest = { if (!resetting) onDismiss() },
        initialFocus = AlertDialogInitialFocus.DISMISS,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.settings_reset_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        text = {
            Text(
                text = stringResource(R.string.settings_reset_dialog_message),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                enabled = !resetting,
                modifier = Modifier.semantics {
                    if (resetting) stateDescription = resettingDescription
                },
            ) {
                Text(
                    text = if (resetting) {
                        stringResource(R.string.settings_reset_in_progress)
                    } else {
                        stringResource(R.string.settings_reset_confirm)
                    },
                    color = if (resetting) appColors.textTertiary else appColors.error,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss, enabled = !resetting) {
                Text(stringResource(R.string.settings_cancel), color = appColors.textSecondary)
            }
        },
    )
}
