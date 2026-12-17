/*
[INPUT]: 依赖 Compose Material3（MaterialTheme、SnackbarHostState、Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppSecondaryButton、AppTextButton）、foundation/layout、runtime（Composable、mutableStateOf、remember、rememberCoroutineScope、getValue/setValue）、ui.platform.LocalContext、ui.res.stringResource 与 R.string 的 settings_* 字符串资源、semantics（LiveRegionMode、liveRegion、semantics、stateDescription）、android.content.Intent、android.content.pm.PackageManager、android.net.Uri、android.os.Build、android.provider.Settings、androidx.core.content.ContextCompat、androidx.lifecycle.compose.LifecycleResumeEffect；依赖 kotlinx.coroutines（CancellationException、Dispatchers、launch、withContext）；依赖 data（MediaAccessPermissionPolicy、MediaRepository、MissingMediaAbortReason、MissingMediaScanResult）；依赖 ui.components.AppSecondaryButton、ui.theme（AppSpacing、appColors）与同包 SettingLabel、missingMediaRequiresSettingsAction；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 MissingMediaUiState、MissingMediaControls、rememberMissingMediaControls、MissingMediaSection、MissingMediaConfirmDialog 可组合函数与 shouldRescanMissingMediaAfterSettingsReturn 纯规则
[POS]: ui/settings 的失效媒体清理交互层。rememberMissingMediaControls 的待确认扫描结果经 rememberSaveable 保存缺失 id 与计数随旋转恢复、进行中状态不持久化，在 IO 协程调用 MediaRepository.findMissingMediaIds，扫描无失效或全部可访问只写入卡片 liveRegion 状态文案（不重复弹 Snackbar），发现失效时本地持有 pendingMissing 弹出确认弹窗（防重复弹出，复数标题带 heading 语义/说明），确认后在 IO 协程调用 removeMediaByIds 并仅经 Snackbar 提示清理结果（不重复写卡片状态行）；权限类中止（PERMISSION_DENIED / UNKNOWN_RATIO_TOO_HIGH）标记 permissionRequired、显示「打开系统设置」入口并由卡片 liveRegion 文案单一播报；打开系统设置前经 rememberSaveable 记录授权前权限状态与请求标记，LifecycleResume 检测到权限变化时清除旧错误态并在权限由未授权变为已授权时自动重检（shouldRescanMissingMediaAfterSettingsReturn），重组后仍读取已恢复的请求状态；状态与弹窗文案均经字符串资源生成本地化结果；未注入 MediaRepository 时返回 null 由 SettingsScreen 隐藏卡片；清理中禁用确认/取消按钮文字按 enabled 取 textTertiary。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaAccessPermissionPolicy
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.MissingMediaAbortReason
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
    val permissionRequired: Boolean = false,
)

internal class MissingMediaControls(
    val state: MissingMediaUiState,
    val onScan: () -> Unit,
    val onConfirmRemove: () -> Unit,
    val onDismissDialog: () -> Unit,
    val onOpenSettings: () -> Unit = {},
)

@Composable
internal fun rememberMissingMediaControls(
    mediaRepository: MediaRepository?,
    snackbarHostState: SnackbarHostState,
): MissingMediaControls? {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scanning by remember(mediaRepository) { mutableStateOf(false) }
    var removing by remember(mediaRepository) { mutableStateOf(false) }
    var pendingMissingIdsText by rememberSaveable(mediaRepository) { mutableStateOf<String?>(null) }
    var pendingTotalCount by rememberSaveable(mediaRepository) { mutableStateOf(0) }
    var pendingCheckedCount by rememberSaveable(mediaRepository) { mutableStateOf(0) }
    var pendingUnknownCount by rememberSaveable(mediaRepository) { mutableStateOf(0) }
    var statusMessage by rememberSaveable(mediaRepository) { mutableStateOf<String?>(null) }
    var permissionRequired by rememberSaveable(mediaRepository) { mutableStateOf(false) }
    var settingsRequested by rememberSaveable(mediaRepository) { mutableStateOf(false) }
    var permissionBeforeSettings by rememberSaveable(mediaRepository) { mutableStateOf(false) }
    val setPendingMissing: (MissingMediaScanResult?) -> Unit = { result ->
        if (result == null) {
            pendingMissingIdsText = null
        } else {
            pendingMissingIdsText = result.missingIds.joinToString(",")
            pendingTotalCount = result.totalCount
            pendingCheckedCount = result.checkedCount
            pendingUnknownCount = result.unknownCount
        }
    }
    val pendingMissingIds = remember(pendingMissingIdsText) {
        pendingMissingIdsText
            ?.split(",")
            ?.mapNotNull { token -> token.toLongOrNull() }
            ?.takeIf { ids -> ids.isNotEmpty() }
    }
    val pendingMissing = pendingMissingIds?.let { ids ->
        MissingMediaScanResult(
            totalCount = pendingTotalCount,
            checkedCount = pendingCheckedCount,
            missingIds = ids,
            unknownCount = pendingUnknownCount,
            abortReason = null,
        )
    }
    val state = MissingMediaUiState(
        scanning = scanning,
        removing = removing,
        pendingMissing = pendingMissing,
        statusMessage = statusMessage,
        permissionRequired = permissionRequired,
    )

    val onScan: () -> Unit = {
        val target = mediaRepository
        if (target != null && !scanning && !removing) {
            scanning = true
            permissionRequired = false
            scope.launch {
                val result = try {
                    withContext(Dispatchers.IO) { target.findMissingMediaIds() }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
                if (result == null) {
                    val failureMessage = context.getString(R.string.settings_missing_media_scan_failed)
                    scanning = false
                    statusMessage = null
                    permissionRequired = false
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(failureMessage)
                } else if (!result.aborted && result.missingIds.isNotEmpty()) {
                    scanning = false
                    setPendingMissing(result)
                    statusMessage = null
                    permissionRequired = false
                } else {
                    val message = localizedMissingMediaScanMessage(context, result)
                    scanning = false
                    statusMessage = message
                    permissionRequired = result.aborted &&
                        missingMediaRequiresSettingsAction(result.abortReason)
                }
            }
        }
    }

    val onOpenSettings: () -> Unit = {
        permissionBeforeSettings = hasRequiredMediaPermission(context)
        settingsRequested = true
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        val launched = runCatching { context.startActivity(intent) }.isSuccess
        if (!launched) {
            settingsRequested = false
        }
    }

    LifecycleResumeEffect(mediaRepository, context) {
        if (settingsRequested) {
            settingsRequested = false
            val permissionNow = hasRequiredMediaPermission(context)
            if (permissionNow != permissionBeforeSettings) {
                statusMessage = null
                permissionRequired = false
            }
            if (shouldRescanMissingMediaAfterSettingsReturn(permissionBeforeSettings, permissionNow)) {
                onScan()
            }
        }
        onPauseOrDispose {}
    }

    val onConfirmRemove: () -> Unit = {
        val target = mediaRepository
        val pending = pendingMissing
        if (target != null && pending != null && !removing) {
            removing = true
            scope.launch {
                val outcome = try {
                    withContext(Dispatchers.IO) { target.removeMediaByIds(pending.missingIds) }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
                if (outcome == null) {
                    val failureMessage = context.getString(R.string.settings_missing_media_remove_failed)
                    removing = false
                    setPendingMissing(null)
                    statusMessage = null
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(failureMessage)
                } else {
                    val message = localizedMissingMediaRemovalMessage(
                        context = context,
                        removedCount = outcome.removedCount,
                        missingCount = outcome.missingCount,
                        unknownCount = pending.unknownCount,
                    )
                    removing = false
                    setPendingMissing(null)
                    statusMessage = null
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    val onDismissDialog: () -> Unit = {
        if (!removing) {
            setPendingMissing(null)
        }
    }

    if (mediaRepository == null) return null
    return MissingMediaControls(
        state = state,
        onScan = onScan,
        onConfirmRemove = onConfirmRemove,
        onDismissDialog = onDismissDialog,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
internal fun MissingMediaSection(
    state: MissingMediaUiState,
    onScan: () -> Unit,
    onOpenSettings: () -> Unit = {},
    scanButtonModifier: Modifier = Modifier,
) {
    Column {
        SettingLabel(
            title = stringResource(R.string.settings_missing_media_title),
            subtitle = stringResource(R.string.settings_missing_media_subtitle),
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
        val scanningDescription = stringResource(R.string.settings_missing_media_scanning_description)
        val removingDescription = stringResource(R.string.settings_missing_media_removing_description)
        AppSecondaryButton(
            text = if (state.scanning) {
                stringResource(R.string.settings_missing_media_scanning)
            } else {
                stringResource(R.string.settings_missing_media_scan)
            },
            onClick = onScan,
            enabled = !state.scanning && !state.removing,
            modifier = Modifier
                .fillMaxWidth()
                .then(scanButtonModifier)
                .semantics {
                    when {
                        state.scanning -> stateDescription = scanningDescription
                        state.removing -> stateDescription = removingDescription
                    }
                },
        )
        if (state.permissionRequired) {
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            AppSecondaryButton(
                text = stringResource(R.string.settings_missing_media_open_settings),
                onClick = onOpenSettings,
                enabled = !state.scanning && !state.removing,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun MissingMediaConfirmDialog(
    missingCount: Int,
    unknownCount: Int,
    removing: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    val title = pluralStringResource(
        R.plurals.settings_missing_media_found_format,
        missingCount,
        missingCount,
    )
    val baseMessage = stringResource(R.string.settings_missing_media_dialog_message)
    val message = if (unknownCount > 0) {
        pluralStringResource(
            R.plurals.settings_missing_media_dialog_message_with_unknown_format,
            unknownCount,
            baseMessage,
            unknownCount,
        )
    } else {
        baseMessage
    }
    val removingDescription = stringResource(R.string.settings_missing_media_removing_description)
    AppAlertDialog(
        onDismissRequest = { if (!removing) onDismiss() },
        initialFocus = AlertDialogInitialFocus.DISMISS,
        returnFocusRequester = returnFocusRequester,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                enabled = !removing,
                modifier = Modifier.semantics {
                    if (removing) stateDescription = removingDescription
                },
            ) {
                Text(
                    text = if (removing) {
                        stringResource(R.string.settings_missing_media_removing)
                    } else {
                        stringResource(R.string.settings_missing_media_remove_confirm)
                    },
                    color = if (removing) appColors.textTertiary else appColors.error,
                )
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss, enabled = !removing) {
                Text(
                    text = stringResource(R.string.settings_cancel),
                    color = if (removing) appColors.textTertiary else appColors.textSecondary,
                )
            }
        },
    )
}

private fun localizedMissingMediaScanMessage(context: Context, result: MissingMediaScanResult): String =
    when (result.abortReason) {
        MissingMediaAbortReason.UNSUPPORTED ->
            context.getString(R.string.settings_missing_media_unsupported)
        MissingMediaAbortReason.PERMISSION_DENIED ->
            context.getString(R.string.settings_missing_media_permission)
        MissingMediaAbortReason.UNKNOWN_RATIO_TOO_HIGH ->
            context.getString(R.string.settings_missing_media_unknown_ratio)
        null -> when {
            result.missingIds.isNotEmpty() ->
                context.resources.getQuantityString(
                    R.plurals.settings_missing_media_found_format,
                    result.missingIds.size,
                    result.missingIds.size,
                )
            result.unknownCount > 0 ->
                context.resources.getQuantityString(
                    R.plurals.settings_missing_media_unknown_none_format,
                    result.unknownCount,
                    result.unknownCount,
                )
            else -> context.getString(R.string.settings_missing_media_all_accessible)
        }
    }

private fun localizedMissingMediaRemovalMessage(
    context: Context,
    removedCount: Int,
    missingCount: Int,
    unknownCount: Int,
): String = buildString {
    if (removedCount > 0) {
        append(
            context.resources.getQuantityString(
                R.plurals.settings_missing_media_removed_format,
                removedCount,
                removedCount,
            ),
        )
    } else {
        append(context.getString(R.string.settings_missing_media_removed_none))
    }
    if (missingCount > 0) {
        append(
            context.getString(
                R.string.settings_missing_media_removed_missing_suffix_format,
                missingCount,
            ),
        )
    }
    if (unknownCount > 0) {
        append(
            context.resources.getQuantityString(
                R.plurals.settings_missing_media_removed_unknown_suffix_format,
                unknownCount,
                unknownCount,
            ),
        )
    }
}

/** 权限不足或无法判断比例过高时，需要引导用户前往系统设置授权。 */
internal fun missingMediaRequiresSettingsAction(abortReason: MissingMediaAbortReason?): Boolean = when (abortReason) {
    MissingMediaAbortReason.PERMISSION_DENIED,
    MissingMediaAbortReason.UNKNOWN_RATIO_TOO_HIGH -> true
    MissingMediaAbortReason.UNSUPPORTED, null -> false
}

/** 从系统设置授权页返回后，仅当媒体读取权限由未授权变为已授权时才自动重新检查。 */
internal fun shouldRescanMissingMediaAfterSettingsReturn(
    permissionBefore: Boolean,
    permissionNow: Boolean,
): Boolean = !permissionBefore && permissionNow

private fun hasRequiredMediaPermission(context: Context): Boolean =
    MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(Build.VERSION.SDK_INT) { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
