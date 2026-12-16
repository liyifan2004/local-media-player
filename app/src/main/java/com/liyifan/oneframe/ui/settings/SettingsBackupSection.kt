/*
[INPUT]: 依赖 Android Context/Uri、ActivityResultContracts（CreateDocument/OpenDocument）、Compose rememberLauncherForActivityResult、rememberCoroutineScope、SnackbarHostState、LocalContext；依赖 data.AppSettingsRepository 与 data.MediaRepository；依赖 domain.AppSettingsBackup、domain.LibraryBackup 与 domain.BackupDecodeError；依赖 R.string 的 settings_* 字符串资源；依赖 Dispatchers.IO、launch、withContext 与 ByteArrayOutputStream
[OUTPUT]: 导出 SettingsBackupControls（含备份结果文案、媒体库备份可用性开关与四个导出/导入回调）、rememberSettingsBackupControls 可组合函数，以及错误资源映射函数 settingsBackupErrorMessage(context, failure) 与 libraryBackupErrorMessage(context, failure)
[POS]: ui/settings 的设置备份与媒体库备份文件读写层。SettingsRoute 调用 rememberSettingsBackupControls 获取回调与状态后传给 SettingsScreen；本文件独占 JSON 文件选择器、64KB/512KB 读取上限校验与结果 Snackbar 上报，结果与异常文案经 LocalContext 读取 settings_* 资源；解码失败按 BackupDecodeError 与可选 fieldName/position 映射中英资源，未知类型回退原 message；媒体库备份导出经 MediaRepository.backup.exportLibraryBackupEntries、导入经 MediaRepository.backup.importLibraryBackup；导出/导入文案涵盖进度、收藏与标签，并在导入结果中追加新增标签关联数与标签失败数提示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.AppSettingsBackup
import com.liyifan.oneframe.domain.BackupDecodeError
import com.liyifan.oneframe.domain.LibraryBackup
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BACKUP_FILE_NAME = "oneframe-settings.json"
private const val LIBRARY_BACKUP_FILE_NAME = "oneframe-library-backup.json"
private const val SETTINGS_BACKUP_LIMIT_LABEL = "64KB"
private const val LIBRARY_BACKUP_LIMIT_LABEL = "512KB"

internal class SettingsBackupControls(
    val backupMessage: String?,
    val libraryBackupMessage: String?,
    val libraryBackupEnabled: Boolean,
    val onExportSettings: () -> Unit,
    val onImportSettings: () -> Unit,
    val onExportLibrary: () -> Unit,
    val onImportLibrary: () -> Unit,
)

@Composable
internal fun rememberSettingsBackupControls(
    repository: AppSettingsRepository,
    mediaRepository: MediaRepository?,
    snackbarHostState: SnackbarHostState,
): SettingsBackupControls {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var libraryBackupMessage by remember { mutableStateOf<String?>(null) }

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
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val payload = AppSettingsBackup.encode(repository.snapshot())
                        writeBackupText(context, uri, payload)
                    }
                }
                reportBackupResult(
                    result.fold(
                        onSuccess = { context.getString(R.string.settings_backup_export_success) },
                        onFailure = { error ->
                            context.getString(
                                R.string.settings_backup_export_failed_format,
                                error.message ?: context.getString(R.string.settings_backup_error_write_file),
                            )
                        },
                    ),
                )
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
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
                                repository.applyBackup(decoded.settings)
                                reportBackupResult(context.getString(R.string.settings_backup_import_success))
                            }
                            is AppSettingsBackup.DecodeResult.Failure -> {
                                reportBackupResult(settingsBackupErrorMessage(context, decoded))
                            }
                        }
                    },
                    onFailure = { error ->
                        reportBackupResult(
                            context.getString(
                                R.string.settings_backup_import_failed_format,
                                error.message ?: context.getString(R.string.settings_backup_error_read_file),
                            ),
                        )
                    },
                )
            }
        }
    }

    val libraryExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val target = mediaRepository
        if (uri != null && target != null) {
            scope.launch {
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
                            context.getString(R.string.settings_library_backup_export_success_format, count)
                        },
                        onFailure = { error ->
                            context.getString(
                                R.string.settings_backup_export_failed_format,
                                error.message ?: context.getString(R.string.settings_backup_error_write_file),
                            )
                        },
                    ),
                )
            }
        }
    }

    val libraryImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val target = mediaRepository
        if (uri != null && target != null) {
            scope.launch {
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
                                val imported = withContext(Dispatchers.IO) {
                                    runCatching { target.backup.importLibraryBackup(result.entries) }
                                }
                                imported.fold(
                                    onSuccess = { stats ->
                                        val tagSummary = buildString {
                                            if (stats.tagsAdded > 0) {
                                                append(
                                                    context.getString(
                                                        R.string.settings_library_backup_tags_added_format,
                                                        stats.tagsAdded,
                                                    ),
                                                )
                                            }
                                            if (stats.tagFailures > 0) {
                                                append(
                                                    context.getString(
                                                        R.string.settings_library_backup_tags_failed_format,
                                                        stats.tagFailures,
                                                    ),
                                                )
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
                                    onFailure = { error ->
                                        reportLibraryBackupResult(
                                            context.getString(
                                                R.string.settings_backup_import_failed_format,
                                                error.message ?: context.getString(
                                                    R.string.settings_library_backup_error_write_library,
                                                ),
                                            ),
                                        )
                                    },
                                )
                            }
                            is LibraryBackup.DecodeResult.Failure -> {
                                reportLibraryBackupResult(libraryBackupErrorMessage(context, result))
                            }
                        }
                    },
                    onFailure = { error ->
                        reportLibraryBackupResult(
                            context.getString(
                                R.string.settings_backup_import_failed_format,
                                error.message ?: context.getString(R.string.settings_backup_error_read_file),
                            ),
                        )
                    },
                )
            }
        }
    }

    return SettingsBackupControls(
        backupMessage = backupMessage,
        libraryBackupMessage = libraryBackupMessage,
        libraryBackupEnabled = mediaRepository != null,
        onExportSettings = { exportLauncher.launch(BACKUP_FILE_NAME) },
        onImportSettings = {
            importLauncher.launch(arrayOf("application/json", "text/plain"))
        },
        onExportLibrary = { libraryExportLauncher.launch(LIBRARY_BACKUP_FILE_NAME) },
        onImportLibrary = {
            libraryImportLauncher.launch(arrayOf("*/*"))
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
    BackupDecodeError.FIELD_TYPE_ERROR -> failure.fieldName?.let { field ->
        context.getString(R.string.settings_backup_error_field_type_format, field)
    } ?: failure.message
    else -> failure.message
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
    BackupDecodeError.FIELD_TYPE_ERROR -> failure.fieldName?.let { field ->
        context.getString(R.string.settings_backup_error_field_type_format, field)
    } ?: failure.message
    BackupDecodeError.FIELD_VALUE_INVALID -> failure.fieldName?.let { field ->
        context.getString(R.string.settings_backup_error_field_value_format, field)
    } ?: failure.message
    BackupDecodeError.ENTRY_NOT_OBJECT -> failure.position?.let { position ->
        context.getString(R.string.settings_backup_error_entry_not_object_format, position)
    } ?: failure.message
    BackupDecodeError.ENTRY_MISSING_URI -> failure.position?.let { position ->
        context.getString(R.string.settings_backup_error_entry_missing_uri_format, position)
    } ?: failure.message
    BackupDecodeError.ENTRY_EMPTY_URI -> failure.position?.let { position ->
        context.getString(R.string.settings_backup_error_entry_empty_uri_format, position)
    } ?: failure.message
    BackupDecodeError.ENTRY_STRUCTURE_INVALID -> context.getString(
        R.string.settings_backup_error_entry_structure,
    )
    else -> failure.message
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
