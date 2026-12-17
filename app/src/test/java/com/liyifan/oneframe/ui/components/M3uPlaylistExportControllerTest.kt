/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.components（exportableM3uEntries、suggestedM3uPlaylistExportFileName、createM3uPlaylistExportPayload、encodeM3uPlaylistExportPayload、decodeM3uPlaylistExportPayload）、domain（M3uEntry、M3uPlaylistPolicy）与 ui/components/M3uPlaylistExportController.kt 源码
[OUTPUT]: 导出 M3uPlaylistExportControllerTest（可导出条目过滤、空条目返回 null、建议文件名规则、载荷快照、rememberSaveable 编码往返、损坏编码回退 null 与 pending 状态恢复源码门禁测试）
[POS]: ui/components 的公共 M3U 导出控制器单元测试。锁定空白/控制字符 URI 过滤、条目顺序与数量、建议文件名复用 M3uPlaylistPolicy 规则、待导出载荷编码可配置重建恢复，以及 Uri 非空但载荷缺失时回调 Failure 不静默。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uPlaylistExportControllerTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    @Test
    fun exportable_entries_filter_blank_and_control_uris_keeping_order() {
        val entries = listOf(
            M3uEntry(title = "一", uri = "content://media/1"),
            M3uEntry(title = "空白", uri = "   "),
            M3uEntry(title = "二", uri = "content://media/2"),
            M3uEntry(title = "控制", uri = "content://media/\n3"),
        )
        assertEquals(
            listOf(
                M3uEntry(title = "一", uri = "content://media/1"),
                M3uEntry(title = "二", uri = "content://media/2"),
            ),
            exportableM3uEntries(entries),
        )
    }

    @Test
    fun payload_is_null_when_no_exportable_entries_remain() {
        assertNull(
            createM3uPlaylistExportPayload(
                entries = listOf(
                    M3uEntry(title = "空白", uri = ""),
                    M3uEntry(title = "控制", uri = "content://media/\t1"),
                ),
                suggestedFileName = "x.m3u8",
            ),
        )
        assertNull(
            createM3uPlaylistExportPayload(
                entries = emptyList(),
                suggestedFileName = "x.m3u8",
            ),
        )
    }

    @Test
    fun payload_filters_entries_and_keeps_suggested_file_name() {
        val payload = createM3uPlaylistExportPayload(
            entries = listOf(
                M3uEntry(title = "第一集", uri = "content://media/1", durationMs = 12_500L),
                M3uEntry(title = "无效", uri = " "),
                M3uEntry(title = "第二集", uri = "content://media/2", durationMs = -1L),
            ),
            suggestedFileName = "我的收藏_20261217_1200.m3u8",
        )!!
        assertEquals(2, payload.entries.size)
        assertEquals("我的收藏_20261217_1200.m3u8", payload.suggestedFileName)
        assertEquals(
            "#EXTM3U\n#EXTINF:12,第一集\ncontent://media/1\n#EXTINF:-1,第二集\ncontent://media/2\n",
            M3uPlaylistPolicy.buildM3u(payload.entries),
        )
    }

    @Test
    fun suggested_file_name_sanitizes_source_name_with_given_time_zone() {
        assertEquals(
            "我的收藏测试_19700101_0000.m3u8",
            suggestedM3uPlaylistExportFileName(
                sourceName = "我的收藏/测试",
                nowMs = 0L,
                timeZone = utc,
            ),
        )
        assertEquals(
            M3uPlaylistPolicy.suggestedFileName("播放历史", 1_766_000_000_000L, utc),
            suggestedM3uPlaylistExportFileName("播放历史", 1_766_000_000_000L, utc),
        )
    }

    @Test
    fun export_payload_round_trips_through_saved_encoding() {
        val payload = M3uPlaylistExportPayload(
            entries = listOf(
                M3uEntry(
                    title = "第一集 | 带竖线,逗号\n换行 😀",
                    uri = "content://media/external/audio/media/1",
                    durationMs = 12_500L,
                ),
                M3uEntry(
                    title = "",
                    uri = "https://example.com/media/a.m3u8?token=1&part=2",
                    durationMs = -1L,
                ),
            ),
            suggestedFileName = "我的收藏_20261217_1200.m3u8",
        )
        val encoded = encodeM3uPlaylistExportPayload(payload)
        val decoded = decodeM3uPlaylistExportPayload(encoded)
        assertEquals(payload, decoded)
        assertEquals(encoded, encodeM3uPlaylistExportPayload(decoded!!))
    }

    @Test
    fun corrupted_export_payload_encoding_decodes_to_null() {
        assertNull(decodeM3uPlaylistExportPayload(emptyList()))
        assertNull(decodeM3uPlaylistExportPayload(listOf("m3u-export-v1", "x.m3u8")))
        assertNull(
            decodeM3uPlaylistExportPayload(
                listOf("wrong-version", "x.m3u8", "1", "标题", "content://media/1", "0"),
            ),
        )
        assertNull(
            decodeM3uPlaylistExportPayload(
                listOf("m3u-export-v1", "x.m3u8", "1", "标题", "content://media/1", "bad"),
            ),
        )
        assertNull(
            decodeM3uPlaylistExportPayload(
                listOf("m3u-export-v1", "x.m3u8", "1", "标题", "   ", "0"),
            ),
        )
        assertNull(
            decodeM3uPlaylistExportPayload(
                listOf("m3u-export-v1", "x.m3u8", "2", "标题", "content://media/1", "0"),
            ),
        )
        assertNull(decodeM3uPlaylistExportPayload(listOf("m3u-export-v1", "x.m3u8", "0")))
        assertNull(decodeM3uPlaylistExportPayload(listOf("m3u-export-v1", "x.m3u8", "-1")))
        val valid = encodeM3uPlaylistExportPayload(
            M3uPlaylistExportPayload(
                entries = listOf(M3uEntry(title = "一", uri = "content://media/1", durationMs = 0L)),
                suggestedFileName = "x.m3u8",
            ),
        )
        assertNull(decodeM3uPlaylistExportPayload(valid.dropLast(1)))
    }

    @Test
    fun pending_export_is_saved_and_missing_payload_reports_failure() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val source = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first {
                KotlinSourceScanner.relativePath(it, mainJavaDir) ==
                    "ui/components/M3uPlaylistExportController.kt"
            }
            .readText(Charsets.UTF_8)
        val code = KotlinSourceScanner.maskNonCode(source)
        assertTrue(
            "pendingExport 必须经 rememberSaveable + M3uPlaylistExportPayloadSaver 保存以扛配置重建",
            code.contains("var pendingExport by rememberSaveable(stateSaver = M3uPlaylistExportPayloadSaver)"),
        )
        assertTrue(
            "M3uPlaylistExportPayloadSaver 必须经 encode/decode 保存条目标题、URI 与建议文件名",
            code.contains("internal val M3uPlaylistExportPayloadSaver") &&
                code.contains("encodeM3uPlaylistExportPayload") &&
                code.contains("decodeM3uPlaylistExportPayload"),
        )
        assertTrue(
            "Uri 非空但待导出快照缺失时必须回调 Failure 避免静默返回",
            Regex(
                """if\s*\(\s*pending\s*==\s*null\s*\)\s*\{[^}]*latestOnResult\s*\(\s*M3uPlaylistExportResult\.Failure\s*\)""",
            ).containsMatchIn(code),
        )
        assertNotNull(M3uPlaylistExportPayloadSaver)
    }
}
