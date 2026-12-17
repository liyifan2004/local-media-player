/*
[INPUT]: 依赖 JUnit 4；依赖主源码 recording（RecordingLibraryImportPolicy、RecordingSavedSegment）与 domain（MediaType、PlannedImportFolder）
[OUTPUT]: 导出 RecordingLibraryImportPolicyTest（sourcePath 归一化、空列表返回 null、非法 URI 过滤与去重、多分段保序、title 去扩展名与空白回退、duration/size/date 映射、relativePath/parentPath/fileName、文件夹名回退与分段载荷编解码往返/坏数据过滤的单元测试）
[POS]: recording 包录屏入库纯规则的单元测试。锁定分段数据到 PlannedImportFolder 的转换契约，不依赖 Android 运行时。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import com.liyifan.oneframe.domain.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingLibraryImportPolicyTest {
    private val folderName = "录屏"

    private fun segment(
        uri: String = "content://media/external/video/media/1",
        fileName: String = "OneFrame_20231114_221320.mp4",
        sizeBytes: Long = 12_345L,
        durationMs: Long = 8_000L,
        dateAddedMs: Long = 1_700_000_000_000L,
    ): RecordingSavedSegment = RecordingSavedSegment(
        uri = uri,
        fileName = fileName,
        sizeBytes = sizeBytes,
        durationMs = durationMs,
        dateAddedMs = dateAddedMs,
    )

    @Test
    fun empty_segments_returns_null() {
        assertNull(RecordingLibraryImportPolicy.buildPlan(emptyList(), folderName))
    }

    @Test
    fun source_path_is_normalized_to_movies_oneframe() {
        val plan = RecordingLibraryImportPolicy.buildPlan(
            segments = listOf(segment()),
            folderName = folderName,
            sourcePath = "/Movies/OneFrame/",
        )
        assertNotNull(plan)
        assertEquals("Movies/OneFrame", plan!!.sourcePath)
        assertEquals("Movies/OneFrame", plan.items.single().candidate.directoryPath)
    }

    @Test
    fun default_source_path_matches_mediastore_relative_path() {
        val plan = RecordingLibraryImportPolicy.buildPlan(listOf(segment()), folderName)
        assertNotNull(plan)
        assertEquals(ScreenRecordingPolicy.RELATIVE_PATH, plan!!.sourcePath)
        assertEquals(folderName, plan.name)
    }

    @Test
    fun blank_source_path_returns_null() {
        assertNull(RecordingLibraryImportPolicy.buildPlan(listOf(segment()), folderName, sourcePath = "/"))
        assertNull(RecordingLibraryImportPolicy.buildPlan(listOf(segment()), folderName, sourcePath = "   "))
    }

    @Test
    fun segment_fields_map_to_candidate_and_item_paths() {
        val plan = RecordingLibraryImportPolicy.buildPlan(
            segments = listOf(
                segment(
                    uri = "content://media/external/video/media/42",
                    fileName = "OneFrame_20231114_221320.mp4",
                    sizeBytes = 1_024L,
                    durationMs = 5_500L,
                    dateAddedMs = 1_700_000_123_000L,
                ),
            ),
            folderName = folderName,
        )
        assertNotNull(plan)
        val item = plan!!.items.single()
        assertEquals("OneFrame_20231114_221320.mp4", item.fileName)
        assertEquals("OneFrame_20231114_221320.mp4", item.relativePath)
        assertEquals("", item.parentPath)
        val candidate = item.candidate
        assertEquals("content://media/external/video/media/42", candidate.uri)
        assertEquals("OneFrame_20231114_221320.mp4", candidate.fileName)
        assertEquals("OneFrame_20231114_221320", candidate.title)
        assertEquals("Movies/OneFrame", candidate.directoryPath)
        assertEquals(MediaType.VIDEO, candidate.mediaType)
        assertEquals(5_500L, candidate.durationMs)
        assertEquals(1_024L, candidate.sizeBytes)
        assertEquals(1_700_000_123_000L, candidate.dateModifiedMs)
    }

    @Test
    fun multiple_segments_keep_order_in_single_folder() {
        val plan = RecordingLibraryImportPolicy.buildPlan(
            segments = listOf(
                segment(uri = "content://media/external/video/media/10", fileName = "OneFrame_a.mp4"),
                segment(uri = "content://media/external/video/media/11", fileName = "OneFrame_a_2.mp4"),
                segment(uri = "content://media/external/video/media/12", fileName = "OneFrame_a_3.mp4"),
            ),
            folderName = folderName,
        )
        assertNotNull(plan)
        assertEquals(folderName, plan!!.name)
        assertEquals(listOf("OneFrame_a.mp4", "OneFrame_a_2.mp4", "OneFrame_a_3.mp4"), plan.items.map { it.fileName })
        assertEquals(
            listOf(
                "content://media/external/video/media/10",
                "content://media/external/video/media/11",
                "content://media/external/video/media/12",
            ),
            plan.items.map { it.candidate.uri },
        )
        assertTrue(plan.items.all { it.parentPath.isEmpty() && it.relativePath == it.fileName })
    }

    @Test
    fun illegal_uri_and_blank_file_name_are_filtered() {
        val plan = RecordingLibraryImportPolicy.buildPlan(
            segments = listOf(
                segment(uri = "  ", fileName = "OneFrame_blank_uri.mp4"),
                segment(uri = "file:///storage/emulated/0/Movies/OneFrame/a.mp4"),
                segment(uri = "content://", fileName = "OneFrame_scheme_only.mp4"),
                segment(uri = "content://media/external/video/media/7", fileName = "   "),
                segment(uri = "content://media/external/video/media/8", fileName = "OneFrame_valid.mp4"),
            ),
            folderName = folderName,
        )
        assertNotNull(plan)
        assertEquals(listOf("OneFrame_valid.mp4"), plan!!.items.map { it.fileName })
    }

    @Test
    fun only_illegal_segments_returns_null() {
        val plan = RecordingLibraryImportPolicy.buildPlan(
            segments = listOf(
                segment(uri = ""),
                segment(uri = "file:///a.mp4"),
            ),
            folderName = folderName,
        )
        assertNull(plan)
    }

    @Test
    fun duplicate_uri_keeps_first_occurrence() {
        val plan = RecordingLibraryImportPolicy.buildPlan(
            segments = listOf(
                segment(uri = "content://media/external/video/media/1", fileName = "first.mp4"),
                segment(uri = "content://media/external/video/media/1", fileName = "second.mp4"),
            ),
            folderName = folderName,
        )
        assertNotNull(plan)
        assertEquals(listOf("first.mp4"), plan!!.items.map { it.fileName })
    }

    @Test
    fun title_strips_extension_and_falls_back_to_file_name_when_blank() {
        assertEquals("OneFrame_20231114_221320", RecordingLibraryImportPolicy.titleFromFileName("OneFrame_20231114_221320.mp4"))
        assertEquals("no_extension", RecordingLibraryImportPolicy.titleFromFileName("no_extension"))
        assertEquals(".mp4", RecordingLibraryImportPolicy.titleFromFileName(".mp4"))
        assertEquals("trailing", RecordingLibraryImportPolicy.titleFromFileName("trailing."))

        val plan = RecordingLibraryImportPolicy.buildPlan(
            segments = listOf(
                segment(uri = "content://media/external/video/media/2", fileName = ".mp4"),
            ),
            folderName = folderName,
        )
        assertEquals(".mp4", plan!!.items.single().candidate.title)
    }

    @Test
    fun negative_metrics_are_clamped_to_zero() {
        val plan = RecordingLibraryImportPolicy.buildPlan(
            segments = listOf(
                segment(
                    uri = "content://media/external/video/media/3",
                    sizeBytes = -1L,
                    durationMs = -5L,
                    dateAddedMs = -10L,
                ),
            ),
            folderName = folderName,
        )
        val candidate = plan!!.items.single().candidate
        assertEquals(0L, candidate.sizeBytes)
        assertEquals(0L, candidate.durationMs)
        assertEquals(0L, candidate.dateModifiedMs)
    }

    @Test
    fun blank_folder_name_falls_back_to_source_leaf_name() {
        val plan = RecordingLibraryImportPolicy.buildPlan(listOf(segment()), folderName = "   ")
        assertNotNull(plan)
        assertEquals("OneFrame", plan!!.name)
    }

    @Test
    fun segment_payload_round_trips_arbitrary_characters() {
        val original = listOf(
            segment(
                uri = "content://media/external/video/media/1?x=1:2|3",
                fileName = "OneFrame: 测试\n名字.mp4",
                sizeBytes = Long.MAX_VALUE,
                durationMs = 0L,
                dateAddedMs = -123L,
            ),
            segment(uri = "content://media/external/video/media/2"),
        )
        val encoded = RecordingLibraryImportPolicy.encodeSegments(original)
        assertEquals(2, encoded.size)
        assertEquals(original, RecordingLibraryImportPolicy.decodeSegments(encoded))
    }

    @Test
    fun malformed_segment_payloads_are_dropped() {
        assertEquals(
            emptyList<RecordingSavedSegment>(),
            RecordingLibraryImportPolicy.decodeSegments(
                listOf(
                    "",
                    "5",
                    "5:abc",
                    "10:hello",
                    "1:a1:b1:c1:d1:extra",
                    "1:a1:b1:x1:d1:e",
                    "1:a1:b1:c1:d1:",
                ),
            ),
        )
        assertEquals(
            listOf(segment()),
            RecordingLibraryImportPolicy.decodeSegments(
                listOf(RecordingLibraryImportPolicy.encodeSegment(segment()), "bad", "3:abc"),
            ),
        )
    }
}
