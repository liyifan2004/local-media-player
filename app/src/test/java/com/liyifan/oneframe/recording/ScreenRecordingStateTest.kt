/*
[INPUT]: 依赖 JUnit 4 与主源码 recording（ScreenRecordingState、ScreenRecordingResult、ScreenRecordingOutcome）
[OUTPUT]: 导出 ScreenRecordingStateTest（发布结果递增编号并推导分段标记与 shareUris 透传、显式 isSegmented 覆盖与 isRecording 状态流切换，2 个用例）
[POS]: test/recording 的录屏状态总线纯 JVM 单测。锁定保存结果事件编号单调、分段元数据与录制标记流转，不依赖 Android 服务。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenRecordingStateTest {
    @Test
    fun publish_outcome_increments_id_and_derives_segment_flags() {
        val before = ScreenRecordingState.result.value?.id ?: 0L
        ScreenRecordingState.publishOutcome(
            outcome = ScreenRecordingOutcome.SAVED,
            shareUris = listOf("content://media/saved/1"),
        )
        val first = ScreenRecordingState.result.value!!
        assertTrue(first.id > before)
        assertEquals(ScreenRecordingOutcome.SAVED, first.outcome)
        assertEquals(1, first.segmentCount)
        assertFalse(first.isSegmented)
        assertEquals(listOf("content://media/saved/1"), first.shareUris)

        ScreenRecordingState.publishOutcome(
            outcome = ScreenRecordingOutcome.SAVED,
            segmentCount = 2,
            shareUris = listOf("content://media/saved/1", "content://media/saved/2"),
        )
        val second = ScreenRecordingState.result.value!!
        assertTrue(second.id > first.id)
        assertEquals(2, second.segmentCount)
        assertTrue(second.isSegmented)
        assertEquals(2, second.shareUris.size)
    }

    @Test
    fun publish_outcome_respects_explicit_segmented_flag_and_recording_state_flow() {
        ScreenRecordingState.publishOutcome(
            outcome = ScreenRecordingOutcome.SAVED_APP_STORAGE,
            segmentCount = 3,
            isSegmented = false,
        )
        val result = ScreenRecordingState.result.value!!
        assertEquals(3, result.segmentCount)
        assertFalse(result.isSegmented)
        assertTrue(result.shareUris.isEmpty())

        try {
            ScreenRecordingState.setRecording(true)
            assertTrue(ScreenRecordingState.isRecording.value)
            ScreenRecordingState.setRecording(false)
            assertFalse(ScreenRecordingState.isRecording.value)
        } finally {
            ScreenRecordingState.setRecording(false)
        }
    }
}
