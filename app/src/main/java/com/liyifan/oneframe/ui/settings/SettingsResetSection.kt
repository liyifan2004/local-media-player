/*
[INPUT]: 依赖 Compose Material3（AlertDialog、MaterialTheme、SnackbarHostState、Surface、Text、TextButton）、foundation（BorderStroke、布局）、runtime（Composable、mutableStateOf、remember、rememberCoroutineScope、getValue/setValue）、semantics（LiveRegionMode、liveRegion、semantics、stateDescription）、ui.text.font.FontWeight；依赖 kotlinx.coroutines（CancellationException、Dispatchers、launch、withContext）；依赖 data.AppSettingsRepository、ui.theme（AppSpacing、Spacing、appColors）与同包 SettingLabel
[OUTPUT]: 导出 SettingsResetUiState、SettingsResetControls、rememberSettingsResetControls、SettingsResetSection 与 SettingsResetConfirmDialog 可组合函数
[POS]: ui/settings 的恢复默认设置交互层。rememberSettingsResetControls 持有确认弹窗与进行中状态，确认后在 IO 协程调用 AppSettingsRepository.resetToDefaults，成功或失败经 Snackbar 提示；SettingsResetSection 渲染说明与错误色描边 48dp 按钮，SettingsResetConfirmDialog 提供不可撤销警告与错误色确认按钮，进行中禁用防重复。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
                val message = if (success) RESET_SUCCESS_MESSAGE else RESET_FAILURE_MESSAGE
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
            title = "恢复默认设置",
            subtitle = "重置主题、播放、字幕、均衡器与手势等全部设置；不会影响媒体库和播放进度",
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        Surface(
            onClick = onRequestReset,
            enabled = !state.resetting && !state.confirming,
            shape = MaterialTheme.shapes.small,
            color = appColors.surfaceElevated,
            contentColor = if (state.resetting) appColors.textTertiary else appColors.error,
            border = BorderStroke(
                1.dp,
                if (state.resetting) appColors.outline else appColors.error,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .semantics {
                    if (state.resetting) stateDescription = "正在恢复默认设置"
                },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.s20),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.resetting) "正在恢复…" else "恢复默认设置",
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
    AlertDialog(
        onDismissRequest = { if (!resetting) onDismiss() },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = "恢复默认设置？",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        text = {
            Text(
                text = "将重置所有设置项为默认值，包括主题、字体、播放、字幕、均衡器、手势与屏幕方向等。\n\n媒体库、播放进度、收藏、标签与缩略图缓存不会受影响。此操作不可撤销。",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !resetting,
                modifier = Modifier.semantics {
                    if (resetting) stateDescription = "正在恢复默认设置"
                },
            ) {
                Text(
                    text = if (resetting) "正在恢复…" else "恢复默认",
                    color = if (resetting) appColors.textTertiary else appColors.error,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !resetting) {
                Text("取消", color = appColors.textSecondary)
            }
        },
    )
}

private const val RESET_SUCCESS_MESSAGE = "已恢复默认设置"
private const val RESET_FAILURE_MESSAGE = "恢复默认设置失败，请重试"
