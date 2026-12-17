/*
[INPUT]: 依赖 Android Context/Uri、ActivityResultContracts（CreateDocument/OpenDocument）、Compose rememberLauncherForActivityResult、rememberCoroutineScope、SnackbarHostState、LocalContext、Material3（MaterialTheme、Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTextButton）、foundation（heightIn）、ui.res.stringResource 与 semantics（liveRegion、paneTitle、stateDescription）；依赖 data.AppSettingsRepository 与 data.MediaRepository（含 observeAllItems/observeHiddenItems 预览现有 URI）；依赖 domain.AppSettings、AppSettingsBackup、LibraryBackup、LibraryBackupEntry 与 BackupDecodeError；依赖 R.string 的 settings_* 字符串资源；依赖 ui.theme（Spacing、appColors）、Dispatchers.IO、combine、first、launch 与 withContext；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 PendingBackupImport（SettingsImport/LibraryImport 待确认摘要）、encodePendingBackupImport/decodePendingBackupImport、SettingsBackupControls（含备份结果文案、媒体库备份可用性开关、settingsBusy/libraryBusy 进行中状态、导出/导入回调与待确认导入状态/确认/取消回调）、rememberSettingsBackupControls、BackupImportConfirmDialog 可组合函数，以及错误资源映射函数 settingsBackupErrorMessage(context, failure) 与 libraryBackupErrorMessage(context, failure)
[POS]: ui/settings 的设置备份与媒体库备份文件读写与确认层。SettingsRoute 调用 rememberSettingsBackupControls 获取回调与状态后传给 SettingsScreen；本文件独占 JSON 文件选择器、64KB/512KB 读取上限校验与结果 Snackbar 上报，设置与媒体库导入统一使用通配 MIME 过滤后再由解码层校验，导出与导入选文件及读写期间以 settingsBusy/libraryBusy 禁用按钮防重复触发；读写失败映射为可读原因而不拼接原始异常 message；解码失败按 BackupDecodeError 映射中英资源，未知类型回退通用损坏提示；导入确认弹窗展示后果与不可撤销说明，确认后经导入中禁用防重复再写库，支持 returnFocusRequester 关闭归还；待确认导入与结果文案经 rememberSaveable 保存（编码为可恢复文本，损坏时视为缺失），取消或返回键仅清空待确认数据不写库。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.AppSettingsBackup
import com.liyifan.oneframe.domain.BackupDecodeError
import com.liyifan.oneframe.domain.LibraryBackup
import com.liyifan.oneframe.domain.LibraryBackupEntry
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BACKUP_FILE_NAME = "oneframe-settings.json"
private const val LIBRARY_BACKUP_FILE_NAME = "oneframe-library-backup.json"
private const val SETTINGS_BACKUP_LIMIT_LABEL = "64KB"
private const val LIBRARY_BACKUP_LIMIT_LABEL = "512KB"

internal sealed interface PendingBackupImport {
    data class SettingsImport(val settings: AppSettings) : PendingBackupImport

    data class LibraryImport(
        val entries: List<LibraryBackupEntry>,
        val totalCount: Int,
        val matchedCount: Int,
        val skippedCount: Int,
        val taggedCount: Int,
    ) : PendingBackupImport
}

private const val PENDING_SETTINGS_PREFIX = "settings:"
private const val PENDING_LIBRARY_PREFIX = "library:"
private const val PENDING_LIBRARY_FIELD_COUNT = 6

/** 将待确认导入编码为可随 rememberSaveable 恢复的单行文本；null 表示无待确认导入。 */
internal fun encodePendingBackupImport(pending: PendingBackupImport?): String? = when (pending) {
    null -> null
    is PendingBackupImport.SettingsImport ->
        PENDING_SETTINGS_PREFIX + AppSettingsBackup.encode(pending.settings)
    is PendingBackupImport.LibraryImport -> listOf(
        PENDING_LIBRARY_PREFIX,
        pending.totalCount.toString(),
        pending.matchedCount.toString(),
        pending.skippedCount.toString(),
        pending.taggedCount.toString(),
        LibraryBackup.encode(pending.entries),
    ).joinToString("\n")
}

/** 从保存文本恢复待确认导入；损坏或无法解码时返回 null 视为恢复缺失。 */
internal fun decodePendingBackupImport(raw: String?): PendingBackupImport? {
    if (raw == null) return null
    if (raw.startsWith(PENDING_SETTINGS_PREFIX)) {
        val encoded = raw.removePrefix(PENDING_SETTINGS_PREFIX)
        val decoded = AppSettingsBackup.decode(encoded) as? AppSettingsBackup.DecodeResult.Success
            ?: return null
        return PendingBackupImport.SettingsImport(decoded.settings)
    }
    if (raw.startsWith(PENDING_LIBRARY_PREFIX)) {
        val parts = raw.split("\n", limit = PENDING_LIBRARY_FIELD_COUNT)
        if (parts.size < PENDING_LIBRARY_FIELD_COUNT) return null
        val totalCount = parts[1].toIntOrNull() ?: return null
        val matchedCount = parts[2].toIntOrNull() ?: return null
        val skippedCount = parts[3].toIntOrNull() ?: return null
        val taggedCount = parts[4].toIntOrNull() ?: return null
        val entries = (LibraryBackup.decode(parts[5]) as? LibraryBackup.DecodeResult.Success)
            ?.entries ?: return null
        return PendingBackupImport.LibraryImport(
            entries = entries,
            totalCount = totalCount,
            matchedCount = matchedCount,
            skippedCount = skippedCount,
            taggedCount = taggedCount,
        )
    }
    return null
}

internal class SettingsBackupControls(
    val backupMessage: String?,
    val libraryBackupMessage: String?,
    val libraryBackupEnabled: Boolean,
    val settingsBusy: Boolean = false,
    val libraryBusy: Boolean = false,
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
    val scope = rememberCoroutineScope()
    var backupMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var libraryBackupMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingImportPayload by rememberSaveable { mutableStateOf<String?>(null) }
    val pendingImport = remember(pendingImportPayload) {
        decodePendingBackupImport(pendingImportPayload)
    }
    val setPendingImport: (PendingBackupImport?) -> Unit = { pending ->
        pendingImportPayload = encodePendingBackupImport(pending)
    }
    var importInProgress by remember { mutableStateOf(false) }
    var settingsBusy by remember { mutableStateOf(false) }
    var libraryBusy by remember { mutableStateOf(false) }

    val reportMessage: (String, (String) -> Unit) -> Unit = { message, applyMessage ->
        applyMessage(message)
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch { snackbarHostState.showSnackbar(message) }
    }
    val reportBackupResult: (String) -> Unit = { message ->
        reportMessage(message) { backupMessage = it }
    }
    val reportLibraryBackupResult: (String) -> Unit = { message ->
        reportMessage(message) { libraryBackupMessage = it }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) {
            settingsBusy = false
        } else {
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val payload = AppSettingsBackup.encode(repository.snapshot())
                            writeBackupText(context, uri, payload)
                        }
                    }
                    reportBackupResult(
                        result.fold(
                            onSuccess = { context.getString(R.string.settings_backup_export_success) },
                            onFailure = {
                                context.getString(
                                    R.string.settings_backup_export_failed_format,
                                    context.getString(R.string.settings_backup_error_write_file),
                                )
                            },
                        ),
                    )
                } finally {
                    settingsBusy = false
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            settingsBusy = false
        } else {
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val raw = readBackupText(
                                context,
                                uri,
                                AppSettingsBackup.MAX_BYTES,
                                SETTINGS_BACKUP_LIMIT_LABEL,
                            )
                            AppSettingsBackup.decode(raw)
                        }
                    }
                    result.fold(
                        onSuccess = { decoded ->
                            when (decoded) {
                                is AppSettingsBackup.DecodeResult.Success -> {
                                    if (pendingImport == null && !importInProgress) {
                                        setPendingImport(PendingBackupImport.SettingsImport(decoded.settings))
                                    }
                                }
                                is AppSettingsBackup.DecodeResult.Failure -> {
                                    reportBackupResult(settingsBackupErrorMessage(context, decoded))
                                }
                            }
                        },
                        onFailure = {
                            reportBackupResult(
                                context.getString(
                                    R.string.settings_backup_import_failed_format,
                                    context.getString(R.string.settings_backup_error_read_file),
                                ),
                            )
                        },
                    )
                } finally {
                    settingsBusy = false
                }
            }
        }
    }

    val libraryExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val target = mediaRepository
        if (uri == null || target == null) {
            libraryBusy = false
        } else {
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val entries = target.backup.exportLibraryBackupEntries()
                            writeBackupText(context, uri, LibraryBackup.encode(entries))
                            entries.size
                        }
                    }
                    reportLibraryBackupResult(
                        result.fold(
                            onSuccess = { count ->
                                context.resources.getQuantityString(
                                    R.plurals.settings_library_backup_export_success_format,
                                    count,
                                    count,
                                )
                            },
                            onFailure = {
                                context.getString(
                                    R.string.settings_backup_export_failed_format,
                                    context.getString(R.string.settings_backup_error_write_file),
                                )
                            },
                        ),
                    )
                } finally {
                    libraryBusy = false
                }
            }
        }
    }

    val libraryImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val target = mediaRepository
        if (uri == null || target == null) {
            libraryBusy = false
        } else {
            scope.launch {
                try {
                    val decoded = withContext(Dispatchers.IO) {
                        runCatching {
                            val raw = readBackupText(
                                context,
                                uri,
                                LibraryBackup.MAX_BYTES,
                                LIBRARY_BACKUP_LIMIT_LABEL,
                            )
                            LibraryBackup.decode(raw)
                        }
                    }
                    decoded.fold(
                        onSuccess = { result ->
                            when (result) {
                                is LibraryBackup.DecodeResult.Success -> {
                                    if (pendingImport == null && !importInProgress) {
                                        val preview = try {
                                            withContext(Dispatchers.IO) {
                                                val existingUris = combine(
                                                    target.observeAllItems(),
                                                    target.observeHiddenItems(),
                                                ) { visible, hidden ->
                                                    HashSet<String>(visible.size + hidden.size).apply {
                                                        visible.forEach { item -> add(item.uri) }
                                                        hidden.forEach { item -> add(item.uri) }
                                                    }
                                                }.first()
                                                val plan = LibraryBackup.mergeIntoExisting(
                                                    result.entries,
                                                    existingUris,
                                                )
                                                PendingBackupImport.LibraryImport(
                                                    entries = result.entries,
                                                    totalCount = result.entries.size,
                                                    matchedCount = plan.stats.updated,
                                                    skippedCount = plan.stats.skipped,
                                                    taggedCount = result.entries.count { entry ->
                                                        entry.tags.isNotEmpty()
                                                    },
                                                )
                                            }
                                        } catch (error: CancellationException) {
                                            throw error
                                        } catch (error: Exception) {
                                            reportLibraryBackupResult(
                                                context.getString(
                                                    R.string.settings_backup_import_failed_format,
                                                    context.getString(R.string.settings_backup_error_read_file),
                                                ),
                                            )
                                            null
                                        }
                                        if (preview != null) {
                                            setPendingImport(preview)
                                        }
                                    }
                                }
                                is LibraryBackup.DecodeResult.Failure -> {
                                    reportLibraryBackupResult(libraryBackupErrorMessage(context, result))
                                }
                            }
                        },
                        onFailure = {
                            reportLibraryBackupResult(
                                context.getString(
                                    R.string.settings_backup_import_failed_format,
                                    context.getString(R.string.settings_backup_error_read_file),
                                ),
                            )
                        },
                    )
                } finally {
                    libraryBusy = false
                }
            }
        }
    }

    val onConfirmPendingImport: () -> Unit = {
        val pending = pendingImport
        if (pending != null && !importInProgress) {
            importInProgress = true
            scope.launch {
                when (pending) {
                    is PendingBackupImport.SettingsImport -> {
                        val failure = try {
                            repository.applyBackup(pending.settings)
                            null
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            context.getString(R.string.settings_backup_error_write_file)
                        }
                        setPendingImport(null)
                        importInProgress = false
                        reportBackupResult(
                            if (failure == null) {
                                context.getString(R.string.settings_backup_import_success)
                            } else {
                                context.getString(R.string.settings_backup_import_failed_format, failure)
                            },
                        )
                    }
                    is PendingBackupImport.LibraryImport -> {
                        val target = mediaRepository
                        if (target == null) {
                            setPendingImport(null)
                            importInProgress = false
                            reportLibraryBackupResult(
                                context.getString(
                                    R.string.settings_backup_import_failed_format,
                                    context.getString(R.string.settings_library_backup_error_write_library),
                                ),
                            )
                        } else {
                            val imported = withContext(Dispatchers.IO) {
                                runCatching { target.backup.importLibraryBackup(pending.entries) }
                            }
                            setPendingImport(null)
                            importInProgress = false
                            imported.fold(
                                onSuccess = { stats ->
                                    val tagSummary = buildString {
                                        if (stats.tagsAdded > 0) {
                                            append(
                                                context.resources.getQuantityString(
                                                    R.plurals.settings_library_backup_tags_added_format,
                                                    stats.tagsAdded,
                                                    stats.tagsAdded,
                                                ),
                                            )
                                        }
                                        if (stats.tagFailures > 0) {
                                            append(
                                                context.resources.getQuantityString(
                                                    R.plurals.settings_library_backup_tags_failed_format,
                                                    stats.tagFailures,
                                                    stats.tagFailures,
                                                ),
                                            )
                                        }
                                        if (stats.skipped > 0) {
                                            append(context.getString(R.string.settings_library_backup_skipped_hint))
                                        }
                                    }
                                    reportLibraryBackupResult(
                                        context.getString(
                                            R.string.settings_library_backup_import_success_format,
                                            stats.updated,
                                            stats.skipped,
                                            tagSummary,
                                        ),
                                    )
                                },
                                onFailure = {
                                    reportLibraryBackupResult(
                                        context.getString(
                                            R.string.settings_backup_import_failed_format,
                                            context.getString(R.string.settings_library_backup_error_write_library),
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    val onDismissPendingImport: () -> Unit = {
        if (!importInProgress) {
            setPendingImport(null)
        }
    }

    return SettingsBackupControls(
        backupMessage = backupMessage,
        libraryBackupMessage = libraryBackupMessage,
        libraryBackupEnabled = mediaRepository != null,
        settingsBusy = settingsBusy,
        libraryBusy = libraryBusy,
        onExportSettings = {
            if (!settingsBusy && !importInProgress && pendingImport == null) {
                settingsBusy = true
                runCatching { exportLauncher.launch(BACKUP_FILE_NAME) }
                    .onFailure { settingsBusy = false }
            }
        },
        onImportSettings = {
            if (!settingsBusy && !importInProgress && pendingImport == null) {
                settingsBusy = true
                runCatching { importLauncher.launch(arrayOf("*/*")) }
                    .onFailure { settingsBusy = false }
            }
        },
        onExportLibrary = {
            if (!libraryBusy && !importInProgress && pendingImport == null) {
                libraryBusy = true
                runCatching { libraryExportLauncher.launch(LIBRARY_BACKUP_FILE_NAME) }
                    .onFailure { libraryBusy = false }
            }
        },
        onImportLibrary = {
            if (!libraryBusy && !importInProgress && pendingImport == null) {
                libraryBusy = true
                runCatching { libraryImportLauncher.launch(arrayOf("*/*")) }
                    .onFailure { libraryBusy = false }
            }
        },
        pendingImport = pendingImport,
        importInProgress = importInProgress,
        onConfirmPendingImport = onConfirmPendingImport,
        onDismissPendingImport = onDismissPendingImport,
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
                Text(cancelText, color = appColors.textSecondary)
            }
        },
    )
}

internal fun settingsBackupErrorMessage(
    context: Context,
    failure: AppSettingsBackup.DecodeResult.Failure,
): String = when (failure.errorKind) {
    BackupDecodeError.EMPTY -> context.getString(R.string.settings_backup_error_empty)
    BackupDecodeError.FILE_TOO_LARGE -> context.getString(
        R.string.settings_backup_error_file_too_large_format,
        SETTINGS_BACKUP_LIMIT_LABEL,
    )
    BackupDecodeError.INVALID_JSON -> context.getString(R.string.settings_backup_error_invalid_json)
    BackupDecodeError.UNSUPPORTED_VERSION -> context.getString(
        R.string.settings_backup_error_settings_version_format,
        AppSettingsBackup.VERSION,
    )
    BackupDecodeError.FIELD_TYPE_ERROR -> context.getString(R.string.settings_backup_error_field_type_format)
    else -> context.getString(R.string.settings_backup_error_invalid_content)
}

internal fun libraryBackupErrorMessage(
    context: Context,
    failure: LibraryBackup.DecodeResult.Failure,
): String = when (failure.errorKind) {
    BackupDecodeError.EMPTY -> context.getString(R.string.settings_backup_error_empty)
    BackupDecodeError.FILE_TOO_LARGE -> context.getString(
        R.string.settings_backup_error_file_too_large_format,
        LIBRARY_BACKUP_LIMIT_LABEL,
    )
    BackupDecodeError.INVALID_JSON -> context.getString(R.string.settings_backup_error_invalid_json)
    BackupDecodeError.INVALID_JSON_ROOT -> context.getString(
        R.string.settings_backup_error_invalid_json_root,
    )
    BackupDecodeError.UNSUPPORTED_VERSION -> context.getString(
        R.string.settings_backup_error_library_version_format,
        LibraryBackup.VERSION,
    )
    BackupDecodeError.MISSING_ITEMS -> context.getString(
        R.string.settings_backup_error_missing_items,
    )
    BackupDecodeError.FIELD_TYPE_ERROR -> context.getString(R.string.settings_backup_error_field_type_format)
    BackupDecodeError.FIELD_VALUE_INVALID -> context.getString(R.string.settings_backup_error_field_value_format)
    BackupDecodeError.ENTRY_NOT_OBJECT -> failure.position?.let { position ->
        context.getString(R.string.settings_backup_error_entry_not_object_format, position)
    } ?: context.getString(R.string.settings_backup_error_invalid_content)
    BackupDecodeError.ENTRY_MISSING_URI -> failure.position?.let { position ->
        context.getString(R.string.settings_backup_error_entry_missing_uri_format, position)
    } ?: context.getString(R.string.settings_backup_error_invalid_content)
    BackupDecodeError.ENTRY_EMPTY_URI -> failure.position?.let { position ->
        context.getString(R.string.settings_backup_error_entry_empty_uri_format, position)
    } ?: context.getString(R.string.settings_backup_error_invalid_content)
    BackupDecodeError.ENTRY_STRUCTURE_INVALID -> context.getString(
        R.string.settings_backup_error_entry_structure,
    )
    else -> context.getString(R.string.settings_backup_error_invalid_content)
}

private fun writeBackupText(context: Context, uri: Uri, text: String) {
    val stream = context.contentResolver.openOutputStream(uri)
        ?: throw IllegalStateException(context.getString(R.string.settings_backup_error_open_file))
    stream.use { output ->
        output.write(text.toByteArray(Charsets.UTF_8))
    }
}

private fun readBackupText(context: Context, uri: Uri, maxBytes: Int, limitLabel: String): String {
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
                throw IllegalArgumentException(
                    context.getString(R.string.settings_backup_error_file_too_large_format, limitLabel),
                )
            }
            output.write(buffer, 0, read)
        }
        output.toByteArray()
    }
    return bytes.toString(Charsets.UTF_8)
}
