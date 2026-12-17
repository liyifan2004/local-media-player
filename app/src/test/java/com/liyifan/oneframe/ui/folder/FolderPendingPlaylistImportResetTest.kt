/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner 与主源码 ui.folder.shouldClearPendingPlaylistImport、FolderPlaylistImporter.kt 源码
[OUTPUT]: 导出 FolderPendingPlaylistImportResetTest（resetKey 变化判定纯规则 1 个用例、rememberSaveable lastResetKey 首帧与配置重建不清空的源码门禁 1 个用例）
[POS]: test/ui/folder 的 M3U 待确认弹窗配置重建门禁。锁定旋转/配置重建后 pendingImport 保留且弹窗不消失，仅目录或路径真正变化时清空待确认状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderPendingPlaylistImportResetTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    @Test
    fun pending_import_clears_only_when_reset_key_actually_changes() {
        assertFalse(shouldClearPendingPlaylistImport(null, null))
        assertFalse(shouldClearPendingPlaylistImport("(1, )", "(1, )"))
        assertFalse(shouldClearPendingPlaylistImport("(1, Movies)", "(1, Movies)"))
        assertTrue(shouldClearPendingPlaylistImport("(1, Movies)", "(1, Movies/2024)"))
        assertTrue(shouldClearPendingPlaylistImport("(1, )", "(2, )"))
        assertTrue(shouldClearPendingPlaylistImport(null, "(1, )"))
    }

    @Test
    fun importer_remembers_last_reset_key_and_skips_clearing_on_first_frame_or_recreation() {
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir).first {
            KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/FolderPlaylistImporter.kt"
        }.readText(Charsets.UTF_8)
        val code = KotlinSourceScanner.maskNonCode(source)
        assertTrue(
            "resetKey 必须归一化为可保存字符串并以 rememberSaveable 记录上次值",
            code.contains("val normalizedResetKey = resetKey?.toString()") &&
                code.contains("var lastResetKey by rememberSaveable { mutableStateOf(normalizedResetKey) }"),
        )
        assertTrue(
            "仅 shouldClearPendingPlaylistImport 判定为真正变化时才清空待确认状态",
            code.contains("LaunchedEffect(normalizedResetKey)") &&
                code.contains("if (shouldClearPendingPlaylistImport(lastResetKey, normalizedResetKey))") &&
                code.contains("setPendingImport(null)"),
        )
        assertTrue(
            "每次 effect 结束后必须更新 lastResetKey",
            code.contains("lastResetKey = normalizedResetKey"),
        )
        assertFalse(
            "不得再在 resetKey 首帧 LaunchedEffect 中无条件清空待确认状态",
            code.contains("LaunchedEffect(resetKey)"),
        )
    }
}
