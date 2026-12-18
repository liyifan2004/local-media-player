/*
[INPUT]: 依赖 JUnit 4、java.io.File、kotlinx.coroutines.test（runTest、advanceUntilIdle）与 test/testing.KotlinSourceScanner；依赖主源码 ui.components（exportableM3uEntries、suggestedM3uPlaylistExportFileName、m3uPlaylistExportPayloadSizeBytes、planM3uPlaylistExport、createM3uPlaylistExportPayload、M3uPlaylistExportSessionStore、M3uPlaylistExportExecutor、M3uPlaylistExportRunState、M3uPlaylistExportSavedState、encode/decodeM3uPlaylistExportSavedState、M3U_EXPORT_MAX_ENTRY_COUNT、M3U_EXPORT_MAX_PAYLOAD_BYTES）与 domain（M3uEntry、M3uPlaylistPolicy）
[OUTPUT]: 导出 M3uPlaylistExportControllerTest（可导出条目过滤、空条目返回 null、建议文件名规则、载荷快照、条目数与字节上限边界及超限拒绝、轻量保存状态编码往返与损坏回退、进程内缓存 token 恢复/缺失/逐出、进程级导出执行器完成与重建恢复、以及源码门禁测试）
[POS]: ui/components 的公共 M3U 导出控制器单元测试。锁定空白/控制字符 URI 过滤、条目顺序与数量、建议文件名复用 M3uPlaylistPolicy 规则、明确的条目数与字节上限拒绝、rememberSaveable 仅保存 token/上限元数据且配置重建经进程内缓存恢复、token 丢失回调 Failure 不静默、导出写入移出组合域后进程级执行器状态与结果可恢复，并门禁组合内使用生命周期感知的 collectAsStateWithLifecycle。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import java.util.TimeZone
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)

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
        assertEquals(
            M3uPlaylistExportPlan.Rejected(M3uPlaylistExportRejection.EMPTY),
            planM3uPlaylistExport(emptyList(), "x.m3u8"),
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
    fun entry_count_limit_accepts_boundary_and_rejects_large_playlist() {
        fun entries(count: Int): List<M3uEntry> = List(count) { index ->
            M3uEntry(title = "", uri = "u$index", durationMs = -1L)
        }
        val atLimit = planM3uPlaylistExport(
            entries = entries(M3U_EXPORT_MAX_ENTRY_COUNT),
            suggestedFileName = "x.m3u8",
        )
        assertTrue(atLimit is M3uPlaylistExportPlan.Ready)
        assertEquals(
            M3U_EXPORT_MAX_ENTRY_COUNT,
            (atLimit as M3uPlaylistExportPlan.Ready).payload.entries.size,
        )

        val overLimitEntries = entries(M3U_EXPORT_MAX_ENTRY_COUNT + 1)
        assertEquals(
            M3uPlaylistExportPlan.Rejected(M3uPlaylistExportRejection.ENTRY_COUNT_LIMIT),
            planM3uPlaylistExport(overLimitEntries, "x.m3u8"),
        )
        assertNull(createM3uPlaylistExportPayload(overLimitEntries, "x.m3u8"))
    }

    @Test
    fun payload_byte_limit_rejects_oversized_snapshot() {
        val fileNameBytes = "x.m3u8".toByteArray(Charsets.UTF_8).size
        val durationBytes = (-1L).toString().toByteArray(Charsets.UTF_8).size
        val overhead = fileNameBytes + durationBytes
        val exactFitUri = "a".repeat(M3U_EXPORT_MAX_PAYLOAD_BYTES - overhead)
        val exactFitEntries = listOf(M3uEntry(title = "", uri = exactFitUri, durationMs = -1L))
        assertEquals(
            M3U_EXPORT_MAX_PAYLOAD_BYTES.toLong(),
            m3uPlaylistExportPayloadSizeBytes(
                M3uPlaylistExportPayload(exactFitEntries, "x.m3u8"),
            ),
        )
        val accepted = planM3uPlaylistExport(exactFitEntries, "x.m3u8")
        assertTrue(accepted is M3uPlaylistExportPlan.Ready)

        val oversizedEntries = listOf(
            M3uEntry(title = "", uri = "${exactFitUri}a", durationMs = -1L),
        )
        assertEquals(
            M3U_EXPORT_MAX_PAYLOAD_BYTES.toLong() + 1L,
            m3uPlaylistExportPayloadSizeBytes(
                M3uPlaylistExportPayload(oversizedEntries, "x.m3u8"),
            ),
        )
        assertEquals(
            M3uPlaylistExportPlan.Rejected(M3uPlaylistExportRejection.PAYLOAD_BYTE_LIMIT),
            planM3uPlaylistExport(oversizedEntries, "x.m3u8"),
        )
        assertNull(createM3uPlaylistExportPayload(oversizedEntries, "x.m3u8"))
    }

    @Test
    fun saved_state_round_trips_only_token_and_limit_metadata() {
        val state = M3uPlaylistExportSavedState(
            token = "m3u-7",
            entryCount = 12,
            payloadBytes = 4_096L,
        )
        val encoded = encodeM3uPlaylistExportSavedState(state)
        assertEquals(4, encoded.size)
        assertEquals(state, decodeM3uPlaylistExportSavedState(encoded))
        assertFalse(encoded.any { it.contains("content://") || it.contains("第一集") })
    }

    @Test
    fun corrupted_saved_state_decodes_to_null() {
        assertNull(decodeM3uPlaylistExportSavedState(emptyList()))
        assertNull(decodeM3uPlaylistExportSavedState(listOf("m3u-export-state-v1", "m3u-1")))
        assertNull(
            decodeM3uPlaylistExportSavedState(
                listOf("wrong-version", "m3u-1", "1", "10"),
            ),
        )
        assertNull(
            decodeM3uPlaylistExportSavedState(
                listOf("m3u-export-state-v1", "   ", "1", "10"),
            ),
        )
        assertNull(
            decodeM3uPlaylistExportSavedState(
                listOf("m3u-export-state-v1", "m3u-1", "0", "10"),
            ),
        )
        assertNull(
            decodeM3uPlaylistExportSavedState(
                listOf("m3u-export-state-v1", "m3u-1", (M3U_EXPORT_MAX_ENTRY_COUNT + 1).toString(), "10"),
            ),
        )
        assertNull(
            decodeM3uPlaylistExportSavedState(
                listOf("m3u-export-state-v1", "m3u-1", "1", "bad"),
            ),
        )
        assertNull(
            decodeM3uPlaylistExportSavedState(
                listOf("m3u-export-state-v1", "m3u-1", "1", "-1"),
            ),
        )
        assertNull(
            decodeM3uPlaylistExportSavedState(
                listOf(
                    "m3u-export-state-v1",
                    "m3u-1",
                    "1",
                    (M3U_EXPORT_MAX_PAYLOAD_BYTES + 1).toString(),
                ),
            ),
        )
        assertNull(
            decodeM3uPlaylistExportSavedState(
                listOf("m3u-export-state-v1", "m3u-1", "1", "10", "extra"),
            ),
        )
        val valid = encodeM3uPlaylistExportSavedState(
            M3uPlaylistExportSavedState(token = "m3u-1", entryCount = 1, payloadBytes = 10L),
        )
        assertNotNull(decodeM3uPlaylistExportSavedState(valid))
        assertNull(decodeM3uPlaylistExportSavedState(valid.dropLast(1)))
    }

    @Test
    fun configuration_rebuild_restores_payload_from_process_cache_token() {
        val store = M3uPlaylistExportSessionStore()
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
        val savedState = store.put(payload)
        assertEquals(2, savedState.entryCount)
        assertEquals(m3uPlaylistExportPayloadSizeBytes(payload), savedState.payloadBytes)

        val restoredState = decodeM3uPlaylistExportSavedState(
            encodeM3uPlaylistExportSavedState(savedState),
        )!!
        assertEquals(savedState, restoredState)
        assertEquals(payload, store.take(restoredState.token))
        assertNull("token 消费后再次取回应返回 null 触发 Failure", store.take(restoredState.token))

        val otherProcessStore = M3uPlaylistExportSessionStore()
        assertNull("进程重建后 token 丢失必须返回 null", otherProcessStore.take(restoredState.token))
    }

    @Test
    fun session_store_evicts_oldest_and_discards_on_demand() {
        val store = M3uPlaylistExportSessionStore(maxSessions = 2)
        fun payload(uri: String) = M3uPlaylistExportPayload(
            entries = listOf(M3uEntry(title = "t", uri = uri, durationMs = -1L)),
            suggestedFileName = "x.m3u8",
        )
        val first = store.put(payload("content://media/1"))
        val second = store.put(payload("content://media/2"))
        val third = store.put(payload("content://media/3"))
        assertNull(store.take(first.token))
        assertEquals(listOf("content://media/2"), store.take(second.token)?.entries?.map { it.uri })
        assertEquals(listOf("content://media/3"), store.take(third.token)?.entries?.map { it.uri })

        val discarded = store.put(payload("content://media/4"))
        store.discard(discarded.token)
        assertNull(store.take(discarded.token))
    }

    @Test
    fun pending_export_is_saved_as_lightweight_state_and_missing_token_reports_failure() {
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
            "pendingSavedState 必须经 rememberSaveable + M3uPlaylistExportSavedStateSaver 只保存 token 与上限元数据",
            code.contains("var pendingSavedState by rememberSaveable(stateSaver = M3uPlaylistExportSavedStateSaver)"),
        )
        assertTrue(
            "Saver 必须经 encode/decodeM3uPlaylistExportSavedState 编解码轻量状态",
            code.contains("encodeM3uPlaylistExportSavedState(it)") &&
                code.contains("decodeM3uPlaylistExportSavedState(saved)"),
        )
        assertFalse(
            "rememberSaveable 不得再保存完整条目载荷",
            code.contains("M3uPlaylistExportPayloadSaver") ||
                code.contains("encodeM3uPlaylistExportPayload") ||
                code.contains("decodeM3uPlaylistExportPayload"),
        )
        assertTrue(
            "待导出快照必须经进程内 M3uPlaylistExportSessionStore 按 token 取回",
            code.contains("SharedM3uPlaylistExportStore.put(") &&
                code.contains("SharedM3uPlaylistExportStore.take(state.token)"),
        )
        assertTrue(
            "导出必须先经 planM3uPlaylistExport 校验条目数与字节上限，超限回调 Failure",
            code.contains("planM3uPlaylistExport(") &&
                code.contains("M3uPlaylistExportRejection.ENTRY_COUNT_LIMIT") &&
                code.contains("M3uPlaylistExportRejection.PAYLOAD_BYTE_LIMIT") &&
                Regex(
                    """is\s+M3uPlaylistExportPlan\.Rejected\s*->\s*\{[^}]*M3uPlaylistExportResult\.Failure""",
                ).containsMatchIn(code),
        )
        assertTrue(
            "Uri 非空但待导出 token 丢失时必须回调 Failure 避免静默返回",
            Regex(
                """if\s*\(\s*pending\s*==\s*null\s*\)\s*\{[^}]*latestOnResult\s*\(\s*M3uPlaylistExportResult\.Failure\s*\)""",
            ).containsMatchIn(code),
        )
        assertTrue(
            "写入任务必须交给进程级 M3uPlaylistExportExecutor 而非组合协程作用域",
            code.contains("SharedM3uPlaylistExportExecutor.start(") &&
                code.contains("SharedM3uPlaylistExportExecutor.state.collectAsStateWithLifecycle()") &&
                code.contains("import androidx.lifecycle.compose.collectAsStateWithLifecycle") &&
                !code.contains("import androidx.compose.runtime.collectAsState") &&
                code.contains("M3uPlaylistExportExecutor(") &&
                !code.contains("rememberCoroutineScope()"),
        )
        assertTrue(
            "配置重建需保存活跃 token 并监听结果完成以恢复导出中状态",
            code.contains("var activeExportToken by rememberSaveable") &&
                code.contains("var isAwaitingDocument by rememberSaveable") &&
                code.contains("SharedM3uPlaylistExportExecutor.consume(current.token)"),
        )
        assertNotNull(M3uPlaylistExportSavedStateSaver)
    }

    @Test
    fun executor_survives_caller_scope_and_emits_success_failure_and_recovery_state() = runTest {
        val executor = M3uPlaylistExportExecutor(CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)))
        val gate = CompletableDeferred<Unit>()
        executor.start(token = "m3u-1", entryCount = 3) {
            gate.await()
            true
        }
        assertTrue(executor.state.value.isExporting)
        assertEquals("m3u-1", executor.state.value.token)
        assertNull(executor.state.value.completion)

        gate.complete(Unit)
        advanceUntilIdle()
        assertFalse(executor.state.value.isExporting)
        assertEquals(
            M3uPlaylistExportCompletion(
                token = "m3u-1",
                result = M3uPlaylistExportResult.Success(3),
            ),
            executor.state.value.completion,
        )
        executor.consume("m3u-1")
        assertNull(executor.state.value.completion)

        executor.start(token = "m3u-2", entryCount = 2) {
            throw IllegalStateException("写入失败")
        }
        advanceUntilIdle()
        assertEquals(
            M3uPlaylistExportCompletion(
                token = "m3u-2",
                result = M3uPlaylistExportResult.Failure,
            ),
            executor.state.value.completion,
        )
    }
}
