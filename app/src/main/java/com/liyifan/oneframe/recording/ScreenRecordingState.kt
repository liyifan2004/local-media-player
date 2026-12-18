/*
[INPUT]: 依赖 kotlinx.coroutines.flow（MutableStateFlow、StateFlow、asStateFlow）与 java.util.concurrent.atomic.AtomicLong；依赖同包 ScreenRecordingOutcome
[OUTPUT]: 导出 ScreenRecordingResult（带单调编号、分段数、是否分段标记与已保存分段 shareUris 的结果事件）与 ScreenRecordingState 单例（isRecording StateFlow、result StateFlow、setRecording、publishOutcome）
[POS]: recording 包的跨组件状态总线。ScreenRecordingService 在录制生命周期中写入录制标记与结果事件（含旋转分段数与可分享的已保存分段 URI）；PlayerScreen 经 PlayerScreenRecording 的 controller 与结果副作用观察并在保存后提供分享动作；线程安全，无 Android 依赖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

data class ScreenRecordingResult(
    val id: Long,
    val outcome: ScreenRecordingOutcome,
    val segmentCount: Int = 1,
    val isSegmented: Boolean = segmentCount > 1,
    /** 已保存分段的 content:// URI（MediaStore 或应用专属目录 FileProvider），按保存顺序，供分享下一步使用。 */
    val shareUris: List<String> = emptyList(),
)

object ScreenRecordingState {
    private val nextResultId = AtomicLong(0L)
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()
    private val _result = MutableStateFlow<ScreenRecordingResult?>(null)
    val result: StateFlow<ScreenRecordingResult?> = _result.asStateFlow()

    fun setRecording(recording: Boolean) {
        _isRecording.value = recording
    }

    fun publishOutcome(
        outcome: ScreenRecordingOutcome,
        segmentCount: Int = 1,
        isSegmented: Boolean = segmentCount > 1,
        shareUris: List<String> = emptyList(),
    ) {
        _result.value = ScreenRecordingResult(
            id = nextResultId.incrementAndGet(),
            outcome = outcome,
            segmentCount = segmentCount,
            isSegmented = isSegmented,
            shareUris = shareUris,
        )
    }
}
