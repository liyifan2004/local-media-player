/*
[INPUT]: 依赖 Compose Material3（AlertDialog、MaterialTheme、SnackbarHostState、Text、TextButton）、foundation/layout、runtime（Composable、mutableStateOf、remember、rememberCoroutineScope、getValue/setValue）、semantics（LiveRegionMode、liveRegion、semantics、stateDescription）、ui.text.font.FontWeight；依赖 kotlinx.coroutines（CancellationException、Dispatchers、launch、withContext）；依赖 data（MediaRepository、MissingMediaScanResult）；依赖 ui.components.AppSecondaryButton、ui.theme（AppSpacing、appColors）与同包 SettingLabel、失效媒体文案纯函数
[OUTPUT]: 导出 MissingMediaUiState、MissingMediaControls、rememberMissingMediaControls、MissingMediaSection 与 MissingMediaConfirmDialog 可组合函数
[POS]: ui/settings 的失效媒体清理交互层。rememberMissingMediaControls 在 IO 协程调用 MediaRepository.findMissingMediaIds，扫描无失效经 Snackbar 与 liveRegion 状态文案反馈，发现失效时本地持有 pendingMissing 弹出确认弹窗（防重复弹出），确认后在 IO 协程调用 removeMediaByIds 并提示清理结果；未注入 MediaRepository 时返回 null 由 SettingsScreen 隐藏卡片。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.MissingMediaScanResult
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class MissingMediaUiState(
    val scanning: Boolean = false,
    val removing: Boolean = false,
    val pendingMissing: MissingMediaScanResult? = null,
    val statusMessage: String? = null,
)

internal class MissingMediaControls(
    val state: MissingMediaUiState,
    val onScan: () -> Unit,
    val onConfirmRemove: () -> Unit,
    val onDismissDialog: () -> Unit,
)

@Composable
internal fun rememberMissingMediaControls(
    mediaRepository: MediaRepository?,
    snackbarHostState: SnackbarHostState,
): MissingMediaControls? {
    val scope = rememberCoroutineScope()
    var state by remember(mediaRepository) { mutableStateOf(MissingMediaUiState()) }

    val onScan: () -> Unit = {
        val target = mediaRepository
        if (target != null && !state.scanning && !state.removing) {
            state = state.copy(scanning = true)
            scope.launch {
                val result = try {
                    withContext(Dispatchers.IO) { target.findMissingMediaIds() }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
                if (result == null) {
                    state = state.copy(
                        scanning = false,
                        statusMessage = MISSING_MEDIA_SCAN_FAILURE_MESSAGE,
                    )
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(MISSING_MEDIA_SCAN_FAILURE_MESSAGE)
                } else if (!result.aborted && result.missingIds.isNotEmpty()) {
                    state = state.copy(
                        scanning = false,
                        pendingMissing = result,
                        statusMessage = null,
                    )
                } else {
                    val message = formatMissingMediaScanMessage(result)
                    state = state.copy(
                        scanning = false,
                        statusMessage = message,
                    )
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    val onConfirmRemove: () -> Unit = {
        val target = mediaRepository
        val pending = state.pendingMissing
        if (target != null && pending != null && !state.removing) {
            state = state.copy(removing = true)
            scope.launch {
                val outcome = try {
                    withContext(Dispatchers.IO) { target.removeMediaByIds(pending.missingIds) }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
                if (outcome == null) {
                    state = state.copy(
                        removing = false,
                        pendingMissing = null,
                        statusMessage = MISSING_MEDIA_REMOVE_FAILURE_MESSAGE,
                    )
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(MISSING_MEDIA_REMOVE_FAILURE_MESSAGE)
                } else {
                    val message = formatMissingMediaRemovalMessage(
                        removedCount = outcome.removedCount,
                        missingCount = outcome.missingCount,
                        unknownCount = pending.unknownCount,
                    )
                    state = state.copy(
                        removing = false,
                        pendingMissing = null,
                        statusMessage = message,
                    )
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    val onDismissDialog: () -> Unit = {
        if (!state.removing) {
            state = state.copy(pendingMissing = null)
        }
    }

    if (mediaRepository == null) return null
    return MissingMediaControls(
        state = state,
        onScan = onScan,
        onConfirmRemove = onConfirmRemove,
        onDismissDialog = onDismissDialog,
    )
}

@Composable
internal fun MissingMediaSection(
    state: MissingMediaUiState,
    onScan: () -> Unit,
) {
    Column {
        SettingLabel(
            title = "清理失效媒体",
            subtitle = "检查原始文件已被删除或移动的媒体条目；仅移除应用内记录，不删除设备上的任何文件",
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        val status = state.statusMessage
        if (status != null) {
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.textSecondary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        }
        AppSecondaryButton(
            text = if (state.scanning) "正在检查…" else "检查失效媒体",
            onClick = onScan,
            enabled = !state.scanning && !state.removing,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    when {
                        state.scanning -> stateDescription = "正在检查失效媒体"
                        state.removing -> stateDescription = "正在移除失效条目"
                    }
                },
        )
    }
}

@Composable
internal fun MissingMediaConfirmDialog(
    missingCount: Int,
    unknownCount: Int,
    removing: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!removing) onDismiss() },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = formatMissingMediaDialogTitle(missingCount),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = formatMissingMediaDialogMessage(unknownCount),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !removing,
                modifier = Modifier.semantics {
                    if (removing) stateDescription = "正在移除失效条目"
                },
            ) {
                Text(
                    text = if (removing) "正在移除…" else "移除失效条目",
                    color = if (removing) appColors.textTertiary else appColors.error,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !removing) {
                Text("取消", color = appColors.textSecondary)
            }
        },
    )
}
