/*
[INPUT]: 依赖 Android Context/Uri、ActivityResultContracts（CreateDocument/OpenDocument）、Compose rememberLauncherForActivityResult、rememberCoroutineScope、SnackbarHostState、LocalContext、Material3（MaterialTheme、Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTextButton）、foundation（heightIn）、ui.res.stringResource 与 semantics（liveRegion、paneTitle、stateDescription）；依赖 data.AppSettingsRepository 与 data.MediaRepository（含 observeAllItems/observeHiddenItems 预览现有 URI）；依赖 domain.AppSettings、AppSettingsBackup、LibraryBackup、LibraryBackupEntry 与 BackupDecodeError；依赖 R.string 的 settings_* 字符串资源；依赖 ui.theme（Spacing、appColors）、util.AppLog、Dispatchers.IO、combine、first、launch 与 withContext；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 PendingBackupImport（SettingsImport/LibraryImport 待确认摘要）、encodePendingBackupImport/decodePendingBackupImport、SettingsBackupControls（含备份结果文案、媒体库备份可用性开关、settingsBusy/libraryBusy 进行中状态、导出/导入回调与待确认导入状态/确认/取消回调）、rememberSettingsBackupControls、BackupImportConfirmDialog 可组合函数，以及错误资源映射函数 settingsBackupErrorMessage(context, failure) 与 libraryBackupErrorMessage(context, failure)
[POS]: ui/settings 的设置备份与媒体库备份文件读写与确认层。读取阶段超限抛出 BackupFileTooLargeException 并映射为 FILE_TOO_LARGE 专门上限文案（含待确认导入重读），其余读取异常映射为无法读取所选文件；SettingsRoute 调用 rememberSettingsBackupControls 获取回调与状态后传给 SettingsScreen；本文件独占 JSON 文件选择器、64KB/512KB 读取上限校验与结果 Snackbar 上报；媒体库导出先在 IO 预生成载荷并检查 UTF-8 编码大小不超过 LibraryBackup.MAX_BYTES，超限时在创建系统文件前直接提示可行减项办法且不留下 0 字节空文件，选择目标文件后写入前再次校验并在超限时尽力删除空文件；待确认导入经 rememberSaveable 仅保存来源 URI 与摘要计数，确认时在 IO 重新读取并解码，避免 TransactionTooLarge，设置与媒体库导入统一使用通配 MIME 过滤后再由解码层校验，导出与导入选文件及读写期间以 settingsBusy/libraryBusy 禁用按钮防重复触发；读写失败映射为可读原因而不拼接原始异常 message；解码失败按 BackupDecodeError 映射中英资源（NOT_SETTINGS_BACKUP 提示非法设置备份且不覆盖），未知类型回退通用损坏提示；导入确认弹窗标题带 heading 语义；导入确认弹窗展示后果与不可撤销说明，确认后经导入中禁用防重复再写库，支持 returnFocusRequester 关闭归还；待确认导入只经 rememberSaveable 保存来源文件 URI 与摘要计数（不再保存完整 512KB JSON，避免 TransactionTooLarge），确认时在 IO 重新读取并解码该 URI，旋转恢复仍可继续；取消或返回键仅清空待确认数据不写库；导入中禁用确认/取消按钮文字按 enabled 取 textTertiary。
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
import androidx.compose.ui.semantics.heading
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
import com.liyifan.oneframe.util.AppLog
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

/** 媒体库导出内容是否落在 512KB 导入上限内（同时检查字符数与 UTF-8 字节数，与解码门禁一致）。 */
internal fun isLibraryBackupWithinLimit(
    encoded: String,
    maxBytes: Int = LibraryBackup.MAX_BYTES,
): Boolean = encoded.length <= maxBytes && encoded.toByteArray(Charsets.UTF_8).size <= maxBytes

/** 将待确认导入编码为可随 rememberSaveable 恢复的单行轻量文本（仅来源 URI 与摘要计数）；null 表示无待确认导入。 */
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

private sealed interface LibraryBackupExportOutcome {
    data class Exported(val count: Int) : LibraryBackupExportOutcome
    data object TooLarge : LibraryBackupExportOutcome
    data object Failed : LibraryBackupExportOutcome
}

private sealed interface LibraryBackupExportPreflight {
    data object Ready : LibraryBackupExportPreflight
    data object TooLarge : LibraryBackupExportPreflight
    data object Failed : LibraryBackupExportPreflight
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
                                        setPendingImport(
                                            PendingBackupImport.SettingsImport(sourceUri = uri.toString()),
                                        )
                                    }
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
                                    backupReadFailureMessage(context, error),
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
                    val outcome = withContext(Dispatchers.IO) {
                        try {
                            val entries = target.backup.exportLibraryBackupEntries()
                            val payload = LibraryBackup.encode(entries)
                            if (!isLibraryBackupWithinLimit(payload)) {
                                runCatching { context.contentResolver.delete(uri, null, null) }
                                LibraryBackupExportOutcome.TooLarge
                            } else {
                                writeBackupText(context, uri, payload)
                                LibraryBackupExportOutcome.Exported(entries.size)
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            LibraryBackupExportOutcome.Failed
                        }
                    }
                    reportLibraryBackupResult(
                        when (outcome) {
                            is LibraryBackupExportOutcome.Exported -> context.resources.getQuantityString(
                                R.plurals.settings_library_backup_export_success_format,
                                outcome.count,
                                outcome.count,
                            )

                            LibraryBackupExportOutcome.TooLarge -> context.getString(
                                R.string.settings_library_backup_export_too_large,
                            )

                            LibraryBackupExportOutcome.Failed -> context.getString(
                                R.string.settings_backup_export_failed_format,
                                context.getString(R.string.settings_backup_error_write_file),
                            )
                        },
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
                                                    sourceUri = uri.toString(),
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
                        onFailure = { error ->
                            reportLibraryBackupResult(
                                context.getString(
                                    R.string.settings_backup_import_failed_format,
                                    backupReadFailureMessage(context, error),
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
                        val decodedResult = withContext(Dispatchers.IO) {
                            try {
                                val raw = readBackupText(
                                    context,
                                    Uri.parse(pending.sourceUri),
                                    AppSettingsBackup.MAX_BYTES,
                                    SETTINGS_BACKUP_LIMIT_LABEL,
                                )
                                Result.success(AppSettingsBackup.decode(raw))
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                Result.failure(error)
                            }
                        }
                        val failureMessage = if (decodedResult.isFailure) {
                            context.getString(
                                R.string.settings_backup_import_failed_format,
                                backupReadFailureMessage(
                                    context,
                                    decodedResult.exceptionOrNull() ?: IllegalStateException(),
                                ),
                            )
                        } else {
                            when (val decoded = decodedResult.getOrThrow()) {
                                is AppSettingsBackup.DecodeResult.Success -> try {
                                    repository.applyBackup(decoded.settings)
                                    null
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (error: Exception) {
                                    context.getString(
                                        R.string.settings_backup_import_failed_format,
                                        context.getString(R.string.settings_backup_error_write_file),
                                    )
                                }

                                is AppSettingsBackup.DecodeResult.Failure ->
                                    settingsBackupErrorMessage(context, decoded)
                            }
                        }
                        setPendingImport(null)
                        importInProgress = false
                        reportBackupResult(
                            failureMessage ?: context.getString(R.string.settings_backup_import_success),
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
                            val decodedResult = withContext(Dispatchers.IO) {
                                try {
                                    val raw = readBackupText(
                                        context,
                                        Uri.parse(pending.sourceUri),
                                        LibraryBackup.MAX_BYTES,
                                        LIBRARY_BACKUP_LIMIT_LABEL,
                                    )
                                    Result.success(LibraryBackup.decode(raw))
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (error: Exception) {
                                    Result.failure(error)
                                }
                            }
                            if (decodedResult.isFailure) {
                                setPendingImport(null)
                                importInProgress = false
                                reportLibraryBackupResult(
                                    context.getString(
                                        R.string.settings_backup_import_failed_format,
                                        backupReadFailureMessage(
                                            context,
                                            decodedResult.exceptionOrNull() ?: IllegalStateException(),
                                        ),
                                    ),
                                )
                            } else {
                                when (val decoded = decodedResult.getOrThrow()) {
                                    is LibraryBackup.DecodeResult.Failure -> {
                                        setPendingImport(null)
                                        importInProgress = false
                                        reportLibraryBackupResult(
                                            libraryBackupErrorMessage(context, decoded),
                                        )
                                    }

                                    is LibraryBackup.DecodeResult.Success -> {
                                        val imported = withContext(Dispatchers.IO) {
                                            runCatching {
                                                target.backup.importLibraryBackup(decoded.entries)
                                            }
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
                                                        append(
                                                            context.getString(
                                                                R.string.settings_library_backup_skipped_hint,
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
                                            onFailure = {
                                                reportLibraryBackupResult(
                                                    context.getString(
                                                        R.string.settings_backup_import_failed_format,
                                                        context.getString(
                                                            R.string.settings_library_backup_error_write_library,
                                                        ),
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
            val target = mediaRepository
            if (target != null && !libraryBusy && !importInProgress && pendingImport == null) {
                libraryBusy = true
                scope.launch {
                    val preflight = withContext(Dispatchers.IO) {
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
                    when (preflight) {
                        LibraryBackupExportPreflight.Ready -> {
                            runCatching { libraryExportLauncher.launch(LIBRARY_BACKUP_FILE_NAME) }
                                .onFailure {
                                    libraryBusy = false
                                    reportLibraryBackupResult(
                                        context.getString(
                                            R.string.settings_backup_export_failed_format,
                                            context.getString(R.string.settings_backup_error_build_export),
                                        ),
                                    )
                                }
                        }
                        LibraryBackupExportPreflight.TooLarge -> {
                            libraryBusy = false
                            reportLibraryBackupResult(
                                context.getString(R.string.settings_library_backup_export_too_large),
                            )
                        }
                        LibraryBackupExportPreflight.Failed -> {
                            libraryBusy = false
                            reportLibraryBackupResult(
                                context.getString(
                                    R.string.settings_backup_export_failed_format,
                                    context.getString(R.string.settings_backup_error_build_export),
                                ),
                            )
                        }
                    }
                }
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
    BackupDecodeError.NOT_SETTINGS_BACKUP -> context.getString(
        R.string.settings_backup_error_not_settings,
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
                throw BackupFileTooLargeException(limitLabel)
            }
            output.write(buffer, 0, read)
        }
        output.toByteArray()
    }
    return bytes.toString(Charsets.UTF_8)
}
