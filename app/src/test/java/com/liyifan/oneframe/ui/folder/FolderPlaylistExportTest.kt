/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test.testing.KotlinSourceScanner；依赖主源码 ui.folder（PLAYLIST_EXPORT_MIME_TYPE、playlistSourceName、folderPlaylistExportRejectionMessageSpec）与 ui.components（M3uPlaylistExportRejection、M3U_EXPORT_MAX_ENTRY_COUNT、M3U_EXPORT_MAX_PAYLOAD_BYTES）
[OUTPUT]: 导出 FolderPlaylistExportTest（MIME 常量、来源文件夹名回退、超限拒绝文案映射与控制器/导出适配层拒绝接线门禁测试）
[POS]: ui/folder 的单元测试。锁定 M3U8 的 SAF MIME、文件名来源回退规则，以及条目过多/文件过大拒绝文案不引导重试且与真实写入失败分流。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.R
import com.liyifan.oneframe.testing.KotlinSourceScanner
import com.liyifan.oneframe.ui.components.M3U_EXPORT_MAX_ENTRY_COUNT
import com.liyifan.oneframe.ui.components.M3U_EXPORT_MAX_PAYLOAD_BYTES
import com.liyifan.oneframe.ui.components.M3uPlaylistExportRejection
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderPlaylistExportTest {
    @Test
    fun mime_is_stable() {
        assertEquals("audio/x-mpegurl", PLAYLIST_EXPORT_MIME_TYPE)
    }

    @Test
    fun source_name_prefers_folder_name_then_last_path_segment() {
        assertEquals("电影", playlistSourceName("电影", "动画/合集"))
        assertEquals("合集", playlistSourceName(null, "动画/合集"))
        assertEquals("合集", playlistSourceName("   ", "动画/合集"))
        assertEquals("合集", playlistSourceName(null, "合集"))
        assertEquals("", playlistSourceName(null, ""))
    }

    @Test
    fun rejection_messages_distinguish_too_many_entries_and_too_large() {
        assertNull(folderPlaylistExportRejectionMessageSpec(M3uPlaylistExportRejection.EMPTY))
        val tooMany = folderPlaylistExportRejectionMessageSpec(M3uPlaylistExportRejection.ENTRY_COUNT_LIMIT)
        assertNotNull(tooMany)
        assertEquals(R.string.folder_playlist_export_too_many_entries, tooMany?.messageRes)
        assertEquals(M3U_EXPORT_MAX_ENTRY_COUNT, tooMany?.formatArg)

        val tooLarge = folderPlaylistExportRejectionMessageSpec(M3uPlaylistExportRejection.PAYLOAD_BYTE_LIMIT)
        assertNotNull(tooLarge)
        assertEquals(R.string.folder_playlist_export_too_large, tooLarge?.messageRes)
        assertEquals(M3U_EXPORT_MAX_PAYLOAD_BYTES / 1024, tooLarge?.formatArg)
        assertNotEquals(tooMany?.messageRes, tooLarge?.messageRes)
    }

    @Test
    fun rejection_wiring_and_strings_do_not_advise_retry() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val controller = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/components/M3uPlaylistExportController.kt")
                .readText(Charsets.UTF_8),
        )
        assertTrue(
            "导出控制器必须接受可选 onRejected 区分条目数/字节上限拒绝",
            controller.contains("onRejected: ((M3uPlaylistExportRejection) -> Unit)? = null") &&
                controller.contains("M3uPlaylistExportRejection.ENTRY_COUNT_LIMIT") &&
                controller.contains("M3uPlaylistExportRejection.PAYLOAD_BYTE_LIMIT") &&
                controller.contains("rejectionHandler(plan.reason)"),
        )
        val exporter = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/folder/FolderPlaylistExporter.kt")
                .readText(Charsets.UTF_8),
        )
        assertTrue(
            "目录导出适配层必须消费拒绝原因并映射本地文案",
            exporter.contains("onRejected = { reason ->") &&
                exporter.contains("folderPlaylistExportRejectionMessage(context, reason)?.let(onMessage)"),
        )
        val resRoot = File(workingDir, "app/src/main/res")
        val zhStrings = File(resRoot, "values/strings_folder.xml").readText(Charsets.UTF_8)
        val enStrings = File(resRoot, "values-en/strings_folder.xml").readText(Charsets.UTF_8)
        listOf(zhStrings, enStrings).forEach { xml ->
            val tooMany = Regex("name=\"folder_playlist_export_too_many_entries\">([^<]+)<")
                .find(xml)?.groupValues?.get(1)
            val tooLarge = Regex("name=\"folder_playlist_export_too_large\">([^<]+)<")
                .find(xml)?.groupValues?.get(1)
            assertNotNull(tooMany)
            assertNotNull(tooLarge)
            listOf(tooMany!!, tooLarge!!).forEach { text ->
                assertFalse(
                    "上限拒绝文案不得引导重试: $text",
                    text.contains("重试") || text.contains("retry", ignoreCase = true),
                )
            }
        }
    }
}
