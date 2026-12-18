/*
[INPUT]: 依赖 Android Context/Intent/Uri、ActivityResultContracts（CreateDocument/OpenDocument）、ui.player（AppInitiatedOpenDocumentContract、launchAppInitiatedExternalActivity、markAppInitiatedExternalIntent）、Compose rememberLauncherForActivityResult、DisposableEffect、LaunchedEffect、remember、collectAsStateWithLifecycle、viewModel/viewModelFactory、SnackbarHostState、LocalContext、Material3（MaterialTheme、Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTextButton）、foundation（heightIn）、ui.res.stringResource/pluralStringResource 与 semantics（heading、liveRegion、paneTitle、stateDescription）；依赖 data.AppSettingsRepository 与 data.MediaRepository；依赖 domain.AppSettingsBackup、LibraryBackup 与 BackupDecodeError；依赖同包 SettingsBackupViewModel、SettingsBackupControls 与 PendingBackupImport；依赖 R.string 的 settings_* 字符串资源；依赖 ui.theme（Spacing、appColors）、ui.findActivity、util.AppLog、ByteArrayOutputStream 与 kotlinx.coroutines.CancellationException；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 PendingBackupImport（SettingsImport/LibraryImport 待确认摘要）、encodePendingBackupImport/decodePendingBackupImport、SettingsBackupControls（含媒体库备份可用性开关、settingsBusy/libraryBusy 进行中状态与 settingsOperation/libraryOperation 进行中操作类型、导出/导入回调与待确认导入状态/确认/取消回调）、rememberSettingsBackupControls、BackupImportConfirmDialog 可组合函数、SettingsBackupCreateDocumentContract（经 markAppInitiatedExternalIntent 叠加 FLAG_ACTIVITY_NO_USER_ACTION 的 CreateDocument 契约），以及错误资源映射函数 settingsBackupErrorMessage(context, failure) 与 libraryBackupErrorMessage(context, failure)
[POS]: ui/settings 的设置备份与媒体库备份文件读写与确认层。读取阶段超限抛出 BackupFileTooLargeException 并映射为 FILE_TOO_LARGE 专门上限文案（含待确认导入重读），其余读取异常映射为无法读取所选文件；SettingsRoute 调用 rememberSettingsBackupControls 获取回调与状态后传给 SettingsScreen；本文件独占 JSON 文件选择器与结果 Snackbar 展示，CreateDocument 经 SettingsBackupCreateDocumentContract（markAppInitiatedExternalIntent 叠加 FLAG_ACTIVITY_NO_USER_ACTION）、OpenDocument 经 AppInitiatedOpenDocumentContract 且全部导出/导入/媒体库导出启动均经 launchAppInitiatedExternalActivity 守卫（标记应用内主动启动抑制自动画中画，失败清标记并回调对应启动失败）（事件由 SettingsBackupViewModel 队列交付，展示完成后消费，离开页面非配置变更时清空，内联结果文本移除）；媒体库导出先经 ViewModel 在 IO 预生成载荷并检查 UTF-8 编码大小不超过 LibraryBackup.MAX_BYTES，超限时在创建系统文件前直接提示重试或少量精简后再导出且不留下 0 字节空文件，选择目标文件后写入前再次校验并在超限时尽力删除空文件；待确认导入由 SettingsBackupViewModel 保存来源 URI 与摘要计数，确认时在 IO 重新读取并解码，避免 TransactionTooLarge，设置与媒体库导入统一使用通配 MIME 过滤后再由解码层校验，导出与导入选文件及读写期间以 settingsBusy/libraryBusy 禁用按钮防重复触发并经 settingsOperation/libraryOperation 区分正在导出或导入供按钮显示对应进行中文案与加载指示；读写失败映射为可读原因而不拼接原始异常 message；解码失败经纯规则 backupDecodeErrorResourceId 映射中英资源（仅保留空文件、超限与非法设置备份提示，其余细节统一归并为无效或已损坏提示），内部 errorKind/fieldName/position/message 记录 AppLog 后不再展示给用户；导入确认弹窗标题带 heading 语义；导入确认弹窗展示后果与不可撤销说明，确认后经导入中禁用防重复再写库，支持 returnFocusRequester 关闭归还；取消或返回键仅清空待确认数据不写库；导入中禁用确认/取消按钮文字按 enabled 取 textTertiary。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.AppSettingsBackup
import com.liyifan.oneframe.domain.BackupDecodeError
import com.liyifan.oneframe.domain.LibraryBackup
import com.liyifan.oneframe.ui.findActivity
import com.liyifan.oneframe.ui.player.AppInitiatedOpenDocumentContract
import com.liyifan.oneframe.ui.player.launchAppInitiatedExternalActivity
import com.liyifan.oneframe.ui.player.markAppInitiatedExternalIntent
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.util.AppLog
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException

/** 导出备份文件的 CreateDocument 契约：创建 Intent 时经 markAppInitiatedExternalIntent 叠加 FLAG_ACTIVITY_NO_USER_ACTION。 */
internal object SettingsBackupCreateDocumentContract :
    ActivityResultContracts.CreateDocument("application/json") {
    override fun createIntent(context: Context, input: String): Intent =
        markAppInitiatedExternalIntent(super.createIntent(context, input))
}

internal const val BACKUP_FILE_NAME = "oneframe-settings.json"
internal const val LIBRARY_BACKUP_FILE_NAME = "oneframe-library-backup.json"
internal const val SETTINGS_BACKUP_LIMIT_LABEL = "64KB"
internal const val LIBRARY_BACKUP_LIMIT_LABEL = LibraryBackup.MAX_SIZE_LABEL

internal sealed interface PendingBackupImport {
    val sourceUri: String

    data class SettingsImport(override val sourceUri: String) : PendingBackupImport

    data class LibraryImport(
        override val sourceUri: String,
        val totalCount: Int,
        val matchedCount: Int,
        val skippedCount: Int,
        val taggedCount: Int,
    ) : PendingBackupImport
}

private const val PENDING_SETTINGS_PREFIX = "settings:"
private const val PENDING_LIBRARY_PREFIX = "library:"
private const val PENDING_LIBRARY_FIELD_COUNT = 6

private fun escapePendingUri(raw: String): String =
    raw.replace("%", "%25").replace("\n", "%0A")

private fun unescapePendingUri(raw: String): String =
    raw.replace("%0A", "\n").replace("%25", "%")

/** 读取备份文件超过上限时抛出的专用异常，供读取失败映射为 FILE_TOO_LARGE 专门文案而非通用读取失败。 */
internal class BackupFileTooLargeException(val limitLabel: String) :
    IllegalArgumentException("Backup file exceeds $limitLabel")

internal enum class BackupReadFailureKind {
    TOO_LARGE,
    READ_FAILED,
}

internal fun classifyBackupReadFailure(error: Throwable): BackupReadFailureKind =
    if (error is BackupFileTooLargeException) BackupReadFailureKind.TOO_LARGE else BackupReadFailureKind.READ_FAILED

/** 读取阶段失败文案：超限映射为对应上限的专门提示，其余回退无法读取所选文件。 */
internal fun backupReadFailureMessage(context: Context, error: Throwable): String =
    if (error is BackupFileTooLargeException) {
        context.getString(R.string.settings_backup_error_file_too_large_format, error.limitLabel)
    } else {
        context.getString(R.string.settings_backup_error_read_file)
    }

/** 媒体库导出内容是否落在 2MB 导入上限内（同时检查字符数与 UTF-8 字节数，与解码门禁一致）。 */
internal fun isLibraryBackupWithinLimit(
    encoded: String,
    maxBytes: Int = LibraryBackup.MAX_BYTES,
): Boolean = encoded.length <= maxBytes && encoded.toByteArray(Charsets.UTF_8).size <= maxBytes

/** 将待确认导入编码为可持久化恢复的单行轻量文本（仅来源 URI 与摘要计数）；null 表示无待确认导入。 */
internal fun encodePendingBackupImport(pending: PendingBackupImport?): String? = when (pending) {
    null -> null
    is PendingBackupImport.SettingsImport ->
        PENDING_SETTINGS_PREFIX + escapePendingUri(pending.sourceUri)
    is PendingBackupImport.LibraryImport -> listOf(
        PENDING_LIBRARY_PREFIX,
        escapePendingUri(pending.sourceUri),
        pending.totalCount.toString(),
        pending.matchedCount.toString(),
        pending.skippedCount.toString(),
        pending.taggedCount.toString(),
    ).joinToString("\n")
}

/** 从保存文本恢复待确认导入；损坏或无法解码时返回 null 视为恢复缺失。 */
internal fun decodePendingBackupImport(raw: String?): PendingBackupImport? {
    if (raw == null) return null
    if (raw.startsWith(PENDING_SETTINGS_PREFIX)) {
        val uri = unescapePendingUri(raw.removePrefix(PENDING_SETTINGS_PREFIX))
        if (uri.isBlank()) return null
        return PendingBackupImport.SettingsImport(sourceUri = uri)
    }
    if (raw.startsWith(PENDING_LIBRARY_PREFIX)) {
        val parts = raw.split("\n", limit = PENDING_LIBRARY_FIELD_COUNT)
        if (parts.size < PENDING_LIBRARY_FIELD_COUNT) return null
        val uri = unescapePendingUri(parts[1])
        if (uri.isBlank()) return null
        val totalCount = parts[2].toIntOrNull() ?: return null
        val matchedCount = parts[3].toIntOrNull() ?: return null
        val skippedCount = parts[4].toIntOrNull() ?: return null
        val taggedCount = parts[5].toIntOrNull() ?: return null
        return PendingBackupImport.LibraryImport(
            sourceUri = uri,
            totalCount = totalCount,
            matchedCount = matchedCount,
            skippedCount = skippedCount,
            taggedCount = taggedCount,
        )
    }
    return null
}

internal sealed interface LibraryBackupExportOutcome {
    data class Exported(val count: Int) : LibraryBackupExportOutcome
    data object TooLarge : LibraryBackupExportOutcome
    data object Failed : LibraryBackupExportOutcome
}

internal sealed interface LibraryBackupExportPreflight {
    data object Ready : LibraryBackupExportPreflight
    data object TooLarge : LibraryBackupExportPreflight
    data object Failed : LibraryBackupExportPreflight
}

internal class SettingsBackupControls(
    val libraryBackupEnabled: Boolean,
    val settingsBusy: Boolean = false,
    val libraryBusy: Boolean = false,
    val settingsOperation: SettingsBackupOperation? = null,
    val libraryOperation: SettingsBackupOperation? = null,
    val onExportSettings: () -> Unit,
    val onImportSettings: () -> Unit,
    val onExportLibrary: () -> Unit,
    val onImportLibrary: () -> Unit,
    val pendingImport: PendingBackupImport? = null,
    val importInProgress: Boolean = false,
    val onConfirmPendingImport: () -> Unit = {},
    val onDismissPendingImport: () -> Unit = {},
)

@Composable
internal fun rememberSettingsBackupControls(
    repository: AppSettingsRepository,
    mediaRepository: MediaRepository?,
    snackbarHostState: SnackbarHostState,
): SettingsBackupControls {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val backupViewModel: SettingsBackupViewModel = viewModel(
        key = "settings-backup",
        factory = remember(repository, mediaRepository, appContext) {
            viewModelFactory {
                initializer {
                    SettingsBackupViewModel(
                        context = appContext,
                        repository = repository,
                        mediaRepository = mediaRepository,
                    )
                }
            }
        },
    )
    val state by backupViewModel.state.collectAsStateWithLifecycle()
    val activity = context.findActivity()
    DisposableEffect(backupViewModel, activity) {
        onDispose {
            if (shouldClearSettingsEventsOnDispose(activity?.isChangingConfigurations)) {
                backupViewModel.clearResultEvents()
            }
        }
    }
    val nextResultEvent = state.resultEvents.firstOrNull()
    LaunchedEffect(nextResultEvent?.id) {
        val event = backupViewModel.state.value.resultEvents.firstOrNull() ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(event.message)
        backupViewModel.consumeResultEvent(event.id)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        SettingsBackupCreateDocumentContract,
    ) { uri ->
        backupViewModel.onSettingsExportUri(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        AppInitiatedOpenDocumentContract,
    ) { uri ->
        backupViewModel.onSettingsImportUri(uri)
    }

    val libraryExportLauncher = rememberLauncherForActivityResult(
        SettingsBackupCreateDocumentContract,
    ) { uri ->
        backupViewModel.onLibraryExportUri(uri)
    }

    val libraryImportLauncher = rememberLauncherForActivityResult(
        AppInitiatedOpenDocumentContract,
    ) { uri ->
        backupViewModel.onLibraryImportUri(uri)
    }

    val onExportLibrary = {
        val target = mediaRepository
        if (target != null && backupViewModel.beginLibraryExport()) {
            backupViewModel.prepareLibraryExport {
                try {
                    val entries = target.backup.exportLibraryBackupEntries()
                    val payload = LibraryBackup.encode(entries)
                    if (isLibraryBackupWithinLimit(payload)) {
                        LibraryBackupExportPreflight.Ready
                    } else {
                        LibraryBackupExportPreflight.TooLarge
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    AppLog.w("SettingsBackupSection", "预检媒体库备份载荷失败", error)
                    LibraryBackupExportPreflight.Failed
                }
            }
        }
    }

    val libraryExportPickerRequestId = state.libraryExportPickerRequestId
    LaunchedEffect(libraryExportPickerRequestId) {
        val requestId = libraryExportPickerRequestId ?: return@LaunchedEffect
        backupViewModel.consumeLibraryExportPickerRequest(requestId)
        val launched = launchAppInitiatedExternalActivity {
            libraryExportLauncher.launch(LIBRARY_BACKUP_FILE_NAME)
        }
        if (!launched) {
            backupViewModel.onLibraryExportLaunchFailed(requestId)
        }
    }

    return SettingsBackupControls(
        libraryBackupEnabled = mediaRepository != null,
        settingsBusy = state.settingsBusy,
        libraryBusy = state.libraryBusy,
        settingsOperation = state.settingsOperation,
        libraryOperation = state.libraryOperation,
        onExportSettings = {
            if (backupViewModel.beginSettingsExport()) {
                val launched = launchAppInitiatedExternalActivity {
                    exportLauncher.launch(BACKUP_FILE_NAME)
                }
                if (!launched) {
                    backupViewModel.onSettingsPickerLaunchFailed()
                }
            }
        },
        onImportSettings = {
            if (backupViewModel.beginSettingsImport()) {
                val launched = launchAppInitiatedExternalActivity {
                    importLauncher.launch(arrayOf("*/*"))
                }
                if (!launched) {
                    backupViewModel.onSettingsPickerLaunchFailed()
                }
            }
        },
        onExportLibrary = onExportLibrary,
        onImportLibrary = {
            if (backupViewModel.beginLibraryImport()) {
                val launched = launchAppInitiatedExternalActivity {
                    libraryImportLauncher.launch(arrayOf("*/*"))
                }
                if (!launched) {
                    backupViewModel.onLibraryImportPickerLaunchFailed()
                }
            }
        },
        pendingImport = state.pendingImport,
        importInProgress = state.importInProgress,
        onConfirmPendingImport = backupViewModel::confirmPendingImport,
        onDismissPendingImport = backupViewModel::dismissPendingImport,
    )
}

@Composable
internal fun BackupImportConfirmDialog(
    pending: PendingBackupImport,
    importInProgress: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    val title: String
    val message: String
    val confirmAction: String
    val confirmStateDescription: String
    when (pending) {
        is PendingBackupImport.SettingsImport -> {
            title = stringResource(R.string.settings_backup_confirm_title)
            message = stringResource(R.string.settings_backup_confirm_message)
            confirmAction = stringResource(R.string.settings_backup_confirm_action)
            confirmStateDescription = stringResource(
                R.string.settings_backup_confirm_action_state_description,
            )
        }
        is PendingBackupImport.LibraryImport -> {
            title = stringResource(R.string.settings_library_backup_confirm_title)
            val summaryLine = pluralStringResource(
                R.plurals.settings_library_backup_confirm_summary_format,
                pending.totalCount,
                pending.totalCount,
                pending.matchedCount,
                pending.skippedCount,
            )
            val tagsLine = if (pending.taggedCount > 0) {
                pluralStringResource(
                    R.plurals.settings_library_backup_confirm_tags_format,
                    pending.taggedCount,
                    pending.taggedCount,
                )
            } else {
                null
            }
            val warningLine = stringResource(R.string.settings_library_backup_confirm_warning)
            message = listOfNotNull(summaryLine, tagsLine, warningLine).joinToString("\n\n")
            confirmAction = stringResource(R.string.settings_library_backup_confirm_action)
            confirmStateDescription = pluralStringResource(
                R.plurals.settings_library_backup_confirm_action_state_description,
                pending.matchedCount,
                pending.matchedCount,
            )
        }
    }
    val progressActionText = stringResource(R.string.settings_backup_import_in_progress_action)
    val progressStateDescription = stringResource(
        R.string.settings_backup_import_in_progress_description,
    )
    val cancelText = stringResource(R.string.settings_cancel)
    AppAlertDialog(
        onDismissRequest = { if (!importInProgress) onDismiss() },
        initialFocus = AlertDialogInitialFocus.DISMISS,
        returnFocusRequester = returnFocusRequester,
        modifier = Modifier.semantics { paneTitle = title },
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
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                enabled = !importInProgress,
                modifier = Modifier
                    .heightIn(min = Spacing.s48)
                    .semantics {
                        stateDescription = if (importInProgress) {
                            progressStateDescription
                        } else {
                            confirmStateDescription
                        }
                    },
            ) {
                Text(
                    text = if (importInProgress) progressActionText else confirmAction,
                    color = if (importInProgress) appColors.textTertiary else appColors.error,
                )
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                enabled = !importInProgress,
                modifier = Modifier.heightIn(min = Spacing.s48),
            ) {
                Text(
                    text = cancelText,
                    color = if (importInProgress) appColors.textTertiary else appColors.textSecondary,
                )
            }
        },
    )
}

/** 解码失败的用户可见资源：仅保留空文件、超限、非设置备份等必要原因，其余细节统一归并为无效或已损坏。 */
internal fun backupDecodeErrorResourceId(
    errorKind: BackupDecodeError,
    settingsBackup: Boolean,
): Int = when (errorKind) {
    BackupDecodeError.EMPTY -> R.string.settings_backup_error_empty
    BackupDecodeError.FILE_TOO_LARGE -> R.string.settings_backup_error_file_too_large_format
    BackupDecodeError.NOT_SETTINGS_BACKUP -> if (settingsBackup) {
        R.string.settings_backup_error_not_settings
    } else {
        R.string.settings_backup_error_invalid_content
    }
    else -> R.string.settings_backup_error_invalid_content
}

private fun backupErrorMessage(
    context: Context,
    errorKind: BackupDecodeError,
    limitLabel: String,
    settingsBackup: Boolean,
): String {
    val resourceId = backupDecodeErrorResourceId(errorKind, settingsBackup)
    return if (resourceId == R.string.settings_backup_error_file_too_large_format) {
        context.getString(resourceId, limitLabel)
    } else {
        context.getString(resourceId)
    }
}

internal fun settingsBackupErrorMessage(
    context: Context,
    failure: AppSettingsBackup.DecodeResult.Failure,
): String {
    AppLog.w(
        "SettingsBackupSection",
        "设置备份解码失败 kind=${failure.errorKind} field=${failure.fieldName} position=${failure.position} detail=${failure.message}",
    )
    return backupErrorMessage(
        context = context,
        errorKind = failure.errorKind,
        limitLabel = SETTINGS_BACKUP_LIMIT_LABEL,
        settingsBackup = true,
    )
}

internal fun libraryBackupErrorMessage(
    context: Context,
    failure: LibraryBackup.DecodeResult.Failure,
): String {
    AppLog.w(
        "SettingsBackupSection",
        "媒体库备份解码失败 kind=${failure.errorKind} field=${failure.fieldName} position=${failure.position} detail=${failure.message}",
    )
    return backupErrorMessage(
        context = context,
        errorKind = failure.errorKind,
        limitLabel = LIBRARY_BACKUP_LIMIT_LABEL,
        settingsBackup = false,
    )
}

internal fun writeBackupText(context: Context, uri: Uri, text: String) {
    val stream = context.contentResolver.openOutputStream(uri)
        ?: throw IllegalStateException(context.getString(R.string.settings_backup_error_open_file))
    stream.use { output ->
        output.write(text.toByteArray(Charsets.UTF_8))
    }
}

internal fun readBackupText(context: Context, uri: Uri, maxBytes: Int, limitLabel: String): String {
    val stream = context.contentResolver.openInputStream(uri)
        ?: throw IllegalStateException(context.getString(R.string.settings_backup_error_open_file))
    val bytes = stream.use { input ->
        val buffer = ByteArray(8 * 1024)
        val output = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) {
                throw BackupFileTooLargeException(limitLabel)
            }
            output.write(buffer, 0, read)
        }
        output.toByteArray()
    }
    return bytes.toString(Charsets.UTF_8)
}
