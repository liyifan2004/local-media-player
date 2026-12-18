/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取主源码 ui/settings/SettingsBackupSection.kt 与 SettingsBackupViewModel.kt
[OUTPUT]: 导出 SettingsBackupReadFailureTest（读取超限异常归类为 TOO_LARGE 并映射专门文案、普通读取异常归类为 READ_FAILED，源码门禁确认读取/导入/确认重读均使用超限专用异常与文案）
[POS]: ui/settings 的备份读取失败映射单元测试，锁定超限不再被映射为通用读取失败。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupReadFailureTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    @Test
    fun too_large_exception_maps_to_too_large_kind_and_others_to_read_failed() {
        assertEquals(
            BackupReadFailureKind.TOO_LARGE,
            classifyBackupReadFailure(BackupFileTooLargeException("64KB")),
        )
        assertEquals(
            BackupReadFailureKind.TOO_LARGE,
            classifyBackupReadFailure(BackupFileTooLargeException("512KB")),
        )
        assertEquals(
            BackupReadFailureKind.READ_FAILED,
            classifyBackupReadFailure(IOException("stream closed")),
        )
        assertEquals(
            BackupReadFailureKind.READ_FAILED,
            classifyBackupReadFailure(IllegalStateException("cannot open")),
        )
    }

    @Test
    fun backup_section_throws_dedicated_limit_exception_and_maps_read_failures_through_helper() {
        val sources = KotlinSourceScanner.kotlinSources(mainJavaDir)
        val source = listOf(
            "ui/settings/SettingsBackupSection.kt",
            "ui/settings/SettingsBackupViewModel.kt",
        ).joinToString("\n") { path ->
            sources.first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
                .readText(Charsets.UTF_8)
        }
        val code = KotlinSourceScanner.maskNonCode(source)
        assertTrue(
            "读取超限必须抛出 BackupFileTooLargeException",
            code.contains("throw BackupFileTooLargeException(limitLabel)"),
        )
        assertTrue(
            "读取阶段失败必须经 backupReadFailureMessage 映射专门超限文案",
            Regex("""backupReadFailureMessage\s*\(""").findAll(code).count() >= 4,
        )
        assertTrue(
            "备份导入 onFailure 不得再无条件使用通用读取失败文案",
            Regex("""onFailure\s*=\s*\{\s*report(?:Library)?BackupResult\(\s*context\.getString\(\s*R\.string\.settings_backup_import_failed_format,\s*context\.getString\(\s*R\.string\.settings_backup_error_read_file""").find(code) == null,
        )
    }
}
