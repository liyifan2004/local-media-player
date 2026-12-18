/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取 ui/settings/SettingsBackupSection.kt、SettingsBackupViewModel.kt 与 strings_settings 中英资源
[OUTPUT]: 导出 SettingsBackupExportPreflightTest（媒体库备份导出先校验载荷再打开文件选择器、结果回调再次校验并删除超限空文件、超限文案给出可行减项步骤，2 个用例）
[POS]: test/ui/settings 的媒体库备份导出回归门禁。锁定额度超限时不留 0 字节文件且提示可行操作。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupExportPreflightTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    private fun backupSources(): String = listOf(
        "ui/settings/SettingsBackupSection.kt",
        "ui/settings/SettingsBackupViewModel.kt",
    ).joinToString("\n") { source(it) }

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun library_export_validates_payload_before_launching_create_document() {
        val section = backupSources()
        val exportStart = section.indexOf("onExportLibrary = {")
        assertTrue("找不到 onExportLibrary 导出入口", exportStart >= 0)
        val launchIndex = section.indexOf("libraryExportLauncher.launch", exportStart)
        val preflightCheckIndex = section.indexOf("isLibraryBackupWithinLimit(payload)", exportStart)
        assertTrue("导出入口必须先启动系统文件选择器", launchIndex >= 0)
        assertTrue("导出入口必须在打开文件选择器前校验载荷大小", preflightCheckIndex in 0 until launchIndex)
        assertTrue(
            "导出入口在预检阶段于 IO 生成载荷并在超限时直接提示",
            section.contains("LibraryBackupExportPreflight.TooLarge") &&
                section.contains("settings_library_backup_export_too_large"),
        )
        assertTrue(
            "结果回调再次校验超限并尽力删除已创建的空文件",
            section.contains("appContext.contentResolver.delete(uri, null, null)"),
        )
    }

    @Test
    fun too_large_copy_explains_no_file_created_and_actionable_reduction_steps() {
        val zh = resource("values/strings_settings.xml")
        val en = resource("values-en/strings_settings.xml")
        assertTrue("中文超限文案需说明未创建文件", zh.contains("未创建备份文件"))
        assertTrue("中文超限文案需给出取消收藏步骤", zh.contains("取消部分收藏"))
        assertTrue("中文超限文案需给出移除标签步骤", zh.contains("移除不用的标签"))
        assertTrue("中文超限文案需给出重置播放历史进度步骤", zh.contains("播放历史中重置"))
        assertTrue("英文超限文案需说明未创建文件", en.contains("no backup file was created"))
        assertTrue("英文超限文案需给出取消收藏步骤", en.contains("Remove some favorites"))
        assertTrue("英文超限文案需给出移除标签步骤", en.contains("delete unused tags"))
        assertTrue("英文超限文案需给出重置历史进度步骤", en.contains("Playback history"))
        assertTrue("中英均需补充生成失败文案", zh.contains("\"settings_backup_error_build_export\"") && en.contains("\"settings_backup_error_build_export\""))
    }
}
