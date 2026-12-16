/*
[INPUT]: 依赖 Android Context/Uri、ActivityResultContracts（CreateDocument/OpenDocument）、Compose rememberLauncherForActivityResult、rememberCoroutineScope、SnackbarHostState、LocalContext；依赖 data.AppSettingsRepository 与 data.MediaRepository；依赖 domain.AppSettingsBackup 与 domain.LibraryBackup；依赖 Dispatchers.IO、launch、withContext 与 ByteArrayOutputStream
[OUTPUT]: 导出 SettingsBackupControls（含备份结果文案、媒体库备份可用性开关与四个导出/导入回调）与 rememberSettingsBackupControls 可组合函数
[POS]: ui/settings 的设置备份与媒体库备份文件读写层。SettingsRoute 调用 rememberSettingsBackupControls 获取回调与状态后传给 SettingsScreen；本文件独占 JSON 文件选择器、64KB/512KB 读取上限校验与结果 Snackbar 上报；媒体库备份导出经 MediaRepository.backup.exportLibraryBackupEntries、导入经 MediaRepository.backup.importLibraryBackup；导出/导入文案涵盖进度、收藏与标签，并在导入结果中追加新增标签关联数与标签失败数提示。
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
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.AppSettingsBackup
import com.liyifan.oneframe.domain.LibraryBackup
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BACKUP_FILE_NAME = "oneframe-settings.json"
private const val LIBRARY_BACKUP_FILE_NAME = "oneframe-library-backup.json"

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
                        onSuccess = { "设置已导出" },
                        onFailure = { error -> "导出失败：${error.message ?: "无法写入所选文件"}" },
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
                        val raw = readBackupText(context, uri, AppSettingsBackup.MAX_BYTES, "64KB")
                        AppSettingsBackup.decode(raw)
                    }
                }
                result.fold(
                    onSuccess = { decoded ->
                        when (decoded) {
                            is AppSettingsBackup.DecodeResult.Success -> {
                                repository.applyBackup(decoded.settings)
                                reportBackupResult("设置已导入并生效")
                            }
                            is AppSettingsBackup.DecodeResult.Failure -> {
                                reportBackupResult(decoded.message)
                            }
                        }
                    },
                    onFailure = { error ->
                        reportBackupResult("导入失败：${error.message ?: "无法读取所选文件"}")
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
                        onSuccess = { count -> "已导出 $count 条媒体记录（进度、收藏与标签）" },
                        onFailure = { error -> "导出失败：${error.message ?: "无法写入所选文件"}" },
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
                        val raw = readBackupText(context, uri, LibraryBackup.MAX_BYTES, "512KB")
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
                                                append("，恢复 ${stats.tagsAdded} 个标签关联")
                                            }
                                            if (stats.tagFailures > 0) {
                                                append("，${stats.tagFailures} 个标签恢复失败")
                                            }
                                        }
                                        reportLibraryBackupResult(
                                            "已恢复 ${stats.updated} 条，跳过 ${stats.skipped} 条$tagSummary",
                                        )
                                    },
                                    onFailure = { error ->
                                        reportLibraryBackupResult(
                                            "导入失败：${error.message ?: "无法写入媒体库"}",
                                        )
                                    },
                                )
                            }
                            is LibraryBackup.DecodeResult.Failure -> {
                                reportLibraryBackupResult(result.message)
                            }
                        }
                    },
                    onFailure = { error ->
                        reportLibraryBackupResult("导入失败：${error.message ?: "无法读取所选文件"}")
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

private fun writeBackupText(context: Context, uri: Uri, text: String) {
    val stream = context.contentResolver.openOutputStream(uri)
        ?: throw IllegalStateException("无法打开所选文件")
    stream.use { output ->
        output.write(text.toByteArray(Charsets.UTF_8))
    }
}

private fun readBackupText(context: Context, uri: Uri, maxBytes: Int, limitLabel: String): String {
    val stream = context.contentResolver.openInputStream(uri)
        ?: throw IllegalStateException("无法打开所选文件")
    val bytes = stream.use { input ->
        val buffer = ByteArray(8 * 1024)
        val output = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) throw IllegalArgumentException("备份文件超过 $limitLabel 上限")
            output.write(buffer, 0, read)
        }
        output.toByteArray()
    }
    return bytes.toString(Charsets.UTF_8)
}
