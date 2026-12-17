/*
[INPUT]: 依赖 android.app.Application、OneFrameApplication（container.repository）、util.AppLog、kotlinx.coroutines（CancellationException、CoroutineScope、Dispatchers、SupervisorJob、launch）、R.string.player_recording_library_folder_name；依赖同包 RecordingSavedSegment 与 RecordingLibraryImportPolicy
[OUTPUT]: 导出 internal object RecordingLibraryImporter（importSavedSegments：把 API 29+ 成功保存的录屏分段异步静默加入媒体库）
[POS]: recording 包的录屏自动入库执行器。ScreenRecordingService 在录制最终结束后调用它，它在独立进程级 SupervisorJob+Dispatchers.IO 作用域读取当前语言文件夹名、构建指向 Movies/OneFrame 的 PlannedImportFolder 并调用 MediaRepository.importFolders；作用域不随服务销毁取消以确保导入完成，异常被捕获并记录 AppLog 隔离，不影响录屏保存与结果提示，重复 URI 由数据库唯一索引与 IGNORE 去重。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import android.app.Application
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.R
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

internal object RecordingLibraryImporter {
    private val importScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun importSavedSegments(
        application: Application?,
        segments: List<RecordingSavedSegment>,
    ) {
        if (segments.isEmpty()) return
        val app = application ?: return
        val repository = (app as? OneFrameApplication)?.container?.repository ?: return
        val folderName = try {
            app.getString(R.string.player_recording_library_folder_name)
        } catch (error: Exception) {
            AppLog.w(TAG, "读取录屏媒体库文件夹名失败", error)
            ""
        }
        val plan = RecordingLibraryImportPolicy.buildPlan(segments, folderName) ?: return
        importScope.launch {
            try {
                repository.importFolders(listOf(plan))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppLog.e(
                    TAG,
                    "录屏自动入库失败 sourcePath=${plan.sourcePath} count=${plan.items.size}",
                    error,
                )
            }
        }
    }

    private const val TAG = "RecordingLibraryImporter"
}
