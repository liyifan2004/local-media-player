/*
[INPUT]: 依赖 Compose Material3（MaterialTheme、SnackbarHostState、Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTextButton）、foundation（BorderStroke、PaddingValues、布局）、runtime（Composable、mutableStateOf、remember、rememberCoroutineScope、getValue/setValue）、ui.platform.LocalContext、ui.res.stringResource 与 R.string 的 settings_* 字符串资源、semantics（LiveRegionMode、liveRegion、semantics、stateDescription）；依赖 kotlinx.coroutines（CancellationException、Dispatchers、launch、withContext）；依赖 data.AppSettingsRepository、ui.theme（AppSpacing、Spacing、appColors）与同包 SettingLabel
[OUTPUT]: 导出 SettingsResetUiState、SettingsResetControls、rememberSettingsResetControls、SettingsResetSection 与 SettingsResetConfirmDialog 可组合函数
[POS]: ui/settings 的恢复默认设置交互层。rememberSettingsResetControls 持有确认弹窗（经 rememberSaveable 旋转保留）与进行中状态，确认后在 IO 协程调用 AppSettingsRepository.resetToDefaults，成功或失败经资源化 Snackbar 提示；SettingsResetSection 复用 AppTextButton 渲染错误色描边危险按钮（禁用态描边 borderSubtle、文字 textTertiary，heightIn 最小 48dp 随大字号撑高，无嵌套卡片 Surface），SettingsResetConfirmDialog 提供标题 heading 语义、不可撤销警告与错误色确认按钮，进行中禁用防重复。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.liyifan.oneframe.ui.theme.AppComponentTokens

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
    var confirming by rememberSaveable(repository) { mutableStateOf(false) }
    var resetting by remember(repository) { mutableStateOf(false) }
    val state = SettingsResetUiState(confirming = confirming, resetting = resetting)

    val onRequestReset: () -> Unit = {
        if (!resetting) {
            confirming = true
        }
    }

    val onConfirmReset: () -> Unit = {
        if (!resetting) {
            resetting = true
            scope.launch {
                val success = try {
                    withContext(Dispatchers.IO) { repository.resetToDefaults() }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    false
                }
                confirming = false
                resetting = false
                val message = context.getString(
                    if (success) R.string.settings_reset_success else R.string.settings_reset_failure,
                )
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val onDismissDialog: () -> Unit = {
        if (!resetting) {
            confirming = false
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
    triggerModifier: Modifier = Modifier,
) {
    Column {
        SettingLabel(
            title = stringResource(R.string.settings_reset_title),
            subtitle = stringResource(R.string.settings_reset_subtitle),
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        val resettingDescription = stringResource(R.string.settings_reset_in_progress_description)
        val resetEnabled = !state.resetting && !state.confirming
        AppTextButton(
            onClick = onRequestReset,
            enabled = resetEnabled,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(
                AppComponentTokens.CardBorderWidth,
                if (resetEnabled) appColors.error else appColors.borderSubtle,
            ),
            contentPadding = PaddingValues(
                horizontal = Spacing.s20,
                vertical = Spacing.s8,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppComponentTokens.TouchTarget)
                .then(triggerModifier)
                .semantics {
                    if (state.resetting) stateDescription = resettingDescription
                },
        ) {
            Text(
                text = if (state.resetting) {
                    stringResource(R.string.settings_reset_in_progress)
                } else {
                    stringResource(R.string.settings_reset_button)
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (resetEnabled) appColors.error else appColors.textTertiary,
            )
        }
    }
}

@Composable
internal fun SettingsResetConfirmDialog(
    resetting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    val resettingDescription = stringResource(R.string.settings_reset_in_progress_description)
    AppAlertDialog(
        onDismissRequest = { if (!resetting) onDismiss() },
        initialFocus = AlertDialogInitialFocus.DISMISS,
        returnFocusRequester = returnFocusRequester,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.settings_reset_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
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
                )
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss, enabled = !resetting) {
                Text(
                    text = stringResource(R.string.settings_cancel),
                    color = if (resetting) appColors.textTertiary else appColors.textSecondary,
                )
            }
        },
    )
}
